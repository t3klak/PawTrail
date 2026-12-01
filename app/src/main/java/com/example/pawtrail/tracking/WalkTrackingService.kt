package com.example.pawtrail.tracking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pawtrail.MainActivity
import com.example.pawtrail.R
import com.example.pawtrail.location.hasLocationPermission
import com.example.pawtrail.reminders.hasNotificationPermission
import com.example.pawtrail.sensors.hasStepPermission
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Records the walk (GPS, steps, timer) even when the screen is off or the app is in the background.
// A foreground service must show a notification while it runs, so the user always knows.
// The GPS and step code moved here from LiveWalkScreen (Week 11 Location + Week 10 Sensors labs).
class WalkTrackingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main) // for the timer
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private val sensorManager by lazy { getSystemService(SENSOR_SERVICE) as SensorManager }
    private var stepBaseline: Float? = null
    private var startTime = 0L

    // Each new GPS position → added to the walk
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { WalkTracker.addPoint(LatLng(it.latitude, it.longitude)) }
        }
    }

    // Each step count → steps on this walk = latest total − total at the start (as in prompt 12)
    private val stepListener = object : SensorEventListener {
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        override fun onSensorChanged(event: SensorEvent) {
            val total = event.values[0]
            val baseline = stepBaseline ?: total.also { stepBaseline = it }
            WalkTracker.setSteps((total - baseline).toInt())
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null // other apps can't connect to it

    // Called each time the screen sends "start" or "stop"
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_NOT_STICKY // if Android kills it, don't restart it on its own
    }

    @SuppressLint("MissingPermission") // checked first
    private fun startTracking() {
        if (WalkTracker.isTracking.value) return // already recording (e.g. "Continue walk")
        if (!hasLocationPermission()) { stopSelf(); return }

        // Show the notification and become a foreground service (type = location)
        createChannel()
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)

        WalkTracker.start()
        startTime = SystemClock.elapsedRealtime()
        stepBaseline = null

        // GPS: a first position straight away, then every 5 seconds (same settings as before)
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null && WalkTracker.routePoints.value.isEmpty()) {
                WalkTracker.addPoint(LatLng(loc.latitude, loc.longitude))
            }
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .build()
        fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())

        // Steps, if allowed and the phone has a step counter
        if (hasStepPermission()) {
            sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let {
                sensorManager.registerListener(stepListener, it, SensorManager.SENSOR_DELAY_UI)
            }
        }

        // Timer: worked out from the start time, so it stays right even if the phone sleeps.
        // The notification is refreshed every 5 seconds.
        scope.launch {
            while (true) {
                val seconds = (SystemClock.elapsedRealtime() - startTime) / 1000
                WalkTracker.setElapsed(seconds)
                if (seconds % 5 == 0L) updateNotification()
                delay(1_000)
            }
        }
    }

    private fun stopTracking() {
        if (WalkTracker.isTracking.value) {
            fusedClient.removeLocationUpdates(locationCallback)
            sensorManager.unregisterListener(stepListener)
        }
        scope.coroutineContext.cancelChildren() // stop the timer
        WalkTracker.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) // remove the notification
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    // "Walk recording" channel: low importance = no sound, just sits in the notification shade
    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.tracking_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    // "Recording your walk · 12:34 · 1.05 km". Tapping it brings the app back.
    private fun buildNotification(): Notification {
        val seconds = WalkTracker.elapsedSeconds.value
        val text = getString(
            R.string.tracking_notification_text,
            seconds / 60, seconds % 60, WalkTracker.distanceMeters.value / 1000
        )
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_walk)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(text)
            .setOngoing(true)        // can't be swiped away while recording
            .setOnlyAlertOnce(true)  // updates don't buzz
            .setContentIntent(openApp)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    @SuppressLint("MissingPermission") // checked first
    private fun updateNotification() {
        if (hasNotificationPermission()) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    // How the screen starts and stops the service
    companion object {
        private const val ACTION_START = "start_walk"
        private const val ACTION_STOP = "stop_walk"
        private const val CHANNEL_ID = "walk_tracking"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context, Intent(context, WalkTrackingService::class.java).setAction(ACTION_START)
            )
        }

        fun stop(context: Context) {
            context.startService(Intent(context, WalkTrackingService::class.java).setAction(ACTION_STOP))
        }
    }
}
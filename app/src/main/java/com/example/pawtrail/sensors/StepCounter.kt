// Reference: GenAI see prompt 12 in report
package com.example.pawtrail.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

// The permission needed to count steps. It only exists on Android 10 (Q) and newer;
// older phones don't need to ask, so the list is empty there.
val STEP_PERMISSIONS: Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)
    else emptyArray()

// True if the step permission is granted (always true on older phones).
fun Context.hasStepPermission(): Boolean =
    STEP_PERMISSIONS.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

// Copied from RegisterSensors.kt in the Week 10 Sensors lab:
// listens to the sensors only while the screen is started, and stops when it isn't.
@Composable
fun RegisterSensors(
    manager: SensorManager,
    sensors: List<Sensor?>,
    listener: SensorEventListener
) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(manager, owner, sensors, listener) {
        fun startListening() {
            sensors.filterNotNull().forEach { sensor ->
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startListening()
                Lifecycle.Event.ON_STOP -> manager.unregisterListener(listener)
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        // The effect can start after ON_START has already happened.
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            startListening()
        }
        onDispose {
            owner.lifecycle.removeObserver(observer)
            manager.unregisterListener(listener)
        }
    }
}
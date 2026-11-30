// Reference: GenAI see prompt 20 in report
package com.example.pawtrail.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.pawtrail.MainActivity
import com.example.pawtrail.R
import com.example.pawtrail.data.AppDatabase
import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.Walk
import com.example.pawtrail.data.WalkDog
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private const val REMINDER_CHANNEL_ID = "walk_reminders"
private const val REMINDER_WORK_NAME = "daily_walk_reminder"
private const val REMINDER_HOUR = 18 // check at about 6pm, leaving time for an evening walk

// ---------- Permission ----------

// Android 13+ needs the user's permission to show notifications.
fun Context.hasNotificationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

// ---------- Setup (called from MainActivity) ----------

// A notification channel is a category the user can turn on/off in the phone's settings.
// Creating it again when it already exists does nothing, so it's safe to call every time.
fun createReminderChannel(context: Context) {
    val channel = NotificationChannel(
        REMINDER_CHANNEL_ID,
        context.getString(R.string.reminder_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
        description = context.getString(R.string.reminder_channel_description)
    }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

// Schedules the check once a day at about REMINDER_HOUR.
// KEEP = if it's already scheduled, leave it alone (opening the app doesn't reset the timer).
fun scheduleWalkReminder(context: Context) {
    val now = LocalDateTime.now()
    var next = now.toLocalDate().atTime(REMINDER_HOUR, 0)
    if (!next.isAfter(now)) next = next.plusDays(1) // already past 6pm → tomorrow
    val delayUntilFirstRun = Duration.between(now, next)

    val request = PeriodicWorkRequestBuilder<WalkReminderWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(delayUntilFirstRun.toMinutes(), TimeUnit.MINUTES)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        REMINDER_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
}

// ---------- The background job ----------

// Runs in the background once a day: checks each dog's minutes today against its goal.
class WalkReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!applicationContext.hasNotificationPermission()) return Result.success() // not allowed: nothing to do

        // Read the database once (first() = take the current value of the Flow, don't keep listening)
        val db = AppDatabase.getDatabase(applicationContext)
        val dogs = db.dogDao().getAll().first()
        val walks = db.walkDao().getAll().first()
        val links = db.walkDao().getAllWalkDogs().first()

        val minutesToday = minutesPerDogToday(walks, links)
        dogs.forEach { dog ->
            val walked = minutesToday[dog.dogId] ?: 0
            if (walked < dog.dailyGoalMinutes) {
                showWalkReminder(applicationContext, dog, walked)
            }
        }
        return Result.success()
    }
}

// Minutes walked today per dog, e.g. {1 → 10, 2 → 50}. A walk with 2 dogs counts for both.
fun minutesPerDogToday(walks: List<Walk>, links: List<WalkDog>): Map<Int, Int> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val todaysWalks = walks
        .filter { Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() == today }
        .associateBy { it.walkId }

    return links
        .mapNotNull { link -> todaysWalks[link.walkId]?.let { walk -> link.dogId to walk.durationMinutes } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, minutes) -> minutes.sum() }
}

// ---------- The notification ----------

// "Time for a walk? Ozzie has only walked 10 of 45 minutes today." Tapping it opens the app.
@SuppressLint("MissingPermission") // checked in the first line
fun showWalkReminder(context: Context, dog: Dog, minutesWalked: Int) {
    if (!context.hasNotificationPermission()) return

    val text = if (minutesWalked == 0) {
        context.getString(R.string.reminder_text_none, dog.name, dog.dailyGoalMinutes)
    } else {
        context.getString(R.string.reminder_text, dog.name, minutesWalked, dog.dailyGoalMinutes)
    }

    // What happens when the notification is tapped: open MainActivity
    val openApp = PendingIntent.getActivity(
        context,
        dog.dogId,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_pets) // the paw, shown in the status bar
        .setContentTitle(context.getString(R.string.reminder_title))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text)) // show the full sentence, not cut off
        .setContentIntent(openApp)
        .setAutoCancel(true) // disappears once tapped
        .build()

    // One notification per dog (the id is the dog's id), so two dogs = two notifications
    NotificationManagerCompat.from(context).notify(dog.dogId, notification)
}
package `in`.evorez.executing.platform.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object NotificationChannels {
    const val HABITS_CHANNEL_ID = "executing_habits"
    const val PLANNER_CHANNEL_ID = "executing_planner"
    const val FOCUS_CHANNEL_ID = "executing_focus"
    const val REVIEWS_CHANNEL_ID = "executing_reviews"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                HABITS_CHANNEL_ID,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Scheduled reminders for your daily habits"
            },
            NotificationChannel(
                PLANNER_CHANNEL_ID,
                "Planner & Schedule",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for scheduled time blocks and morning planning"
            },
            NotificationChannel(
                FOCUS_CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active focus timer progress and completion alerts"
            },
            NotificationChannel(
                REVIEWS_CHANNEL_ID,
                "Daily Debrief & Weekly Review",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Evening reflection and weekly execution review prompts"
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return hasPostNotificationsPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}

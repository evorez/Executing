package `in`.evorez.executing.platform.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.R

object NotificationChannels {
    const val HABITS_CHANNEL_ID = "executing_habits_v2"
    const val HABITS_NO_VIBRATE_CHANNEL_ID = "executing_habits_novib_v1"
    const val HABITS_SILENT_CHANNEL_ID = "executing_habits_silent_v1"
    const val HABITS_SILENT_VIBRATE_CHANNEL_ID = "executing_habits_silent_vib_v1"
    const val DYNAMIC_HABIT_SOUND_PREFIX = "executing_hs_"
    const val PLANNER_CHANNEL_ID = "executing_planner_v2"
    const val ALARM_CHANNEL_ID = "executing_alarms_v2"
    const val FOCUS_CHANNEL_ID = "executing_focus"
    const val FOCUS_ALERT_CHANNEL_ID = "executing_focus_alerts_v2"
    const val REVIEWS_CHANNEL_ID = "executing_reviews_v2"

    private val LEGACY_CHANNEL_IDS = listOf(
        "executing_habits",
        "executing_planner",
        "executing_reviews"
    )

    fun reminderSoundUri(context: Context): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.executing_chime}")

    fun softBellSoundUri(context: Context): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.executing_soft_bell}")

    fun zenPulseSoundUri(context: Context): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.executing_zen_pulse}")

    fun notificationAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .build()

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        LEGACY_CHANNEL_IDS.forEach { legacyId ->
            runCatching { manager.deleteNotificationChannel(legacyId) }
        }
        val reminderSound = reminderSoundUri(context)
        val reminderAudioAttrs = notificationAudioAttributes()
        val channels = listOf(
            NotificationChannel(
                HABITS_CHANNEL_ID,
                "Task Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Scheduled notification reminders for your recurring tasks"
                setSound(reminderSound, reminderAudioAttrs)
                enableVibration(true)
            },
            NotificationChannel(
                HABITS_NO_VIBRATE_CHANNEL_ID,
                "Task Reminders (No Vibration)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Default sound task reminders with vibration turned off"
                setSound(reminderSound, reminderAudioAttrs)
                enableVibration(false)
            },
            NotificationChannel(
                HABITS_SILENT_CHANNEL_ID,
                "Silent Task Reminders",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent task reminders without sound or vibration"
                setSound(null, null)
                enableVibration(false)
            },
            NotificationChannel(
                HABITS_SILENT_VIBRATE_CHANNEL_ID,
                "Vibrate-Only Task Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Silent task reminders with vibration enabled"
                setSound(null, null)
                enableVibration(true)
            },
            NotificationChannel(
                PLANNER_CHANNEL_ID,
                "Scheduled Tasks & Planning",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for one-time scheduled tasks and morning planning"
                setSound(reminderSound, reminderAudioAttrs)
            },
            NotificationChannel(
                ALARM_CHANNEL_ID,
                "Task Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen ringing alarms for timed tasks"
                setSound(null, null) // Audio played directly on USAGE_ALARM stream by AlarmRingingService
                enableVibration(false)
                setBypassDnd(true)
            },
            NotificationChannel(
                FOCUS_CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active focus timer progress"
            },
            NotificationChannel(
                FOCUS_ALERT_CHANNEL_ID,
                "Focus Completion & Scheduled Focus",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Completion alerts and scheduled focus start prompts"
                setSound(reminderSound, reminderAudioAttrs)
                enableVibration(true)
            },
            NotificationChannel(
                REVIEWS_CHANNEL_ID,
                "Daily Debrief & Weekly Review",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Evening reflection and weekly execution review prompts"
                setSound(reminderSound, reminderAudioAttrs)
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

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { manager.canUseFullScreenIntent() }.getOrDefault(false)
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }
}

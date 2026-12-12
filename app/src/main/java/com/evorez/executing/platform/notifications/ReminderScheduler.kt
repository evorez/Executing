package com.evorez.executing.platform.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.evorez.executing.MainActivity
import com.evorez.executing.R
import com.evorez.executing.data.db.ExecutingDatabase
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.PreferencesRepository
import com.evorez.executing.data.repository.ExecutingRepository
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.model.HabitDayState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Schedules habit, planner, debrief, morning planning, and weekly review notifications
 * using non-exact AlarmManager windows + WorkManager daily sync without requesting
 * intrusive exact-alarm privileges. Respects quiet hours & notification privacy.
 */
object ReminderScheduler {
    private const val WORK_SYNC_NAME = "executing_daily_reminder_sync"

    const val EXTRA_TYPE = "extra_reminder_type"
    const val EXTRA_ENTITY_ID = "extra_entity_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    const val TYPE_HABIT = "habit"
    const val TYPE_PLANNER = "planner"
    const val TYPE_DEBRIEF = "debrief"
    const val TYPE_MORNING = "morning"
    const val TYPE_WEEKLY = "weekly"

    suspend fun rescheduleAll(context: Context) {
        runCatching { NotificationChannels.ensureCreated(context) }
        val prefs = PreferencesRepository(context).getSnapshot()
        val db = ExecutingDatabase.getInstance(context)

        runCatching { cancelAllScheduledAlarms(context) }
        if (!prefs.notificationsEnabled || !NotificationChannels.hasNotificationPermission(context)) {
            runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_SYNC_NAME) }
            return
        }

        val now = LocalDateTime.now()

        if (prefs.habitRemindersEnabled) {
            runCatching {
                db.habitDao().getHabitsWithReminders().forEach { habit ->
                    val mins = habit.reminderTimeMinutes ?: return@forEach
                    scheduleNextDaily(
                        context = context,
                        requestCode = (100_000 + habit.id).toInt(),
                        timeMinutes = mins,
                        type = TYPE_HABIT,
                        entityId = habit.id,
                        title = habit.name,
                        body = "Scheduled for today — stay consistent.",
                        now = now
                    )
                }
            }
        }

        if (prefs.plannerRemindersEnabled) {
            runCatching {
                val todayIso = LocalDate.now().toString()
                db.plannerBlockDao().getUpcomingReminderBlocks(todayIso).forEach { block ->
                    val triggerMin = (block.startMinutes - block.reminderOffsetMinutes).coerceIn(0, 1439)
                    val blockDate = runCatching { LocalDate.parse(block.dateIso) }.getOrNull() ?: return@forEach
                    val triggerDt = LocalDateTime.of(blockDate, LocalTime.of(triggerMin / 60, triggerMin % 60))
                    if (triggerDt.isAfter(now)) {
                        scheduleAt(
                            context = context,
                            requestCode = (200_000 + block.id).toInt(),
                            triggerAtMillis = triggerDt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            type = TYPE_PLANNER,
                            entityId = block.id,
                            title = block.title,
                            body = "Time block starts in ${block.reminderOffsetMinutes} min."
                        )
                    }
                }
            }
        }

        if (prefs.dailyDebriefReminderEnabled) {
            runCatching {
                scheduleNextDaily(
                    context = context,
                    requestCode = 300_001,
                    timeMinutes = prefs.dailyDebriefTimeMinutes,
                    type = TYPE_DEBRIEF,
                    entityId = -1L,
                    title = "Daily Debrief",
                    body = "Take 2 minutes to capture what went well today.",
                    now = now
                )
            }
        }

        if (prefs.morningPlanningReminderEnabled) {
            runCatching {
                scheduleNextDaily(
                    context = context,
                    requestCode = 300_002,
                    timeMinutes = prefs.morningPlanningTimeMinutes,
                    type = TYPE_MORNING,
                    entityId = -1L,
                    title = "Plan Today's Top 3",
                    body = "A fresh page. Set your priorities for today.",
                    now = now
                )
            }
        }

        if (prefs.weeklyReviewReminderEnabled) {
            runCatching {
                scheduleNextWeekly(
                    context = context,
                    requestCode = 300_003,
                    dayOfWeekValue = prefs.weeklyReviewDayOfWeek.coerceIn(1, 7),
                    timeMinutes = prefs.weeklyReviewTimeMinutes,
                    now = now
                )
            }
        }

        runCatching {
            val syncRequest = PeriodicWorkRequestBuilder<ReminderSyncWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_SYNC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        }
    }

    private fun scheduleNextDaily(
        context: Context,
        requestCode: Int,
        timeMinutes: Int,
        type: String,
        entityId: Long,
        title: String,
        body: String,
        now: LocalDateTime
    ) {
        val safeMin = timeMinutes.coerceIn(0, 1439)
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(safeMin / 60, safeMin % 60))
        if (!target.isAfter(now)) target = target.plusDays(1)
        scheduleAt(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            type = type,
            entityId = entityId,
            title = title,
            body = body
        )
    }

    private fun scheduleNextWeekly(
        context: Context,
        requestCode: Int,
        dayOfWeekValue: Int,
        timeMinutes: Int,
        now: LocalDateTime
    ) {
        val safeMin = timeMinutes.coerceIn(0, 1439)
        var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(safeMin / 60, safeMin % 60))
        while (target.dayOfWeek.value != dayOfWeekValue || !target.isAfter(now)) {
            target = target.plusDays(1)
        }
        scheduleAt(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            type = TYPE_WEEKLY,
            entityId = -1L,
            title = "Weekly Execution Review",
            body = "Review this week's consistency and set next week's priorities."
        )
    }

    fun scheduleSnooze(
        context: Context,
        requestCode: Int,
        type: String,
        entityId: Long,
        title: String,
        body: String,
        delayMinutes: Long = 15
    ) {
        val triggerMs = System.currentTimeMillis() + Duration.ofMinutes(delayMinutes).toMillis()
        scheduleAt(context, requestCode, triggerMs, type, entityId, title, body)
    }

    private fun scheduleAt(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        entityId: Long,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_ENTITY_ID, entityId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // Use standard battery-friendly setAndAllowWhileIdle without demanding exact-alarm privileges
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAllScheduledAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(300_001, 300_002, 300_003).forEach { code ->
            runCatching {
                val pi = PendingIntent.getBroadcast(
                    context,
                    code,
                    Intent(context, ReminderReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) alarmManager.cancel(pi)
            }
        }
    }

    fun isInsideQuietHours(settings: AppSettings, nowMinutes: Int = LocalTime.now().let { it.hour * 60 + it.minute }): Boolean {
        if (!settings.quietHoursEnabled) return false
        val start = settings.quietHoursStartMinutes
        val end = settings.quietHoursEndMinutes
        return if (start <= end) {
            nowMinutes in start until end
        } else {
            nowMinutes >= start || nowMinutes < end
        }
    }
}

class ReminderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        ReminderScheduler.rescheduleAll(applicationContext)
        return Result.success()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = PreferencesRepository(context).getSnapshot()
                if (!settings.notificationsEnabled || !NotificationChannels.hasNotificationPermission(context)) return@launch
                if (ReminderScheduler.isInsideQuietHours(settings)) return@launch

                val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: return@launch
                val entityId = intent.getLongExtra(ReminderScheduler.EXTRA_ENTITY_ID, -1L)
                val rawTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "EXECUTING"
                val rawBody = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Time to execute."

                // Skip habit reminder if already completed or unscheduled today
                if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                    val db = ExecutingDatabase.getInstance(context)
                    val habit = db.habitDao().getHabit(entityId) ?: return@launch
                    val today = LocalDate.now()
                    val log = db.habitLogDao().getLog(entityId, today.toString())
                    val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
                    if (state == HabitDayState.COMPLETED || state == HabitDayState.NOT_SCHEDULED || state == HabitDayState.INTENTIONALLY_SKIPPED) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                }

                val channelId = when (type) {
                    ReminderScheduler.TYPE_HABIT -> NotificationChannels.HABITS_CHANNEL_ID
                    ReminderScheduler.TYPE_PLANNER, ReminderScheduler.TYPE_MORNING -> NotificationChannels.PLANNER_CHANNEL_ID
                    else -> NotificationChannels.REVIEWS_CHANNEL_ID
                }

                val displayTitle = if (settings.hideNotificationContent) "EXECUTING Reminder" else rawTitle
                val displayBody = if (settings.hideNotificationContent) "You have a scheduled execution item." else rawBody

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPi = PendingIntent.getActivity(
                    context,
                    type.hashCode() + entityId.toInt(),
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notifId = (type.hashCode() * 31) + entityId.toInt()
                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_executing)
                    .setContentTitle(displayTitle)
                    .setContentText(displayBody)
                    .setContentIntent(openPi)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)

                if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                    val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_COMPLETE_HABIT
                        putExtra(NotificationActionReceiver.EXTRA_HABIT_ID, entityId)
                        putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                    }
                    val completePi = PendingIntent.getBroadcast(
                        context,
                        (400_000 + entityId).toInt(),
                        completeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Complete", completePi)

                    val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_SNOOZE
                        putExtra(ReminderScheduler.EXTRA_TYPE, type)
                        putExtra(ReminderScheduler.EXTRA_ENTITY_ID, entityId)
                        putExtra(ReminderScheduler.EXTRA_TITLE, rawTitle)
                        putExtra(ReminderScheduler.EXTRA_BODY, rawBody)
                        putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                    }
                    val snoozePi = PendingIntent.getBroadcast(
                        context,
                        (500_000 + entityId).toInt(),
                        snoozeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Snooze 15m", snoozePi)
                }

                val hasPostNotifPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                if (hasPostNotifPermission && NotificationChannels.hasNotificationPermission(context)) {
                    try {
                        NotificationManagerCompat.from(context).notify(notifId, builder.build())
                    } catch (_: SecurityException) {
                        // Permission revoked between check and notify
                    }
                }
                ReminderScheduler.rescheduleAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE_HABIT = "com.evorez.executing.ACTION_COMPLETE_HABIT"
        const val ACTION_SNOOZE = "com.evorez.executing.ACTION_SNOOZE"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        if (notifId != -1) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_COMPLETE_HABIT -> {
                        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                        if (habitId > 0) {
                            val db = ExecutingDatabase.getInstance(context)
                            val habit = db.habitDao().getHabit(habitId) ?: return@launch
                            val repo = ExecutingRepository(db)
                            repo.setHabitExplicitState(
                                habitId = habit.id,
                                dateIso = LocalDate.now().toString(),
                                state = HabitDayState.COMPLETED,
                                value = habit.targetValue.coerceAtLeast(1.0)
                            )
                        }
                    }
                    ACTION_SNOOZE -> {
                        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: return@launch
                        val entityId = intent.getLongExtra(ReminderScheduler.EXTRA_ENTITY_ID, -1L)
                        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "EXECUTING"
                        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Reminder"
                        ReminderScheduler.scheduleSnooze(
                            context = context,
                            requestCode = (600_000 + entityId).toInt(),
                            type = type,
                            entityId = entityId,
                            title = title,
                            body = body,
                            delayMinutes = 15
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootTimezoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

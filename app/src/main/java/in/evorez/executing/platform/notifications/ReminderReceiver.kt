package `in`.evorez.executing.platform.notifications

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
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
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.MissedQuietReminder
import `in`.evorez.executing.domain.engine.QuietHoursAndSummaryEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.widget.WidgetRefreshScheduler
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Schedules unified task notifications & full-screen alarms, plus morning planning,
 * daily debrief, and weekly review prompts. Respects Quiet Hours, notification privacy,
 * exact alarm & full-screen intent capabilities, and reschedules after reboot/timezone/package upgrade.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsRepo = PreferencesRepository(context)
                // After sign-out (or a reboot with no session) no reminder may read any data.
                if (!SessionWorkspaceBinder.isBound(context)) return@launch
                val settings = prefsRepo.getSnapshot()
                val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: return@launch

                if (type == ReminderScheduler.TYPE_FOCUS_DEADLINE) {
                    val expectedSessionId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_SESSION_ID)
                    FocusSessionCoordinator.finalizeSession(
                        context = context,
                        completed = true,
                        updateLinkedHabit = true,
                        completeLinkedTask = false,
                        emitCompletionAlert = true,
                        expectedSessionId = expectedSessionId
                    )
                    return@launch
                }

                if (type == ReminderScheduler.TYPE_FOCUS_SCHEDULE) {
                    val ruleId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID).orEmpty()
                    val profileId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_PROFILE_ID).orEmpty()
                    val triggerMin = intent.getLongExtra(ReminderScheduler.EXTRA_FOCUS_TRIGGER_MIN, -1L)
                    val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_ISO) ?: LocalDate.now().toString()
                    val rawTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Scheduled Focus"
                    val rawBody = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Tap Start to begin Focus."

                    val rules = FocusStoreCodec.decodeSchedules(settings.focusSchedulesJson)
                    val rule = rules.firstOrNull { it.id == ruleId && it.enabled }
                    val targetDate = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
                    val promptKey = if (triggerMin > 0L) FocusScheduleEngine.promptKey(ruleId, triggerMin) else ""
                    val alreadyPrompted = promptKey.isNotBlank() && promptKey in settings.focusLastPromptedScheduleKeys
                    val isSkipped = rule == null || FocusScheduleEngine.isRuleSkippedOn(rule, targetDate, settings.focusSkippedScheduleKeys)

                    if (!isSkipped &&
                        !alreadyPrompted &&
                        NotificationChannels.hasNotificationPermission(context) &&
                        !ReminderScheduler.isInsideQuietHours(settings)
                    ) {
                        if (promptKey.isNotBlank()) {
                            prefsRepo.update { cur ->
                                val nextKeys = (cur.focusLastPromptedScheduleKeys + promptKey).toList().takeLast(120).toSet()
                                cur.copy(focusLastPromptedScheduleKeys = nextKeys)
                            }
                        }
                        NotificationChannels.ensureCreated(context)
                        val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                        val notifId = 820_000 + (ruleId.hashCode() and 0x0FFF)
                        val openFocusPi = PendingIntent.getActivity(
                            context,
                            notifId,
                            Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra("navigate_to", "focus")
                            },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        val builder = NotificationCompat.Builder(context, NotificationChannels.FOCUS_ALERT_CHANNEL_ID)
                            .setSmallIcon(R.drawable.ic_stat_executing)
                            .setContentTitle(if (hideDetails) "Scheduled Focus" else rawTitle)
                            .setContentText(if (hideDetails) "Time for your scheduled Focus block." else rawBody)
                            .setContentIntent(openFocusPi)
                            .setAutoCancel(true)
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setVisibility(if (hideDetails) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)

                        if (!settings.appLockEnabled) {
                            val startIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                                action = NotificationActionReceiver.ACTION_START_SCHEDULED_FOCUS
                                putExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID, ruleId)
                                putExtra(ReminderScheduler.EXTRA_FOCUS_PROFILE_ID, profileId)
                                putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                            }
                            val startPi = PendingIntent.getBroadcast(
                                context,
                                notifId + 10_000,
                                startIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            builder.addAction(0, "Start Focus", startPi)
                        }
                        val skipIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                            action = NotificationActionReceiver.ACTION_SKIP_SCHEDULED_FOCUS
                            putExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID, ruleId)
                            putExtra(ReminderScheduler.EXTRA_DATE_ISO, dateIso)
                            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notifId)
                        }
                        val skipPi = PendingIntent.getBroadcast(
                            context,
                            notifId + 20_000,
                            skipIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "Skip Today", skipPi)

                        val hasPostPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        if (hasPostPerm) {
                            runCatching { NotificationManagerCompat.from(context).notify(notifId, builder.build()) }
                        }
                    }
                    ReminderScheduler.rescheduleFocusSchedules(context)
                    return@launch
                }

                if (!settings.notificationsEnabled) return@launch

                val entityId = intent.getLongExtra(ReminderScheduler.EXTRA_ENTITY_ID, -1L)
                val rawTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "EXECUTING"
                val rawBody = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "Time to execute."
                val timeLabel = intent.getStringExtra(ReminderScheduler.EXTRA_TIME_LABEL).orEmpty()
                val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_ISO) ?: LocalDate.now().toString()

                if (type == ReminderScheduler.TYPE_ALARM) {
                    if (entityId > 0) {
                        val db = ExecutingDatabase.getInstance(context)
                        val habit = db.habitDao().getHabit(entityId)
                        if (habit == null || habit.isArchived) {
                            ReminderScheduler.rescheduleHabitReminder(context, entityId)
                            return@launch
                        }
                        val targetDate = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
                        val log = db.habitLogDao().getLog(entityId, targetDate.toString())
                        val state = HabitScheduleEngine.resolveDayState(habit, targetDate, log, LocalDate.now())
                        if (state == HabitDayState.COMPLETED || state == HabitDayState.INTENTIONALLY_SKIPPED) {
                            ReminderScheduler.rescheduleHabitReminder(context, entityId)
                            return@launch
                        }
                    }

                    val serviceIntent = AlarmRingingService.startAlarmIntent(
                        context = context,
                        habitId = entityId,
                        title = rawTitle,
                        timeLabel = timeLabel,
                        dateIso = dateIso
                    )
                    runCatching {
                        ContextCompat.startForegroundService(context, serviceIntent)
                    }
                    if (entityId > 0) {
                        ReminderScheduler.rescheduleHabitReminder(context, entityId)
                    } else {
                        ReminderScheduler.rescheduleAll(context)
                    }
                    return@launch
                }

                if (!NotificationChannels.hasNotificationPermission(context)) return@launch

                var habitSoundToken = ""
                var habitVibrationEnabled = true
                var resolvedTitle = rawTitle
                var resolvedBody = rawBody

                if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                    val db = ExecutingDatabase.getInstance(context)
                    val habitRaw = db.habitDao().getHabit(entityId) ?: run {
                        ReminderScheduler.rescheduleHabitReminder(context, entityId)
                        return@launch
                    }
                    val habit = SelectiveFieldProtector().unprotectHabit(habitRaw)
                    val today = LocalDate.now()
                    val log = db.habitLogDao().getLog(entityId, today.toString())
                    val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
                    if (habit.isArchived || state == HabitDayState.COMPLETED || state == HabitDayState.NOT_SCHEDULED || state == HabitDayState.INTENTIONALLY_SKIPPED) {
                        ReminderScheduler.rescheduleHabitReminder(context, entityId)
                        return@launch
                    }
                    habitSoundToken = habit.reminderSoundUri
                    habitVibrationEnabled = habit.reminderVibrationEnabled
                }

                if (ReminderScheduler.isInsideQuietHours(settings)) {
                    if (type != ReminderScheduler.TYPE_MORNING_SUMMARY) {
                        val quietKey = "${type}_${entityId}_${dateIso}"
                        prefsRepo.update { cur ->
                            cur.copy(
                                missedQuietRemindersJson = QuietHoursAndSummaryEngine.appendMissedQuietReminder(
                                    existingRaw = cur.missedQuietRemindersJson,
                                    entry = MissedQuietReminder(
                                        key = quietKey,
                                        title = rawTitle,
                                        dateIso = dateIso,
                                        timeLabel = timeLabel
                                    )
                                )
                            )
                        }
                    }
                    if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                        ReminderScheduler.rescheduleHabitReminder(context, entityId)
                    } else {
                        ReminderScheduler.rescheduleAll(context)
                    }
                    return@launch
                }

                if (type == ReminderScheduler.TYPE_MORNING_SUMMARY) {
                    val today = LocalDate.now()
                    val todayIso = today.toString()
                    val syncPrefs = context.getSharedPreferences("executing_scheduled_alarms", Context.MODE_PRIVATE)
                    if (!settings.morningSummaryEnabled || syncPrefs.getString("last_morning_summary_iso", "") == todayIso) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                    val db = ExecutingDatabase.getInstance(context)
                    val fp = SelectiveFieldProtector()
                    val habits = db.habitDao().getActiveHabits().map(fp::unprotectHabit)
                    val logsToday = db.habitLogDao().getLogsForDate(todayIso)
                    val tasks = db.taskDao().getAllTasks().map(fp::unprotectTask)
                    val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                    val summary = QuietHoursAndSummaryEngine.buildMorningSummary(
                        today = today,
                        activeHabits = habits,
                        logsToday = logsToday,
                        tasks = tasks,
                        missedQuietRaw = settings.missedQuietRemindersJson,
                        hideSensitiveContent = hideDetails
                    )
                    if (summary == null) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                    syncPrefs.edit().putString("last_morning_summary_iso", todayIso).apply()
                    prefsRepo.update { it.copy(missedQuietRemindersJson = "") }
                    resolvedTitle = summary.title
                    resolvedBody = summary.body
                }

                if (type == ReminderScheduler.TYPE_AT_RISK_ALERT) {
                    val today = LocalDate.now()
                    val todayIso = today.toString()
                    val syncPrefs = context.getSharedPreferences("executing_scheduled_alarms", Context.MODE_PRIVATE)
                    if (!settings.atRiskPredictorAlertsEnabled || syncPrefs.getString("last_at_risk_alert_iso", "") == todayIso) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                    val db = ExecutingDatabase.getInstance(context)
                    val fp = SelectiveFieldProtector()
                    val habits = db.habitDao().getActiveHabits().map(fp::unprotectHabit)
                    val allLogs = db.habitLogDao().getLogsFromDate(today.minusDays(30).toString())
                    val nowMin = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
                    val atRisk = `in`.evorez.executing.domain.engine.AtRiskHabitEngine.evaluate(
                        habits = habits,
                        logs = allLogs,
                        today = today,
                        nowMinutesOfDay = nowMin,
                        dismissedRiskHabitKeys = settings.dismissedRiskHabitKeys
                    ).filter { it.tier == `in`.evorez.executing.domain.engine.RiskTier.AT_RISK }
                    if (atRisk.isEmpty()) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                    syncPrefs.edit().putString("last_at_risk_alert_iso", todayIso).apply()
                    val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                    resolvedTitle = if (hideDetails) "EXECUTING" else "${atRisk.size} habit${if (atRisk.size == 1) "" else "s"} at risk today"
                    resolvedBody = if (hideDetails) {
                        "Tap to protect your active streaks."
                    } else {
                        "${atRisk.first().habit.name} · ${atRisk.first().primaryReason}"
                    }
                }

                if (type == ReminderScheduler.TYPE_EVENING_INBOX) {
                    val db = ExecutingDatabase.getInstance(context)
                    val inboxSize = runCatching { db.inboxDao().getAllItems().size }.getOrDefault(0)
                    if (!settings.eveningInboxReviewEnabled || inboxSize <= 0 ||
                        settings.lastEveningReviewPromptDateIso == LocalDate.now().toString()
                    ) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                }

                if (type == ReminderScheduler.TYPE_TIMETABLE_CLASS && entityId > 0L) {
                    val db = ExecutingDatabase.getInstance(context)
                    val fieldProtector = SelectiveFieldProtector()
                    val batches = db.timetableDao().getAllBatches().map(fieldProtector::unprotectTimetableBatch)
                    val entries = db.timetableDao().getAllEntries().map(fieldProtector::unprotectTimetableEntry)
                    val overrides = db.timetableDao().getAllOverrides().map(fieldProtector::unprotectTimetableOverride)
                    val targetDate = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
                    val activeOcc = TimetableScheduleResolver.occurrencesForDate(targetDate, batches, entries, overrides)
                        .firstOrNull { it.entryId == entityId }
                    if (activeOcc == null) {
                        ReminderScheduler.rescheduleAll(context)
                        return@launch
                    }
                }

                runCatching { NotificationChannels.ensureCreated(context) }
                val channelId = when (type) {
                    ReminderScheduler.TYPE_HABIT -> HabitSoundCatalog.resolveChannelIdForHabit(
                        context = context,
                        token = habitSoundToken,
                        vibrate = habitVibrationEnabled
                    )
                    ReminderScheduler.TYPE_MORNING, ReminderScheduler.TYPE_MORNING_SUMMARY, ReminderScheduler.TYPE_TIMETABLE_CLASS -> NotificationChannels.PLANNER_CHANNEL_ID
                    else -> NotificationChannels.REVIEWS_CHANNEL_ID
                }
                val isSilentChannel = channelId == NotificationChannels.HABITS_SILENT_CHANNEL_ID

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    when (type) {
                        ReminderScheduler.TYPE_EVENING_INBOX -> putExtra("navigate_to", "inbox_review")
                        ReminderScheduler.TYPE_TIMETABLE_CLASS -> putExtra("navigate_to", "calendar")
                    }
                }
                val openPi = PendingIntent.getActivity(
                    context,
                    type.hashCode() + entityId.toInt(),
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
                val notifId = (type.hashCode() * 31) + entityId.toInt()
                val soundUri = if (type == ReminderScheduler.TYPE_HABIT) {
                    HabitSoundCatalog.resolvePlayableUriOrFallback(context, habitSoundToken)
                } else {
                    NotificationChannels.reminderSoundUri(context)
                }
                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_executing)
                    .setContentTitle(if (hideDetails && type != ReminderScheduler.TYPE_MORNING_SUMMARY) "EXECUTING" else resolvedTitle)
                    .setContentText(if (hideDetails && type != ReminderScheduler.TYPE_MORNING_SUMMARY) "Scheduled reminder" else resolvedBody)
                    .apply { if (soundUri != null) setSound(soundUri) }
                    .setContentIntent(openPi)
                    .setAutoCancel(true)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setPriority(if (isSilentChannel) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)

                if (hideDetails) {
                    val publicNotif = NotificationCompat.Builder(context, channelId)
                        .setSmallIcon(R.drawable.ic_stat_executing)
                        .setContentTitle("EXECUTING")
                        .setContentText("Scheduled reminder")
                        .setAutoCancel(true)
                        .build()
                    builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setPublicVersion(publicNotif)
                } else {
                    builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                }

                if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                    if (!settings.appLockEnabled) {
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
                    } else {
                        val unlockToCompleteIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("navigate_to", "tasks")
                        }
                        val unlockPi = PendingIntent.getActivity(
                            context,
                            (400_000 + entityId).toInt(),
                            unlockToCompleteIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        builder.addAction(0, "Unlock & Complete", unlockPi)
                    }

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
                if (type == ReminderScheduler.TYPE_HABIT && entityId > 0) {
                    ReminderScheduler.rescheduleHabitReminder(context, entityId)
                } else {
                    ReminderScheduler.rescheduleAll(context)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_COMPLETE_HABIT = "in.evorez.executing.ACTION_COMPLETE_HABIT"
        const val ACTION_SNOOZE = "in.evorez.executing.ACTION_SNOOZE"
        const val ACTION_START_SCHEDULED_FOCUS = "in.evorez.executing.ACTION_START_SCHEDULED_FOCUS"
        const val ACTION_SKIP_SCHEDULED_FOCUS = "in.evorez.executing.ACTION_SKIP_SCHEDULED_FOCUS"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_COMPLETE_HABIT -> {
                        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                        if (habitId > 0) {
                            val db = ExecutingDatabase.getInstance(context)
                            val prefs = PreferencesRepository(context)
                            val snapshot = prefs.getSnapshot()
                            if (snapshot.appLockEnabled && !AppLockManager.isUnlocked.value) {
                                // Keep notification visible with clear unlock feedback instead of silently dismissing.
                                val unlockIntent = Intent(context, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    putExtra("navigate_to", "tasks")
                                    putExtra(MainActivity.EXTRA_LOCK_PROMPT_REASON, "Unlock EXECUTING to complete scheduled tasks.")
                                }
                                val unlockPi = PendingIntent.getActivity(
                                    context,
                                    (400_000 + habitId).toInt(),
                                    unlockIntent,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                                val channelId = NotificationChannels.HABITS_CHANNEL_ID
                                val feedbackNotif = NotificationCompat.Builder(context, channelId)
                                    .setSmallIcon(R.drawable.ic_stat_executing)
                                    .setContentTitle("EXECUTING Locked")
                                    .setContentText("Unlock EXECUTING to complete this task.")
                                    .setContentIntent(unlockPi)
                                    .setAutoCancel(true)
                                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                                    .build()
                                if (notifId != -1) {
                                    NotificationManagerCompat.from(context).notify(notifId, feedbackNotif)
                                }
                                return@launch
                            }
                            if (notifId != -1) {
                                NotificationManagerCompat.from(context).cancel(notifId)
                            }
                            val highest = snapshot.streakHighestObservedDateIso
                                .takeIf { it.isNotBlank() }
                                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            val habit = db.habitDao().getHabit(habitId) ?: return@launch
                            val repo = ExecutingRepository(db)
                            val todayIso = LocalDate.now().toString()
                            val outcome = repo.setHabitExplicitStateGuarded(
                                habitId = habit.id,
                                dateIso = todayIso,
                                state = HabitDayState.COMPLETED,
                                value = habit.targetValue.coerceAtLeast(1.0),
                                highestObservedDate = highest,
                                waterCupSizeMl = snapshot.waterCupSizeMl
                            )
                            if (outcome.applied) {
                                prefs.recordObservedDateIfHigher(todayIso)
                                `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.onHabitChangedExternally(
                                    context = context,
                                    db = db,
                                    prefs = prefs,
                                    habitId = habit.id,
                                    dateIso = todayIso,
                                    completedNow = true
                                )
                            }
                            ReminderScheduler.rescheduleHabitReminder(context, habit.id)
                            WidgetRefresher.refreshForDomains(context, setOf(WidgetRefreshDomain.HABITS))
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
                    ACTION_START_SCHEDULED_FOCUS -> {
                        if (notifId != -1) {
                            NotificationManagerCompat.from(context).cancel(notifId)
                        }
                        val prefs = PreferencesRepository(context)
                        val snapshot = prefs.getSnapshot()
                        if (snapshot.appLockEnabled && !AppLockManager.isUnlocked.value) {
                            val unlockIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra("navigate_to", "focus")
                                putExtra(MainActivity.EXTRA_LOCK_PROMPT_REASON, "Unlock EXECUTING to start your scheduled Focus block.")
                            }
                            runCatching { context.startActivity(unlockIntent) }
                            return@launch
                        }
                        if (!snapshot.activeFocusRunning && snapshot.activeFocusAccumulatedMs <= 0L) {
                            val profileId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_PROFILE_ID).orEmpty()
                            val ruleId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID).orEmpty()
                            val profiles = FocusStoreCodec.decodeProfiles(snapshot.focusProfilesJson)
                            val rules = FocusStoreCodec.decodeSchedules(snapshot.focusSchedulesJson)
                            val rule = rules.firstOrNull { it.id == ruleId }
                            val profile = profiles.firstOrNull { it.id == profileId }
                                ?: FocusProtectionRuntime.activeProfileFor(snapshot)
                            val startResult = FocusSessionCoordinator.startOrResume(
                                context = context,
                                mode = profile.mode,
                                phase = `in`.evorez.executing.domain.model.FocusSessionPhase.WORK,
                                plannedSeconds = if (profile.mode == `in`.evorez.executing.domain.model.FocusModeType.STOPWATCH) 0 else profile.durationMinutes * 60,
                                label = rule?.label?.ifBlank { profile.name } ?: profile.name,
                                profile = profile
                            )
                            if (!startResult.foregroundStarted) {
                                FocusSessionCoordinator.pause(context)
                                val openIntent = Intent(context, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    putExtra("navigate_to", "focus")
                                }
                                runCatching { context.startActivity(openIntent) }
                            }
                        }
                    }
                    ACTION_SKIP_SCHEDULED_FOCUS -> {
                        if (notifId != -1) {
                            NotificationManagerCompat.from(context).cancel(notifId)
                        }
                        val ruleId = intent.getStringExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID).orEmpty()
                        val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_DATE_ISO) ?: LocalDate.now().toString()
                        val date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
                        if (ruleId.isNotBlank()) {
                            val prefs = PreferencesRepository(context)
                            val skipKey = FocusScheduleEngine.skipKey(ruleId, date)
                            prefs.update { cur ->
                                cur.copy(
                                    focusSkippedScheduleKeys = (cur.focusSkippedScheduleKeys + skipKey).toList().takeLast(200).toSet()
                                )
                            }
                            ReminderScheduler.rescheduleFocusSchedules(context)
                        }
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}

class BootTimezoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!isSupportedAction(intent.action)) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Recover timer state / deadline alarms safely without silently enabling Accessibility/sensitive guards
                FocusSessionCoordinator.recoverOnStart(context)
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    val prefsBoot = PreferencesRepository(context)
                    val curSnap = prefsBoot.getSnapshot()
                    val decodedRoutine = `in`.evorez.executing.domain.engine.GuidedRoutineEngine.decodeState(curSnap.guidedRoutineStateJson)
                    if (decodedRoutine != null &&
                        (decodedRoutine.phase == `in`.evorez.executing.domain.engine.GuidedRoutinePhase.RUNNING_STEP ||
                            decodedRoutine.phase == `in`.evorez.executing.domain.engine.GuidedRoutinePhase.TRANSITION_COUNTDOWN)
                    ) {
                        val paused = `in`.evorez.executing.domain.engine.GuidedRoutineEngine.pause(
                            decodedRoutine,
                            android.os.SystemClock.elapsedRealtime(),
                            System.currentTimeMillis()
                        )
                        prefsBoot.update {
                            it.copy(
                                guidedRoutineStateJson = `in`.evorez.executing.domain.engine.GuidedRoutineEngine.encodeState(paused)
                            )
                        }
                    }
                }
                ReminderScheduler.rescheduleAll(context, force = true)
                ReminderScheduler.rescheduleFocusSchedules(context)
                val prefs = PreferencesRepository(context)
                val snap = prefs.getSnapshot()
                val hasActiveLimits = snap.focusProtectionEnabled &&
                    `in`.evorez.executing.domain.engine.FocusStoreCodec.decodeAppLimits(snap.focusAppLimitsJson)
                        .any { it.enabled && !it.paused }
                `in`.evorez.executing.platform.focus.FocusUsageSyncWorker.syncSchedule(
                    context,
                    hasActiveLimits && `in`.evorez.executing.platform.focus.FocusCapabilities.hasUsageStatsPermission(context)
                )
                `in`.evorez.executing.platform.export.MarkdownExportWorker.syncSchedule(context, snap)
                WidgetRefresher.refreshAll(context)
                WidgetRefreshScheduler.scheduleNextMidnightRefresh(context, forceReplace = true)
                // Sprint 1 (§Change 2): a reboot or an app update must never silently drop the
                // scheduled cloud backup. WorkManager persists work, but it can be lost (battery
                // optimiser, force-stop, OEM cleaner) and the eligibility inputs may have changed,
                // so re-derive the per-account schedule from persisted settings on every boot and
                // after every package replacement.
                runCatching { `in`.evorez.executing.data.cloud.CloudBackupScheduler.reconcileSchedule(context, snap) }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val ACTION_EXACT_ALARM_PERMISSION_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_EXACT_ALARM_PERMISSION_CHANGED
        )

        internal fun isSupportedAction(action: String?): Boolean =
            action != null && action in ALLOWED_ACTIONS
    }
}

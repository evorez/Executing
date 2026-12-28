package `in`.evorez.executing.platform.notifications

import `in`.evorez.executing.core.BackgroundWork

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
object ReminderScheduler {
    private const val WORK_SYNC_NAME = "executing_daily_reminder_sync"
    private const val PREFS_SCHEDULED = "executing_scheduled_alarms"
    private const val KEY_ACTIVE_CODES = "active_request_codes"
    private const val KEY_ACTIVE_SIGNATURES = "active_alarm_signatures"
    private val scheduleMutex = Mutex()
    private val fieldProtector = SelectiveFieldProtector()

    const val EXTRA_TYPE = "extra_reminder_type"
    const val EXTRA_ENTITY_ID = "extra_entity_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TIME_LABEL = "extra_time_label"
    const val EXTRA_DATE_ISO = "extra_date_iso"
    const val EXTRA_FOCUS_SESSION_ID = "extra_focus_session_id"
    const val EXTRA_FOCUS_RULE_ID = "extra_focus_rule_id"
    const val EXTRA_FOCUS_PROFILE_ID = "extra_focus_profile_id"
    const val EXTRA_FOCUS_TRIGGER_MIN = "extra_focus_trigger_min"

    const val TYPE_HABIT = "habit"
    const val TYPE_ALARM = "alarm"
    const val TYPE_DEBRIEF = "debrief"
    const val TYPE_MORNING = "morning"
    const val TYPE_MORNING_SUMMARY = "morning_summary"
    const val TYPE_AT_RISK_ALERT = "at_risk_alert"
    const val TYPE_WEEKLY = "weekly"
    const val TYPE_EVENING_INBOX = "evening_inbox"
    const val TYPE_TIMETABLE_CLASS = "timetable_class"
    const val TYPE_FOCUS_DEADLINE = "focus_deadline"
    const val TYPE_FOCUS_SCHEDULE = "focus_schedule"

    const val FOCUS_DEADLINE_ALARM_CODE = 800_001
    const val FOCUS_SCHEDULE_ALARM_CODE = 800_002

    private data class PlannedAlarm(
        val code: Int,
        val signature: String,
        val schedule: () -> Unit
    )

    private fun computeHabitNextAlarm(
        context: Context,
        habitRaw: HabitEntity,
        habitLogs: Map<String, HabitLogEntity>,
        prefs: AppSettings,
        hasNotifPerm: Boolean,
        now: LocalDateTime,
        today: LocalDate
    ): PlannedAlarm? {
        if (habitRaw.isArchived) return null
        val habit = fieldProtector.unprotectHabit(habitRaw)
        val mode = when {
            habit.reminderMode != ReminderMode.NONE -> habit.reminderMode
            habit.reminderEnabled -> ReminderMode.NOTIFICATION
            else -> ReminderMode.NONE
        }
        if (mode == ReminderMode.NONE) return null

        val enabledForType = if (habit.scheduleType == ScheduleType.ONCE) {
            prefs.plannerRemindersEnabled
        } else {
            prefs.habitRemindersEnabled
        }
        if (!enabledForType) return null
        if (mode == ReminderMode.NOTIFICATION && !hasNotifPerm) return null

        val mins = (habit.reminderTimeMinutes ?: habit.startTimeMinutes)?.coerceIn(0, 1439) ?: return null
        val triggerTime = LocalTime.of(mins / 60, mins % 60)

        var nextTrigger: LocalDateTime? = null
        var nextDate: LocalDate? = null
        val maxDays = when (habit.scheduleType) {
            ScheduleType.ONCE -> 365
            ScheduleType.YEARLY -> 370
            else -> 60
        }
        for (offset in 0..maxDays) {
            val candidateDate = today.plusDays(offset.toLong())
            if (!HabitScheduleEngine.isScheduledOn(habit, candidateDate)) continue
            val candidateDt = if (habit.scheduleType == ScheduleType.HOURLY) {
                val stepHours = habit.intervalDays.coerceIn(1, 12)
                var slotMin = mins
                var found: LocalDateTime? = null
                while (slotMin < 24 * 60) {
                    val dt = LocalDateTime.of(candidateDate, LocalTime.of(slotMin / 60, slotMin % 60))
                    if (dt.isAfter(now)) {
                        found = dt
                        break
                    }
                    slotMin += stepHours * 60
                }
                found ?: continue
            } else {
                val dt = LocalDateTime.of(candidateDate, triggerTime)
                if (!dt.isAfter(now)) continue
                dt
            }

            val log = habitLogs[candidateDate.toString()]
            val state = HabitScheduleEngine.resolveDayState(habit, candidateDate, log, today)
            if (state == HabitDayState.COMPLETED || state == HabitDayState.INTENTIONALLY_SKIPPED) {
                continue
            }

            nextTrigger = candidateDt
            nextDate = candidateDate
            break
        }

        if (nextTrigger == null || nextDate == null) return null

        val triggerMs = nextTrigger
            .withSecond(0)
            .withNano(0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val code = (100_000 + habit.id).toInt()
        val timeLabel = formatTime12Hour(nextTrigger.hour * 60 + nextTrigger.minute)
        val dateStr = nextDate.toString()

        return if (mode == ReminderMode.ALARM) {
            val sig = "ALARM|$triggerMs|${habit.name}|$timeLabel|$dateStr"
            PlannedAlarm(code, sig) {
                scheduleAlarmClock(
                    context = context,
                    requestCode = code,
                    triggerAtMillis = triggerMs,
                    habitId = habit.id,
                    title = habit.name,
                    timeLabel = timeLabel,
                    dateIso = dateStr
                )
            }
        } else {
            val taskDesc = habit.description.trim()
            val bodyText = if (taskDesc.isNotEmpty()) "$timeLabel · $taskDesc" else timeLabel
            val sig = "NOTIF|$triggerMs|${habit.name}|$bodyText|$dateStr"
            PlannedAlarm(code, sig) {
                scheduleNotificationAt(
                    context = context,
                    requestCode = code,
                    triggerAtMillis = triggerMs,
                    type = TYPE_HABIT,
                    entityId = habit.id,
                    title = habit.name,
                    body = bodyText,
                    dateIso = dateStr
                )
            }
        }
    }

    suspend fun rescheduleHabitReminder(context: Context, habitId: Long) {
        if (habitId <= 0L) return
        rescheduleHabitReminders(context, setOf(habitId))
    }

    suspend fun rescheduleHabitReminders(context: Context, habitIds: Set<Long>) {
        if (habitIds.isEmpty()) return
        scheduleMutex.withLock {
            runCatching { NotificationChannels.ensureCreated(context) }
            val prefs = PreferencesRepository(context).getSnapshot()
            if (!prefs.notificationsEnabled) {
                runCatching { cancelAllScheduledAlarms(context) }
                saveScheduledSignatures(context, emptyMap())
                return@withLock
            }

            val db = ExecutingDatabase.getInstance(context)
            val hasNotifPerm = NotificationChannels.hasNotificationPermission(context)
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val todayIso = today.toString()

            val currentSigs = loadScheduledSignatures(context).toMutableMap()
            for (habitId in habitIds) {
                if (habitId <= 0L) continue
                val code = (100_000 + habitId).toInt()
                val habit = runCatching { db.habitDao().getHabit(habitId) }.getOrNull()
                if (habit != null && !habit.isArchived && habit.reminderEnabled) {
                    runCatching {
                        HabitSoundCatalog.resolveChannelIdForHabit(
                            context = context,
                            token = habit.reminderSoundUri,
                            vibrate = habit.reminderVibrationEnabled
                        )
                    }
                }
                val logsMap = if (habit != null && !habit.isArchived) {
                    runCatching { db.habitLogDao().getLogsForHabitFromDate(habitId, todayIso) }
                        .getOrDefault(emptyList())
                        .associateBy { it.dateIso }
                } else {
                    emptyMap()
                }
                val planned = habit?.let {
                    computeHabitNextAlarm(context, it, logsMap, prefs, hasNotifPerm, now, today)
                }
                if (planned == null) {
                    if (currentSigs.remove(code) != null) {
                        cancelAlarmCode(context, code)
                    }
                } else if (currentSigs[code] != planned.signature) {
                    runCatching { planned.schedule() }
                    currentSigs[code] = planned.signature
                }
            }
            saveScheduledSignatures(context, currentSigs)
        }
    }

    suspend fun rescheduleAll(context: Context, force: Boolean = false) {
        scheduleMutex.withLock {
            runCatching { NotificationChannels.ensureCreated(context) }
            val prefs = PreferencesRepository(context).getSnapshot()
            val db = ExecutingDatabase.getInstance(context)

            if (!prefs.notificationsEnabled) {
                runCatching { cancelAllScheduledAlarms(context) }
                saveScheduledSignatures(context, emptyMap())
                runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_SYNC_NAME) }
                return@withLock
            }

            val hasNotifPerm = NotificationChannels.hasNotificationPermission(context)
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val plannedByCode = LinkedHashMap<Int, PlannedAlarm>()

            runCatching {
                val reminderHabits = db.habitDao().getHabitsWithReminders()
                HabitSoundCatalog.syncHabitChannels(context, reminderHabits)
                val logsFromTodayByHabit = db.habitLogDao().getLogsFromDate(today.toString()).groupBy { it.habitId }
                reminderHabits.forEach { habit ->
                    val habitLogs = logsFromTodayByHabit[habit.id].orEmpty().associateBy { it.dateIso }
                    val planned = computeHabitNextAlarm(context, habit, habitLogs, prefs, hasNotifPerm, now, today)
                    if (planned != null) {
                        plannedByCode[planned.code] = planned
                    }
                }
            }

            if (hasNotifPerm && prefs.dailyDebriefReminderEnabled) {
                val safeMin = prefs.dailyDebriefTimeMinutes.coerceIn(0, 1439)
                var target = LocalDateTime.of(today, LocalTime.of(safeMin / 60, safeMin % 60))
                if (!target.isAfter(now)) target = target.plusDays(1)
                val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val title = "Daily Debrief"
                val body = "Take 2 minutes to capture what went well today."
                val dateIso = target.toLocalDate().toString()
                plannedByCode[300_001] = PlannedAlarm(300_001, "DEBRIEF|$triggerMs|$title|$body|$dateIso") {
                    scheduleNotificationAt(context, 300_001, triggerMs, TYPE_DEBRIEF, -1L, title, body, dateIso)
                }
            }

            if (hasNotifPerm && prefs.morningPlanningReminderEnabled) {
                val safeMin = prefs.morningPlanningTimeMinutes.coerceIn(0, 1439)
                var target = LocalDateTime.of(today, LocalTime.of(safeMin / 60, safeMin % 60))
                if (!target.isAfter(now)) target = target.plusDays(1)
                val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val title = "Plan Today's Top 3"
                val body = "A fresh page. Set your priorities for today."
                val dateIso = target.toLocalDate().toString()
                plannedByCode[300_002] = PlannedAlarm(300_002, "MORNING|$triggerMs|$title|$body|$dateIso") {
                    scheduleNotificationAt(context, 300_002, triggerMs, TYPE_MORNING, -1L, title, body, dateIso)
                }
            }

            if (hasNotifPerm && prefs.morningSummaryEnabled) {
                val safeMin = prefs.morningSummaryTimeMinutes.coerceIn(0, 1439)
                var target = LocalDateTime.of(today, LocalTime.of(safeMin / 60, safeMin % 60))
                if (!target.isAfter(now)) target = target.plusDays(1)
                val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val dateIso = target.toLocalDate().toString()
                plannedByCode[300_005] = PlannedAlarm(300_005, "MORNING_SUMMARY|$triggerMs|$dateIso") {
                    scheduleNotificationAt(context, 300_005, triggerMs, TYPE_MORNING_SUMMARY, -1L, "Morning Summary", "", dateIso)
                }
            }

            if (hasNotifPerm && prefs.atRiskPredictorAlertsEnabled) {
                var target = LocalDateTime.of(today, LocalTime.of(17, 30))
                if (!target.isAfter(now)) target = target.plusDays(1)
                val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val dateIso = target.toLocalDate().toString()
                plannedByCode[300_006] = PlannedAlarm(300_006, "AT_RISK|$triggerMs|$dateIso") {
                    scheduleNotificationAt(context, 300_006, triggerMs, TYPE_AT_RISK_ALERT, -1L, "Habit Check-In", "", dateIso)
                }
            }

            if (hasNotifPerm && prefs.weeklyReviewReminderEnabled) {
                val dayVal = prefs.weeklyReviewDayOfWeek.coerceIn(1, 7)
                val safeMin = prefs.weeklyReviewTimeMinutes.coerceIn(0, 1439)
                var target = LocalDateTime.of(today, LocalTime.of(safeMin / 60, safeMin % 60))
                while (target.dayOfWeek.value != dayVal || !target.isAfter(now)) {
                    target = target.plusDays(1)
                }
                val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val title = "Weekly Execution Review"
                val body = "Review this week's consistency and set next week's priorities."
                val dateIso = target.toLocalDate().toString()
                plannedByCode[300_003] = PlannedAlarm(300_003, "WEEKLY|$triggerMs|$title|$body|$dateIso") {
                    scheduleNotificationAt(context, 300_003, triggerMs, TYPE_WEEKLY, -1L, title, body, dateIso)
                }
            }

            if (hasNotifPerm && prefs.eveningInboxReviewEnabled) {
                val inboxCount = runCatching { db.inboxDao().getAllItems().size }.getOrDefault(0)
                if (inboxCount > 0) {
                    val safeTotalMin = prefs.eveningInboxReviewTimeMinutes.coerceIn(0, 1439)
                    val safeHour = safeTotalMin / 60
                    val safeMin = safeTotalMin % 60
                    var target = LocalDateTime.of(today, LocalTime.of(safeHour, safeMin))
                    if (!target.isAfter(now)) target = target.plusDays(1)
                    val triggerMs = target.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val title = "Evening Inbox Review"
                    val body = "$inboxCount unscheduled thought${if (inboxCount == 1) "" else "s"} waiting in Brain Dump."
                    val dateIso = target.toLocalDate().toString()
                    plannedByCode[300_004] = PlannedAlarm(300_004, "EVENING_INBOX|$triggerMs|$inboxCount|$dateIso") {
                        scheduleNotificationAt(context, 300_004, triggerMs, TYPE_EVENING_INBOX, -1L, title, body, dateIso)
                    }
                }
            }

            if (hasNotifPerm && prefs.plannerRemindersEnabled) {
                runCatching {
                    val batches = db.timetableDao().getAllBatches().map(fieldProtector::unprotectTimetableBatch)
                    val entries = db.timetableDao().getAllEntries().map(fieldProtector::unprotectTimetableEntry)
                    val overrides = db.timetableDao().getAllOverrides().map(fieldProtector::unprotectTimetableOverride)
                    val entryById = entries.associateBy { it.id }

                    for (entry in entries) {
                        if (!entry.reminderEnabled || entry.isPaused) continue
                        var plannedClass: PlannedAlarm? = null
                        for (offset in 0L..14L) {
                            val candidateDate = today.plusDays(offset)
                            val occs = TimetableScheduleResolver.occurrencesForDate(candidateDate, batches, listOf(entry), overrides)
                            val occ = occs.firstOrNull() ?: continue
                            val remindMin = (occ.startMinutes - entry.reminderOffsetMinutes.coerceIn(0, 120)).coerceIn(0, 1439)
                            val candidateDt = LocalDateTime.of(candidateDate, LocalTime.of(remindMin / 60, remindMin % 60))
                            if (!candidateDt.isAfter(now)) continue
                            val triggerMs = candidateDt.withSecond(0).withNano(0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            val code = (600_000 + (entry.id % 90_000L)).toInt()
                            val startFormatted = formatTime12Hour(occ.startMinutes)
                            val body = buildString {
                                append(startFormatted)
                                if (occ.room.isNotBlank()) append(" · ${occ.room}")
                            }
                            val dateIso = candidateDate.toString()
                            plannedClass = PlannedAlarm(code, "TT|$triggerMs|${occ.subject}|$body|$dateIso") {
                                scheduleNotificationAt(context, code, triggerMs, TYPE_TIMETABLE_CLASS, entry.id, occ.subject, body, dateIso)
                            }
                            break
                        }
                        if (plannedClass != null && entryById.containsKey(entry.id)) {
                            plannedByCode[plannedClass.code] = plannedClass
                        }
                    }
                }
            }

            val prevSignatures = loadScheduledSignatures(context)
            val nextSignatures = plannedByCode.mapValues { it.value.signature }
            val diff = PlatformRefreshPolicy.diffAlarmSignatures(
                previousSignatures = prevSignatures,
                nextSignatures = nextSignatures,
                force = force || prevSignatures.isEmpty()
            )

            diff.codesToCancel.forEach { code ->
                if (code !in diff.codesToSchedule) {
                    cancelAlarmCode(context, code)
                }
            }
            diff.codesToSchedule.forEach { code ->
                runCatching { plannedByCode[code]?.schedule?.invoke() }
            }

            saveScheduledSignatures(context, nextSignatures)

            rescheduleFocusSchedulesLocked(context, prefs, hasNotifPerm)

            runCatching {
                val syncRequest = PeriodicWorkRequestBuilder<ReminderSyncWorker>(12, TimeUnit.HOURS).build()
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_SYNC_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    syncRequest
                )
            }
        }
    }

    fun scheduleFocusDeadlineAlarm(
        context: Context,
        triggerAtMillis: Long,
        sessionId: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_FOCUS_DEADLINE)
            putExtra(EXTRA_FOCUS_SESSION_ID, sessionId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            FOCUS_DEADLINE_ALARM_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 500L)
        runCatching {
            if (NotificationChannels.canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
            }
        }
    }

    fun cancelFocusDeadlineAlarm(context: Context) {
        cancelAlarmCode(context, FOCUS_DEADLINE_ALARM_CODE)
    }

    suspend fun rescheduleFocusSchedules(context: Context) {
        scheduleMutex.withLock {
            runCatching { NotificationChannels.ensureCreated(context) }
            val prefs = PreferencesRepository(context).getSnapshot()
            val hasNotifPerm = NotificationChannels.hasNotificationPermission(context)
            rescheduleFocusSchedulesLocked(context, prefs, hasNotifPerm)
        }
    }

    private fun rescheduleFocusSchedulesLocked(
        context: Context,
        prefs: AppSettings,
        hasNotifPerm: Boolean
    ) {
        val rules = FocusStoreCodec.decodeSchedules(prefs.focusSchedulesJson)
        val next = if (hasNotifPerm) {
            FocusScheduleEngine.nextScheduledOccurrence(
                rules = rules,
                skippedKeys = prefs.focusSkippedScheduleKeys,
                now = java.time.ZonedDateTime.now()
            )
        } else {
            null
        }
        if (next == null) {
            cancelAlarmCode(context, FOCUS_SCHEDULE_ALARM_CODE)
            return
        }
        val (rule, triggerAt, _) = next
        val triggerMs = triggerAt.withSecond(0).withNano(0).toInstant().toEpochMilli()
        val triggerMin = triggerMs / 60_000L
        val profiles = FocusStoreCodec.decodeProfiles(prefs.focusProfilesJson)
        val profile = profiles.firstOrNull { it.id == rule.profileId }
        val startFormatted = formatTime12Hour(rule.startMinutes)
        val endFormatted = formatTime12Hour(rule.endMinutes % 1440)
        val body = buildString {
            append(profile?.name ?: "Focus")
            append(" · ")
            append(startFormatted)
            append("–")
            append(endFormatted)
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_FOCUS_SCHEDULE)
            putExtra(EXTRA_FOCUS_RULE_ID, rule.id)
            putExtra(EXTRA_FOCUS_PROFILE_ID, rule.profileId)
            putExtra(EXTRA_FOCUS_TRIGGER_MIN, triggerMin)
            putExtra(EXTRA_TITLE, rule.label.ifBlank { "Scheduled Focus" })
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_DATE_ISO, triggerAt.toLocalDate().toString())
        }
        val pi = PendingIntent.getBroadcast(
            context,
            FOCUS_SCHEDULE_ALARM_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (NotificationChannels.canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            }
        }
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
        scheduleNotificationAt(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = triggerMs,
            type = type,
            entityId = entityId,
            title = title,
            body = body,
            dateIso = LocalDate.now().toString()
        )
    }

    fun scheduleAlarmSnooze(
        context: Context,
        habitId: Long,
        title: String,
        timeLabel: String,
        dateIso: String,
        delayMinutes: Long = 10
    ) {
        val triggerMs = System.currentTimeMillis() + Duration.ofMinutes(delayMinutes).toMillis()
        val code = (700_000 + habitId.coerceAtLeast(1L)).toInt()
        scheduleAlarmClock(
            context = context,
            requestCode = code,
            triggerAtMillis = triggerMs,
            habitId = habitId,
            title = title,
            timeLabel = timeLabel,
            dateIso = dateIso
        )
    }

    private fun scheduleAlarmClock(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        habitId: Long,
        title: String,
        timeLabel: String,
        dateIso: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val receiverIntent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_ALARM)
            putExtra(EXTRA_ENTITY_ID, habitId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TIME_LABEL, timeLabel)
            putExtra(EXTRA_DATE_ISO, dateIso)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmRingingService.EXTRA_HABIT_ID, habitId)
            putExtra(AlarmRingingService.EXTRA_TITLE, title)
            putExtra(AlarmRingingService.EXTRA_TIME_LABEL, timeLabel)
            putExtra(AlarmRingingService.EXTRA_DATE_ISO, dateIso)
        }
        val showPi = PendingIntent.getActivity(
            context,
            requestCode + 10_000_000,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            if (NotificationChannels.canScheduleExactAlarms(context)) {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showPi), pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun scheduleNotificationAt(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        entityId: Long,
        title: String,
        body: String,
        dateIso: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_ENTITY_ID, entityId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_DATE_ISO, dateIso)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (NotificationChannels.canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    fun cancelAll(context: Context) {
        runCatching { cancelAllScheduledAlarms(context) }
        runCatching {
            context.getSharedPreferences(PREFS_SCHEDULED, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(WORK_SYNC_NAME) }
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
    }

    private fun cancelAlarmCode(context: Context, code: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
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

    private fun cancelAllScheduledAlarms(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_SCHEDULED, Context.MODE_PRIVATE)
        val storedCodes = prefs.getStringSet(KEY_ACTIVE_CODES, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            .orEmpty()
        (storedCodes + listOf(300_001, 300_002, 300_003, 300_004, 300_005, 300_006)).distinct().forEach { code ->
            cancelAlarmCode(context, code)
        }
    }

    private fun loadScheduledSignatures(context: Context): Map<Int, String> {
        val prefs = context.getSharedPreferences(PREFS_SCHEDULED, Context.MODE_PRIVATE)
        val raw = prefs.getStringSet(KEY_ACTIVE_SIGNATURES, emptySet()).orEmpty()
        return raw.mapNotNull { entry ->
            val sep = entry.indexOf('=')
            if (sep <= 0) null
            else {
                val code = entry.substring(0, sep).toIntOrNull() ?: return@mapNotNull null
                code to entry.substring(sep + 1)
            }
        }.toMap()
    }

    private fun saveScheduledSignatures(context: Context, signatures: Map<Int, String>) {
        context.getSharedPreferences(PREFS_SCHEDULED, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_ACTIVE_CODES, signatures.keys.map { it.toString() }.toSet())
            .putStringSet(KEY_ACTIVE_SIGNATURES, signatures.entries.map { "${it.key}=${it.value}" }.toSet())
            .apply()
    }

    fun isInsideQuietHours(settings: AppSettings, now: LocalDateTime = LocalDateTime.now()): Boolean {
        return QuietHoursAndSummaryEngine.isInsideQuietHours(settings, now)
    }

    fun isInsideQuietHours(settings: AppSettings, nowMinutes: Int): Boolean {
        val base = LocalDate.now().atTime(nowMinutes.coerceIn(0, 1439) / 60, nowMinutes.coerceIn(0, 1439) % 60)
        return QuietHoursAndSummaryEngine.isInsideQuietHours(settings, base)
    }

    /**
     * Sends a single supportive, non-punitive commitment reset notification when enabled,
     * permitted, outside Quiet Hours, and respecting AppLock/privacy notification redaction.
     */
    fun showCommitmentSupportNotification(
        context: Context,
        challenge: `in`.evorez.executing.data.db.CommitmentChallengeEntity,
        settings: AppSettings
    ): Boolean {
        if (!settings.notificationsEnabled || !settings.commitmentsGlobalEnabled) return false
        if (isInsideQuietHours(settings)) return false
        if (!NotificationChannels.hasNotificationPermission(context)) return false
        val hasPostNotifPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasPostNotifPermission) return false

        runCatching { NotificationChannels.ensureCreated(context) }
        val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
        val title = if (hideDetails) "EXECUTING" else "Gentle Reset: ${challenge.habitNameSnapshot}"
        val body = if (hideDetails) {
            "A supportive reset step is waiting for you."
        } else {
            challenge.commitmentText
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "tasks")
        }
        val notifId = (720_000L + (challenge.id.coerceAtLeast(1L) % 50_000L)).toInt()
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.HABITS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_executing)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(if (hideDetails) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
            true
        }.getOrDefault(false)
    }
}

class ReminderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // Nothing is rescheduled while signed out: the workspace that owned those reminders is
        // not bound, so a reboot with no session must not touch any data.
        if (!SessionWorkspaceBinder.isBound(applicationContext)) {
            return Result.success()
        }
        ReminderScheduler.rescheduleAll(applicationContext)
        return Result.success()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        BackgroundWork.launch {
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

        BackgroundWork.launch {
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
        BackgroundWork.launch {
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

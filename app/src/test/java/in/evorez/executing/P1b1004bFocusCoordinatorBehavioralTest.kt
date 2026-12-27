package `in`.evorez.executing

import `in`.evorez.executing.ui.savePlannerBlock
import `in`.evorez.executing.ui.*
import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.FocusAnalyticsEngine
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.notifications.NotificationActionReceiver
import `in`.evorez.executing.platform.notifications.ReminderReceiver
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
class P1b1004bFocusCoordinatorBehavioralTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        context = app
        db = ExecutingDatabase.getInstance(context)
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(context)
        prefs.update { AppSettings() }
        FocusProtectionRuntime.clearAllowances()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() = runBlocking {
        context.stopService(Intent(context, FocusForegroundService::class.java))
        FocusProtectionRuntime.clearAllowances()
        prefs.update { AppSettings() }
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 5_000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(25L)
        }
        fail("Timed out waiting for asynchronous Focus state transition")
    }

    @Test
    fun `notification End persists elapsed session at or above 10s threshold and ignores sub-10s taps`() = runBlocking {
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(300_000L)

        // 1) Notification End after 180s persists an uncompleted session cleanly via FocusForegroundService.ACTION_END
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            label = "Notification End Session",
            nowEpochMs = nowEpoch - 180_000L,
            nowMonoMs = nowMono - 180_000L
        )
        val endIntent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_END
        }
        val serviceController = Robolectric.buildService(FocusForegroundService::class.java, endIntent)
            .create()
            .startCommand(0, 1)

        awaitUntil {
            !prefs.getSnapshot().activeFocusRunning &&
                db.focusSessionDao().getAllSessions().isNotEmpty()
        }
        serviceController.destroy()

        val afterEnd = prefs.getSnapshot()
        assertFalse(afterEnd.activeFocusRunning)
        assertEquals("", afterEnd.activeFocusSessionId)
        val persisted = db.focusSessionDao().getAllSessions()
        assertEquals(1, persisted.size)
        assertFalse(persisted.first().completed)
        assertTrue(persisted.first().elapsedSeconds >= 180)

        // 2) Sub-10-second accidental stop (< MIN_PERSIST_ELAPSED_SECONDS) is discarded without polluting history
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 900,
            label = "Accidental Tap",
            nowEpochMs = System.currentTimeMillis() - 5_000L,
            nowMonoMs = SystemClock.elapsedRealtime() - 5_000L
        )
        val shortResult = FocusSessionCoordinator.finalizeSession(
            context = context,
            completed = false,
            updateLinkedHabit = true,
            emitCompletionAlert = false,
            cancelScheduledAutoContinue = true
        )
        assertTrue(shortResult.finalized)
        assertFalse(shortResult.inserted)
        assertEquals(1, db.focusSessionDao().getAllSessions().size)
    }

    @Test
    fun `emergency exit persists valid progress logs interruption and cancels auto-continue`() = runBlocking {
        val todayIso = LocalDate.now().toString()
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Deep Reading",
                type = HabitType.DURATION,
                targetValue = 30.0,
                unit = "min",
                startDateIso = todayIso
            )
        )
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(300_000L)

        val strictProfile = FocusProfile(
            id = "strict_guard",
            name = "Strict Guard",
            blockerMode = FocusBlockerMode.STRICT,
            autoStartBreaks = true
        )
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            linkedHabitId = habitId,
            label = "Strict Sprint",
            profile = strictProfile,
            nowEpochMs = nowEpoch - 150_000L,
            nowMonoMs = nowMono - 150_000L
        )

        val ev = FocusProtectionRuntime.buildInterruptionEvent(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            actionTaken = "emergency_exit",
            note = "Strict mode emergency exit"
        )
        val result = FocusSessionCoordinator.finalizeSession(
            context = context,
            completed = false,
            updateLinkedHabit = true,
            completeLinkedTask = false,
            emitCompletionAlert = false,
            cancelScheduledAutoContinue = true,
            appendInterruption = ev
        )

        assertTrue(result.finalized)
        assertTrue(result.inserted)
        assertFalse(result.completed)
        assertFalse(result.autoStartedNext)
        assertTrue(result.elapsedSeconds >= 150)

        val snap = prefs.getSnapshot()
        assertFalse(snap.activeFocusRunning)
        val interruptions = FocusStoreCodec.decodeInterruptions(snap.focusInterruptionsJson)
        assertEquals(1, interruptions.size)
        assertEquals("emergency_exit", interruptions.first().actionTaken)

        val log = db.habitLogDao().getLog(habitId, todayIso)
        assertNotNull(log)
        assertEquals(HabitDayState.PARTIALLY_COMPLETED, log!!.state)
        assertEquals(2.0, log.recordedValue, 0.01)
    }

    @Test
    fun `concurrent and duplicate finalization persists once and startOrResume preserves prior session`() = runBlocking {
        val todayIso = LocalDate.now().toString()
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Algorithm Practice",
                type = HabitType.DURATION,
                targetValue = 60.0,
                unit = "min",
                startDateIso = todayIso
            )
        )
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(1_000_000L)

        val started = FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1800,
            linkedHabitId = habitId,
            label = "Algorithms",
            nowEpochMs = nowEpoch - 900_000L,
            nowMonoMs = nowMono - 900_000L
        )

        val results = (1..8).map {
            async(Dispatchers.Default) {
                FocusSessionCoordinator.finalizeSession(
                    context = context,
                    completed = true,
                    updateLinkedHabit = true,
                    emitCompletionAlert = false,
                    expectedSessionId = started.sessionId
                )
            }
        }.awaitAll()

        assertEquals(1, results.count { it.inserted })
        assertEquals(7, results.count { it.alreadyFinalized })
        assertEquals(1, db.focusSessionDao().getAllSessions().size)
        val log = db.habitLogDao().getLog(habitId, todayIso)!!
        assertEquals(15.0, log.recordedValue, 0.2)

        // Starting a different session while an active session already holds >= 10s must persist the prior session
        val t2Epoch = System.currentTimeMillis()
        val t2Mono = SystemClock.elapsedRealtime().coerceAtLeast(1_000_000L)
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1200,
            label = "First Unfinished",
            nowEpochMs = t2Epoch - 90_000L,
            nowMonoMs = t2Mono - 90_000L
        )
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            label = "Second Replacement",
            nowEpochMs = t2Epoch,
            nowMonoMs = t2Mono
        )

        val all = db.focusSessionDao().getAllSessions()
        assertEquals(2, all.size)
        assertTrue(all.any { it.label == "First Unfinished" && !it.completed && it.elapsedSeconds >= 90 })
    }

    @Test
    fun `background countdown deadline caps elapsed time at planned duration while stopwatch stays uncapped`() = runBlocking {
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(3_000_000L)

        // Backgrounded 25m Pomodoro overrun by 10m (2100s elapsed vs 1500s planned)
        val started = FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            label = "Overrun Pomodoro",
            nowEpochMs = nowEpoch - 2_100_000L,
            nowMonoMs = nowMono - 2_100_000L
        )

        val deadlineIntent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_TYPE, ReminderScheduler.TYPE_FOCUS_DEADLINE)
            putExtra(ReminderScheduler.EXTRA_FOCUS_SESSION_ID, started.sessionId)
        }
        ReminderReceiver().onReceive(context, deadlineIntent)

        awaitUntil {
            db.focusSessionDao().getAllSessions().isNotEmpty() &&
                prefs.getSnapshot().activeFocusPhase == FocusSessionPhase.SHORT_BREAK.name
        }

        val cappedSession = db.focusSessionDao().getAllSessions().first()
        assertTrue(cappedSession.completed)
        assertEquals(1500, cappedSession.elapsedSeconds)

        // Clean up auto-started break before next test
        FocusSessionCoordinator.finalizeSession(
            context = context,
            completed = false,
            updateLinkedHabit = false,
            emitCompletionAlert = false,
            cancelScheduledAutoContinue = true
        )

        // Stopwatch remains open-ended (uncapped)
        assertEquals(2100, FocusTimerEngine.computeCappedElapsedSeconds(FocusModeType.STOPWATCH, 0, 2_100_000L))
    }

    @Test
    fun `interrupted session recovery replays pending fallback and finalizes expired active session`() = runBlocking {
        val todayIso = LocalDate.now().toString()
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "System Design",
                type = HabitType.DURATION,
                targetValue = 45.0,
                unit = "min",
                startDateIso = todayIso
            )
        )
        val blockId = repo.savePlannerBlock(
            PlannerBlockEntity(
                dateIso = todayIso,
                title = "Design Block",
                startMinutes = 9 * 60,
                endMinutes = 10 * 60
            )
        )

        // Scenario A: Pending buffered session payload from a failed DB write
        val pendingPayload = FocusSessionCoordinator.PendingFocusSessionPayload(
            sessionId = "pending-1",
            dateIso = todayIso,
            mode = FocusModeType.COUNTDOWN.name,
            phase = FocusSessionPhase.WORK.name,
            plannedSeconds = 1200,
            elapsedSeconds = 1200,
            startedAtMillis = 1_700_000_000_000L,
            endedAtMillis = 1_700_001_200_000L,
            completed = true,
            linkedHabitId = habitId,
            linkedBlockId = blockId,
            label = "Buffered Session",
            updateLinkedHabit = true,
            completeLinkedTask = false,
            completeLinkedBlock = true
        )
        val encodedPending = Json { encodeDefaults = true }.encodeToString(pendingPayload)

        // Scenario B: Expired running countdown surviving process death
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(3_000_000L)
        prefs.update {
            it.copy(
                focusPendingSessionJson = encodedPending,
                activeFocusRunning = true,
                activeFocusSessionId = "expired-after-kill",
                activeFocusMode = FocusModeType.COUNTDOWN.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = 900,
                activeFocusStartEpochMs = nowEpoch - 1_300_000L,
                activeFocusElapsedRealtimeMs = nowMono - 1_300_000L,
                activeFocusSessionAnchorMs = nowEpoch - 1_300_000L,
                activeFocusLabel = "Expired Countdown"
            )
        }

        FocusSessionCoordinator.recoverOnStart(context)

        val snap = prefs.getSnapshot()
        assertEquals("", snap.focusPendingSessionJson)
        assertFalse(snap.activeFocusRunning)

        val sessions = db.focusSessionDao().getAllSessions()
        assertEquals(2, sessions.size)
        val buffered = sessions.first { it.label == "Buffered Session" }
        assertEquals(1200, buffered.elapsedSeconds)
        val expired = sessions.first { it.label == "Expired Countdown" }
        assertEquals(900, expired.elapsedSeconds)
        assertTrue(expired.completed)

        val habitLog = db.habitLogDao().getLog(habitId, todayIso)!!
        assertEquals(20.0, habitLog.recordedValue, 0.01)
        assertTrue(repo.getPlannerBlock(blockId)!!.isCompleted)
    }

    @Test
    fun `linked habit deduplication credits once per WORK interval ignores breaks and preserves partial duration`() = runBlocking {
        val todayIso = LocalDate.now().toString()
        val durationHabitId = repo.saveHabit(
            HabitEntity(
                name = "Writing",
                type = HabitType.DURATION,
                targetValue = 60.0,
                unit = "min",
                startDateIso = todayIso
            )
        )
        val boolHabitId = repo.saveHabit(
            HabitEntity(
                name = "Zero Inbox",
                type = HabitType.BOOLEAN,
                targetValue = 1.0,
                startDateIso = todayIso
            )
        )

        val workStart = 1_765_000_000_000L
        val workSession = FocusSessionEntity(
            dateIso = todayIso,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1800,
            elapsedSeconds = 1800,
            startedAtMillis = workStart,
            endedAtMillis = workStart + 1_800_000L,
            completed = true,
            linkedHabitId = durationHabitId,
            label = "Drafting"
        )
        assertTrue(repo.recordFocusSessionAndCreditHabitOnce(workSession, updateLinkedHabit = true))
        assertFalse(repo.recordFocusSessionAndCreditHabitOnce(workSession, updateLinkedHabit = true))

        val breakSession = workSession.copy(
            phase = FocusSessionPhase.SHORT_BREAK,
            plannedSeconds = 300,
            elapsedSeconds = 300,
            startedAtMillis = workStart + 1_900_000L,
            endedAtMillis = workStart + 2_200_000L
        )
        assertTrue(repo.recordFocusSessionAndCreditHabitOnce(breakSession, updateLinkedHabit = true))

        val durationLog = db.habitLogDao().getLog(durationHabitId, todayIso)!!
        assertEquals(30.0, durationLog.recordedValue, 0.01)
        assertEquals(HabitDayState.PARTIALLY_COMPLETED, durationLog.state)

        // Interrupted BOOLEAN habit does NOT falsely mark complete
        val interruptedBool = FocusSessionEntity(
            dateIso = todayIso,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            elapsedSeconds = 600,
            startedAtMillis = workStart + 3_000_000L,
            endedAtMillis = workStart + 3_600_000L,
            completed = false,
            linkedHabitId = boolHabitId,
            label = "Inbox"
        )
        assertTrue(repo.recordFocusSessionAndCreditHabitOnce(interruptedBool, updateLinkedHabit = true))
        val boolLog = db.habitLogDao().getLog(boolHabitId, todayIso)
        assertNull(boolLog)
    }

    @Test
    fun `scheduled focus triggers once per minute skips cleanly cancels alarm and respects planner block preference`() = runBlocking {
        val futureTime = ZonedDateTime.now().plusMinutes(30)
        val startMin = futureTime.hour * 60 + futureTime.minute
        val endMin = (startMin + 45).coerceAtMost(1440)
        val rule = FocusScheduleRule(
            id = "sched_1",
            label = "Deep Block",
            daysOfWeek = DayOfWeek.entries.map { it.value }.toSet(),
            startMinutes = startMin,
            endMinutes = if (endMin > startMin) endMin else 1440,
            profileId = "deep_work",
            enabled = true
        )
        prefs.update {
            it.copy(
                focusSchedulesJson = FocusStoreCodec.encodeSchedules(listOf(rule)),
                quietHoursEnabled = false
            )
        }

        ReminderScheduler.rescheduleFocusSchedules(context)
        val shadowAlarmManager = Shadows.shadowOf(context.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())

        // Fire TYPE_FOCUS_SCHEDULE twice for same minute -> only prompted once & notification shown
        val triggerMin = futureTime.withSecond(0).withNano(0).toInstant().toEpochMilli() / 60_000L
        val fireIntent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_TYPE, ReminderScheduler.TYPE_FOCUS_SCHEDULE)
            putExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID, rule.id)
            putExtra(ReminderScheduler.EXTRA_FOCUS_PROFILE_ID, rule.profileId)
            putExtra(ReminderScheduler.EXTRA_FOCUS_TRIGGER_MIN, triggerMin)
            putExtra(ReminderScheduler.EXTRA_TITLE, rule.label)
            putExtra(ReminderScheduler.EXTRA_BODY, "Deep Work")
            putExtra(ReminderScheduler.EXTRA_DATE_ISO, futureTime.toLocalDate().toString())
        }
        val shadowNotif = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        ReminderReceiver().onReceive(context, fireIntent)
        awaitUntil {
            FocusScheduleEngine.promptKey(rule.id, triggerMin) in prefs.getSnapshot().focusLastPromptedScheduleKeys &&
                shadowNotif.allNotifications.isNotEmpty()
        }
        val countAfterFirst = shadowNotif.allNotifications.size
        ReminderReceiver().onReceive(context, fireIntent)
        delay(100L)
        assertEquals(countAfterFirst, shadowNotif.allNotifications.size)

        // Skip action records skipKey and clears notification
        val skipIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SKIP_SCHEDULED_FOCUS
            putExtra(ReminderScheduler.EXTRA_FOCUS_RULE_ID, rule.id)
            putExtra(ReminderScheduler.EXTRA_DATE_ISO, futureTime.toLocalDate().toString())
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, 850_000 + rule.id.hashCode())
        }
        NotificationActionReceiver().onReceive(context, skipIntent)
        awaitUntil {
            FocusScheduleEngine.skipKey(rule.id, futureTime.toLocalDate()) in prefs.getSnapshot().focusSkippedScheduleKeys
        }

        // Clearing schedules cancels alarm cleanly
        prefs.update { it.copy(focusSchedulesJson = "", focusSkippedScheduleKeys = emptySet()) }
        ReminderScheduler.rescheduleFocusSchedules(context)
        val remainingFocusScheduleAlarms = shadowAlarmManager.scheduledAlarms.count { scheduled ->
            val op = scheduled.operation ?: return@count false
            Shadows.shadowOf(op).savedIntent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ==
                ReminderScheduler.TYPE_FOCUS_SCHEDULE
        }
        assertEquals(0, remainingFocusScheduleAlarms)

        // Planner block completion respects explicit user preference (focusAutoCompletePlannerBlock)
        val todayIso = LocalDate.now().toString()
        val blockOptOut = repo.savePlannerBlock(
            PlannerBlockEntity(dateIso = todayIso, title = "Opt-Out Block", startMinutes = 600, endMinutes = 660)
        )
        val nowEpoch = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime().coerceAtLeast(3_000_000L)
        prefs.update { it.copy(focusAutoCompletePlannerBlock = false) }
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 600,
            linkedBlockId = blockOptOut,
            label = "Opt-Out",
            nowEpochMs = nowEpoch - 600_000L,
            nowMonoMs = nowMono - 600_000L
        )
        FocusSessionCoordinator.finalizeSession(context, completed = true, updateLinkedHabit = false, emitCompletionAlert = false)
        assertFalse(repo.getPlannerBlock(blockOptOut)!!.isCompleted)

        val blockOptIn = repo.savePlannerBlock(
            PlannerBlockEntity(dateIso = todayIso, title = "Opt-In Block", startMinutes = 700, endMinutes = 760)
        )
        prefs.update { it.copy(focusAutoCompletePlannerBlock = true) }
        FocusSessionCoordinator.startOrResume(
            context = context,
            mode = FocusModeType.COUNTDOWN,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 600,
            linkedBlockId = blockOptIn,
            label = "Opt-In",
            nowEpochMs = nowEpoch - 300_000L,
            nowMonoMs = nowMono - 300_000L
        )
        FocusSessionCoordinator.finalizeSession(context, completed = true, updateLinkedHabit = false, emitCompletionAlert = false)
        assertTrue(repo.getPlannerBlock(blockOptIn)!!.isCompleted)
    }

    @Test
    fun `overnight schedules handle midnight wrap skip inheritance and timezone occurrence`() {
        val overnight = FocusScheduleRule(
            id = "night_wrap",
            label = "Wind Down",
            daysOfWeek = setOf(DayOfWeek.FRIDAY.value),
            startMinutes = 22 * 60 + 30, // 22:30
            endMinutes = 7 * 60,        // 07:00
            profileId = "sleep_wind_down",
            enabled = true
        )

        // Active Friday 23:45 and Saturday 06:15, inactive Saturday 07:05
        assertNotNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 11, 23, 45)))
        assertNotNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 12, 6, 15)))
        assertNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 12, 7, 5)))

        // Skipping Friday suppresses both Friday 23:45 and Saturday 06:15 tail, and next occurrence jumps to next Friday
        val skipped = setOf(FocusScheduleEngine.skipKey("night_wrap", LocalDate.of(2026, 12, 11)))
        assertNull(FocusScheduleEngine.activeRuleNow(listOf(overnight), LocalDateTime.of(2026, 12, 12, 6, 15), skipped))
        val next = FocusScheduleEngine.nextScheduledOccurrence(
            rules = listOf(overnight),
            skippedKeys = skipped,
            now = ZonedDateTime.of(2026, 12, 11, 21, 0, 0, 0, ZoneId.of("Asia/Kolkata"))
        )
        assertNotNull(next)
        assertEquals(LocalDate.of(2026, 12, 18), next!!.second.toLocalDate())
    }

    @Test
    fun `heatmap aggregates WORK sessions excludes breaks marks future cells and honors week start`() {
        val today = LocalDate.of(2026, 12, 11) // Friday
        val tenDaysAgo = today.minusDays(10)
        val sessions = listOf(
            FocusSessionEntity(
                id = 1,
                dateIso = today.toString(),
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1800,
                elapsedSeconds = 1800,
                startedAtMillis = 100L,
                endedAtMillis = 200L,
                completed = true
            ),
            FocusSessionEntity(
                id = 2,
                dateIso = today.toString(),
                mode = FocusModeType.COUNTDOWN,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 900,
                elapsedSeconds = 900,
                startedAtMillis = 300L,
                endedAtMillis = 400L,
                completed = false
            ),
            FocusSessionEntity(
                id = 3,
                dateIso = today.toString(),
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.SHORT_BREAK,
                plannedSeconds = 300,
                elapsedSeconds = 300,
                startedAtMillis = 500L,
                endedAtMillis = 600L,
                completed = true
            ),
            FocusSessionEntity(
                id = 4,
                dateIso = tenDaysAgo.toString(),
                mode = FocusModeType.COUNTDOWN,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 3600,
                elapsedSeconds = 3600,
                startedAtMillis = 700L,
                endedAtMillis = 800L,
                completed = true
            )
        )

        val cells12 = FocusAnalyticsEngine.buildHeatmapCells(sessions, today, FocusHeatmapRange.WEEKS_12, DayOfWeek.MONDAY, 60)
        assertEquals(84, cells12.size)
        val todayCell = cells12.first { it.dateIso == today.toString() }
        assertEquals(45, todayCell.minutes) // 30 + 15, excludes 5m break
        assertEquals(2, todayCell.sessionCount)
        assertEquals(1, todayCell.completedCount)
        assertEquals(0.75f, todayCell.intensity, 0.01f)

        val pastCell = cells12.first { it.dateIso == tenDaysAgo.toString() }
        assertEquals(60, pastCell.minutes)
        assertEquals(1.0f, pastCell.intensity, 0.01f)

        val tomorrowCell = cells12.first { it.dateIso == today.plusDays(1).toString() }
        assertTrue(tomorrowCell.isFuture)
        assertEquals(0, tomorrowCell.minutes)
        assertEquals(0f, tomorrowCell.intensity, 0.0f)

        val sundayGrid = FocusAnalyticsEngine.buildHeatmapCells(sessions, today, FocusHeatmapRange.WEEKS_26, DayOfWeek.SUNDAY, 60)
        assertEquals(26 * 7, sundayGrid.size)
        assertEquals(DayOfWeek.SUNDAY, LocalDate.parse(sundayGrid.first().dateIso).dayOfWeek)
    }

    @Test
    fun `flexible encrypted backup passwords accept varied short and unicode secrets and reject wrong keys`() {
        val jsonPayload = """{"meta":{"schemaVersion":2},"data":{"habits":[{"name":"Focus"}]}}"""
        val passwords = listOf(
            "a",
            "42",
            "onlylowercase",
            "ONLYUPPERCASE",
            "!@#\$%^&*",
            "words with spaces",
            "संकल्प_2026_🔐"
        )
        passwords.forEach { pwd ->
            val sealed = PortableEncryptedBackupEngine.encrypt(jsonPayload, pwd)
            val opened = PortableEncryptedBackupEngine.decrypt(sealed, pwd.toCharArray())
            assertTrue("Decrypt should succeed for valid non-empty password", opened.isSuccess)
            assertEquals(jsonPayload, opened.getOrThrow().plaintextJson)
            assertTrue(PortableEncryptedBackupEngine.decrypt(sealed, "${pwd}_bad".toCharArray()).isFailure)
        }
        try {
            PortableEncryptedBackupEngine.encrypt(jsonPayload, "")
            fail("Empty password must be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }
}

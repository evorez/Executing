package `in`.evorez.executing

import `in`.evorez.executing.ui.rolloverDayClosingSelection
import `in`.evorez.executing.ui.saveCustomTemplate
import `in`.evorez.executing.ui.saveGoal
import `in`.evorez.executing.ui.savePlannerBlock
import `in`.evorez.executing.ui.saveRoutine
import `in`.evorez.executing.ui.saveTask
import `in`.evorez.executing.ui.saveTomorrowTopThree
import `in`.evorez.executing.ui.*
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DayClosingEngine
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.SmartNextKind
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class Phase4SmartActionsAndSyncTest {

    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(ctx)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `linkedTrackerEngine converts water and duration units with fractional precision`() {
        // 500 ml -> 0.5 L
        assertThat(LinkedTrackerEngine.convertValue(500.0, "ml", "L", waterCupSizeMl = 250))
            .isWithin(0.0005).of(0.5)
        // 333 ml -> 0.333 L (preserves 3 decimal places)
        assertThat(LinkedTrackerEngine.convertValue(333.0, "ml", "L", waterCupSizeMl = 250))
            .isWithin(0.0005).of(0.333)
        // 1.5 cups @ 250ml/cup -> 0.375 L
        assertThat(LinkedTrackerEngine.convertValue(1.5, "cup", "L", waterCupSizeMl = 250))
            .isWithin(0.0005).of(0.375)
        // 2 cups @ 300ml/cup -> 0.6 L
        assertThat(LinkedTrackerEngine.convertValue(2.0, "cup", "L", waterCupSizeMl = 300))
            .isWithin(0.0005).of(0.6)
        // 90 min -> 1.5 hrs
        assertThat(LinkedTrackerEngine.convertValue(90.0, "min", "hrs"))
            .isWithin(0.0005).of(1.5)

        val readingHabit = HabitEntity(
            id = 1,
            name = "Read",
            type = HabitType.NUMERICAL,
            targetValue = 20.0,
            unit = "pages",
            startDateIso = "2026-12-11"
        )
        val waterTracker = PersonalTrackerEntity(
            id = 2,
            key = "water",
            name = "Water Intake",
            unit = "L",
            dailyTarget = 2.5,
            minScale = 0.0,
            maxScale = 6.0,
            step = 0.25
        )
        val sleepTracker = PersonalTrackerEntity(
            id = 3,
            key = "sleep",
            name = "Sleep Duration",
            unit = "hrs",
            dailyTarget = 7.5,
            minScale = 0.0,
            maxScale = 14.0,
            step = 0.5
        )
        val moodTracker = PersonalTrackerEntity(
            id = 4,
            key = "mood",
            name = "Mood",
            unit = "/ 5",
            dailyTarget = 4.0,
            minScale = 1.0,
            maxScale = 5.0,
            step = 1.0
        )

        assertThat(
            LinkedTrackerEngine.compatibleTrackersForHabit(readingHabit, listOf(waterTracker, sleepTracker, moodTracker))
        ).isEmpty()

        val waterHabit = readingHabit.copy(name = "Hydration", unit = "ml", targetValue = 2000.0)
        assertThat(
            LinkedTrackerEngine.compatibleTrackersForHabit(waterHabit, listOf(waterTracker, sleepTracker, moodTracker))
        ).containsExactly(waterTracker)

        val sleepHabit = readingHabit.copy(name = "Sleep Early", type = HabitType.DURATION, targetValue = 480.0, unit = "min")
        assertThat(
            LinkedTrackerEngine.compatibleTrackersForHabit(sleepHabit, listOf(waterTracker, sleepTracker, moodTracker))
        ).containsExactly(sleepTracker)
    }

    @Test
    fun `smartNextActionEngine prioritizes top3, respects dismissals and rest days, and honors configurable day closing time`() {
        val today = LocalDate.of(2026, 12, 11) // Friday
        val todayIso = today.toString()
        val fridayMask = 1 shl (today.dayOfWeek.value - 1)

        val completedTop = HabitEntity(id = 1, name = "Done Top", isTopThree = true, startDateIso = todayIso)
        val restDayHabit = HabitEntity(
            id = 2,
            name = "Rest Day Habit",
            isTopThree = true,
            scheduleType = ScheduleType.DAILY,
            restDaysMask = fridayMask,
            startDateIso = todayIso
        )
        val pendingTop = HabitEntity(
            id = 3,
            name = "Deep Work",
            type = HabitType.DURATION,
            targetValue = 45.0,
            unit = "min",
            isTopThree = true,
            startTimeMinutes = 10 * 60,
            startDateIso = todayIso
        )
        val standaloneTask = TaskEntity(id = 10, title = "Call Doctor", dateIso = todayIso, isTopThree = false)
        val standaloneBlock = PlannerBlockEntity(
            id = 20,
            title = "Evening Walk",
            dateIso = todayIso,
            startMinutes = 18 * 60,
            endMinutes = 18 * 60 + 30
        )

        val rec = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 11 * 60,
            habits = listOf(completedTop, restDayHabit, pendingTop),
            habitLogs = listOf(
                HabitLogEntity(habitId = 1, dateIso = todayIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
            ),
            tasks = listOf(standaloneTask),
            blocks = listOf(standaloneBlock),
            trackers = emptyList(),
            settings = AppSettings()
        )
        assertThat(rec).isNotNull()
        assertThat(rec!!.kind).isEqualTo(SmartNextKind.HABIT)
        assertThat(rec.habit!!.id).isEqualTo(3L)

        // Dismissing Deep Work promotes standalone TaskEntity or PlannerBlockEntity
        val afterDismiss = SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = 11 * 60,
            habits = listOf(completedTop, restDayHabit, pendingTop),
            habitLogs = listOf(
                HabitLogEntity(habitId = 1, dateIso = todayIso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
            ),
            tasks = listOf(standaloneTask),
            blocks = listOf(standaloneBlock),
            trackers = emptyList(),
            settings = AppSettings(
                dismissedNextActionDateIso = todayIso,
                dismissedNextActionKeys = setOf(rec.key)
            )
        )
        assertThat(afterDismiss).isNotNull()
        assertThat(afterDismiss!!.kind).isNotEqualTo(SmartNextKind.HABIT)

        // Configurable Day Closing threshold (default 7 PM = 1140 min; configured 9 PM = 1260 min)
        val pendingEvening = HabitEntity(id = 4, name = "Read", startDateIso = todayIso)
        val beforeCustomEvening = SmartNextActionEngine.rankRecommendations(
            today = today,
            nowMinutes = 20 * 60,
            habits = listOf(pendingEvening),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(showDayClosingPrompt = true, dayClosingReminderMinutes = 21 * 60)
        )
        assertThat(beforeCustomEvening.any { it.kind == SmartNextKind.DAY_CLOSING }).isFalse()

        val atCustomEvening = SmartNextActionEngine.rankRecommendations(
            today = today,
            nowMinutes = 21 * 60,
            habits = listOf(pendingEvening),
            habitLogs = emptyList(),
            tasks = emptyList(),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = AppSettings(showDayClosingPrompt = true, dayClosingReminderMinutes = 21 * 60)
        )
        assertThat(atCustomEvening.any { it.kind == SmartNextKind.DAY_CLOSING }).isTrue()
    }

    @Test
    fun `dayClosingEngine excludes break phases and limits rollover to unfinished ONCE habits and tasks`() {
        val today = LocalDate.of(2026, 12, 11)
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        val recurring = HabitEntity(id = 1, name = "Daily Read", scheduleType = ScheduleType.DAILY, startDateIso = todayIso)
        val unfinishedOnce = HabitEntity(id = 2, name = "Mail Contract", scheduleType = ScheduleType.ONCE, startDateIso = todayIso)
        val futureOnce = HabitEntity(id = 3, name = "Future Trip", scheduleType = ScheduleType.ONCE, startDateIso = tomorrowIso)
        val pendingTask = TaskEntity(id = 5, title = "Pay Rent", dateIso = todayIso, isCompleted = false)
        val doneTask = TaskEntity(id = 6, title = "Buy Coffee", dateIso = todayIso, isCompleted = true)

        val workSession = FocusSessionEntity(
            dateIso = todayIso,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            elapsedSeconds = 1500,
            startedAtMillis = 1000L,
            endedAtMillis = 1501000L,
            completed = true
        )
        val breakSession = FocusSessionEntity(
            dateIso = todayIso,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.SHORT_BREAK,
            plannedSeconds = 300,
            elapsedSeconds = 300,
            startedAtMillis = 1600000L,
            endedAtMillis = 1900000L,
            completed = true
        )

        val summary = DayClosingEngine.buildSummary(
            today = today,
            habits = listOf(recurring, unfinishedOnce, futureOnce),
            habitLogs = emptyList(),
            tasks = listOf(pendingTask, doneTask),
            focusSessions = listOf(workSession, breakSession),
            trackers = emptyList(),
            trackerLogs = emptyList(),
            journalEntries = emptyList()
        )

        assertThat(summary.totalFocusWorkMinutes).isEqualTo(25)
        assertThat(summary.eligibleRolloverOnceHabits.map { it.id }).containsExactly(2L)
        assertThat(summary.eligibleRolloverTasks.map { it.id }).containsExactly(5L)
    }

    @Test
    fun `room safety prevents PersonalTrackerDao upsert from cascading deletes to logs and linked habits`() = runTest {
        val todayIso = LocalDate.now().toString()
        val trackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "water",
                name = "Water Intake",
                unit = "L",
                dailyTarget = 2.5,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isBuiltIn = true,
                isEnabled = true
            )
        )
        val hid = repo.saveHabit(
            HabitEntity(
                name = "Hydrate",
                type = HabitType.NUMERICAL,
                targetValue = 2500.0,
                unit = "ml",
                startDateIso = todayIso,
                linkedTrackerId = trackerId
            )
        )
        repo.logTrackerValueWithLinkedHabits(trackerId, todayIso, 1.5, waterCupSizeMl = 250)

        // Updating tracker via upsertTracker (both by key with id=0 and by id) must preserve rowid, logs, and habit link
        val returnedId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "water",
                name = "Water Intake",
                unit = "L",
                dailyTarget = 3.0,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isBuiltIn = true,
                isEnabled = true
            )
        )
        assertThat(returnedId).isEqualTo(trackerId)
        assertThat(db.personalTrackerDao().getLog(trackerId, todayIso)?.value).isWithin(0.001).of(1.5)
        assertThat(db.habitDao().getHabit(hid)?.linkedTrackerId).isEqualTo(trackerId)
    }

    @Test
    fun `bidirectional linked habit and tracker sync covers quick log, toggle, explicit completion, sibling undo, and unlink`() = runTest {
        val todayIso = LocalDate.now().toString()
        val waterTrackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "water",
                name = "Water Intake",
                unit = "L",
                dailyTarget = 3.0,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isBuiltIn = true,
                isEnabled = true
            )
        )
        val hid1 = repo.saveHabit(
            HabitEntity(
                name = "Drink Water (ml)",
                type = HabitType.NUMERICAL,
                targetValue = 2000.0,
                unit = "ml",
                startDateIso = todayIso,
                linkedTrackerId = waterTrackerId
            )
        )
        val hid2 = repo.saveHabit(
            HabitEntity(
                name = "Drink Water (cups)",
                type = HabitType.NUMERICAL,
                targetValue = 8.0,
                unit = "cup",
                startDateIso = todayIso,
                linkedTrackerId = waterTrackerId
            )
        )
        val habit1 = db.habitDao().getHabit(hid1)!!

        // 1. Logging 1000 ml on habit1 syncs 1.0 L to tracker AND 4 cups to sibling habit2
        val outcome1 = repo.logHabitValueGuarded(habit1, todayIso, 1000.0, waterCupSizeMl = 250)
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)?.value).isWithin(0.001).of(1.0)
        assertThat(db.personalTrackerDao().getTracker(waterTrackerId)?.dailyTarget).isEqualTo(3.0)
        assertThat(db.habitLogDao().getLog(hid1, todayIso)?.state).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
        assertThat(db.habitLogDao().getLog(hid2, todayIso)?.recordedValue).isWithin(0.01).of(4.0)

        // Undo restores primary habit, linked tracker, AND sibling habit
        repo.restoreHabitLog(
            habitId = hid1,
            dateIso = todayIso,
            previous = outcome1.previousLog,
            linkedTrackerId = outcome1.linkedTrackerId,
            previousTrackerLog = outcome1.previousTrackerLog,
            previousSiblingHabitLogs = outcome1.previousSiblingHabitLogs
        )
        assertThat(db.habitLogDao().getLog(hid1, todayIso)).isNull()
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)).isNull()
        assertThat(db.habitLogDao().getLog(hid2, todayIso)).isNull()

        // 2. Notification / Alarm explicit completion syncs linked tracker + sibling habit
        repo.setHabitExplicitStateGuarded(
            habitId = hid1,
            dateIso = todayIso,
            state = HabitDayState.COMPLETED,
            value = habit1.targetValue,
            waterCupSizeMl = 250
        )
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)?.value).isWithin(0.001).of(2.0)
        assertThat(db.habitLogDao().getLog(hid2, todayIso)?.recordedValue).isWithin(0.01).of(8.0)

        // 3. Toggle uncheck (widget / checkbox) clears linked tracker + sibling habit
        repo.toggleHabitCompletionGuarded(habit1, todayIso, waterCupSizeMl = 250)
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)).isNull()
        assertThat(db.habitLogDao().getLog(hid2, todayIso)).isNull()

        // 4. Tracker log syncs to both habits, linkHabitToTracker resolves conflicts, and unlink preserves historical logs
        repo.logTrackerValueWithLinkedHabits(waterTrackerId, todayIso, 2.5, waterCupSizeMl = 250)
        assertThat(db.habitLogDao().getLog(hid1, todayIso)?.recordedValue).isWithin(0.01).of(2500.0)
        assertThat(db.habitLogDao().getLog(hid2, todayIso)?.recordedValue).isWithin(0.01).of(10.0)

        repo.unlinkHabitFromTracker(hid1)
        assertThat(db.habitDao().getHabit(hid1)?.linkedTrackerId).isNull()
        assertThat(db.habitLogDao().getLog(hid1, todayIso)?.recordedValue).isWithin(0.01).of(2500.0)
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)?.value).isWithin(0.01).of(2.5)

        // Re-link using KEEP_TRACKER_VALUE resolves differing values safely
        repo.logHabitValueGuarded(habit1.copy(linkedTrackerId = null), todayIso, 500.0)
        assertThat(
            repo.linkHabitToTracker(hid1, waterTrackerId, LinkResolutionStrategy.KEEP_TRACKER_VALUE, todayIso, 250)
        ).isTrue()
        assertThat(db.habitLogDao().getLog(hid1, todayIso)?.recordedValue).isWithin(0.01).of(2500.0)
    }

    @Test
    fun `four rapid plus-one-cup taps produce four increments and cup size changes preserve physical quantities`() = runTest {
        val todayIso = LocalDate.now().toString()
        val waterTrackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "water",
                name = "Water Intake",
                unit = "L",
                dailyTarget = 2.5,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isBuiltIn = true,
                isEnabled = true
            )
        )
        val hid = repo.saveHabit(
            HabitEntity(
                name = "Hydration",
                type = HabitType.NUMERICAL,
                targetValue = 2000.0,
                unit = "ml",
                startDateIso = todayIso,
                linkedTrackerId = waterTrackerId
            )
        )
        val habit = db.habitDao().getHabit(hid)!!
        val waterTracker = db.personalTrackerDao().getTracker(waterTrackerId)!!

        // 4 rapid +1 cup (250 ml) taps via habit quick increment
        val cupStepHabit = LinkedTrackerEngine.quickStepForHabit(habit, waterTracker, waterCupSizeMl = 250)
        repeat(4) {
            repo.incrementHabitValueGuarded(hid, todayIso, cupStepHabit, waterCupSizeMl = 250)
        }
        assertThat(db.habitLogDao().getLog(hid, todayIso)?.recordedValue).isWithin(0.01).of(1000.0)
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)?.value).isWithin(0.001).of(1.0)

        // Change cup size to 350 ml: prior physical quantities (1000 ml / 1.0 L) are untouched;
        // 2 more +1 cup taps from tracker add 2 * 0.35 L = 0.70 L -> total 1.70 L / 1700 ml
        val cupStepTracker350 = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(waterTracker, waterCupSizeMl = 350)
        repeat(2) {
            repo.incrementTrackerValueWithLinkedHabits(waterTrackerId, todayIso, cupStepTracker350, waterCupSizeMl = 350)
        }
        assertThat(db.personalTrackerDao().getLog(waterTrackerId, todayIso)?.value).isWithin(0.001).of(1.70)
        assertThat(db.habitLogDao().getLog(hid, todayIso)?.recordedValue).isWithin(0.01).of(1700.0)
    }

    @Test
    fun `focus session credits linked duration habit once per session, ignores break phases, and handles midnight crossing`() = runTest {
        val day1 = LocalDate.of(2026, 12, 11)
        val day2 = LocalDate.of(2026, 12, 12)
        val clock = FixedExecutingClock(day2)
        val clockedRepo = ExecutingRepository(db, clock)

        val hid = clockedRepo.saveHabit(
            HabitEntity(
                name = "Deep Coding",
                type = HabitType.DURATION,
                targetValue = 60.0,
                unit = "min",
                startDateIso = day1.toString()
            )
        )
        val startedAt = 1_765_497_000_000L // 23:50 UTC on day1
        val endedAt = startedAt + 1_500_000L // 00:15 UTC on day2 (25 min crossing midnight)
        val elapsedMs = FocusTimerEngine.computeElapsedMillis(
            isRunning = true,
            startEpochMs = startedAt,
            accumulatedMs = 0L,
            nowEpochMs = endedAt
        )
        assertThat(elapsedMs).isEqualTo(1_500_000L)

        val day2Iso = day2.toString()
        val firstInserted = clockedRepo.recordFocusSessionAndCreditHabitOnce(
            session = FocusSessionEntity(
                dateIso = day2Iso,
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = (elapsedMs / 1000L).toInt(),
                startedAtMillis = startedAt,
                endedAtMillis = endedAt,
                completed = true,
                linkedHabitId = hid
            ),
            updateLinkedHabit = true
        )
        assertThat(firstInserted).isTrue()
        assertThat(db.habitLogDao().getLog(hid, day2Iso)?.recordedValue).isWithin(0.01).of(25.0)
        assertThat(db.focusSessionDao().getAllSessions()).hasSize(1)

        // Duplicate callback with identical startedAtMillis + WORK phase must NOT double-credit or duplicate session
        val duplicateInserted = clockedRepo.recordFocusSessionAndCreditHabitOnce(
            session = FocusSessionEntity(
                dateIso = day2Iso,
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 1500,
                startedAtMillis = startedAt,
                endedAtMillis = endedAt,
                completed = true,
                linkedHabitId = hid
            ),
            updateLinkedHabit = true
        )
        assertThat(duplicateInserted).isFalse()
        assertThat(db.habitLogDao().getLog(hid, day2Iso)?.recordedValue).isWithin(0.01).of(25.0)
        assertThat(db.focusSessionDao().getAllSessions()).hasSize(1)

        // SHORT_BREAK / LONG_BREAK phase never credits linked habit
        val breakInserted = clockedRepo.recordFocusSessionAndCreditHabitOnce(
            session = FocusSessionEntity(
                dateIso = day2Iso,
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.SHORT_BREAK,
                plannedSeconds = 300,
                elapsedSeconds = 300,
                startedAtMillis = endedAt + 1000L,
                endedAtMillis = endedAt + 301_000L,
                completed = true,
                linkedHabitId = hid
            ),
            updateLinkedHabit = true
        )
        assertThat(breakInserted).isTrue()
        assertThat(db.habitLogDao().getLog(hid, day2Iso)?.recordedValue).isWithin(0.01).of(25.0)
    }

    @Test
    fun `dayClosing rollover preserves distinct tasks with identical titles and never overwrites tomorrow priorities`() = runTest {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        val selectedOnceId = repo.saveHabit(HabitEntity(name = "Selected Once", scheduleType = ScheduleType.ONCE, startDateIso = todayIso))
        val sameTitleOnceId = repo.saveHabit(HabitEntity(name = "Already Tomorrow", scheduleType = ScheduleType.ONCE, startDateIso = todayIso))
        val existingTomorrowOnceId = repo.saveHabit(HabitEntity(name = "Already Tomorrow", scheduleType = ScheduleType.ONCE, startDateIso = tomorrowIso))
        val recurringId = repo.saveHabit(HabitEntity(name = "Recurring", scheduleType = ScheduleType.DAILY, startDateIso = todayIso))

        val taskId = repo.saveTask(TaskEntity(title = "Task to Rollover", dateIso = todayIso, isCompleted = false))
        val distinctSameTitleTask1 = repo.saveTask(TaskEntity(title = "Ship v1", notes = "Backend checklist", dateIso = todayIso, isCompleted = false))
        val distinctSameTitleTask2 = repo.saveTask(TaskEntity(title = "Ship v1", notes = "Release notes", dateIso = todayIso, isCompleted = false))

        // Existing priority on tomorrow with notes must NOT be silently overwritten
        val existingTomorrowTopId = repo.saveTask(
            TaskEntity(
                title = "Ship v1",
                notes = "Keep this note intact",
                dateIso = tomorrowIso,
                isTopThree = true,
                priorityOrder = 0,
                isCompleted = false
            )
        )

        repo.rolloverDayClosingSelection(
            onceHabitIds = listOf(selectedOnceId, sameTitleOnceId, recurringId),
            taskIds = listOf(taskId, distinctSameTitleTask1, distinctSameTitleTask2),
            targetDateIso = tomorrowIso
        )
        // Re-running rollover on the same IDs is idempotent
        repo.rolloverDayClosingSelection(
            onceHabitIds = listOf(selectedOnceId, sameTitleOnceId, recurringId),
            taskIds = listOf(taskId, distinctSameTitleTask1, distinctSameTitleTask2),
            targetDateIso = tomorrowIso
        )

        assertThat(db.habitDao().getHabit(selectedOnceId)?.startDateIso).isEqualTo(tomorrowIso)
        // Distinct ONCE habit with same title is moved cleanly instead of being silently dropped
        assertThat(db.habitDao().getHabit(sameTitleOnceId)?.startDateIso).isEqualTo(tomorrowIso)
        assertThat(db.habitDao().getHabit(existingTomorrowOnceId)?.startDateIso).isEqualTo(tomorrowIso)
        assertThat(db.habitDao().getHabit(recurringId)?.startDateIso).isEqualTo(todayIso)

        // All three selected tasks move to tomorrowIso with their distinct IDs and notes intact
        assertThat(db.taskDao().getTask(taskId)?.dateIso).isEqualTo(tomorrowIso)
        assertThat(db.taskDao().getTask(distinctSameTitleTask1)?.dateIso).isEqualTo(tomorrowIso)
        assertThat(db.taskDao().getTask(distinctSameTitleTask1)?.notes).isEqualTo("Backend checklist")
        assertThat(db.taskDao().getTask(distinctSameTitleTask2)?.dateIso).isEqualTo(tomorrowIso)
        assertThat(db.taskDao().getTask(distinctSameTitleTask2)?.notes).isEqualTo("Release notes")

        // Existing tomorrow Top 3 task retains its exact note, priority flag, and order
        val existingTop = db.taskDao().getTask(existingTomorrowTopId)!!
        assertThat(existingTop.notes).isEqualTo("Keep this note intact")
        assertThat(existingTop.isTopThree).isTrue()

        // Calling saveTomorrowTopThree with replaceExisting = false preserves existing priority & notes and appends new ones
        repo.saveTomorrowTopThree(tomorrowIso, listOf("Walk 5k"), replaceExisting = false)
        val tomorrowTop = db.taskDao().getTasksForDate(tomorrowIso).filter { it.isTopThree }
        assertThat(tomorrowTop.map { it.title }).containsExactly("Ship v1", "Walk 5k").inOrder()
        assertThat(tomorrowTop.first().notes).isEqualTo("Keep this note intact")

        // Calling saveTomorrowTopThree with empty list & replaceExisting = false never wipes existing priorities
        repo.saveTomorrowTopThree(tomorrowIso, emptyList(), replaceExisting = false)
        assertThat(db.taskDao().getTasksForDate(tomorrowIso).filter { it.isTopThree }).hasSize(2)
    }

    @Test
    fun `migration 3 to 4 adds linkedTrackerId column and preserves populated historical data`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = File(ctx.cacheDir, "migration_3_4_test_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `horizon` TEXT NOT NULL, `targetDateIso` TEXT, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT NOT NULL, `notes` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isArchived` ON `goals` (`isArchived`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_goalId` ON `milestones` (`goalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `type` TEXT NOT NULL, `targetValue` REAL NOT NULL, `unit` TEXT NOT NULL, `scheduleType` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `restDaysMask` INTEGER NOT NULL, `frequencyTarget` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `customDatesCsv` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `startTimeMinutes` INTEGER, `durationMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderTimeMinutes` INTEGER, `reminderMode` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `notes` TEXT NOT NULL, `linkedGoalId` INTEGER, `sortOrder` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedGoalId` ON `habits` (`linkedGoalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived` ON `habits` (`isArchived`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` ON `habits` (`sortOrder`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habitId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `state` TEXT NOT NULL, `recordedValue` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateIso` ON `habit_logs` (`habitId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_dateIso` ON `habit_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `preferredTimeMinutes` INTEGER, `sequentialExecution` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_habit_cross_ref` (`routineId` INTEGER NOT NULL, `habitId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `habitId`), FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_habit_cross_ref_habitId` ON `routine_habit_cross_ref` (`habitId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `priorityOrder` INTEGER NOT NULL, `deadlineIso` TEXT, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `linkedHabitId` INTEGER, `linkedGoalId` INTEGER, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedHabitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dateIso` ON `tasks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isTopThree` ON `tasks` (`isTopThree`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedHabitId` ON `tasks` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedGoalId` ON `tasks` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `planner_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderOffsetMinutes` INTEGER NOT NULL, `recurrenceMask` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `isCompleted` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_dateIso` ON `planner_blocks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_startMinutes` ON `planner_blocks` (`startMinutes`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `style` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `moodLevel` INTEGER, `promptUsed` TEXT, `isDailyDebrief` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_isDailyDebrief` ON `journal_entries` (`isDailyDebrief`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `personal_trackers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `dailyTarget` REAL, `minScale` REAL NOT NULL, `maxScale` REAL NOT NULL, `step` REAL NOT NULL, `isBuiltIn` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_trackers_key` ON `personal_trackers` (`key`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tracker_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`trackerId`) REFERENCES `personal_trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_dateIso` ON `tracker_logs` (`trackerId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_dateIso` ON `tracker_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `mode` TEXT NOT NULL, `phase` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `linkedBlockId` INTEGER, `label` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateIso` ON `focus_sessions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedHabitId` ON `focus_sessions` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedGoalId` ON `focus_sessions` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `custom_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `isBuiltInOverride` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `review_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `periodKey` TEXT NOT NULL, `reviewType` TEXT NOT NULL, `summaryJson` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, `nextPrioritiesText` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_review_records_periodKey_reviewType` ON `review_records` (`periodKey`, `reviewType`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `reward_records` (`rewardId` TEXT NOT NULL, `milestoneId` TEXT NOT NULL, `rewardType` TEXT NOT NULL, `entitlementTier` TEXT, `durationDays` INTEGER NOT NULL, `status` TEXT NOT NULL, `earnedAtMillis` INTEGER, `claimedAtMillis` INTEGER, `activatedAtMillis` INTEGER, `expiresAtMillis` INTEGER, `verificationStatus` TEXT NOT NULL, `verificationProofId` TEXT, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`rewardId`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_records_milestoneId` ON `reward_records` (`milestoneId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reward_records_status` ON `reward_records` (`status`)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.use { v3Db ->
            v3Db.insert("personal_trackers", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 3L)
                put("key", "water")
                put("name", "Water Intake")
                put("unit", "L")
                put("dailyTarget", 2.5)
                put("minScale", 0.0)
                put("maxScale", 6.0)
                put("step", 0.25)
                put("isBuiltIn", 1)
                put("isEnabled", 1)
                put("sortOrder", 2)
            })
            v3Db.insert("tracker_logs", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("trackerId", 3L)
                put("dateIso", "2026-12-10")
                put("value", 2.0)
                put("note", "")
                put("updatedAtMillis", 2000L)
            })
            v3Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 9L)
                put("name", "Legacy v3 Habit")
                put("description", "")
                put("category", "Health")
                put("iconKey", "water")
                put("colorKey", "ACCENT")
                put("type", "NUMERICAL")
                put("targetValue", 2.0)
                put("unit", "L")
                put("scheduleType", "DAILY")
                put("scheduleDaysMask", 127)
                put("restDaysMask", 0)
                put("frequencyTarget", 1)
                put("intervalDays", 2)
                put("customDatesCsv", "")
                put("startDateIso", "2026-12-01")
                put("durationMinutes", 30)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 0)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 2000L)
            })
            v3Db.insert("habit_logs", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("habitId", 9L)
                put("dateIso", "2026-12-10")
                put("state", "COMPLETED")
                put("recordedValue", 2.0)
                put("note", "v3 log")
                put("updatedAtMillis", 2500L)
            })
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = migratedDb.habitDao().getAllHabits()
            assertThat(habits).hasSize(1)
            assertThat(habits.first().name).isEqualTo("Legacy v3 Habit")
            assertThat(habits.first().linkedTrackerId).isNull()
            assertThat(migratedDb.habitLogDao().getLog(9L, "2026-12-10")?.recordedValue).isWithin(0.01).of(2.0)
            assertThat(migratedDb.personalTrackerDao().getLog(3L, "2026-12-10")?.value).isWithin(0.01).of(2.0)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun `backupManager restores linked habits, sanitizes missing refs and corrupted records, and supports legacy backups`() = runTest {
        // 1. Roundtrip backup with goal + linked tracker + habit preserves FKs cleanly
        val goalId = repo.saveGoal(GoalEntity(title = "Health Baseline"))
        val trackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                id = 10L,
                key = "water",
                name = "Water Intake",
                unit = "L",
                dailyTarget = 2.5,
                minScale = 0.0,
                maxScale = 6.0,
                step = 0.25,
                isBuiltIn = true,
                isEnabled = true
            )
        )
        repo.saveHabit(
            HabitEntity(
                name = "Linked Hydration",
                type = HabitType.NUMERICAL,
                targetValue = 2000.0,
                unit = "ml",
                startDateIso = "2026-12-11",
                linkedGoalId = goalId,
                linkedTrackerId = trackerId
            )
        )
        val roundtripJson = BackupManager.createBackupJson(db, prefs)
        BackupManager.clearAllUserData(db, prefs)
        val roundtripRestore = BackupManager.restoreFromJson(roundtripJson, db, prefs)
        assertThat(roundtripRestore.isSuccess).isTrue()
        val restoredLinkedHabit = db.habitDao().getAllHabits().single { it.name == "Linked Hydration" }
        assertThat(restoredLinkedHabit.linkedGoalId).isEqualTo(goalId)
        assertThat(restoredLinkedHabit.linkedTrackerId).isEqualTo(trackerId)

        // 2. Legacy pre-Phase-4 compact JSON with missing tracker reference (999) restores cleanly with null link
        val dataJson = """{"habits":[{"id":5,"name":"Old Habit","startDateIso":"2026-12-01","linkedTrackerId":999}],"personalTrackers":[]}"""
        val sha = MessageDigest.getInstance("SHA-256")
            .digest(dataJson.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val legacyBackupJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$sha","data":$dataJson}"""

        val validation = BackupManager.validateAndPreview(legacyBackupJson)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)

        val restore = BackupManager.restoreFromJson(legacyBackupJson, db, prefs)
        assertThat(restore.isSuccess).isTrue()
        val restoredHabit = db.habitDao().getAllHabits().single()
        assertThat(restoredHabit.name).isEqualTo("Old Habit")
        assertThat(restoredHabit.linkedTrackerId).isNull()

        // 3. Corrupted records (duplicate tracker keys, blank tracker log date) are rejected safely
        val badDataJson = """{"habits":[],"personalTrackers":[{"id":1,"key":"water","name":"W","unit":"L","minScale":0.0,"maxScale":6.0,"step":0.25,"isBuiltIn":true,"isEnabled":true,"sortOrder":0},{"id":2,"key":"water","name":"W2","unit":"L","minScale":0.0,"maxScale":6.0,"step":0.25,"isBuiltIn":false,"isEnabled":true,"sortOrder":1}]}"""
        val badSha = MessageDigest.getInstance("SHA-256")
            .digest(badDataJson.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val badBackupJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$badSha","data":$badDataJson}"""
        val badResult = BackupManager.validateAndPreview(badBackupJson)
        assertThat(badResult).isInstanceOf(BackupValidationResult.Invalid::class.java)
    }

    @Test
    fun `backup v2 preserves tasks plannerBlocks top3 relationships and is idempotent on double restore`() = runTest {
        val fixedRepo = ExecutingRepository(db, clock = FixedExecutingClock(LocalDate.of(2026, 12, 11)))
        ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        val waterTracker = db.personalTrackerDao().getTrackerByKey("water")!!
        val goalId = fixedRepo.saveGoal(
            GoalEntity(title = "Run Half Marathon", horizon = GoalHorizon.LONG_TERM, targetValue = 21.1, currentValue = 10.0, unit = "km"),
            milestoneTitles = listOf("5km baseline", "10km tempo")
        )
        val habitId = fixedRepo.saveHabit(
            HabitEntity(
                name = "Morning Hydration",
                type = HabitType.NUMERICAL,
                targetValue = 2000.0,
                unit = "ml",
                startDateIso = "2026-12-01",
                linkedGoalId = goalId,
                linkedTrackerId = waterTracker.id,
                sortOrder = 2
            )
        )
        fixedRepo.logHabitValueGuarded(db.habitDao().getHabit(habitId)!!, "2026-12-10", 1500.0, waterCupSizeMl = 250)
        val routineId = fixedRepo.saveRoutine(RoutineEntity(name = "AM Routine", sortOrder = 0), listOf(habitId))

        // Standalone tasks including Tomorrow's Top 3 with links, notes, ordering, and completion state
        val topTask1Id = fixedRepo.saveTask(
            TaskEntity(
                title = "Finalize architecture spec",
                notes = "Keep exact priority notes",
                dateIso = "2026-12-12",
                isTopThree = true,
                priorityOrder = 0,
                deadlineIso = "2026-12-13",
                isCompleted = false,
                linkedHabitId = habitId,
                linkedGoalId = goalId
            )
        )
        val topTask2Id = fixedRepo.saveTask(
            TaskEntity(
                title = "Tempo run 8km",
                notes = "Track splits",
                dateIso = "2026-12-11",
                isTopThree = true,
                priorityOrder = 1,
                isCompleted = true,
                completedAtMillis = 1765450000000L,
                linkedGoalId = goalId
            )
        )
        val blockId = fixedRepo.savePlannerBlock(
            PlannerBlockEntity(
                title = "Deep Focus Block",
                category = "Engineering",
                notes = "No notifications",
                dateIso = "2026-12-11",
                startMinutes = 540,
                endMinutes = 630,
                reminderEnabled = true,
                linkedHabitId = habitId,
                linkedTaskId = topTask1Id,
                linkedGoalId = goalId,
                isCompleted = true
            )
        )
        fixedRepo.saveJournalEntry(JournalEntryEntity(dateIso = "2026-12-11", title = "Debrief", content = "Steady progress", style = JournalStyle.DAILY_REFLECTION, isDailyDebrief = true))
        fixedRepo.recordFocusSession(
            FocusSessionEntity(
                dateIso = "2026-12-11",
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 1500,
                elapsedSeconds = 1500,
                startedAtMillis = 1765440000000L,
                endedAtMillis = 1765441500000L,
                completed = true,
                linkedHabitId = habitId,
                linkedTaskId = topTask1Id,
                linkedGoalId = goalId,
                linkedBlockId = blockId,
                label = "Spec Session"
            )
        )
        fixedRepo.saveCustomTemplate(CustomTemplateEntity(name = "Race Prep", description = "Custom", category = "Fitness", payloadJson = "{}"))
        fixedRepo.saveReview(ReviewRecordEntity(periodKey = "2026-W50", reviewType = "WEEKLY", summaryJson = "{}", reflectionText = "Good week"))
        db.rewardDao().upsert(
            RewardRecordEntity(
                rewardId = "streak_7_theme",
                milestoneId = "streak_7",
                rewardType = RewardType.PERMANENT_COSMETIC,
                entitlementTier = AccessTier.PREMIUM_LITE,
                durationDays = 7,
                status = RewardLifecycleStatus.EARNED,
                earnedAtMillis = 1765400000000L,
                verificationStatus = RewardVerificationStatus.UNVERIFIED
            )
        )
        prefs.update { it.copy(onboardingCompleted = true, waterCupSizeMl = 350, userName = "Aarav") }

        val exported = BackupManager.createBackupJson(db, prefs)
        val preview = (BackupManager.validateAndPreview(exported) as BackupValidationResult.Valid).preview
        assertThat(preview.schemaVersion).isEqualTo(BackupEnvelope.CURRENT_SCHEMA_VERSION)
        assertThat(preview.schemaVersion).isEqualTo(2)
        assertThat(preview.isLegacyV1Migration).isFalse()
        assertThat(preview.warnings).isEmpty()
        assertThat(preview.taskCount).isEqualTo(2)
        assertThat(preview.blockCount).isEqualTo(1)

        // Wipe, restore, and then restore a second time to verify idempotency
        BackupManager.clearAllUserData(db, prefs)
        assertThat(BackupManager.restoreFromJson(exported, db, prefs).isSuccess).isTrue()
        assertThat(BackupManager.restoreFromJson(exported, db, prefs).isSuccess).isTrue()

        // Verify TaskEntity & PlannerBlockEntity were NOT converted into HabitEntity
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.habitDao().getHabit(habitId)?.linkedTrackerId).isEqualTo(waterTracker.id)
        assertThat(db.habitDao().getHabit(habitId)?.linkedGoalId).isEqualTo(goalId)
        assertThat(db.goalDao().getAllMilestones()).hasSize(2)
        assertThat(db.routineDao().getRoutine(routineId)?.name).isEqualTo("AM Routine")
        assertThat(db.routineDao().getAllCrossRefs()).hasSize(1)

        val restoredTasks = db.taskDao().getAllTasks().sortedBy { it.priorityOrder }
        assertThat(restoredTasks).hasSize(2)
        assertThat(restoredTasks[0].id).isEqualTo(topTask1Id)
        assertThat(restoredTasks[0].isTopThree).isTrue()
        assertThat(restoredTasks[0].dateIso).isEqualTo("2026-12-12")
        assertThat(restoredTasks[0].notes).isEqualTo("Keep exact priority notes")
        assertThat(restoredTasks[0].deadlineIso).isEqualTo("2026-12-13")
        assertThat(restoredTasks[0].linkedHabitId).isEqualTo(habitId)
        assertThat(restoredTasks[0].linkedGoalId).isEqualTo(goalId)
        assertThat(restoredTasks[1].id).isEqualTo(topTask2Id)
        assertThat(restoredTasks[1].isCompleted).isTrue()
        assertThat(restoredTasks[1].completedAtMillis).isEqualTo(1765450000000L)

        val restoredBlocks = db.plannerBlockDao().getAllBlocks()
        assertThat(restoredBlocks).hasSize(1)
        assertThat(restoredBlocks[0].id).isEqualTo(blockId)
        assertThat(restoredBlocks[0].startMinutes).isEqualTo(540)
        assertThat(restoredBlocks[0].endMinutes).isEqualTo(630)
        assertThat(restoredBlocks[0].linkedTaskId).isEqualTo(topTask1Id)
        assertThat(restoredBlocks[0].linkedHabitId).isEqualTo(habitId)
        assertThat(restoredBlocks[0].linkedGoalId).isEqualTo(goalId)
        assertThat(restoredBlocks[0].isCompleted).isTrue()

        val restoredSession = db.focusSessionDao().getAllSessions().single()
        assertThat(restoredSession.linkedTaskId).isEqualTo(topTask1Id)
        assertThat(restoredSession.linkedBlockId).isEqualTo(blockId)
        assertThat(db.journalDao().getAllEntries()).hasSize(1)
        assertThat(db.customTemplateDao().getAllTemplates()).hasSize(1)
        assertThat(db.reviewRecordDao().getAllReviews()).hasSize(1)
        assertThat(db.rewardDao().getReward("streak_7_theme")?.status).isEqualTo(RewardLifecycleStatus.EARNED)
        assertThat(prefs.getSnapshot().waterCupSizeMl).isEqualTo(350)
        assertThat(prefs.getSnapshot().userName).isEqualTo("Aarav")
    }

    @Test
    fun `modern schemaVersion 1 backup preserves tasks without legacy migration while genuine v1 warns and migrates`() = runTest {
        // 1. Modern post-v1 schemaVersion=1 backup (contains unified habit/settings keys) preserves TaskEntity
        val modernV1Data = """{"habits":[{"id":7,"name":"Read","startDateIso":"2026-12-10","startTimeMinutes":480,"durationMinutes":30,"reminderMode":"NONE","isTopThree":false}],"tasks":[{"id":21,"title":"Tomorrow Priority 1","notes":"Preserve me","dateIso":"2026-12-12","isTopThree":true,"priorityOrder":0,"isCompleted":false}],"plannerBlocks":[{"id":31,"title":"Block 1","dateIso":"2026-12-11","startMinutes":600,"endMinutes":660,"isCompleted":false}],"settings":{"onboardingCompleted":true,"appEdition":"CLASSIC","waterCupSizeMl":250}}"""
        val modernV1Sha = MessageDigest.getInstance("SHA-256")
            .digest(modernV1Data.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val modernV1Json = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$modernV1Sha","data":$modernV1Data}"""

        val modernValidation = BackupManager.validateAndPreview(modernV1Json) as BackupValidationResult.Valid
        assertThat(modernValidation.preview.isLegacyV1Migration).isFalse()
        assertThat(modernValidation.preview.warnings).isEmpty()
        assertThat(BackupManager.restoreFromJson(modernV1Json, db, prefs).isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.taskDao().getAllTasks().single().title).isEqualTo("Tomorrow Priority 1")
        assertThat(db.plannerBlockDao().getAllBlocks().single().title).isEqualTo("Block 1")

        // 2. Genuine legacy Room-v1 backup (no unified habit keys) warns user and migrates legacy tasks/blocks
        val legacyV1Data = """{"habits":[{"id":5,"name":"Water","startDateIso":"2026-12-01","linkedGoalId":999}],"tasks":[{"id":12,"title":"Legacy Task","dateIso":"2026-12-01","isTopThree":true,"isCompleted":true}],"plannerBlocks":[{"id":15,"title":"Legacy Block","dateIso":"2026-12-01","startMinutes":540,"endMinutes":600,"isCompleted":false}],"settings":{"onboardingCompleted":true}}"""
        val legacyV1Sha = MessageDigest.getInstance("SHA-256")
            .digest(legacyV1Data.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val legacyV1Json = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$legacyV1Sha","data":$legacyV1Data}"""

        val legacyValidation = BackupManager.validateAndPreview(legacyV1Json) as BackupValidationResult.Valid
        assertThat(legacyValidation.preview.isLegacyV1Migration).isTrue()
        assertThat(legacyValidation.preview.warnings.joinToString("\n")).contains("Legacy v1 backup")
        assertThat(legacyValidation.preview.warnings.joinToString("\n")).contains("cleared safely")

        assertThat(BackupManager.restoreFromJson(legacyV1Json, db, prefs).isSuccess).isTrue()
        val migratedHabits = db.habitDao().getAllHabits()
        assertThat(migratedHabits.map { it.name }).containsExactly("Water", "Legacy Block", "Legacy Task")
        assertThat(migratedHabits.first { it.name == "Water" }.linkedGoalId).isNull()
    }

    @Test
    fun `restoreFromJson rolls back all DB tables and relationships when preferences replace fails`() = runTest {
        val fixedRepo = ExecutingRepository(db, clock = FixedExecutingClock(LocalDate.of(2026, 12, 11)))
        ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        val waterTracker = db.personalTrackerDao().getTrackerByKey("water")!!
        val originalGoalId = fixedRepo.saveGoal(GoalEntity(title = "Original Goal"), milestoneTitles = listOf("Milestone A"))
        val originalHabitId = fixedRepo.saveHabit(
            HabitEntity(
                name = "Original Linked Habit",
                type = HabitType.NUMERICAL,
                targetValue = 2.0,
                unit = "L",
                startDateIso = "2026-12-10",
                linkedGoalId = originalGoalId,
                linkedTrackerId = waterTracker.id
            )
        )
        val logOutcome = fixedRepo.logHabitValueGuarded(db.habitDao().getHabit(originalHabitId)!!, "2026-12-11", 1.25, waterCupSizeMl = 250)
        assertThat(logOutcome.applied).isTrue()
        val originalTaskId = fixedRepo.saveTask(
            TaskEntity(
                title = "Original Top Priority",
                notes = "Must survive rollback",
                dateIso = "2026-12-12",
                isTopThree = true,
                linkedHabitId = originalHabitId,
                linkedGoalId = originalGoalId
            )
        )
        val originalBlockId = fixedRepo.savePlannerBlock(
            PlannerBlockEntity(
                title = "Original Block",
                dateIso = "2026-12-11",
                startMinutes = 600,
                endMinutes = 660,
                linkedTaskId = originalTaskId
            )
        )
        db.rewardDao().upsert(
            RewardRecordEntity(
                rewardId = "orig_reward",
                milestoneId = "streak_7",
                rewardType = RewardType.BADGE,
                status = RewardLifecycleStatus.EARNED
            )
        )
        prefs.update { it.copy(onboardingCompleted = true, waterCupSizeMl = 300, userName = "OriginalUser") }

        // Build a different valid backup payload to attempt restoring
        val newBackupData = """{"habits":[{"id":88,"name":"Incoming Habit","startDateIso":"2026-12-11"}],"tasks":[{"id":99,"title":"Incoming Task","dateIso":"2026-12-12"}],"settings":{"onboardingCompleted":true,"waterCupSizeMl":500,"userName":"IncomingUser"}}"""
        val newSha = MessageDigest.getInstance("SHA-256")
            .digest(newBackupData.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val newBackupJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":2,"exportedAtMillis":1765000000000,"checksumSha256":"$newSha","data":$newBackupData}"""

        val result = BackupManager.restoreFromJson(
            rawJson = newBackupJson,
            db = db,
            prefs = prefs,
            onReplaceSettings = { throw IllegalStateException("Simulated DataStore write failure") }
        )

        assertThat(result.isFailure).isTrue()
        // Verify full DB + preferences recovery
        assertThat(db.goalDao().getAllGoals().map { it.title }).containsExactly("Original Goal")
        assertThat(db.goalDao().getAllMilestones().map { it.title }).containsExactly("Milestone A")
        val recoveredHabit = db.habitDao().getAllHabits().single()
        assertThat(recoveredHabit.id).isEqualTo(originalHabitId)
        assertThat(recoveredHabit.linkedGoalId).isEqualTo(originalGoalId)
        assertThat(recoveredHabit.linkedTrackerId).isEqualTo(waterTracker.id)
        assertThat(db.habitLogDao().getLog(originalHabitId, "2026-12-11")?.recordedValue).isWithin(0.01).of(1.25)
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, "2026-12-11")?.value).isWithin(0.01).of(1.25)
        val recoveredTask = db.taskDao().getAllTasks().single()
        assertThat(recoveredTask.id).isEqualTo(originalTaskId)
        assertThat(recoveredTask.notes).isEqualTo("Must survive rollback")
        assertThat(recoveredTask.linkedGoalId).isEqualTo(originalGoalId)
        assertThat(db.plannerBlockDao().getAllBlocks().single().id).isEqualTo(originalBlockId)
        assertThat(db.rewardDao().getReward("orig_reward")?.status).isEqualTo(RewardLifecycleStatus.EARNED)
        assertThat(prefs.getSnapshot().userName).isEqualTo("OriginalUser")
        assertThat(prefs.getSnapshot().waterCupSizeMl).isEqualTo(300)
    }

    @Test
    fun `changing water cup size preserves historical hydration volume and paused focus anchor prevents duplicates`() = runTest {
        val fixedRepo = ExecutingRepository(db, clock = FixedExecutingClock(LocalDate.of(2026, 12, 10)))
        ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        val waterTracker = db.personalTrackerDao().getTrackerByKey("water")!!
        val habitId = fixedRepo.saveHabit(
            HabitEntity(
                name = "Drink Water",
                type = HabitType.NUMERICAL,
                targetValue = 2000.0,
                unit = "ml",
                startDateIso = "2026-12-09",
                linkedTrackerId = waterTracker.id
            )
        )

        // Day 1 logged with 200 ml cup size (2 cups = 400 ml / 0.4 L)
        val day1Iso = "2026-12-09"
        repeat(2) {
            val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(waterTracker, waterCupSizeMl = 200)
            fixedRepo.incrementTrackerValueWithLinkedHabits(waterTracker.id, day1Iso, delta, waterCupSizeMl = 200)
        }
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, day1Iso)?.value).isWithin(0.001).of(0.4)
        assertThat(db.habitLogDao().getLog(habitId, day1Iso)?.recordedValue).isWithin(0.01).of(400.0)

        // User changes waterCupSizeMl from 200 ml -> 500 ml; Day 1 physical volume must stay 0.4 L / 400 ml
        prefs.update { it.copy(waterCupSizeMl = 500) }
        val day2Iso = "2026-12-10"
        val delta500 = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(waterTracker, waterCupSizeMl = prefs.getSnapshot().waterCupSizeMl)
        fixedRepo.incrementTrackerValueWithLinkedHabits(waterTracker.id, day2Iso, delta500, waterCupSizeMl = 500)

        assertThat(db.personalTrackerDao().getLog(waterTracker.id, day1Iso)?.value).isWithin(0.001).of(0.4)
        assertThat(db.habitLogDao().getLog(habitId, day1Iso)?.recordedValue).isWithin(0.01).of(400.0)
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, day2Iso)?.value).isWithin(0.001).of(0.5)
        assertThat(db.habitLogDao().getLog(habitId, day2Iso)?.recordedValue).isWithin(0.01).of(500.0)

        // Paused focus recovery preserves exact elapsed seconds across process death, and duplicate finish with same anchor is ignored
        val stableAnchorMs = 1765460000000L
        prefs.update {
            it.copy(
                activeFocusMode = FocusModeType.POMODORO.name,
                activeFocusRunning = false,
                activeFocusStartEpochMs = 0L,
                activeFocusAccumulatedMs = 600_000L,
                activeFocusPlannedSeconds = 1500,
                activeFocusSessionAnchorMs = stableAnchorMs
            )
        }
        val restoredPrefs = prefs.getSnapshot()
        val pausedElapsedMs = FocusTimerEngine.computeElapsedMillis(
            isRunning = restoredPrefs.activeFocusRunning,
            startEpochMs = restoredPrefs.activeFocusStartEpochMs,
            accumulatedMs = restoredPrefs.activeFocusAccumulatedMs,
            nowEpochMs = stableAnchorMs + 3_600_000L
        )
        assertThat(pausedElapsedMs).isEqualTo(600_000L)
        assertThat(
            FocusTimerEngine.computeRemainingSeconds(
                mode = FocusModeType.POMODORO,
                plannedSeconds = restoredPrefs.activeFocusPlannedSeconds,
                elapsedMillis = pausedElapsedMs
            )
        ).isEqualTo(900)
        assertThat(
            FocusTimerEngine.isCountdownFinished(
                mode = FocusModeType.POMODORO,
                plannedSeconds = restoredPrefs.activeFocusPlannedSeconds,
                elapsedMillis = pausedElapsedMs
            )
        ).isFalse()

        val focusHabitId = fixedRepo.saveHabit(
            HabitEntity(name = "Deep Reading", type = HabitType.DURATION, targetValue = 30.0, unit = "min", startDateIso = day2Iso)
        )
        val session = FocusSessionEntity(
            dateIso = day2Iso,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            elapsedSeconds = 1500,
            startedAtMillis = stableAnchorMs,
            endedAtMillis = stableAnchorMs + 1_500_000L,
            completed = true,
            linkedHabitId = focusHabitId
        )
        assertThat(fixedRepo.recordFocusSessionAndCreditHabitOnce(session, updateLinkedHabit = true)).isTrue()
        assertThat(fixedRepo.recordFocusSessionAndCreditHabitOnce(session, updateLinkedHabit = true)).isFalse()
        assertThat(db.focusSessionDao().getAllSessions().count { it.startedAtMillis == stableAnchorMs }).isEqualTo(1)
        assertThat(db.habitLogDao().getLog(focusHabitId, day2Iso)?.recordedValue).isWithin(0.01).of(25.0)
    }

    @Test
    fun `durable restore journal recovers both pre-flip and post-flip process death after app restart`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = File(ctx.cacheDir, "durable_restore_test_${System.currentTimeMillis()}.db")
        val journalFile = File(ctx.cacheDir, "pending_restore_${System.currentTimeMillis()}.json")
        if (dbFile.exists()) dbFile.delete()
        if (journalFile.exists()) journalFile.delete()

        try {
            // Seed pre-restore state on a real file-backed Room database + DataStore
            val initialDb = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val initialRepo = ExecutingRepository(initialDb)
            ExecutingDatabase.seedBuiltInTrackers(initialDb.personalTrackerDao())
            val origGoalId = initialRepo.saveGoal(GoalEntity(title = "Original Marathon"))
            val origHabitId = initialRepo.saveHabit(
                HabitEntity(name = "Original Run", startDateIso = "2026-12-10", linkedGoalId = origGoalId)
            )
            val origTaskId = initialRepo.saveTask(
                TaskEntity(title = "Original Top 3", notes = "Intact", dateIso = "2026-12-12", isTopThree = true)
            )
            prefs.update { it.copy(onboardingCompleted = true, waterCupSizeMl = 300, userName = "PreCrashUser") }

            val incomingData = """{"habits":[{"id":77,"name":"Incoming Habit","startDateIso":"2026-12-11"}],"tasks":[{"id":88,"title":"Incoming Task","dateIso":"2026-12-12","isTopThree":true}],"settings":{"onboardingCompleted":true,"waterCupSizeMl":500,"userName":"RestoredUser"}}"""
            val incomingSha = MessageDigest.getInstance("SHA-256")
                .digest(incomingData.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val incomingJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":2,"exportedAtMillis":1765000000000,"checksumSha256":"$incomingSha","data":$incomingData}"""

            // Case A: Simulated process death right AFTER Room commit, BEFORE journal phase flip
            val crashPreFlip = BackupManager.restoreFromJson(
                rawJson = incomingJson,
                db = initialDb,
                prefs = prefs,
                journalFile = journalFile,
                onAfterDbCommit = { throw IllegalStateException("Simulated process death after Room commit") }
            )
            assertThat(crashPreFlip.isFailure).isTrue()
            assertThat(journalFile.exists()).isTrue()
            initialDb.close()

            // Simulate application restart with reopened DB & PreferencesRepository
            val restartedDb1 = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val restartedPrefs1 = PreferencesRepository(ctx)
            assertThat(BackupManager.recoverPendingRestoreIfNeeded(restartedDb1, restartedPrefs1, journalFile)).isTrue()
            assertThat(journalFile.exists()).isFalse()
            assertThat(restartedDb1.goalDao().getAllGoals().map { it.title }).containsExactly("Original Marathon")
            assertThat(restartedDb1.habitDao().getHabit(origHabitId)?.name).isEqualTo("Original Run")
            assertThat(restartedDb1.taskDao().getTask(origTaskId)?.notes).isEqualTo("Intact")
            assertThat(restartedPrefs1.getSnapshot().userName).isEqualTo("PreCrashUser")
            assertThat(restartedPrefs1.getSnapshot().waterCupSizeMl).isEqualTo(300)

            // Case B: Simulated process death AFTER journal flip to DB_COMMITTED_PREFS_PENDING, BEFORE DataStore completes
            val crashPostFlip = BackupManager.restoreFromJson(
                rawJson = incomingJson,
                db = restartedDb1,
                prefs = restartedPrefs1,
                journalFile = journalFile,
                onAfterJournalPhaseFlip = { throw IllegalStateException("Simulated process death before DataStore replace") }
            )
            assertThat(crashPostFlip.isFailure).isTrue()
            assertThat(journalFile.exists()).isTrue()
            restartedDb1.close()

            // Reopen again -> recovery completes DataStore replacement so DB and DataStore match restored backup
            val restartedDb2 = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
                .allowMainThreadQueries()
                .build()
            val restartedPrefs2 = PreferencesRepository(ctx)
            assertThat(BackupManager.recoverPendingRestoreIfNeeded(restartedDb2, restartedPrefs2, journalFile)).isTrue()
            assertThat(journalFile.exists()).isFalse()
            assertThat(restartedDb2.habitDao().getAllHabits().map { it.name }).containsExactly("Incoming Habit")
            assertThat(restartedDb2.taskDao().getAllTasks().map { it.title }).containsExactly("Incoming Task")
            assertThat(restartedPrefs2.getSnapshot().userName).isEqualTo("RestoredUser")
            assertThat(restartedPrefs2.getSnapshot().waterCupSizeMl).isEqualTo(500)
            restartedDb2.close()
        } finally {
            if (dbFile.exists()) dbFile.delete()
            if (journalFile.exists()) journalFile.delete()
        }
    }

    @Test
    fun `ambiguous and trimmed schemaVersion 1 backups preserve tasks without silent conversion`() = runTest {
        // 1. Trimmed habit (defaults omitted) + modern settings -> MUST NOT trigger legacy conversion
        val trimmedModernData = """{"habits":[{"id":1,"name":"Trimmed Habit","startDateIso":"2026-12-10"}],"tasks":[{"id":2,"title":"Top 3 Priority","notes":"Keep intact","dateIso":"2026-12-12","isTopThree":true}],"settings":{"appEdition":"CLASSIC","onboardingCompleted":true}}"""
        val trimmedSha = MessageDigest.getInstance("SHA-256")
            .digest(trimmedModernData.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val trimmedJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$trimmedSha","data":$trimmedModernData}"""

        val trimmedPreview = (BackupManager.validateAndPreview(trimmedJson) as BackupValidationResult.Valid).preview
        assertThat(trimmedPreview.isLegacyV1Migration).isFalse()
        assertThat(BackupManager.restoreFromJson(trimmedJson, db, prefs).isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.taskDao().getAllTasks().single().title).isEqualTo("Top 3 Priority")

        // 2. Ambiguous 0-habit schemaVersion=1 fixture -> preserves tasks & plannerBlocks losslessly without silent conversion
        val ambiguousData = """{"habits":[],"tasks":[{"id":10,"title":"Ambiguous Task","dateIso":"2026-12-12","isTopThree":true}],"plannerBlocks":[{"id":11,"title":"Ambiguous Block","dateIso":"2026-12-11","startMinutes":540,"endMinutes":600}],"settings":{"onboardingCompleted":true}}"""
        val ambiguousSha = MessageDigest.getInstance("SHA-256")
            .digest(ambiguousData.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val ambiguousJson = """{"app":"EXECUTING","vendor":"EVOREZ LABS","schemaVersion":1,"exportedAtMillis":1765000000000,"checksumSha256":"$ambiguousSha","data":$ambiguousData}"""

        val ambiguousPreview = (BackupManager.validateAndPreview(ambiguousJson) as BackupValidationResult.Valid).preview
        assertThat(ambiguousPreview.isLegacyV1Migration).isFalse()
        assertThat(BackupManager.restoreFromJson(ambiguousJson, db, prefs).isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits()).isEmpty()
        assertThat(db.taskDao().getAllTasks().single().title).isEqualTo("Ambiguous Task")
        assertThat(db.plannerBlockDao().getAllBlocks().single().title).isEqualTo("Ambiguous Block")
    }

    @Test
    fun `concurrent rapid increments, stale undo protection after subsequent edit, and concurrent focus dedup hold`() = runTest {
        ExecutingDatabase.seedBuiltInTrackers(db.personalTrackerDao())
        val waterTracker = db.personalTrackerDao().getTrackerByKey("water")!!
        val todayIso = LocalDate.now().toString()
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Hydration Sync",
                type = HabitType.NUMERICAL,
                targetValue = 2500.0,
                unit = "ml",
                startDateIso = todayIso,
                linkedTrackerId = waterTracker.id
            )
        )

        // 1. Concurrent rapid increments (6 parallel +250 ml increments = 1500 ml / 1.5 L, zero lost updates)
        coroutineScope {
            (1..6).map {
                async {
                    repo.incrementHabitValueGuarded(habitId, todayIso, 250.0, waterCupSizeMl = 250)
                }
            }.awaitAll()
        }
        assertThat(db.habitLogDao().getLog(habitId, todayIso)?.recordedValue).isWithin(0.01).of(1500.0)
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, todayIso)?.value).isWithin(0.001).of(1.5)

        // 2. Stale undo protection after subsequent edit
        val staleHabitOutcome = repo.incrementHabitValueGuarded(habitId, todayIso, 250.0, waterCupSizeMl = 250) // 1750 ml
        val subsequentHabitOutcome = repo.logHabitValueGuarded(db.habitDao().getHabit(habitId)!!, todayIso, 2250.0, waterCupSizeMl = 250)
        assertThat(subsequentHabitOutcome.applied).isTrue()

        // Attempting to undo the stale 1500->1750 action must NOT clobber 2250 ml
        val staleHabitUndoApplied = repo.restoreHabitLog(
            habitId = habitId,
            dateIso = todayIso,
            previous = staleHabitOutcome.previousLog,
            linkedTrackerId = staleHabitOutcome.linkedTrackerId,
            previousTrackerLog = staleHabitOutcome.previousTrackerLog,
            previousSiblingHabitLogs = staleHabitOutcome.previousSiblingHabitLogs,
            expectedRecordedValue = staleHabitOutcome.newRecordedValue
        )
        assertThat(staleHabitUndoApplied).isFalse()
        assertThat(db.habitLogDao().getLog(habitId, todayIso)?.recordedValue).isWithin(0.01).of(2250.0)
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, todayIso)?.value).isWithin(0.001).of(2.25)

        // Stale tracker undo after subsequent tracker edit must also be rejected cleanly
        val staleTrackerOutcome = repo.incrementTrackerValueWithLinkedHabits(waterTracker.id, todayIso, 0.25, waterCupSizeMl = 250) // 2.5 L
        repo.logTrackerValueWithLinkedHabits(waterTracker.id, todayIso, 3.0, waterCupSizeMl = 250)
        assertThat(repo.restoreTrackerAndHabitLogs(staleTrackerOutcome, requireUnmodifiedSinceOutcome = true)).isFalse()
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, todayIso)?.value).isWithin(0.001).of(3.0)
        assertThat(db.habitLogDao().getLog(habitId, todayIso)?.recordedValue).isWithin(0.01).of(3000.0)

        // Latest tracker edit CAN still be undone cleanly
        val latestTrackerOutcome = repo.incrementTrackerValueWithLinkedHabits(waterTracker.id, todayIso, 0.25, waterCupSizeMl = 250) // 3.25 L
        assertThat(repo.restoreTrackerAndHabitLogs(latestTrackerOutcome, requireUnmodifiedSinceOutcome = true)).isTrue()
        assertThat(db.personalTrackerDao().getLog(waterTracker.id, todayIso)?.value).isWithin(0.001).of(3.0)

        // 3. Concurrent Focus duplicate-credit protection
        val focusHabitId = repo.saveHabit(
            HabitEntity(name = "Concurrent Focus", type = HabitType.DURATION, targetValue = 30.0, unit = "min", startDateIso = todayIso)
        )
        val anchorMs = 1765470000000L
        val session = FocusSessionEntity(
            dateIso = todayIso,
            mode = FocusModeType.POMODORO,
            phase = FocusSessionPhase.WORK,
            plannedSeconds = 1500,
            elapsedSeconds = 1500,
            startedAtMillis = anchorMs,
            endedAtMillis = anchorMs + 1_500_000L,
            completed = true,
            linkedHabitId = focusHabitId
        )
        val focusResults = coroutineScope {
            (1..4).map {
                async { repo.recordFocusSessionAndCreditHabitOnce(session, updateLinkedHabit = true) }
            }.awaitAll()
        }
        assertThat(focusResults.count { it }).isEqualTo(1)
        assertThat(db.focusSessionDao().getAllSessions().count { it.startedAtMillis == anchorMs }).isEqualTo(1)
        assertThat(db.habitLogDao().getLog(focusHabitId, todayIso)?.recordedValue).isWithin(0.01).of(25.0)
    }
}

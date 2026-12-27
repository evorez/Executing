package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.preferences.SkippedTaskKeyStore
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DayClosingEngine
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.SwipeActionDirection
import `in`.evorez.executing.ui.components.SwipeGesturePhysics
import `in`.evorez.executing.ui.taskSkipKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class SwipeGestureAndTaskActionsTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private val today = LocalDate.of(2026, 6, 15)
    private val clock = FixedExecutingClock(
        today.atTime(10, 0).toInstant(ZoneOffset.UTC),
        ZoneOffset.UTC
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `swipe physics maps right to COMPLETE left to SKIP and snaps back below threshold`() {
        val threshold = SwipeGesturePhysics.computeThresholdPx(
            widthPx = 400f,
            minThresholdPx = 82f,
            maxThresholdPx = 132f
        )
        assertThat(threshold).isWithin(0.01f).of(112f)

        // Right past threshold -> COMPLETE
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 115f,
                velocityPxPerSec = 0f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.COMPLETE)

        // Left past threshold -> SKIP
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = -115f,
                velocityPxPerSec = 0f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.SKIP)

        // Insufficient slow drag -> NONE (snap back)
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 60f,
                velocityPxPerSec = 100f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.NONE)
    }

    @Test
    fun `swipe physics respects flick velocity assist but rejects tiny accidental jitter`() {
        val threshold = 100f
        // Flick past 45% threshold commits
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 52f,
                velocityPxPerSec = 1200f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.COMPLETE)
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = -52f,
                velocityPxPerSec = -1200f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.SKIP)

        // Tiny accidental jitter < 45% threshold does NOT trigger even with fast velocity
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 20f,
                velocityPxPerSec = 2000f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.NONE)
    }

    @Test
    fun `directional locks and gesture commit lock prevent duplicate or disallowed swipes`() {
        val threshold = 100f
        // Already completed: cannot swipe right to complete again, rubber-bands cleanly
        val rubberRight = SwipeGesturePhysics.clampDragOffset(
            rawOffsetPx = 150f,
            maxSwipeDistancePx = 160f,
            canSwipeComplete = false,
            canSwipeSkip = true
        )
        assertThat(rubberRight).isLessThan(threshold * 0.4f)
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 150f,
                velocityPxPerSec = 1500f,
                thresholdPx = threshold,
                canSwipeComplete = false,
                canSwipeSkip = true,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.NONE)

        // Already skipped: cannot swipe left to skip again
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = -150f,
                velocityPxPerSec = -1500f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = false,
                isLocked = false
            )
        ).isEqualTo(SwipeActionDirection.NONE)

        // Single-trigger lock prevents re-firing mid-animation
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 150f,
                velocityPxPerSec = 1500f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = true
            )
        ).isEqualTo(SwipeActionDirection.NONE)
    }

    @Test
    fun `skippedTaskKeys persist cleanly in AppSettings JSON and PreferencesDataStore`(): Unit = runBlocking {
        val key = taskSkipKey(42L, today.toString())
        assertThat(key).isEqualTo("42|2026-06-15")

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val inputSettings = AppSettings(skippedTaskKeys = setOf(key))
        val encoded = json.encodeToString(inputSettings)
        val decoded = json.decodeFromString<AppSettings>(encoded)
        assertThat(decoded.skippedTaskKeys).containsExactly(key)

        prefs.update { it.copy(skippedTaskKeys = setOf(key)) }
        val persisted = prefs.settingsFlow.first()
        assertThat(persisted.skippedTaskKeys).containsExactly(key)
    }

    @Test
    fun `habit skip and numeric completion persist and undo cleanly without distorting ranking`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)
        val numericHabitId = repo.saveHabit(
            HabitEntity(
                name = "Hydration",
                type = HabitType.NUMERICAL,
                targetValue = 8.0,
                unit = "glasses",
                scheduleType = ScheduleType.DAILY,
                startDateIso = today.toString(),
                createdAtMillis = Instant.now().toEpochMilli()
            )
        )
        val habit = db.habitDao().getHabit(numericHabitId)!!
        val todayIso = today.toString()

        // Partial progress 3/8
        repo.logHabitValueGuarded(habit, todayIso, 3.0, "", today, 250)
        // Swipe Complete jumps to full target 8/8
        val completeOutcome = repo.logHabitValueGuarded(
            habit,
            todayIso,
            HabitScheduleEngine.effectiveTargetValue(habit),
            "",
            today,
            250
        )
        assertThat(completeOutcome.applied).isTrue()
        assertThat(db.habitLogDao().getLog(habit.id, todayIso)?.state).isEqualTo(HabitDayState.COMPLETED)

        // Undo restores partial 3/8 progress
        val restoredPartial = repo.restoreHabitLog(
            habitId = habit.id,
            dateIso = todayIso,
            previous = completeOutcome.previousLog,
            highestObservedDate = today,
            linkedTrackerId = completeOutcome.linkedTrackerId,
            previousTrackerLog = completeOutcome.previousTrackerLog,
            previousSiblingHabitLogs = completeOutcome.previousSiblingHabitLogs,
            expectedRecordedValue = completeOutcome.newRecordedValue
        )
        assertThat(restoredPartial).isTrue()
        assertThat(db.habitLogDao().getLog(habit.id, todayIso)?.recordedValue).isWithin(0.01).of(3.0)

        // Swipe Skip sets INTENTIONALLY_SKIPPED and does NOT grant genuine ranking credit
        val skipOutcome = repo.setHabitExplicitStateGuarded(
            habitId = habit.id,
            dateIso = todayIso,
            state = HabitDayState.INTENTIONALLY_SKIPPED,
            value = 0.0,
            highestObservedDate = today,
            waterCupSizeMl = 250
        )
        assertThat(skipOutcome.applied).isTrue()
        val skippedLog = db.habitLogDao().getLog(habit.id, todayIso)
        assertThat(skippedLog?.state).isEqualTo(HabitDayState.INTENTIONALLY_SKIPPED)

        val ranking = DisciplineRankingEngine.evaluate(
            habits = listOf(habit),
            logs = listOfNotNull(skippedLog),
            tasks = listOf(TaskEntity(id = 99L, title = "Skipped standalone task", dateIso = todayIso, isCompleted = false)),
            today = today
        )
        assertThat(ranking.state.totalGenuineQualifyingDays).isEqualTo(0)
        assertThat(ranking.state.highestEarnedRank).isEqualTo(DisciplineRank.UNRANKED)

        val stats = ExecutionStatsCalculator.computeStats(
            habits = listOf(habit),
            logs = listOfNotNull(skippedLog),
            startDate = today,
            endDate = today,
            tasks = listOf(TaskEntity(id = 99L, title = "Skipped standalone task", dateIso = todayIso, isCompleted = false)),
            today = today
        )
        assertThat(stats.completionSummary.completedCount).isEqualTo(0)
        assertThat(stats.periodScore.totalScore ?: 0).isEqualTo(0)
    }

    @Test
    fun `density-aware flick velocity horizontal intent lock and RTL mirroring behave accurately`() {
        val vel1x = SwipeGesturePhysics.computeFlickVelocityPxPerSec(1.0f)
        val vel3x = SwipeGesturePhysics.computeFlickVelocityPxPerSec(3.0f)
        assertThat(vel3x).isWithin(0.01f).of(vel1x * 3f)

        // Horizontal intent rejects diagonal and vertical scrolling
        assertThat(SwipeGesturePhysics.isHorizontalIntentDominant(45f, 12f)).isTrue()
        assertThat(SwipeGesturePhysics.isHorizontalIntentDominant(24f, 24f)).isFalse()
        assertThat(SwipeGesturePhysics.isHorizontalIntentDominant(12f, 45f)).isFalse()

        // High-density screen requires proportional px/sec velocity
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 60f,
                velocityPxPerSec = vel1x + 50f,
                thresholdPx = 100f,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                minFlickVelocityPxPerSec = vel3x
            )
        ).isEqualTo(SwipeActionDirection.NONE)
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 60f,
                velocityPxPerSec = vel3x + 50f,
                thresholdPx = 100f,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                minFlickVelocityPxPerSec = vel3x
            )
        ).isEqualTo(SwipeActionDirection.COMPLETE)

        // RTL mirrors Left -> COMPLETE and Right -> SKIP
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = -115f,
                velocityPxPerSec = 0f,
                thresholdPx = 100f,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                isRtl = true
            )
        ).isEqualTo(SwipeActionDirection.COMPLETE)
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 115f,
                velocityPxPerSec = 0f,
                thresholdPx = 100f,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                isRtl = true
            )
        ).isEqualTo(SwipeActionDirection.SKIP)

        // RTL directional lock rubber-bands left when complete is disallowed
        val rtlLockedLeft = SwipeGesturePhysics.clampDragOffset(
            rawOffsetPx = -150f,
            maxSwipeDistancePx = 160f,
            canSwipeComplete = false,
            canSwipeSkip = true,
            isRtl = true
        )
        assertThat(rtlLockedLeft).isGreaterThan(-40f)
    }

    @Test
    fun `skipped habits and tasks are excluded from SmartNextAction and DayClosing`() {
        val todayIso = today.toString()
        val skippedHabit = HabitEntity(
            id = 10L,
            name = "Skipped Habit",
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso,
            isTopThree = true
        )
        val activeHabit = HabitEntity(
            id = 11L,
            name = "Active Habit",
            scheduleType = ScheduleType.DAILY,
            startDateIso = todayIso
        )
        val skippedLog = HabitLogEntity(
            habitId = 10L,
            dateIso = todayIso,
            state = HabitDayState.INTENTIONALLY_SKIPPED,
            recordedValue = 0.0
        )
        val skippedTask = TaskEntity(
            id = 20L,
            title = "Skipped Task",
            dateIso = todayIso,
            isTopThree = true,
            isCompleted = false
        )
        val activeTask = TaskEntity(
            id = 21L,
            title = "Active Task",
            dateIso = todayIso,
            isCompleted = false
        )
        val skippedKeys = setOf(taskSkipKey(20L, todayIso))
        val settings = AppSettings(
            showSmartNextAction = true,
            showDayClosingPrompt = false,
            skippedTaskKeys = skippedKeys
        )

        val recs = SmartNextActionEngine.rankRecommendations(
            today = today,
            nowMinutes = 10 * 60,
            habits = listOf(skippedHabit, activeHabit),
            habitLogs = listOf(skippedLog),
            tasks = listOf(skippedTask, activeTask),
            blocks = emptyList(),
            trackers = emptyList(),
            settings = settings
        )
        val keys = recs.map { it.key }
        assertThat(keys).doesNotContain("habit:10")
        assertThat(keys).doesNotContain("task:20")
        assertThat(keys).containsAtLeast("habit:11", "task:21")

        val summary = DayClosingEngine.buildSummary(
            today = today,
            habits = listOf(skippedHabit, activeHabit),
            habitLogs = listOf(skippedLog),
            tasks = listOf(skippedTask, activeTask),
            focusSessions = emptyList(),
            trackers = emptyList(),
            trackerLogs = emptyList(),
            journalEntries = emptyList(),
            skippedTaskKeys = skippedKeys
        )
        assertThat(summary.remainingHabits.map { it.id }).containsExactly(11L)
        assertThat(summary.remainingTasks.map { it.id }).containsExactly(21L)
        assertThat(summary.eligibleRolloverTasks.map { it.id }).containsExactly(21L)
    }

    @Test
    fun `skippedTaskKeys lifecycle sanitizes bounds and survives backup restore and full wipe`(): Unit = runBlocking {
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        // Deletion / reschedule cleanup removes only target task keys
        val k1 = taskSkipKey(1L, todayIso)
        val k2 = taskSkipKey(2L, todayIso)
        val afterRemove = SkippedTaskKeyStore.removeTaskKeys(setOf(k1, k2), 1L)
        assertThat(afterRemove).containsExactly(k2)

        // Independent delta undo preserves concurrent skip keys
        val afterSkipA = setOf(k1)
        val afterSkipB = afterSkipA + k2
        val afterUndoA = afterSkipB - k1
        assertThat(afterUndoA).containsExactly(k2)

        // Valid skips beyond 500 entries are NEVER silently dropped; only malformed keys are stripped
        val largeValidSet = (1..650).map { i ->
            taskSkipKey(i.toLong(), today.minusDays((650 - i).toLong()).toString())
        }.toSet() + setOf("bad-key", "0|$todayIso", "5|not-a-date")
        val sanitizedLarge = SkippedTaskKeyStore.sanitize(largeValidSet)
        assertThat(sanitizedLarge).hasSize(650)
        assertThat(sanitizedLarge).contains(taskSkipKey(1L, today.minusDays(649).toString()))
        assertThat(sanitizedLarge).contains(taskSkipKey(650L, todayIso))
        assertThat(sanitizedLarge).doesNotContain("bad-key")

        // Sanitization against live tasks strips completed, rescheduled, and deleted tasks
        val validTasks = mapOf(
            1L to (todayIso to false),
            2L to (tomorrowIso to false), // rescheduled away from todayIso
            3L to (todayIso to true)      // completed
        )
        val sanitized = SkippedTaskKeyStore.sanitize(
            keys = setOf(taskSkipKey(1L, todayIso), taskSkipKey(2L, todayIso), taskSkipKey(3L, todayIso), taskSkipKey(99L, todayIso)),
            validTasksById = validTasks
        )
        assertThat(sanitized).containsExactly(taskSkipKey(1L, todayIso))

        // Reconciling >500 live tasks keeps all valid pending skips while dropping stale ones
        val largeLiveTasks = (1..600).associate { i ->
            val iso = today.minusDays((600 - i).toLong()).toString()
            i.toLong() to (iso to (i == 10)) // task 10 is completed; all other 599 are pending
        }
        val largeKeys = (1..605).map { i ->
            taskSkipKey(i.toLong(), today.minusDays((600 - i).toLong()).toString())
        }.toSet()
        val reconciledLarge = SkippedTaskKeyStore.sanitize(largeKeys, validTasksById = largeLiveTasks)
        assertThat(reconciledLarge).hasSize(599)
        assertThat(reconciledLarge).doesNotContain(taskSkipKey(10L, today.minusDays(590).toString()))
        assertThat(reconciledLarge).doesNotContain(taskSkipKey(601L, today.plusDays(1).toString()))

        // Backup export -> restore sanitizes stale skip keys, and clearAllUserData wipes them
        val t1Id = db.taskDao().insert(TaskEntity(title = "Keep Skipped", dateIso = todayIso, isCompleted = false))
        val t2Id = db.taskDao().insert(TaskEntity(title = "Completed", dateIso = todayIso, isCompleted = true))
        val keepKey = taskSkipKey(t1Id, todayIso)
        val staleKey = taskSkipKey(t2Id, todayIso)
        val orphanKey = taskSkipKey(9999L, todayIso)
        val initialSettings = AppSettings(
            onboardingCompleted = true,
            skippedTaskKeys = setOf(keepKey, staleKey, orphanKey)
        )
        prefs.replaceAll(initialSettings)

        val backupJson = BackupManager.createBackupJson(db, prefs)
        BackupManager.clearAllUserData(db, prefs, context = null)
        assertThat(prefs.getSnapshot().skippedTaskKeys).isEmpty()

        val restoreRes = BackupManager.restoreFromJson(
            db = db,
            prefs = prefs,
            rawJson = backupJson,
            onReplaceSettings = { restored -> prefs.replaceAll(restored) }
        )
        assertThat(restoreRes.isSuccess).isTrue()
        assertThat(prefs.getSnapshot().skippedTaskKeys).containsExactly(keepKey)

        BackupManager.clearAllUserData(db, prefs, context = null)
        assertThat(prefs.getSnapshot().skippedTaskKeys).isEmpty()
    }

    @Test
    fun `rtl swipe physics mirrors right to SKIP and left to COMPLETE cleanly`() {
        val threshold = 100f
        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = -108f,
                velocityPxPerSec = 0f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                isRtl = true
            )
        ).isEqualTo(SwipeActionDirection.COMPLETE)

        assertThat(
            SwipeGesturePhysics.evaluateSwipeOutcome(
                offsetPx = 108f,
                velocityPxPerSec = 0f,
                thresholdPx = threshold,
                canSwipeComplete = true,
                canSwipeSkip = true,
                isLocked = false,
                isRtl = true
            )
        ).isEqualTo(SwipeActionDirection.SKIP)

        // Vertical drag dominance must yield to scroll containers
        assertThat(SwipeGesturePhysics.isHorizontalIntentDominant(totalDx = 12f, totalDy = 24f)).isFalse()
        assertThat(SwipeGesturePhysics.isHorizontalIntentDominant(totalDx = 32f, totalDy = 14f)).isTrue()
    }
}

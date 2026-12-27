package `in`.evorez.executing

import `in`.evorez.executing.ui.*
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.QuickLogKind
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class QuickLogAndOneTapCompletionTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private val today = LocalDate.of(2026, 6, 15)
    private val todayIso = today.toString()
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
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `one-tap completion completes boolean numerical duration and avoidance habits without inverting avoidance`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)

        val boolId = repo.saveHabit(
            HabitEntity(
                name = "Morning Stretch",
                type = HabitType.BOOLEAN,
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val numId = repo.saveHabit(
            HabitEntity(
                name = "Read Book",
                type = HabitType.NUMERICAL,
                targetValue = 20.0,
                unit = "pages",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val durId = repo.saveHabit(
            HabitEntity(
                name = "Deep Work",
                type = HabitType.DURATION,
                targetValue = 1.0,
                durationMinutes = 45,
                unit = "min",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val avoidId = repo.saveHabit(
            HabitEntity(
                name = "No Sugar",
                type = HabitType.AVOIDANCE,
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )

        val boolHabit = db.habitDao().getHabit(boolId)!!
        val numHabit = db.habitDao().getHabit(numId)!!
        val durHabit = db.habitDao().getHabit(durId)!!
        val avoidHabit = db.habitDao().getHabit(avoidId)!!

        val boolRes = repo.toggleHabitCompletionGuarded(boolHabit, todayIso)
        val numRes = repo.toggleHabitCompletionGuarded(numHabit, todayIso)
        val durRes = repo.toggleHabitCompletionGuarded(durHabit, todayIso)
        val avoidRes = repo.toggleHabitCompletionGuarded(avoidHabit, todayIso)

        assertThat(boolRes.applied).isTrue()
        assertThat(numRes.applied).isTrue()
        assertThat(durRes.applied).isTrue()
        assertThat(avoidRes.applied).isTrue()

        val boolLog = db.habitLogDao().getLog(boolId, todayIso)!!
        val numLog = db.habitLogDao().getLog(numId, todayIso)!!
        val durLog = db.habitLogDao().getLog(durId, todayIso)!!
        val avoidLog = db.habitLogDao().getLog(avoidId, todayIso)!!

        assertThat(boolLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(numLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(numLog.recordedValue).isWithin(0.01).of(20.0)
        // Duration must use effectiveTargetValue (45m), not targetValue=1.0
        assertThat(durLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(durLog.recordedValue).isWithin(0.01).of(45.0)
        // Avoidance completion marks COMPLETED with 1.0 (never inverted)
        assertThat(avoidLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(avoidLog.recordedValue).isWithin(0.01).of(1.0)
        assertThat(HabitScheduleEngine.evaluateLogState(avoidHabit, 0.0)).isEqualTo(HabitDayState.MISSED)
    }

    @Test
    fun `partial progress preserved for exact Undo after one-tap completion`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)

        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Pushups",
                type = HabitType.NUMERICAL,
                targetValue = 50.0,
                unit = "reps",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!

        // Save partial 20 / 50 with a note
        repo.logHabitValueGuarded(habit, todayIso, 20.0, note = "Morning set")
        val partialLog = db.habitLogDao().getLog(habitId, todayIso)!!
        assertThat(partialLog.state).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
        assertThat(partialLog.recordedValue).isWithin(0.01).of(20.0)

        // One-tap completion reaches target 50/50 and preserves note & previousLog=20.0
        val completeOutcome = repo.toggleHabitCompletionGuarded(habit, todayIso)
        assertThat(completeOutcome.applied).isTrue()
        assertThat(completeOutcome.previousLog?.recordedValue).isWithin(0.01).of(20.0)

        val completedLog = db.habitLogDao().getLog(habitId, todayIso)!!
        assertThat(completedLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(completedLog.recordedValue).isWithin(0.01).of(50.0)
        assertThat(completedLog.note).isEqualTo("Morning set")

        // Undo restores exact partial 20 / 50
        repo.restoreHabitLog(
            habitId = habitId,
            dateIso = todayIso,
            previous = completeOutcome.previousLog,
            linkedTrackerId = completeOutcome.linkedTrackerId,
            previousTrackerLog = completeOutcome.previousTrackerLog,
            previousSiblingHabitLogs = completeOutcome.previousSiblingHabitLogs
        )
        val undoneLog = db.habitLogDao().getLog(habitId, todayIso)!!
        assertThat(undoneLog.state).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
        assertThat(undoneLog.recordedValue).isWithin(0.01).of(20.0)
        assertThat(undoneLog.note).isEqualTo("Morning set")
    }

    @Test
    fun `over-target values are never reduced by one-tap completion or quick-log complete`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)

        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Water",
                type = HabitType.NUMERICAL,
                targetValue = 8.0,
                unit = "glasses",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!
        // Over-target 11 / 8
        repo.logHabitValueGuarded(habit, todayIso, 11.0, note = "Hot day")
        assertThat(db.habitLogDao().getLog(habitId, todayIso)?.recordedValue).isWithin(0.01).of(11.0)

        // Resolving complete target never reduces over-target
        val resolved = QuickLogEngine.resolveCompleteTargetValue(
            existingLogged = 11.0,
            draftValue = 8.0,
            target = 8.0
        )
        assertThat(resolved).isWithin(0.01).of(11.0)

        // Direct toggle when an existing log has >= target (11.0) and isn't COMPLETED keeps 11.0
        val existingOver = db.habitLogDao().getLog(habitId, todayIso)!!
        db.habitLogDao().upsert(existingOver.copy(state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 11.0))
        repo.toggleHabitCompletionGuarded(habit, todayIso)
        val afterToggle = db.habitLogDao().getLog(habitId, todayIso)!!
        assertThat(afterToggle.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(afterToggle.recordedValue).isWithin(0.01).of(11.0)
    }

    @Test
    fun `target of 1 omits meaningless percentage presets while fractional and duration targets format cleanly`() {
        val targetOnePresets = QuickLogEngine.buildQuickPresets(
            kind = QuickLogKind.NUMERICAL,
            target = 1.0,
            unit = "session"
        )
        assertThat(targetOnePresets).isEmpty()

        val snapOne = QuickLogEngine.snapSliderValue(
            fraction = 0.6f,
            sliderMax = 1.0,
            target = 1.0,
            kind = QuickLogKind.NUMERICAL,
            unit = "session"
        )
        assertThat(snapOne).isWithin(0.01).of(1.0)

        // Fractional hydration target 2.5 L
        val waterPresets = QuickLogEngine.buildQuickPresets(
            kind = QuickLogKind.HYDRATION,
            target = 2.5,
            unit = "L",
            waterCupSizeMl = 250
        )
        assertThat(waterPresets.map { it.label }).containsAtLeast("+0.25 L", "+0.5 L", "+0.75 L", "100%")
        assertThat(QuickLogEngine.formatHeroReadout(1.25, 2.5, "L", QuickLogKind.HYDRATION)).isEqualTo("1.25 / 2.5 L")

        // Duration h/m formatting & presets
        assertThat(QuickLogEngine.formatDurationMinutes(90.0)).isEqualTo("1h 30m")
        assertThat(QuickLogEngine.formatHeroReadout(45.0, 90.0, "min", QuickLogKind.DURATION)).isEqualTo("45m / 1h 30m")
        val durPresets = QuickLogEngine.buildQuickPresets(QuickLogKind.DURATION, 60.0, "min")
        assertThat(durPresets.map { it.label }).containsExactly("15m", "30m", "45m", "1h").inOrder()

        // Integer slider snapping
        val snappedInt = QuickLogEngine.snapSliderValue(
            fraction = 0.49f,
            sliderMax = 8.0,
            target = 8.0,
            kind = QuickLogKind.NUMERICAL,
            unit = "glasses"
        )
        assertThat(snappedInt).isWithin(0.001).of(4.0)
    }

    @Test
    fun `linked tracker syncs bidirectionally on one-tap completion and restores cleanly on Undo`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)

        val waterId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "water",
                name = "Water",
                unit = "L",
                dailyTarget = 2.0,
                minScale = 0.0,
                maxScale = 5.0,
                step = 0.25,
                isBuiltIn = true
            )
        )
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Drink Water",
                type = HabitType.NUMERICAL,
                targetValue = 8.0,
                unit = "glasses",
                linkedTrackerId = waterId,
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!

        // Partial log 4 glasses -> 1.0 L
        repo.logHabitValueGuarded(habit, todayIso, 4.0)
        val partialTracker = db.personalTrackerDao().getLog(waterId, todayIso)!!
        assertThat(partialTracker.value).isWithin(0.05).of(1.0)

        // One-tap completion -> 8 glasses -> 2.0 L
        val outcome = repo.toggleHabitCompletionGuarded(habit, todayIso)
        assertThat(outcome.applied).isTrue()
        assertThat(db.personalTrackerDao().getLog(waterId, todayIso)!!.value).isWithin(0.05).of(2.0)

        // Undo restores both habit to 4 glasses AND linked water tracker to 1.0 L
        repo.restoreHabitLog(
            habitId = habitId,
            dateIso = todayIso,
            previous = outcome.previousLog,
            linkedTrackerId = outcome.linkedTrackerId,
            previousTrackerLog = outcome.previousTrackerLog,
            previousSiblingHabitLogs = outcome.previousSiblingHabitLogs
        )
        assertThat(db.habitLogDao().getLog(habitId, todayIso)!!.recordedValue).isWithin(0.01).of(4.0)
        assertThat(db.personalTrackerDao().getLog(waterId, todayIso)!!.value).isWithin(0.05).of(1.0)
    }

    @Test
    fun `historical restrictions block future days and older habit days while allowing unlinked past tracker logs`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)
        val tomorrowIso = today.plusDays(1).toString()
        val threeDaysAgoIso = today.minusDays(3).toString()
        val yesterdayIso = today.minusDays(1).toString()

        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Focus",
                type = HabitType.NUMERICAL,
                targetValue = 5.0,
                unit = "blocks",
                scheduleType = ScheduleType.DAILY,
                startDateIso = threeDaysAgoIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!

        assertThat(repo.toggleHabitCompletionGuarded(habit, tomorrowIso).applied).isFalse()
        assertThat(repo.toggleHabitCompletionGuarded(habit, threeDaysAgoIso).applied).isFalse()
        assertThat(repo.toggleHabitCompletionGuarded(habit, yesterdayIso).applied).isTrue()

        val customTrackerId = db.personalTrackerDao().upsertTracker(
            PersonalTrackerEntity(
                key = "caffeine",
                name = "Caffeine",
                unit = "mg",
                dailyTarget = 200.0,
                minScale = 0.0,
                maxScale = 600.0,
                step = 50.0
            )
        )
        // Unlinked tracker: future rejected, 3-days-ago allowed
        assertThat(repo.logTrackerValueWithLinkedHabits(customTrackerId, tomorrowIso, 100.0).applied).isFalse()
        assertThat(repo.logTrackerValueWithLinkedHabits(customTrackerId, threeDaysAgoIso, 100.0).applied).isTrue()
    }

    @Test
    fun `duplicate concurrent completions never inflate completions or streak`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Run",
                type = HabitType.NUMERICAL,
                targetValue = 5.0,
                unit = "km",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!

        // Fire concurrent idempotent saves for the same target completion
        val results = (1..5).map {
            async {
                repo.logHabitValueGuarded(habit, todayIso, 5.0)
            }
        }.awaitAll()
        assertThat(results.all { it.applied }).isTrue()

        val allHabits = listOf(habit)
        val allLogs = db.habitLogDao().getAllLogs().filter { it.habitId == habitId }
        assertThat(allLogs).hasSize(1)

        val summary = ExecutionStatsCalculator.summarizeRange(
            habits = allHabits,
            logs = allLogs,
            startDate = today,
            endDate = today,
            today = today
        )
        val eval = DisciplineRankingEngine.evaluate(habits = allHabits, logs = allLogs, today = today)
        assertThat(summary.completedCount).isEqualTo(1)
        assertThat(eval.state.totalGenuineQualifyingDays).isEqualTo(1)
        assertThat(eval.state.currentQualifyingStreak).isEqualTo(1)
    }

    @Test
    fun `dirty state helper detects unsaved draft edits accurately without false positive on date inspect`() {
        assertThat(
            QuickLogEngine.isDraftDirty(
                draftValue = 4.0,
                draftNote = "",
                persistedValue = 4.0,
                persistedNote = ""
            )
        ).isFalse()

        assertThat(
            QuickLogEngine.isDraftDirty(
                draftValue = 5.0,
                draftNote = "",
                persistedValue = 4.0,
                persistedNote = ""
            )
        ).isTrue()

        assertThat(
            QuickLogEngine.isDraftDirty(
                draftValue = 4.0,
                draftNote = "extra note",
                persistedValue = 4.0,
                persistedNote = ""
            )
        ).isTrue()
    }

    @Test
    fun `logging duration habit manually never fabricates Focus history and allows explicit note clearing`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)

        val durId = repo.saveHabit(
            HabitEntity(
                name = "Deep Study",
                type = HabitType.DURATION,
                targetValue = 1.0,
                durationMinutes = 60,
                unit = "min",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(durId)!!

        // Save 45m with note
        repo.logHabitValueGuarded(habit, todayIso, 45.0, note = "Chapter 3", allowClearNote = true)
        val log1 = db.habitLogDao().getLog(durId, todayIso)!!
        assertThat(log1.recordedValue).isWithin(0.01).of(45.0)
        assertThat(log1.note).isEqualTo("Chapter 3")

        // Verify zero FocusSessionEntity rows were fabricated
        val focusSessions = db.focusSessionDao().getAllSessions()
        assertThat(focusSessions).isEmpty()

        // Implicit save with blank note preserves existing note
        repo.logHabitValueGuarded(habit, todayIso, 60.0, note = "", allowClearNote = false)
        assertThat(db.habitLogDao().getLog(durId, todayIso)?.note).isEqualTo("Chapter 3")

        // QuickLog explicit save with allowClearNote=true clears the note
        repo.logHabitValueGuarded(habit, todayIso, 60.0, note = "", allowClearNote = true)
        assertThat(db.habitLogDao().getLog(durId, todayIso)?.note).isEmpty()
    }

    @Test
    fun `binary unit target helper excludes fractional and continuous targets while preserving integer unit habits`() {
        // 0.25 fractional target -> never binary 0/1
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 0.25,
                unit = "",
                currentValue = 0.0
            )
        ).isFalse()
        assertThat(QuickLogEngine.computeSliderMax(0.25, 0.0, 0.25)).isWithin(0.001).of(0.25)
        assertThat(QuickLogEngine.resolveCompleteTargetValue(0.0, 0.0, 0.25)).isWithin(0.001).of(0.25)
        assertThat(
            QuickLogEngine.snapSliderValue(
                fraction = 0.4f,
                sliderMax = 0.25,
                target = 0.25,
                kind = QuickLogKind.NUMERICAL,
                unit = "L"
            )
        ).isWithin(0.01).of(0.1)

        // 0.5 fractional target -> never binary 0/1
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 0.5,
                unit = "hr",
                currentValue = 0.0
            )
        ).isFalse()
        assertThat(QuickLogEngine.computeSliderMax(0.5, 0.0, 0.5)).isWithin(0.001).of(0.5)
        assertThat(QuickLogEngine.resolveCompleteTargetValue(0.0, 0.0, 0.5)).isWithin(0.001).of(0.5)

        // 1.0 continuous-unit target (1.0 L, 1.0 km, 1.0 kg, 1.0 hr) -> never binary 0/1
        listOf("L", "km", "kg", "hr").forEach { unit ->
            assertThat(
                QuickLogEngine.isBinaryUnitTarget(
                    kind = QuickLogKind.NUMERICAL,
                    target = 1.0,
                    unit = unit,
                    currentValue = 0.0
                )
            ).isFalse()
            assertThat(
                QuickLogEngine.snapSliderValue(
                    fraction = 0.5f,
                    sliderMax = 1.0,
                    target = 1.0,
                    kind = QuickLogKind.NUMERICAL,
                    unit = unit
                )
            ).isWithin(0.05).of(0.5)
        }

        // Genuine 1.0 single-count integer habit -> binary 0/1 allowed when <= 1.0
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 1.0,
                unit = "entry",
                currentValue = 0.0
            )
        ).isTrue()
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 1.0,
                unit = "",
                currentValue = 1.0
            )
        ).isTrue()

        // Over-target (2.0 on 1.0 integer unit habit) -> preserves slider + over-target precision
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 1.0,
                unit = "entry",
                currentValue = 2.0
            )
        ).isFalse()

        // 1.5 fractional target -> never binary 0/1
        assertThat(
            QuickLogEngine.isBinaryUnitTarget(
                kind = QuickLogKind.NUMERICAL,
                target = 1.5,
                unit = "km",
                currentValue = 0.0
            )
        ).isFalse()
    }

    @Test
    fun `fractional numerical habit completes at exact fractional target and reverts cleanly on undo`(): Unit = runBlocking {
        val repo = ExecutingRepository(db, clock = clock)
        val habitId = repo.saveHabit(
            HabitEntity(
                name = "Evening Run",
                type = HabitType.NUMERICAL,
                targetValue = 0.5,
                unit = "km",
                scheduleType = ScheduleType.DAILY,
                startDateIso = todayIso
            )
        )
        val habit = db.habitDao().getHabit(habitId)!!

        val completeVal = QuickLogEngine.resolveCompleteTargetValue(0.0, 0.0, habit.targetValue)
        assertThat(completeVal).isWithin(0.001).of(0.5)

        repo.logHabitValueGuarded(habit, todayIso, completeVal)
        val completedLog = db.habitLogDao().getLog(habitId, todayIso)!!
        assertThat(completedLog.state).isEqualTo(HabitDayState.COMPLETED)
        assertThat(completedLog.recordedValue).isWithin(0.001).of(0.5)

        // Undo returns cleanly to PENDING (blank-note log deleted)
        repo.setHabitExplicitStateGuarded(habitId, todayIso, HabitDayState.PENDING)
        val reverted = db.habitLogDao().getLog(habitId, todayIso)
        assertThat(reverted).isNull()
        assertThat(
            HabitScheduleEngine.resolveDayState(
                habit = habit,
                date = LocalDate.parse(todayIso),
                log = reverted,
                today = LocalDate.parse(todayIso)
            )
        ).isEqualTo(HabitDayState.PENDING)
    }
}

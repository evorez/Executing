package `in`.evorez.executing

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.DisabledStreakRescuePolicy
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.StreakRescueAttemptResult
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class StreakCalculatorTest {

    @Test
    fun `rest day and intentional skip preserve active streak without inflating count`() {
        val sundayRest = HabitScheduleEngine.dayBit(DayOfWeek.SUNDAY)
        val habit = HabitEntity(
            id = 1,
            name = "Practice",
            startDateIso = "2026-12-04", // Friday
            restDaysMask = sundayRest
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-04", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-05", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 6 is Sunday (rest day, no log)
            HabitLogEntity(habitId = 1, dateIso = "2026-12-07", state = HabitDayState.INTENTIONALLY_SKIPPED, recordedValue = 0.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-08", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val today = LocalDate.parse("2026-12-10") // Pending today should not break yesterday's streak
        val summary = StreakCalculator.calculate(habit, logs, today)

        assertThat(summary.currentStreak).isEqualTo(4)
        assertThat(summary.longestStreak).isEqualTo(4)
        assertThat(summary.totalCompleted).isEqualTo(4)
        assertThat(summary.totalScheduled).isEqualTo(4)
        assertThat(summary.completionRatePercent).isEqualTo(100)
    }

    @Test
    fun `missed scheduled day breaks current streak while preserving longest streak`() {
        val habit = HabitEntity(id = 1, name = "Meditate", startDateIso = "2026-12-01")
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-01", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-02", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-03", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 04 missed
            HabitLogEntity(habitId = 1, dateIso = "2026-12-05", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, LocalDate.parse("2026-12-05"))
        assertThat(summary.longestStreak).isEqualTo(3)
        assertThat(summary.currentStreak).isEqualTo(1)
        assertThat(summary.totalCompleted).isEqualTo(4)
        assertThat(summary.totalScheduled).isEqualTo(5)
        assertThat(summary.completionRatePercent).isEqualTo(80)
    }

    @Test
    fun `backdated ticks before startDateIso count toward streak and completion rate`() {
        val today = LocalDate.parse("2026-12-12")
        val habit = HabitEntity(id = 2, name = "Read", startDateIso = "2026-12-12")
        val logs = listOf(
            HabitLogEntity(habitId = 2, dateIso = "2026-12-10", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2, dateIso = "2026-12-12", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, today)
        assertThat(summary.currentStreak).isEqualTo(3)
        assertThat(summary.longestStreak).isEqualTo(3)
        assertThat(summary.totalCompleted).isEqualTo(3)
        assertThat(summary.totalScheduled).isEqualTo(3)
        assertThat(summary.completionRatePercent).isEqualTo(100)
    }

    @Test
    fun `gap in backdated ticks before startDateIso breaks streak`() {
        val today = LocalDate.parse("2026-12-12")
        val habit = HabitEntity(id = 3, name = "Write", startDateIso = "2026-12-12")
        val logs = listOf(
            HabitLogEntity(habitId = 3, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 10 unticked gap
            HabitLogEntity(habitId = 3, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 3, dateIso = "2026-12-12", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, today)
        assertThat(summary.currentStreak).isEqualTo(2)
        assertThat(summary.longestStreak).isEqualTo(2)
        assertThat(summary.totalCompleted).isEqualTo(3)
    }

    @Test
    fun `no completions yields zero execution streak even across days`() {
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11))
        val habits = listOf(HabitEntity(id = 1, name = "Focus", startDateIso = "2026-12-01"))
        val summary = StreakCalculator.calculateExecutionStreak(
            habits = habits,
            logs = emptyList(),
            tasks = emptyList(),
            clock = clock
        )
        assertThat(summary.currentExecutionStreak).isEqualTo(0)
        assertThat(summary.longestExecutionStreak).isEqualTo(0)
        assertThat(summary.totalQualifyingDays).isEqualTo(0)
        assertThat(summary.lastQualifyingDateIso).isNull()
        assertThat(summary.currentUninterruptedStreak).isEqualTo(0)
    }

    @Test
    fun `duplicate completions on same calendar day grant at most one qualifying streak day`() {
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11))
        val h1 = HabitEntity(id = 1, name = "Run", startDateIso = "2026-12-10")
        val h2 = HabitEntity(id = 2, name = "Read", startDateIso = "2026-12-10")
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Duplicate / partially completed log shouldn't add a second qualifying day
            HabitLogEntity(habitId = 1, dateIso = "2026-12-10", state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 0.5)
        )
        val tasks = listOf(
            TaskEntity(id = 10, title = "Ship PR", dateIso = "2026-12-11", isCompleted = true),
            TaskEntity(id = 11, title = "Review", dateIso = "2026-12-11", isCompleted = true)
        )

        val summary = StreakCalculator.calculateExecutionStreak(
            habits = listOf(h1, h2),
            logs = logs,
            tasks = tasks,
            clock = clock
        )

        assertThat(summary.currentExecutionStreak).isEqualTo(1)
        assertThat(summary.longestExecutionStreak).isEqualTo(1)
        assertThat(summary.totalQualifyingDays).isEqualTo(1)
        assertThat(summary.lastQualifyingDateIso).isEqualTo("2026-12-11")
        assertThat(summary.currentUninterruptedStreak).isEqualTo(1)
    }

    @Test
    fun `date restriction allows only today and yesterday and blocks future, older, and clock rollback`() {
        val today = LocalDate.of(2026, 12, 11)

        assertThat(HabitScheduleEngine.checkCompletionEligibility("2026-12-11", today).allowed).isTrue()
        assertThat(HabitScheduleEngine.checkCompletionEligibility("2026-12-10", today).allowed).isTrue()

        val future = HabitScheduleEngine.checkCompletionEligibility("2026-12-12", today)
        assertThat(future.allowed).isFalse()
        assertThat(future.reason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE)

        val beforeYesterday = HabitScheduleEngine.checkCompletionEligibility("2026-12-09", today)
        assertThat(beforeYesterday.allowed).isFalse()
        assertThat(beforeYesterday.reason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY)

        // Legitimate 1-day westward timezone shift stays allowed
        val westwardTimezoneShift = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = "2026-12-11",
            today = LocalDate.of(2026, 12, 11),
            highestObservedDate = LocalDate.of(2026, 12, 12)
        )
        assertThat(westwardTimezoneShift.allowed).isTrue()

        // Rolling clock back >1 day behind highest observed date flags anomaly
        val rollback = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = "2026-12-08",
            today = LocalDate.of(2026, 12, 8),
            highestObservedDate = LocalDate.of(2026, 12, 11)
        )
        assertThat(rollback.allowed).isFalse()
        assertThat(rollback.reason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED)
    }

    @Test
    fun `yesterday completion recalculates interrupted streak and longest streak`() {
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11))
        val habit = HabitEntity(id = 1, name = "Study", startDateIso = "2026-12-08")

        val beforeYesterdayFix = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-08", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 10 (Yesterday) initially uncompleted
            HabitLogEntity(habitId = 1, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val initial = StreakCalculator.calculateExecutionStreak(listOf(habit), beforeYesterdayFix, clock = clock)
        assertThat(initial.currentExecutionStreak).isEqualTo(1)
        assertThat(initial.longestExecutionStreak).isEqualTo(2)
        assertThat(initial.totalQualifyingDays).isEqualTo(3)
        assertThat(initial.currentUninterruptedStreak).isEqualTo(1)

        // User completes Yesterday (Dec 10)
        val afterYesterdayFix = beforeYesterdayFix + HabitLogEntity(
            habitId = 1,
            dateIso = "2026-12-10",
            state = HabitDayState.COMPLETED,
            recordedValue = 1.0
        )
        val recalculated = StreakCalculator.calculateExecutionStreak(listOf(habit), afterYesterdayFix, clock = clock)
        assertThat(recalculated.currentExecutionStreak).isEqualTo(4)
        assertThat(recalculated.longestExecutionStreak).isEqualTo(4)
        assertThat(recalculated.totalQualifyingDays).isEqualTo(4)
        assertThat(recalculated.lastQualifyingDateIso).isEqualTo("2026-12-11")
        assertThat(recalculated.currentUninterruptedStreak).isEqualTo(4)

        // Undoing Dec 11 recalculates back down accurately
        val afterUndoToday = afterYesterdayFix.filterNot { it.dateIso == "2026-12-11" }
        val undone = StreakCalculator.calculateExecutionStreak(listOf(habit), afterUndoToday, clock = clock)
        assertThat(undone.currentExecutionStreak).isEqualTo(3)
        assertThat(undone.longestExecutionStreak).isEqualTo(3)
        assertThat(undone.totalQualifyingDays).isEqualTo(3)
        assertThat(undone.lastQualifyingDateIso).isEqualTo("2026-12-10")
        assertThat(undone.currentUninterruptedStreak).isEqualTo(3)
    }

    @Test
    fun `scheduled rest day preserves global execution streak without adding qualifying days`() {
        val sundayRest = HabitScheduleEngine.dayBit(DayOfWeek.SUNDAY)
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 8)) // Tuesday
        val habit = HabitEntity(
            id = 1,
            name = "Workout",
            startDateIso = "2026-12-04", // Friday
            restDaysMask = sundayRest
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-04", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-05", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 6 is Sunday rest day (unlogged)
            HabitLogEntity(habitId = 1, dateIso = "2026-12-07", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val summary = StreakCalculator.calculateExecutionStreak(listOf(habit), logs, clock = clock)
        assertThat(summary.currentExecutionStreak).isEqualTo(3)
        assertThat(summary.longestExecutionStreak).isEqualTo(3)
        assertThat(summary.totalQualifyingDays).isEqualTo(3)
        assertThat(summary.currentUninterruptedStreak).isEqualTo(3)
        assertThat(summary.lastQualifyingDateIso).isEqualTo("2026-12-07")
    }

    @Test
    fun `midnight rollover and timezone change update clock-driven streak accurately`() {
        val zoneTokyo = ZoneId.of("Asia/Tokyo")
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11), hour = 23, minute = 59, zone = zoneTokyo)
        val habit = HabitEntity(id = 1, name = "Journal", startDateIso = "2026-12-10")
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-10", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val beforeMidnight = StreakCalculator.calculateExecutionStreak(listOf(habit), logs, clock = clock)
        assertThat(beforeMidnight.currentExecutionStreak).isEqualTo(2)

        // Advance past midnight -> Dec 12 pending today still preserves 2-day streak
        clock.setDate(LocalDate.of(2026, 12, 12), hour = 0, minute = 1, newZone = zoneTokyo)
        val afterMidnight = StreakCalculator.calculateExecutionStreak(listOf(habit), logs, clock = clock)
        assertThat(afterMidnight.currentExecutionStreak).isEqualTo(2)

        // Advance another day without Dec 12 completion -> Dec 12 missed, streak resets on Dec 13
        clock.setDate(LocalDate.of(2026, 12, 13), hour = 9, minute = 0, newZone = ZoneId.of("America/New_York"))
        val missedDec12 = StreakCalculator.calculateExecutionStreak(listOf(habit), logs, clock = clock)
        assertThat(missedDec12.currentExecutionStreak).isEqualTo(0)
        assertThat(missedDec12.longestExecutionStreak).isEqualTo(2)
        assertThat(missedDec12.totalQualifyingDays).isEqualTo(2)
    }

    @Test
    fun `disabled streak rescue refuses rescue and rescued days remain distinct from genuine days and scores`() {
        val clock = FixedExecutingClock(LocalDate.of(2026, 12, 11))
        assertThat(DisabledStreakRescuePolicy.isEnabled).isFalse()

        val attempt = StreakCalculator.attemptStreakRescue(
            targetDate = LocalDate.of(2026, 12, 10),
            currentRescuedDateIsos = emptySet(),
            genuineQualifyingDates = setOf(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 11)),
            clock = clock,
            policy = DisabledStreakRescuePolicy
        )
        assertThat(attempt).isEqualTo(StreakRescueAttemptResult.FeatureDisabled)

        // Even if rescued dates exist in future/restored state, verify strict separation:
        val habit = HabitEntity(id = 1, name = "Code", startDateIso = "2026-12-08")
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-08", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 10 missed & marked rescued
            HabitLogEntity(habitId = 1, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculateExecutionStreak(
            habits = listOf(habit),
            logs = logs,
            rescuedDateIsos = setOf("2026-12-10", "2026-12-11"), // Dec 11 genuine supersedes rescued
            clock = clock
        )

        assertThat(summary.currentExecutionStreak).isEqualTo(3) // 3 genuine days bridged across Dec 10 rescue
        assertThat(summary.totalQualifyingDays).isEqualTo(3) // Rescued Dec 10 never counted as qualifying day
        assertThat(summary.currentUninterruptedStreak).isEqualTo(1) // Only Dec 11 is uninterrupted genuine since Dec 10
        assertThat(summary.rescuedDaysCount).isEqualTo(1) // Dec 11 genuine overrides rescued marker
        assertThat(summary.rescuedDateIsos).containsExactly("2026-12-10")
        assertThat(summary.lastQualifyingDateIso).isEqualTo("2026-12-11")

        // Competitive execution score uses genuine logs only -> Dec 10 still scores 0!
        val dec10Score = ExecutionScoreCalculator.calculateForDate(
            date = LocalDate.of(2026, 12, 10),
            habits = listOf(habit),
            logsForDate = logs.filter { it.dateIso == "2026-12-10" },
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(),
            today = clock.today()
        )
        assertThat(dec10Score.totalScore).isEqualTo(0)
    }
}

package `in`.evorez.executing

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExecutionScoreAndAnalyticsTest {

    private fun habit(
        id: Long,
        type: HabitType = HabitType.BOOLEAN,
        target: Double = 1.0,
        scheduleType: ScheduleType = ScheduleType.DAILY,
        scheduleDaysMask: Int = 0b1111111,
        startDateIso: String = "2024-01-01",
        archived: Boolean = false
    ) = HabitEntity(
        id = id,
        name = "Habit $id",
        type = type,
        targetValue = target,
        scheduleType = scheduleType,
        scheduleDaysMask = scheduleDaysMask,
        startDateIso = startDateIso,
        isArchived = archived,
        createdAtMillis = 0L
    )

    @Test
    fun calculateForRange_allCategoriesPresent_sumsExactlyToTotalScore() {
        val today = LocalDate.of(2026, 12, 11)
        val start = LocalDate.of(2026, 12, 7)
        val habits = listOf(habit(1L))
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-07", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-08", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED)
        )
        val tasks = listOf(
            TaskEntity(id = 1L, dateIso = "2026-12-07", title = "T1", isTopThree = true, isCompleted = true),
            TaskEntity(id = 2L, dateIso = "2026-12-08", title = "T2", isTopThree = true, isCompleted = false)
        )
        val trackerLogs = listOf(
            TrackerLogEntity(id = 1L, trackerId = 1L, dateIso = "2026-12-07", value = 4.0),
            TrackerLogEntity(id = 2L, trackerId = 1L, dateIso = "2026-12-08", value = 5.0)
        )

        val result = ExecutionScoreCalculator.calculateForRange(
            startDate = start,
            endDate = today,
            habits = habits,
            logs = logs,
            tasks = tasks,
            journalEntries = emptyList(),
            trackerLogs = trackerLogs,
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        // 5 elapsed days (Dec 7..11): 3/5 habits = 60%, 1/2 priorities = 50%, 2/5 logged days = 40%
        assertEquals(60, result.habitScore)
        assertEquals(50, result.priorityScore)
        assertEquals(40, result.reflectionScore)
        // 60*0.5 + 50*0.3 + 40*0.2 = 30 + 15 + 8 = 53
        assertEquals(53, result.totalScore)
        val breakdownSum = (result.habitPointsContributed ?: 0) +
            (result.priorityPointsContributed ?: 0) +
            (result.reflectionPointsContributed ?: 0)
        assertEquals(result.totalScore, breakdownSum)
    }

    @Test
    fun calculateForRange_missingCategoriesExcludedWithoutZeroPenalty_reconcilesBreakdown() {
        val today = LocalDate.of(2026, 12, 11)
        val start = LocalDate.of(2026, 12, 7)
        val habits = listOf(habit(1L))
        // 3/5 days completed = 60%, no Top 3 tasks, no tracker/journal logs
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-07", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-08", state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED)
        )

        val result = ExecutionScoreCalculator.calculateForRange(
            startDate = start,
            endDate = today.plusDays(2), // includes future Dec 12..13, must exclude future dates
            habits = habits,
            logs = logs,
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        assertEquals(60, result.habitScore)
        assertNull(result.priorityScore)
        assertNull(result.reflectionScore)
        assertEquals(60, result.totalScore)
        assertEquals(60, result.habitPointsContributed)
        assertNull(result.priorityPointsContributed)
        assertNull(result.reflectionPointsContributed)
    }

    @Test
    fun calculateForRange_partialCompletionSkippedAndArchived_handledAccurately() {
        val today = LocalDate.of(2026, 12, 11)
        val numHabit = habit(1L, type = HabitType.NUMERICAL, target = 4.0)
        val skippedHabit = habit(2L)
        val archivedNoLog = habit(3L, archived = true)
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 2.0),
            HabitLogEntity(habitId = 2L, dateIso = "2026-12-11", state = HabitDayState.INTENTIONALLY_SKIPPED)
        )

        val single = ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = listOf(numHabit, skippedHabit, archivedNoLog),
            logsForDate = logs,
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )
        val range = ExecutionScoreCalculator.calculateForRange(
            startDate = today,
            endDate = today,
            habits = listOf(numHabit, skippedHabit, archivedNoLog),
            logs = logs,
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        // Only habit 1 is counted (0.5 / 1 = 50%); habit 2 intentionally skipped, habit 3 archived without log
        assertEquals(50, single.habitScore)
        assertEquals(50, single.totalScore)
        assertEquals(single.totalScore, range.totalScore)
    }

    @Test
    fun calculateForRange_futureAndEmptyPeriods_returnNullUnavailable() {
        val today = LocalDate.of(2026, 12, 11)
        val future = ExecutionScoreCalculator.calculateForRange(
            startDate = today.plusDays(1),
            endDate = today.plusDays(5),
            habits = listOf(habit(1L)),
            logs = emptyList(),
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )
        assertNull(future.totalScore)

        val empty = ExecutionScoreCalculator.calculateForRange(
            startDate = today.minusDays(3),
            endDate = today,
            habits = emptyList(),
            logs = emptyList(),
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )
        assertNull(empty.totalScore)
    }

    @Test
    fun analyticsCalculator_leapYearAndRestDays_handledCorrectly() {
        val leapEnd = LocalDate.of(2024, 2, 29)
        assertEquals(29, YearMonth.from(leapEnd).lengthOfMonth())

        // Habit scheduled only on Mondays (bit 0 = 1)
        val mondayHabit = habit(1L, scheduleType = ScheduleType.SELECTED_WEEKDAYS, scheduleDaysMask = 0b0000001)
        val monday = LocalDate.of(2024, 2, 26)
        val logs = listOf(HabitLogEntity(habitId = 1L, dateIso = monday.toString(), state = HabitDayState.COMPLETED))

        val rate = AnalyticsCalculator.completionRateForRange(
            habits = listOf(mondayHabit),
            logs = logs,
            startDate = LocalDate.of(2024, 2, 26),
            endDate = leapEnd,
            today = leapEnd
        )
        assertNotNull(rate)
        assertEquals(100, rate)
    }

    @Test
    fun completionSummaryForRange_excludesSkippedTasks_consistentlyWithExecutionScore() {
        val today = LocalDate.of(2026, 12, 11)
        val habits = listOf(
            habit(1L, startDateIso = today.toString()),
            habit(2L, startDateIso = today.toString()),
            habit(3L, type = HabitType.NUMERICAL, target = 4.0, startDateIso = today.toString())
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = today.toString(), state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 2L, dateIso = today.toString(), state = HabitDayState.INTENTIONALLY_SKIPPED),
            HabitLogEntity(habitId = 3L, dateIso = today.toString(), state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 2.0)
        )

        val summary = AnalyticsCalculator.completionSummaryForRange(habits, logs, today, today, today)
        assertEquals(1, summary.completedCount)
        assertEquals(2, summary.scheduledCount)
        assertEquals(1, summary.skippedCount)
        // (1.0 + 0.5) / 2 = 75%
        assertEquals(75, summary.ratePercent)
        assertEquals(0.75f, summary.fraction, 0.001f)

        val score = ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = habits,
            logsForDate = logs,
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )
        assertEquals(summary.ratePercent, score.habitScore)

        val partialHabitStreak = StreakCalculator.calculate(
            habits[2],
            listOf(logs[2]),
            today.plusDays(1)
        )
        // Dec 11 partial (0.5), Dec 12 pending (excluded from streak denominator): 0.5 / 1 = 50%
        assertEquals(50, partialHabitStreak.completionRatePercent)
    }

    @Test
    fun sharedStats_backdatedTicks_agreeAcrossStreakRateAndScore() {
        val today = LocalDate.of(2026, 12, 12)
        val backdatedDay = today.minusDays(2)
        val taskCreatedToday = habit(10L, startDateIso = today.toString())
        val logs = listOf(
            HabitLogEntity(habitId = 10L, dateIso = backdatedDay.toString(), state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 10L, dateIso = today.minusDays(1).toString(), state = HabitDayState.COMPLETED),
            HabitLogEntity(habitId = 10L, dateIso = today.toString(), state = HabitDayState.COMPLETED)
        )

        val unified = ExecutionStatsCalculator.computeStats(
            habits = listOf(taskCreatedToday),
            logs = logs,
            startDate = backdatedDay,
            endDate = today,
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        assertEquals(3, unified.habitStats[10L]?.currentStreak)
        assertEquals(100, unified.completionSummary.ratePercent)
        assertEquals(100, unified.periodScore.totalScore)
    }

    @Test
    fun skippedDay_allTasksSkipped_returnsNullRateAndNullScore() {
        val today = LocalDate.of(2026, 12, 12)
        val habits = listOf(
            habit(1L, startDateIso = today.toString()),
            habit(2L, startDateIso = today.toString())
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = today.toString(), state = HabitDayState.INTENTIONALLY_SKIPPED),
            HabitLogEntity(habitId = 2L, dateIso = today.toString(), state = HabitDayState.INTENTIONALLY_SKIPPED)
        )

        val unified = ExecutionStatsCalculator.computeStats(
            habits = habits,
            logs = logs,
            startDate = today,
            endDate = today,
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        assertNull(unified.completionSummary.ratePercent)
        assertEquals(2, unified.completionSummary.skippedCount)
        assertNull(unified.periodScore.totalScore)
    }

    @Test
    fun emptyDay_withJournalAndTrackerOnly_returnsNoDataNotScore100() {
        val today = LocalDate.of(2026, 12, 12)
        val unified = ExecutionStatsCalculator.computeStats(
            habits = emptyList(),
            logs = emptyList(),
            startDate = today,
            endDate = today,
            tasks = emptyList(),
            journalEntries = listOf(JournalEntryEntity(id = 1L, dateIso = today.toString(), content = "Reflection")),
            trackerLogs = listOf(TrackerLogEntity(id = 1L, trackerId = 1L, dateIso = today.toString(), value = 5.0)),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )

        assertNull(unified.completionSummary.ratePercent)
        assertNull(unified.periodScore.totalScore)
    }

    @Test
    fun brandNewHabit_oneDayOfHistory_insufficientForInsightsPercentage() {
        val today = LocalDate.of(2026, 12, 12)
        val newHabit = habit(99L, startDateIso = today.toString())
        val logs = listOf(
            HabitLogEntity(habitId = 99L, dateIso = today.toString(), state = HabitDayState.COMPLETED)
        )

        assertFalse(ExecutionStatsCalculator.hasSufficientHistory(newHabit, logs, today))
        assertFalse(ExecutionStatsCalculator.hasSufficientAppHistory(listOf(newHabit), logs, today))
    }

    @Test
    fun establishedHabit_fourDaysOfHistory_sufficientForInsightsPercentage() {
        val today = LocalDate.of(2026, 12, 12)
        val fourDaysAgo = today.minusDays(3)
        val established = habit(100L, startDateIso = fourDaysAgo.toString())
        val logs = (0L..3L).map { offset ->
            HabitLogEntity(habitId = 100L, dateIso = fourDaysAgo.plusDays(offset).toString(), state = HabitDayState.COMPLETED)
        }

        assertTrue(ExecutionStatsCalculator.hasSufficientHistory(established, logs, today))
        assertTrue(ExecutionStatsCalculator.hasSufficientAppHistory(listOf(established), logs, today))
    }
}

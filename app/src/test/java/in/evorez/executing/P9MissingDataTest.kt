package `in`.evorez.executing

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/**
 * P9 · "handle missing data without inventing values".
 *
 * The honest answer to "what was your completion rate?" for a week with nothing scheduled is *no
 * rate*, not 0%. This class pins the three places that decision lives in:
 *  - `completionRateForRange` returns `null` when there was nothing to complete,
 *  - `compareWeekly` reports whether each window had data at all, so a delta between "no data" and
 *    a real rate is never presented as a decline,
 *  - and goal progress stays `null` when the goal has nothing to measure.
 */
class P9MissingDataTest {

    private val today = LocalDate.of(2026, 12, 24)

    private fun habit(id: Long = 1L, startDateIso: String = "2026-12-01") = HabitEntity(
        id = id,
        name = "Habit $id",
        scheduleType = `in`.evorez.executing.domain.model.ScheduleType.DAILY,
        scheduleDaysMask = 0b1111111,
        startDateIso = startDateIso
    )

    @Test
    fun `an empty range has no completion rate at all`() {
        val summary = AnalyticsCalculator.completionSummaryForRange(
            habits = emptyList(),
            logs = emptyList(),
            startDate = today.minusDays(6),
            endDate = today,
            today = today
        )

        assertThat(summary.scheduledCount).isEqualTo(0)
        assertThat(summary.completedCount).isEqualTo(0)
        assertThat(summary.ratePercent).isNull()
        assertThat(summary.fraction).isEqualTo(0f)
    }

    @Test
    fun `a range with scheduled but unlogged habits is still missing data, not zero percent`() {
        // The habit only starts tomorrow, so this window has nothing scheduled yet.
        val notYetStarted = habit(startDateIso = "2026-12-25")

        val rate = AnalyticsCalculator.completionRateForRange(
            habits = listOf(notYetStarted),
            logs = emptyList(),
            startDate = today.minusDays(6),
            endDate = today,
            today = today
        )

        assertThat(rate).isNull()
    }

    @Test
    fun `a week with real misses does report zero percent`() {
        val rate = AnalyticsCalculator.completionRateForRange(
            habits = listOf(habit()),
            logs = emptyList(),
            startDate = today.minusDays(6),
            endDate = today,
            today = today
        )

        // Scheduled days exist and none were completed: 0% is the true answer here.
        assertThat(rate).isEqualTo(0)
    }

    @Test
    fun `weekly comparison flags an empty window instead of reporting a fabricated decline`() {
        val comparison = AnalyticsCalculator.compareWeekly(
            habits = emptyList(),
            logs = emptyList(),
            focusSessions = emptyList(),
            today = today
        )

        assertThat(comparison.currentPeriodHasData).isFalse()
        assertThat(comparison.previousPeriodHasData).isFalse()
        assertThat(comparison.deltaPercent).isEqualTo(0)
    }

    @Test
    fun `weekly comparison marks a window that really has data`() {
        val h = habit()
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-24", state = HabitDayState.COMPLETED)
        )

        val comparison = AnalyticsCalculator.compareWeekly(
            habits = listOf(h),
            logs = logs,
            focusSessions = emptyList<FocusSessionEntity>(),
            today = today
        )

        assertThat(comparison.currentPeriodHasData).isTrue()
        // The previous window has the same habit scheduled, so it has data too — just no completions.
        assertThat(comparison.previousPeriodHasData).isTrue()
        assertThat(comparison.currentPeriodPercent).isGreaterThan(0)
    }

    @Test
    fun `goal progress is null when there is nothing to measure`() {
        val goal = `in`.evorez.executing.data.db.GoalEntity(
            id = 1L,
            title = "Read more",
            targetValue = null,
            currentValue = 0.0
        )
        val progress = AnalyticsCalculator.computeGoalProgress(
            goalWithMilestones = `in`.evorez.executing.data.db.GoalWithMilestones(goal = goal, milestones = emptyList()),
            linkedTasks = emptyList(),
            linkedHabits = emptyList(),
            habitLogs = emptyList()
        )

        assertThat(progress).isNull()
    }
}

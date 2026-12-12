package Com.Evorez.executing

import Com.Evorez.executing.core.Discipline
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.HomeMetrics
import Com.Evorez.executing.core.ReportBuilder
import Com.Evorez.executing.core.WeekBreakdown
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.ui.screens.formatFocusClock
import Com.Evorez.executing.ui.screens.habitBestStreak
import Com.Evorez.executing.ui.screens.habitCompletionPercent
import Com.Evorez.executing.ui.screens.habitStreak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** QA-01: the 2.0 arithmetic that is pure logic, pinned down without a device. */
class Phase4LogicTest {
    private val day0 = LocalDate.of(2026, 6, 1)

    private fun habit(id: Long, created: Long = day0.toEpochDay()) = HabitEntity(
        id = id,
        title = "Habit $id",
        createdAtEpochDay = created,
    )

    @Test
    fun disciplineDayRequiresEightyPercentOfNonSkippedHabits() {
        val habits = listOf(habit(1), habit(2))
        val halfDone = listOf(HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE))
        assertFalse(Discipline.isDisciplineDay(habits, halfDone, day0.toEpochDay()))

        val allDone = halfDone + HabitLogEntity(2, day0.toEpochDay(), HabitStatus.DONE)
        assertTrue(Discipline.isDisciplineDay(habits, allDone, day0.toEpochDay()))

        // A skipped habit leaves the denominator: the one remaining done habit is 100%.
        val skipped = listOf(
            HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE),
            HabitLogEntity(2, day0.toEpochDay(), HabitStatus.SKIPPED),
        )
        assertTrue(Discipline.isDisciplineDay(habits, skipped, day0.toEpochDay()))
    }

    @Test
    fun disciplineStreakStopsAtTheFirstNonQualifyingDay() {
        val habits = listOf(habit(1))
        val logs = listOf(
            HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE),
            HabitLogEntity(1, day0.plusDays(1).toEpochDay(), HabitStatus.DONE),
        )
        assertEquals(2, Discipline.currentStreak(habits, logs, day0.plusDays(1).toEpochDay()))
        assertEquals(0, Discipline.currentStreak(habits, logs, day0.plusDays(3).toEpochDay()))
    }

    @Test
    fun weekBreakdownAppliesFiftyThirtyTwenty() {
        val habits = listOf(habit(1))
        val logs = listOf(
            HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE),
            HabitLogEntity(1, day0.plusDays(1).toEpochDay(), HabitStatus.DONE),
        )
        val breakdown = HomeMetrics.weekBreakdown(
            habits = habits,
            logs = logs,
            tasks = emptyList(),
            notes = emptyList(),
            waterGoal = 8,
            weekStart = day0,
        )
        // Two done days out of seven: 200/7 = 28.57 -> 29%.
        assertEquals(29, breakdown.habitPercent)
        assertEquals(0, breakdown.topThreePercent)
        assertEquals(0, breakdown.logsPercent)
        assertEquals(15, breakdown.habitContribution)
        assertEquals(0, breakdown.topThreeContribution)
        assertEquals(0, breakdown.logsContribution)
        assertEquals(15, breakdown.total)
    }

    @Test
    fun weekBreakdownCountsTopThreeTasksAndLogs() {
        val habits = listOf(habit(1))
        val logs = listOf(HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE))
        val tasks = listOf(
            DailyTaskEntity(epochDay = day0.toEpochDay(), slotType = "TOP3_1", title = "A", isCompleted = true),
            DailyTaskEntity(epochDay = day0.toEpochDay(), slotType = "TOP3_2", title = "B", isCompleted = true),
            DailyTaskEntity(epochDay = day0.toEpochDay(), slotType = "TOP3_3", title = "C", isCompleted = true),
        )
        val breakdown = HomeMetrics.weekBreakdown(
            habits = habits,
            logs = logs,
            tasks = tasks,
            notes = emptyList(),
            waterGoal = 8,
            weekStart = day0,
        )
        // Only one day of the week has data; the average over seven days is 100/7 for habits
        // and 100/7 for Top 3, so both round down to 14.
        assertEquals(14, breakdown.habitPercent)
        assertEquals(14, breakdown.topThreePercent)
    }

    @Test
    fun reportListsEveryScoreComponentAndTheStreaks() {
        val report = ReportBuilder.weekReport(
            weekStart = day0,
            score = 72,
            breakdown = WeekBreakdown(habitPercent = 70, topThreePercent = 80, logsPercent = 50),
            habitDone = 7,
            habitActive = 10,
            topThreeDone = 4,
            topThreePossible = 21,
            avgSleep = 7.5,
            avgMood = 4.0,
            currentStreak = 3,
            bestStreak = 9,
            disciplineDays = 12,
        )
        assertTrue(report.contains("Execution Score: 72"))
        assertTrue(report.contains("Habits (50%)"))
        assertTrue(report.contains("Top 3 (30%)"))
        assertTrue(report.contains("Logs (20%)"))
        assertTrue(report.contains("7 of 10"))
        assertTrue(report.contains("best 9"))
        assertTrue(report.contains("Discipline days: 12"))
    }

    @Test
    fun focusClockPadsMinutesAndSeconds() {
        assertEquals("00:00", formatFocusClock(0))
        assertEquals("25:00", formatFocusClock(25 * 60))
        assertEquals("01:05", formatFocusClock(65))
    }

    @Test
    fun habitStreakTreatsSkippedAsNeutralAndMissedAsBreak() {
        val logs = listOf(
            HabitLogEntity(1, day0.toEpochDay(), HabitStatus.DONE),
            HabitLogEntity(1, day0.plusDays(1).toEpochDay(), HabitStatus.SKIPPED),
            HabitLogEntity(1, day0.plusDays(2).toEpochDay(), HabitStatus.DONE),
        )
        assertEquals(2, habitStreak(logs, day0.plusDays(2), endingToday = true))
        assertEquals(2, habitBestStreak(logs, day0, day0.plusDays(2)))
        assertEquals(100, habitCompletionPercent(logs, day0, day0.plusDays(2)))

        val withMiss = logs + HabitLogEntity(1, day0.plusDays(3).toEpochDay(), HabitStatus.MISSED)
        assertEquals(66, habitCompletionPercent(withMiss, day0, day0.plusDays(3)))
    }
}

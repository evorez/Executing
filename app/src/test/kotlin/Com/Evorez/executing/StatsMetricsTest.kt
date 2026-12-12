package Com.Evorez.executing

import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.ui.screens.averageOrNull
import Com.Evorez.executing.ui.screens.chartScrollTargetForToday
import Com.Evorez.executing.ui.screens.formatGoalValue
import Com.Evorez.executing.ui.screens.moodPointsForMonth
import Com.Evorez.executing.ui.screens.reviewAverageMoodText
import Com.Evorez.executing.ui.screens.reviewTrendLabel
import Com.Evorez.executing.ui.screens.waterGoalDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class StatsMetricsTest {
    @Test
    fun monthlyAveragesStayEmptyInsteadOfPretendingToBeZero() {
        assertNull(averageOrNull(emptyList()))
        assertEquals(3.5, averageOrNull(listOf(2.0, 5.0))!!, 0.001)
    }

    @Test
    fun moodPointsKeepOnlyRealDaysInThisMonthAndSortThem() {
        val month = YearMonth.of(2026, 12)
        fun note(day: LocalDate, score: Int?) = DailyNoteEntity(
            epochDay = day.toEpochDay(),
            moodScore = score,
        )
        val points = moodPointsForMonth(
            month = month,
            notes = listOf(
                note(LocalDate.of(2026, 12, 20), 4),
                note(LocalDate.of(2026, 12, 2), 6),
                note(LocalDate.of(2026, 12, 10), null),
                note(LocalDate.of(2026, 11, 30), 5),
                note(LocalDate.of(2027, 1, 1), 3),
            ),
            maxScore = 5,
        )
        assertEquals(listOf(2 to 5, 20 to 4), points)
    }

    @Test
    fun moodChartOpensWithTodayInsideTheViewport() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 20)
        val cell = 32f
        val viewport = 240
        val target = chartScrollTargetForToday(month, today, cell, viewport)
        val todayCentre = ((today.dayOfMonth - 1) * cell + cell / 2f).toInt()
        assertTrue(todayCentre >= target)
        assertTrue(todayCentre <= target + viewport)
        assertEquals(0, chartScrollTargetForToday(month.minusMonths(1), today, cell, viewport))
    }

    @Test
    fun waterGoalDaysCountsOnlyRealCheckInNotes() {
        val notes = listOf(
            DailyNoteEntity(epochDay = 1, waterGlasses = 8),
            DailyNoteEntity(epochDay = 2, waterGlasses = 7),
            DailyNoteEntity(epochDay = 3, waterGlasses = 3),
        )
        assertEquals(1, waterGoalDays(notes, goal = 8))
    }

    @Test
    fun reviewTrendLabelsHandlePositiveNegativeAndFlatWeeks() {
        assertEquals("+4 points vs last week", reviewTrendLabel(4))
        assertEquals("-3 points vs last week", reviewTrendLabel(-3))
        assertEquals("No change vs last week", reviewTrendLabel(0))
    }

    @Test
    fun averageMoodTextUsesDashWithoutData() {
        assertEquals("–", reviewAverageMoodText(null, 0.0))
        assertEquals("🙂 4.3", reviewAverageMoodText("🙂", 4.25))
    }

    @Test
    fun goalValuesKeepRupeeAndCustomUnitFormatting() {
        val rupee = GoalEntity(
            scope = "MONTHLY",
            title = "Revenue",
            currentValue = 2500.0,
            targetValue = 5000.0,
            unit = "₹",
        )
        val custom = GoalEntity(
            scope = "YEARLY",
            title = "Audience",
            currentValue = 120.0,
            targetValue = 500.0,
            unit = "subscribers",
        )
        val empty = GoalEntity(scope = "LIFE", title = "Write book")
        assertEquals("₹2,500 / ₹5,000", formatGoalValue(rupee))
        assertEquals("120 / 500 subscribers", formatGoalValue(custom))
        assertEquals("Target: ____", formatGoalValue(empty))
    }
}

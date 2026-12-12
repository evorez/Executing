package Com.Evorez.executing

import Com.Evorez.executing.data.DailyNoteEntity
import Com.Evorez.executing.ui.screens.moodChartPoints
import Com.Evorez.executing.ui.screens.plannerBlockDuration
import Com.Evorez.executing.ui.screens.plannerWeekDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class PlannerMetricsTest {
    @Test
    fun plannerWeekStartsMondayAcrossYearBoundary() {
        val days = plannerWeekDays(LocalDate.of(2026, 1, 1))
        assertEquals(7, days.size)
        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(LocalDate.of(2025, 12, 29), days.first())
        assertEquals(LocalDate.of(2026, 1, 4), days.last())
    }

    @Test
    fun moodChartUsesOnlyRealInWeekScores() {
        val weekStart = LocalDate.of(2025, 12, 29)
        fun note(day: LocalDate, score: Int?) = DailyNoteEntity(
            epochDay = day.toEpochDay(),
            moodScore = score,
        )
        val points = moodChartPoints(
            weekStart = weekStart,
            notes = listOf(
                note(LocalDate.of(2025, 12, 28), 4),
                note(LocalDate.of(2026, 1, 1), 3),
                note(LocalDate.of(2025, 12, 29), 5),
                note(LocalDate.of(2025, 12, 30), null),
                note(LocalDate.of(2025, 12, 31), 6),
            ),
            maxScore = 5,
        )
        assertEquals(listOf(0, 3), points.map { it.dayIndex })
        assertEquals(listOf(5, 3), points.map { it.score })
    }

    @Test
    fun durationHandlesRegularAndOvernightBlocks() {
        assertEquals("1h 30m", plannerBlockDuration("09:00", "10:30"))
        assertEquals("5h 45m", plannerBlockDuration("23:15", "05:00"))
        assertEquals("45m", plannerBlockDuration("08:00", "08:45"))
        assertEquals("2h", plannerBlockDuration("13:00", "15:00"))
        assertNull(plannerBlockDuration("09:00", "09:00"))
        assertNull(plannerBlockDuration("bad", "10:00"))
    }
}
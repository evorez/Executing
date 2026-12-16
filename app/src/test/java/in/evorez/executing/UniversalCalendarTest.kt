package `in`.evorez.executing

import `in`.evorez.executing.ui.components.CalendarWeekMonthEngine
import `in`.evorez.executing.ui.components.UniversalCalendarController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class UniversalCalendarTest {

    @Test
    fun controller_defaultsCompact_andPreservesSelectedDateAcrossExpandCollapse() {
        val initial = LocalDate.of(2026, 12, 13)
        val controller = UniversalCalendarController(initialSelectedDate = initial)
        assertFalse(controller.isExpanded)
        assertEquals(initial, controller.selectedDate)

        // User selects Dec 25 while compact
        val picked = LocalDate.of(2026, 12, 25)
        controller.selectDate(picked)
        assertEquals(picked, controller.selectedDate)

        // Expand into monthly view -> keeps picked date, shows December 2026
        controller.expand()
        assertTrue(controller.isExpanded)
        assertEquals(picked, controller.selectedDate)
        assertEquals(YearMonth.of(2026, 12), controller.visibleMonth)

        // User browses forward two months without picking a date, then collapses
        controller.nextMonth()
        controller.nextMonth()
        assertEquals(YearMonth.of(2027, 2), controller.visibleMonth)
        assertEquals(picked, controller.selectedDate)

        // Collapse returns to the week containing selectedDate (Dec 25)
        controller.collapse()
        assertFalse(controller.isExpanded)
        assertEquals(picked, controller.selectedDate)
        assertEquals(picked, controller.visibleWeekAnchor)
    }

    @Test
    fun weekAndMonthNavigation_handlesYearBoundariesAndLeapYears() {
        val dec30 = LocalDate.of(2026, 12, 30)
        val week = CalendarWeekMonthEngine.weekDaysFor(dec30, DayOfWeek.MONDAY)
        assertEquals(7, week.size)
        assertEquals(LocalDate.of(2026, 12, 28), week.first())
        assertEquals(LocalDate.of(2027, 1, 3), week.last())

        val header = CalendarWeekMonthEngine.headerLabelForWeek(week, Locale.ENGLISH)
        assertTrue(header.contains("2026") && header.contains("2027"))

        // Leap year 2024 vs non-leap 2025
        val feb2024Days = CalendarWeekMonthEngine.monthGridWeeks(YearMonth.of(2024, 2), DayOfWeek.MONDAY)
            .flatten().filterNotNull()
        val feb2025Days = CalendarWeekMonthEngine.monthGridWeeks(YearMonth.of(2025, 2), DayOfWeek.MONDAY)
            .flatten().filterNotNull()
        assertEquals(29, feb2024Days.size)
        assertEquals(28, feb2025Days.size)
    }

    @Test
    fun localeFirstDayOfWeek_ordersWeekdaysAndMonthGridCorrectly() {
        val usFirst = CalendarWeekMonthEngine.localeFirstDayOfWeek(Locale.US)
        val ukFirst = CalendarWeekMonthEngine.localeFirstDayOfWeek(Locale.UK)
        assertEquals(DayOfWeek.SUNDAY, usFirst)
        assertEquals(DayOfWeek.MONDAY, ukFirst)

        val usOrder = CalendarWeekMonthEngine.orderedWeekdays(usFirst)
        assertEquals(DayOfWeek.SUNDAY, usOrder.first())
        assertEquals(DayOfWeek.SATURDAY, usOrder.last())

        val usWeek = CalendarWeekMonthEngine.weekDaysFor(LocalDate.of(2026, 12, 16), usFirst)
        assertEquals(DayOfWeek.SUNDAY, usWeek.first().dayOfWeek)
        assertEquals(LocalDate.of(2026, 12, 13), usWeek.first())
    }

    @Test
    fun controller_tracksSlideDirectionAcrossWeekAndMonthNavigation() {
        val controller = UniversalCalendarController(initialSelectedDate = LocalDate.of(2026, 12, 13))
        assertEquals(0, controller.slideDirection)

        controller.previousWeek()
        assertEquals(-1, controller.slideDirection)

        controller.nextWeek()
        assertEquals(1, controller.slideDirection)

        controller.expand()
        assertEquals(0, controller.slideDirection)

        controller.previousMonth()
        assertEquals(-1, controller.slideDirection)

        controller.nextMonth()
        assertEquals(1, controller.slideDirection)
    }
}

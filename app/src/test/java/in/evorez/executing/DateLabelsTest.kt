package `in`.evorez.executing

import `in`.evorez.executing.domain.time.DateLabels
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the one seam that turns java.time enums into user-facing calendar labels.
 * Before this module existed, six screens and two widgets printed
 * `DayOfWeek.name` / `Month.name`, which are English constants everywhere.
 */
class DateLabelsTest {

    private val english = Locale.ENGLISH

    @Test
    fun `month name is english and capitalised`() {
        assertEquals("September", DateLabels.monthName(Month.SEPTEMBER, english))
        assertEquals("January", DateLabels.monthName(Month.JANUARY, english))
    }

    @Test
    fun `short month name drops the trailing dot`() {
        assertEquals("Sep", DateLabels.monthShort(Month.SEPTEMBER, english))
    }

    @Test
    fun `monthYear matches the calendar header format`() {
        assertEquals("September 2026", DateLabels.monthYear(Month.SEPTEMBER, 2026, english))
        assertEquals(
            "September 2026",
            DateLabels.monthYear(LocalDate.of(2026, 9, 14), english)
        )
    }

    @Test
    fun `month name follows the device locale instead of the enum constant`() {
        val hindi = Locale.forLanguageTag("hi-IN")
        val hindiName = DateLabels.monthName(Month.SEPTEMBER, hindi)
        assertTrue("hindi name must not be blank", hindiName.isNotBlank())
        assertNotEquals("September", hindiName)
        assertNotEquals("SEPTEMBER", hindiName)
    }

    @Test
    fun `weekday short is three letters in english`() {
        assertEquals("Mon", DateLabels.weekdayShort(DayOfWeek.MONDAY, english))
        assertEquals("Sun", DateLabels.weekdayShort(DayOfWeek.SUNDAY, english))
    }

    @Test
    fun `weekday narrow is a single glyph`() {
        assertEquals("M", DateLabels.weekdayNarrow(DayOfWeek.MONDAY, english))
        assertTrue(DateLabels.weekdayNarrow(DayOfWeek.SUNDAY, english).length <= 2)
    }

    @Test
    fun `weekday full is the long form`() {
        assertEquals("Monday", DateLabels.weekdayFull(DayOfWeek.MONDAY, english))
    }

    @Test
    fun `labels never carry a trailing separator`() {
        listOf(
            DateLabels.monthName(Month.MAY, english),
            DateLabels.monthShort(Month.MAY, english),
            DateLabels.weekdayShort(DayOfWeek.FRIDAY, english),
            DateLabels.weekdayFull(DayOfWeek.FRIDAY, english)
        ).forEach { label ->
            assertTrue("'$label' must not end with a dot", !label.endsWith("."))
            assertTrue("'$label' must not be blank", label.isNotBlank())
        }
    }
}

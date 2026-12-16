package `in`.evorez.executing

import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun formatTime12Hour_formatsMidnightNoonAndAmPmProperly() {
        assertEquals("12:00 AM", formatTime12Hour(0))
        assertEquals("12:30 AM", formatTime12Hour(30))
        assertEquals("8:05 AM", formatTime12Hour(8 * 60 + 5))
        assertEquals("12:00 PM", formatTime12Hour(12 * 60))
        assertEquals("1:05 PM", formatTime12Hour(13 * 60 + 5))
        assertEquals("11:59 PM", formatTime12Hour(23 * 60 + 59))
    }

    @Test
    fun formatTimeRange12Hour_formatsRangesProperly() {
        assertEquals("9:00 AM – 10:30 AM", formatTimeRange12Hour(9 * 60, 10 * 60 + 30))
        assertEquals("11:30 AM – 1:00 PM", formatTimeRange12Hour(11 * 60 + 30, 13 * 60))
    }
}

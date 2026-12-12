package Com.Evorez.executing

import Com.Evorez.executing.core.DateLedger
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class SplitMonthTest {
    @Test
    fun leapFebruarySplitsAt15And29() {
        assertEquals(listOf(1..15, 16..29), DateLedger.splitMonth(2024, 2))
    }

    @Test
    fun commonFebruarySplitsAt15And28() {
        assertEquals(listOf(1..15, 16..28), DateLedger.splitMonth(2023, 2))
    }

    @Test
    fun thirtyAndThirtyOneDayMonthsUseTheirRealLastDay() {
        assertEquals(listOf(1..15, 16..30), DateLedger.splitMonth(2026, 4))
        assertEquals(listOf(1..15, 16..31), DateLedger.splitMonth(2026, 12))
    }

    @Test
    fun monthBoundsCoverLeapDay() {
        val bounds = DateLedger.monthBounds(YearMonth.of(2024, 2))
        assertEquals(29L, bounds.last - bounds.first + 1)
    }
}

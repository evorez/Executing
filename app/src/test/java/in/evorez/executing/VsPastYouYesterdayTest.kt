package `in`.evorez.executing

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.VsPastYouEngine
import `in`.evorez.executing.domain.engine.VsPastYouPeriod
import `in`.evorez.executing.domain.model.HabitDayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * "You vs Past You" used to start at a rolling week, which is a fine chart and a bad answer to
 * "did I do worse than yesterday?". The day comparison is the smallest honest one, so its windows get
 * pinned here: exactly two days are involved, and one scheduled day a side is enough to speak.
 */
class VsPastYouYesterdayTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val yesterday = today.minusDays(1)

    private fun dailyHabit(id: Long = 1L) = HabitEntity(
        id = id,
        name = "Daily",
        startDateIso = today.minusDays(30).toString()
    )

    private fun done(habitId: Long, day: LocalDate) = HabitLogEntity(
        habitId = habitId,
        dateIso = day.toString(),
        state = HabitDayState.COMPLETED,
        recordedValue = 1.0
    )

    @Test
    fun `the windows are today and yesterday, nothing wider`() {
        val result = VsPastYouEngine.compare(
            period = VsPastYouPeriod.YESTERDAY,
            allHabits = listOf(dailyHabit()),
            allLogs = listOf(done(1L, today), done(1L, yesterday)),
            today = today
        )
        assertEquals("1 day on each side, no rolling window sneaking in",
            "$today – $today", result.currentRangeLabel)
        assertEquals("$yesterday – $yesterday", result.previousRangeLabel)
    }

    @Test
    fun `one scheduled day a side is enough to compare`() {
        val result = VsPastYouEngine.compare(
            period = VsPastYouPeriod.YESTERDAY,
            allHabits = listOf(dailyHabit()),
            allLogs = listOf(done(1L, yesterday)),
            today = today
        )
        assertTrue("a single-day comparison must not demand three baseline days",
            result.hasSufficientData)
    }

    @Test
    fun `a day with nothing scheduled says so instead of inventing a number`() {
        val result = VsPastYouEngine.compare(
            period = VsPastYouPeriod.YESTERDAY,
            allHabits = emptyList(),
            allLogs = emptyList(),
            today = today
        )
        assertFalse(result.hasSufficientData)
        assertTrue(result.insufficientMessage.orEmpty().contains("Yesterday"))
    }

    @Test
    fun `finishing today and skipping yesterday reads as an improvement`() {
        val result = VsPastYouEngine.compare(
            period = VsPastYouPeriod.YESTERDAY,
            allHabits = listOf(dailyHabit()),
            allLogs = listOf(done(1L, today)),
            today = today
        )
        val completions = result.metrics.first { it.id == "completions" }
        assertEquals(1, completions.currentValue)
        assertEquals(0, completions.previousValue)
    }

    @Test
    fun `the weekly periods keep their old baseline rule`() {
        // one scheduled day is not enough for a week; this pins that the day rule did not leak upward
        val result = VsPastYouEngine.compare(
            period = VsPastYouPeriod.ROLLING_7_DAYS,
            allHabits = listOf(
                HabitEntity(id = 2L, name = "Started today", startDateIso = today.toString())
            ),
            allLogs = emptyList(),
            today = today
        )
        assertFalse(result.hasSufficientData)
    }
}

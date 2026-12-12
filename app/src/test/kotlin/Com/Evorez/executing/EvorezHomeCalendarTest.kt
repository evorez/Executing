package Com.Evorez.executing

import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.evorezGreeting
import Com.Evorez.executing.core.evorezGreetingSubtitle
import Com.Evorez.executing.core.evorezMonthSummary
import Com.Evorez.executing.core.habitDayDelta
import Com.Evorez.executing.core.habitDayProgress
import Com.Evorez.executing.core.hasHabitActivity
import Com.Evorez.executing.core.mondayFirstMonthGrid
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class EvorezHomeCalendarTest {
    private val habit = HabitEntity(id = 7, title = "Read", createdAtEpochDay = 0)

    @Test
    fun greetingUsesHourBoundaries() {
        assertEquals("Good night", evorezGreeting(0))
        assertEquals("Good night", evorezGreeting(4))
        assertEquals("Good morning", evorezGreeting(5))
        assertEquals("Good morning", evorezGreeting(11))
        assertEquals("Good afternoon", evorezGreeting(12))
        assertEquals("Good afternoon", evorezGreeting(16))
        assertEquals("Good evening", evorezGreeting(17))
        assertEquals("Good evening", evorezGreeting(20))
        assertEquals("Good night", evorezGreeting(21))
        assertEquals("Good night", evorezGreeting(23))
        assertTrue(evorezGreetingSubtitle(5).contains("fresh"))
        assertTrue(evorezGreetingSubtitle(13).contains("momentum"))
        assertTrue(evorezGreetingSubtitle(18).contains("intention"))
        assertTrue(evorezGreetingSubtitle(23).contains("Rest"))
    }

    @Test
    fun dayDeltaUsesPercentagePointsAndRequiresYesterdayData() {
        val today = habitDayProgressFor(done = 3, active = 4)
        val yesterday = habitDayProgressFor(done = 1, active = 2)
        assertEquals(25, habitDayDelta(today, yesterday, yesterdayHasData = true))
        assertNull(habitDayDelta(today, yesterday, yesterdayHasData = false))
        assertNull(
            habitDayDelta(
                today,
                habitDayProgressFor(done = 0, active = 0),
                yesterdayHasData = true,
            ),
        )
        assertNull(
            habitDayDelta(
                habitDayProgressFor(done = 0, active = 0),
                yesterday,
                yesterdayHasData = true,
            ),
        )
    }

    @Test
    fun mondayGridCoversLeapMonthAndYearBoundaries() {
        val leap = mondayFirstMonthGrid(YearMonth.of(2024, 2))
        assertEquals(42, leap.size)
        assertEquals(DayOfWeek.MONDAY, leap.first().dayOfWeek)
        assertEquals(LocalDate.of(2024, 1, 29), leap.first())
        assertEquals(LocalDate.of(2024, 3, 10), leap.last())
        assertTrue(LocalDate.of(2024, 2, 29) in leap)

        val yearEnd = mondayFirstMonthGrid(YearMonth.of(2023, 12))
        assertEquals(DayOfWeek.MONDAY, yearEnd.first().dayOfWeek)
        assertEquals(LocalDate.of(2023, 11, 27), yearEnd.first())
        assertEquals(LocalDate.of(2024, 1, 7), yearEnd.last())
    }

    @Test
    fun activityDotsRequireDoneLogForHabitActiveThatDay() {
        val day = LocalDate.of(2025, 1, 5)
        val epoch = day.toEpochDay()
        val done = HabitLogEntity(habitId = habit.id, epochDay = epoch, status = HabitStatus.DONE)
        val missed = done.copy(status = HabitStatus.MISSED)
        val doneByDay = HabitStats.doneIdsByDay(listOf(done))
        assertTrue(hasHabitActivity(listOf(habit), doneByDay, epoch))
        assertFalse(hasHabitActivity(listOf(habit), HabitStats.doneIdsByDay(listOf(missed)), epoch))
        assertFalse(
            hasHabitActivity(
                listOf(habit.copy(createdAtEpochDay = epoch + 1)),
                doneByDay,
                epoch,
            ),
        )
    }

    @Test
    fun monthSummaryComputesCompletionStreakAndActiveTotal() {
        val month = YearMonth.of(2025, 1)
        val logs = buildList {
            (1..3).forEach { day ->
                add(
                    HabitLogEntity(
                        habitId = habit.id,
                        epochDay = LocalDate.of(2025, 1, day).toEpochDay(),
                        status = HabitStatus.DONE,
                    ),
                )
            }
            add(
                HabitLogEntity(
                    habitId = habit.id,
                    epochDay = LocalDate.of(2025, 1, 4).toEpochDay(),
                    status = HabitStatus.MISSED,
                ),
            )
        }
        val summary = evorezMonthSummary(
            habits = listOf(habit),
            logs = logs,
            month = month,
            today = LocalDate.of(2025, 1, 5),
        )
        assertEquals(60, summary.completionPercent)
        assertEquals(3, summary.bestStreak)
        assertEquals(1, summary.activeHabitsThisMonth)
    }

    private fun habitDayProgressFor(done: Int, active: Int) = Com.Evorez.executing.core.HabitDayProgress(done, active)
}
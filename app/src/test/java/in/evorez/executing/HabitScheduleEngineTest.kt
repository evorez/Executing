package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitScheduleEngineTest {

    @Test
    fun `daily habit respects start date, end date, and rest days`() {
        val restMask = HabitScheduleEngine.dayBit(DayOfWeek.SUNDAY)
        val habit = HabitEntity(
            id = 1,
            name = "Read",
            startDateIso = "2024-02-28",
            endDateIso = "2024-03-04",
            restDaysMask = restMask
        )

        // Before start date
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2024-02-27"))).isFalse()
        // Leap day 2024-02-29 (Thursday)
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2024-02-29"))).isTrue()
        // Sunday 2024-03-03 is rest day
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2024-03-03"))).isFalse()
        // After end date
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2024-03-05"))).isFalse()
    }

    @Test
    fun `every N days calculates exact interval across month boundary`() {
        val habit = HabitEntity(
            id = 2,
            name = "Strength",
            scheduleType = ScheduleType.EVERY_N_DAYS,
            intervalDays = 3,
            startDateIso = "2026-11-29"
        )
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2026-11-29"))).isTrue()
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2026-11-30"))).isFalse()
        assertThat(HabitScheduleEngine.isScheduledOn(habit, LocalDate.parse("2026-12-02"))).isTrue()
    }

    @Test
    fun `unscheduled past days are NOT_SCHEDULED and never MISSED`() {
        val monWedMask = HabitScheduleEngine.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))
        val habit = HabitEntity(
            id = 3,
            name = "Run",
            scheduleType = ScheduleType.SELECTED_WEEKDAYS,
            scheduleDaysMask = monWedMask,
            startDateIso = "2026-12-01"
        )
        val tuesday = LocalDate.parse("2026-12-08") // Tuesday
        val state = HabitScheduleEngine.resolveDayState(habit, tuesday, null, LocalDate.parse("2026-12-11"))
        assertThat(state).isEqualTo(HabitDayState.NOT_SCHEDULED)
    }

    @Test
    fun `numerical and duration habits evaluate partial vs completed accurately`() {
        val habit = HabitEntity(
            id = 4,
            name = "Deep Study",
            type = HabitType.DURATION,
            targetValue = 60.0,
            unit = "min",
            startDateIso = "2026-12-01"
        )
        assertThat(HabitScheduleEngine.evaluateLogState(habit, 0.0)).isEqualTo(HabitDayState.PENDING)
        assertThat(HabitScheduleEngine.evaluateLogState(habit, 30.0)).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
        assertThat(HabitScheduleEngine.evaluateLogState(habit, 60.0)).isEqualTo(HabitDayState.COMPLETED)

        val log = HabitLogEntity(habitId = 4, dateIso = "2026-12-10", state = HabitDayState.PARTIALLY_COMPLETED, recordedValue = 30.0)
        assertThat(HabitScheduleEngine.progressFraction(habit, log)).isWithin(0.01f).of(0.5f)
    }
}

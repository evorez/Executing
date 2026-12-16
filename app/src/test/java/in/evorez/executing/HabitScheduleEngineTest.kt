package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.CompletionCelebrationPolicy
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

    @Test
    fun `hourly and yearly schedules evaluate accurately including leap years`() {
        val hourly = HabitEntity(
            id = 5,
            name = "Hydrate",
            scheduleType = ScheduleType.HOURLY,
            intervalDays = 2,
            startDateIso = "2026-12-10"
        )
        assertThat(HabitScheduleEngine.isScheduledOn(hourly, LocalDate.parse("2026-12-09"))).isFalse()
        assertThat(HabitScheduleEngine.isScheduledOn(hourly, LocalDate.parse("2026-12-10"))).isTrue()
        assertThat(HabitScheduleEngine.isScheduledOn(hourly, LocalDate.parse("2026-12-12"))).isTrue()

        val yearly = HabitEntity(
            id = 6,
            name = "Annual Checkup",
            scheduleType = ScheduleType.YEARLY,
            startDateIso = "2024-02-29"
        )
        assertThat(HabitScheduleEngine.isScheduledOn(yearly, LocalDate.parse("2024-02-29"))).isTrue()
        assertThat(HabitScheduleEngine.isScheduledOn(yearly, LocalDate.parse("2025-02-28"))).isTrue()
        assertThat(HabitScheduleEngine.isScheduledOn(yearly, LocalDate.parse("2025-03-01"))).isFalse()
    }

    @Test
    fun `completion celebration triggers only on transition to 100 percent`() {
        // Cold start emission from 0/0 -> 4/4 must not falsely celebrate
        assertThat(CompletionCelebrationPolicy.shouldTrigger(true, null, 4 to 4)).isFalse()
        assertThat(CompletionCelebrationPolicy.shouldTrigger(true, 0 to 0, 4 to 4)).isFalse()

        // Checking the final task triggers celebration
        assertThat(CompletionCelebrationPolicy.shouldTrigger(true, 3 to 4, 4 to 4)).isTrue()
        assertThat(CompletionCelebrationPolicy.shouldTrigger(true, 0 to 1, 1 to 1)).isTrue()

        // Already at 100% (e.g. switching tabs) does not re-trigger
        assertThat(CompletionCelebrationPolicy.shouldTrigger(true, 4 to 4, 4 to 4)).isFalse()

        // During onboarding must not trigger
        assertThat(CompletionCelebrationPolicy.shouldTrigger(false, 0 to 1, 1 to 1)).isFalse()
    }

    @Test
    fun `completion is restricted to today and yesterday only`() {
        val today = LocalDate.parse("2026-12-11")
        assertThat(HabitScheduleEngine.isCompletionAllowedForDate(today, today)).isTrue()
        assertThat(HabitScheduleEngine.isCompletionAllowedForDate(today.minusDays(1), today)).isTrue()
        assertThat(HabitScheduleEngine.isCompletionAllowedForDate(today.minusDays(2), today)).isFalse()
        assertThat(HabitScheduleEngine.isCompletionAllowedForDate(today.plusDays(1), today)).isFalse()
        assertThat(HabitScheduleEngine.isCompletionAllowedForDateIso("not-a-date", today)).isFalse()
    }

    @Test
    fun `duration habit uses durationMinutes when targetValue is unset`() {
        val durationHabit = HabitEntity(
            id = 7,
            name = "Meditate",
            type = HabitType.DURATION,
            targetValue = 1.0,
            durationMinutes = 20,
            startDateIso = "2026-12-01"
        )
        assertThat(HabitScheduleEngine.effectiveTargetValue(durationHabit)).isEqualTo(20.0)
        assertThat(HabitScheduleEngine.evaluateLogState(durationHabit, 10.0)).isEqualTo(HabitDayState.PARTIALLY_COMPLETED)
        assertThat(HabitScheduleEngine.evaluateLogState(durationHabit, 20.0)).isEqualTo(HabitDayState.COMPLETED)
    }
}

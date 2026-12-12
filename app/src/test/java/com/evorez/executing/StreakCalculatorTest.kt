package com.evorez.executing

import com.google.common.truth.Truth.assertThat
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.model.HabitDayState
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun `rest day and intentional skip preserve active streak without inflating count`() {
        val sundayRest = HabitScheduleEngine.dayBit(DayOfWeek.SUNDAY)
        val habit = HabitEntity(
            id = 1,
            name = "Practice",
            startDateIso = "2026-12-04", // Friday
            restDaysMask = sundayRest
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-04", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-05", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 6 is Sunday (rest day, no log)
            HabitLogEntity(habitId = 1, dateIso = "2026-12-07", state = HabitDayState.INTENTIONALLY_SKIPPED, recordedValue = 0.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-08", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val today = LocalDate.parse("2026-12-10") // Pending today should not break yesterday's streak
        val summary = StreakCalculator.calculate(habit, logs, today)

        assertThat(summary.currentStreak).isEqualTo(4)
        assertThat(summary.longestStreak).isEqualTo(4)
        assertThat(summary.totalCompleted).isEqualTo(4)
        assertThat(summary.totalScheduled).isEqualTo(4)
        assertThat(summary.completionRatePercent).isEqualTo(100)
    }

    @Test
    fun `missed scheduled day breaks current streak while preserving longest streak`() {
        val habit = HabitEntity(id = 1, name = "Meditate", startDateIso = "2026-12-01")
        val logs = listOf(
            HabitLogEntity(habitId = 1, dateIso = "2026-12-01", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-02", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1, dateIso = "2026-12-03", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 04 missed
            HabitLogEntity(habitId = 1, dateIso = "2026-12-05", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, LocalDate.parse("2026-12-05"))
        assertThat(summary.longestStreak).isEqualTo(3)
        assertThat(summary.currentStreak).isEqualTo(1)
        assertThat(summary.totalCompleted).isEqualTo(4)
        assertThat(summary.totalScheduled).isEqualTo(5)
        assertThat(summary.completionRatePercent).isEqualTo(80)
    }

    @Test
    fun `backdated ticks before startDateIso count toward streak and completion rate`() {
        val today = LocalDate.parse("2026-12-12")
        val habit = HabitEntity(id = 2, name = "Read", startDateIso = "2026-12-12")
        val logs = listOf(
            HabitLogEntity(habitId = 2, dateIso = "2026-12-10", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2, dateIso = "2026-12-12", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, today)
        assertThat(summary.currentStreak).isEqualTo(3)
        assertThat(summary.longestStreak).isEqualTo(3)
        assertThat(summary.totalCompleted).isEqualTo(3)
        assertThat(summary.totalScheduled).isEqualTo(3)
        assertThat(summary.completionRatePercent).isEqualTo(100)
    }

    @Test
    fun `gap in backdated ticks before startDateIso breaks streak`() {
        val today = LocalDate.parse("2026-12-12")
        val habit = HabitEntity(id = 3, name = "Write", startDateIso = "2026-12-12")
        val logs = listOf(
            HabitLogEntity(habitId = 3, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            // Dec 10 unticked gap
            HabitLogEntity(habitId = 3, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 3, dateIso = "2026-12-12", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val summary = StreakCalculator.calculate(habit, logs, today)
        assertThat(summary.currentStreak).isEqualTo(2)
        assertThat(summary.longestStreak).isEqualTo(2)
        assertThat(summary.totalCompleted).isEqualTo(3)
    }
}

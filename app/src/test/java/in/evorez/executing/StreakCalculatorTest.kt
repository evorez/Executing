package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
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
}

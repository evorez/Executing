package `in`.evorez.executing

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import org.junit.Test
import java.time.LocalDate

class ExecutionScoreCalculatorTest {

    @Test
    fun `empty database returns null unavailable score and never invents numbers`() {
        val today = LocalDate.parse("2026-12-11")
        val res = ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = emptyList(),
            logsForDate = emptyList(),
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(),
            today = today
        )
        assertThat(res.totalScore).isNull()
    }

    @Test
    fun `future dates always return null score`() {
        val today = LocalDate.parse("2026-12-11")
        val future = today.plusDays(1)
        val res = ExecutionScoreCalculator.calculateForDate(
            date = future,
            habits = listOf(HabitEntity(id = 1, name = "Read", startDateIso = "2026-12-01")),
            logsForDate = emptyList(),
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(),
            today = today
        )
        assertThat(res.totalScore).isNull()
    }

    @Test
    fun `weighted score computes accurately across habits, priorities, and journal`() {
        val today = LocalDate.parse("2026-12-11")
        val h1 = HabitEntity(id = 1, name = "Read", startDateIso = "2026-12-01")
        val h2 = HabitEntity(id = 2, name = "Train", startDateIso = "2026-12-01")
        val logs = listOf(HabitLogEntity(habitId = 1, dateIso = today.toString(), state = HabitDayState.COMPLETED))
        val tasks = listOf(
            TaskEntity(id = 1, title = "Ship release", dateIso = today.toString(), isTopThree = true, isCompleted = true),
            TaskEntity(id = 2, title = "Write tests", dateIso = today.toString(), isTopThree = true, isCompleted = true)
        )
        val journals = listOf(JournalEntryEntity(id = 1, dateIso = today.toString(), content = "Solid focus."))

        // Habits: 50% (weight 50), Priorities: 100% (weight 30), Reflection (journal only): 80% (weight 20)
        // Weighted = (50*50 + 100*30 + 80*20) / 100 = (2500 + 3000 + 1600) / 100 = 71
        val res = ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = listOf(h1, h2),
            logsForDate = logs,
            tasksForDate = tasks,
            journalEntriesForDate = journals,
            trackerLogsForDate = emptyList(),
            weights = ExecutionScoreWeights(50, 30, 20),
            today = today
        )
        assertThat(res.habitScore).isEqualTo(50)
        assertThat(res.priorityScore).isEqualTo(100)
        assertThat(res.reflectionScore).isEqualTo(80)
        assertThat(res.totalScore).isEqualTo(71)
    }
}

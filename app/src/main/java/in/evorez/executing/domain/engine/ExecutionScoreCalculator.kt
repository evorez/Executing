package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.ExecutionScoreBreakdown
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import java.time.LocalDate

data class PeriodExecutionScore(
    val startDateIso: String,
    val endDateIso: String,
    val totalScore: Int?,
    val habitScore: Int?,
    val priorityScore: Int?,
    val reflectionScore: Int?,
    val habitPointsContributed: Int?,
    val priorityPointsContributed: Int?,
    val reflectionPointsContributed: Int?,
    val scheduledHabitsCount: Int,
    val completedHabitsCount: Int,
    val prioritiesCount: Int,
    val completedPrioritiesCount: Int,
    val loggedDaysCount: Int,
    val elapsedDaysCount: Int,
    val baseWeights: ExecutionScoreWeights,
    val effectiveHabitWeight: Int,
    val effectivePriorityWeight: Int,
    val effectiveReflectionWeight: Int,
    val explanation: String
)

object ExecutionScoreCalculator {

    fun calculateForDate(
        date: LocalDate,
        habits: List<HabitEntity>,
        logsForDate: List<HabitLogEntity>,
        tasksForDate: List<TaskEntity>,
        journalEntriesForDate: List<JournalEntryEntity>,
        trackerLogsForDate: List<TrackerLogEntity>,
        weights: ExecutionScoreWeights,
        today: LocalDate = LocalDate.now()
    ): ExecutionScoreBreakdown {
        val period = calculateForRange(
            startDate = date,
            endDate = date,
            habits = habits,
            logs = logsForDate,
            tasks = tasksForDate,
            journalEntries = journalEntriesForDate,
            trackerLogs = trackerLogsForDate,
            weights = weights,
            today = today
        )
        return ExecutionScoreBreakdown(
            dateIso = date.toString(),
            totalScore = period.totalScore,
            habitScore = period.habitScore,
            priorityScore = period.priorityScore,
            reflectionScore = period.reflectionScore,
            scheduledHabitsCount = period.scheduledHabitsCount,
            completedHabitsCount = period.completedHabitsCount,
            prioritiesCount = period.prioritiesCount,
            completedPrioritiesCount = period.completedPrioritiesCount,
            hasReflectionOrLog = period.loggedDaysCount > 0,
            explanation = period.explanation
        )
    }

    fun calculateForRange(
        startDate: LocalDate,
        endDate: LocalDate,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        journalEntries: List<JournalEntryEntity>,
        trackerLogs: List<TrackerLogEntity>,
        weights: ExecutionScoreWeights,
        today: LocalDate = LocalDate.now()
    ): PeriodExecutionScore = ExecutionStatsCalculator.computePeriodScore(
        startDate = startDate,
        endDate = endDate,
        habits = habits,
        logs = logs,
        tasks = tasks,
        journalEntries = journalEntries,
        trackerLogs = trackerLogs,
        weights = weights,
        today = today
    )
}

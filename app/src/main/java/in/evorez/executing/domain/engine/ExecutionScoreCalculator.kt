package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.ExecutionScoreBreakdown
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate
import kotlin.math.roundToInt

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
        val dateIso = date.toString()

        if (date.isAfter(today)) {
            return ExecutionScoreBreakdown(
                dateIso = dateIso,
                totalScore = null,
                habitScore = null,
                priorityScore = null,
                reflectionScore = null,
                scheduledHabitsCount = 0,
                completedHabitsCount = 0,
                prioritiesCount = 0,
                completedPrioritiesCount = 0,
                hasReflectionOrLog = false,
                explanation = "Future dates do not have an execution score yet."
            )
        }

        val logMap = logsForDate.associateBy { it.habitId }
        val activeForDate = habits.filter { !it.isArchived || logMap.containsKey(it.id) }

        var scheduledCount = 0
        var completedCount = 0
        var habitPoints = 0.0

        activeForDate.forEach { habit ->
            val log = logMap[habit.id]
            val state = HabitScheduleEngine.resolveDayState(habit, date, log, today)
            when (state) {
                HabitDayState.COMPLETED -> {
                    scheduledCount++
                    completedCount++
                    habitPoints += 1.0
                }
                HabitDayState.PARTIALLY_COMPLETED -> {
                    scheduledCount++
                    habitPoints += HabitScheduleEngine.progressFraction(habit, log).toDouble().coerceIn(0.1, 0.99)
                }
                HabitDayState.MISSED, HabitDayState.PENDING -> {
                    scheduledCount++
                }
                HabitDayState.INTENTIONALLY_SKIPPED,
                HabitDayState.NOT_SCHEDULED -> {
                    // Rest days, intentionally skipped, and unscheduled habits do NOT penalize the score.
                }
            }
        }

        val habitScore: Int? = if (scheduledCount > 0) {
            ((habitPoints / scheduledCount) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val topPriorities = tasksForDate.filter { it.isTopThree }.ifEmpty { tasksForDate }
        val prioritiesCount = topPriorities.size
        val completedPrioritiesCount = topPriorities.count { it.isCompleted }
        val priorityScore: Int? = if (prioritiesCount > 0) {
            ((completedPrioritiesCount.toDouble() / prioritiesCount) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val hasJournal = journalEntriesForDate.any { it.content.isNotBlank() }
        val hasTracker = trackerLogsForDate.isNotEmpty()
        val hasReflectionOrLog = hasJournal || hasTracker
        val reflectionScore: Int? = when {
            hasJournal && hasTracker -> 100
            hasJournal || hasTracker -> 80
            else -> null
        }

        val normalized = weights.normalized()
        val weightedParts = mutableListOf<Pair<Int, Int>>() // score to weight
        if (habitScore != null && normalized.habitWeight > 0) {
            weightedParts += habitScore to normalized.habitWeight
        }
        if (priorityScore != null && normalized.priorityWeight > 0) {
            weightedParts += priorityScore to normalized.priorityWeight
        }
        if (reflectionScore != null && normalized.reflectionWeight > 0) {
            weightedParts += reflectionScore to normalized.reflectionWeight
        }

        // If user has habits or priorities but skipped reflection, reflection acts as 0 only if user actually logged nothing all day?
        // Per spec: "Missing information must not automatically be interpreted as failure."
        // Therefore, only categories with meaningful scheduled items or logs contribute to the denominator!
        val totalScore: Int? = if (weightedParts.isEmpty()) {
            null
        } else {
            val weightSum = weightedParts.sumOf { it.second }.coerceAtLeast(1)
            val weightedTotal = weightedParts.sumOf { it.first * it.second }
            (weightedTotal.toDouble() / weightSum).roundToInt().coerceIn(0, 100)
        }

        val explanation = if (totalScore == null) {
            "No scheduled habits, priorities, or reflection logs recorded for $dateIso."
        } else {
            buildString {
                append("Calculated locally using active categories: ")
                val parts = mutableListOf<String>()
                if (habitScore != null) parts += "Habits ${normalized.habitWeight}% ($completedCount/$scheduledCount)"
                if (priorityScore != null) parts += "Priorities ${normalized.priorityWeight}% ($completedPrioritiesCount/$prioritiesCount)"
                if (reflectionScore != null) parts += "Reflection/Logs ${normalized.reflectionWeight}%"
                append(parts.joinToString(" · "))
                append(". Unscheduled days and rest days are excluded.")
            }
        }

        return ExecutionScoreBreakdown(
            dateIso = dateIso,
            totalScore = totalScore,
            habitScore = habitScore,
            priorityScore = priorityScore,
            reflectionScore = reflectionScore,
            scheduledHabitsCount = scheduledCount,
            completedHabitsCount = completedCount,
            prioritiesCount = prioritiesCount,
            completedPrioritiesCount = completedPrioritiesCount,
            hasReflectionOrLog = hasReflectionOrLog,
            explanation = explanation
        )
    }
}

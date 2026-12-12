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
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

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

    /**
     * Authoritative Execution Score calculation for any single day or date range.
     *
     * Rules:
     * 1. Future dates are excluded; if the entire range is in the future, score is null (unavailable).
     * 2. Rest days, unscheduled dates, intentionally skipped habits, and archived habits without logs
     *    on a date never penalize the score.
     * 3. Partially completed numerical/duration habits contribute their completion fraction.
     * 4. Categories with no scheduled items or no recorded logs in the period do NOT count as 0% failure;
     *    active category weights are normalized proportionally so the breakdown points sum exactly to totalScore.
     */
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
    ): PeriodExecutionScore {
        val normalized = weights.normalized()
        if (startDate.isAfter(endDate) || startDate.isAfter(today)) {
            return PeriodExecutionScore(
                startDateIso = startDate.toString(),
                endDateIso = endDate.toString(),
                totalScore = null,
                habitScore = null,
                priorityScore = null,
                reflectionScore = null,
                habitPointsContributed = null,
                priorityPointsContributed = null,
                reflectionPointsContributed = null,
                scheduledHabitsCount = 0,
                completedHabitsCount = 0,
                prioritiesCount = 0,
                completedPrioritiesCount = 0,
                loggedDaysCount = 0,
                elapsedDaysCount = 0,
                baseWeights = normalized,
                effectiveHabitWeight = 0,
                effectivePriorityWeight = 0,
                effectiveReflectionWeight = 0,
                explanation = if (startDate.isAfter(today)) {
                    "Future dates do not have an execution score yet."
                } else {
                    "No valid dates in selected range."
                }
            )
        }

        val effectiveEnd = if (endDate.isAfter(today)) today else endDate
        val elapsedDaysCount = (ChronoUnit.DAYS.between(startDate, effectiveEnd).toInt() + 1).coerceAtLeast(1)

        val logsByDate = logs.groupBy { it.dateIso }
        val tasksByDate = tasks.groupBy { it.dateIso }
        val journalsByDate = journalEntries.groupBy { it.dateIso }
        val trackersByDate = trackerLogs.groupBy { it.dateIso }

        var scheduledHabits = 0
        var completedHabits = 0
        var habitPoints = 0.0

        var prioritiesCount = 0
        var completedPriorities = 0

        var loggedDaysCount = 0
        var singleDayHasBoth = false

        var cursor = startDate
        while (!cursor.isAfter(effectiveEnd)) {
            val iso = cursor.toString()
            val dayLogs = logsByDate[iso].orEmpty().associateBy { it.habitId }
            habits.forEach { habit ->
                if (!habit.isArchived || dayLogs.containsKey(habit.id)) {
                    val log = dayLogs[habit.id]
                    when (HabitScheduleEngine.resolveDayState(habit, cursor, log, today)) {
                        HabitDayState.COMPLETED -> {
                            scheduledHabits++
                            completedHabits++
                            habitPoints += 1.0
                        }
                        HabitDayState.PARTIALLY_COMPLETED -> {
                            scheduledHabits++
                            habitPoints += HabitScheduleEngine.progressFraction(habit, log).toDouble().coerceIn(0.1, 0.99)
                        }
                        HabitDayState.MISSED, HabitDayState.PENDING -> {
                            scheduledHabits++
                        }
                        HabitDayState.INTENTIONALLY_SKIPPED,
                        HabitDayState.NOT_SCHEDULED -> Unit
                    }
                }
            }

            val dayTasks = tasksByDate[iso].orEmpty()
            val dayPriorities = dayTasks.filter { it.isTopThree }.ifEmpty { dayTasks }
            prioritiesCount += dayPriorities.size
            completedPriorities += dayPriorities.count { it.isCompleted }

            val hasJournal = journalsByDate[iso].orEmpty().any { it.content.isNotBlank() }
            val hasTracker = trackersByDate[iso].orEmpty().isNotEmpty()
            if (hasJournal || hasTracker) {
                loggedDaysCount++
                if (hasJournal && hasTracker) singleDayHasBoth = true
            }

            cursor = cursor.plusDays(1)
        }

        val habitScore: Int? = if (scheduledHabits > 0) {
            ((habitPoints / scheduledHabits) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val priorityScore: Int? = if (prioritiesCount > 0) {
            ((completedPriorities.toDouble() / prioritiesCount) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val reflectionScore: Int? = when {
            loggedDaysCount == 0 -> null
            elapsedDaysCount == 1 -> if (singleDayHasBoth) 100 else 80
            else -> ((loggedDaysCount.toDouble() / elapsedDaysCount) * 100.0).roundToInt().coerceIn(0, 100)
        }

        data class ActiveCat(val key: String, val score: Int, val baseWeight: Int)
        val activeCats = buildList {
            if (habitScore != null && normalized.habitWeight > 0) add(ActiveCat("habit", habitScore, normalized.habitWeight))
            if (priorityScore != null && normalized.priorityWeight > 0) add(ActiveCat("priority", priorityScore, normalized.priorityWeight))
            if (reflectionScore != null && normalized.reflectionWeight > 0) add(ActiveCat("reflection", reflectionScore, normalized.reflectionWeight))
        }

        if (activeCats.isEmpty()) {
            return PeriodExecutionScore(
                startDateIso = startDate.toString(),
                endDateIso = effectiveEnd.toString(),
                totalScore = null,
                habitScore = null,
                priorityScore = null,
                reflectionScore = null,
                habitPointsContributed = null,
                priorityPointsContributed = null,
                reflectionPointsContributed = null,
                scheduledHabitsCount = scheduledHabits,
                completedHabitsCount = completedHabits,
                prioritiesCount = prioritiesCount,
                completedPrioritiesCount = completedPriorities,
                loggedDaysCount = loggedDaysCount,
                elapsedDaysCount = elapsedDaysCount,
                baseWeights = normalized,
                effectiveHabitWeight = 0,
                effectivePriorityWeight = 0,
                effectiveReflectionWeight = 0,
                explanation = "No scheduled tasks, Top 3 priorities, or reflection logs recorded in this period."
            )
        }

        val activeWeightSum = activeCats.sumOf { it.baseWeight }.coerceAtLeast(1)
        val exactPoints = activeCats.associate { cat ->
            cat.key to (cat.score.toDouble() * cat.baseWeight / activeWeightSum)
        }
        val totalScore = exactPoints.values.sum().roundToInt().coerceIn(0, 100)

        // Largest-remainder allocation so breakdown points sum strictly to totalScore
        val floors = exactPoints.mapValues { it.value.toInt() }.toMutableMap()
        val remainder = (totalScore - floors.values.sum()).coerceAtLeast(0)
        if (remainder > 0) {
            exactPoints.entries
                .sortedByDescending { it.value - floors.getValue(it.key) }
                .take(remainder)
                .forEach { floors[it.key] = floors.getValue(it.key) + 1 }
        }

        val effWeights = activeCats.associate { cat ->
            cat.key to ((cat.baseWeight * 100.0) / activeWeightSum).roundToInt()
        }

        val explanation = buildString {
            append("Weighted from active categories (base ")
            append("${normalized.habitWeight}/${normalized.priorityWeight}/${normalized.reflectionWeight}%): ")
            val parts = mutableListOf<String>()
            if (habitScore != null) parts += "Tasks $habitScore% (${effWeights["habit"]}% active)"
            if (priorityScore != null) parts += "Top 3 $priorityScore% (${effWeights["priority"]}% active)"
            if (reflectionScore != null) parts += "Logs $reflectionScore% (${effWeights["reflection"]}% active)"
            append(parts.joinToString(" · "))
            append(". Empty categories, rest days, and intentional skips are excluded.")
        }

        return PeriodExecutionScore(
            startDateIso = startDate.toString(),
            endDateIso = effectiveEnd.toString(),
            totalScore = totalScore,
            habitScore = habitScore,
            priorityScore = priorityScore,
            reflectionScore = reflectionScore,
            habitPointsContributed = floors["habit"],
            priorityPointsContributed = floors["priority"],
            reflectionPointsContributed = floors["reflection"],
            scheduledHabitsCount = scheduledHabits,
            completedHabitsCount = completedHabits,
            prioritiesCount = prioritiesCount,
            completedPrioritiesCount = completedPriorities,
            loggedDaysCount = loggedDaysCount,
            elapsedDaysCount = elapsedDaysCount,
            baseWeights = normalized,
            effectiveHabitWeight = effWeights["habit"] ?: 0,
            effectivePriorityWeight = effWeights["priority"] ?: 0,
            effectiveReflectionWeight = effWeights["reflection"] ?: 0,
            explanation = explanation
        )
    }
}

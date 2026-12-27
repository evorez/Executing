package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class FocusSummary(
    val totalSessions: Int,
    val completedSessions: Int,
    val totalMinutes: Int,
    val totalSeconds: Int
)

data class UnifiedExecutionStats(
    val completionSummary: CompletionSummary,
    val habitStats: Map<Long, HabitStatsSummary>,
    val periodScore: PeriodExecutionScore
)

/**
 * Single authoritative stats engine shared across streak, completion rate, and execution score.
 * Ensures backdated ticks, intentional skips, rest days, and empty days are evaluated identically.
 */
object ExecutionStatsCalculator {

    const val MIN_HISTORY_DAYS_FOR_RATE = 4

    fun habitHistoryDaysCount(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val configuredStart = runCatching { LocalDate.parse(habit.startDateIso) }.getOrNull() ?: today
        val earliestLog = logs
            .asSequence()
            .filter { it.habitId == habit.id }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .minOrNull()
        val start = if (earliestLog != null && earliestLog.isBefore(configuredStart)) earliestLog else configuredStart
        if (start.isAfter(today)) return 0
        val summary = summarizeRange(
            habits = listOf(habit),
            logs = logs,
            startDate = start,
            endDate = today,
            today = today,
            includePendingAsScheduled = true
        )
        val distinctLoggedDays = logs
            .asSequence()
            .filter { it.habitId == habit.id }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .distinct()
            .count()
        return maxOf(summary.scheduledCount, distinctLoggedDays)
    }

    fun hasSufficientHistory(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        minDays: Int = MIN_HISTORY_DAYS_FOR_RATE
    ): Boolean = habitHistoryDaysCount(habit, logs, today) >= minDays

    fun hasSufficientAppHistory(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        minDays: Int = MIN_HISTORY_DAYS_FOR_RATE
    ): Boolean {
        if (habits.isEmpty()) return false
        val loggedDates = logs
            .asSequence()
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .toSet()
        if (loggedDates.size >= minDays) return true
        val earliestStart = (habits.mapNotNull { runCatching { LocalDate.parse(it.startDateIso) }.getOrNull() } + loggedDates)
            .filter { !it.isAfter(today) }
            .minOrNull() ?: return false
        var activeDays = 0
        var d = earliestStart
        while (!d.isAfter(today)) {
            val isLogged = d in loggedDates
            val isScheduled = habits.any { !it.isArchived && HabitScheduleEngine.isScheduledOn(it, d) }
            if (isLogged || isScheduled) {
                activeDays++
                if (activeDays >= minDays) return true
            }
            d = d.plusDays(1)
        }
        return false
    }

    fun computeStats(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        tasks: List<TaskEntity> = emptyList(),
        journalEntries: List<JournalEntryEntity> = emptyList(),
        trackerLogs: List<TrackerLogEntity> = emptyList(),
        weights: ExecutionScoreWeights = ExecutionScoreWeights(),
        today: LocalDate = LocalDate.now()
    ): UnifiedExecutionStats {
        val completion = summarizeRange(
            habits = habits,
            logs = logs,
            startDate = startDate,
            endDate = endDate,
            today = today,
            includePendingAsScheduled = true
        )
        val logsByHabit = logs.groupBy { it.habitId }
        val perHabit = habits.associate { habit ->
            habit.id to computeHabitStats(habit, logsByHabit[habit.id].orEmpty(), today)
        }
        val score = computePeriodScore(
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
        return UnifiedExecutionStats(
            completionSummary = completion,
            habitStats = perHabit,
            periodScore = score
        )
    }

    fun summarizeRange(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate = LocalDate.now(),
        includePendingAsScheduled: Boolean = true
    ): CompletionSummary {
        if (habits.isEmpty() || startDate.isAfter(endDate) || startDate.isAfter(today)) {
            return CompletionSummary(0, 0, 0, 0.0, null, 0f)
        }
        val effectiveEnd = if (endDate.isAfter(today)) today else endDate
        val logsByKey = logs.associateBy { it.habitId to it.dateIso }
        var scheduled = 0
        var completed = 0
        var skipped = 0
        var earnedPoints = 0.0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val iso = d.toString()
            habits.forEach { habit ->
                val log = logsByKey[habit.id to iso]
                if (!habit.isArchived || log != null) {
                    when (HabitScheduleEngine.resolveDayState(habit, d, log, today)) {
                        HabitDayState.COMPLETED -> {
                            scheduled++
                            completed++
                            earnedPoints += 1.0
                        }
                        HabitDayState.PARTIALLY_COMPLETED -> {
                            scheduled++
                            earnedPoints += HabitScheduleEngine.progressFraction(habit, log)
                                .toDouble().coerceIn(0.1, 0.99)
                        }
                        HabitDayState.MISSED -> scheduled++
                        HabitDayState.PENDING -> if (includePendingAsScheduled) scheduled++
                        HabitDayState.INTENTIONALLY_SKIPPED -> skipped++
                        HabitDayState.NOT_SCHEDULED -> Unit
                    }
                }
            }
            d = d.plusDays(1)
        }
        val ratePercent = if (scheduled == 0) {
            null
        } else {
            ((earnedPoints * 100.0) / scheduled).roundToInt().coerceIn(0, 100)
        }
        val fraction = if (scheduled == 0) 0f else (earnedPoints / scheduled).toFloat().coerceIn(0f, 1f)
        return CompletionSummary(
            completedCount = completed,
            scheduledCount = scheduled,
            skippedCount = skipped,
            earnedPoints = earnedPoints,
            ratePercent = ratePercent,
            fraction = fraction
        )
    }

    fun computeHabitStats(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        rescuedDateIsos: Set<String> = emptySet()
    ): HabitStatsSummary {
        val effectiveRescued = if (habit.streakProtectionEnabled) rescuedDateIsos else emptySet()
        val configuredStart = runCatching { LocalDate.parse(habit.startDateIso) }.getOrNull() ?: today
        val earliestBackdatedLog = logs
            .asSequence()
            .filter {
                it.state == HabitDayState.COMPLETED ||
                    it.state == HabitDayState.PARTIALLY_COMPLETED
            }
            .mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }
            .filter { !it.isAfter(today) }
            .minOrNull()

        val start = when {
            earliestBackdatedLog != null && earliestBackdatedLog.isBefore(configuredStart) -> earliestBackdatedLog
            else -> configuredStart
        }
        if (start.isAfter(today)) {
            return HabitStatsSummary(0, 0, 0, 0, 0)
        }
        val endBound = habit.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.let { if (it.isBefore(today)) it else today } ?: today

        val logByDate = logs.associateBy { it.dateIso }
        val summary = summarizeRange(
            habits = listOf(habit),
            logs = logs,
            startDate = start,
            endDate = endBound,
            today = today,
            includePendingAsScheduled = false
        )

        var longest = 0
        var running = 0
        var cursor = start
        while (!cursor.isAfter(endBound)) {
            val cursorIso = cursor.toString()
            val log = logByDate[cursorIso]
            val state = HabitScheduleEngine.resolveDayState(habit, cursor, log, today)
            when (state) {
                HabitDayState.COMPLETED -> {
                    running++
                    if (running > longest) longest = running
                }
                HabitDayState.PARTIALLY_COMPLETED,
                HabitDayState.MISSED -> {
                    if (cursorIso in effectiveRescued) {
                        // Streak Freeze bridges missed day without inflating completion count
                    } else {
                        running = 0
                    }
                }
                HabitDayState.INTENTIONALLY_SKIPPED -> { /* preserves streak */ }
                HabitDayState.NOT_SCHEDULED -> {
                    // Only scheduled rest days preserve streak; unlogged gaps in backdated pre-start days break it
                    if (cursor.isBefore(configuredStart)) running = 0
                }
                HabitDayState.PENDING -> Unit
            }
            cursor = cursor.plusDays(1)
        }

        // Compute current streak backwards from today (allowing today's PENDING/rest/skip/protected miss not to break yesterday's streak)
        var currentStreak = 0
        var back = endBound
        val todayState = HabitScheduleEngine.resolveDayState(habit, back, logByDate[back.toString()], today)
        if (todayState == HabitDayState.PENDING ||
            todayState == HabitDayState.INTENTIONALLY_SKIPPED ||
            (todayState == HabitDayState.MISSED && back.toString() in effectiveRescued) ||
            (todayState == HabitDayState.NOT_SCHEDULED && !back.isBefore(configuredStart))
        ) {
            back = back.minusDays(1)
        }
        while (!back.isBefore(start)) {
            val backIso = back.toString()
            val state = HabitScheduleEngine.resolveDayState(habit, back, logByDate[backIso], today)
            when (state) {
                HabitDayState.COMPLETED -> currentStreak++
                HabitDayState.INTENTIONALLY_SKIPPED -> { /* preserves streak */ }
                HabitDayState.NOT_SCHEDULED -> {
                    if (back.isBefore(configuredStart)) break
                }
                HabitDayState.MISSED -> {
                    if (backIso !in effectiveRescued) break
                }
                HabitDayState.PARTIALLY_COMPLETED -> {
                    if (backIso !in effectiveRescued) break
                }
                HabitDayState.PENDING -> break
            }
            back = back.minusDays(1)
        }

        return HabitStatsSummary(
            currentStreak = currentStreak,
            longestStreak = maxOf(longest, currentStreak),
            completionRatePercent = summary.ratePercent ?: 0,
            totalCompleted = summary.completedCount,
            totalScheduled = summary.scheduledCount
        )
    }

    fun computePeriodScore(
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

        val habitSummary = summarizeRange(
            habits = habits,
            logs = logs,
            startDate = startDate,
            endDate = effectiveEnd,
            today = today,
            includePendingAsScheduled = true
        )

        val tasksByDate = tasks.groupBy { it.dateIso }
        val journalsByDate = journalEntries.groupBy { it.dateIso }
        val trackersByDate = trackerLogs.groupBy { it.dateIso }

        var prioritiesCount = 0
        var completedPriorities = 0
        var loggedDaysCount = 0
        var singleDayHasBoth = false

        var cursor = startDate
        while (!cursor.isAfter(effectiveEnd)) {
            val iso = cursor.toString()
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

        val habitScore = habitSummary.ratePercent
        val priorityScore: Int? = if (prioritiesCount > 0) {
            ((completedPriorities.toDouble() / prioritiesCount) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        // A day/period with NO scheduled tasks and NO priorities has no execution data (must show "No data", never Score 100).
        if (habitScore == null && priorityScore == null) {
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
                scheduledHabitsCount = habitSummary.scheduledCount,
                completedHabitsCount = habitSummary.completedCount,
                prioritiesCount = prioritiesCount,
                completedPrioritiesCount = completedPriorities,
                loggedDaysCount = loggedDaysCount,
                elapsedDaysCount = elapsedDaysCount,
                baseWeights = normalized,
                effectiveHabitWeight = 0,
                effectivePriorityWeight = 0,
                effectiveReflectionWeight = 0,
                explanation = "No tasks scheduled or logged in this period."
            )
        }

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
                habitScore = habitScore,
                priorityScore = priorityScore,
                reflectionScore = reflectionScore,
                habitPointsContributed = null,
                priorityPointsContributed = null,
                reflectionPointsContributed = null,
                scheduledHabitsCount = habitSummary.scheduledCount,
                completedHabitsCount = habitSummary.completedCount,
                prioritiesCount = prioritiesCount,
                completedPrioritiesCount = completedPriorities,
                loggedDaysCount = loggedDaysCount,
                elapsedDaysCount = elapsedDaysCount,
                baseWeights = normalized,
                effectiveHabitWeight = 0,
                effectivePriorityWeight = 0,
                effectiveReflectionWeight = 0,
                explanation = "No active weighted categories recorded in this period."
            )
        }

        val activeWeightSum = activeCats.sumOf { it.baseWeight }.coerceAtLeast(1)
        val exactPoints = activeCats.associate { cat ->
            cat.key to (cat.score.toDouble() * cat.baseWeight / activeWeightSum)
        }
        val totalScore = exactPoints.values.sum().roundToInt().coerceIn(0, 100)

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
            scheduledHabitsCount = habitSummary.scheduledCount,
            completedHabitsCount = habitSummary.completedCount,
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

    /**
     * Evaluates a single calendar [date] consistently with [HabitScheduleEngine.habitsForDate].
     * Future dates return ratePercent = null and 0 completed so upcoming dates never appear failed.
     */
    fun summarizeDay(
        habits: List<HabitEntity>,
        logsForDate: Map<Long, HabitLogEntity>,
        date: LocalDate,
        today: LocalDate = LocalDate.now(),
        includePendingAsScheduled: Boolean = true
    ): CompletionSummary {
        val dayHabits = HabitScheduleEngine.habitsForDate(habits, logsForDate, date)
        if (dayHabits.isEmpty()) {
            return CompletionSummary(0, 0, 0, 0.0, null, 0f)
        }
        if (date.isAfter(today)) {
            return CompletionSummary(
                completedCount = 0,
                scheduledCount = dayHabits.size,
                skippedCount = 0,
                earnedPoints = 0.0,
                ratePercent = null,
                fraction = 0f
            )
        }
        var scheduled = 0
        var completed = 0
        var skipped = 0
        var earnedPoints = 0.0
        dayHabits.forEach { habit ->
            val log = logsForDate[habit.id]
            when (HabitScheduleEngine.resolveDayState(habit, date, log, today)) {
                HabitDayState.COMPLETED -> {
                    scheduled++
                    completed++
                    earnedPoints += 1.0
                }
                HabitDayState.PARTIALLY_COMPLETED -> {
                    scheduled++
                    earnedPoints += HabitScheduleEngine.progressFraction(habit, log)
                        .toDouble().coerceIn(0.1, 0.99)
                }
                HabitDayState.MISSED -> scheduled++
                HabitDayState.PENDING -> if (includePendingAsScheduled) scheduled++
                HabitDayState.INTENTIONALLY_SKIPPED -> skipped++
                HabitDayState.NOT_SCHEDULED -> Unit
            }
        }
        val ratePercent = if (scheduled == 0) {
            null
        } else {
            ((earnedPoints * 100.0) / scheduled).roundToInt().coerceIn(0, 100)
        }
        val fraction = if (scheduled == 0) 0f else (earnedPoints / scheduled).toFloat().coerceIn(0f, 1f)
        return CompletionSummary(
            completedCount = completed,
            scheduledCount = scheduled,
            skippedCount = skipped,
            earnedPoints = earnedPoints,
            ratePercent = ratePercent,
            fraction = fraction
        )
    }

    /**
     * Authoritative Focus Timer summary. Counts only recorded Focus Timer work sessions
     * (never manual duration habits, break phases, or untapped presets).
     */
    fun summarizeFocus(
        focusSessions: List<FocusSessionEntity>,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null
    ): FocusSummary {
        val workSessions = focusSessions.filter { session ->
            if (session.phase != FocusSessionPhase.WORK) return@filter false
            if (startDate == null && endDate == null) return@filter true
            val d = runCatching { LocalDate.parse(session.dateIso) }.getOrNull() ?: return@filter false
            val afterStart = startDate == null || !d.isBefore(startDate)
            val beforeEnd = endDate == null || !d.isAfter(endDate)
            afterStart && beforeEnd
        }
        val totalSeconds = workSessions.sumOf { it.elapsedSeconds.coerceAtLeast(0) }
        val completedSessions = workSessions.count { it.completed }
        return FocusSummary(
            totalSessions = workSessions.size,
            completedSessions = completedSessions,
            totalMinutes = totalSeconds / 60,
            totalSeconds = totalSeconds
        )
    }

    /**
     * Evidence-based peak execution window. Requires at least [minEvidenceCount] real completed
     * timed events (completed focus work sessions or completed timed habits) before returning a
     * recommendation. Returns null when evidence is insufficient rather than guessing "Mornings".
     */
    fun computeBestTimeWindow(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        focusSessions: List<FocusSessionEntity>,
        minEvidenceCount: Int = 3,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String? {
        val habitById = habits.associateBy { it.id }
        val evidenceMinutes = mutableListOf<Int>()

        focusSessions
            .asSequence()
            .filter { it.phase == FocusSessionPhase.WORK && (it.completed || it.elapsedSeconds >= 60) && it.startedAtMillis > 0L }
            .forEach { session ->
                val zdt = Instant.ofEpochMilli(session.startedAtMillis).atZone(zoneId)
                evidenceMinutes += zdt.hour * 60 + zdt.minute
            }

        logs
            .asSequence()
            .filter { it.state == HabitDayState.COMPLETED }
            .forEach { log ->
                val habit = habitById[log.habitId] ?: return@forEach
                val scheduledMin = habit.reminderTimeMinutes ?: habit.startTimeMinutes
                if (scheduledMin != null) {
                    evidenceMinutes += scheduledMin
                }
            }

        if (evidenceMinutes.size < minEvidenceCount) return null
        val avg = evidenceMinutes.average()
        return when {
            avg < 12 * 60 -> "Mornings"
            avg < 17 * 60 -> "Afternoons"
            else -> "Evenings"
        }
    }
}

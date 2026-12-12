package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate
import kotlin.math.roundToInt

data class CompletionSummary(
    val completedCount: Int,
    val scheduledCount: Int,
    val skippedCount: Int,
    val earnedPoints: Double,
    val ratePercent: Int?,
    val fraction: Float
)

data class HeatmapDayCell(
    val date: LocalDate,
    val completedCount: Int,
    val scheduledCount: Int,
    val intensity: Float // 0f..1f
)

data class PeriodComparison(
    val currentPeriodPercent: Int,
    val previousPeriodPercent: Int,
    val deltaPercent: Int,
    val focusMinutesCurrent: Int,
    val focusMinutesPrevious: Int
)

object AnalyticsCalculator {

    fun completionSummaryForRange(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): CompletionSummary {
        if (habits.isEmpty() || startDate.isAfter(endDate)) {
            return CompletionSummary(0, 0, 0, 0.0, null, 0f)
        }
        val logsByKey = logs.associateBy { it.habitId to it.dateIso }
        var scheduled = 0
        var completed = 0
        var skipped = 0
        var completedPoints = 0.0
        var d = startDate
        while (!d.isAfter(endDate) && !d.isAfter(today)) {
            val iso = d.toString()
            habits.forEach { habit ->
                val log = logsByKey[habit.id to iso]
                if (!habit.isArchived || log != null) {
                    val state = HabitScheduleEngine.resolveDayState(habit, d, log, today)
                    when (state) {
                        HabitDayState.COMPLETED -> {
                            scheduled++
                            completed++
                            completedPoints += 1.0
                        }
                        HabitDayState.PARTIALLY_COMPLETED -> {
                            scheduled++
                            completedPoints += HabitScheduleEngine.progressFraction(habit, log).toDouble().coerceIn(0.1, 0.99)
                        }
                        HabitDayState.MISSED,
                        HabitDayState.PENDING -> scheduled++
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
            ((completedPoints * 100.0) / scheduled).roundToInt().coerceIn(0, 100)
        }
        val fraction = if (scheduled == 0) 0f else (completedPoints / scheduled).toFloat().coerceIn(0f, 1f)
        return CompletionSummary(
            completedCount = completed,
            scheduledCount = scheduled,
            skippedCount = skipped,
            earnedPoints = completedPoints,
            ratePercent = ratePercent,
            fraction = fraction
        )
    }

    fun completionRateForRange(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): Int? = completionSummaryForRange(habits, logs, startDate, endDate, today).ratePercent

    fun buildAnnualHeatmap(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        endDate: LocalDate = LocalDate.now(),
        daysBack: Int = 364
    ): List<HeatmapDayCell> {
        val startDate = endDate.minusDays(daysBack.toLong())
        val logsByDate = logs.groupBy { it.dateIso }
        val result = ArrayList<HeatmapDayCell>(daysBack + 1)
        var d = startDate
        while (!d.isAfter(endDate)) {
            val iso = d.toString()
            val dayLogs = logsByDate[iso].orEmpty().associateBy { it.habitId }
            var completed = 0
            var progressPoints = 0f
            var scheduled = 0
            habits.forEach { habit ->
                val log = dayLogs[habit.id]
                if (!habit.isArchived || log != null) {
                    val state = HabitScheduleEngine.resolveDayState(habit, d, log, endDate)
                    when (state) {
                        HabitDayState.COMPLETED -> {
                            scheduled++
                            completed++
                            progressPoints += 1f
                        }
                        HabitDayState.PARTIALLY_COMPLETED -> {
                            scheduled++
                            progressPoints += HabitScheduleEngine.progressFraction(habit, log).coerceIn(0.1f, 0.99f)
                        }
                        HabitDayState.MISSED,
                        HabitDayState.PENDING -> scheduled++
                        HabitDayState.INTENTIONALLY_SKIPPED,
                        HabitDayState.NOT_SCHEDULED -> Unit
                    }
                }
            }
            val intensity = if (scheduled == 0) 0f else (progressPoints / scheduled).coerceIn(0f, 1f)
            result += HeatmapDayCell(d, completed, scheduled, intensity)
            d = d.plusDays(1)
        }
        return result
    }

    fun compareWeekly(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        focusSessions: List<FocusSessionEntity>,
        today: LocalDate = LocalDate.now()
    ): PeriodComparison {
        val curStart = today.minusDays(6)
        val prevEnd = curStart.minusDays(1)
        val prevStart = prevEnd.minusDays(6)

        val curPct = completionRateForRange(habits, logs, curStart, today, today) ?: 0
        val prevPct = completionRateForRange(habits, logs, prevStart, prevEnd, today) ?: 0

        val curFocus = focusSessions
            .filter {
                val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
                d != null && !d.isBefore(curStart) && !d.isAfter(today)
            }
            .sumOf { it.elapsedSeconds } / 60

        val prevFocus = focusSessions
            .filter {
                val d = runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
                d != null && !d.isBefore(prevStart) && !d.isAfter(prevEnd)
            }
            .sumOf { it.elapsedSeconds } / 60

        return PeriodComparison(
            currentPeriodPercent = curPct,
            previousPeriodPercent = prevPct,
            deltaPercent = curPct - prevPct,
            focusMinutesCurrent = curFocus,
            focusMinutesPrevious = prevFocus
        )
    }

    fun computeGoalProgress(
        goalWithMilestones: GoalWithMilestones,
        linkedTasks: List<TaskEntity>,
        linkedHabits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>
    ): Float? {
        val g = goalWithMilestones.goal
        if (g.isCompleted) return 1f

        val milestones = goalWithMilestones.milestones
        if (milestones.isNotEmpty()) {
            val done = milestones.count { it.isCompleted }
            return (done.toFloat() / milestones.size).coerceIn(0f, 1f)
        }

        val target = g.targetValue
        if (target != null && target > 0.0) {
            return (g.currentValue / target).toFloat().coerceIn(0f, 1f)
        }

        if (linkedTasks.isNotEmpty()) {
            val done = linkedTasks.count { it.isCompleted }
            return (done.toFloat() / linkedTasks.size).coerceIn(0f, 1f)
        }

        if (linkedHabits.isNotEmpty()) {
            val today = LocalDate.now()
            val pct = completionRateForRange(
                habits = linkedHabits,
                logs = habitLogs,
                startDate = today.minusDays(29),
                endDate = today,
                today = today
            ) ?: return null
            return (pct / 100f).coerceIn(0f, 1f)
        }

        return null // Do not fabricate progress when no milestones, numeric target, or linked items exist
    }

    fun routineCompletionToday(
        routine: RoutineWithHabits,
        logsToday: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): Pair<Int, Int> {
        val activeHabits = routine.habits.filter { !it.isArchived }
        val summary = completionSummaryForRange(activeHabits, logsToday, today, today, today)
        return summary.completedCount to summary.scheduledCount
    }
}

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
    val focusMinutesPrevious: Int,
    /**
     * Whether the current window actually had anything scheduled. A period with no scheduled habits
     * has no completion rate — reading it as "0%" invents a failure and makes the delta below look
     * like a real decline. P9: surface the absence instead of filling it in.
     */
    val currentPeriodHasData: Boolean = true,
    /** As [currentPeriodHasData], for the comparison window. */
    val previousPeriodHasData: Boolean = true
)

object AnalyticsCalculator {

    fun completionSummaryForRange(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): CompletionSummary = ExecutionStatsCalculator.summarizeRange(
        habits = habits,
        logs = logs,
        startDate = startDate,
        endDate = endDate,
        today = today,
        includePendingAsScheduled = true
    )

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
            val summary = summarizeDayForHeatmap(habits, logsByDate[d.toString()].orEmpty(), d, endDate)
            result += HeatmapDayCell(d, summary.completedCount, summary.scheduledCount, summary.fraction)
            d = d.plusDays(1)
        }
        return result
    }

    private fun summarizeDayForHeatmap(
        habits: List<HabitEntity>,
        dayLogs: List<HabitLogEntity>,
        date: LocalDate,
        today: LocalDate
    ): CompletionSummary = ExecutionStatsCalculator.summarizeRange(
        habits = habits,
        logs = dayLogs,
        startDate = date,
        endDate = date,
        today = today,
        includePendingAsScheduled = true
    )

    fun compareWeekly(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        focusSessions: List<FocusSessionEntity>,
        today: LocalDate = LocalDate.now()
    ): PeriodComparison {
        val curStart = today.minusDays(6)
        val prevEnd = curStart.minusDays(1)
        val prevStart = prevEnd.minusDays(6)

        val curRate = completionRateForRange(habits, logs, curStart, today, today)
        val prevRate = completionRateForRange(habits, logs, prevStart, prevEnd, today)
        // Never turn "nothing was scheduled" into "you scored 0%".
        val curPct = curRate ?: 0
        val prevPct = prevRate ?: 0

        val curFocus = ExecutionStatsCalculator.summarizeFocus(focusSessions, curStart, today).totalMinutes
        val prevFocus = ExecutionStatsCalculator.summarizeFocus(focusSessions, prevStart, prevEnd).totalMinutes

        return PeriodComparison(
            currentPeriodPercent = curPct,
            previousPeriodPercent = prevPct,
            deltaPercent = curPct - prevPct,
            focusMinutesCurrent = curFocus,
            focusMinutesPrevious = prevFocus,
            currentPeriodHasData = curRate != null,
            previousPeriodHasData = prevRate != null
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

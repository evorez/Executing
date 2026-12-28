package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class VsPastYouPeriod(val label: String) {
    /** Today against yesterday — the smallest honest comparison the owner asked for. */
    YESTERDAY("Yesterday"),
    ROLLING_7_DAYS("Last 7d"),
    ROLLING_30_DAYS("Last 30d"),
    WEEK_OVER_WEEK("This Week"),
    MONTH_OVER_MONTH("This Month")
}

enum class MetricDeltaDirection {
    UP,
    DOWN,
    FLAT,
    NO_BASELINE
}

data class VsPastYouMetric(
    val id: String,
    val label: String,
    val currentValue: Int?,
    val previousValue: Int?,
    val currentFormatted: String,
    val previousFormatted: String,
    val deltaLabel: String,
    val direction: MetricDeltaDirection
)

data class VsPastYouComparison(
    val period: VsPastYouPeriod,
    val currentRangeLabel: String,
    val previousRangeLabel: String,
    val hasSufficientData: Boolean,
    val insufficientMessage: String?,
    val metrics: List<VsPastYouMetric>
)

/**
 * Deterministic private historical comparison engine comparing the user's current period
 * against their own immediately preceding period.
 * Handles creation dates, rest days, archived/new habits, zero denominators, and insufficient history.
 */
object VsPastYouEngine {

    const val MIN_BASELINE_SCHEDULED_DAYS = 3

    fun compare(
        period: VsPastYouPeriod,
        allHabits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        focusSessions: List<FocusSessionEntity> = emptyList(),
        routines: List<RoutineWithHabits> = emptyList(),
        tasks: List<TaskEntity> = emptyList(),
        journalEntries: List<JournalEntryEntity> = emptyList(),
        trackerLogs: List<TrackerLogEntity> = emptyList(),
        weights: ExecutionScoreWeights = ExecutionScoreWeights(),
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
        today: LocalDate = LocalDate.now()
    ): VsPastYouComparison {
        val (curStart, curEnd, prevStart, prevEnd) = resolveWindows(period, firstDayOfWeek, today)

        val curSummary = ExecutionStatsCalculator.summarizeRange(
            habits = allHabits,
            logs = allLogs,
            startDate = curStart,
            endDate = curEnd,
            today = today,
            includePendingAsScheduled = true
        )
        val prevSummary = ExecutionStatsCalculator.summarizeRange(
            habits = allHabits,
            logs = allLogs,
            startDate = prevStart,
            endDate = prevEnd,
            today = today,
            includePendingAsScheduled = false
        )

        val curFocus = ExecutionStatsCalculator.summarizeFocus(focusSessions, curStart, curEnd).totalMinutes
        val prevFocus = ExecutionStatsCalculator.summarizeFocus(focusSessions, prevStart, prevEnd).totalMinutes

        val curActiveDays = countQualifyingActiveDays(allHabits, allLogs, curStart, curEnd, today)
        val prevActiveDays = countQualifyingActiveDays(allHabits, allLogs, prevStart, prevEnd, today)

        val curRoutineCompletions = countRoutineCompletions(routines, allLogs, curStart, curEnd, today)
        val prevRoutineCompletions = countRoutineCompletions(routines, allLogs, prevStart, prevEnd, today)

        val curBestStreak = bestStreakInWindow(allHabits, allLogs, curStart, curEnd, today)
        val prevBestStreak = bestStreakInWindow(allHabits, allLogs, prevStart, prevEnd, today)

        val curConsistency = computeHabitConsistencyPercent(allHabits, allLogs, curStart, curEnd, today)
        val prevConsistency = computeHabitConsistencyPercent(allHabits, allLogs, prevStart, prevEnd, today)

        val curJournalEntries = journalEntries.count { entry ->
            entry.dateIso >= curStart.toString() && entry.dateIso <= minOf(curEnd, today).toString()
        }
        val prevJournalEntries = journalEntries.count { entry ->
            entry.dateIso >= prevStart.toString() && entry.dateIso <= minOf(prevEnd, today).toString()
        }

        val curScheduledDays = countDaysWithScheduledWork(allHabits, allLogs, curStart, curEnd, today)
        val prevScheduledDays = countDaysWithScheduledWork(allHabits, allLogs, prevStart, prevEnd, today)
        // A single-day comparison cannot ask for three scheduled baseline days, so the day period has
        // its own floor: one scheduled day on each side is enough to say something true about yesterday.
        val isSingleDay = period == VsPastYouPeriod.YESTERDAY
        val requiredCurrentDays = if (isSingleDay) 1 else 2
        val requiredBaselineDays = if (isSingleDay) 1 else MIN_BASELINE_SCHEDULED_DAYS
        val hasSufficient = curScheduledDays >= requiredCurrentDays && prevScheduledDays >= requiredBaselineDays

        val insufficientMsg = if (!hasSufficient) {
            if (isSingleDay) {
                "Yesterday had nothing scheduled, so there is nothing to compare today against."
            } else {
                "Need at least $MIN_BASELINE_SCHEDULED_DAYS scheduled days in the previous window to compare fairly."
            }
        } else null

        val metrics = listOf(
            percentagePointMetric(
                id = "completion_rate",
                label = "Completion Rate",
                current = curSummary.ratePercent,
                previous = prevSummary.ratePercent,
                suffix = "%",
                ppUnit = "pp"
            ),
            percentagePointMetric(
                id = "consistency",
                label = "Habit Consistency",
                current = curConsistency,
                previous = prevConsistency,
                suffix = "%",
                ppUnit = "pp"
            ),
            relativeMetric(
                id = "completions",
                label = "Scheduled Completions",
                current = curSummary.completedCount,
                previous = prevSummary.completedCount,
                unit = ""
            ),
            relativeMetric(
                id = "focus_minutes",
                label = "Focus Minutes",
                current = curFocus,
                previous = prevFocus,
                unit = "m"
            ),
            relativeMetric(
                id = "active_days",
                label = "Active Days",
                current = curActiveDays,
                previous = prevActiveDays,
                unit = "d"
            ),
            relativeMetric(
                id = "routines",
                label = "Routine Stacks",
                current = curRoutineCompletions,
                previous = prevRoutineCompletions,
                unit = ""
            ),
            relativeMetric(
                id = "best_streak",
                label = "Best Streak",
                current = curBestStreak,
                previous = prevBestStreak,
                unit = "d"
            ),
            relativeMetric(
                id = "journal_entries",
                label = "Journal Entries",
                current = curJournalEntries,
                previous = prevJournalEntries,
                unit = ""
            )
        )

        return VsPastYouComparison(
            period = period,
            currentRangeLabel = "$curStart – $curEnd",
            previousRangeLabel = "$prevStart – $prevEnd",
            hasSufficientData = hasSufficient,
            insufficientMessage = insufficientMsg,
            metrics = metrics
        )
    }

    private data class Windows(
        val curStart: LocalDate,
        val curEnd: LocalDate,
        val prevStart: LocalDate,
        val prevEnd: LocalDate
    )

    private fun resolveWindows(
        period: VsPastYouPeriod,
        firstDayOfWeek: DayOfWeek,
        today: LocalDate
    ): Windows {
        return when (period) {
            VsPastYouPeriod.YESTERDAY -> Windows(
                curStart = today,
                curEnd = today,
                prevStart = today.minusDays(1),
                prevEnd = today.minusDays(1)
            )
            VsPastYouPeriod.ROLLING_7_DAYS -> Windows(
                curStart = today.minusDays(6),
                curEnd = today,
                prevStart = today.minusDays(13),
                prevEnd = today.minusDays(7)
            )
            VsPastYouPeriod.ROLLING_30_DAYS -> Windows(
                curStart = today.minusDays(29),
                curEnd = today,
                prevStart = today.minusDays(59),
                prevEnd = today.minusDays(30)
            )
            VsPastYouPeriod.WEEK_OVER_WEEK -> {
                val curStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                val elapsedDays = ChronoUnit.DAYS.between(curStart, today).coerceAtLeast(0)
                val prevStart = curStart.minusWeeks(1)
                Windows(
                    curStart = curStart,
                    curEnd = today,
                    prevStart = prevStart,
                    prevEnd = prevStart.plusDays(elapsedDays)
                )
            }
            VsPastYouPeriod.MONTH_OVER_MONTH -> {
                val curStart = today.withDayOfMonth(1)
                val prevStart = curStart.minusMonths(1)
                val elapsedDays = ChronoUnit.DAYS.between(curStart, today).coerceAtLeast(0)
                val prevMaxEnd = prevStart.withDayOfMonth(prevStart.lengthOfMonth())
                val prevEnd = minOf(prevStart.plusDays(elapsedDays), prevMaxEnd)
                Windows(
                    curStart = curStart,
                    curEnd = today,
                    prevStart = prevStart,
                    prevEnd = prevEnd
                )
            }
        }
    }

    private fun percentagePointMetric(
        id: String,
        label: String,
        current: Int?,
        previous: Int?,
        suffix: String,
        ppUnit: String
    ): VsPastYouMetric {
        val curFmt = current?.let { "$it$suffix" } ?: "—"
        val prevFmt = previous?.let { "$it$suffix" } ?: "—"
        if (current == null || previous == null) {
            return VsPastYouMetric(
                id = id,
                label = label,
                currentValue = current,
                previousValue = previous,
                currentFormatted = curFmt,
                previousFormatted = prevFmt,
                deltaLabel = "No baseline",
                direction = MetricDeltaDirection.NO_BASELINE
            )
        }
        val diff = current - previous
        val dir = when {
            diff > 0 -> MetricDeltaDirection.UP
            diff < 0 -> MetricDeltaDirection.DOWN
            else -> MetricDeltaDirection.FLAT
        }
        val sign = if (diff > 0) "+" else ""
        return VsPastYouMetric(
            id = id,
            label = label,
            currentValue = current,
            previousValue = previous,
            currentFormatted = curFmt,
            previousFormatted = prevFmt,
            deltaLabel = "$sign$diff $ppUnit",
            direction = dir
        )
    }

    private fun relativeMetric(
        id: String,
        label: String,
        current: Int,
        previous: Int,
        unit: String
    ): VsPastYouMetric {
        val curFmt = "$current$unit"
        val prevFmt = "$previous$unit"
        if (previous <= 0) {
            return VsPastYouMetric(
                id = id,
                label = label,
                currentValue = current,
                previousValue = previous,
                currentFormatted = curFmt,
                previousFormatted = prevFmt,
                deltaLabel = if (current > 0) "+$current$unit new" else "No baseline",
                direction = MetricDeltaDirection.NO_BASELINE
            )
        }
        val pct = (((current - previous) * 100.0) / previous).roundToInt()
        val dir = when {
            pct > 0 -> MetricDeltaDirection.UP
            pct < 0 -> MetricDeltaDirection.DOWN
            else -> MetricDeltaDirection.FLAT
        }
        val sign = if (pct > 0) "+" else ""
        return VsPastYouMetric(
            id = id,
            label = label,
            currentValue = current,
            previousValue = previous,
            currentFormatted = curFmt,
            previousFormatted = prevFmt,
            deltaLabel = "$sign$pct%",
            direction = dir
        )
    }

    private fun countQualifyingActiveDays(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate
    ): Int {
        val effectiveEnd = minOf(endDate, today)
        if (startDate.isAfter(effectiveEnd)) return 0
        val logsByDate = logs.groupBy { it.dateIso }
        var active = 0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val dayLogs = logsByDate[d.toString()].orEmpty()
            val hasCompletion = dayLogs.any { it.state == HabitDayState.COMPLETED }
            if (hasCompletion) {
                active++
            } else {
                val summary = ExecutionStatsCalculator.summarizeDay(
                    habits = habits,
                    logsForDate = dayLogs.associateBy { it.habitId },
                    date = d,
                    today = today
                )
                if (summary.completedCount > 0) active++
            }
            d = d.plusDays(1)
        }
        return active
    }

    private fun countDaysWithScheduledWork(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate
    ): Int {
        val effectiveEnd = minOf(endDate, today)
        if (startDate.isAfter(effectiveEnd)) return 0
        val logsByDate = logs.groupBy { it.dateIso }
        var days = 0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val summary = ExecutionStatsCalculator.summarizeDay(
                habits = habits,
                logsForDate = logsByDate[d.toString()].orEmpty().associateBy { it.habitId },
                date = d,
                today = today
            )
            if (summary.scheduledCount > 0) days++
            d = d.plusDays(1)
        }
        return days
    }

    private fun countRoutineCompletions(
        routines: List<RoutineWithHabits>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate
    ): Int {
        if (routines.isEmpty()) return 0
        val effectiveEnd = minOf(endDate, today)
        if (startDate.isAfter(effectiveEnd)) return 0
        val logsByDate = logs.groupBy { it.dateIso }
        var total = 0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val dayLogs = logsByDate[d.toString()].orEmpty()
            routines.forEach { routine ->
                val (done, scheduled) = AnalyticsCalculator.routineCompletionToday(routine, dayLogs, d)
                if (scheduled > 0 && done >= scheduled) total++
            }
            d = d.plusDays(1)
        }
        return total
    }

    private fun bestStreakInWindow(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate
    ): Int {
        val effectiveEnd = minOf(endDate, today)
        if (startDate.isAfter(effectiveEnd)) return 0
        val logsByDate = logs.groupBy { it.dateIso }
        var best = 0
        var current = 0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val dayLogs = logsByDate[d.toString()].orEmpty()
            val summary = ExecutionStatsCalculator.summarizeDay(
                habits = habits,
                logsForDate = dayLogs.associateBy { it.habitId },
                date = d,
                today = today
            )
            val hasCompletion = dayLogs.any { it.state == HabitDayState.COMPLETED }
            when {
                hasCompletion || summary.completedCount > 0 -> {
                    current++
                    if (current > best) best = current
                }
                summary.scheduledCount == 0 || summary.skippedCount > 0 -> Unit
                else -> current = 0
            }
            d = d.plusDays(1)
        }
        return best
    }

    /**
     * Habit Consistency = % of scheduled days in [startDate, min(endDate, today)] where the user
     * hit >= 50% daily habit adherence (distinct from raw Completion Rate and any-rep Active Days).
     */
    private fun computeHabitConsistencyPercent(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate
    ): Int? {
        val effectiveEnd = minOf(endDate, today)
        if (startDate.isAfter(effectiveEnd)) return null
        val logsByDate = logs.groupBy { it.dateIso }
        var scheduledDays = 0
        var consistentDays = 0
        var d = startDate
        while (!d.isAfter(effectiveEnd)) {
            val summary = ExecutionStatsCalculator.summarizeDay(
                habits = habits,
                logsForDate = logsByDate[d.toString()].orEmpty().associateBy { it.habitId },
                date = d,
                today = today
            )
            if (summary.scheduledCount > 0) {
                scheduledDays++
                if ((summary.earnedPoints / summary.scheduledCount.toDouble()) >= 0.5) {
                    consistentDays++
                }
            }
            d = d.plusDays(1)
        }
        return if (scheduledDays == 0) null else ((consistentDays * 100.0) / scheduledDays).roundToInt()
    }
}

package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class RiskTier(val label: String) {
    STABLE("Stable"),
    WATCH("Watch"),
    AT_RISK("At Risk")
}

data class HabitRiskAssessment(
    val habit: HabitEntity,
    val score: Int,
    val tier: RiskTier,
    val primaryReason: String,
    val factorReasons: List<String>,
    val dismissKey: String
)

/**
 * Deterministic, documented, explainable At-Risk Habit Predictor.
 *
 * Scoring factors (0–100):
 *  - Recent 7d completion drop vs prior 21d baseline: up to +38
 *  - Consecutive scheduled misses immediately before today: up to +32
 *  - Scheduled reminder/start window already passed today (or imminent within 2h): +18 / +8
 *  - Active streak >= 3 currently unprotected today: +12
 *
 * Exclusions:
 *  - Archived or paused habits
 *  - Habits not scheduled today (respects rest days / frequency rules)
 *  - Habits already COMPLETED or INTENTIONALLY_SKIPPED today
 *  - Habits with fewer than MIN_HISTORY_SCHEDULED_DAYS (5) scheduled days
 *  - Habits snoozed/dismissed for today via [dismissedRiskHabitKeys]
 */
object AtRiskHabitEngine {

    const val MIN_HISTORY_SCHEDULED_DAYS = 5

    fun dismissKey(habitId: Long, todayIso: String): String = "${habitId}_$todayIso"

    fun evaluate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now(),
        nowMinutesOfDay: Int = 12 * 60,
        dismissedRiskHabitKeys: Set<String> = emptySet()
    ): List<HabitRiskAssessment> {
        val todayIso = today.toString()
        val logsByHabit = logs.groupBy { it.habitId }

        return habits.mapNotNull { habit ->
            if (habit.isArchived) return@mapNotNull null
            val key = dismissKey(habit.id, todayIso)
            if (key in dismissedRiskHabitKeys) return@mapNotNull null

            val habitLogs = logsByHabit[habit.id].orEmpty()
            val todayLog = habitLogs.firstOrNull { it.dateIso == todayIso }
            val todayState = HabitScheduleEngine.resolveDayState(habit, today, todayLog, today)
            if (todayState == HabitDayState.NOT_SCHEDULED ||
                todayState == HabitDayState.COMPLETED ||
                todayState == HabitDayState.INTENTIONALLY_SKIPPED
            ) {
                return@mapNotNull null
            }

            // Do not flag flexible-quota habits once their current week/month target is already met.
            if (isFlexibleQuotaAlreadyMet(habit, habitLogs, today)) {
                return@mapNotNull null
            }

            val historyCount = ExecutionStatsCalculator.habitHistoryDaysCount(habit, habitLogs, today)
            if (historyCount < MIN_HISTORY_SCHEDULED_DAYS) return@mapNotNull null

            assessHabit(
                habit = habit,
                habitLogs = habitLogs,
                today = today,
                nowMinutesOfDay = nowMinutesOfDay,
                dismissKey = key
            )
        }.sortedByDescending { it.score }
    }

    private fun assessHabit(
        habit: HabitEntity,
        habitLogs: List<HabitLogEntity>,
        today: LocalDate,
        nowMinutesOfDay: Int,
        dismissKey: String
    ): HabitRiskAssessment {
        val recent7 = ExecutionStatsCalculator.summarizeRange(
            habits = listOf(habit),
            logs = habitLogs,
            startDate = today.minusDays(7),
            endDate = today.minusDays(1),
            today = today,
            includePendingAsScheduled = false
        )
        val baseline21 = ExecutionStatsCalculator.summarizeRange(
            habits = listOf(habit),
            logs = habitLogs,
            startDate = today.minusDays(28),
            endDate = today.minusDays(8),
            today = today,
            includePendingAsScheduled = false
        )

        var score = 0
        val reasons = mutableListOf<String>()

        // 1. Recent drop vs baseline (or sustained low rate)
        val r7 = recent7.ratePercent
        val b21 = baseline21.ratePercent
        if (r7 != null && b21 != null && b21 - r7 >= 15) {
            val dropPts = (((b21 - r7) / 60.0) * 38.0).roundToInt().coerceIn(10, 38)
            score += dropPts
            reasons += "Down from $b21% baseline to $r7% this week"
        } else if (r7 != null && r7 < 50) {
            val lowPts = (((50 - r7) / 50.0) * 28.0).roundToInt().coerceIn(8, 28)
            score += lowPts
            reasons += "$r7% completion over the last 7 days"
        }

        // 2. Consecutive recent scheduled misses before today (skip for flexible weekly/monthly quota habits)
        val logsByDate = habitLogs.associateBy { it.dateIso }
        var consecutiveMisses = 0
        if (habit.scheduleType != ScheduleType.WEEKLY_FREQUENCY &&
            habit.scheduleType != ScheduleType.MONTHLY_FREQUENCY
        ) {
            for (offset in 1..14) {
                val d = today.minusDays(offset.toLong())
                val state = HabitScheduleEngine.resolveDayState(habit, d, logsByDate[d.toString()], today)
                when (state) {
                    HabitDayState.MISSED -> consecutiveMisses++
                    HabitDayState.NOT_SCHEDULED, HabitDayState.INTENTIONALLY_SKIPPED -> continue
                    else -> break
                }
            }
        }
        if (consecutiveMisses > 0) {
            val missPts = (consecutiveMisses * 14).coerceAtMost(32)
            score += missPts
            reasons += if (consecutiveMisses == 1) "Missed your last scheduled day" else "Missed $consecutiveMisses scheduled days in a row"
        }

        // 3. Scheduled time pressure today
        val scheduledMin = habit.reminderTimeMinutes ?: habit.startTimeMinutes
        if (scheduledMin != null) {
            val minutesPast = nowMinutesOfDay - scheduledMin
            if (minutesPast >= 15) {
                score += 18
                reasons += "Past scheduled time (${formatTime12Hour(scheduledMin)})"
            } else if (minutesPast in -120..14) {
                score += 8
                reasons += "Scheduled window approaching (${formatTime12Hour(scheduledMin)})"
            }
        }

        // 4. Active streak fragility
        val stats = ExecutionStatsCalculator.computeHabitStats(habit, habitLogs, today)
        if (stats.currentStreak >= 3) {
            score += 12
            reasons += "${stats.currentStreak}-day streak open today"
        }

        val clampedScore = score.coerceIn(0, 100)
        val tier = when {
            clampedScore >= 65 -> RiskTier.AT_RISK
            clampedScore >= 40 -> RiskTier.WATCH
            else -> RiskTier.STABLE
        }
        val primary = reasons.firstOrNull() ?: "Consistent with your usual cadence"
        return HabitRiskAssessment(
            habit = habit,
            score = clampedScore,
            tier = tier,
            primaryReason = primary,
            factorReasons = reasons,
            dismissKey = dismissKey
        )
    }

    private fun isFlexibleQuotaAlreadyMet(
        habit: HabitEntity,
        habitLogs: List<HabitLogEntity>,
        today: LocalDate
    ): Boolean {
        return when (habit.scheduleType) {
            ScheduleType.WEEKLY_FREQUENCY -> {
                val target = habit.frequencyTarget.coerceAtLeast(1)
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val weekStartIso = weekStart.toString()
                val todayIso = today.toString()
                val done = habitLogs.count {
                    it.state == HabitDayState.COMPLETED && it.dateIso >= weekStartIso && it.dateIso <= todayIso
                }
                done >= target
            }
            ScheduleType.MONTHLY_FREQUENCY -> {
                val target = habit.frequencyTarget.coerceAtLeast(1)
                val monthStartIso = today.withDayOfMonth(1).toString()
                val todayIso = today.toString()
                val done = habitLogs.count {
                    it.state == HabitDayState.COMPLETED && it.dateIso >= monthStartIso && it.dateIso <= todayIso
                }
                done >= target
            }
            else -> false
        }
    }
}

package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.LocalDate

data class HabitStatsSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRatePercent: Int,
    val totalCompleted: Int,
    val totalScheduled: Int
)

/**
 * Authoritative account-level execution streak state.
 *
 * Distinctions preserved by design:
 * - [totalQualifyingDays], [lastQualifyingDateIso], and [currentUninterruptedStreak]
 *   reflect genuine completed execution days ONLY.
 * - [rescuedDateIsos] / [rescuedDaysCount] track future Streak Rescue days separately;
 *   a rescued day can preserve [currentExecutionStreak] across a missed day without
 *   inflating total qualifying days, uninterrupted genuine streaks, or competitive scores.
 */
data class ExecutionStreakSummary(
    val currentExecutionStreak: Int = 0,
    val longestExecutionStreak: Int = 0,
    val totalQualifyingDays: Int = 0,
    val lastQualifyingDateIso: String? = null,
    val currentUninterruptedStreak: Int = 0,
    val rescuedDaysCount: Int = 0,
    val rescuedDateIsos: Set<String> = emptySet(),
    val isClockRollbackDetected: Boolean = false
)

/**
 * Disabled extension point for a future rewarded-ad Streak Rescue feature.
 * No ads or active rescue flows are enabled in Phase 01.
 */
interface StreakRescuePolicy {
    val isEnabled: Boolean

    fun canRescueDate(
        date: LocalDate,
        today: LocalDate,
        rescuedDates: Set<LocalDate>,
        genuineQualifyingDates: Set<LocalDate>
    ): Boolean
}

object DisabledStreakRescuePolicy : StreakRescuePolicy {
    override val isEnabled: Boolean = false

    override fun canRescueDate(
        date: LocalDate,
        today: LocalDate,
        rescuedDates: Set<LocalDate>,
        genuineQualifyingDates: Set<LocalDate>
    ): Boolean = false
}

sealed interface StreakRescueAttemptResult {
    data object FeatureDisabled : StreakRescueAttemptResult
    data object NotEligible : StreakRescueAttemptResult
    data class Rescued(val updatedRescuedDateIsos: Set<String>) : StreakRescueAttemptResult
}

object StreakCalculator {

    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = SystemExecutingClock.today(),
        rescuedDateIsos: Set<String> = emptySet()
    ): HabitStatsSummary = ExecutionStatsCalculator.computeHabitStats(habit, logs, today, rescuedDateIsos)

    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate,
        settings: AppSettings
    ): HabitStatsSummary {
        val habitRescued = if (!habit.streakProtectionEnabled) {
            emptySet()
        } else {
            StreakFreezeEngine.protectedDatesForHabit(
                habitId = habit.id,
                history = StreakFreezeEngine.decodeHistory(settings.streakProtectionHistoryJson),
                fallbackProtectedIsos = settings.streakRescuedDateIsos
            )
        }
        return ExecutionStatsCalculator.computeHabitStats(habit, logs, today, habitRescued)
    }

    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        clock: ExecutingClock,
        rescuedDateIsos: Set<String> = emptySet()
    ): HabitStatsSummary = calculate(habit, logs, clock.today(), rescuedDateIsos)

    /**
     * Centralized global execution streak calculation across all habits and standalone tasks.
     *
     * Rules enforced:
     * - Progression depends strictly on actual completed habits/tasks (never app launches).
     * - Maximum 1 qualifying streak day per calendar day regardless of how many items completed.
     * - Scheduled rest days / intentional skips bridge active streaks without inflating counts.
     * - Rescued days (when future extension point is enabled) preserve [currentExecutionStreak]
     *   without incrementing [totalQualifyingDays] or [currentUninterruptedStreak].
     */
    fun calculateExecutionStreak(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        rescuedDateIsos: Set<String> = emptySet(),
        today: LocalDate = SystemExecutingClock.today(),
        highestObservedDate: LocalDate? = null,
        rescuePolicy: StreakRescuePolicy = DisabledStreakRescuePolicy
    ): ExecutionStreakSummary {
        val clockRollback = HabitScheduleEngine.isClockRollbackDetected(today, highestObservedDate)

        val genuineDates = linkedSetOf<LocalDate>()
        logs.forEach { log ->
            if (log.state == HabitDayState.COMPLETED) {
                parseValidPastOrTodayDate(log.dateIso, today)?.let { genuineDates.add(it) }
            }
        }
        tasks.forEach { task ->
            if (task.isCompleted) {
                parseValidPastOrTodayDate(task.dateIso, today)?.let { genuineDates.add(it) }
            }
        }

        // Genuine completion always supersedes a rescued marker on the same date.
        val effectiveRescuedDates = if (rescuedDateIsos.isEmpty()) {
            emptySet()
        } else {
            rescuedDateIsos.asSequence()
                .mapNotNull { parseValidPastOrTodayDate(it, today) }
                .filter { it !in genuineDates }
                .toCollection(linkedSetOf())
        }

        val lastQualifyingDate = genuineDates.maxOrNull()
        val totalQualifyingDays = genuineDates.size

        if (genuineDates.isEmpty() && effectiveRescuedDates.isEmpty()) {
            return ExecutionStreakSummary(
                currentExecutionStreak = 0,
                longestExecutionStreak = 0,
                totalQualifyingDays = 0,
                lastQualifyingDateIso = null,
                currentUninterruptedStreak = 0,
                rescuedDaysCount = 0,
                rescuedDateIsos = emptySet(),
                isClockRollbackDetected = clockRollback
            )
        }

        val logsByHabitAndDate = logs.associateBy { it.habitId to it.dateIso }
        val tasksByDate = tasks.groupBy { it.dateIso }
        val bridgeEligibleHabits = habits.filter { !it.isArchived && it.scheduleType != ScheduleType.ONCE }
        val habitStartDates = bridgeEligibleHabits.associate {
            it.id to (parseDateOrNull(it.startDateIso) ?: today)
        }
        val habitEndDates = bridgeEligibleHabits.associate {
            it.id to it.endDateIso?.let(::parseDateOrNull)
        }

        fun isRestOrSkipBridgeDay(date: LocalDate): Boolean {
            if (date in genuineDates) return false
            val iso = date.toString()
            val dayTasks = tasksByDate[iso].orEmpty()
            if (dayTasks.any { !it.isCompleted }) return false

            var activeCount = 0
            for (habit in bridgeEligibleHabits) {
                val start = habitStartDates[habit.id] ?: continue
                if (date.isBefore(start)) continue
                val end = habitEndDates[habit.id]
                if (end != null && date.isAfter(end)) continue
                activeCount++
                val state = HabitScheduleEngine.resolveDayState(
                    habit = habit,
                    date = date,
                    log = logsByHabitAndDate[habit.id to iso],
                    today = today
                )
                if (state != HabitDayState.INTENTIONALLY_SKIPPED && state != HabitDayState.NOT_SCHEDULED) {
                    return false
                }
            }
            return activeCount > 0
        }

        val earliestDate = minOf(
            genuineDates.minOrNull() ?: today,
            effectiveRescuedDates.minOrNull() ?: today
        )

        // 1. Longest execution streak across full history [earliestDate .. today].
        var longestExecutionStreak = 0
        var runningExecution = 0
        var cursor = earliestDate
        while (!cursor.isAfter(today)) {
            when {
                cursor in genuineDates -> {
                    runningExecution++
                    if (runningExecution > longestExecutionStreak) {
                        longestExecutionStreak = runningExecution
                    }
                }
                cursor in effectiveRescuedDates -> {
                    // Preserves active streak across a rescued missed day without adding +1.
                }
                isRestOrSkipBridgeDay(cursor) -> {
                    // Scheduled rest days / intentional skips preserve streak without adding +1.
                }
                cursor == today -> {
                    // Pending today does not prematurely reset yesterday's streak.
                }
                else -> {
                    runningExecution = 0
                }
            }
            cursor = cursor.plusDays(1)
        }

        // 2. Current execution streak (walking backward from today; rescued & rest days bridge).
        var currentExecutionStreak = 0
        var back = today
        if (back !in genuineDates && (back in effectiveRescuedDates || isRestOrSkipBridgeDay(back) || isPendingDay(back, today))) {
            back = back.minusDays(1)
        }
        while (!back.isBefore(earliestDate)) {
            when {
                back in genuineDates -> currentExecutionStreak++
                back in effectiveRescuedDates -> { /* preserves streak without adding +1 */ }
                isRestOrSkipBridgeDay(back) -> { /* preserves streak without adding +1 */ }
                else -> break
            }
            back = back.minusDays(1)
        }

        // 3. Current uninterrupted qualifying streak (GENUINE completions only; rescued days stop it).
        var currentUninterruptedStreak = 0
        var genuineBack = today
        if (genuineBack !in genuineDates && genuineBack !in effectiveRescuedDates) {
            if (isRestOrSkipBridgeDay(genuineBack) || isPendingDay(genuineBack, today)) {
                genuineBack = genuineBack.minusDays(1)
            }
        }
        while (!genuineBack.isBefore(earliestDate)) {
            when {
                genuineBack in genuineDates -> currentUninterruptedStreak++
                genuineBack in effectiveRescuedDates -> break // Rescued day breaks uninterrupted genuine run
                isRestOrSkipBridgeDay(genuineBack) -> { /* rest/skip preserves genuine run */ }
                else -> break
            }
            genuineBack = genuineBack.minusDays(1)
        }

        val serializedRescued = effectiveRescuedDates
            .asSequence()
            .map { it.toString() }
            .sorted()
            .toCollection(linkedSetOf())

        return ExecutionStreakSummary(
            currentExecutionStreak = currentExecutionStreak,
            longestExecutionStreak = maxOf(longestExecutionStreak, currentExecutionStreak),
            totalQualifyingDays = totalQualifyingDays,
            lastQualifyingDateIso = lastQualifyingDate?.toString(),
            currentUninterruptedStreak = currentUninterruptedStreak,
            rescuedDaysCount = serializedRescued.size,
            rescuedDateIsos = serializedRescued,
            isClockRollbackDetected = clockRollback
        )
    }

    fun calculateExecutionStreak(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity> = emptyList(),
        rescuedDateIsos: Set<String> = emptySet(),
        clock: ExecutingClock,
        highestObservedDate: LocalDate? = null,
        rescuePolicy: StreakRescuePolicy = DisabledStreakRescuePolicy
    ): ExecutionStreakSummary = calculateExecutionStreak(
        habits = habits,
        logs = logs,
        tasks = tasks,
        rescuedDateIsos = rescuedDateIsos,
        today = clock.today(),
        highestObservedDate = highestObservedDate,
        rescuePolicy = rescuePolicy
    )

    /**
     * Disabled extension point for future rewarded-ad Streak Rescue.
     */
    fun attemptStreakRescue(
        targetDate: LocalDate,
        currentRescuedDateIsos: Set<String>,
        genuineQualifyingDates: Set<LocalDate>,
        clock: ExecutingClock = SystemExecutingClock,
        policy: StreakRescuePolicy = DisabledStreakRescuePolicy
    ): StreakRescueAttemptResult {
        if (!policy.isEnabled) return StreakRescueAttemptResult.FeatureDisabled
        val existingRescued = currentRescuedDateIsos.mapNotNull(::parseDateOrNull).toSet()
        val today = clock.today()
        if (!policy.canRescueDate(targetDate, today, existingRescued, genuineQualifyingDates)) {
            return StreakRescueAttemptResult.NotEligible
        }
        val updated = (currentRescuedDateIsos + targetDate.toString()).toSortedSet()
        return StreakRescueAttemptResult.Rescued(updated)
    }

    private fun isPendingDay(date: LocalDate, today: LocalDate): Boolean = date == today

    private fun parseDateOrNull(dateIso: String): LocalDate? =
        runCatching { LocalDate.parse(dateIso) }.getOrNull()

    private fun parseValidPastOrTodayDate(dateIso: String, today: LocalDate): LocalDate? {
        val parsed = parseDateOrNull(dateIso) ?: return null
        return if (parsed.isAfter(today)) null else parsed
    }
}

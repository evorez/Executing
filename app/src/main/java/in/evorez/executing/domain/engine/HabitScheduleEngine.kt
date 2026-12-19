package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object HabitScheduleEngine {

    fun dayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun isDayInMask(mask: Int, dayOfWeek: DayOfWeek): Boolean = (mask and dayBit(dayOfWeek)) != 0

    fun maskFromDays(days: Set<DayOfWeek>): Int = days.fold(0) { acc, d -> acc or dayBit(d) }

    fun daysFromMask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filterTo(linkedSetOf()) { isDayInMask(mask, it) }

    fun isScheduledOn(habit: HabitEntity, date: LocalDate): Boolean {
        val start = runCatching { LocalDate.parse(habit.startDateIso) }.getOrNull() ?: date
        if (date.isBefore(start)) return false
        val end = habit.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (end != null && date.isAfter(end)) return false

        // Rest days override scheduling except explicit custom dates
        if (habit.scheduleType != ScheduleType.CUSTOM && isDayInMask(habit.restDaysMask, date.dayOfWeek)) {
            return false
        }

        return when (habit.scheduleType) {
            ScheduleType.ONCE -> date == start
            ScheduleType.HOURLY -> true
            ScheduleType.DAILY -> true
            ScheduleType.SELECTED_WEEKDAYS -> isDayInMask(habit.scheduleDaysMask, date.dayOfWeek)
            ScheduleType.WEEKLY_FREQUENCY -> true // Flexible within week unless rest day
            ScheduleType.MONTHLY_FREQUENCY -> true // Flexible within month unless rest day
            ScheduleType.YEARLY -> {
                date.month == start.month &&
                    date.dayOfMonth == minOf(start.dayOfMonth, date.lengthOfMonth())
            }
            ScheduleType.EVERY_N_DAYS -> {
                val interval = habit.intervalDays.coerceAtLeast(1)
                val diff = ChronoUnit.DAYS.between(start, date)
                diff >= 0 && (diff % interval == 0L)
            }
            ScheduleType.CUSTOM -> {
                val targetIso = date.toString()
                habit.customDatesCsv.split(",").any { it.trim() == targetIso }
            }
        }
    }

    fun resolveDayState(
        habit: HabitEntity,
        date: LocalDate,
        log: HabitLogEntity?,
        today: LocalDate = LocalDate.now()
    ): HabitDayState {
        val scheduled = isScheduledOn(habit, date)
        if (!scheduled) {
            return when (log?.state) {
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                else -> HabitDayState.NOT_SCHEDULED
            }
        }

        if (log != null) {
            return when (log.state) {
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.MISSED -> HabitDayState.MISSED
                HabitDayState.PENDING -> if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
                HabitDayState.NOT_SCHEDULED -> HabitDayState.NOT_SCHEDULED
            }
        }

        return if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
    }

    fun evaluateLogState(habit: HabitEntity, newValue: Double): HabitDayState {
        return when (habit.type) {
            HabitType.BOOLEAN -> if (newValue >= 1.0) HabitDayState.COMPLETED else HabitDayState.PENDING
            HabitType.AVOIDANCE -> if (newValue >= 1.0) HabitDayState.COMPLETED else HabitDayState.MISSED
            HabitType.NUMERICAL, HabitType.DURATION -> {
                val target = effectiveTargetValue(habit)
                when {
                    newValue + 1e-9 >= target -> HabitDayState.COMPLETED
                    newValue > 0.0 -> HabitDayState.PARTIALLY_COMPLETED
                    else -> HabitDayState.PENDING
                }
            }
        }
    }

    fun effectiveTargetValue(habit: HabitEntity): Double {
        return if (habit.type == HabitType.DURATION && habit.targetValue <= 1.0 && habit.durationMinutes > 1) {
            habit.durationMinutes.toDouble()
        } else if (habit.targetValue > 0.0 && habit.targetValue.isFinite()) {
            habit.targetValue
        } else {
            1.0
        }
    }

    fun isCompletionAllowedForDate(
        date: LocalDate,
        today: LocalDate = SystemExecutingClock.today()
    ): Boolean {
        return !date.isAfter(today) && !date.isBefore(today.minusDays(1))
    }

    fun isCompletionAllowedForDate(
        date: LocalDate,
        clock: ExecutingClock
    ): Boolean = isCompletionAllowedForDate(date, clock.today())

    fun isCompletionAllowedForDateIso(
        dateIso: String,
        today: LocalDate = SystemExecutingClock.today()
    ): Boolean {
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return false
        return isCompletionAllowedForDate(parsed, today)
    }

    fun isCompletionAllowedForDateIso(
        dateIso: String,
        clock: ExecutingClock
    ): Boolean = isCompletionAllowedForDateIso(dateIso, clock.today())

    enum class CompletionDateBlockReason {
        ALLOWED,
        INVALID_DATE_FORMAT,
        FUTURE_DATE,
        BEFORE_YESTERDAY,
        CLOCK_ROLLBACK_DETECTED
    }

    data class CompletionEligibility(
        val allowed: Boolean,
        val reason: CompletionDateBlockReason
    )

    /**
     * Best-effort offline check for backward clock manipulation (> 1 calendar day behind
     * the highest previously observed local date, tolerating normal westward timezone shifts).
     * Local clock validation is never tamper-proof offline without server verification.
     */
    fun isClockRollbackDetected(
        today: LocalDate,
        highestObservedDate: LocalDate?
    ): Boolean {
        return highestObservedDate != null && today.isBefore(highestObservedDate.minusDays(1))
    }

    fun checkCompletionEligibility(
        date: LocalDate,
        today: LocalDate,
        highestObservedDate: LocalDate? = null
    ): CompletionEligibility {
        if (isClockRollbackDetected(today, highestObservedDate)) {
            return CompletionEligibility(
                allowed = false,
                reason = CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED
            )
        }
        return when {
            date.isAfter(today) -> CompletionEligibility(
                allowed = false,
                reason = CompletionDateBlockReason.FUTURE_DATE
            )
            date.isBefore(today.minusDays(1)) -> CompletionEligibility(
                allowed = false,
                reason = CompletionDateBlockReason.BEFORE_YESTERDAY
            )
            else -> CompletionEligibility(
                allowed = true,
                reason = CompletionDateBlockReason.ALLOWED
            )
        }
    }

    fun checkCompletionEligibility(
        dateIso: String,
        today: LocalDate,
        highestObservedDate: LocalDate? = null
    ): CompletionEligibility {
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            ?: return CompletionEligibility(
                allowed = false,
                reason = CompletionDateBlockReason.INVALID_DATE_FORMAT
            )
        return checkCompletionEligibility(parsed, today, highestObservedDate)
    }

    fun checkCompletionEligibility(
        dateIso: String,
        clock: ExecutingClock,
        highestObservedDate: LocalDate? = null
    ): CompletionEligibility = checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)

    fun hasHistoricalRecord(log: HabitLogEntity?): Boolean {
        if (log == null) return false
        return log.state != HabitDayState.PENDING ||
            log.recordedValue > 0.0 ||
            log.note.isNotBlank()
    }

    /**
     * Authoritative resolver for the habits belonging to a specific calendar [date].
     * Includes archived habits or habits whose start date/schedule later changed if
     * they already have a recorded historical log on [date], ensuring Day Summary
     * totals and task lists agree across every screen and edition.
     */
    fun habitsForDate(
        habits: List<HabitEntity>,
        logsForDate: Map<Long, HabitLogEntity>,
        date: LocalDate
    ): List<HabitEntity> {
        return habits.filter { habit ->
            val log = logsForDate[habit.id]
            val hasRecord = hasHistoricalRecord(log)
            (!habit.isArchived || hasRecord) && (isScheduledOn(habit, date) || hasRecord)
        }
    }

    fun progressFraction(habit: HabitEntity, log: HabitLogEntity?): Float {
        if (log == null) return 0f
        if (log.state == HabitDayState.COMPLETED) return 1f
        if (log.state == HabitDayState.INTENTIONALLY_SKIPPED || log.state == HabitDayState.NOT_SCHEDULED) return 0f
        return when (habit.type) {
            HabitType.BOOLEAN, HabitType.AVOIDANCE -> 0f
            HabitType.NUMERICAL, HabitType.DURATION -> {
                val target = effectiveTargetValue(habit).coerceAtLeast(0.01)
                (log.recordedValue / target).toFloat().coerceIn(0f, 1f)
            }
        }
    }
}

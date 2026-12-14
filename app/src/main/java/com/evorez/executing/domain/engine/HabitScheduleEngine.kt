package com.evorez.executing.domain.engine

import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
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
                    newValue >= target -> HabitDayState.COMPLETED
                    newValue > 0.0 -> HabitDayState.PARTIALLY_COMPLETED
                    else -> HabitDayState.PENDING
                }
            }
        }
    }

    fun effectiveTargetValue(habit: HabitEntity): Double {
        return if (habit.type == HabitType.DURATION && habit.targetValue <= 1.0 && habit.durationMinutes > 1) {
            habit.durationMinutes.toDouble()
        } else {
            habit.targetValue.coerceAtLeast(1.0)
        }
    }

    fun isCompletionAllowedForDate(date: LocalDate, today: LocalDate = LocalDate.now()): Boolean {
        return !date.isAfter(today) && !date.isBefore(today.minusDays(1))
    }

    fun isCompletionAllowedForDateIso(dateIso: String, today: LocalDate = LocalDate.now()): Boolean {
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return false
        return isCompletionAllowedForDate(parsed, today)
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

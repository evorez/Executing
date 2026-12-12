package Com.Evorez.executing.ui.screens

import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.min
import kotlin.math.roundToInt

/** One row in the Habits Overview segment, calculated entirely from local Room rows. */
internal data class HabitOverviewRow(
    val habit: HabitEntity,
    val done: Int,
    val days: Int,
    val streak: Int,
    val percent: Int,
)

/**
 * Overview is a view of the selected month, not a second source of truth.
 * Archived habits remain visible where their history existed; future habits do not
 * appear in months before their creation date.
 */
internal fun habitOverviewForMonth(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    month: YearMonth,
    today: LocalDate,
): List<HabitOverviewRow> {
    val bounds = DateLedger.monthBounds(month)
    val currentMonth = YearMonth.from(today)
    if (month.isAfter(currentMonth)) return emptyList()
    val endDay = if (month == currentMonth) {
        min(today.toEpochDay(), bounds.last)
    } else {
        bounds.last
    }
    val monthHabits = HabitStats.habitsForMonth(habits, month)
    val doneByDay = HabitStats.doneIdsByDay(logs)
    return monthHabits.map { habit ->
        var activeDays = 0
        if (endDay >= bounds.first) {
            for (day in bounds.first..endDay) {
                if (with(HabitStats) { habit.activeOn(day) }) activeDays++
            }
        }
        val done = if (activeDays == 0) 0 else logs.count { log ->
            log.habitId == habit.id &&
                log.status == HabitStatus.DONE &&
                log.epochDay in bounds.first..endDay &&
                with(HabitStats) { habit.activeOn(log.epochDay) }
        }
        HabitOverviewRow(
            habit = habit,
            done = done,
            days = activeDays,
            streak = habitStreakEndingAt(habit, doneByDay, endDay),
            percent = if (activeDays == 0) 0 else (done * 100f / activeDays).roundToInt(),
        )
    }.sortedWith(
        compareByDescending<HabitOverviewRow> { it.percent }
            .thenByDescending { it.done }
            .thenBy { it.habit.sortOrder }
            .thenBy { it.habit.id },
    )
}

/** Consecutive DONE days for [habit], ending at the requested day or archive date. */
internal fun habitStreakEndingAt(
    habit: HabitEntity,
    doneByDay: Map<Long, Set<Long>>,
    requestedEndDay: Long,
): Int {
    var day = requestedEndDay
    val archivedAt = habit.archivedAtEpochDay
    if (archivedAt != null && day > archivedAt) day = archivedAt
    if (day < habit.createdAtEpochDay) return 0
    var streak = 0
    while (day >= habit.createdAtEpochDay) {
        if (!with(HabitStats) { habit.activeOn(day) }) break
        if (habit.id !in (doneByDay[day] ?: emptySet())) break
        streak++
        day--
    }
    return streak
}

/**
 * Null means there is no meaningful denominator yet (no habit in the month, or
 * the selected month is entirely in the future). Zero is reserved for real 0%.
 */
internal fun monthlyProgressFor(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    month: YearMonth,
    throughDay: Long,
): Int? {
    if (habits.isEmpty()) return null
    val bounds = DateLedger.monthBounds(month)
    if (throughDay < bounds.first) return null
    return HabitStats.monthlyCompletion(
        habits = habits,
        logs = logs,
        startDay = bounds.first,
        endDay = bounds.last,
        throughDay = throughDay,
    )
}
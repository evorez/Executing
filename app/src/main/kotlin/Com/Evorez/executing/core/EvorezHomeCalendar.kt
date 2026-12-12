package Com.Evorez.executing.core

import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** Hour-based Home copy. Hours use the device's 0–23 clock. */
fun evorezGreeting(hour: Int): String = when (hour.coerceIn(0, 23)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

fun evorezGreetingSubtitle(hour: Int): String = when (hour.coerceIn(0, 23)) {
    in 5..11 -> "A fresh page. Make today count."
    in 12..16 -> "Keep the momentum going."
    in 17..20 -> "Close the day with intention."
    else -> "Rest well. Tomorrow is another page."
}

/** A real habit-day ratio. Empty days never masquerade as a completed day. */
data class HabitDayProgress(
    val done: Int,
    val active: Int,
) {
    val fraction: Float
        get() = if (active <= 0) 0f else (done.coerceIn(0, active).toFloat() / active)

    val percent: Int
        get() = (fraction * 100f).roundToInt()
}

/**
 * Percentage-point change against yesterday. Null means there is no honest
 * comparison: yesterday had no active habits, no log emission, or today has none.
 */
fun habitDayDelta(
    today: HabitDayProgress,
    yesterday: HabitDayProgress,
    yesterdayHasData: Boolean,
): Int? {
    if (!yesterdayHasData || yesterday.active <= 0 || today.active <= 0) return null
    return today.percent - yesterday.percent
}

fun habitDayProgress(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    epochDay: Long,
): HabitDayProgress {
    val active = HabitStats.activeHabitsOn(habits, epochDay)
    if (active.isEmpty()) return HabitDayProgress(done = 0, active = 0)
    val doneIds = logs.asSequence()
        .filter { it.epochDay == epochDay && it.status == HabitStatus.DONE }
        .map { it.habitId }
        .toSet()
    return HabitDayProgress(
        done = active.count { it.id in doneIds },
        active = active.size,
    )
}

/** Monday-first, always six rows so month navigation does not resize the grid. */
fun mondayFirstMonthGrid(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val start = first.minusDays(leading.toLong())
    return List(42) { index -> start.plusDays(index.toLong()) }
}

/** Green activity means at least one habit active that day was completed. */
fun hasHabitActivity(
    habits: List<HabitEntity>,
    doneByDay: Map<Long, Set<Long>>,
    epochDay: Long,
): Boolean {
    val active = HabitStats.activeHabitsOn(habits, epochDay)
    if (active.isEmpty()) return false
    val done = doneByDay[epochDay] ?: return false
    return active.any { it.id in done }
}

data class EvorezMonthSummary(
    val completionPercent: Int,
    val bestStreak: Int,
    val activeHabitsThisMonth: Int,
)

fun evorezMonthSummary(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    month: YearMonth,
    today: LocalDate,
): EvorezMonthSummary {
    val bounds = DateLedger.monthBounds(month)
    val current = YearMonth.from(today)
    val future = month.isAfter(current)
    val throughDay = when {
        future -> bounds.first - 1L
        month == current -> minOf(today.toEpochDay(), bounds.last)
        else -> bounds.last
    }
    val completion = if (future) 0 else HabitStats.monthlyCompletion(
        habits = habits,
        logs = logs,
        startDay = bounds.first,
        endDay = bounds.last,
        throughDay = throughDay,
    )
    val bestStreak = if (future || throughDay < bounds.first) 0 else HabitStats.longestStreakInRange(
        habits = habits,
        logs = logs,
        startDay = bounds.first,
        endDay = throughDay,
    )
    return EvorezMonthSummary(
        completionPercent = completion,
        bestStreak = bestStreak,
        activeHabitsThisMonth = HabitStats.habitsForMonth(habits, month).size,
    )
}
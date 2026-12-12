package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate
import kotlin.math.roundToInt

data class HabitStatsSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRatePercent: Int,
    val totalCompleted: Int,
    val totalScheduled: Int
)

object StreakCalculator {

    fun calculate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): HabitStatsSummary {
        val start = runCatching { LocalDate.parse(habit.startDateIso) }.getOrNull() ?: today
        if (start.isAfter(today)) {
            return HabitStatsSummary(0, 0, 0, 0, 0)
        }
        val endBound = habit.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?.let { if (it.isBefore(today)) it else today } ?: today

        val logByDate = logs.associateBy { it.dateIso }

        var longest = 0
        var running = 0
        var totalCompleted = 0
        var totalScheduled = 0
        var completedPoints = 0.0

        var cursor = start
        while (!cursor.isAfter(endBound)) {
            val log = logByDate[cursor.toString()]
            val state = HabitScheduleEngine.resolveDayState(habit, cursor, log, today)
            when (state) {
                HabitDayState.COMPLETED -> {
                    totalCompleted++
                    totalScheduled++
                    completedPoints += 1.0
                    running++
                    if (running > longest) longest = running
                }
                HabitDayState.PARTIALLY_COMPLETED -> {
                    totalScheduled++
                    completedPoints += HabitScheduleEngine.progressFraction(habit, log).toDouble().coerceIn(0.1, 0.99)
                    running = 0
                }
                HabitDayState.MISSED -> {
                    totalScheduled++
                    running = 0
                }
                HabitDayState.INTENTIONALLY_SKIPPED,
                HabitDayState.NOT_SCHEDULED -> {
                    // Preserves existing streak; excluded from completion denominator
                }
                HabitDayState.PENDING -> {
                    // Today not completed yet: do not count as scheduled failure yet,
                    // and do not break streak carried up to yesterday.
                }
            }
            cursor = cursor.plusDays(1)
        }

        // Compute current streak backwards from today (allowing today's PENDING not to break yesterday's streak)
        var currentStreak = 0
        var back = endBound
        val todayState = HabitScheduleEngine.resolveDayState(habit, back, logByDate[back.toString()], today)
        if (todayState == HabitDayState.PENDING || todayState == HabitDayState.NOT_SCHEDULED || todayState == HabitDayState.INTENTIONALLY_SKIPPED) {
            back = back.minusDays(1)
        }
        while (!back.isBefore(start)) {
            val state = HabitScheduleEngine.resolveDayState(habit, back, logByDate[back.toString()], today)
            when (state) {
                HabitDayState.COMPLETED -> currentStreak++
                HabitDayState.NOT_SCHEDULED,
                HabitDayState.INTENTIONALLY_SKIPPED -> { /* skip non-scheduled / rest day */ }
                HabitDayState.MISSED,
                HabitDayState.PARTIALLY_COMPLETED,
                HabitDayState.PENDING -> break
            }
            back = back.minusDays(1)
        }

        val rate = if (totalScheduled == 0) 0 else ((completedPoints * 100.0) / totalScheduled).roundToInt().coerceIn(0, 100)
        return HabitStatsSummary(
            currentStreak = currentStreak,
            longestStreak = maxOf(longest, currentStreak),
            completionRatePercent = rate,
            totalCompleted = totalCompleted,
            totalScheduled = totalScheduled
        )
    }
}

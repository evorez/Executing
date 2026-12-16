package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.model.ComebackSuggestion
import `in`.evorez.executing.domain.model.HabitDayState
import java.time.LocalDate

object ComebackEngine {

    /**
     * Evaluates recent history locally without mutating or faking streaks.
     * Suggests Comeback Mode when at least 2 active habits have missed 2+ consecutive scheduled days.
     */
    fun evaluate(
        activeHabits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        today: LocalDate = LocalDate.now()
    ): ComebackSuggestion? {
        if (activeHabits.isEmpty()) return null
        val logsByHabit = allLogs.groupBy { it.habitId }

        var consecutiveLowDays = 0
        for (offset in 1..5) {
            val day = today.minusDays(offset.toLong())
            val dayIso = day.toString()
            var scheduled = 0
            var completed = 0
            activeHabits.forEach { h ->
                val log = logsByHabit[h.id]?.firstOrNull { it.dateIso == dayIso }
                val state = HabitScheduleEngine.resolveDayState(h, day, log, today)
                if (state != HabitDayState.NOT_SCHEDULED && state != HabitDayState.INTENTIONALLY_SKIPPED) {
                    scheduled++
                    if (state == HabitDayState.COMPLETED) completed++
                }
            }
            if (scheduled > 0 && completed == 0) {
                consecutiveLowDays++
            } else {
                break
            }
        }

        if (consecutiveLowDays < 2) return null

        val stalled = activeHabits.filter { habit ->
            val hLogs = logsByHabit[habit.id].orEmpty().associateBy { it.dateIso }
            val d1 = today.minusDays(1)
            val d2 = today.minusDays(2)
            HabitScheduleEngine.resolveDayState(habit, d1, hLogs[d1.toString()], today) == HabitDayState.MISSED &&
                HabitScheduleEngine.resolveDayState(habit, d2, hLogs[d2.toString()], today) == HabitDayState.MISSED
        }

        val focusHabits = activeHabits.take(2).map { it.name }
        return ComebackSuggestion(
            missedDaysCount = consecutiveLowDays,
            stalledHabitIds = stalled.map { it.id },
            suggestedFocusHabitNames = focusHabits,
            suggestedTargetReductionPercent = 50,
            headline = "Ease back in with a clean slate",
            rationale = "You had $consecutiveLowDays quiet days recently. All past history stays intact. " +
                "Try focusing on ${focusHabits.joinToString(" & ")} at half target today to rebuild momentum."
        )
    }
}

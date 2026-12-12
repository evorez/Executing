package com.evorez.executing.domain.engine

import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import java.time.LocalDate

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
    ): HabitStatsSummary = ExecutionStatsCalculator.computeHabitStats(habit, logs, today)
}

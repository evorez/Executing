package `in`.evorez.executing.ui.screens.stats

import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.engine.HeatmapDayCell
import `in`.evorez.executing.domain.engine.PeriodExecutionScore
import java.time.YearMonth

internal data class StatsComputedSnapshot(
    val periodScore: PeriodExecutionScore,
    val previousPeriodScore: PeriodExecutionScore,
    val topStreak: Int,
    val bestStreak365: Int,
    val heatmap12Weeks: List<HeatmapDayCell>,
    val eightWeekTrend: List<Pair<String, Int?>>,
    val disciplineDaysThisMonth: Int,
    val taskRates: Map<Long, Int?>,
    val taskHasSufficientHistory: Map<Long, Boolean>,
    val sufficientAppHistory: Boolean,
    val yearRate: Int?,
    val monthlyRates: List<Pair<YearMonth, Int?>>,
    val totalYearCompleted: Int,
    val yearCells: List<HeatmapDayCell>
)

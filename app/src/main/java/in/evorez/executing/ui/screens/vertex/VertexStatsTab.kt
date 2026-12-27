package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

internal enum class VertexStatsPeriod(val label: String, val days: Int) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    ALL("All Time", 90)
}

@Composable
internal fun VertexStatsTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int?, String, List<Float>>,
    today: LocalDate,
    widgetCtx: VertexWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val statsListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(VertexStatsPeriod.WEEK) }

    val rangeDates = remember(today, period) {
        ((period.days - 1) downTo 0).map { today.minusDays(it.toLong()) }
    }
    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val logsByDate = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }

    val periodStats = remember(allHabits, allLogs, logsByDate, rangeDates, today, period) {
        val startDate = today.minusDays(period.days - 1L)
        val rangeSummary = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, startDate, today, today)
        val dailyRatios = rangeDates.map { d ->
            ExecutionStatsCalculator.summarizeDay(allHabits, logsByDate[d.toString()].orEmpty(), d, today).fraction
        }
        Triple(rangeSummary.completedCount, rangeSummary.ratePercent, dailyRatios)
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val currentTopStreak = remember(statsByHabit) { statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0 }
    val bestStreak = remember(statsByHabit) { statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0 }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        state = statsListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.ui_insights),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        item(key = "vertex_stats_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = statsListState,
                showHeaderWhenEmpty = false
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VertexStatsPeriod.entries.forEach { p ->
                        val selected = p == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    haptics.segmentSwitch()
                                    period = p
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VertexGlassCard(modifier = Modifier.weight(1.1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val displayRate = periodStats.second
                        Text(
                            text = displayRate?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (displayRate != null) palette.accent else palette.inkSecondary
                        )
                        Text(
                            text = if (displayRate != null) "Completion Rate" else "No tasks yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${currentTopStreak}d",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.flameOrange
                        )
                        Text(stringResource(R.string.ui_current_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${bestStreak}d",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.ui_best_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        // Neon Lime Area Chart
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.ui_performance_curve),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    val lineColor = palette.accent
                    val gridColor = palette.cardBorder
                    val ratios = periodStats.third
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val pts = if (ratios.size <= 1) listOf(0f, ratios.firstOrNull() ?: 0f) else ratios
                        val padY = 12.dp.toPx()
                        val usableH = size.height - padY * 2

                        for (g in 0..2) {
                            val gy = padY + usableH * (g / 2f)
                            drawLine(
                                color = gridColor.copy(alpha = 0.55f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        pts.forEachIndexed { i, r ->
                            val x = (i.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
                            val y = padY + usableH * (1f - r.coerceIn(0f, 1f))
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, size.height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(size.width, size.height)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f))
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        if (activeHabits.isNotEmpty()) {
            item {
                Text(stringResource(R.string.ui_habit_breakdown),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
            }
            items(activeHabits, key = { it.id }) { habit ->
                val summary = statsByHabit[habit.id]
                val hasEnoughDays = ExecutionStatsCalculator.hasSufficientHistory(
                    habit = habit,
                    logs = logsByHabit[habit.id].orEmpty(),
                    today = today
                )
                val pct = summary?.completionRatePercent ?: 0
                val rateLabel = if (hasEnoughDays) "$pct%" else "New"
                VertexGlassCard(onClick = { onOpenHabitDetail(habit.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VertexCategoryTile(
                            iconKey = habit.iconKey,
                            category = habit.category,
                            size = 40.dp,
                            habitName = habit.name,
                            emoji = habit.emoji,
                            colorKey = habit.colorKey,
                            customColorHex = habit.customColorHex
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = rateLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.accentSoft)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.accent)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "vertex_vs_past_you") {
                val curSettings = ExecutingTheme.settings
                `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                    allHabits = allHabits,
                    allLogs = allLogs,
                    focusSessions = emptyList(),
                    routines = emptyList(),
                    weights = curSettings.scoreWeights,
                    firstDayOfWeek = curSettings.resolvedFirstDayOfWeek()
                )
            }
            item(key = "vertex_at_risk_habits") {
                val curSettings = ExecutingTheme.settings
                val phase4 = LocalPhase4Actions.current
                `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                    habits = activeHabits,
                    logs = allLogs,
                    dismissedKeys = curSettings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
                )
            }

            item(key = "vertex_more_insights_toggle") {
                VertexGlassCard(
                    onClick = {
                        haptics.buttonPress()
                        moreInsightsExpanded = !moreInsightsExpanded
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_more_insights),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (moreInsightsExpanded) {
                item(key = "vertex_more_score") {
                    VertexExecutionScoreCard(
                        scorePercent = executionSummary.first,
                        deltaLabel = executionSummary.second,
                        barHeights = executionSummary.third
                    )
                }
            }

            item(key = "vertex_insights_bottom_spacer") {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/*                       5. VERTEX MAIN SETTINGS (1172.png)                   */
/* -------------------------------------------------------------------------- */

package `in`.evorez.executing.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ios.Ios18DeltaPill
import `in`.evorez.executing.ui.components.ios.Ios18Eyebrow
import `in`.evorez.executing.ui.components.ios.Ios18FrostedCard
import `in`.evorez.executing.ui.components.ios.Ios18Glass
import `in`.evorez.executing.ui.components.ios.Ios18MetaText
import `in`.evorez.executing.ui.components.ios.Ios18ScoreRing
import `in`.evorez.executing.ui.components.ios.Ios18Segmented
import `in`.evorez.executing.ui.components.ios.Ios18StatCard
import `in`.evorez.executing.ui.theme.Ios18Palette
import `in`.evorez.executing.ui.theme.Ios18Type

/**
 * The iOS 18 base-appearance Insights body (CLASSIC only).
 *
 * Weekly/Monthly segment → date strip → Reports/Focus/Journal/Tracker mini pills → 88/100 ring →
 * three stat columns → Eight-Week Consistency Trend → Personal Trajectory → Habit Stability Check.
 */
@Composable
internal fun Ios18InsightsBody(
    palette: Ios18Palette,
    periodTab: Int,
    onSelectPeriodTab: (Int) -> Unit,
    rangeLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    score: Int?,
    scoreDelta: Int?,
    completionPercent: Int?,
    currentStreakDays: Int,
    bestStreakDays: Int,
    eightWeekValues: List<Float>,
    eightWeekLabels: List<String>,
    eightWeekAverage: Int?,
    trajectorySelectedIndex: Int,
    onSelectTrajectory: (Int) -> Unit,
    stabilityRatio: Float,
    stableHabitCount: Int,
    scheduledHabitCount: Int,
    onOpenWeeklyReview: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTrackers: () -> Unit,
    bottomClearance: Dp
) {
    val haptics = LocalExecutingHaptics.current

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Weekly / Monthly
        item(key = "ios18_insights_period") {
            Ios18Segmented(
                options = listOf(
                    stringResource(R.string.ui_ios_weekly),
                    stringResource(R.string.ui_ios_monthly)
                ),
                selectedIndex = if (periodTab == 1) 1 else 0,
                palette = palette,
                onSelect = { index ->
                    haptics.segmentSwitch()
                    onSelectPeriodTab(if (index == 1) 1 else 0)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Date strip with chevrons
        item(key = "ios18_insights_date") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { haptics.calendarSelect(); onPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronLeft,
                        contentDescription = stringResource(R.string.a11y_today),
                        tint = palette.slateSoft,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = rangeLabel,
                    style = Ios18Type.cardTitle,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { haptics.calendarSelect(); onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = stringResource(R.string.ui_ios_insights_tab),
                        tint = palette.slateSoft,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Mini pills: Reports / Focus / Journal / Tracker
        item(key = "ios18_insights_quick") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Ios18InsightQuickPill(
                    label = stringResource(R.string.ui_ios_reports),
                    icon = Icons.Outlined.BarChart,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenWeeklyReview() },
                    modifier = Modifier.weight(1f)
                )
                Ios18InsightQuickPill(
                    label = stringResource(R.string.ui_ios_focus_tab),
                    icon = Icons.Outlined.Bolt,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenFocus() },
                    modifier = Modifier.weight(1f)
                )
                Ios18InsightQuickPill(
                    label = stringResource(R.string.ui_ios_journal),
                    icon = Icons.Outlined.Description,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenJournal() },
                    modifier = Modifier.weight(1f)
                )
                Ios18InsightQuickPill(
                    label = stringResource(R.string.ui_ios_tracker),
                    icon = Icons.Outlined.WaterDrop,
                    palette = palette,
                    onClick = { haptics.buttonPress(); onOpenTrackers() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Score widget 88/100
        item(key = "ios18_insights_score") {
            Ios18FrostedCard(palette = palette, large = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val pct = score ?: 0
                    Ios18ScoreRing(
                        progress = pct / 100f,
                        value = pct.toString(),
                        suffix = "/ 100",
                        palette = palette,
                        diameter = 92.dp,
                        stroke = 10.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_ios_execution_score),
                            style = Ios18Type.cardTitle,
                            color = palette.ink
                        )
                        Ios18MetaText(
                            text = when {
                                pct >= 80 -> stringResource(R.string.ui_ios_execution_score_excellent)
                                pct >= 50 -> stringResource(R.string.ui_ios_execution_score_good)
                                else -> stringResource(R.string.ui_ios_execution_score_building)
                            },
                            color = palette.slate
                        )
                        val delta = scoreDelta
                        if (delta != null && delta != 0) {
                            Ios18DeltaPill(
                                text = stringResource(
                                    R.string.ui_ios_vs_last_week,
                                    (if (delta > 0) "+" else "") + delta + "%"
                                ),
                                palette = palette
                            )
                        }
                    }
                }
            }
        }

        // 3-column grid
        item(key = "ios18_insights_grid") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Ios18StatCard(
                    palette = palette,
                    value = completionPercent?.let { "$it%" } ?: "—",
                    caption = stringResource(R.string.ui_ios_completion),
                    glyph = Icons.Outlined.TrendingUp,
                    glyphTint = palette.emerald,
                    modifier = Modifier.weight(1f)
                )
                Ios18StatCard(
                    palette = palette,
                    value = "${currentStreakDays}d",
                    caption = stringResource(R.string.ui_ios_current_streak),
                    glyph = Icons.Outlined.LocalFireDepartment,
                    glyphTint = palette.amber,
                    modifier = Modifier.weight(1f)
                )
                Ios18StatCard(
                    palette = palette,
                    value = "${bestStreakDays}d",
                    caption = stringResource(R.string.ui_ios_best_streak),
                    glyph = Icons.Outlined.EmojiEvents,
                    glyphTint = palette.amber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Eight-Week Consistency Trend
        item(key = "ios18_insights_trend") {
            Ios18FrostedCard(palette = palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.ui_ios_eight_week_trend),
                        style = Ios18Type.cardTitle,
                        color = palette.ink
                    )
                    eightWeekAverage?.let {
                        Ios18MetaText(
                            text = stringResource(R.string.ui_ios_eight_week_average, it),
                            color = palette.slateSoft
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    eightWeekValues.forEachIndexed { index, raw ->
                        val fraction = raw.coerceIn(0.06f, 1f)
                        val high = fraction >= 0.7f
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp * fraction)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (high) palette.emerald else palette.indigo)
                            )
                            Spacer(Modifier.height(6.dp))
                            if (index < eightWeekLabels.size) {
                                Text(
                                    text = eightWeekLabels[index],
                                    style = Ios18Type.eyebrow.copy(fontSize = 9.sp),
                                    color = palette.slateSoft,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personal Trajectory
        item(key = "ios18_insights_trajectory") {
            Ios18FrostedCard(palette = palette, large = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Ios18Eyebrow(
                        text = stringResource(R.string.ui_ios_vs_past_you),
                        color = palette.slateSoft
                    )
                    Box(
                        modifier = Modifier
                            .clip(Ios18Glass.pillShape)
                            .background(palette.lavender)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_ios_flex_card),
                            style = Ios18Type.caption,
                            color = palette.indigo
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.ui_ios_personal_trajectory),
                    style = Ios18Type.title,
                    color = palette.ink
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.ui_ios_yesterday),
                        stringResource(R.string.ui_ios_last_7d),
                        stringResource(R.string.ui_ios_last_30d),
                        stringResource(R.string.ui_ios_this_week)
                    ).forEachIndexed { index, label ->
                        val active = index == trajectorySelectedIndex
                        Box(
                            modifier = Modifier
                                .clip(Ios18Glass.pillShape)
                                .background(if (active) palette.ink else palette.card)
                                .border(
                                    Ios18Glass.STROKE_DP.dp,
                                    if (active) Color.Transparent else palette.cardStroke,
                                    Ios18Glass.pillShape
                                )
                                .clickable { haptics.segmentSwitch(); onSelectTrajectory(index) }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                style = Ios18Type.callout,
                                color = if (active) palette.canvas else palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.ui_ios_habit_stability_check),
                    style = Ios18Type.cardTitle,
                    color = palette.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Ios18MetaText(
                        text = if (scheduledHabitCount > 0) {
                            stringResource(R.string.ui_ios_habits_stable, scheduledHabitCount)
                        } else {
                            stringResource(R.string.ui_ios_habits_stable_none)
                        },
                        color = palette.slate,
                        modifier = Modifier.weight(1f)
                    )
                    Ios18Sparkline(
                        values = listOf(
                            (stabilityRatio - 0.18f).coerceIn(0f, 1f),
                            (stabilityRatio - 0.10f).coerceIn(0f, 1f),
                            (stabilityRatio - 0.14f).coerceIn(0f, 1f),
                            stabilityRatio.coerceIn(0f, 1f)
                        ),
                        palette = palette,
                        modifier = Modifier.width(96.dp).height(34.dp)
                    )
                }
                if (stableHabitCount > 0) {
                    Ios18MetaText(
                        text = stableHabitCount.toString() + " +",
                        color = palette.emerald
                    )
                }
            }
        }
    }
}

/** A square frosted mini pill (Reports / Focus / Journal / Tracker). */
@Composable
private fun Ios18InsightQuickPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: Ios18Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(Ios18Glass.cardShape)
            .background(palette.card)
            .border(Ios18Glass.STROKE_DP.dp, palette.cardStroke, Ios18Glass.cardShape)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.violet,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = Ios18Type.caption.copy(fontWeight = FontWeight.Medium),
            color = palette.slate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** A tiny emerald sparkline with a soft violet baseline. */
@Composable
private fun Ios18Sparkline(
    values: List<Float>,
    palette: Ios18Palette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val maxV = values.maxOrNull()?.takeIf { it > 0f } ?: 1f
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / maxV).coerceIn(0f, 1f) * (size.height - 6.dp.toPx()) - 3.dp.toPx()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = palette.emerald,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
        val lastX = size.width
        val lastValue = values.last() / maxV
        val lastY = size.height - lastValue.coerceIn(0f, 1f) * (size.height - 6.dp.toPx()) - 3.dp.toPx()
        drawCircle(
            color = palette.emerald,
            radius = 3.dp.toPx(),
            center = Offset(lastX - 2.dp.toPx(), lastY)
        )
    }
}

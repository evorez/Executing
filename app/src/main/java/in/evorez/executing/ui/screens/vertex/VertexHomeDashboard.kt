package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.R
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingFonts

private val ModuleShape = RoundedCornerShape(4.dp)
private val ModuleMonospace: FontFamily = ExecutingFonts.IbmPlexMonoFamily

/**
 * Vertex home dashboard: a monospaced statistics strip above a modular, hairline-separated
 * two-column module grid. Panels stay geometric (4dp) and dense; the grid collapses cleanly
 * when the available width can no longer hold two readable modules.
 */
@Composable
internal fun VertexHomeDashboard(
    scorePercent: Int?,
    deltaLabel: String,
    barHeights: List<Float>,
    animatedProgress: Float,
    doneCount: Int,
    totalCount: Int,
    pct: Int,
    topStreak: Int,
    onOpenScoreStats: () -> Unit,
    onOpenStreakDetails: () -> Unit
) {
    BoxWithConstraints {
        val twoColumns = maxWidth >= 340.dp
        val wide = maxWidth >= 600.dp
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VertexHomeStatsStrip(
                done = doneCount,
                remaining = (totalCount - doneCount).coerceAtLeast(0),
                streak = topStreak,
                score = scorePercent,
                wide = wide
            )
            if (twoColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VertexHomeScoreModule(
                        modifier = Modifier.weight(1f),
                        scorePercent = scorePercent,
                        deltaLabel = deltaLabel,
                        barHeights = barHeights,
                        onClick = onOpenScoreStats
                    )
                    VertexHomeProgressModule(
                        modifier = Modifier.weight(1f),
                        animatedProgress = animatedProgress,
                        doneCount = doneCount,
                        totalCount = totalCount,
                        pct = pct,
                        topStreak = topStreak,
                        onOpenStreakDetails = onOpenStreakDetails
                    )
                }
            } else {
                VertexHomeScoreModule(
                    modifier = Modifier.fillMaxWidth(),
                    scorePercent = scorePercent,
                    deltaLabel = deltaLabel,
                    barHeights = barHeights,
                    onClick = onOpenScoreStats
                )
                VertexHomeProgressModule(
                    modifier = Modifier.fillMaxWidth(),
                    animatedProgress = animatedProgress,
                    doneCount = doneCount,
                    totalCount = totalCount,
                    pct = pct,
                    topStreak = topStreak,
                    onOpenStreakDetails = onOpenStreakDetails
                )
            }
        }
    }
}

@Composable
private fun VertexHomeStatsStrip(
    done: Int,
    remaining: Int,
    streak: Int,
    score: Int?,
    wide: Boolean
) {
    val palette = LocalVertexColors.current
    val cellPadding = if (wide) 12.dp else 8.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ModuleShape)
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, ModuleShape)
            .padding(vertical = if (wide) 10.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VertexStatCell(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.ui_home_complete),
            value = done.toString(),
            valueColor = palette.accent,
            padding = cellPadding
        )
        VerticalDivider(color = palette.cardBorder, thickness = 1.dp, modifier = Modifier.height(28.dp))
        VertexStatCell(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.ui_home_remaining),
            value = remaining.toString(),
            valueColor = palette.inkPrimary,
            padding = cellPadding
        )
        VerticalDivider(color = palette.cardBorder, thickness = 1.dp, modifier = Modifier.height(28.dp))
        VertexStatCell(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.a11y_streak),
            value = "${streak}d",
            valueColor = palette.flameOrange,
            padding = cellPadding
        )
        VerticalDivider(color = palette.cardBorder, thickness = 1.dp, modifier = Modifier.height(28.dp))
        VertexStatCell(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.ui_home_score),
            value = score?.let { "$it%" } ?: "—",
            valueColor = palette.inkPrimary,
            padding = cellPadding
        )
    }
}

@Composable
private fun VertexStatCell(
    modifier: Modifier,
    label: String,
    value: String,
    valueColor: Color,
    padding: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = modifier.padding(horizontal = padding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = ModuleMonospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.7.sp,
            color = LocalVertexColors.current.inkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = ModuleMonospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun VertexHomeScoreModule(
    modifier: Modifier,
    scorePercent: Int?,
    deltaLabel: String,
    barHeights: List<Float>,
    onClick: () -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val bars = remember(barHeights) {
        if (barHeights.size >= 5) barHeights.takeLast(5) else listOf(0.28f, 0.42f, 0.56f, 0.72f, 0.94f)
    }
    Column(
        modifier = modifier
            .clip(ModuleShape)
            .background(palette.cardBg)
            .border(1.dp, palette.accentSoft, ModuleShape)
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(R.string.a11y_execution_score).uppercase(),
            fontFamily = ModuleMonospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.7.sp,
            color = palette.inkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = scorePercent?.let { "$it%" } ?: "—",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.inkPrimary
            )
            Canvas(modifier = Modifier.width(44.dp).height(28.dp)) {
                val slotW = size.width / bars.size
                val barW = slotW * 0.56f
                bars.forEachIndexed { idx, frac ->
                    val h = size.height * frac.coerceIn(0.15f, 1f)
                    val x = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = palette.accent.copy(alpha = 0.35f + (idx / (bars.size - 1).coerceAtLeast(1).toFloat()) * 0.65f),
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            shape = ModuleShape,
            color = palette.accentSoft
        ) {
            Text(
                text = deltaLabel,
                fontFamily = ModuleMonospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun VertexHomeProgressModule(
    modifier: Modifier,
    animatedProgress: Float,
    doneCount: Int,
    totalCount: Int,
    pct: Int,
    topStreak: Int,
    onOpenStreakDetails: () -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    Column(
        modifier = modifier
            .clip(ModuleShape)
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, ModuleShape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(R.string.ui_home_daily_progress).uppercase(),
            fontFamily = ModuleMonospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.7.sp,
            color = palette.inkMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VertexHeroRing(
                progress = animatedProgress,
                centerLabel = if (totalCount == 0) "—" else "$doneCount/$totalCount",
                subLabel = "$pct%",
                size = 58.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = when {
                        totalCount == 0 -> stringResource(R.string.ui_make_today_count)
                        doneCount == totalCount -> "Target locked"
                        else -> "${totalCount - doneCount} remaining"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary,
                    maxLines = 2
                )
                Surface(
                    shape = ModuleShape,
                    color = palette.flameSoft,
                    modifier = Modifier.clip(ModuleShape).clickable {
                        haptics.buttonPress()
                        onOpenStreakDetails()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = stringResource(R.string.a11y_streak),
                            tint = palette.flameOrange,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${topStreak}d",
                            fontFamily = ModuleMonospace,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.flameOrange
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = palette.cardBorder, thickness = 1.dp, modifier = Modifier.padding(top = 8.dp))
    }
}

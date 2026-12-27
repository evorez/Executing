package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.DisciplineRankBadge
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Compose visual widget preview used by the Visual Widget Gallery (6B),
 * Widget Detail & Customization (6C), and Settings Installed Widgets list (6H).
 * Uses strictly synthetic or caller-supplied snapshot data without touching Room.
 */
@Composable
fun LauncherWidgetComposePreview(
    config: LauncherWidgetConfig,
    sizeTier: LauncherWidgetSizeTier,
    settings: AppSettings,
    modifier: Modifier = Modifier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState = LauncherWidgetPreviewSamples.DEFAULT,
    goalTitleOverride: String? = null
) {
    val context = LocalContext.current
    val edition = LauncherWidgetBindingStore.resolveEditionForBinding(config.themeKey, config.kind, settings)
    val isDark = LauncherWidgetVisualRenderer.resolveDarkMode(context, config, settings)
    val palette = LauncherWidgetVisualRenderer.resolvePalette(edition, isDark, config, settings)
    val shape = RoundedCornerShape(palette.cornerRadiusDp.dp)
    val densityMode = LauncherWidgetContentDensity.fromKey(config.contentDensity)
    val isCompactContent = densityMode == LauncherWidgetContentDensity.COMPACT ||
        (densityMode == LauncherWidgetContentDensity.AUTO && sizeTier == LauncherWidgetSizeTier.COMPACT_2X1)
    val isDetailedContent = densityMode == LauncherWidgetContentDensity.DETAILED ||
        sizeTier == LauncherWidgetSizeTier.TALL_2X4 ||
        sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4
    val spec = LauncherWidgetMetadata.specFor(config.kind)
    val hideSensitive = LauncherWidgetPrivacyPolicy.resolveHideDetails(config, settings)
    val showSecondary = config.showSecondaryInfo && !config.minimalMode
    val centered = spec.supportsAlignment &&
        LauncherWidgetContentAlignment.fromKey(config.contentAlignment) == LauncherWidgetContentAlignment.CENTER
    val showTitleRow = config.showTitle && !config.minimalMode && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1

    val bgBrush = when {
        palette.isFullyTransparent -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        palette.edition == AppEdition.AURA && !palette.liteMode -> Brush.verticalGradient(
            listOf(
                palette.bgColor,
                palette.surfaceColor
            )
        )
        palette.edition == AppEdition.LUMINA && !palette.liteMode -> Brush.linearGradient(
            listOf(
                palette.bgColor,
                palette.accentSoft.copy(alpha = (palette.backgroundOpacity * 0.42f).coerceIn(0.05f, 0.42f))
            )
        )
        else -> Brush.verticalGradient(listOf(palette.bgColor, palette.bgColor))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(if (palette.isFullyTransparent) Modifier else Modifier.background(bgBrush))
            .then(
                if (palette.showBorder) {
                    Modifier.border(
                        width = if (palette.edition == AppEdition.NEON && !palette.liteMode) 1.25.dp else 1.dp,
                        color = palette.borderColor,
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .padding(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 9.dp else 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showTitleRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (centered) Arrangement.Center else Arrangement.SpaceBetween
                ) {
                    if (palette.edition == AppEdition.VERTEX || palette.edition == AppEdition.NEON) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = spec.displayTitle,
                        fontSize = 11.sp,
                        fontWeight = if (palette.edition == AppEdition.VERTEX) FontWeight.Bold else FontWeight.SemiBold,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (centered) Modifier else Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(5.dp))
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (config.kind) {
                    UniversalWidgetKind.AURA_EXECUTION_SCORE,
                    UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> PreviewExecutionScore(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        isCompact = isCompactContent,
                        isDetailed = isDetailedContent && !config.minimalMode,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.AURA_STAT_TRIO,
                    UniversalWidgetKind.NEON_TELEMETRY_STACK -> PreviewStatTrio(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.AURA_TOP_PRIORITIES,
                    UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> PreviewChecklist(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        hideSensitive = hideSensitive,
                        dataSource = LauncherWidgetDataSource.fromKey(config.dataSource),
                        isDetailed = isDetailedContent && !config.minimalMode,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.AURA_FOCUS_DISCIPLINE,
                    UniversalWidgetKind.MOCHI_QUICK_FOCUS -> PreviewFocusWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        hideSensitive = hideSensitive,
                        isCompact = isCompactContent,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
                    UniversalWidgetKind.VERTEX_HERO_RING,
                    UniversalWidgetKind.NEON_PROGRESS_BENTO,
                    UniversalWidgetKind.LUMINA_SUNRISE_RING,
                    UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> PreviewDailyProgress(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        hideSensitive = hideSensitive,
                        isCompact = isCompactContent,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> PreviewTrackerWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        trackerOption = LauncherTrackerOption.fromKey(config.selectedTrackerKey),
                        sample = sample,
                        hideSensitive = hideSensitive,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
                    UniversalWidgetKind.VERTEX_WEEK_STRIP,
                    UniversalWidgetKind.NEON_WEEK_MATRIX,
                    UniversalWidgetKind.LUMINA_ENERGY_CURVE -> PreviewWeeklyActivity(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        isDetailed = isDetailedContent && !config.minimalMode,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.MOCHI_STREAK_FLAME -> PreviewStreakWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.STREAK_REWARDS_BADGE -> PreviewRankRewardsWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.GOALS_PROGRESS -> PreviewGoalsWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        goalTitle = goalTitleOverride ?: sample.goalTitle,
                        hideSensitive = hideSensitive,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
                    UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
                    UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> PreviewCalendarTimeline(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        hideSensitive = hideSensitive,
                        isMultiDay = config.kind == UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE
                    )

                    UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> PreviewQuickActionsWidget(
                        palette = palette,
                        sizeTier = sizeTier,
                        actionIds = config.selectedQuickActions
                    )

                    UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> PreviewMonthlyConsistency(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.DISCIPLINE_HEATMAP,
                    UniversalWidgetKind.VS_PAST_YOU -> PreviewDisciplineHeatmapWidget(
                        palette = palette,
                        sample = sample,
                        showSecondary = showSecondary
                    )

                    UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
                    UniversalWidgetKind.JOURNAL_REFLECTION -> PreviewJournalIntention(
                        palette = palette,
                        sizeTier = sizeTier,
                        hideSensitive = LauncherWidgetPrivacyPolicy.resolveJournalHideDetails(config, settings),
                        isIntention = config.kind == UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
                        showSecondary = showSecondary,
                        centered = centered
                    )

                    UniversalWidgetKind.LUMINA_BEST_TIME -> PreviewPeakWindow(
                        palette = palette,
                        sizeTier = sizeTier,
                        sample = sample,
                        showSecondary = showSecondary,
                        centered = centered
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewExecutionScore(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    isCompact: Boolean,
    isDetailed: Boolean,
    showSecondary: Boolean,
    centered: Boolean
) {
    val colAlign = if (centered) Alignment.CenterHorizontally else Alignment.Start
    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = colAlign) {
                    Text(
                        text = "${sample.executionScore}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "+${sample.scoreDelta} vs last wk",
                            fontSize = 10.sp,
                            color = palette.success,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                ComposeRing(
                    fraction = sample.executionScore / 100f,
                    palette = palette,
                    size = 42.dp,
                    label = "${sample.executionScore}"
                )
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = colAlign
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (centered) Arrangement.Center else Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${sample.executionScore}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    if (showSecondary) {
                        if (centered) Spacer(Modifier.width(8.dp))
                        PreviewPill("+${sample.scoreDelta}", palette.accentSoft, palette.accent)
                    }
                }
                Column(horizontalAlignment = colAlign) {
                    ComposeLinearBar(sample.executionScore / 100f, palette)
                    if (showSecondary) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${sample.completedCount}/${sample.scheduledCount} today",
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LauncherWidgetSizeTier.WIDE_4X1 -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${sample.executionScore}",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (showSecondary) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.a11y_execution_score),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "+${sample.scoreDelta} pts",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.success
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                    ComposeLinearBar(sample.executionScore / 100f, palette)
                }
            }
        }

        else -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = colAlign
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = colAlign) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${sample.executionScore}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            if (showSecondary) {
                                Text(
                                    text = " /100",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        if (!isCompact && showSecondary) {
                            Text(
                                text = "Streak ${sample.currentStreak}d • ${sample.weeklyRatePct}% weekly",
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    ComposeRing(
                        fraction = sample.executionScore / 100f,
                        palette = palette,
                        size = 56.dp,
                        label = "${sample.executionScore}%"
                    )
                }
                if ((isDetailed || sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) && showSecondary) {
                    ComposeMiniWeekBars(
                        fractions = sample.weekFractions,
                        palette = palette,
                        height = if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4) 72.dp else 40.dp
                    )
                } else {
                    ComposeLinearBar(sample.executionScore / 100f, palette)
                }
            }
        }
    }
}

@Composable
private fun PreviewStatTrio(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean
) {
    val metrics = listOf(
        Triple("Score", "${sample.executionScore}", palette.accent),
        Triple("Streak", "${sample.currentStreak}d", palette.warning),
        Triple("Today", "${sample.completedCount}/${sample.scheduledCount}", palette.success)
    )
    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            metrics.forEach { (label, value, color) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                        .background(palette.surfaceColor)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1)
                    Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metrics.forEach { (label, value, color) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                            .background(palette.surfaceColor)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1)
                        if (showSecondary) {
                            Text(label, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
            if (sizeTier == LauncherWidgetSizeTier.EXPANDED_4X4 && showSecondary) {
                Spacer(Modifier.height(8.dp))
                ComposeMiniWeekBars(sample.weekFractions, palette, height = 84.dp)
            }
        }
    }
}

@Composable
private fun PreviewChecklist(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    hideSensitive: Boolean,
    dataSource: LauncherWidgetDataSource,
    isDetailed: Boolean,
    showSecondary: Boolean
) {
    val maxItems = when (sizeTier) {
        LauncherWidgetSizeTier.SQUARE_2X2 -> 2
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.STANDARD_4X2 -> 3
        LauncherWidgetSizeTier.TALL_2X4 -> 5
        LauncherWidgetSizeTier.EXPANDED_4X4 -> 6
        LauncherWidgetSizeTier.COMPACT_2X1 -> 1
    }
    val pendingCount = sample.remainingCount
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (hideSensitive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                    .background(palette.surfaceColor)
                    .padding(10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$pendingCount pending • ${sample.completedCount}/${sample.scheduledCount} done",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val items = if (dataSource == LauncherWidgetDataSource.PENDING_FIRST) {
                    sample.samplePriorities.sortedBy { it.second }
                } else {
                    sample.samplePriorities
                }
                items.take(maxItems).forEach { (title, done, unitLabel) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                            .background(palette.surfaceColor)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (done) palette.accent else Color.Transparent)
                                .border(1.2.dp, if (done) palette.accent else palette.textSecondary, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (done) palette.textSecondary else palette.textPrimary,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isDetailed || sizeTier != LauncherWidgetSizeTier.SQUARE_2X2) {
                            Text(
                                text = unitLabel,
                                fontSize = 10.sp,
                                color = palette.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && showSecondary) {
            Text(
                text = "$pendingCount remaining today",
                fontSize = 10.sp,
                color = palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PreviewFocusWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    hideSensitive: Boolean,
    isCompact: Boolean,
    showSecondary: Boolean,
    centered: Boolean
) {
    val colAlign = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val focusSubline = if (hideSensitive) {
        if (sample.focusRunning) "Focus Active" else "Focus Timer"
    } else {
        sample.focusLabel
    }
    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = colAlign) {
                    Text(
                        text = sample.focusTimeFormatted,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = focusSubline,
                            fontSize = 10.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (sample.focusRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = colAlign
            ) {
                Column(horizontalAlignment = colAlign) {
                    Text(
                        text = sample.focusTimeFormatted,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    if (showSecondary) {
                        Text(
                            text = focusSubline,
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                        .background(palette.accent)
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (sample.focusRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (sample.focusRunning) "Pause" else "Start",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onAccent
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = colAlign) {
                    if (showSecondary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Timer, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (sample.focusRunning) "Session Running" else "Ready to Focus",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                    }
                    Text(
                        text = sample.focusTimeFormatted,
                        fontSize = if (isCompact) 22.sp else 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    if (showSecondary) {
                        Text(
                            text = focusSubline,
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                PreviewPill(
                    text = if (sample.focusRunning) "Pause" else "Start",
                    bg = palette.accent,
                    fg = palette.onAccent
                )
            }
        }
    }
}

@Composable
private fun PreviewDailyProgress(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    hideSensitive: Boolean,
    isCompact: Boolean,
    showSecondary: Boolean,
    centered: Boolean
) {
    val colAlign = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val frac = sample.completionPct / 100f
    when (sizeTier) {
        LauncherWidgetSizeTier.COMPACT_2X1 -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = colAlign) {
                    Text(
                        text = "${sample.completedCount}/${sample.scheduledCount}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    if (showSecondary) {
                        Text(stringResource(R.string.ui_done_today), fontSize = 10.sp, color = palette.textSecondary)
                    }
                }
                ComposeRing(frac, palette, 40.dp, "${sample.completionPct}%")
            }
        }

        LauncherWidgetSizeTier.SQUARE_2X2 -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ComposeRing(frac, palette, 58.dp, "${sample.completionPct}%")
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${sample.completedCount}/${sample.scheduledCount} done",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                    if (showSecondary) {
                        Text(
                            text = "${sample.remainingCount} left",
                            fontSize = 10.sp,
                            color = palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        else -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ComposeRing(frac, palette, if (isCompact) 48.dp else 64.dp, "${sample.completionPct}%")
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = colAlign
                ) {
                    Text(
                        text = "${sample.completedCount} of ${sample.scheduledCount} completed",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    ComposeLinearBar(frac, palette)
                    if (showSecondary) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (hideSensitive) "${sample.remainingCount} items remaining" else "Next: ${sample.nextActionLabel}",
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTrackerWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    trackerOption: LauncherTrackerOption,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    hideSensitive: Boolean,
    showSecondary: Boolean
) {
    if (hideSensitive && trackerOption != LauncherTrackerOption.WATER) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                .background(palette.surfaceColor)
                .padding(10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column {
                Text(
                    text = trackerOption.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
                if (showSecondary) {
                    Text(stringResource(R.string.ui_details_masked_tap_to_view),
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        return
    }
    val (headline, subline, fraction) = when (trackerOption) {
        LauncherTrackerOption.WATER -> Triple(
            "${sample.hydrationCount * sample.cupSizeMl} ml",
            "${sample.hydrationCount}/${sample.hydrationTarget} cups (${sample.cupSizeMl}ml)",
            sample.hydrationCount / sample.hydrationTarget.toFloat()
        )
        LauncherTrackerOption.MOOD -> Triple(
            "${`in`.evorez.executing.domain.model.MoodEmojis.emojiFor(sample.moodScore)} ${`in`.evorez.executing.domain.model.MoodEmojis.labelFor(sample.moodScore)}",
            "Steady & focused",
            sample.moodScore / 5f
        )
        LauncherTrackerOption.SLEEP -> Triple(
            "${sample.sleepHours} hrs",
            "Target 8.0 hrs",
            (sample.sleepHours / 8.0).toFloat()
        )
        LauncherTrackerOption.ENERGY -> Triple(
            "${sample.energyScore}/5",
            "Morning energy check",
            sample.energyScore / 5f
        )
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (trackerOption == LauncherTrackerOption.WATER && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
            ComposeHydrationVessel(fraction = fraction, palette = palette, width = 34.dp, height = 54.dp)
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 18.sp else 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary,
                maxLines = 1
            )
            if (showSecondary) {
                Text(
                    text = subline,
                    fontSize = 10.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (sizeTier == LauncherWidgetSizeTier.STANDARD_4X2) {
                Spacer(Modifier.height(6.dp))
                ComposeLinearBar(fraction, palette)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                .background(palette.accent)
                .padding(horizontal = 9.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (trackerOption == LauncherTrackerOption.WATER) "+Cup" else "+Log",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent
            )
        }
    }
}

@Composable
private fun PreviewWeeklyActivity(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    isDetailed: Boolean,
    showSecondary: Boolean
) {
    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${sample.weeklyRatePct}% weekly momentum",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
            if (showSecondary) {
                Text(stringResource(R.string.a11y_today),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
            }
        }
        ComposeMiniWeekBars(
            fractions = sample.weekFractions,
            palette = palette,
            height = when (sizeTier) {
                LauncherWidgetSizeTier.WIDE_4X1 -> 24.dp
                LauncherWidgetSizeTier.EXPANDED_4X4 -> 92.dp
                else -> 48.dp
            }
        )
        if ((isDetailed || sizeTier != LauncherWidgetSizeTier.WIDE_4X1) && showSecondary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                dayLabels.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (idx == 5) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == 5) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewStreakWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean,
    centered: Boolean
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocalFireDepartment, null, tint = palette.warning, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${sample.currentStreak} days",
                    fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 18.sp else 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
            if (showSecondary) {
                Text(
                    text = "Best ${sample.bestStreak}d • ${sample.consistency30Pct}% 30d",
                    fontSize = 10.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            PreviewPill("${sample.consistency30Pct}%", palette.accentSoft, palette.accent)
        }
    }
}

@Composable
private fun PreviewRankRewardsWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean
) {
    val rank = sample.rank
    val nextRank = sample.nextRank
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DisciplineRankBadge(
            rank = rank,
            size = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 38.dp else 50.dp,
            liteMode = palette.liteMode,
            reduceMotion = true,
            showMaxAuraEffect = false
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rank.title,
                fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSecondary) {
                if (nextRank != null && sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
                    Text(
                        text = "${sample.remainingDaysToNextRank}d to ${nextRank.title}",
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    ComposeLinearBar(0.73f, palette)
                } else {
                    Text(
                        text = "${sample.genuineQualifyingDays} days",
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewGoalsWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    goalTitle: String,
    hideSensitive: Boolean,
    showSecondary: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Flag, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (hideSensitive) "Active Goal" else goalTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${sample.goalProgressPct}%",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.accent
            )
        }
        ComposeLinearBar(sample.goalProgressPct / 100f, palette)
        if (sizeTier != LauncherWidgetSizeTier.WIDE_4X1 && showSecondary) {
            Text(
                text = if (hideSensitive) "Milestone locked for privacy" else "Next: ${sample.goalNextMilestone}",
                fontSize = 10.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreviewDisciplineHeatmapWidget(
    palette: LauncherWidgetPalette,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean
) {
    val cells = remember {
        listOf(
            0.2f, 0.8f, 0.5f, 1.0f, 0.9f, 0.4f, 0.7f,
            0.9f, 1.0f, 0.6f, 0.0f, 0.8f, 1.0f, 0.85f,
            0.5f, 0.9f, 1.0f, 0.7f, 0.95f, 0.6f, 0.9f,
            1.0f, 0.8f, 0.9f, 1.0f, 0.75f, 0.9f, 1.0f
        )
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (showSecondary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_discipline_heatmap),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "${sample.consistency30Pct}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            cells.chunked(7).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    row.forEach { frac ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        frac <= 0.01f -> palette.trackBg
                                        frac < 0.45f -> palette.accent.copy(alpha = 0.35f)
                                        frac < 0.80f -> palette.accent.copy(alpha = 0.68f)
                                        else -> palette.accent
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewCalendarTimeline(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    hideSensitive: Boolean,
    isMultiDay: Boolean
) {
    val maxRows = when (sizeTier) {
        LauncherWidgetSizeTier.WIDE_4X1 -> 1
        LauncherWidgetSizeTier.SQUARE_2X2 -> 2
        LauncherWidgetSizeTier.STANDARD_4X2 -> 2
        else -> 3
    }
    if (hideSensitive) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                .background(palette.surfaceColor)
                .padding(10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "${sample.sampleSchedule.size} scheduled items today",
                fontSize = 12.sp,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            sample.sampleSchedule.take(maxRows).forEachIndexed { idx, (time, title, done) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                        .background(palette.surfaceColor)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 16.dp)
                            .clip(CircleShape)
                            .background(if (done) palette.success else palette.accent)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (isMultiDay && idx > 0) "Tomorrow" else time,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewQuickActionsWidget(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    actionIds: List<String>
) {
    val actions = actionIds.mapNotNull { LauncherQuickActionOption.fromId(it) }
        .ifEmpty { LauncherQuickActionOption.DEFAULT_IDS.mapNotNull { LauncherQuickActionOption.fromId(it) } }
        .take(if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 2 else 4)

    val iconFor: (LauncherQuickActionOption) -> ImageVector = { opt ->
        when (opt) {
            LauncherQuickActionOption.ADD_TASK -> Icons.Outlined.Add
            LauncherQuickActionOption.START_FOCUS -> Icons.Outlined.Timer
            LauncherQuickActionOption.LOG_WATER -> Icons.Outlined.WaterDrop
            LauncherQuickActionOption.OPEN_JOURNAL -> Icons.Outlined.EditNote
            LauncherQuickActionOption.OPEN_CALENDAR -> Icons.Outlined.CalendarMonth
        }
    }

    if (sizeTier == LauncherWidgetSizeTier.SQUARE_2X2 && actions.size >= 3) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            actions.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    pair.forEach { action ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                                .background(palette.surfaceColor),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(iconFor(action), null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(action.shortLabel, fontSize = 9.sp, color = palette.textPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(palette.innerRadiusDp.dp))
                        .background(palette.surfaceColor)
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(iconFor(action), null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = action.shortLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewMonthlyConsistency(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean,
    centered: Boolean
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = "${sample.consistency30Pct}%",
                fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 20.sp else 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            if (showSecondary) {
                Text(
                    text = "30-day rate • ${sample.currentStreak}d streak",
                    fontSize = 10.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1) {
            ComposeRing(sample.consistency30Pct / 100f, palette, 46.dp, "${sample.consistency30Pct}%")
        }
    }
}

@Composable
private fun PreviewJournalIntention(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    hideSensitive: Boolean,
    isIntention: Boolean,
    showSecondary: Boolean,
    centered: Boolean
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start
        ) {
            Icon(
                imageVector = if (hideSensitive) Icons.Outlined.Lock else Icons.Outlined.Book,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
                Text(
                    text = when {
                        hideSensitive -> "Private Reflection"
                        isIntention -> "Finish key priority before noon"
                        else -> "Capture today's debrief"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
                    Text(
                        text = if (hideSensitive) "Tap to open locked journal" else "Tap to write entry",
                        fontSize = 10.sp,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewPeakWindow(
    palette: LauncherWidgetPalette,
    sizeTier: LauncherWidgetSizeTier,
    sample: LauncherWidgetPreviewSamples.SyntheticPreviewState,
    showSecondary: Boolean,
    centered: Boolean
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (showSecondary) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.NotificationsActive, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.ui_peak_window), fontSize = 10.sp, color = palette.textSecondary, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = sample.bestTimeLabel,
            fontSize = if (sizeTier == LauncherWidgetSizeTier.COMPACT_2X1) 15.sp else 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            maxLines = 1
        )
        if (sizeTier != LauncherWidgetSizeTier.COMPACT_2X1 && showSecondary) {
            Text(stringResource(R.string.ui_based_on_recent_completions),
                fontSize = 10.sp,
                color = palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PreviewPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
    }
}

@Composable
private fun ComposeLinearBar(fraction: Float, palette: LauncherWidgetPalette) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (palette.edition == AppEdition.MOCHI) 8.dp else 6.dp)
            .clip(RoundedCornerShape(if (palette.edition == AppEdition.VERTEX) 2.dp else 999.dp))
            .background(palette.trackBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(if (palette.edition == AppEdition.VERTEX) 2.dp else 999.dp))
                .background(palette.accent)
        )
    }
}

@Composable
private fun ComposeRing(
    fraction: Float,
    palette: LauncherWidgetPalette,
    size: Dp,
    label: String
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = this.size.minDimension * if (palette.edition == AppEdition.MOCHI) 0.14f else 0.12f
            val cap = if (palette.edition == AppEdition.VERTEX) StrokeCap.Butt else StrokeCap.Round
            if (palette.edition == AppEdition.LUMINA) {
                drawArc(
                    color = palette.trackBg,
                    startAngle = 150f,
                    sweepAngle = 240f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
                drawArc(
                    color = palette.accent,
                    startAngle = 150f,
                    sweepAngle = 240f * clamped,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
            } else {
                drawArc(
                    color = palette.trackBg,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
                if (palette.edition == AppEdition.VERTEX) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val rOut = this.size.minDimension / 2f
                    val rIn = rOut - strokePx * 0.45f
                    for (step in 0 until 12) {
                        val a = (step * 30.0) * PI / 180.0
                        drawLine(
                            color = palette.borderColor,
                            start = Offset((cx + rIn * cos(a)).toFloat(), (cy + rIn * sin(a)).toFloat()),
                            end = Offset((cx + rOut * cos(a)).toFloat(), (cy + rOut * sin(a)).toFloat()),
                            strokeWidth = 1.5f
                        )
                    }
                }
                drawArc(
                    color = palette.accent,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = cap)
                )
            }
        }
        Text(
            text = label,
            fontSize = if (size < 46.dp) 10.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun ComposeHydrationVessel(
    fraction: Float,
    palette: LauncherWidgetPalette,
    width: Dp,
    height: Dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val top = h * 0.16f
        val corner = w * if (palette.edition == AppEdition.VERTEX) 0.12f else 0.24f
        drawRoundRect(
            color = palette.borderColor,
            topLeft = Offset(w * 0.32f, h * 0.04f),
            size = Size(w * 0.36f, h * 0.10f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = palette.trackBg,
            topLeft = Offset(pad, top),
            size = Size(w - pad * 2, h - top - 4f),
            cornerRadius = CornerRadius(corner, corner)
        )
        if (clamped > 0f) {
            val fillH = (h - top - 4f) * clamped
            val fillTop = (h - 4f) - fillH
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.85f),
                topLeft = Offset(pad, fillTop),
                size = Size(w - pad * 2, fillH),
                cornerRadius = CornerRadius(corner * 0.6f, corner * 0.6f)
            )
        }
    }
}

@Composable
private fun ComposeMiniWeekBars(
    fractions: List<Float>,
    palette: LauncherWidgetPalette,
    height: Dp
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val count = 7
        val slotW = this.size.width / count
        val barW = (slotW * 0.46f).coerceAtLeast(6f)
        val corner = if (palette.edition == AppEdition.VERTEX) 3f else barW / 2f
        val maxH = this.size.height * 0.92f
        for (i in 0 until count) {
            val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val left = i * slotW + (slotW - barW) / 2f
            drawRoundRect(
                color = palette.trackBg,
                topLeft = Offset(left, this.size.height - maxH),
                size = Size(barW, maxH),
                cornerRadius = CornerRadius(corner, corner)
            )
            val h = (maxH * f).coerceAtLeast(if (f > 0f) barW else 0f)
            if (h > 0f) {
                drawRoundRect(
                    color = if (i == 5) palette.accent else palette.accent.copy(alpha = 0.62f),
                    topLeft = Offset(left, this.size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(corner, corner)
                )
            }
        }
        if (palette.edition == AppEdition.LUMINA) {
            val path = Path()
            for (i in 0 until count) {
                val f = fractions.getOrElse(i) { 0f }.coerceIn(0f, 1f)
                val x = i * slotW + slotW / 2f
                val y = this.size.height - maxH * f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = palette.textPrimary.copy(alpha = 0.72f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
        }
    }
}

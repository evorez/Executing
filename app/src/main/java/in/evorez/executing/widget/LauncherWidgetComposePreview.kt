package `in`.evorez.executing.widget

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetKind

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
internal fun PreviewExecutionScore(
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
internal fun PreviewStatTrio(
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
internal fun PreviewChecklist(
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
internal fun PreviewFocusWidget(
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

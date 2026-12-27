package `in`.evorez.executing.widget

import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.ui.components.DisciplineRankBadge

/**
 * Pure Compose visual widget preview used by the Visual Widget Gallery (6B),
 * Widget Detail & Customization (6C), and Settings Installed Widgets list (6H).
 * Uses strictly synthetic or caller-supplied snapshot data without touching Room.
 */
@Composable
internal fun PreviewDailyProgress(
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
internal fun PreviewTrackerWidget(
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
internal fun PreviewWeeklyActivity(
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
internal fun PreviewStreakWidget(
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
internal fun PreviewRankRewardsWidget(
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
internal fun PreviewGoalsWidget(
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
internal fun PreviewDisciplineHeatmapWidget(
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
internal fun PreviewCalendarTimeline(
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
internal fun PreviewQuickActionsWidget(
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
internal fun PreviewMonthlyConsistency(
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
internal fun PreviewJournalIntention(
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
internal fun PreviewPeakWindow(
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
internal fun PreviewPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
    }
}

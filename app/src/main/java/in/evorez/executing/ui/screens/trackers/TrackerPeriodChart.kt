package `in`.evorez.executing.ui.screens.trackers

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingInteractiveProgressSlider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogEditionStyle
import `in`.evorez.executing.ui.components.pressScale
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

internal fun TrackerPeriodChart(
    tracker: PersonalTrackerEntity,
    logsByDate: Map<String, TrackerLogEntity>,
    anchorDate: LocalDate,
    period: TrackerChartPeriod,
    onRequestLog: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val isMood = tracker.key == "mood"

    val buckets: List<TrackerChartPoint> = remember(tracker.id, logsByDate, anchorDate, period) {
        when (period) {
            TrackerChartPeriod.DAILY -> {
                (6 downTo 0).map { offset ->
                    val d = anchorDate.minusDays(offset.toLong())
                    val lbl = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    val full = d.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                    TrackerChartPoint(lbl, full, logsByDate[d.toString()]?.value)
                }
            }
            TrackerChartPeriod.WEEKLY -> {
                (7 downTo 0).map { w ->
                    val end = anchorDate.minusWeeks(w.toLong())
                    val start = end.minusDays(6)
                    val vals = (0..6).mapNotNull { logsByDate[start.plusDays(it.toLong()).toString()]?.value }
                    val fmt = DateTimeFormatter.ofPattern("d MMM")
                    TrackerChartPoint(
                        shortLabel = "W${8 - w}",
                        detailLabel = "${start.format(fmt)} – ${end.format(fmt)}",
                        value = vals.takeIf { it.isNotEmpty() }?.average()
                    )
                }
            }
            TrackerChartPeriod.MONTHLY -> {
                val ym = YearMonth.from(anchorDate)
                (1..ym.lengthOfMonth()).map { day ->
                    val d = ym.atDay(day)
                    TrackerChartPoint(
                        shortLabel = day.toString(),
                        detailLabel = d.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                        value = logsByDate[d.toString()]?.value
                    )
                }
            }
            TrackerChartPeriod.YEARLY -> {
                val y = anchorDate.year
                (1..12).map { m ->
                    val ym = YearMonth.of(y, m)
                    val vals = (1..ym.lengthOfMonth()).mapNotNull { logsByDate[ym.atDay(it).toString()]?.value }
                    TrackerChartPoint(
                        shortLabel = ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        detailLabel = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        value = vals.takeIf { it.isNotEmpty() }?.average()
                    )
                }
            }
        }
    }

    var inspectedIdx by remember(tracker.id, anchorDate, period) { mutableStateOf<Int?>(null) }

    val recordedValues = buckets.mapNotNull { it.value }
    val avg = recordedValues.takeIf { it.isNotEmpty() }?.average()
    val summary = if (avg == null) {
        null
    } else if (isMood) {
        "Avg ${MoodEmojis.emojiFor(avg.roundToInt())} · ${recordedValues.size}/${buckets.size} recorded"
    } else {
        val unitLabel = if (tracker.unit.isNotBlank()) " ${tracker.unit}" else ""
        "Avg ${formatTrackerNumber(avg)}$unitLabel · ${recordedValues.size}/${buckets.size} recorded"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${period.label.uppercase()} TREND", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
            }
        }

        if (recordedValues.isEmpty()) {
            Text(
                text = "No entries in ${period.label.lowercase()} view",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceRecessed)
                    .clickable(onClick = onRequestLog)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        } else {
            val range = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val targetText = when {
                    isMood -> "Mood emojis"
                    tracker.dailyTarget != null -> "Target ${formatTrackerNumber(tracker.dailyTarget!!)} ${tracker.unit}".trim()
                    else -> "Scale ${formatTrackerNumber(tracker.minScale)}–${formatTrackerNumber(tracker.maxScale)}"
                }
                Text(targetText, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Text(stringResource(R.string.ui_tap_bar_dot_to_inspect), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            val count = buckets.size.coerceAtLeast(1)
                            val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                            haptics.calendarSelect()
                            inspectedIdx = if (inspectedIdx == idx) null else idx
                        }
                    }
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val gap = if (count > 16) 2.5.dp.toPx() else 6.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())

                // Dashed target line when dailyTarget is configured
                tracker.dailyTarget?.let { target ->
                    val tFrac = ((target - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                    val y = size.height * (1f - tFrac)
                    drawLine(
                        color = colors.accent.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                // For mood/discrete trackers, connect ONLY adjacent recorded entries (never interpolate missing days)
                if (isMood) {
                    var prevCenter: Offset? = null
                    var prevIdx = -2
                    buckets.forEachIndexed { idx, pt ->
                        val v = pt.value
                        if (v == null) {
                            prevCenter = null
                        } else {
                            val x = idx * (barW + gap) + barW * 0.5f
                            val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                            val cy = size.height * (1f - norm).coerceIn(0.14f, 0.86f)
                            val curCenter = Offset(x, cy)
                            if (prevCenter != null && prevIdx == idx - 1) {
                                drawLine(
                                    color = colors.accent.copy(alpha = 0.45f),
                                    start = prevCenter!!,
                                    end = curCenter,
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                            prevCenter = curCenter
                            prevIdx = idx
                        }
                    }
                }

                buckets.forEachIndexed { idx, pt ->
                    val v = pt.value
                    val x = idx * (barW + gap)
                    val selected = inspectedIdx == idx
                    if (v == null) {
                        // Subtle baseline tick for unrecorded days (never drawn as 0 value!)
                        drawRoundRect(
                            color = if (selected) colors.textSecondary else colors.surfaceMuted.copy(alpha = 0.65f),
                            topLeft = Offset(x, size.height - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    } else if (isMood) {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                        val cy = size.height * (1f - norm).coerceIn(0.14f, 0.86f)
                        val radius = (barW * 0.24f).coerceIn(4.dp.toPx(), 6.5.dp.toPx())
                        drawCircle(
                            color = if (selected) colors.textPrimary else colors.accent,
                            radius = if (selected) radius * 1.25f else radius,
                            center = Offset(x + barW * 0.5f, cy)
                        )
                    } else {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0.10f, 1f)
                        val h = size.height * norm
                        val metTarget = tracker.dailyTarget?.let { v >= it } ?: true
                        drawRoundRect(
                            color = when {
                                selected -> colors.textPrimary
                                metTarget -> colors.accent
                                else -> colors.accent.copy(alpha = 0.6f)
                            },
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            if (buckets.size <= 12) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    buckets.forEachIndexed { idx, pt ->
                        Text(
                            text = pt.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inspectedIdx == idx) colors.accent else colors.textTertiary
                        )
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("1", "8", "15", "22", "${buckets.size}").forEach { lbl ->
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }

            inspectedIdx?.let { idx ->
                buckets.getOrNull(idx)?.let { pt ->
                    val valLabel = pt.value?.let { v ->
                        if (isMood) {
                            MoodEmojis.emojiFor(v.roundToInt())
                        } else {
                            "${formatTrackerNumber(v)} ${tracker.unit}".trim()
                        }
                    } ?: "Not recorded"
                    Text(
                        text = "${pt.detailLabel} · $valLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.accent
                    )
                }
            }
        }
    }
}

internal fun formatTrackerNumber(v: Double): String {
    return "%.2f".format(v).trimEnd('0').trimEnd('.')
}

@Composable
internal fun StepCircleButton(
    label: String,
    contentDesc: String = label,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .pressScale(interactionSource, targetScale = 0.90f)
                .clip(CircleShape)
                .background(colors.surface)
                .border(ExecutingBorders.hairline, colors.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        }
    }
}

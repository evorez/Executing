package `in`.evorez.executing.ui.screens.focus

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusAnalyticsEngine
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.entitlement.FocusPremiumPolicy
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusCompletionSummary
import `in`.evorez.executing.domain.model.FocusHeatmapCell
import `in`.evorez.executing.domain.model.FocusHeatmapRange
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTipCard
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryTourSheet
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

@androidx.compose.runtime.Immutable
internal fun FocusCalendarHeatmapCard(
    sessions: List<FocusSessionEntity>,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    dailyGoalMinutes: Int
) {
    val colors = ExecutingTheme.colors
    var selectedRange by rememberSaveable { mutableStateOf(FocusHeatmapRange.WEEKS_12) }
    var selectedDateIso by rememberSaveable { mutableStateOf<String?>(null) }

    val cells = remember(sessions, today, selectedRange, firstDayOfWeek, dailyGoalMinutes) {
        FocusAnalyticsEngine.buildHeatmapCells(
            sessions = sessions,
            today = today,
            range = selectedRange,
            firstDayOfWeek = firstDayOfWeek,
            dailyGoalMinutes = dailyGoalMinutes
        )
    }
    val weeksCount = selectedRange.weeks.coerceAtLeast(1)
    val density = LocalDensity.current
    val cellSize = 14.dp
    val cellGap = 4.dp
    val cellSizePx = with(density) { cellSize.toPx() }
    val cellGapPx = with(density) { cellGap.toPx() }
    val stepPx = cellSizePx + cellGapPx
    val canvasWidthDp = ((cellSize + cellGap) * weeksCount)
    val canvasHeightDp = ((cellSize + cellGap) * 7)
    val scrollState = rememberScrollState()

    val selectedCell = cells.firstOrNull { it.dateIso == selectedDateIso }
    val selectedDaySessions = remember(sessions, selectedDateIso) {
        val iso = selectedDateIso ?: return@remember emptyList()
        sessions.filter { it.dateIso == iso && it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }
    }

    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_focus_calendar_heatmap),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FocusHeatmapRange.entries.forEach { r ->
                        ExecutingPillChip(
                            label = r.label,
                            selected = selectedRange == r,
                            onClick = { selectedRange = r }
                        )
                    }
                }
            }

            if (sessions.none { it.phase == FocusSessionPhase.WORK && it.elapsedSeconds > 0 }) {
                Text(stringResource(R.string.ui_no_focus_sessions_logged_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
                    (0..6).forEach { row ->
                        val day = firstDayOfWeek.plus(row.toLong())
                        Box(
                            modifier = Modifier.height(cellSize),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = day.name.take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState)
                ) {
                    Canvas(
                        modifier = Modifier
                            .width(canvasWidthDp)
                            .height(canvasHeightDp)
                            .pointerInput(cells, weeksCount) {
                                detectTapGestures { offset ->
                                    val col = (offset.x / stepPx).toInt().coerceIn(0, weeksCount - 1)
                                    val row = (offset.y / stepPx).toInt().coerceIn(0, 6)
                                    val idx = col * 7 + row
                                    val tapped = cells.getOrNull(idx)
                                    if (tapped != null && !tapped.isFuture) {
                                        selectedDateIso = if (selectedDateIso == tapped.dateIso) null else tapped.dateIso
                                    }
                                }
                            }
                    ) {
                        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        cells.forEachIndexed { idx, cell ->
                            val col = idx / 7
                            val row = idx % 7
                            val x = col * stepPx
                            val y = row * stepPx
                            val fill = when {
                                cell.isFuture -> colors.surfaceMuted.copy(alpha = 0.25f)
                                cell.intensity <= 0f -> colors.surfaceMuted
                                cell.intensity < 0.35f -> colors.accent.copy(alpha = 0.30f)
                                cell.intensity < 0.65f -> colors.accent.copy(alpha = 0.58f)
                                cell.intensity < 0.90f -> colors.accent.copy(alpha = 0.82f)
                                else -> colors.accent
                            }
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(x, y),
                                size = Size(cellSizePx, cellSizePx),
                                cornerRadius = corner
                            )
                            if (cell.dateIso == selectedDateIso) {
                                drawRoundRect(
                                    color = colors.textPrimary,
                                    topLeft = Offset(x, y),
                                    size = Size(cellSizePx, cellSizePx),
                                    cornerRadius = corner,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_less), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Spacer(Modifier.width(6.dp))
                listOf(0f, 0.30f, 0.58f, 0.82f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (alpha == 0f) colors.surfaceMuted else colors.accent.copy(alpha = alpha))
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.a11y_more), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            }

            if (selectedCell != null) {
                ExecutingHairlineDivider()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${selectedCell.dateIso} · ${selectedCell.minutes}m focused (${selectedCell.completedCount}/${selectedCell.sessionCount} completed)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent
                    )
                    if (selectedDaySessions.isEmpty()) {
                        Text(stringResource(R.string.ui_no_logged_sessions_on_this_date), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        selectedDaySessions.take(5).forEach { s ->
                            val status = if (s.completed) "Completed" else "Saved early"
                            Text(
                                text = "• ${s.label.ifBlank { "Deep Focus" }} — ${(s.elapsedSeconds / 60).coerceAtLeast(1)}m ($status)",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ExecutingRadii.md),
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
        }
    }
}

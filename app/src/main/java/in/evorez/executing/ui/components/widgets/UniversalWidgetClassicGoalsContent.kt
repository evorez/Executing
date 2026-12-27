package `in`.evorez.executing.ui.components.widgets

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.TopPriorityItem
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.screens.aura.AuraCard
import `in`.evorez.executing.ui.screens.aura.LocalAuraColors
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.LocalLuminaColors
import `in`.evorez.executing.ui.screens.lumina.LuminaGlassCard
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.MochiClayCard
import `in`.evorez.executing.ui.screens.mochi.MochiClayCheckmark
import `in`.evorez.executing.ui.screens.mochi.MochiClayFlame3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayIcon3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayProgressBar
import `in`.evorez.executing.ui.screens.mochi.MochiClayTarget3D
import `in`.evorez.executing.ui.screens.mochi.MochiClayWeeklyChart
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.LocalNeonColors
import `in`.evorez.executing.ui.screens.neon.NeonGlassCard
import `in`.evorez.executing.ui.screens.neon.NeonProgressRing
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexGlassCard
import `in`.evorez.executing.ui.screens.vertex.VertexHeroRing
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

internal fun UniversalWidgetVertexNeonLuminaContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    showTitle: Boolean
) {
    when (widget.kind) {
        UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_score_pulse), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                    }
                    Text("${metrics.executionScore}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
                if (widget.style.graphStyle == WidgetGraphStyle.LINE) {
                    MomentumWaveCanvas(metrics.weekDayFractions, tokens, heightDp = if (compact) 32 else 44)
                } else {
                    Row(modifier = Modifier.fillMaxWidth().height(if (compact) 32.dp else 44.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                        metrics.weekDayFractions.forEach { frac ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(frac.coerceIn(0.14f, 1f))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(tokens.accent.copy(alpha = 0.35f + 0.65f * frac))
                            )
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.VERTEX_HERO_RING -> {
            val frac = if (metrics.totalTodayCount == 0) 0f else metrics.completedTodayCount.toFloat() / metrics.totalTodayCount.toFloat()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (renderEdition == AppEdition.VERTEX) {
                    VertexHeroRing(
                        progress = frac,
                        centerLabel = if (metrics.totalTodayCount == 0) "No Data" else "${metrics.completedTodayCount}/${metrics.totalTodayCount}",
                        subLabel = "${metrics.completionPct}%",
                        size = if (compact) 60.dp else 74.dp
                    )
                } else {
                    ExecutingProgressRing(
                        progress = frac,
                        centerLabel = "${metrics.completionPct}%",
                        size = if (compact) 58.dp else 70.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_target_lock), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text(
                        text = if (metrics.totalTodayCount == 0) "No tasks today" else "${(metrics.totalTodayCount - metrics.completedTodayCount).coerceAtLeast(0)} remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        UniversalWidgetKind.VERTEX_WEEK_STRIP,
        UniversalWidgetKind.NEON_WEEK_MATRIX -> {
            val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
            val labels = remember(firstDayOfWeek) {
                (0..6).map { offset ->
                    firstDayOfWeek.plus(offset.toLong())
                        .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Text(
                        text = if (widget.kind == UniversalWidgetKind.NEON_WEEK_MATRIX) "WEEKLY MATRIX" else "Tactical Week",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                        color = tokens.inkSecondary
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    metrics.weekDayFractions.forEachIndexed { idx, frac ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(labels.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (frac >= 0.99f) tokens.accent else if (frac > 0f) tokens.accentSoft else tokens.trackBg),
                                contentAlignment = Alignment.Center
                            ) {
                                if (frac >= 0.99f) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                } else if (frac > 0f) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(tokens.accent))
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.NEON_PROGRESS_BENTO -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (renderEdition == AppEdition.NEON) {
                    NeonProgressRing(
                        percent = metrics.completionPct,
                        subtitle = "DAILY",
                        size = if (compact) 76.dp else 94.dp,
                        strokeDp = 8.dp,
                        hasData = metrics.totalTodayCount > 0
                    )
                } else {
                    ExecutingProgressRing(
                        progress = metrics.completionPct / 100f,
                        centerLabel = "${metrics.completionPct}%",
                        size = if (compact) 70.dp else 86.dp,
                        strokeWidth = 7.dp,
                        progressColor = tokens.accent
                    )
                }
            }
        }

        UniversalWidgetKind.NEON_TELEMETRY_STACK -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showTitle) {
                    Text(stringResource(R.string.ui_telemetry), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.ui_score), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.executionScore}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.a11y_streak), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.bestStreak}d", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.flame)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.a11y_done), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.completedTodayCount}/${metrics.totalTodayCount}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.mint)
                }
            }
        }

        UniversalWidgetKind.LUMINA_ENERGY_CURVE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_energy_wave), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Text("${metrics.weeklyRatePercent}% avg", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                    }
                }
                if (widget.style.graphStyle == WidgetGraphStyle.BAR) {
                    Row(modifier = Modifier.fillMaxWidth().height(if (compact) 46.dp else 64.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                        metrics.weekDayFractions.forEach { frac ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(frac.coerceIn(0.12f, 1f))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Brush.verticalGradient(listOf(tokens.accent, tokens.sky)))
                            )
                        }
                    }
                } else {
                    MomentumWaveCanvas(metrics.weekDayFractions, tokens, heightDp = if (compact) 46 else 64)
                }
            }
        }

        UniversalWidgetKind.LUMINA_BEST_TIME -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    if (showTitle) {
                        Text(stringResource(R.string.ui_peak_window), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                Text(metrics.bestTimeLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                if (!compact) {
                    Text(stringResource(R.string.ui_optimal_focus_cadence), style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                }
            }
        }

        UniversalWidgetKind.LUMINA_SUNRISE_RING -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_sunrise_momentum), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text("${metrics.completedTodayCount} of ${metrics.totalTodayCount} completed", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                }
                ExecutingProgressRing(
                    progress = metrics.completionPct / 100f,
                    centerLabel = "${metrics.completionPct}%",
                    size = if (compact) 52.dp else 64.dp,
                    strokeWidth = 6.dp,
                    progressColor = tokens.accent
                )
            }
        }

        else -> Unit
    }
}

@Composable
internal fun UniversalWidgetClassicGoalsContent(
    widget: UniversalWidgetInstance,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenGoals: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Text(stringResource(R.string.ui_quick_actions), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                }
                if (widget.size == UniversalWidgetSize.SMALL || widget.size == UniversalWidgetSize.MEDIUM) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuickActionTile("Focus", Icons.Outlined.PlayArrow, tokens, Modifier.weight(1f), onOpenFocus)
                            QuickActionTile("Habits", Icons.Outlined.CheckCircle, tokens, Modifier.weight(1f), onOpenHabits)
                        }
                        if (!compact) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QuickActionTile("Water", Icons.Outlined.WaterDrop, tokens, Modifier.weight(1f), onLogHydration)
                                QuickActionTile("Goals", Icons.Outlined.Flag, tokens, Modifier.weight(1f), onOpenGoals)
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickActionTile("Focus", Icons.Outlined.PlayArrow, tokens, Modifier.weight(1f), onOpenFocus)
                        QuickActionTile("Habits", Icons.Outlined.CheckCircle, tokens, Modifier.weight(1f), onOpenHabits)
                        QuickActionTile("Water", Icons.Outlined.WaterDrop, tokens, Modifier.weight(1f), onLogHydration)
                        QuickActionTile("Goals", Icons.Outlined.Flag, tokens, Modifier.weight(1f), onOpenGoals)
                    }
                }
            }
        }

        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showTitle) {
                        Text(stringResource(R.string.ui_monthly_consistency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text(stringResource(R.string.ui_last_30_days_execution_rate), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                }
                Text("${metrics.consistency30Pct}%", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
            }
        }

        UniversalWidgetKind.CLASSIC_TODAY_INTENTION -> {
            val intention = data.settings.todayIntention.takeIf {
                it.isNotBlank() && data.settings.todayIntentionDateIso == metrics.todayIso
            } ?: "Less intention. More execution."
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (showTitle) {
                    Text(stringResource(R.string.ui_today_s_intention), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                }
                Text(intention, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }

        UniversalWidgetKind.GOALS_PROGRESS -> {
            val activeGoals = remember(data.goals) {
                data.goals.filter { !it.isArchived && !it.isCompleted }
            }
            val limit = if (expandedTall) 4 else if (compact) 1 else 2
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.ui_active_goals), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Text("${activeGoals.size}", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                    }
                }
                if (activeGoals.isEmpty()) {
                    Text(stringResource(R.string.ui_create_a_goal_to_track_target_milestones_here), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                } else {
                    activeGoals.take(limit).forEach { goal ->
                        val target = goal.targetValue?.takeIf { it > 0.0 } ?: 100.0
                        val frac = (goal.currentValue / target).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(goal.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${(frac * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)).background(tokens.trackBg)) {
                                Box(modifier = Modifier.fillMaxWidth(frac.coerceIn(0.04f, 1f)).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(tokens.accent))
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.JOURNAL_REFLECTION -> {
            val todayJournals = remember(data.journalEntries, metrics.todayIso) {
                data.journalEntries.filter { it.dateIso == metrics.todayIso }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_journal_reflection), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Text("${todayJournals.size} today", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                    }
                }
                if (data.settings.canShowJournalPreviews() && !data.settings.hideSensitiveWidgets && todayJournals.isNotEmpty()) {
                    Text(
                        text = todayJournals.first().content,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkPrimary,
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (todayJournals.isNotEmpty()) {
                    Text(
                        text = if (data.settings.appLockEnabled) "${todayJournals.size} protected reflection(s)" else "${todayJournals.size} reflection saved today",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                } else {
                    Text(stringResource(R.string.ui_no_reflection_logged_yet_today), style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                }
            }
        }

        UniversalWidgetKind.STREAK_REWARDS_BADGE -> {
            val rankState = data.rankingState
            val rankTitle = rankState?.highestEarnedRank?.title ?: "UNRANKED"
            val nextRankTitle = rankState?.nextRank?.title ?: "MAX"
            val progress = rankState?.progressToNextRank ?: 0f
            val daysLeft = rankState?.daysRemainingToNextRank ?: 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                        Text(rankTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                    }
                    Text("${metrics.bestStreak}d streak", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.flame)
                }
                if (!compact) {
                    Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)).background(tokens.trackBg)) {
                        Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0.04f, 1f)).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(tokens.accent))
                    }
                    Text(
                        text = if (rankState?.nextRank != null) "$daysLeft days to $nextRankTitle" else "All discipline ranks unlocked",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        UniversalWidgetKind.VS_PAST_YOU -> {
            val comparison = remember(metrics.today, data.allHabits, data.allLogs, data.focusSessions) {
                `in`.evorez.executing.domain.engine.VsPastYouEngine.compare(
                    period = `in`.evorez.executing.domain.engine.VsPastYouPeriod.ROLLING_7_DAYS,
                    allHabits = data.allHabits,
                    allLogs = data.allLogs,
                    focusSessions = data.focusSessions,
                    firstDayOfWeek = data.settings.resolvedFirstDayOfWeek(),
                    today = metrics.today
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ui_vs_past_you_7d),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
                if (!comparison.hasSufficientData) {
                    Text(
                        text = comparison.insufficientMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                } else {
                    comparison.metrics.take(3).forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(m.label, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                            Text(
                                text = "${m.currentFormatted} (${m.deltaLabel})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.DISCIPLINE_HEATMAP -> {
            val heatFractions = remember(metrics.today, data.activeHabits, data.allLogs) {
                val logsByDate = data.allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
                (27 downTo 0).map { offset ->
                    val d = metrics.today.minusDays(offset.toLong())
                    val dLogs = logsByDate[d.toString()].orEmpty()
                    val scheduled = data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                    if (scheduled.isEmpty()) 0f
                    else {
                        val done = scheduled.count { h ->
                            HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], metrics.today) == HabitDayState.COMPLETED
                        }
                        done.toFloat() / scheduled.size.toFloat()
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_discipline_heatmap), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Text("${metrics.consistency30Pct}% 30d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.accent)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    heatFractions.chunked(7).forEach { weekRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekRow.forEach { frac ->
                                val cellColor = when {
                                    frac <= 0.01f -> tokens.trackBg
                                    frac < 0.45f -> tokens.accent.copy(alpha = 0.34f)
                                    frac < 0.80f -> tokens.accent.copy(alpha = 0.68f)
                                    else -> tokens.accent
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (compact) 11.dp else 14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cellColor)
                                )
                            }
                        }
                    }
                }
            }
        }
        else -> Unit
    }
}

@Composable
internal fun MomentumWaveCanvas(
    fractions: List<Float>,
    tokens: WidgetSurfaceTokens,
    heightDp: Int
) {
    Canvas(modifier = Modifier.fillMaxWidth().height(heightDp.dp)) {
        val pts = fractions.ifEmpty { listOf(0.3f, 0.5f, 0.7f) }
        val stepX = if (pts.size <= 1) size.width else size.width / (pts.size - 1)
        val path = Path()
        pts.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - (v.coerceIn(0.08f, 1f) * size.height * 0.82f) - size.height * 0.08f
            if (idx == 0) path.moveTo(x, y) else {
                val prevX = (idx - 1) * stepX
                val prevY = size.height - (pts[idx - 1].coerceIn(0.08f, 1f) * size.height * 0.82f) - size.height * 0.08f
                val midX = (prevX + x) / 2f
                path.cubicTo(midX, prevY, midX, y, x, y)
            }
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(tokens.accentDeep, tokens.accent, tokens.sky)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun MiniMetricCol(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    label: String,
    tokens: WidgetSurfaceTokens,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.trackBg)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary, maxLines = 1)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary, maxLines = 1)
    }
}

@Composable
internal fun QuickActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tokens: WidgetSurfaceTokens,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.trackBg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tokens.accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary, maxLines = 1)
    }
}

@Composable
internal fun WidgetActionPill(
    label: String,
    bg: Color,
    ink: Color,
    borderColor: Color = Color.Transparent,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null,
        shadowElevation = 0.dp,
        modifier = Modifier
            .defaultMinSize(minWidth = 46.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(13.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ink,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

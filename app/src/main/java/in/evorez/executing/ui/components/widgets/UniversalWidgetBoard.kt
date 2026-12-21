package `in`.evorez.executing.ui.components.widgets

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

data class UniversalWidgetBoardData(
    val settings: AppSettings,
    val activeHabits: List<HabitEntity>,
    val allHabits: List<HabitEntity> = activeHabits,
    val allLogs: List<HabitLogEntity>,
    val allTasks: List<TaskEntity> = emptyList(),
    val allBlocks: List<PlannerBlockEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val trackers: List<PersonalTrackerEntity> = emptyList(),
    val trackerLogs: List<TrackerLogEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val rankingState: DisciplineRankingState? = null,
    val today: LocalDate = LocalDate.now(),
    val precomputedMetrics: ComputedBoardMetrics? = null
)

data class ComputedBoardMetrics(
    val today: LocalDate,
    val todayIso: String,
    val todayLogsMap: Map<Long, HabitLogEntity>,
    val scheduledToday: List<HabitEntity>,
    val completedTodayCount: Int,
    val totalTodayCount: Int,
    val completionPct: Int,
    val bestStreak: Int,
    val consistency30Pct: Int,
    val executionScore: Int,
    val scoreDelta: Int,
    val weekDayFractions: List<Float>,
    val weeklyRatePercent: Int,
    val weekDelta: Int,
    val hydrationCount: Int,
    val hydrationTarget: Int,
    val bestTimeLabel: String
)

internal data class WidgetSurfaceTokens(
    val surface: Color,
    val border: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val trackBg: Color,
    val mint: Color,
    val mintSoft: Color,
    val flame: Color,
    val flameSoft: Color,
    val sky: Color,
    val danger: Color
)

@Composable
internal fun rememberComputedMetrics(data: UniversalWidgetBoardData): ComputedBoardMetrics {
    data.precomputedMetrics?.let { return it }
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val logsByDate = remember(data.allLogs) { data.allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(data.allLogs) { data.allLogs.groupBy { it.habitId } }
    val todayLogsMap = remember(logsByDate, todayIso) {
        logsByDate[todayIso].orEmpty().associateBy { it.habitId }
    }
    val scheduledToday = remember(data.allHabits, todayLogsMap, today) {
        HabitScheduleEngine.habitsForDate(data.allHabits, todayLogsMap, today)
    }
    val completedToday = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday.count { h ->
            HabitScheduleEngine.resolveDayState(h, today, todayLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val totalToday = scheduledToday.size
    val completionPct = if (totalToday == 0) 0 else (completedToday * 100 / totalToday)
    val bestStreak = remember(
        data.activeHabits,
        logsByHabit,
        today,
        data.settings.streakRescuedDateIsos,
        data.settings.streakProtectionHistoryJson
    ) {
        data.activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, data.settings).currentStreak
        } ?: 0
    }
    val consistency30 = remember(data.allHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.allHabits, data.allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }
    val todayTasks = remember(data.allTasks, todayIso) {
        data.allTasks.filter { it.dateIso == todayIso }
    }
    val executionScore = remember(
        data.allHabits,
        todayLogsMap,
        todayTasks,
        data.journalEntries,
        data.trackerLogs,
        today,
        todayIso,
        data.settings.scoreWeights,
        completionPct
    ) {
        ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = data.allHabits,
            logsForDate = todayLogsMap.values.toList(),
            tasksForDate = todayTasks,
            journalEntriesForDate = data.journalEntries.filter { it.dateIso == todayIso },
            trackerLogsForDate = data.trackerLogs.filter { it.dateIso == todayIso },
            weights = data.settings.scoreWeights,
            today = today
        ).totalScore ?: completionPct
    }
    val firstDayOfWeek = data.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val weekFractions = remember(data.allHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = logsByDate[d.toString()].orEmpty().associateBy { it.habitId }
            val dSched = HabitScheduleEngine.habitsForDate(data.allHabits, dLogs, d)
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekRate = remember(data.allHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.allHabits, data.allLogs, today.minusDays(6), today, today).ratePercent ?: 0
    }
    val prevWeekRate = remember(data.allHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.allHabits, data.allLogs, today.minusDays(13), today.minusDays(7), today).ratePercent ?: 0
    }
    val weekDelta = thisWeekRate - prevWeekRate
    val waterTracker = remember(data.trackers) {
        data.trackers.firstOrNull { it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true) }
            ?: data.trackers.firstOrNull()
    }
    val hydrationCount = remember(waterTracker, data.trackerLogs, todayIso) {
        if (waterTracker == null) 0
        else data.trackerLogs.firstOrNull { it.trackerId == waterTracker.id && it.dateIso == todayIso }?.value?.toInt() ?: 0
    }
    val bestTimeLabel = remember(data.allHabits, data.allLogs, data.focusSessions) {
        ExecutionStatsCalculator.computeBestTimeWindow(data.allHabits, data.allLogs, data.focusSessions) ?: "Building"
    }
    return ComputedBoardMetrics(
        today = today,
        todayIso = todayIso,
        todayLogsMap = todayLogsMap,
        scheduledToday = scheduledToday,
        completedTodayCount = completedToday,
        totalTodayCount = totalToday,
        completionPct = completionPct,
        bestStreak = bestStreak,
        consistency30Pct = consistency30,
        executionScore = executionScore,
        scoreDelta = weekDelta,
        weekDayFractions = weekFractions,
        weeklyRatePercent = thisWeekRate,
        weekDelta = weekDelta,
        hydrationCount = hydrationCount,
        hydrationTarget = 8,
        bestTimeLabel = bestTimeLabel
    )
}

@Composable
internal fun resolveThemeSurfaceTokens(
    edition: AppEdition,
    accentIntensityMultiplier: Float = 1f
): WidgetSurfaceTokens {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val effectiveAccentIntensity = (resolved.accentIntensity * accentIntensityMultiplier).coerceIn(0.3f, 1.8f)
    val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = edition,
        isDark = isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = effectiveAccentIntensity
    )
    return when (edition) {
        AppEdition.AURA -> {
            val p = buildAuraPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
                surface = p.cardBg,
                border = p.cardBorder,
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.accent,
                accentDeep = p.accentDeep,
                accentSoft = p.accentSoft,
                trackBg = p.chipInactiveBg,
                mint = p.mintInk,
                mintSoft = p.mintBg,
                flame = Color(0xFFF97316),
                flameSoft = p.peachBg,
                sky = p.skyInk,
                danger = p.danger
            )
        }
        AppEdition.MOCHI -> {
            val p = buildMochiPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
                surface = p.claySurface,
                border = p.cardBorder,
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.purpleBottom,
                accentDeep = p.purpleTop,
                accentSoft = p.purpleSoft,
                trackBg = p.clayWell,
                mint = p.mint,
                mintSoft = p.mintSoft,
                flame = p.flameOrange,
                flameSoft = p.flameOrange.copy(alpha = 0.16f),
                sky = p.sky,
                danger = p.rose
            )
        }
        AppEdition.VERTEX -> {
            val p = vertexColorsFor(isDark, resolved.effectiveGlassIntensity, accentOverride)
            WidgetSurfaceTokens(
                surface = p.cardBg,
                border = p.cardBorder,
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.accent,
                accentDeep = p.accentDeep,
                accentSoft = p.accentSoft,
                trackBg = p.cardSoft,
                mint = p.accent,
                mintSoft = p.accentSoft,
                flame = p.flameOrange,
                flameSoft = p.flameSoft,
                sky = p.accent,
                danger = Color(0xFFEF4444)
            )
        }
        AppEdition.NEON -> {
            val p = neonColorsFor(isDark, accentOverride)
            WidgetSurfaceTokens(
                surface = p.cardBg,
                border = p.cardBorder,
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.cyan,
                accentDeep = p.magenta,
                accentSoft = p.cyan.copy(alpha = 0.16f),
                trackBg = p.cardSoft,
                mint = p.lime,
                mintSoft = p.lime.copy(alpha = 0.16f),
                flame = p.flameOrange,
                flameSoft = p.amber.copy(alpha = 0.16f),
                sky = p.cyan,
                danger = p.danger
            )
        }
        AppEdition.LUMINA -> {
            val p = buildLuminaPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
                surface = p.cardBg,
                border = p.cardBorder,
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.violet,
                accentDeep = p.indigo,
                accentSoft = p.violetSoft,
                trackBg = p.divider.copy(alpha = 0.45f),
                mint = p.emerald,
                mintSoft = p.emeraldSoft,
                flame = p.orange,
                flameSoft = p.peachSoft,
                sky = p.sky,
                danger = Color(0xFFFB7185)
            )
        }
        AppEdition.CLASSIC -> {
            val c = ExecutingTheme.colors
            WidgetSurfaceTokens(
                surface = c.surfaceElevated,
                border = c.borderSubtle,
                inkPrimary = c.textPrimary,
                inkSecondary = c.textSecondary,
                inkMuted = c.textTertiary,
                accent = c.accent,
                accentDeep = c.accent,
                accentSoft = c.accentSoft,
                trackBg = c.surfaceRecessed,
                mint = Color(0xFF10B981),
                mintSoft = Color(0xFF10B981).copy(alpha = 0.16f),
                flame = Color(0xFFF59E0B),
                flameSoft = Color(0xFFF59E0B).copy(alpha = 0.16f),
                sky = Color(0xFF38BDF8),
                danger = c.danger
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UniversalWidgetBoardSection(
    hostEdition: AppEdition,
    layout: List<UniversalWidgetInstance>,
    data: UniversalWidgetBoardData,
    editMode: Boolean,
    sectionTitle: String = "Widgets",
    lazyListState: LazyListState? = null,
    placement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM),
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onOpenGallery: () -> Unit = {},
    onOpenGalleryForPlacement: ((UniversalWidgetPlacement) -> Unit)? = null,
    onReplaceWidget: ((String, UniversalWidgetPlacement) -> Unit)? = null,
    onUpdateLayout: (List<UniversalWidgetInstance>) -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit = {},
    onOpenHabitDetail: (Long) -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onLogHydration: () -> Unit = {},
    onToggleDiscipline: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val session = LocalUniversalWidgetSession.current
    val canCustomizeWidgets = WidgetCustomizationPolicy.isCustomizationEnabled(data.settings)
    val isSessionEditingHere = canCustomizeWidgets && session != null && session.isEditing && session.editingEdition == hostEdition
    val activeLayout = if (isSessionEditingHere) session!!.draftLayout else layout
    val effectiveEditMode = canCustomizeWidgets && (isSessionEditingHere || editMode)

    val responsiveMaxColumns = if (LocalConfiguration.current.screenWidthDp < 340) 1 else 2
    val slotItems = remember(activeLayout, placement, responsiveMaxColumns) {
        UniversalWidgetLayoutStore.adaptResponsiveLayout(
            UniversalWidgetLayoutStore.forPlacement(activeLayout, placement),
            availableColumns = responsiveMaxColumns
        )
    }

    // Hide empty slots whenever customization is disabled or slot is secondary — zero clutter, zero extra listeners
    if (!effectiveEditMode && slotItems.isEmpty()) {
        val shouldShowEmptyTarget = WidgetCustomizationPolicy.shouldShowEmptySlotTarget(
            settings = data.settings,
            showHeaderWhenEmpty = showHeaderWhenEmpty
        )
        if (!shouldShowEmptyTarget) return
    }

    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val hostTokens = resolveThemeSurfaceTokens(hostEdition)
    val metrics = rememberComputedMetrics(data)
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }

    val slotBounds = remember { mutableStateMapOf<String, Rect>() }
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var boardSizePx by remember { mutableStateOf(IntSize.Zero) }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var dragTouchOffsetInCard by remember { mutableStateOf(Offset.Zero) }
    var draggedCardSizePx by remember { mutableStateOf(IntSize.Zero) }
    var preDragLayoutSnapshot by remember { mutableStateOf<List<UniversalWidgetInstance>?>(null) }
    var lastSwapTimeMs by remember { mutableLongStateOf(0L) }

    val latestLayout by rememberUpdatedState(activeLayout)
    val latestSlotItems by rememberUpdatedState(slotItems)
    val latestOnUpdate by rememberUpdatedState(onUpdateLayout)

    val triggerEnterEdit: () -> Unit = {
        if (canCustomizeWidgets) {
            haptics.buttonPress()
            if (session != null) {
                session.enterEdit(hostEdition, layout, placement)
            } else {
                onEnterEditMode()
            }
        }
    }

    val commitEditChange: (List<UniversalWidgetInstance>) -> Unit = { next ->
        if (canCustomizeWidgets) {
            if (session != null && session.isEditing && session.editingEdition == hostEdition) {
                session.applyChange(next)
            } else {
                latestOnUpdate(next)
            }
        }
    }

    val openGalleryHere: () -> Unit = {
        if (canCustomizeWidgets) {
            haptics.buttonPress()
            if (session != null) {
                session.openGallery(hostEdition, placement)
            } else if (onOpenGalleryForPlacement != null) {
                onOpenGalleryForPlacement(placement)
            } else {
                onOpenGallery()
            }
        }
    }

    val openReplaceHere: (String) -> Unit = { widgetId ->
        if (canCustomizeWidgets) {
            haptics.buttonPress()
            if (session != null) {
                session.openGallery(hostEdition, placement, replacingWidgetId = widgetId)
            } else {
                onReplaceWidget?.invoke(widgetId, placement)
            }
        }
    }

    LaunchedEffect(canCustomizeWidgets, slotItems) {
        if (!canCustomizeWidgets) {
            if (slotBounds.isNotEmpty()) slotBounds.clear()
            draggingId = null
            preDragLayoutSnapshot = null
            return@LaunchedEffect
        }
        val activeIds = slotItems.map { it.id }.toSet()
        slotBounds.keys.filter { it !in activeIds }.forEach { slotBounds.remove(it) }
    }

    // Automatic smooth edge scrolling while dragging
    LaunchedEffect(canCustomizeWidgets, draggingId, lazyListState) {
        if (!canCustomizeWidgets || draggingId == null || lazyListState == null) return@LaunchedEffect
        val edgePx = with(density) { 120.dp.toPx() }
        while (draggingId != null) {
            val y = dragPointerRoot.y
            if (y > 0f && y < edgePx + 84f) {
                lazyListState.scrollBy(-20f)
            } else if (y > screenHeightPx - edgePx - 76f) {
                lazyListState.scrollBy(20f)
            }
            delay(16L)
        }
    }

    fun tryLiveReorder(activeId: String, currentPointerRoot: Offset, touchOffset: Offset, cardSize: IntSize) {
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 110L) return

        val subItems = latestSlotItems
        val curSubIdx = subItems.indexOfFirst { it.id == activeId }
        if (curSubIdx < 0 || subItems.size <= 1) return

        val cardCenter = Offset(
            x = currentPointerRoot.x - touchOffset.x + cardSize.width / 2f,
            y = currentPointerRoot.y - touchOffset.y + cardSize.height / 2f
        )

        val orderedRects = subItems.mapNotNull { w -> slotBounds[w.id]?.let { w.id to it } }
        if (orderedRects.isEmpty()) return

        val firstTop = orderedRects.minOf { it.second.top }
        val lastBottom = orderedRects.maxOf { it.second.bottom }

        val targetSubIdx = when {
            cardCenter.y < firstTop -> 0
            cardCenter.y > lastBottom -> subItems.lastIndex
            else -> {
                val hitId = orderedRects.firstOrNull { (id, r) ->
                    id != activeId &&
                        cardCenter.x >= r.left && cardCenter.x <= r.right &&
                        cardCenter.y >= r.top && cardCenter.y <= r.bottom
                }?.first
                if (hitId != null) subItems.indexOfFirst { it.id == hitId } else curSubIdx
            }
        }

        if (targetSubIdx in subItems.indices && targetSubIdx != curSubIdx) {
            lastSwapTimeMs = now
            haptics.segmentSwitch()
            val next = UniversalWidgetLayoutStore.reorderWithinPlacement(
                items = latestLayout,
                placement = placement,
                fromSubIndex = curSubIdx,
                toSubIndex = targetSubIdx
            )
            if (session != null && session.isEditing && session.editingEdition == hostEdition) {
                session.previewLiveReorder(next)
            } else {
                latestOnUpdate(next)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false }
            .then(
                if (canCustomizeWidgets) {
                    Modifier.semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(
                                label = if (effectiveEditMode) "Finish editing widgets" else "Edit widgets"
                            ) {
                                if (effectiveEditMode) {
                                    session?.commitAndExit() ?: onExitEditMode()
                                } else {
                                    triggerEnterEdit()
                                }
                                true
                            }
                        )
                    }
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Edit-only slim slot header (hidden completely during normal usage!)
        if (effectiveEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = placement.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = hostTokens.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                WidgetActionPill(
                    label = "+ Add here",
                    bg = hostTokens.accentSoft,
                    ink = hostTokens.accent,
                    borderColor = hostTokens.accent.copy(alpha = 0.35f),
                    onClick = openGalleryHere
                )
            }
        }

        if (slotItems.isEmpty()) {
            // Eligible empty area: long-press enters Edit Mode; in Edit Mode tap opens Gallery
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (effectiveEditMode) hostTokens.accentSoft.copy(alpha = 0.45f) else hostTokens.surface.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, if (effectiveEditMode) hostTokens.accent.copy(alpha = 0.5f) else hostTokens.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (canCustomizeWidgets) {
                            Modifier.combinedClickable(
                                onClick = {
                                    if (effectiveEditMode) openGalleryHere()
                                },
                                onLongClick = { triggerEnterEdit() }
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (effectiveEditMode) "Drop or add widget to ${placement.shortLabel}" else "Dashboard widgets",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = hostTokens.inkPrimary
                        )
                        Text(
                            text = if (effectiveEditMode) "Tap to add a widget here, or move any widget via •••" else "Long-press to customize widgets",
                            style = MaterialTheme.typography.labelSmall,
                            color = hostTokens.inkSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(hostTokens.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add widget", tint = hostTokens.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
            return
        }

        val packedRows = remember(slotItems, responsiveMaxColumns) {
            UniversalWidgetLayoutStore.packWidgetGridRows(slotItems, maxColumns = responsiveMaxColumns)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { clip = false }
                .then(
                    if (canCustomizeWidgets) {
                        Modifier.onGloballyPositioned {
                            boardOriginInRoot = it.positionInRoot()
                            boardSizePx = it.size
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (canCustomizeWidgets) {
                            Modifier.animateContentSize(
                                animationSpec = if (resolved.reducedMotion) tween(0) else spring(dampingRatio = 0.85f, stiffness = 420f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .graphicsLayer { clip = false },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                packedRows.forEach { packedRow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { clip = false },
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        packedRow.widgets.forEachIndexed { colIdx, widget ->
                            val flatIndex = packedRow.startIndexInPlacement + colIdx
                            key(widget.id) {
                                val isBeingDragged = draggingId == widget.id
                                val renderEdition = if (widget.useOriginStyle) widget.kind.origin.edition else hostEdition
                                val cardTokens = resolveThemeSurfaceTokens(renderEdition, widget.style.accentIntensity)
                                var showContextMenu by remember(widget.id) { mutableStateOf(false) }
                                var showMoveSubmenu by remember(widget.id) { mutableStateOf(false) }
                                var showResizeSubmenu by remember(widget.id) { mutableStateOf(false) }
                                var resizePreviewSize by remember(widget.id) { mutableStateOf<UniversalWidgetSize?>(null) }

                                val jiggleDeg = if (effectiveEditMode && !isBeingDragged && !resolved.reducedMotion && !resolved.liteMode) {
                                    val inf = rememberInfiniteTransition(label = "uw_jiggle_${widget.id}")
                                    inf.animateFloat(
                                        initialValue = if (flatIndex % 2 == 0) -0.75f else 0.75f,
                                        targetValue = if (flatIndex % 2 == 0) 0.75f else -0.75f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(210, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "uw_jiggle_deg"
                                    ).value
                                } else 0f

                                val displaySize = resizePreviewSize ?: widget.size
                                val effectiveHeight = when (widget.mode) {
                                    UniversalWidgetMode.COMPACT -> (displaySize.minHeightDp - 20).coerceAtLeast(88).dp
                                    UniversalWidgetMode.EXPANDED -> displaySize.minHeightDp.dp
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (canCustomizeWidgets) {
                                                Modifier.onGloballyPositioned { coords ->
                                                    slotBounds[widget.id] = coords.boundsInRoot()
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .graphicsLayer {
                                            rotationZ = jiggleDeg
                                            clip = false
                                        }
                                        .then(
                                            if (canCustomizeWidgets) {
                                                Modifier.pointerInput(widget.id, effectiveEditMode, slotItems.size) {
                                                    if (effectiveEditMode) {
                                                        detectDragGestures(
                                                            onDragStart = { startOffset ->
                                                                val bounds = slotBounds[widget.id]
                                                                preDragLayoutSnapshot = latestLayout
                                                                draggingId = widget.id
                                                                dragTouchOffsetInCard = startOffset
                                                                draggedCardSizePx = size
                                                                dragPointerRoot = (bounds?.topLeft ?: boardOriginInRoot) + startOffset
                                                                haptics.buttonPress()
                                                            },
                                                            onDragEnd = {
                                                                val snap = preDragLayoutSnapshot
                                                                if (snap != null && session != null && session.isEditing) {
                                                                    session.commitLiveReorder(snap)
                                                                }
                                                                preDragLayoutSnapshot = null
                                                                draggingId = null
                                                            },
                                                            onDragCancel = {
                                                                val snap = preDragLayoutSnapshot
                                                                if (snap != null) {
                                                                    if (session != null && session.isEditing) {
                                                                        session.cancelLiveReorder(snap)
                                                                    } else {
                                                                        latestOnUpdate(snap)
                                                                    }
                                                                }
                                                                preDragLayoutSnapshot = null
                                                                draggingId = null
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragPointerRoot += dragAmount
                                                                tryLiveReorder(widget.id, dragPointerRoot, dragTouchOffsetInCard, draggedCardSizePx)
                                                            }
                                                        )
                                                    } else {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { startOffset ->
                                                                val bounds = slotBounds[widget.id]
                                                                triggerEnterEdit()
                                                                preDragLayoutSnapshot = latestLayout
                                                                draggingId = widget.id
                                                                dragTouchOffsetInCard = startOffset
                                                                draggedCardSizePx = size
                                                                dragPointerRoot = (bounds?.topLeft ?: boardOriginInRoot) + startOffset
                                                            },
                                                            onDragEnd = {
                                                                val snap = preDragLayoutSnapshot
                                                                if (snap != null && session != null && session.isEditing) {
                                                                    session.commitLiveReorder(snap)
                                                                }
                                                                preDragLayoutSnapshot = null
                                                                draggingId = null
                                                            },
                                                            onDragCancel = {
                                                                val snap = preDragLayoutSnapshot
                                                                if (snap != null) {
                                                                    if (session != null && session.isEditing) {
                                                                        session.cancelLiveReorder(snap)
                                                                    } else {
                                                                        latestOnUpdate(snap)
                                                                    }
                                                                }
                                                                preDragLayoutSnapshot = null
                                                                draggingId = null
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragPointerRoot += dragAmount
                                                                tryLiveReorder(widget.id, dragPointerRoot, dragTouchOffsetInCard, draggedCardSizePx)
                                                            }
                                                        )
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    if (isBeingDragged) {
                                        // Live dashed destination placeholder
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = effectiveHeight)
                                                .clip(RoundedCornerShape(widget.style.cornerRadiusDp.dp))
                                                .background(cardTokens.accentSoft.copy(alpha = 0.32f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.matchParentSize()) {
                                                val radius = widget.style.cornerRadiusDp.dp.toPx()
                                                drawRoundRect(
                                                    color = cardTokens.accent.copy(alpha = 0.65f),
                                                    cornerRadius = CornerRadius(radius, radius),
                                                    style = Stroke(
                                                        width = 2.dp.toPx(),
                                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                                                    )
                                                )
                                            }
                                            Text(
                                                text = "Drop here",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cardTokens.accent
                                            )
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            UniversalWidgetCardHost(
                                                renderEdition = renderEdition,
                                                styleConfig = widget.style,
                                                selectedBorder = effectiveEditMode,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = effectiveHeight),
                                                onClick = if (effectiveEditMode) {
                                                    {
                                                        haptics.segmentSwitch()
                                                        showContextMenu = true
                                                    }
                                                } else if (draggingId == null) {
                                                    {
                                                        when (widget.kind) {
                                                            UniversalWidgetKind.MOCHI_QUICK_FOCUS,
                                                            UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> onOpenFocus()
                                                            UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> onLogHydration()
                                                            UniversalWidgetKind.GOALS_PROGRESS -> onOpenGoals()
                                                            UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
                                                            UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
                                                            UniversalWidgetKind.MOCHI_STREAK_FLAME,
                                                            UniversalWidgetKind.LUMINA_ENERGY_CURVE,
                                                            UniversalWidgetKind.LUMINA_BEST_TIME,
                                                            UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
                                                            UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
                                                            UniversalWidgetKind.STREAK_REWARDS_BADGE,
                                                            UniversalWidgetKind.DISCIPLINE_HEATMAP,
                                                            UniversalWidgetKind.VS_PAST_YOU -> onOpenInsights()
                                                            UniversalWidgetKind.AURA_TOP_PRIORITIES,
                                                            UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
                                                            UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE,
                                                            UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
                                                            UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
                                                            UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> onOpenHabits()
                                                            UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> onOpenGoals()
                                                            else -> {}
                                                        }
                                                    }
                                                } else null
                                            ) {
                                                UniversalWidgetContent(
                                                    widget = widget.copy(size = displaySize),
                                                    renderEdition = renderEdition,
                                                    tokens = cardTokens,
                                                    data = data,
                                                    metrics = metrics,
                                                    swipeEnabled = !effectiveEditMode,
                                                    onToggleHabitToday = onToggleHabitToday,
                                                    onToggleTask = onToggleTask,
                                                    onOpenHabitDetail = onOpenHabitDetail,
                                                    onOpenFocus = onOpenFocus,
                                                    onLogHydration = onLogHydration,
                                                    onToggleDiscipline = onToggleDiscipline,
                                                    onOpenHabits = onOpenHabits,
                                                    onOpenGoals = onOpenGoals
                                                )
                                            }

                                            // Edit-mode minimal controls: top-right contextual menu (•••), top-left drag grip, bottom-right interactive resize handle
                                            if (effectiveEditMode) {
                                                // Top-left subtle drag handle indicator
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(cardTokens.surface.copy(alpha = 0.85f))
                                                        .padding(horizontal = 5.dp, vertical = 3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DragIndicator,
                                                        contentDescription = "Drag to reorder",
                                                        tint = cardTokens.inkSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }

                                                // Top-right contextual menu anchor (•••)
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = cardTokens.surface.copy(alpha = 0.92f),
                                                        border = BorderStroke(1.dp, cardTokens.accent.copy(alpha = 0.35f)),
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clickable {
                                                                haptics.segmentSwitch()
                                                                showContextMenu = true
                                                            }
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.MoreHoriz,
                                                                contentDescription = "Widget options",
                                                                tint = cardTokens.inkPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }

                                                    DropdownMenu(
                                                        expanded = showContextMenu,
                                                        onDismissRequest = {
                                                            showContextMenu = false
                                                            showMoveSubmenu = false
                                                            showResizeSubmenu = false
                                                        }
                                                    ) {
                                                        DropdownMenuItem(
                                                            text = { Text("Edit Widget", fontWeight = FontWeight.SemiBold) },
                                                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                showContextMenu = false
                                                                session?.openPersonalize(widget.id)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Resize (${widget.size.shortBadge})") },
                                                            leadingIcon = { Icon(Icons.Outlined.AspectRatio, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            trailingIcon = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                            onClick = {
                                                                showResizeSubmenu = !showResizeSubmenu
                                                                showMoveSubmenu = false
                                                            }
                                                        )
                                                        if (showResizeSubmenu) {
                                                            widget.kind.supportedSizes.forEach { allowedSize ->
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            text = if (allowedSize == widget.size) "✓ ${allowedSize.label}" else "   ${allowedSize.label}",
                                                                            fontWeight = if (allowedSize == widget.size) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                    },
                                                                    onClick = {
                                                                        showContextMenu = false
                                                                        showResizeSubmenu = false
                                                                        haptics.segmentSwitch()
                                                                        commitEditChange(UniversalWidgetLayoutStore.resize(latestLayout, widget.id, allowedSize))
                                                                    }
                                                                )
                                                            }
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text("Move To…") },
                                                            leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            trailingIcon = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                            onClick = {
                                                                showMoveSubmenu = !showMoveSubmenu
                                                                showResizeSubmenu = false
                                                            }
                                                        )
                                                        if (showMoveSubmenu) {
                                                            if (flatIndex > 0) {
                                                                DropdownMenuItem(
                                                                    text = { Text("↑ Move Earlier on Tab") },
                                                                    leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                                    onClick = {
                                                                        showContextMenu = false
                                                                        showMoveSubmenu = false
                                                                        haptics.segmentSwitch()
                                                                        commitEditChange(
                                                                            UniversalWidgetLayoutStore.reorderWithinPlacement(latestLayout, placement, flatIndex, flatIndex - 1)
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                            if (flatIndex < slotItems.lastIndex) {
                                                                DropdownMenuItem(
                                                                    text = { Text("↓ Move Later on Tab") },
                                                                    leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                                    onClick = {
                                                                        showContextMenu = false
                                                                        showMoveSubmenu = false
                                                                        haptics.segmentSwitch()
                                                                        commitEditChange(
                                                                            UniversalWidgetLayoutStore.reorderWithinPlacement(latestLayout, placement, flatIndex, flatIndex + 1)
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                            UniversalWidgetPlacement.entries.forEach { targetSlot ->
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            text = if (targetSlot == widget.placement) "✓ ${targetSlot.label}" else "   ${targetSlot.label}",
                                                                            fontWeight = if (targetSlot == widget.placement) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                    },
                                                                    onClick = {
                                                                        showContextMenu = false
                                                                        showMoveSubmenu = false
                                                                        haptics.buttonPress()
                                                                        commitEditChange(
                                                                            UniversalWidgetLayoutStore.setPlacement(latestLayout, widget.id, targetSlot)
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                        }
                                                        if (widget.kind.origin.edition != hostEdition) {
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        if (widget.useOriginStyle) "Style: Follow Edition"
                                                                        else "Style: Preserve ${widget.kind.origin.label}"
                                                                    )
                                                                },
                                                                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                                onClick = {
                                                                    showContextMenu = false
                                                                    haptics.segmentSwitch()
                                                                    commitEditChange(UniversalWidgetLayoutStore.toggleOriginStyle(latestLayout, widget.id))
                                                                }
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text("Replace") },
                                                            leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                showContextMenu = false
                                                                openReplaceHere(widget.id)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Duplicate") },
                                                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                showContextMenu = false
                                                                haptics.buttonPress()
                                                                commitEditChange(UniversalWidgetLayoutStore.duplicateWidget(latestLayout, widget.id))
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Reset Style") },
                                                            leadingIcon = { Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                showContextMenu = false
                                                                haptics.segmentSwitch()
                                                                commitEditChange(UniversalWidgetLayoutStore.resetStyle(latestLayout, widget.id))
                                                            }
                                                        )
                                                        HorizontalDivider()
                                                        DropdownMenuItem(
                                                            text = { Text("Remove", color = cardTokens.danger, fontWeight = FontWeight.SemiBold) },
                                                            leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null, tint = cardTokens.danger, modifier = Modifier.size(18.dp)) },
                                                            onClick = {
                                                                showContextMenu = false
                                                                haptics.buttonPress()
                                                                if (session != null && session.isEditing && session.editingEdition == hostEdition) {
                                                                    session.removeWithUndoBanner(widget.id)
                                                                } else {
                                                                    commitEditChange(UniversalWidgetLayoutStore.removeWidget(latestLayout, widget.id))
                                                                }
                                                            }
                                                        )
                                                    }
                                                }

                                                // Interactive bottom-right corner resize handle
                                                if (widget.kind.supportedSizes.size > 1) {
                                                    var accumDrag by remember(widget.id) { mutableStateOf(Offset.Zero) }
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(5.dp)
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(cardTokens.accentSoft.copy(alpha = 0.92f))
                                                            .border(1.dp, cardTokens.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                                            .pointerInput(widget.id, widget.size) {
                                                                detectDragGestures(
                                                                    onDragStart = {
                                                                        accumDrag = Offset.Zero
                                                                        resizePreviewSize = widget.size
                                                                        haptics.buttonPress()
                                                                    },
                                                                    onDragEnd = {
                                                                        val finalSize = resizePreviewSize
                                                                        resizePreviewSize = null
                                                                        if (finalSize != null && finalSize != widget.size) {
                                                                            haptics.segmentSwitch()
                                                                            commitEditChange(
                                                                                UniversalWidgetLayoutStore.resize(latestLayout, widget.id, finalSize)
                                                                            )
                                                                        }
                                                                    },
                                                                    onDragCancel = {
                                                                        resizePreviewSize = null
                                                                        accumDrag = Offset.Zero
                                                                    },
                                                                    onDrag = { change, dragAmount ->
                                                                        change.consume()
                                                                        accumDrag += dragAmount
                                                                        val snapped = snapResizeFromDelta(
                                                                            current = widget.size,
                                                                            supported = widget.kind.supportedSizes,
                                                                            deltaPx = accumDrag,
                                                                            thresholdPx = with(density) { 42.dp.toPx() }
                                                                        )
                                                                        if (snapped != resizePreviewSize) {
                                                                            resizePreviewSize = snapped
                                                                            haptics.segmentSwitch()
                                                                        }
                                                                    }
                                                                )
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.OpenInFull,
                                                            contentDescription = "Drag to resize",
                                                            tint = cardTokens.accent,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }

                                                    // Live snap size indicator while dragging resize handle
                                                    if (resizePreviewSize != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = cardTokens.accent,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomCenter)
                                                                .padding(bottom = 8.dp)
                                                        ) {
                                                            Text(
                                                                text = resizePreviewSize!!.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = Color.White,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (packedRow.widgets.size == 1 && packedRow.widgets.first().size.columnSpan == 1 && responsiveMaxColumns >= 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Floating lifted card overlay — follows finger smoothly with zero DB writes
            val activeDragWidget = draggingId?.let { id -> activeLayout.firstOrNull { it.id == id } }
            if (activeDragWidget != null && draggedCardSizePx.width > 0) {
                val relOffset = dragPointerRoot - boardOriginInRoot - dragTouchOffsetInCard
                val maxRelX = (boardSizePx.width - draggedCardSizePx.width).coerceAtLeast(0).toFloat()
                val clampedX = relOffset.x.coerceIn(0f, maxRelX)
                val dragEdition = if (activeDragWidget.useOriginStyle) activeDragWidget.kind.origin.edition else hostEdition
                val dragTokens = resolveThemeSurfaceTokens(dragEdition, activeDragWidget.style.accentIntensity)
                val liftScale by animateFloatAsState(
                    targetValue = if (resolved.reducedMotion) 1f else 1.04f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    label = "floatingWidgetLift"
                )
                val widthDp = with(density) { draggedCardSizePx.width.toDp() }

                Box(
                    modifier = Modifier
                        .zIndex(100f)
                        .offset { IntOffset(clampedX.roundToInt(), relOffset.y.roundToInt()) }
                        .requiredWidth(widthDp)
                        .graphicsLayer {
                            scaleX = liftScale
                            scaleY = liftScale
                            shadowElevation = if (resolved.liteMode) 4f else 22f
                            clip = false
                        }
                ) {
                    UniversalWidgetCardHost(
                        renderEdition = dragEdition,
                        styleConfig = activeDragWidget.style,
                        selectedBorder = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UniversalWidgetContent(
                            widget = activeDragWidget,
                            renderEdition = dragEdition,
                            tokens = dragTokens,
                            data = data,
                            metrics = metrics,
                            onToggleHabitToday = {},
                            onToggleTask = {},
                            onOpenHabitDetail = {},
                            onOpenFocus = {},
                            onLogHydration = {},
                            onToggleDiscipline = {},
                            onOpenHabits = {},
                            onOpenGoals = {}
                        )
                    }
                }
            }
        }
    }
}

internal fun snapResizeFromDelta(
    current: UniversalWidgetSize,
    supported: List<UniversalWidgetSize>,
    deltaPx: Offset,
    thresholdPx: Float
): UniversalWidgetSize {
    if (supported.isEmpty()) return current
    val colShift = when {
        deltaPx.x > thresholdPx -> 2
        deltaPx.x < -thresholdPx -> -2
        else -> 0
    }
    val rowShift = when {
        deltaPx.y > thresholdPx * 1.4f -> 2
        deltaPx.y > thresholdPx * 0.7f -> 1
        deltaPx.y < -thresholdPx * 1.4f -> -2
        deltaPx.y < -thresholdPx * 0.7f -> -1
        else -> 0
    }
    val targetCols = (current.gridCols + colShift).coerceIn(2, 4)
    val targetRows = (current.gridRows + rowShift).coerceIn(1, 4)
    return supported.minByOrNull { candidate ->
        val colDist = kotlin.math.abs(candidate.gridCols - targetCols) * 3
        val rowDist = kotlin.math.abs(candidate.gridRows - targetRows)
        colDist + rowDist
    } ?: current
}

@Composable
internal fun UniversalWidgetCardHost(
    renderEdition: AppEdition,
    styleConfig: UniversalWidgetStyleConfig = UniversalWidgetStyleConfig(),
    selectedBorder: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val effectiveAccentIntensity = (resolved.accentIntensity * styleConfig.accentIntensity).coerceIn(0.3f, 1.8f)
    val effectiveGlass = if (resolved.liteMode) 0f else (resolved.effectiveGlassIntensity * styleConfig.glassIntensity).coerceIn(0f, 1.5f)
    val cornerDp = styleConfig.cornerRadiusDp.coerceIn(10, 32)
    val surfaceAlpha = styleConfig.backgroundOpacity.coerceIn(0.35f, 1f)
    val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = renderEdition,
        isDark = isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = effectiveAccentIntensity
    )

    val hostModifier = modifier.graphicsLayer { alpha = surfaceAlpha }

    when (renderEdition) {
        AppEdition.AURA -> {
            val auraPalette = remember(isDark, accentOverride) { buildAuraPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalAuraColors provides auraPalette) {
                AuraCard(
                    modifier = hostModifier.then(
                        when {
                            selectedBorder -> Modifier.border(1.5.dp, auraPalette.accent, RoundedCornerShape(cornerDp.dp))
                            !styleConfig.showBorder -> Modifier
                            else -> Modifier
                        }
                    ),
                    cornerRadius = cornerDp.dp,
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.MOCHI -> {
            val mochiPalette = remember(isDark, accentOverride) { buildMochiPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalMochiColors provides mochiPalette) {
                MochiClayCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    elevated = !resolved.liteMode,
                    selectedBorder = selectedBorder,
                    padding = PaddingValues(14.dp),
                    onClick = onClick
                ) {
                    content()
                }
            }
        }
        AppEdition.VERTEX -> {
            val vertexPalette = remember(isDark, effectiveGlass, accentOverride) {
                vertexColorsFor(isDark, effectiveGlass, accentOverride)
            }
            CompositionLocalProvider(LocalVertexColors provides vertexPalette) {
                VertexGlassCard(
                    modifier = hostModifier,
                    highlighted = selectedBorder,
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.NEON -> {
            val neonPalette = remember(isDark, accentOverride) { neonColorsFor(isDark, accentOverride) }
            CompositionLocalProvider(LocalNeonColors provides neonPalette) {
                NeonGlassCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    borderBrush = when {
                        selectedBorder -> Brush.linearGradient(listOf(neonPalette.cyan, neonPalette.magenta))
                        !styleConfig.showBorder -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        else -> null
                    },
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.LUMINA -> {
            val luminaPalette = remember(isDark, accentOverride) { buildLuminaPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalLuminaColors provides luminaPalette) {
                LuminaGlassCard(
                    modifier = hostModifier,
                    cornerRadius = cornerDp.dp,
                    borderColor = when {
                        selectedBorder -> luminaPalette.violet
                        !styleConfig.showBorder -> Color.Transparent
                        else -> null
                    },
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.CLASSIC -> {
            val colors = ExecutingTheme.colors
            ExecutingCard(
                modifier = hostModifier.then(
                    if (selectedBorder) Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(cornerDp.dp)) else Modifier
                ),
                elevated = !resolved.liteMode,
                customPadding = PaddingValues(14.dp),
                onClick = onClick
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun UniversalWidgetContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    swipeEnabled: Boolean = false,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val compact = widget.mode == UniversalWidgetMode.COMPACT || widget.size == UniversalWidgetSize.SMALL
    val expandedTall = widget.size == UniversalWidgetSize.TALL || widget.size == UniversalWidgetSize.EXPANDED
    val showTitle = widget.style.showTitle

    when (widget.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE,
        UniversalWidgetKind.AURA_STAT_TRIO,
        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES,
        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> UniversalWidgetAuraContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            swipeEnabled = swipeEnabled,
            onToggleHabitToday = onToggleHabitToday,
            onToggleTask = onToggleTask,
            onOpenHabitDetail = onOpenHabitDetail,
            onOpenFocus = onOpenFocus,
            onToggleDiscipline = onToggleDiscipline,
            onOpenHabits = onOpenHabits
        )

        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE,
        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE -> UniversalWidgetAuraTimelineContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            swipeEnabled = swipeEnabled,
            onToggleHabitToday = onToggleHabitToday,
            onToggleTask = onToggleTask,
            onOpenHabitDetail = onOpenHabitDetail,
            onOpenFocus = onOpenFocus,
            onToggleDiscipline = onToggleDiscipline,
            onOpenHabits = onOpenHabits
        )

        UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
        UniversalWidgetKind.MOCHI_STREAK_FLAME,
        UniversalWidgetKind.MOCHI_QUICK_FOCUS,
        UniversalWidgetKind.MOCHI_DAILY_PROGRESS,
        UniversalWidgetKind.MOCHI_HYDRATION_PULSE,
        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> UniversalWidgetMochiContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            onOpenFocus = onOpenFocus,
            onLogHydration = onLogHydration
        )

        UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
        UniversalWidgetKind.VERTEX_HERO_RING,
        UniversalWidgetKind.VERTEX_WEEK_STRIP,
        UniversalWidgetKind.NEON_WEEK_MATRIX,
        UniversalWidgetKind.NEON_PROGRESS_BENTO,
        UniversalWidgetKind.NEON_TELEMETRY_STACK,
        UniversalWidgetKind.LUMINA_ENERGY_CURVE,
        UniversalWidgetKind.LUMINA_BEST_TIME,
        UniversalWidgetKind.LUMINA_SUNRISE_RING -> UniversalWidgetVertexNeonLuminaContent(
            widget = widget,
            renderEdition = renderEdition,
            tokens = tokens,
            metrics = metrics,
            compact = compact,
            showTitle = showTitle
        )

        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS,
        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY,
        UniversalWidgetKind.CLASSIC_TODAY_INTENTION,
        UniversalWidgetKind.GOALS_PROGRESS,
        UniversalWidgetKind.JOURNAL_REFLECTION,
        UniversalWidgetKind.STREAK_REWARDS_BADGE,
        UniversalWidgetKind.DISCIPLINE_HEATMAP,
        UniversalWidgetKind.VS_PAST_YOU -> UniversalWidgetClassicGoalsContent(
            widget = widget,
            tokens = tokens,
            data = data,
            metrics = metrics,
            compact = compact,
            expandedTall = expandedTall,
            showTitle = showTitle,
            onOpenFocus = onOpenFocus,
            onLogHydration = onLogHydration,
            onOpenHabits = onOpenHabits,
            onOpenGoals = onOpenGoals
        )
    }
}

@Composable
private fun UniversalWidgetAuraContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    swipeEnabled: Boolean,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE -> {
            val positive = metrics.scoreDelta >= 0
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Execution Score",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.inkPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (positive) tokens.mintSoft else tokens.flameSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${if (positive) "▲ +" else "▼ "}${metrics.scoreDelta}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (positive) tokens.mint else tokens.flame
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${metrics.executionScore}",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 30.sp),
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = " / 100",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkMuted,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                if (widget.style.graphStyle == WidgetGraphStyle.RING) {
                    ExecutingProgressRing(
                        progress = metrics.executionScore / 100f,
                        centerLabel = "${metrics.executionScore}%",
                        size = 56.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((metrics.executionScore / 100f).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(tokens.accentDeep, tokens.accent)))
                        )
                    }
                }
                if (expandedTall) {
                    Text(
                        text = "Today: ${metrics.completedTodayCount}/${metrics.totalTodayCount} · 30d: ${metrics.consistency30Pct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        UniversalWidgetKind.AURA_STAT_TRIO -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniMetricCol(
                    icon = Icons.Outlined.LocalFireDepartment,
                    tint = tokens.flame,
                    value = "${metrics.bestStreak}d",
                    label = "Streak",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricCol(
                    icon = Icons.Outlined.TrackChanges,
                    tint = tokens.accent,
                    value = "${metrics.consistency30Pct}%",
                    label = "Consistency",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricCol(
                    icon = Icons.Outlined.CheckCircle,
                    tint = tokens.mint,
                    value = "${metrics.completedTodayCount}/${metrics.totalTodayCount}",
                    label = "Today",
                    tokens = tokens,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        UniversalWidgetKind.AURA_TOP_PRIORITIES,
        UniversalWidgetKind.MOCHI_TOP_PRIORITIES -> {
            val topResolution = remember(
                metrics.today,
                data.activeHabits,
                metrics.todayLogsMap,
                data.allTasks,
                data.settings.skippedTaskKeys
            ) {
                TopPriorityEngine.resolveForDate(
                    targetDate = metrics.today,
                    allHabits = data.activeHabits,
                    logsForTargetDate = metrics.todayLogsMap,
                    allTasks = data.allTasks,
                    skippedTaskKeys = data.settings.skippedTaskKeys,
                    today = metrics.today,
                    maxSlots = TopPriorityEngine.DEFAULT_MAX_SLOTS
                )
            }
            val priorityItems: List<TopPriorityItem> = remember(
                topResolution,
                metrics.scheduledToday,
                widget.style.dataSource
            ) {
                if (widget.style.dataSource == WidgetDataSource.TIMED) {
                    metrics.scheduledToday
                        .filter { it.startTimeMinutes != null || it.reminderTimeMinutes != null }
                        .take(TopPriorityEngine.DEFAULT_MAX_SLOTS)
                        .map { h ->
                            TopPriorityItem.HabitPriority(
                                habit = h,
                                isPinned = h.isTopThree,
                                sortTimeMinutes = h.startTimeMinutes ?: h.reminderTimeMinutes ?: Int.MAX_VALUE,
                                sortCreatedAtMillis = h.createdAtMillis,
                                sortId = h.id
                            )
                        }
                } else {
                    topResolution.topPriorities
                }
            }
            val limit = if (compact) 2 else TopPriorityEngine.DEFAULT_MAX_SLOTS
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Top Priorities",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary
                            )
                        }
                        Text(
                            text = "${priorityItems.size}/${TopPriorityEngine.DEFAULT_MAX_SLOTS}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkMuted
                        )
                    }
                }
                if (priorityItems.isEmpty()) {
                    Text(
                        text = if (topResolution.allPrioritiesCompleted) {
                            "All top priorities completed for today."
                        } else {
                            "Pin habits or add today's tasks to fill your Top 3."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                } else {
                    val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
                    val reduceMotion = ExecutingTheme.reduceMotion
                    val todayIso = metrics.today.toString()
                    priorityItems.take(limit).forEach { item ->
                        when (item) {
                            is TopPriorityItem.HabitPriority -> {
                                val habit = item.habit
                                val dayState = HabitScheduleEngine.resolveDayState(
                                    habit,
                                    metrics.today,
                                    metrics.todayLogsMap[habit.id],
                                    metrics.today
                                )
                                val done = dayState == HabitDayState.COMPLETED
                                val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = swipeEnabled,
                                    isCompleted = done,
                                    isSkipped = skipped,
                                    shape = RoundedCornerShape(10.dp),
                                    liteMode = data.settings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(habit, todayIso)
                                        } else {
                                            onToggleHabitToday(habit)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(habit, todayIso) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenHabitDetail(habit.id) }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = buildString {
                                                if (habit.emoji.isNotBlank()) append("${habit.emoji} ")
                                                append(habit.name)
                                                if (skipped) append(" · Skipped")
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (done || skipped) TextDecoration.LineThrough else null
                                            ),
                                            color = if (done || skipped) tokens.inkMuted else tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (phase4Actions != null && !done &&
                                            (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                        ) {
                                            val curVal = metrics.todayLogsMap[habit.id]?.recordedValue ?: 0.0
                                            val tgtVal = HabitScheduleEngine.effectiveTargetValue(habit)
                                            Text(
                                                text = "${LinkedTrackerEngine.formatQuantity(curVal)}/${LinkedTrackerEngine.formatQuantity(tgtVal)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tokens.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(tokens.accent.copy(alpha = 0.14f))
                                                    .clickable { phase4Actions.openQuickLogForHabit(habit, todayIso) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        if (renderEdition == AppEdition.MOCHI) {
                                            MochiClayCheckmark(
                                                checked = done,
                                                size = 22.dp,
                                                onClick = { onToggleHabitToday(habit) }
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(if (done) tokens.accent else Color.Transparent)
                                                    .border(1.5.dp, if (done) tokens.accent else tokens.inkMuted.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                                    .clickable { onToggleHabitToday(habit) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (done) {
                                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is TopPriorityItem.TaskPriority -> {
                                val task = item.task
                                val done = task.isCompleted
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleTask(task) }
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (done) TextDecoration.LineThrough else null
                                        ),
                                        color = if (done) tokens.inkMuted else tokens.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (renderEdition == AppEdition.MOCHI) {
                                        MochiClayCheckmark(
                                            checked = done,
                                            size = 22.dp,
                                            onClick = { onToggleTask(task) }
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (done) tokens.accent else Color.Transparent)
                                                .border(1.5.dp, if (done) tokens.accent else tokens.inkMuted.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                                .clickable { onToggleTask(task) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> {
            if (widget.size == UniversalWidgetSize.SMALL || widget.size == UniversalWidgetSize.MEDIUM) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.trackBg)
                            .clickable { onOpenFocus() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Focus", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text("${data.settings.defaultPomodoroWorkMin}:00", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Focus", tint = tokens.accent, modifier = Modifier.size(18.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.trackBg)
                            .clickable { onToggleDiscipline() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (data.settings.disciplineModeEnabled) "Strict" else "Standard", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Icon(Icons.Outlined.Shield, contentDescription = "Discipline", tint = tokens.accent, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg)
                            .clickable { onOpenFocus() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Focus", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text("${data.settings.defaultPomodoroWorkMin}:00", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(tokens.accentDeep, tokens.accent))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Focus", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg)
                            .clickable { onToggleDiscipline() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Discipline", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                            Text(if (data.settings.disciplineModeEnabled) "Strict" else "On", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(tokens.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = "Discipline", tint = tokens.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun UniversalWidgetAuraTimelineContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    swipeEnabled: Boolean,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE -> {
            val daySpan = when {
                expandedTall -> 4
                compact -> 2
                else -> 3
            }
            val timelineDays = remember(metrics.today, daySpan) {
                (daySpan downTo 0).map { metrics.today.plusDays(it.toLong()) }
            }
            val logsByDate = remember(data.allLogs) {
                data.allLogs.groupBy { it.dateIso }.mapValues { (_, l) -> l.associateBy { it.habitId } }
            }
            val moodTrackerId = remember(data.trackers) { data.trackers.firstOrNull { it.key == "mood" }?.id }
            val moodByDate = remember(data.trackerLogs, moodTrackerId) {
                if (moodTrackerId == null) emptyMap()
                else data.trackerLogs.filter { it.trackerId == moodTrackerId }
                    .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
            }
            val journalsByDate = remember(data.journalEntries) { data.journalEntries.groupBy { it.dateIso } }
            var completedExpanded by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Timeline",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(tokens.accentSoft)
                                .clickable { onOpenHabits() }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Tasks",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.accent
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                timelineDays.forEachIndexed { dayIndex, day ->
                    val iso = day.toString()
                    val isToday = day == metrics.today
                    val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(day, metrics.today)
                    val dayLogs = logsByDate[iso].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(data.allHabits, dayLogs, day)
                    val doneCount = sched.count {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) == HabitDayState.COMPLETED
                    }
                    val activeList = sched.filter {
                        val st = HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today)
                        st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                    }
                    val doneList = sched.filter {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) == HabitDayState.COMPLETED
                    }
                    val dateLabel = day.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
                    val dowLabel = day.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(18.dp).padding(top = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isToday) 10.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) tokens.accent else Color.Transparent)
                                    .border(
                                        width = if (isToday) 0.dp else 1.6.dp,
                                        color = if (sched.isNotEmpty()) tokens.accent else tokens.inkMuted.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            )
                            if (dayIndex < timelineDays.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height(if (sched.isEmpty()) 18.dp else 44.dp)
                                        .background(tokens.trackBg)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isToday) tokens.accent else tokens.inkPrimary
                                    )
                                    Text(
                                        text = dowLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkMuted
                                    )
                                }
                                if (sched.isNotEmpty()) {
                                    val dayPct = ((doneCount * 100f) / sched.size).roundToInt()
                                    Text(
                                        text = "$doneCount/${sched.size} · $dayPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.accent
                                    )
                                }
                            }

                            val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
                            val reduceMotion = ExecutingTheme.reduceMotion
                            activeList.take(if (compact) 1 else 2).forEach { habit ->
                                val habitSkipped = dayLogs[habit.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = swipeEnabled && dateEditable,
                                    isCompleted = false,
                                    isSkipped = habitSkipped,
                                    shape = RoundedCornerShape(10.dp),
                                    liteMode = data.settings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(habit, iso)
                                        } else {
                                            onToggleHabitToday(habit)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(habit, iso) }
                                    } else null
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tokens.trackBg.copy(alpha = 0.55f))
                                            .clickable { onOpenHabitDetail(habit.id) }
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val habitAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                                            habit = habit,
                                            isDark = ExecutingTheme.resolved.isDark,
                                            themeAccent = tokens.accent
                                        )
                                        if (dateEditable) {
                                            Box(
                                                modifier = Modifier
                                                    .size(17.dp)
                                                    .clip(CircleShape)
                                                    .border(1.5.dp, habitAccent.copy(alpha = 0.78f), CircleShape)
                                                    .clickable { onToggleHabitToday(habit) }
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                if (habit.emoji.isNotBlank()) append("${habit.emoji} ")
                                                append(habit.name)
                                                if (habitSkipped) append(" · Skipped")
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (habitSkipped) TextDecoration.LineThrough else null
                                            ),
                                            color = if (habitSkipped) tokens.inkMuted else tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (dateEditable && phase4Actions != null &&
                                            (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                                        ) {
                                            val curVal = dayLogs[habit.id]?.recordedValue ?: 0.0
                                            val tgtVal = HabitScheduleEngine.effectiveTargetValue(habit)
                                            Text(
                                                text = "${LinkedTrackerEngine.formatQuantity(curVal)}/${LinkedTrackerEngine.formatQuantity(tgtVal)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tokens.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(tokens.accent.copy(alpha = 0.14f))
                                                    .clickable { phase4Actions.openQuickLogForHabit(habit, iso) }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (doneList.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { completedExpanded = !completedExpanded }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (completedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = tokens.inkMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Completed ${doneList.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkMuted
                                    )
                                }
                                if (completedExpanded) {
                                    doneList.take(2).forEach { habit ->
                                        val prefix = if (habit.emoji.isNotBlank()) "${habit.emoji} " else ""
                                        Text(
                                            text = "✓ $prefix${habit.name}",
                                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = tokens.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            val dayMood = moodByDate[iso]
                            val dayJournals = journalsByDate[iso].orEmpty()
                            if (dayMood != null || dayJournals.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(tokens.trackBg.copy(alpha = 0.45f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (dayMood != null) {
                                        Text("Mood ${MoodEmojis.emojiFor(dayMood)}", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                                    }
                                    if (dayJournals.isNotEmpty() && data.settings.canShowJournalPreviews() && !data.settings.hideSensitiveWidgets) {
                                        Text(
                                            text = "📝 ${dayJournals.first().content}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.AURA_HOURLY_PLANNER_TIMELINE -> {
            val todayIso = metrics.todayIso
            val blockItems = remember(data.allBlocks, data.activeHabits, data.allLogs, metrics.today) {
                val explicitBlocks = data.allBlocks.filter { b ->
                    b.dateIso == todayIso || (b.recurrenceMask != 0 && (b.recurrenceMask and (1 shl (metrics.today.dayOfWeek.value - 1))) != 0)
                }.map { Triple(it.title, it.startMinutes to it.endMinutes, it.isCompleted) }

                val timedHabits = metrics.scheduledToday.mapNotNull { h ->
                    val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapNotNull null
                    val done = HabitScheduleEngine.resolveDayState(h, metrics.today, metrics.todayLogsMap[h.id], metrics.today) == HabitDayState.COMPLETED
                    Triple(h.name, start to (start + h.durationMinutes.coerceAtLeast(30)).coerceAtMost(1439), done)
                }
                (explicitBlocks + timedHabits).sortedBy { it.second.first }
            }
            val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }
            val shown = blockItems.take(if (expandedTall) 5 else if (compact) 2 else 3)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = metrics.today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = formatTime12Hour(nowMinutes),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accent
                        )
                    }
                }

                if (shown.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tokens.trackBg.copy(alpha = 0.6f))
                            .clickable { onOpenHabits() }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Add timed habits or planner blocks for capsule timeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    }
                } else {
                    shown.forEach { (title, range, done) ->
                        val (startM, endM) = range
                        val durMin = (endM - startM).coerceAtLeast(15)
                        val durLabel = if (durMin >= 60) "${durMin / 60}h" + (if (durMin % 60 > 0) " ${durMin % 60}m" else "") else "${durMin}m"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatTime12Hour(startM),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!done && startM <= nowMinutes && nowMinutes < endM) tokens.accent else tokens.inkMuted,
                                modifier = Modifier.width(52.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (done) tokens.mintSoft else tokens.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (done) tokens.mint else tokens.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${formatTime12Hour(startM)} – ${formatTime12Hour(endM)} · $durLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (done) TextDecoration.LineThrough else null
                                    ),
                                    color = if (done) tokens.inkMuted else tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
private fun UniversalWidgetMochiContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    compact: Boolean,
    expandedTall: Boolean,
    showTitle: Boolean,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit
) {
    when (widget.kind) {
        UniversalWidgetKind.MOCHI_CONSISTENCY_RING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showTitle) {
                        Text("Consistency", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                    Text("${metrics.weeklyRatePercent}%", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                    if (!compact) {
                        val deltaTxt = when {
                            metrics.weekDelta > 0 -> "↑ +${metrics.weekDelta}% this week"
                            metrics.weekDelta < 0 -> "↓ ${metrics.weekDelta}% this week"
                            else -> "0% this week"
                        }
                        Text(deltaTxt, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (metrics.weekDelta >= 0) tokens.mint else tokens.flame)
                    }
                }
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayTarget3D(size = if (compact) 52.dp else 66.dp)
                } else {
                    ExecutingProgressRing(
                        progress = metrics.weeklyRatePercent / 100f,
                        centerLabel = "${metrics.weeklyRatePercent}%",
                        size = if (compact) 54.dp else 66.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                }
            }
        }

        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Weekly Activity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        Text("${metrics.weeklyRatePercent}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                    }
                }
                when (widget.style.graphStyle) {
                    WidgetGraphStyle.LINE -> {
                        MomentumWaveCanvas(metrics.weekDayFractions, tokens, heightDp = if (compact) 60 else 86)
                    }
                    WidgetGraphStyle.RING -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${metrics.completedTodayCount}/${metrics.totalTodayCount} today", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary)
                            ExecutingProgressRing(
                                progress = metrics.weeklyRatePercent / 100f,
                                centerLabel = "${metrics.weeklyRatePercent}%",
                                size = if (compact) 56.dp else 72.dp,
                                strokeWidth = 6.dp,
                                progressColor = tokens.accent
                            )
                        }
                    }
                    WidgetGraphStyle.BAR -> {
                        if (renderEdition == AppEdition.MOCHI) {
                            MochiClayWeeklyChart(dayValues = metrics.weekDayFractions, chartHeight = if (compact) 74.dp else 98.dp)
                        } else {
                            val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
                            val labels = remember(firstDayOfWeek) {
                                (0..6).map { offset ->
                                    firstDayOfWeek.plus(offset.toLong())
                                        .getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault())
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (compact) 70.dp else 94.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                metrics.weekDayFractions.forEachIndexed { idx, frac ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tokens.trackBg),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(frac.coerceIn(0.08f, 1f))
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Brush.verticalGradient(listOf(tokens.accent, tokens.accentDeep)))
                                            )
                                        }
                                        Text(labels.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.MOCHI_STREAK_FLAME -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayFlame3D(size = 24.dp, animate = metrics.bestStreak > 0)
                } else {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tokens.flame, modifier = Modifier.size(22.dp))
                }
                Text("${metrics.bestStreak}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                if (showTitle) {
                    Text(if (compact) "Streak" else "Day Streak", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
            }
        }

        UniversalWidgetKind.MOCHI_QUICK_FOCUS -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (renderEdition == AppEdition.MOCHI) {
                        MochiClayIcon3D(iconKey = "focus", size = 24.dp)
                    } else {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                    }
                    if (showTitle) {
                        Text("Focus", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                Text(
                    text = if (data.settings.activeFocusRunning) "Active" else "${data.settings.defaultPomodoroWorkMin} min",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = tokens.inkPrimary
                )
                if (!compact) {
                    Text("Tap to start sprint", style = MaterialTheme.typography.labelSmall, color = tokens.accent)
                }
            }
        }

        UniversalWidgetKind.MOCHI_DAILY_PROGRESS -> {
            val frac = if (metrics.totalTodayCount == 0) 0f else metrics.completedTodayCount.toFloat() / metrics.totalTodayCount.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (showTitle) {
                        Text("Today's Progress", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text("${metrics.completedTodayCount} / ${metrics.totalTodayCount}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayProgressBar(progress = frac, height = if (compact) 10.dp else 13.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 10.dp else 13.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.trackBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac.coerceIn(0.04f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(tokens.accentDeep, tokens.accent)))
                        )
                    }
                }
            }
        }

        UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> {
            val isMoodSource = widget.style.dataSource == WidgetDataSource.MOOD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogHydration() },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (renderEdition == AppEdition.MOCHI && !isMoodSource) {
                        MochiClayIcon3D(iconKey = "water", size = 24.dp)
                    } else {
                        Icon(
                            if (isMoodSource) Icons.Outlined.Bolt else Icons.Outlined.WaterDrop,
                            contentDescription = null,
                            tint = tokens.sky,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (showTitle) {
                        Text(if (isMoodSource) "Mood" else "Water", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                if (isMoodSource) {
                    val moodTrackerId = remember(data.trackers) { data.trackers.firstOrNull { it.key == "mood" }?.id }
                    val todayMood = remember(moodTrackerId, data.trackerLogs, metrics.todayIso) {
                        moodTrackerId?.let { id ->
                            data.trackerLogs.firstOrNull { it.trackerId == id && it.dateIso == metrics.todayIso }?.value?.roundToInt()?.coerceIn(1, 5)
                        }
                    }
                    Text(
                        text = if (todayMood != null) MoodEmojis.emojiFor(todayMood) else "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = tokens.inkPrimary
                    )
                    Text("Mood check-in", style = MaterialTheme.typography.labelSmall, color = tokens.sky)
                } else {
                    Text("${metrics.hydrationCount} / ${metrics.hydrationTarget}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                    Text(if (compact) "Hydration" else "Tap to +1 glass", style = MaterialTheme.typography.labelSmall, color = tokens.sky)
                }
            }
        }

        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> {
            val withReminders = remember(data.activeHabits, compact, expandedTall) {
                data.activeHabits
                    .filter { it.reminderMode != ReminderMode.NONE && it.reminderTimeMinutes != null }
                    .sortedBy { it.reminderTimeMinutes }
                    .take(if (expandedTall) 4 else if (compact) 1 else 2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showTitle) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Text("Reminders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                }
                if (withReminders.isEmpty()) {
                    Text("No active habit reminders", style = MaterialTheme.typography.bodySmall, color = tokens.inkMuted)
                } else {
                    withReminders.forEach { h ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(h.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = tokens.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(formatTime12Hour(h.reminderTimeMinutes ?: 480), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                        }
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun UniversalWidgetVertexNeonLuminaContent(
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
                        Text("SCORE PULSE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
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
                        Text("Target Lock", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
                    Text("TELEMETRY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Score", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.executionScore}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Streak", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.bestStreak}d", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.flame)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Done", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                    Text("${metrics.completedTodayCount}/${metrics.totalTodayCount}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.mint)
                }
            }
        }

        UniversalWidgetKind.LUMINA_ENERGY_CURVE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showTitle) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Energy Wave", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
                        Text("Peak Window", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                    }
                }
                Text(metrics.bestTimeLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                if (!compact) {
                    Text("Optimal focus cadence", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                }
            }
        }

        UniversalWidgetKind.LUMINA_SUNRISE_RING -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showTitle) {
                        Text("Sunrise Momentum", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
private fun UniversalWidgetClassicGoalsContent(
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
                    Text("Quick Actions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
                        Text("Monthly Consistency", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    }
                    Text("Last 30 days execution rate", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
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
                    Text("TODAY'S INTENTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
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
                            Text("Active Goals", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                        }
                        Text("${activeGoals.size}", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                    }
                }
                if (activeGoals.isEmpty()) {
                    Text("Create a goal to track target milestones here.", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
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
                        Text("Journal & Reflection", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
                    Text("No reflection logged yet today.", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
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
                Text(
                    text = "VS PAST YOU · 7D",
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
                        Text("Discipline Heatmap", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
private fun MomentumWaveCanvas(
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
private fun MiniMetricCol(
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
private fun QuickActionTile(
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

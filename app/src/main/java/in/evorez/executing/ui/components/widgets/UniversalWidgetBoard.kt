package `in`.evorez.executing.ui.components.widgets

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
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
import `in`.evorez.executing.ui.screens.vanguard.LocalVanguardColors
import `in`.evorez.executing.ui.screens.vanguard.VanguardComicPanel
import `in`.evorez.executing.ui.screens.vanguard.VanguardTargetIllustration
import `in`.evorez.executing.ui.screens.vanguard.buildVanguardPalette
import `in`.evorez.executing.ui.screens.ironrealm.IronRealmCrownEmblem
import `in`.evorez.executing.ui.screens.ironrealm.IronRealmEngravedProgressBar
import `in`.evorez.executing.ui.screens.ironrealm.IronRealmIronPanel
import `in`.evorez.executing.ui.screens.ironrealm.LocalIronRealmColors
import `in`.evorez.executing.ui.screens.ironrealm.buildIronRealmPalette
import `in`.evorez.executing.ui.screens.vertex.LocalVertexColors
import `in`.evorez.executing.ui.screens.vertex.VertexGlassCard
import `in`.evorez.executing.ui.screens.vertex.VertexHeroRing
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

data class UniversalWidgetBoardData(
    val settings: AppSettings,
    val activeHabits: List<HabitEntity>,
    val allLogs: List<HabitLogEntity>,
    val allTasks: List<TaskEntity> = emptyList(),
    val allBlocks: List<PlannerBlockEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val trackers: List<PersonalTrackerEntity> = emptyList(),
    val trackerLogs: List<TrackerLogEntity> = emptyList(),
    val today: LocalDate = LocalDate.now()
)

private data class ComputedBoardMetrics(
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

private data class WidgetSurfaceTokens(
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
private fun rememberComputedMetrics(data: UniversalWidgetBoardData): ComputedBoardMetrics {
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val logsByDate = remember(data.allLogs) { data.allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(data.allLogs) { data.allLogs.groupBy { it.habitId } }
    val todayLogsMap = remember(logsByDate, todayIso) {
        logsByDate[todayIso].orEmpty().associateBy { it.habitId }
    }
    val scheduledToday = remember(data.activeHabits, today) {
        data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedToday = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday.count { h ->
            HabitScheduleEngine.resolveDayState(h, today, todayLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val totalToday = scheduledToday.size
    val completionPct = if (totalToday == 0) 0 else (completedToday * 100 / totalToday)
    val bestStreak = remember(data.activeHabits, logsByHabit, today) {
        data.activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }
    val consistency30 = remember(data.activeHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }
    val todayTasks = remember(data.allTasks, todayIso) {
        data.allTasks.filter { it.dateIso == todayIso }
    }
    val executionScore = remember(data.activeHabits, todayLogsMap, todayTasks, today, data.settings.scoreWeights, completionPct) {
        ExecutionScoreCalculator.calculateForDate(
            date = today,
            habits = data.activeHabits,
            logsForDate = todayLogsMap.values.toList(),
            tasksForDate = todayTasks,
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = data.settings.scoreWeights,
            today = today
        ).totalScore ?: completionPct
    }
    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val weekFractions = remember(data.activeHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = logsByDate[d.toString()].orEmpty().associateBy { it.habitId }
            val dSched = data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekRate = remember(data.activeHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, today.minusDays(6), today, today).ratePercent ?: 0
    }
    val prevWeekRate = remember(data.activeHabits, data.allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(data.activeHabits, data.allLogs, today.minusDays(13), today.minusDays(7), today).ratePercent ?: 0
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
    val bestTimeLabel = remember(data.activeHabits) {
        val mins = data.activeHabits.mapNotNull { it.reminderTimeMinutes ?: it.startTimeMinutes }
        if (mins.isEmpty()) "Mornings"
        else {
            val avg = mins.average()
            when {
                avg < 12 * 60 -> "Mornings"
                avg < 17 * 60 -> "Afternoons"
                else -> "Evenings"
            }
        }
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
private fun resolveThemeSurfaceTokens(edition: AppEdition): WidgetSurfaceTokens {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = edition,
        isDark = isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = resolved.accentIntensity
    )
    return when (edition) {
        AppEdition.AURA -> {
            val p = buildAuraPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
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
        AppEdition.VANGUARD -> {
            val p = buildVanguardPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.accent,
                accentDeep = p.navyPrimary,
                accentSoft = p.accentSoft,
                trackBg = p.chipInactiveBg,
                mint = p.emerald,
                mintSoft = p.emeraldSoft,
                flame = p.gold,
                flameSoft = p.goldSoft,
                sky = p.sky,
                danger = p.danger
            )
        }
        AppEdition.IRON_REALM -> {
            val p = buildIronRealmPalette(isDark, accentOverride)
            WidgetSurfaceTokens(
                inkPrimary = p.inkPrimary,
                inkSecondary = p.inkSecondary,
                inkMuted = p.inkMuted,
                accent = p.accent,
                accentDeep = p.accentDeep,
                accentSoft = p.accentSoft,
                trackBg = p.stoneRecessed,
                mint = p.emerald,
                mintSoft = p.emeraldSoft,
                flame = p.emberGlow,
                flameSoft = p.crimsonSoft,
                sky = p.sapphire,
                danger = p.danger
            )
        }
        AppEdition.CLASSIC -> {
            val c = ExecutingTheme.colors
            WidgetSurfaceTokens(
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
    val slotItems = remember(layout, placement) {
        UniversalWidgetLayoutStore.forPlacement(layout, placement)
    }
    val customizationEnabled = data.settings.widgetCustomizationEnabled
    val hasUserSetWidgets = remember(
        data.settings.universalWidgetLayoutsJson,
        data.settings.mochiWidgetLayoutJson,
        hostEdition
    ) {
        UniversalWidgetLayoutStore.hasUserSetWidgetsForEdition(data.settings, hostEdition)
    }
    val isAuraCoreHome = hostEdition == AppEdition.AURA && placement == UniversalWidgetPlacement.HOME_BOTTOM
    val effectiveEditMode = editMode && customizationEnabled

    if (!customizationEnabled) {
        if (!((hasUserSetWidgets || isAuraCoreHome) && slotItems.isNotEmpty())) {
            return
        }
    } else if (slotItems.isEmpty() && !effectiveEditMode && !showHeaderWhenEmpty) {
        return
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
    var lastSwapTimeMs by remember { mutableLongStateOf(0L) }

    val latestLayout by rememberUpdatedState(layout)
    val latestSlotItems by rememberUpdatedState(slotItems)
    val latestOnUpdate by rememberUpdatedState(onUpdateLayout)
    val openGalleryHere = {
        if (onOpenGalleryForPlacement != null) {
            onOpenGalleryForPlacement(placement)
        } else {
            onOpenGallery()
        }
    }

    // Clean up stale slot bounds
    LaunchedEffect(slotItems) {
        val activeIds = slotItems.map { it.id }.toSet()
        slotBounds.keys.filter { it !in activeIds }.forEach { slotBounds.remove(it) }
    }

    // Unrestricted auto-scroll near top/bottom edges while dragging so users can drag anywhere
    LaunchedEffect(draggingId, lazyListState) {
        if (draggingId == null || lazyListState == null) return@LaunchedEffect
        while (draggingId != null) {
            val y = dragPointerRoot.y
            val edge = with(density) { 112.dp.toPx() }
            if (y > 0f && y < edge + 90f) {
                lazyListState.scrollBy(-18f)
            } else if (y > screenHeightPx - edge - 80f) {
                lazyListState.scrollBy(18f)
            }
            delay(16L)
        }
    }

    fun tryLiveReorder(activeId: String, currentPointerRoot: Offset, touchOffset: Offset, cardSize: IntSize) {
        val now = System.currentTimeMillis()
        if (now - lastSwapTimeMs < 180L) return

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
            latestOnUpdate(
                UniversalWidgetLayoutStore.reorderWithinPlacement(
                    items = latestLayout,
                    placement = placement,
                    fromSubIndex = curSubIdx,
                    toSubIndex = targetSubIdx
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { clip = false },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section header (hidden unless Widget Customization is enabled by the user)
        if (customizationEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = hostTokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (effectiveEditMode) {
                            "${placement.label} · Drag, replace, or move slots"
                        } else {
                            "Long-press & drag any widget anywhere"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = hostTokens.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (effectiveEditMode) {
                        WidgetActionPill(
                            label = "+ Add",
                            bg = hostTokens.accentSoft,
                            ink = hostTokens.accent,
                            borderColor = hostTokens.accent.copy(alpha = 0.3f),
                            onClick = {
                                haptics.buttonPress()
                                openGalleryHere()
                            }
                        )
                        if (placement == UniversalWidgetPlacement.HOME_BOTTOM) {
                            WidgetActionPill(
                                label = "Reset",
                                bg = hostTokens.trackBg,
                                ink = hostTokens.inkPrimary,
                                borderColor = hostTokens.inkMuted.copy(alpha = 0.25f),
                                onClick = {
                                    haptics.buttonPress()
                                    onUpdateLayout(UniversalWidgetLayoutStore.defaultLayoutFor(hostEdition))
                                }
                            )
                        }
                        WidgetActionPill(
                            label = "Done",
                            bg = hostTokens.accent,
                            ink = Color.White,
                            borderColor = Color.White.copy(alpha = 0.25f),
                            onClick = {
                                haptics.buttonPress()
                                onExitEditMode()
                            }
                        )
                    } else {
                        WidgetActionPill(
                            label = "Edit",
                            bg = hostTokens.trackBg,
                            ink = hostTokens.inkPrimary,
                            borderColor = hostTokens.inkMuted.copy(alpha = 0.25f),
                            onClick = {
                                haptics.buttonPress()
                                onEnterEditMode()
                            }
                        )
                        WidgetActionPill(
                            label = "+ Gallery",
                            bg = hostTokens.accent,
                            ink = Color.White,
                            borderColor = Color.White.copy(alpha = 0.25f),
                            onClick = {
                                haptics.buttonPress()
                                openGalleryHere()
                            }
                        )
                    }
                }
            }
        }

        if (slotItems.isEmpty()) {
            UniversalWidgetCardHost(
                renderEdition = hostEdition,
                cornerRadiusDp = 22,
                selectedBorder = effectiveEditMode,
                onClick = openGalleryHere
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (effectiveEditMode) "Add widget to ${placement.label}" else "No widgets pinned",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = hostTokens.inkPrimary
                        )
                        Text(
                            text = "Tap to pin or move widgets from any theme into this slot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = hostTokens.inkSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(hostTokens.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            return
        }

        // Pack into 2-column rows
        val rows = remember(slotItems) {
            val out = mutableListOf<List<Pair<Int, UniversalWidgetInstance>>>()
            var i = 0
            while (i < slotItems.size) {
                val cur = slotItems[i]
                if (cur.size.columnSpan >= 2) {
                    out.add(listOf(i to cur))
                    i += 1
                } else {
                    val next = slotItems.getOrNull(i + 1)
                    if (next != null && next.size.columnSpan == 1) {
                        out.add(listOf(i to cur, (i + 1) to next))
                        i += 2
                    } else {
                        out.add(listOf(i to cur))
                        i += 1
                    }
                }
            }
            out
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { clip = false }
                .onGloballyPositioned {
                    boardOriginInRoot = it.positionInRoot()
                    boardSizePx = it.size
                }
        ) {
            Column(
                modifier = Modifier.graphicsLayer { clip = false },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { clip = false },
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (flatIndex, widget) ->
                            key(widget.id) {
                            val isBeingDragged = draggingId == widget.id
                            val renderEdition = if (widget.useOriginStyle) widget.kind.origin.edition else hostEdition
                            val cardTokens = resolveThemeSurfaceTokens(renderEdition)

                            val jiggleDeg = if (effectiveEditMode && !isBeingDragged && !resolved.reducedMotion && !resolved.liteMode) {
                                val inf = rememberInfiniteTransition(label = "uw_jiggle_${widget.id}")
                                inf.animateFloat(
                                    initialValue = if (flatIndex % 2 == 0) -0.9f else 0.9f,
                                    targetValue = if (flatIndex % 2 == 0) 0.9f else -0.9f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(195, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "uw_jiggle_deg"
                                ).value
                            } else 0f

                            val effectiveHeight = when (widget.mode) {
                                UniversalWidgetMode.COMPACT -> (widget.size.minHeightDp - 24).coerceAtLeast(88).dp
                                UniversalWidgetMode.EXPANDED -> widget.size.minHeightDp.dp
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .onGloballyPositioned { coords ->
                                        slotBounds[widget.id] = coords.boundsInRoot()
                                    }
                                    .graphicsLayer {
                                        rotationZ = jiggleDeg
                                        alpha = if (isBeingDragged) 0.28f else 1f
                                        clip = false
                                    }
                                    .pointerInput(widget.id, customizationEnabled, effectiveEditMode, slotItems.size) {
                                        if (!customizationEnabled) return@pointerInput
                                        if (effectiveEditMode) {
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    val bounds = slotBounds[widget.id]
                                                    draggingId = widget.id
                                                    dragTouchOffsetInCard = startOffset
                                                    draggedCardSizePx = size
                                                    dragPointerRoot = (bounds?.topLeft ?: boardOriginInRoot) + startOffset
                                                    haptics.buttonPress()
                                                },
                                                onDragEnd = {
                                                    draggingId = null
                                                },
                                                onDragCancel = {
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
                                                    onEnterEditMode()
                                                    draggingId = widget.id
                                                    dragTouchOffsetInCard = startOffset
                                                    draggedCardSizePx = size
                                                    dragPointerRoot = (bounds?.topLeft ?: boardOriginInRoot) + startOffset
                                                    haptics.buttonPress()
                                                },
                                                onDragEnd = {
                                                    draggingId = null
                                                },
                                                onDragCancel = {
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
                            ) {
                                UniversalWidgetCardHost(
                                    renderEdition = renderEdition,
                                    cornerRadiusDp = 22,
                                    selectedBorder = effectiveEditMode || isBeingDragged,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = effectiveHeight),
                                    onClick = if (!effectiveEditMode) {
                                        {
                                            when (widget.kind) {
                                                UniversalWidgetKind.MOCHI_QUICK_FOCUS,
                                                UniversalWidgetKind.VANGUARD_FOCUS_MISSION,
                                                UniversalWidgetKind.IRON_REALM_FOCUS_VIGIL,
                                                UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> onOpenFocus()
                                                UniversalWidgetKind.MOCHI_HYDRATION_PULSE -> onLogHydration()
                                                UniversalWidgetKind.MOCHI_CONSISTENCY_RING,
                                                UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY,
                                                UniversalWidgetKind.MOCHI_STREAK_FLAME,
                                                UniversalWidgetKind.LUMINA_ENERGY_CURVE,
                                                UniversalWidgetKind.LUMINA_BEST_TIME,
                                                UniversalWidgetKind.VERTEX_EXECUTION_SCORE,
                                                UniversalWidgetKind.VANGUARD_HERO_STATS,
                                                UniversalWidgetKind.VANGUARD_WEEKLY_BARS,
                                                UniversalWidgetKind.IRON_REALM_QUEST_PROGRESS,
                                                UniversalWidgetKind.IRON_REALM_WEEKLY_ACTIVITY,
                                                UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> onOpenInsights()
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
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        UniversalWidgetContent(
                                            widget = widget,
                                            renderEdition = renderEdition,
                                            tokens = cardTokens,
                                            data = data,
                                            metrics = metrics,
                                            onToggleHabitToday = onToggleHabitToday,
                                            onToggleTask = onToggleTask,
                                            onOpenHabitDetail = onOpenHabitDetail,
                                            onOpenFocus = onOpenFocus,
                                            onLogHydration = onLogHydration,
                                            onToggleDiscipline = onToggleDiscipline,
                                            onOpenHabits = onOpenHabits,
                                            onOpenGoals = onOpenGoals
                                        )

                                        AnimatedVisibility(visible = effectiveEditMode) {
                                            var showSlotMenu by remember(widget.id) { mutableStateOf(false) }
                                            Column(
                                                modifier = Modifier.padding(top = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(cardTokens.trackBg)
                                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DragIndicator,
                                                                contentDescription = "Drag anywhere",
                                                                tint = cardTokens.inkPrimary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        if (flatIndex > 0) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .clip(CircleShape)
                                                                    .background(cardTokens.trackBg)
                                                                    .clickable {
                                                                        haptics.segmentSwitch()
                                                                        onUpdateLayout(
                                                                            UniversalWidgetLayoutStore.reorderWithinPlacement(
                                                                                layout,
                                                                                placement,
                                                                                flatIndex,
                                                                                flatIndex - 1
                                                                            )
                                                                        )
                                                                    },
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = cardTokens.inkPrimary, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                        if (flatIndex < slotItems.lastIndex) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(24.dp)
                                                                    .clip(CircleShape)
                                                                    .background(cardTokens.trackBg)
                                                                    .clickable {
                                                                        haptics.segmentSwitch()
                                                                        onUpdateLayout(
                                                                            UniversalWidgetLayoutStore.reorderWithinPlacement(
                                                                                layout,
                                                                                placement,
                                                                                flatIndex,
                                                                                flatIndex + 1
                                                                            )
                                                                        )
                                                                    },
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = cardTokens.inkPrimary, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                    }

                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (onReplaceWidget != null) {
                                                            Surface(
                                                                shape = RoundedCornerShape(999.dp),
                                                                color = cardTokens.accentSoft,
                                                                shadowElevation = 0.dp,
                                                                modifier = Modifier.clickable {
                                                                    haptics.buttonPress()
                                                                    onReplaceWidget(widget.id, placement)
                                                                }
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Icon(Icons.Outlined.SwapHoriz, contentDescription = "Replace", tint = cardTokens.accent, modifier = Modifier.size(11.dp))
                                                                    Text(
                                                                        text = "Replace",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = cardTokens.accent
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .background(cardTokens.danger.copy(alpha = 0.16f))
                                                                .clickable {
                                                                    haptics.buttonPress()
                                                                    onUpdateLayout(UniversalWidgetLayoutStore.removeWidget(layout, widget.id))
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = cardTokens.danger, modifier = Modifier.size(14.dp))
                                                        }
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = cardTokens.trackBg,
                                                            shadowElevation = 0.dp,
                                                            modifier = Modifier.clickable {
                                                                haptics.segmentSwitch()
                                                                showSlotMenu = true
                                                            }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Place, contentDescription = "Move slot", tint = cardTokens.accent, modifier = Modifier.size(11.dp))
                                                                Text(
                                                                    text = widget.placement.shortLabel,
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = cardTokens.inkPrimary
                                                                )
                                                            }
                                                        }
                                                        DropdownMenu(
                                                            expanded = showSlotMenu,
                                                            onDismissRequest = { showSlotMenu = false }
                                                        ) {
                                                            UniversalWidgetPlacement.entries.forEach { targetSlot ->
                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Text(
                                                                            text = if (targetSlot == widget.placement) "✓ ${targetSlot.label}" else targetSlot.label,
                                                                            fontWeight = if (targetSlot == widget.placement) FontWeight.Bold else FontWeight.Normal
                                                                        )
                                                                    },
                                                                    onClick = {
                                                                        showSlotMenu = false
                                                                        haptics.buttonPress()
                                                                        onUpdateLayout(
                                                                            UniversalWidgetLayoutStore.setPlacement(layout, widget.id, targetSlot)
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = cardTokens.accentSoft,
                                                        shadowElevation = 0.dp,
                                                        modifier = Modifier.clickable {
                                                            haptics.segmentSwitch()
                                                            onUpdateLayout(UniversalWidgetLayoutStore.toggleMode(layout, widget.id))
                                                        }
                                                    ) {
                                                        Text(
                                                            text = widget.mode.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = cardTokens.accent,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                    if (widget.kind.origin.edition != hostEdition) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = cardTokens.trackBg,
                                                            shadowElevation = 0.dp,
                                                            modifier = Modifier.clickable {
                                                                haptics.segmentSwitch()
                                                                onUpdateLayout(UniversalWidgetLayoutStore.toggleOriginStyle(layout, widget.id))
                                                            }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Palette, contentDescription = null, tint = cardTokens.inkSecondary, modifier = Modifier.size(11.dp))
                                                                Text(
                                                                    text = if (widget.useOriginStyle) widget.kind.origin.label else hostEdition.name.lowercase().replaceFirstChar { it.uppercase() },
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = cardTokens.inkPrimary
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = cardTokens.trackBg,
                                                        shadowElevation = 0.dp,
                                                        modifier = Modifier.clickable {
                                                            haptics.buttonPress()
                                                            onUpdateLayout(UniversalWidgetLayoutStore.resize(layout, widget.id))
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.OpenInFull, contentDescription = "Resize", tint = cardTokens.inkSecondary, modifier = Modifier.size(11.dp))
                                                            Text(
                                                                text = widget.size.label,
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = cardTokens.inkPrimary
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
                        }
                    }
                }
            }

            // Floating lifted card overlay — matches exact slot width and stays cleanly within board bounds
            val activeDragWidget = draggingId?.let { id -> layout.firstOrNull { it.id == id } }
            if (activeDragWidget != null && draggedCardSizePx.width > 0) {
                val relOffset = dragPointerRoot - boardOriginInRoot - dragTouchOffsetInCard
                val maxRelX = (boardSizePx.width - draggedCardSizePx.width).coerceAtLeast(0).toFloat()
                val clampedX = relOffset.x.coerceIn(0f, maxRelX)
                val dragEdition = if (activeDragWidget.useOriginStyle) activeDragWidget.kind.origin.edition else hostEdition
                val dragTokens = resolveThemeSurfaceTokens(dragEdition)
                val liftScale by animateFloatAsState(
                    targetValue = if (resolved.reducedMotion) 1f else 1.03f,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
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
                            clip = false
                        }
                ) {
                    UniversalWidgetCardHost(
                        renderEdition = dragEdition,
                        cornerRadiusDp = 22,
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

@Composable
private fun UniversalWidgetCardHost(
    renderEdition: AppEdition,
    cornerRadiusDp: Int = 22,
    selectedBorder: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val resolved = ExecutingTheme.resolved
    val isDark = resolved.isDark
    val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
        edition = renderEdition,
        isDark = isDark,
        selectedId = resolved.editionAccentId,
        accentIntensity = resolved.accentIntensity
    )

    when (renderEdition) {
        AppEdition.AURA -> {
            val auraPalette = remember(isDark, accentOverride) { buildAuraPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalAuraColors provides auraPalette) {
                AuraCard(
                    modifier = modifier.then(
                        if (selectedBorder) Modifier.border(1.5.dp, auraPalette.accent, RoundedCornerShape(cornerRadiusDp.dp)) else Modifier
                    ),
                    cornerRadius = cornerRadiusDp.dp,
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
                    modifier = modifier,
                    cornerRadius = cornerRadiusDp.dp,
                    elevated = true,
                    selectedBorder = selectedBorder,
                    padding = PaddingValues(14.dp),
                    onClick = onClick
                ) {
                    content()
                }
            }
        }
        AppEdition.VERTEX -> {
            val vertexPalette = remember(isDark, resolved.effectiveGlassIntensity, accentOverride) {
                vertexColorsFor(isDark, resolved.effectiveGlassIntensity, accentOverride)
            }
            CompositionLocalProvider(LocalVertexColors provides vertexPalette) {
                VertexGlassCard(
                    modifier = modifier,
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
                    modifier = modifier,
                    cornerRadius = cornerRadiusDp.dp,
                    borderBrush = if (selectedBorder) {
                        Brush.linearGradient(listOf(neonPalette.cyan, neonPalette.magenta))
                    } else null,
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
                    modifier = modifier,
                    cornerRadius = cornerRadiusDp.dp,
                    borderColor = if (selectedBorder) luminaPalette.violet else null,
                    onClick = onClick
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        content()
                    }
                }
            }
        }
        AppEdition.VANGUARD -> {
            val vanguardPalette = remember(isDark, accentOverride) { buildVanguardPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalVanguardColors provides vanguardPalette) {
                VanguardComicPanel(
                    modifier = modifier.then(
                        if (selectedBorder) Modifier.border(2.dp, vanguardPalette.accent, RoundedCornerShape(16.dp)) else Modifier
                    ),
                    cornerRadius = 16.dp,
                    halftoneAccent = true,
                    padding = PaddingValues(14.dp),
                    onClick = onClick
                ) {
                    content()
                }
            }
        }
        AppEdition.IRON_REALM -> {
            val irPalette = remember(isDark, accentOverride) { buildIronRealmPalette(isDark, accentOverride) }
            CompositionLocalProvider(LocalIronRealmColors provides irPalette) {
                IronRealmIronPanel(
                    modifier = modifier.then(
                        if (selectedBorder) Modifier.border(2.dp, irPalette.accent, RoundedCornerShape(14.dp)) else Modifier
                    ),
                    cornerRadius = 14.dp,
                    accentHighlight = true,
                    padding = PaddingValues(14.dp),
                    onClick = onClick
                ) {
                    content()
                }
            }
        }
        AppEdition.CLASSIC -> {
            val colors = ExecutingTheme.colors
            ExecutingCard(
                modifier = modifier.then(
                    if (selectedBorder) Modifier.border(1.5.dp, colors.accent, RoundedCornerShape(16.dp)) else Modifier
                ),
                elevated = true,
                customPadding = PaddingValues(14.dp),
                onClick = onClick
            ) {
                content()
            }
        }
    }
}

@Composable
private fun UniversalWidgetContent(
    widget: UniversalWidgetInstance,
    renderEdition: AppEdition,
    tokens: WidgetSurfaceTokens,
    data: UniversalWidgetBoardData,
    metrics: ComputedBoardMetrics,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenFocus: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val compact = widget.mode == UniversalWidgetMode.COMPACT

    when (widget.kind) {
        UniversalWidgetKind.AURA_EXECUTION_SCORE -> {
            val positive = metrics.scoreDelta >= 0
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            val priorityHabits = remember(metrics.scheduledToday, data.activeHabits) {
                val explicit = metrics.scheduledToday.filter { it.isTopThree }
                if (explicit.isNotEmpty()) explicit.take(3)
                else metrics.scheduledToday.take(3)
            }
            val limit = if (compact) 2 else 3
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (widget.kind == UniversalWidgetKind.AURA_TOP_PRIORITIES) "Top 3 Priorities" else "Top Priorities",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.inkPrimary
                        )
                    }
                    Text(
                        text = "${priorityHabits.size} pinned",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkMuted
                    )
                }
                if (priorityHabits.isEmpty()) {
                    Text(
                        text = "Pin habits in Tasks/Habits to track top priorities here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                } else {
                    priorityHabits.take(limit).forEach { habit ->
                        val done = HabitScheduleEngine.resolveDayState(
                            habit,
                            metrics.today,
                            metrics.todayLogsMap[habit.id],
                            metrics.today
                        ) == HabitDayState.COMPLETED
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
                                text = habit.name,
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
            }
        }

        UniversalWidgetKind.AURA_FOCUS_DISCIPLINE -> {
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

        UniversalWidgetKind.AURA_MULTI_DAY_TIMELINE -> {
            val daySpan = if (compact) 2 else 3
            val timelineDays = remember(metrics.today, daySpan) {
                (daySpan downTo 0).map { metrics.today.plusDays(it.toLong()) }
            }
            val logsByDate = remember(data.allLogs) {
                data.allLogs.groupBy { it.dateIso }.mapValues { (_, l) -> l.associateBy { it.habitId } }
            }
            var completedExpanded by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(tokens.accentSoft)
                            .clickable { onOpenHabits() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Full Year",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.accent
                        )
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                    }
                }

                timelineDays.forEachIndexed { dayIndex, day ->
                    val iso = day.toString()
                    val isToday = day == metrics.today
                    val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(day, metrics.today)
                    val sched = data.activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, day) }
                    val dayLogs = logsByDate[iso].orEmpty()
                    val doneCount = sched.count {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) == HabitDayState.COMPLETED
                    }
                    val activeList = sched.filter {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogs[it.id], metrics.today) != HabitDayState.COMPLETED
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
                        // Timeline spine + node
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
                                    Text(
                                        text = "$doneCount/${sched.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.inkSecondary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Add",
                                        tint = tokens.inkMuted,
                                        modifier = Modifier.size(15.dp).clickable { onOpenHabits() }
                                    )
                                }
                            }

                            activeList.take(if (compact) 2 else 3).forEach { habit ->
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
                                    if (dateEditable) {
                                        Box(
                                            modifier = Modifier
                                                .size(17.dp)
                                                .clip(CircleShape)
                                                .border(1.4.dp, tokens.inkMuted.copy(alpha = 0.65f), CircleShape)
                                                .clickable { onToggleHabitToday(habit) }
                                        )
                                    }
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = tokens.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = tokens.inkMuted, modifier = Modifier.size(14.dp))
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (dateEditable) Modifier.clickable { onToggleHabitToday(habit) }
                                                    else Modifier
                                                )
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            if (dateEditable) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clip(CircleShape)
                                                        .background(tokens.mint),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                                                }
                                            }
                                            Text(
                                                text = habit.name,
                                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                                color = tokens.inkMuted,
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
            val shown = blockItems.take(if (compact) 2 else 3)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    shown.forEachIndexed { idx, (title, range, done) ->
                        val (startM, endM) = range
                        val durMin = (endM - startM).coerceAtLeast(15)
                        val durLabel = if (durMin >= 60) "${durMin / 60}h" + (if (durMin % 60 > 0) " ${durMin % 60}m" else "") else "${durMin}m"
                        val capsuleHeight = (44f + ((durMin - 15).coerceIn(0, 120) / 120f) * 26f).dp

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
                                    .width(34.dp)
                                    .height(capsuleHeight)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(
                                        if (done) Brush.verticalGradient(listOf(tokens.mint, tokens.accentDeep))
                                        else Brush.verticalGradient(listOf(tokens.accentSoft, tokens.trackBg))
                                    )
                                    .border(
                                        1.dp,
                                        if (done) tokens.mint else tokens.accent.copy(alpha = 0.32f),
                                        RoundedCornerShape(17.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = if (done) Color.White else tokens.accent,
                                    modifier = Modifier.size(16.dp)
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

                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (done) tokens.mint else Color.Transparent)
                                    .border(1.4.dp, if (done) tokens.mint else tokens.inkMuted.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }

                        if (idx < shown.lastIndex) {
                            val nextStart = shown[idx + 1].second.first
                            val gapMin = (nextStart - endM).coerceAtLeast(0)
                            if (gapMin >= 5) {
                                val gapStr = if (gapMin >= 60) "${gapMin / 60}h ${gapMin % 60}m gap" else "${gapMin} min gap"
                                Row(
                                    modifier = Modifier.padding(start = 60.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Canvas(modifier = Modifier.width(12.dp).height(14.dp)) {
                                        drawLine(
                                            color = tokens.inkMuted.copy(alpha = 0.45f),
                                            start = Offset(size.width / 2f, 0f),
                                            end = Offset(size.width / 2f, size.height),
                                            strokeWidth = 1.4.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                        )
                                    }
                                    Text(
                                        text = gapStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        UniversalWidgetKind.MOCHI_CONSISTENCY_RING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Consistency", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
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
                    MochiClayTarget3D(size = if (compact) 52.dp else 68.dp)
                } else {
                    ExecutingProgressRing(
                        progress = metrics.weeklyRatePercent / 100f,
                        centerLabel = "${metrics.weeklyRatePercent}%",
                        size = if (compact) 56.dp else 68.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                }
            }
        }

        UniversalWidgetKind.MOCHI_WEEKLY_ACTIVITY -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Weekly Activity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    Text("This week", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
                }
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayWeeklyChart(dayValues = metrics.weekDayFractions, chartHeight = if (compact) 80.dp else 104.dp)
                } else {
                    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 76.dp else 98.dp),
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

        UniversalWidgetKind.MOCHI_STREAK_FLAME -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (renderEdition == AppEdition.MOCHI) {
                    MochiClayFlame3D(size = 24.dp, animate = metrics.bestStreak > 0)
                } else {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = tokens.flame, modifier = Modifier.size(22.dp))
                }
                Text("${metrics.bestStreak}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                Text(if (compact) "Streak" else "Day Streak", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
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
                    Text("Focus", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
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
                    Text("Today's Progress", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogHydration() },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (renderEdition == AppEdition.MOCHI) {
                        MochiClayIcon3D(iconKey = "water", size = 24.dp)
                    } else {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = tokens.sky, modifier = Modifier.size(20.dp))
                    }
                    Text("Water", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                }
                Text("${metrics.hydrationCount} / ${metrics.hydrationTarget}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                Text(if (compact) "Hydration" else "Tap to +1 glass", style = MaterialTheme.typography.labelSmall, color = tokens.sky)
            }
        }

        UniversalWidgetKind.MOCHI_UPCOMING_REMINDERS -> {
            val withReminders = remember(data.activeHabits) {
                data.activeHabits
                    .filter { it.reminderMode != ReminderMode.NONE && it.reminderTimeMinutes != null }
                    .sortedBy { it.reminderTimeMinutes }
                    .take(if (compact) 1 else 2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    Text("Reminders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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

        UniversalWidgetKind.VERTEX_EXECUTION_SCORE -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("VERTEX SCORE PULSE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                    Text("${metrics.executionScore}%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.accent)
                }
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

        UniversalWidgetKind.VERTEX_HERO_RING -> {
            val frac = if (metrics.totalTodayCount == 0) 0f else metrics.completedTodayCount.toFloat() / metrics.totalTodayCount.toFloat()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (renderEdition == AppEdition.VERTEX) {
                    VertexHeroRing(
                        progress = frac,
                        centerLabel = if (metrics.totalTodayCount == 0) "No Data" else "${metrics.completedTodayCount}/${metrics.totalTodayCount}",
                        subLabel = "${metrics.completionPct}%",
                        size = if (compact) 64.dp else 78.dp
                    )
                } else {
                    ExecutingProgressRing(
                        progress = frac,
                        centerLabel = "${metrics.completionPct}%",
                        size = if (compact) 60.dp else 72.dp,
                        strokeWidth = 6.dp,
                        progressColor = tokens.accent
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Target Lock", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
            val labels = listOf("M", "T", "W", "T", "F", "S", "S")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (widget.kind == UniversalWidgetKind.NEON_WEEK_MATRIX) "WEEKLY MATRIX" else "Tactical Week",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                    color = tokens.inkSecondary
                )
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
                        size = if (compact) 80.dp else 98.dp,
                        strokeDp = 8.dp,
                        hasData = metrics.totalTodayCount > 0
                    )
                } else {
                    ExecutingProgressRing(
                        progress = metrics.completionPct / 100f,
                        centerLabel = "${metrics.completionPct}%",
                        size = if (compact) 74.dp else 90.dp,
                        strokeWidth = 7.dp,
                        progressColor = tokens.accent
                    )
                }
            }
        }

        UniversalWidgetKind.NEON_TELEMETRY_STACK -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TELEMETRY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Energy Wave", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    Text("${metrics.weeklyRatePercent}% avg", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tokens.accent)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(if (compact) 46.dp else 64.dp)) {
                    val pts = metrics.weekDayFractions.ifEmpty { listOf(0.3f, 0.5f, 0.7f) }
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
        }

        UniversalWidgetKind.LUMINA_BEST_TIME -> {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text("Peak Window", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.inkSecondary)
                }
                Text(metrics.bestTimeLabel, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tokens.inkPrimary)
                Text("Optimal focus cadence", style = MaterialTheme.typography.labelSmall, color = tokens.inkMuted)
            }
        }

        UniversalWidgetKind.LUMINA_SUNRISE_RING -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Sunrise Momentum", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                    Text("${metrics.completedTodayCount} of ${metrics.totalTodayCount} completed", style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
                }
                ExecutingProgressRing(
                    progress = metrics.completionPct / 100f,
                    centerLabel = "${metrics.completionPct}%",
                    size = if (compact) 54.dp else 66.dp,
                    strokeWidth = 6.dp,
                    progressColor = tokens.accent
                )
            }
        }

        UniversalWidgetKind.VANGUARD_HERO_STATS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "VANGUARD CONSISTENCY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                        color = tokens.accent
                    )
                    Text(
                        "${metrics.consistency30Pct}%",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        ),
                        color = tokens.inkPrimary
                    )
                    Text(
                        "${metrics.bestStreak}d streak · ${metrics.completedTodayCount}/${metrics.totalTodayCount} today",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
                VanguardTargetIllustration(size = if (compact) 54.dp else 66.dp)
            }
        }

        UniversalWidgetKind.VANGUARD_WEEKLY_BARS -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Weekly Progress",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        ),
                        color = tokens.inkPrimary
                    )
                    Text(
                        "${metrics.weeklyRatePercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = tokens.accent
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(if (compact) 42.dp else 56.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val bars = metrics.weekDayFractions.ifEmpty { List(7) { 0f } }
                    bars.forEach { frac ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(frac.coerceIn(0.10f, 1f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (frac > 0f) tokens.accent else tokens.trackBg)
                                .border(1.2.dp, tokens.inkPrimary.copy(alpha = 0.55f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        )
                    }
                }
            }
        }

        UniversalWidgetKind.VANGUARD_FOCUS_MISSION -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text(
                        "Focus Mission",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                        ),
                        color = tokens.inkPrimary
                    )
                }
                Text(
                    "Start a deep-work comic sprint",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        UniversalWidgetKind.IRON_REALM_QUEST_PROGRESS -> {
            val themeColors = ExecutingTheme.colors
            val irPalette = remember(themeColors.isDark, themeColors.accent) {
                buildIronRealmPalette(themeColors.isDark, themeColors.accent)
            }
            CompositionLocalProvider(LocalIronRealmColors provides irPalette) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IronRealmCrownEmblem(size = if (compact) 26.dp else 32.dp)
                            Text(
                                "Realm Quest Progress",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.inkPrimary
                            )
                        }
                        Text(
                            "${metrics.weeklyRatePercent}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accent
                        )
                    }
                    IronRealmEngravedProgressBar(
                        progress = (metrics.weeklyRatePercent / 100f).coerceIn(0f, 1f),
                        height = if (compact) 8.dp else 10.dp
                    )
                    Text(
                        "${metrics.bestStreak}d fire streak · ${metrics.completedTodayCount}/${metrics.totalTodayCount} quests today",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }

        UniversalWidgetKind.IRON_REALM_WEEKLY_ACTIVITY -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Realm Weekly Activity",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                    Text(
                        "${metrics.weeklyRatePercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accent
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(if (compact) 42.dp else 56.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val bars = metrics.weekDayFractions.ifEmpty { List(7) { 0f } }
                    bars.forEach { frac ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(frac.coerceIn(0.10f, 1f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(if (frac > 0f) tokens.accent else tokens.trackBg)
                                .border(1.dp, tokens.accent.copy(alpha = 0.45f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                        )
                    }
                }
            }
        }

        UniversalWidgetKind.IRON_REALM_FOCUS_VIGIL -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text(
                        "Focus Vigil",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.inkPrimary
                    )
                }
                Text(
                    "Enter the citadel deep-focus vigil",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        UniversalWidgetKind.CLASSIC_QUICK_ACTIONS -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick Actions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile("Focus", Icons.Outlined.PlayArrow, tokens, Modifier.weight(1f), onOpenFocus)
                    QuickActionTile("Habits", Icons.Outlined.CheckCircle, tokens, Modifier.weight(1f), onOpenHabits)
                    QuickActionTile("Water", Icons.Outlined.WaterDrop, tokens, Modifier.weight(1f), onLogHydration)
                    QuickActionTile("Goals", Icons.Outlined.Flag, tokens, Modifier.weight(1f), onOpenGoals)
                }
            }
        }

        UniversalWidgetKind.CLASSIC_MONTHLY_CONSISTENCY -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Monthly Consistency", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tokens.inkPrimary)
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
                Text("TODAY'S INTENTION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = tokens.inkMuted)
                Text(intention, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tokens.inkPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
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
private fun WidgetActionPill(
    label: String,
    bg: Color,
    ink: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = Modifier
            .defaultMinSize(minWidth = 46.dp)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ink,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalWidgetGallerySheet(
    hostEdition: AppEdition,
    currentLayout: List<UniversalWidgetInstance>,
    data: UniversalWidgetBoardData,
    initialPlacement: UniversalWidgetPlacement = UniversalWidgetPlacement.HOME_BOTTOM,
    replacingWidgetId: String? = null,
    onAddWidget: (UniversalWidgetKind, Boolean) -> Unit = { _, _ -> },
    onAddWidgetToPlacement: ((UniversalWidgetKind, Boolean, UniversalWidgetPlacement) -> Unit)? = null,
    onReplaceWidget: ((String, UniversalWidgetKind, Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val hostTokens = resolveThemeSurfaceTokens(hostEdition)
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val metrics = rememberComputedMetrics(data)

    var selectedFilter by remember { mutableStateOf<WidgetOriginTheme?>(null) }
    var useOriginStyleOnAdd by remember { mutableStateOf(true) }
    var targetPlacement by remember(initialPlacement) { mutableStateOf(initialPlacement) }

    val filteredKinds = remember(selectedFilter) {
        if (selectedFilter == null) UniversalWidgetKind.entries
        else UniversalWidgetKind.entries.filter { it.origin == selectedFilter }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (replacingWidgetId != null) "Replace Widget" else "Widget Gallery",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (replacingWidgetId != null) {
                            "Pick a widget to swap cleanly into ${targetPlacement.label}"
                        } else {
                            "Pin widgets anywhere — Home, Habits, Planner, or Insights"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                WidgetActionPill(
                    label = if (useOriginStyleOnAdd) "Style: Origin" else "Style: Match",
                    bg = hostTokens.accentSoft,
                    ink = hostTokens.accent,
                    borderColor = hostTokens.accent.copy(alpha = 0.35f),
                    onClick = {
                        haptics.segmentSwitch()
                        useOriginStyleOnAdd = !useOriginStyleOnAdd
                    }
                )
            }

            // Placement selector pills (when adding new widget)
            if (replacingWidgetId == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Place in:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textTertiary,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    UniversalWidgetPlacement.entries.forEach { slot ->
                        GalleryFilterChip(
                            label = slot.shortLabel,
                            selected = targetPlacement == slot,
                            accent = hostTokens.accent,
                            trackBg = colors.surfaceRecessed,
                            ink = colors.textSecondary,
                            onClick = {
                                haptics.segmentSwitch()
                                targetPlacement = slot
                            }
                        )
                    }
                }
            }

            // Theme filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GalleryFilterChip(
                    label = "All (${UniversalWidgetKind.entries.size})",
                    selected = selectedFilter == null,
                    accent = hostTokens.accent,
                    trackBg = colors.surfaceRecessed,
                    ink = colors.textSecondary,
                    onClick = {
                        haptics.segmentSwitch()
                        selectedFilter = null
                    }
                )
                WidgetOriginTheme.entries.forEach { origin ->
                    GalleryFilterChip(
                        label = origin.label,
                        selected = selectedFilter == origin,
                        accent = hostTokens.accent,
                        trackBg = colors.surfaceRecessed,
                        ink = colors.textSecondary,
                        onClick = {
                            haptics.segmentSwitch()
                            selectedFilter = origin
                        }
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 30.dp),
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                items(filteredKinds, key = { it.name }) { kind ->
                    val existingCount = currentLayout.count { it.kind == kind }
                    val previewEdition = if (useOriginStyleOnAdd) kind.origin.edition else hostEdition
                    val previewTokens = resolveThemeSurfaceTokens(previewEdition)
                    val previewInstance = remember(kind, useOriginStyleOnAdd) {
                        UniversalWidgetInstance(
                            id = "preview_${kind.name}",
                            kind = kind,
                            size = kind.defaultSize,
                            mode = UniversalWidgetMode.COMPACT,
                            useOriginStyle = useOriginStyleOnAdd
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = previewTokens.accentSoft,
                                            shadowElevation = 0.dp
                                        ) {
                                            Text(
                                                text = kind.origin.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                                color = previewTokens.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = kind.defaultSize.label + if (existingCount > 0) " · $existingCount active" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                    Text(
                                        text = kind.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = kind.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = hostTokens.accent,
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.clickable {
                                        haptics.buttonPress()
                                        if (replacingWidgetId != null && onReplaceWidget != null) {
                                            onReplaceWidget(replacingWidgetId, kind, useOriginStyleOnAdd)
                                        } else if (onAddWidgetToPlacement != null) {
                                            onAddWidgetToPlacement(kind, useOriginStyleOnAdd, targetPlacement)
                                        } else {
                                            onAddWidget(kind, useOriginStyleOnAdd)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (replacingWidgetId != null) "Replace" else "+ Add",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            // Live Theme Preview Frame
                            UniversalWidgetCardHost(
                                renderEdition = previewEdition,
                                cornerRadiusDp = 18,
                                selectedBorder = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                UniversalWidgetContent(
                                    widget = previewInstance,
                                    renderEdition = previewEdition,
                                    tokens = previewTokens,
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
    }
}

@Composable
private fun GalleryFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    trackBg: Color,
    ink: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent else trackBg,
        shadowElevation = 0.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) Color.White else ink,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

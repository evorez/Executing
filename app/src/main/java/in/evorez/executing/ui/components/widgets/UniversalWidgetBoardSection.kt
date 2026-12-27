package `in`.evorez.executing.ui.components.widgets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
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
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.screens.aura.buildAuraPalette
import `in`.evorez.executing.ui.screens.lumina.buildLuminaPalette
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.neonColorsFor
import `in`.evorez.executing.ui.screens.vertex.vertexColorsFor
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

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
    val activeLayout = if (isSessionEditingHere) session?.draftLayout ?: layout else layout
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
            UniversalWidgetEmptySlotCard(
                placement = placement,
                effectiveEditMode = effectiveEditMode,
                canCustomizeWidgets = canCustomizeWidgets,
                hostTokens = hostTokens,
                onOpenGalleryHere = openGalleryHere,
                onTriggerEnterEdit = triggerEnterEdit
            )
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
                                Box(modifier = Modifier.weight(1f)) {
                                    UniversalWidgetBoardGridCard(
                                        widget = widget,
                                        flatIndex = flatIndex,
                                        slotCount = slotItems.size,
                                        hostEdition = hostEdition,
                                        placement = placement,
                                        data = data,
                                        metrics = metrics,
                                        effectiveEditMode = effectiveEditMode,
                                        canCustomizeWidgets = canCustomizeWidgets,
                                        isBeingDragged = draggingId == widget.id,
                                        anyDragging = draggingId != null,
                                        session = session,
                                        latestLayoutProvider = { latestLayout },
                                        boardOriginProvider = { boardOriginInRoot },
                                        slotBounds = slotBounds,
                                        onStartDrag = { id, startOffset, cardSize, boundsTopLeft ->
                                            preDragLayoutSnapshot = latestLayout
                                            draggingId = id
                                            dragTouchOffsetInCard = startOffset
                                            draggedCardSizePx = cardSize
                                            dragPointerRoot = boundsTopLeft + startOffset
                                        },
                                        onDragDelta = { id, delta ->
                                            dragPointerRoot += delta
                                            tryLiveReorder(id, dragPointerRoot, dragTouchOffsetInCard, draggedCardSizePx)
                                        },
                                        onEndDrag = {
                                            val snap = preDragLayoutSnapshot
                                            if (snap != null && session != null && session.isEditing) {
                                                session.commitLiveReorder(snap)
                                            }
                                            preDragLayoutSnapshot = null
                                            draggingId = null
                                        },
                                        onCancelDrag = {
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
                                        onTriggerEnterEdit = triggerEnterEdit,
                                        onCommitEditChange = commitEditChange,
                                        onOpenReplaceHere = openReplaceHere,
                                        onToggleHabitToday = onToggleHabitToday,
                                        onToggleTask = onToggleTask,
                                        onOpenHabitDetail = onOpenHabitDetail,
                                        onOpenFocus = onOpenFocus,
                                        onOpenHabits = onOpenHabits,
                                        onOpenInsights = onOpenInsights,
                                        onOpenGoals = onOpenGoals,
                                        onLogHydration = onLogHydration,
                                        onToggleDiscipline = onToggleDiscipline
                                    )
                                }
                            }
                        }
                        if (packedRow.widgets.size == 1 && packedRow.widgets.first().size.columnSpan == 1 && responsiveMaxColumns >= 2) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            val activeDragWidget = draggingId?.let { id -> activeLayout.firstOrNull { it.id == id } }
            if (activeDragWidget != null && draggedCardSizePx.width > 0) {
                UniversalWidgetFloatingDragOverlay(
                    activeDragWidget = activeDragWidget,
                    hostEdition = hostEdition,
                    data = data,
                    metrics = metrics,
                    dragPointerRoot = dragPointerRoot,
                    boardOriginInRoot = boardOriginInRoot,
                    dragTouchOffsetInCard = dragTouchOffsetInCard,
                    boardSizePx = boardSizePx,
                    draggedCardSizePx = draggedCardSizePx
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UniversalWidgetEmptySlotCard(
    placement: UniversalWidgetPlacement,
    effectiveEditMode: Boolean,
    canCustomizeWidgets: Boolean,
    hostTokens: WidgetSurfaceTokens,
    onOpenGalleryHere: () -> Unit,
    onTriggerEnterEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (effectiveEditMode) hostTokens.accentSoft.copy(alpha = 0.45f) else hostTokens.surface.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (effectiveEditMode) hostTokens.accent.copy(alpha = 0.5f) else hostTokens.border),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (canCustomizeWidgets) {
                    Modifier.combinedClickable(
                        onClick = { if (effectiveEditMode) onOpenGalleryHere() },
                        onLongClick = onTriggerEnterEdit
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
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_add_widget), tint = hostTokens.accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

package `in`.evorez.executing.ui.screens.mochi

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

data class MochiWidgetBoardData(
    val activeHabits: List<HabitEntity>,
    val allLogs: List<HabitLogEntity>,
    val focusSessions: List<FocusSessionEntity>,
    val trackers: List<PersonalTrackerEntity>,
    val trackerLogs: List<TrackerLogEntity>,
    val todayCompleted: Int,
    val todayTotal: Int,
    val bestStreak: Int,
    val weeklyRatePercent: Int,
    val weekDelta: Int,
    val weekDayFractions: List<Float>,
    val activeFocusRunning: Boolean
)

@Composable
fun MochiWidgetBoardSection(
    layout: List<MochiWidgetInstance>,
    data: MochiWidgetBoardData,
    editMode: Boolean,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onOpenGallery: () -> Unit,
    onUpdateLayout: (List<MochiWidgetInstance>) -> Unit,
    onOpenTab: (MochiTab) -> Unit,
    onOpenFocus: () -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    onLogHydration: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = palette.purpleBottom,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (editMode) "Editing Widgets" else "Clay Widgets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editMode) {
                    MochiMiniActionPill(
                        label = "Reset",
                        onClick = {
                            haptics.buttonPress()
                            onUpdateLayout(MochiWidgetLayoutStore.defaultLayout())
                        }
                    )
                    MochiMiniActionPill(
                        label = "+ Gallery",
                        accented = true,
                        onClick = {
                            haptics.buttonPress()
                            onOpenGallery()
                        }
                    )
                    MochiMiniActionPill(
                        label = "Done",
                        accented = true,
                        onClick = {
                            haptics.buttonPress()
                            onExitEditMode()
                        }
                    )
                } else {
                    MochiMiniActionPill(
                        label = "Edit",
                        onClick = {
                            haptics.buttonPress()
                            onEnterEditMode()
                        }
                    )
                    MochiMiniActionPill(
                        label = "+ Gallery",
                        accented = true,
                        onClick = {
                            haptics.buttonPress()
                            onOpenGallery()
                        }
                    )
                }
            }
        }

        if (layout.isEmpty()) {
            MochiClayCard(
                cornerRadius = 24.dp,
                padding = PaddingValues(18.dp),
                onClick = onOpenGallery
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "No widgets pinned",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Tap to open Widget Gallery and pin clay modules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.purpleBottom,
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            return
        }

        // Group widgets into 2-column rows (columnSpan 1 pairs up, columnSpan 2 takes full row)
        val rows = remember(layout) {
            val out = mutableListOf<List<Pair<Int, MochiWidgetInstance>>>()
            var i = 0
            while (i < layout.size) {
                val cur = layout[i]
                if (cur.size.columnSpan >= 2) {
                    out.add(listOf(i to cur))
                    i += 1
                } else {
                    val next = layout.getOrNull(i + 1)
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

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (flatIndex, widget) ->
                        MochiModularWidgetCard(
                            widget = widget,
                            flatIndex = flatIndex,
                            totalCount = layout.size,
                            data = data,
                            editMode = editMode,
                            modifier = Modifier.weight(1f),
                            onLongPress = {
                                haptics.buttonPress()
                                onEnterEditMode()
                            },
                            onTap = {
                                if (!editMode) {
                                    when (widget.kind) {
                                        MochiWidgetKind.CONSISTENCY_RING,
                                        MochiWidgetKind.WEEKLY_ACTIVITY -> onOpenTab(MochiTab.STATUS)
                                        MochiWidgetKind.QUICK_FOCUS -> onOpenFocus()
                                        MochiWidgetKind.STREAK_FLAME -> onOpenTab(MochiTab.STATUS)
                                        MochiWidgetKind.TOP_PRIORITIES,
                                        MochiWidgetKind.DAILY_PROGRESS,
                                        MochiWidgetKind.UPCOMING_REMINDERS -> onOpenTab(MochiTab.PLAN)
                                        MochiWidgetKind.HYDRATION_PULSE -> onLogHydration()
                                    }
                                }
                            },
                            onMoveUp = {
                                if (flatIndex > 0) {
                                    haptics.segmentSwitch()
                                    onUpdateLayout(MochiWidgetLayoutStore.reorder(layout, flatIndex, flatIndex - 1))
                                }
                            },
                            onMoveDown = {
                                if (flatIndex < layout.lastIndex) {
                                    haptics.segmentSwitch()
                                    onUpdateLayout(MochiWidgetLayoutStore.reorder(layout, flatIndex, flatIndex + 1))
                                }
                            },
                            onDragSwap = { deltaSlots ->
                                val target = (flatIndex + deltaSlots).coerceIn(0, layout.lastIndex)
                                if (target != flatIndex) {
                                    haptics.segmentSwitch()
                                    onUpdateLayout(MochiWidgetLayoutStore.reorder(layout, flatIndex, target))
                                }
                            },
                            onResizeCycle = {
                                haptics.buttonPress()
                                onUpdateLayout(MochiWidgetLayoutStore.resize(layout, widget.id))
                            },
                            onToggleMode = {
                                haptics.segmentSwitch()
                                onUpdateLayout(MochiWidgetLayoutStore.toggleMode(layout, widget.id))
                            },
                            onRemove = {
                                haptics.buttonPress()
                                onUpdateLayout(MochiWidgetLayoutStore.removeWidget(layout, widget.id))
                            },
                            onToggleHabitToday = onToggleHabitToday
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MochiModularWidgetCard(
    widget: MochiWidgetInstance,
    flatIndex: Int,
    totalCount: Int,
    data: MochiWidgetBoardData,
    editMode: Boolean,
    onLongPress: () -> Unit,
    onTap: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragSwap: (Int) -> Unit,
    onResizeCycle: () -> Unit,
    onToggleMode: () -> Unit,
    onRemove: () -> Unit,
    onToggleHabitToday: (HabitEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val resolved = ExecutingTheme.resolved
    val reduced = resolved.reducedMotion
    val lite = resolved.liteMode
    val haptics = LocalExecutingHaptics.current

    var dragOffsetY by remember(widget.id) { mutableFloatStateOf(0f) }
    var isDragging by remember(widget.id) { mutableStateOf(false) }

    val jiggleDeg = if (editMode && !isDragging && !reduced && !lite) {
        val inf = rememberInfiniteTransition(label = "jiggle_${widget.id}")
        inf.animateFloat(
            initialValue = if (flatIndex % 2 == 0) -1.0f else 1.0f,
            targetValue = if (flatIndex % 2 == 0) 1.0f else -1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(190, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggleDeg"
        ).value
    } else 0f

    val liftScale by animateFloatAsState(
        targetValue = if (isDragging && !reduced) 1.04f else if (editMode && !reduced) 0.99f else 1f,
        animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "widgetLift"
    )

    val effectiveHeight = when (widget.mode) {
        MochiWidgetMode.COMPACT -> (widget.size.minHeightDp - 24).coerceAtLeast(88).dp
        MochiWidgetMode.EXPANDED -> widget.size.minHeightDp.dp
    }

    Box(
        modifier = modifier
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                rotationZ = jiggleDeg
                translationY = dragOffsetY
            }
            .animateContentSize(
                animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.72f, stiffness = 360f)
            )
    ) {
        MochiClayCard(
            cornerRadius = 24.dp,
            elevated = true,
            selectedBorder = editMode,
            padding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = effectiveHeight)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongPress
                )
        ) {
            // Widget body
            MochiWidgetContent(
                widget = widget,
                data = data,
                onToggleHabitToday = onToggleHabitToday
            )

            // Edit Mode controls bar
            AnimatedVisibility(visible = editMode) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Drag handle + snap arrows
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.clayWell)
                                    .pointerInput(widget.id, totalCount) {
                                        detectDragGestures(
                                            onDragStart = {
                                                isDragging = true
                                                dragOffsetY = 0f
                                                haptics.buttonPress()
                                            },
                                            onDragEnd = {
                                                val steps = (dragOffsetY / 95f).toInt()
                                                if (steps != 0) onDragSwap(steps)
                                                dragOffsetY = 0f
                                                isDragging = false
                                            },
                                            onDragCancel = {
                                                dragOffsetY = 0f
                                                isDragging = false
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-160f, 160f)
                                                if (abs(dragOffsetY) > 110f) {
                                                    val step = if (dragOffsetY > 0f) 1 else -1
                                                    onDragSwap(step)
                                                    dragOffsetY = 0f
                                                }
                                            }
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DragIndicator,
                                    contentDescription = "Drag to reorder",
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            if (flatIndex > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(palette.clayWell)
                                        .clickable(onClick = onMoveUp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = palette.inkPrimary, modifier = Modifier.size(13.dp))
                                }
                            }
                            if (flatIndex < totalCount - 1) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(palette.clayWell)
                                        .clickable(onClick = onMoveDown),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = palette.inkPrimary, modifier = Modifier.size(13.dp))
                                }
                            }
                        }

                        // Remove button
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.rose.copy(alpha = 0.16f))
                                .clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove widget", tint = palette.rose, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Compact / Expanded toggle
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.purpleSoft,
                            shadowElevation = 0.dp,
                            modifier = Modifier.clickable(onClick = onToggleMode)
                        ) {
                            Text(
                                text = widget.mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.purpleBottom,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        // Edge-handle resize pill (supports drag OR tap to cycle S -> M -> W -> L)
                        var resizeAccum by remember { mutableFloatStateOf(0f) }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.clayWell,
                            border = BorderStroke(1.dp, palette.divider),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .clickable(onClick = onResizeCycle)
                                .pointerInput(widget.id, widget.size) {
                                    detectDragGestures(
                                        onDragStart = { resizeAccum = 0f },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            resizeAccum += dragAmount.x + dragAmount.y
                                            if (abs(resizeAccum) > 48f) {
                                                onResizeCycle()
                                                resizeAccum = 0f
                                            }
                                        }
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInFull,
                                    contentDescription = "Resize widget",
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = widget.size.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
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
private fun MochiWidgetContent(
    widget: MochiWidgetInstance,
    data: MochiWidgetBoardData,
    onToggleHabitToday: (HabitEntity) -> Unit
) {
    val palette = LocalMochiColors.current
    val compact = widget.mode == MochiWidgetMode.COMPACT

    when (widget.kind) {
        MochiWidgetKind.CONSISTENCY_RING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Consistency",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkSecondary
                    )
                    Text(
                        text = "${data.weeklyRatePercent}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    if (!compact) {
                        val deltaTxt = when {
                            data.weekDelta > 0 -> "↑ +${data.weekDelta}% this week"
                            data.weekDelta < 0 -> "↓ ${data.weekDelta}% this week"
                            else -> "0% this week"
                        }
                        val deltaColor = when {
                            data.weekDelta > 0 -> palette.mint
                            data.weekDelta < 0 -> palette.flameOrange
                            else -> palette.inkSecondary
                        }
                        Text(
                            text = deltaTxt,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = deltaColor
                        )
                    }
                }
                MochiClayTarget3D(size = if (compact) 54.dp else 72.dp)
            }
        }

        MochiWidgetKind.WEEKLY_ACTIVITY -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Activity",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "This week",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted
                    )
                }
                MochiClayWeeklyChart(
                    dayValues = data.weekDayFractions,
                    chartHeight = if (compact) 86.dp else 112.dp
                )
            }
        }

        MochiWidgetKind.STREAK_FLAME -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MochiClayFlame3D(size = 24.dp, animate = data.bestStreak > 0)
                Text(
                    text = "${data.bestStreak}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                Text(
                    text = if (compact) "Streak" else "Day Streak",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary
                )
            }
        }

        MochiWidgetKind.QUICK_FOCUS -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MochiClayIcon3D(iconKey = "focus", size = 26.dp)
                    Text(
                        text = "Focus",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkSecondary
                    )
                }
                Text(
                    text = if (data.activeFocusRunning) "Active" else "25 min",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                if (!compact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = palette.purpleBottom, modifier = Modifier.size(14.dp))
                        Text("Tap to focus", style = MaterialTheme.typography.labelSmall, color = palette.purpleBottom)
                    }
                }
            }
        }

        MochiWidgetKind.DAILY_PROGRESS -> {
            val frac = if (data.todayTotal == 0) 0f else data.todayCompleted.toFloat() / data.todayTotal.toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's Progress",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "${data.todayCompleted} / ${data.todayTotal}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.purpleBottom
                    )
                }
                MochiClayProgressBar(progress = frac, height = if (compact) 10.dp else 13.dp)
            }
        }

        MochiWidgetKind.TOP_PRIORITIES -> {
            val today = rememberCurrentLocalDate()
            val todayIso = remember(today) { today.toString() }
            val logsMap = remember(data.allLogs, todayIso) {
                data.allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
            }
            val topList = remember(data.activeHabits, today) {
                data.activeHabits
                    .filter { HabitScheduleEngine.isScheduledOn(it, today) }
                    .sortedByDescending { it.isTopThree }
                    .take(if (compact) 2 else 3)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Top Priorities",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
                if (topList.isEmpty()) {
                    Text("No habits scheduled today", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                } else {
                    topList.forEach { habit ->
                        val done = HabitScheduleEngine.resolveDayState(habit, today, logsMap[habit.id], today) == HabitDayState.COMPLETED
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            MochiClayCheckmark(
                                checked = done,
                                size = 22.dp,
                                onClick = { onToggleHabitToday(habit) }
                            )
                        }
                    }
                }
            }
        }

        MochiWidgetKind.HYDRATION_PULSE -> {
            val today = rememberCurrentLocalDate()
            val todayIso = remember(today) { today.toString() }
            val water = remember(data.trackers) { data.trackers.firstOrNull { it.key == "water" } }
            val valToday = remember(data.trackerLogs, water?.id, todayIso) {
                data.trackerLogs.firstOrNull { it.trackerId == water?.id && it.dateIso == todayIso }?.value ?: 0.0
            }
            val target = water?.dailyTarget ?: 8.0
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MochiClayIcon3D(iconKey = "water", size = 26.dp)
                Text(
                    text = "${valToday.toInt()} / ${target.toInt()}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                Text(
                    text = if (compact) "Hydration" else "Tap to +1 glass",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.sky
                )
            }
        }

        MochiWidgetKind.UPCOMING_REMINDERS -> {
            val withReminders = remember(data.activeHabits) {
                data.activeHabits
                    .filter { it.reminderMode != ReminderMode.NONE && it.reminderTimeMinutes != null }
                    .sortedBy { it.reminderTimeMinutes }
                    .take(if (compact) 1 else 2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
                if (withReminders.isEmpty()) {
                    Text("No active habit reminders", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                } else {
                    withReminders.forEach { h ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = h.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatTime12Hour(h.reminderTimeMinutes ?: 480),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.purpleBottom
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MochiMiniActionPill(
    label: String,
    accented: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalMochiColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (accented) palette.purpleBottom else palette.clayElevated,
        border = BorderStroke(1.dp, if (accented) Color.White.copy(alpha = 0.25f) else palette.divider),
        shadowElevation = 0.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (accented) Color.White else palette.inkPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MochiWidgetGallerySheet(
    currentLayout: List<MochiWidgetInstance>,
    onAddWidget: (MochiWidgetKind) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.claySurface,
        contentColor = palette.inkPrimary,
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
                Column {
                    Text(
                        text = "MOCHI Widget Gallery",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Long-press any widget on Habits to reorder, resize or switch Compact/Expanded",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSecondary
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.heightIn(max = 460.dp)
            ) {
                items(MochiWidgetKind.entries, key = { it.name }) { kind ->
                    val existingCount = currentLayout.count { it.kind == kind }
                    MochiClayCard(
                        cornerRadius = 22.dp,
                        padding = PaddingValues(14.dp),
                        onClick = {
                            haptics.buttonPress()
                            onAddWidget(kind)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val previewKey = when (kind) {
                                    MochiWidgetKind.CONSISTENCY_RING -> "focus"
                                    MochiWidgetKind.WEEKLY_ACTIVITY -> "code"
                                    MochiWidgetKind.STREAK_FLAME -> "medit"
                                    MochiWidgetKind.TOP_PRIORITIES -> "book"
                                    MochiWidgetKind.QUICK_FOCUS -> "focus"
                                    MochiWidgetKind.DAILY_PROGRESS -> "workout"
                                    MochiWidgetKind.HYDRATION_PULSE -> "water"
                                    MochiWidgetKind.UPCOMING_REMINDERS -> "sleep"
                                }
                                MochiClayIcon3D(iconKey = previewKey, size = 40.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = kind.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = kind.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkSecondary
                                    )
                                    Text(
                                        text = "Default: ${kind.defaultSize.label}" + if (existingCount > 0) " · $existingCount active" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.purpleBottom
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.purpleBottom,
                                shadowElevation = 0.dp
                            ) {
                                Text(
                                    text = "+ Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

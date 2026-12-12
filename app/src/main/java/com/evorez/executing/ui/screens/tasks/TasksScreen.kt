package com.evorez.executing.ui.screens.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.evorez.executing.data.db.CustomTemplateEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.templates.BuiltInTemplates
import com.evorez.executing.data.templates.StarterTemplate
import com.evorez.executing.data.templates.TemplateTimeBlockItem
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.HabitStatsSummary
import com.evorez.executing.domain.engine.OverlapDetector
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.engine.formatTimeRange12Hour
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingConfirmDialog
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingPillChip
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.SectionHeader
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.TaskIconTile
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.formatFriendlyDate
import com.evorez.executing.ui.components.formatFriendlyDateIso
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.sharedTaskBounds
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInTemplateIds: Set<String> = emptySet(),
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    onSetExplicitState: (HabitEntity, String, HabitDayState) -> Unit,
    onSaveTask: (HabitEntity) -> Unit,
    onDuplicateHabit: (HabitEntity) -> Unit,
    onToggleTopThree: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onReorderHabits: (List<Long>) -> Unit,
    onRolloverTasks: (List<Long>, String) -> Unit,
    onApplyTemplateDay: (StarterTemplate, String) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit = {},
    onRestoreDefaultTemplates: () -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedIso = selectedDate.toString()
    val isFutureSelected = selectedDate.isAfter(today)
    val friendlySelected = remember(selectedDate, today) { formatFriendlyDateWithDay(selectedDate, today) }

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.minusDays(((selectedDate.dayOfWeek.value - 1).toLong()))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showArchived by remember { mutableStateOf(false) }

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HabitEntity?>(null) }
    var sheetDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var sheetDefaultStartMin by remember { mutableStateOf<Int?>(null) }
    var numericDialogHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var numericDialogDateIso by remember { mutableStateOf(today.toString()) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    // History section state: compact 7-day strip <-> expanded monthly calendar grid
    var historyExpanded by remember { mutableStateOf(false) }
    var showLegendDialog by remember { mutableStateOf(false) }
    var gridAnchorDate by remember { mutableStateOf(today) }
    var inspectedMonthDay by remember { mutableStateOf<LocalDate?>(null) }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsForSelectedDate = remember(allLogs, selectedIso) {
        allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
    }
    val completedOnceIds = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.habitId }.toSet()
    }

    val dayTasks = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }
    val timedTasks = remember(dayTasks) {
        dayTasks
            .filter { it.startTimeMinutes != null }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree }
                    .thenBy { it.startTimeMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val overlaps = remember(timedTasks) {
        OverlapDetector.detectTimedTaskOverlaps(timedTasks)
    }
    val pastIncompleteOnceTasks = remember(activeHabits, completedOnceIds, selectedIso) {
        activeHabits.filter {
            it.scheduleType == ScheduleType.ONCE &&
                it.startDateIso < selectedIso &&
                it.id !in completedOnceIds
        }
    }

    val sourceList = if (showArchived) archivedHabits else activeHabits
    var habitStatsById by remember { mutableStateOf<Map<Long, HabitStatsSummary>>(emptyMap()) }
    LaunchedEffect(sourceList, allLogs, today) {
        habitStatsById = withContext(Dispatchers.Default) {
            ExecutionStatsCalculator.computeStats(sourceList, allLogs, today, today, today = today).habitStats
        }
    }

    val categories = remember(sourceList) {
        listOf("All") + sourceList.map { it.category }.distinct().sorted()
    }

    val filteredCanonical = remember(sourceList, searchQuery, selectedCategory) {
        sourceList
            .filter { h ->
                (selectedCategory == "All" || h.category == selectedCategory) &&
                    (searchQuery.isBlank() || h.name.contains(searchQuery, ignoreCase = true) ||
                        h.description.contains(searchQuery, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }

    // Continuous finger-following drag-to-reorder state for the Task List
    var localTaskOrder by remember { mutableStateOf(filteredCanonical) }
    var draggingTaskId by remember { mutableStateOf<Long?>(null) }
    var settlingTaskId by remember { mutableStateOf<Long?>(null) }
    var taskDragOffsetY by remember { mutableFloatStateOf(0f) }
    val taskSettleAnim = remember { Animatable(0f) }

    LaunchedEffect(filteredCanonical, draggingTaskId, settlingTaskId) {
        if (draggingTaskId == null && settlingTaskId == null) {
            localTaskOrder = filteredCanonical
        }
    }

    // Continuous finger-following drag state for Timeline items (15m slot shifts on release)
    var draggingTimelineId by remember { mutableStateOf<Long?>(null) }
    var settlingTimelineId by remember { mutableStateOf<Long?>(null) }
    var timelineDragOffsetY by remember { mutableFloatStateOf(0f) }
    var timelinePreviewStartMin by remember { mutableStateOf<Int?>(null) }
    val timelineSettleAnim = remember { Animatable(0f) }

    val canDragReorderTasks = !showArchived && selectedCategory == "All" && searchQuery.isBlank()

    fun checkTaskSwap(draggedId: Long) {
        val visible = listState.layoutInfo.visibleItemsInfo
        val draggedInfo = visible.firstOrNull { it.key == "task_$draggedId" } ?: return
        val currentIdx = localTaskOrder.indexOfFirst { it.id == draggedId }
        if (currentIdx < 0) return
        val draggedItem = localTaskOrder[currentIdx]
        val draggedCenterY = draggedInfo.offset + taskDragOffsetY + draggedInfo.size / 2f

        val targetInfo = visible.firstOrNull { info ->
            val keyStr = info.key as? String ?: return@firstOrNull false
            if (!keyStr.startsWith("task_")) return@firstOrNull false
            val targetId = keyStr.removePrefix("task_").toLongOrNull() ?: return@firstOrNull false
            if (targetId == draggedId) return@firstOrNull false
            val targetIdx = localTaskOrder.indexOfFirst { it.id == targetId }
            if (targetIdx < 0) return@firstOrNull false
            // Respect star auto-sort boundary: starred tasks reorder within starred, unstarred within unstarred
            if (localTaskOrder[targetIdx].isTopThree != draggedItem.isTopThree) return@firstOrNull false
            val targetMidY = info.offset + info.size / 2f
            (targetIdx > currentIdx && draggedCenterY > targetMidY) ||
                (targetIdx < currentIdx && draggedCenterY < targetMidY)
        } ?: return

        val targetId = (targetInfo.key as String).removePrefix("task_").toLong()
        val targetIdx = localTaskOrder.indexOfFirst { it.id == targetId }
        if (targetIdx < 0) return

        val mutable = localTaskOrder.toMutableList()
        val moved = mutable.removeAt(currentIdx)
        mutable.add(targetIdx, moved)
        localTaskOrder = mutable
        taskDragOffsetY -= (targetInfo.offset - draggedInfo.offset)
        haptics.segmentSwitch()
    }

    // Edge auto-scroll loop while dragging either a Task card or a Timeline card
    LaunchedEffect(draggingTaskId, draggingTimelineId) {
        val activeTaskId = draggingTaskId
        val activeTimelineId = draggingTimelineId
        if (activeTaskId == null && activeTimelineId == null) return@LaunchedEffect
        val edgeZonePx = with(density) { 78.dp.toPx() }
        val maxStepPx = with(density) { 14.dp.toPx() }

        while (draggingTaskId != null || draggingTimelineId != null) {
            withFrameNanos { }
            val key = if (activeTaskId != null) "task_$activeTaskId" else "time_$activeTimelineId"
            val currentOffset = if (activeTaskId != null) taskDragOffsetY else timelineDragOffsetY
            val layoutInfo = listState.layoutInfo
            val info = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: continue

            val itemTop = info.offset + currentOffset
            val itemBottom = itemTop + info.size
            val vpStart = layoutInfo.viewportStartOffset.toFloat()
            val vpEnd = layoutInfo.viewportEndOffset.toFloat()

            val desiredDelta = when {
                itemTop < vpStart + edgeZonePx ->
                    -((vpStart + edgeZonePx - itemTop) / edgeZonePx).coerceIn(0f, 1f) * maxStepPx
                itemBottom > vpEnd - edgeZonePx ->
                    ((itemBottom - (vpEnd - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f) * maxStepPx
                else -> 0f
            }

            if (abs(desiredDelta) > 0.5f) {
                val consumed = listState.scrollBy(desiredDelta)
                if (abs(consumed) > 0.1f) {
                    if (activeTaskId != null) {
                        taskDragOffsetY += consumed
                        checkTaskSwap(activeTaskId)
                    } else if (activeTimelineId != null) {
                        timelineDragOffsetY += consumed
                    }
                }
            }
        }
    }

    fun openNewTaskSheet(
        schedule: ScheduleType = ScheduleType.DAILY,
        startMinutes: Int? = null
    ) {
        editingTask = null
        sheetDefaultSchedule = schedule
        sheetDefaultStartMin = startMinutes
        showTaskSheet = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Tasks",
            subtitle = "$friendlySelected · ${activeHabits.size} active",
            actions = {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = colors.surfaceElevated,
                    border = BorderStroke(ExecutingBorders.hairline, colors.border),
                    modifier = Modifier.clickable {
                        haptics.buttonPress()
                        onOpenRoutines()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Loop,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Routines",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary
                        )
                    }
                }
                IconButton(onClick = { searchExpanded = !searchExpanded }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search tasks",
                        tint = if (searchExpanded) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        openNewTaskSheet(schedule = ScheduleType.DAILY, startMinutes = null)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create task", tint = colors.accent, modifier = Modifier.size(21.dp))
                }
            }
        )

        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter tasks by name or note...") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = executingTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Date / Day Selector (Mon–Sun week strip)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(weekDays) { day ->
                val isSel = day == selectedDate
                val isToday = day == today
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.md))
                        .background(if (isSel) colors.accent else colors.surface)
                        .border(
                            width = ExecutingBorders.hairline,
                            color = when {
                                isSel -> colors.accent
                                isToday -> colors.accentBorder
                                else -> colors.borderSubtle
                            },
                            shape = RoundedCornerShape(ExecutingRadii.md)
                        )
                        .clickable {
                            haptics.calendarSelect()
                            selectedDate = day
                        }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) colors.onAccent else colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${day.dayOfMonth}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isSel) colors.onAccent else colors.textPrimary
                    )
                }
            }
        }

        // Quick navigation pills: Templates | Calendar | Goals
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { ExecutingPillChip("Templates", false, { showTemplatesSheet = true }) }
            item { ExecutingPillChip("Calendar", false, onOpenCalendar) }
            item { ExecutingPillChip("Goals", false, onOpenGoals) }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pastIncompleteOnceTasks.isNotEmpty()) {
                item(key = "rollover_banner") {
                    ExecutingCard(onClick = { showRolloverDialog = true }, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Unfinished Past Tasks (${pastIncompleteOnceTasks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    "Review and move selected items to ${formatFriendlyDate(selectedDate, today)}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text("Review →", color = colors.accent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (overlaps.isNotEmpty()) {
                item(key = "overlap_warning") {
                    ExecutingCard(recessed = true) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Schedule Overlap Detected", style = MaterialTheme.typography.titleSmall, color = colors.warning)
                                overlaps.forEach { o ->
                                    Text(
                                        text = "\"${o.firstTitle}\" overlaps \"${o.secondTitle}\" by ${o.overlapMinutes}m",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Timeline (Timed Tasks for selectedDate — starred auto-sorted to top)
            item(key = "timeline_header") {
                SectionHeader(
                    title = "Timeline (${timedTasks.size})",
                    actionLabel = "+ Timed",
                    onAction = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = 9 * 60) }
                )
            }
            if (timedTasks.isEmpty()) {
                item(key = "timeline_empty") {
                    ExecutingCard(
                        recessed = true,
                        onClick = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = 9 * 60) }
                    ) {
                        Text(
                            text = "No timed tasks scheduled for ${formatFriendlyDate(selectedDate, today)}. Tap to add one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(timedTasks, key = { "time_${it.id}" }) { task ->
                    val startMin = task.startTimeMinutes ?: 0
                    val isDraggingThis = draggingTimelineId == task.id
                    val isSettlingThis = settlingTimelineId == task.id
                    val displayStartMin = if (isDraggingThis) (timelinePreviewStartMin ?: startMin) else startMin
                    val displayEndMin = (displayStartMin + task.durationMinutes).coerceAtMost(1440)
                    val isDone = logsForSelectedDate[task.id]?.state == HabitDayState.COMPLETED
                    val translationYNow = when {
                        isDraggingThis -> timelineDragOffsetY
                        isSettlingThis -> timelineSettleAnim.value
                        else -> 0f
                    }
                    val stepPx = with(density) { 26.dp.toPx() }
                    val latestTask by rememberUpdatedState(task)

                    val itemModifier = (if (!isDraggingThis) {
                        Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        )
                    } else Modifier)
                        .zIndex(if (isDraggingThis || isSettlingThis) 10f else 0f)
                        .graphicsLayer {
                            translationY = translationYNow
                            if (isDraggingThis) {
                                scaleX = 1.02f
                                scaleY = 1.02f
                            }
                        }

                    ExecutingCard(
                        modifier = itemModifier,
                        elevated = task.isTopThree || isDraggingThis,
                        accentBorder = isDraggingThis,
                        onClick = { editingTask = task; showTaskSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isDone) colors.success else colors.accent)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.DragIndicator,
                                contentDescription = "Drag to shift time",
                                tint = if (isDraggingThis) colors.accent else colors.textTertiary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .pointerInput(task.id) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var startedOffset = 0f
                                            val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                                change.consume()
                                                startedOffset = over
                                            } ?: return@awaitEachGesture

                                            draggingTimelineId = latestTask.id
                                            timelineDragOffsetY = startedOffset
                                            timelinePreviewStartMin = latestTask.startTimeMinutes ?: 0
                                            haptics.buttonPress()

                                            val completedDrag = verticalDrag(drag.id) { change ->
                                                val dy = change.positionChange().y
                                                change.consume()
                                                timelineDragOffsetY += dy
                                                val t = latestTask
                                                val base = t.startTimeMinutes ?: 0
                                                val dur = t.durationMinutes.coerceIn(15, 720)
                                                val steps = (timelineDragOffsetY / stepPx).roundToInt()
                                                timelinePreviewStartMin = (base + steps * 15).coerceIn(0, 1440 - dur)
                                            }

                                            val t = latestTask
                                            val finalStart = timelinePreviewStartMin ?: (t.startTimeMinutes ?: 0)
                                            val changed = finalStart != (t.startTimeMinutes ?: 0)
                                            val startSettleFrom = timelineDragOffsetY

                                            draggingTimelineId = null
                                            timelineDragOffsetY = 0f
                                            timelinePreviewStartMin = null

                                            if (completedDrag && changed) {
                                                onSaveTask(t.copy(startTimeMinutes = finalStart))
                                            }
                                            settlingTimelineId = t.id
                                            scope.launch {
                                                timelineSettleAnim.snapTo(startSettleFrom)
                                                timelineSettleAnim.animateTo(0f, ExecutingMotion.iosSpring(reducedMotion))
                                                if (settlingTimelineId == t.id) {
                                                    settlingTimelineId = null
                                                }
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) colors.success else colors.surface)
                                    .border(ExecutingBorders.standard, if (isDone) colors.success else colors.border, CircleShape)
                                    .alpha(if (isFutureSelected) 0.45f else 1f)
                                    .clickable(enabled = !isFutureSelected) {
                                        haptics.habitCheck(!isDone)
                                        onToggleHabitOnDate(task, selectedIso)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            TaskIconTile(
                                iconKey = task.iconKey,
                                category = task.category,
                                isCompleted = isDone,
                                size = 32.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        textDecoration = if (isDone) TextDecoration.LineThrough else null
                                    ),
                                    color = if (isDone) colors.textTertiary else colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${formatTimeRange12Hour(displayStartMin, displayEndMin)} · ${task.durationMinutes}m",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isDraggingThis) colors.accent else colors.textSecondary
                                    )
                                    if (task.reminderMode == ReminderMode.ALARM) {
                                        Icon(Icons.Outlined.Alarm, contentDescription = "Alarm", tint = colors.accent, modifier = Modifier.size(13.dp))
                                    } else if (task.reminderMode == ReminderMode.NOTIFICATION) {
                                        Icon(Icons.Outlined.Notifications, contentDescription = "Notification", tint = colors.textSecondary, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                            IconButton(onClick = { onToggleTopThree(task) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = if (task.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "Star task",
                                    tint = if (task.isTopThree) colors.accent else colors.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Task List Section (Active/Archived + Category Filters + Star Auto-Sort + Drag-to-Reorder)
            item(key = "tasks_list_controls") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "All Tasks (${localTaskOrder.size})",
                    actionLabel = "+ New",
                    onAction = { openNewTaskSheet(schedule = ScheduleType.DAILY, startMinutes = null) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                            .background(colors.surface)
                            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusSegmentChip(
                            label = "Active (${activeHabits.size})",
                            selected = !showArchived,
                            onClick = {
                                showArchived = false
                                selectedCategory = "All"
                            }
                        )
                        StatusSegmentChip(
                            label = "Archived (${archivedHabits.size})",
                            selected = showArchived,
                            onClick = {
                                showArchived = true
                                selectedCategory = "All"
                            }
                        )
                    }

                    ExecutingPillChip(
                        label = "Templates",
                        selected = false,
                        onClick = { showTemplatesSheet = true }
                    )
                }

                if (categories.size > 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { cat ->
                            ExecutingPillChip(
                                label = cat,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }
                }
            }

            if (localTaskOrder.isEmpty()) {
                item(key = "tasks_empty") {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Check,
                        title = if (showArchived) "No archived tasks" else "No tasks yet",
                        message = if (showArchived) {
                            "Archived tasks preserve their complete history here."
                        } else {
                            "Build your daily execution system one clear task at a time."
                        },
                        actionLabel = if (!showArchived) "Create Task" else null,
                        onAction = if (!showArchived) ({ openNewTaskSheet(ScheduleType.DAILY, null) }) else null
                    )
                }
            } else {
                itemsIndexed(localTaskOrder, key = { _, h -> "task_${h.id}" }) { index, habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                    val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today)
                    val stats = habitStatsById[habit.id]
                    var menuOpen by remember { mutableStateOf(false) }

                    val isDraggingThis = draggingTaskId == habit.id
                    val isSettlingThis = settlingTaskId == habit.id
                    val translationYNow = when {
                        isDraggingThis -> taskDragOffsetY
                        isSettlingThis -> taskSettleAnim.value
                        else -> 0f
                    }
                    val latestHabit by rememberUpdatedState(habit)

                    val cardContent: @Composable () -> Unit = {
                        ExecutingCard(
                            modifier = Modifier.sharedTaskBounds("task_card_${habit.id}"),
                            onClick = { onOpenHabitDetail(habit.id) },
                            elevated = state == HabitDayState.COMPLETED || habit.isTopThree || isDraggingThis,
                            accentBorder = isDraggingThis
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!showArchived) {
                                    if (canDragReorderTasks && localTaskOrder.size > 1) {
                                        Icon(
                                            imageVector = Icons.Outlined.DragIndicator,
                                            contentDescription = "Drag to reorder",
                                            tint = if (isDraggingThis) colors.accent else colors.textTertiary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .pointerInput(habit.id) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        var startedOffset = 0f
                                                        val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                                            change.consume()
                                                            startedOffset = over
                                                        } ?: return@awaitEachGesture

                                                        val id = latestHabit.id
                                                        draggingTaskId = id
                                                        taskDragOffsetY = startedOffset
                                                        haptics.buttonPress()

                                                        verticalDrag(drag.id) { change ->
                                                            val dy = change.positionChange().y
                                                            change.consume()
                                                            taskDragOffsetY += dy
                                                            checkTaskSwap(id)
                                                        }

                                                        val startSettleFrom = taskDragOffsetY
                                                        val finalIds = localTaskOrder.map { it.id }
                                                        draggingTaskId = null
                                                        taskDragOffsetY = 0f
                                                        settlingTaskId = id
                                                        onReorderHabits(finalIds)
                                                        scope.launch {
                                                            taskSettleAnim.snapTo(startSettleFrom)
                                                            taskSettleAnim.animateTo(0f, ExecutingMotion.iosSpring(reducedMotion))
                                                            if (settlingTaskId == id) {
                                                                settlingTaskId = null
                                                            }
                                                        }
                                                    }
                                                }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    val done = state == HabitDayState.COMPLETED
                                    val partial = state == HabitDayState.PARTIALLY_COMPLETED
                                    val skipped = state == HabitDayState.INTENTIONALLY_SKIPPED
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    done -> colors.success
                                                    partial -> colors.accentSoft
                                                    skipped -> colors.surfaceMuted
                                                    else -> colors.surfaceElevated
                                                }
                                            )
                                            .border(
                                                width = ExecutingBorders.standard,
                                                color = when {
                                                    done -> colors.success
                                                    skipped -> colors.skipped
                                                    else -> colors.border
                                                },
                                                shape = CircleShape
                                            )
                                            .alpha(if (isFutureSelected) 0.45f else 1f)
                                            .clickable(enabled = !isFutureSelected) {
                                                if (habit.type == HabitType.NUMERICAL && !done) {
                                                    haptics.buttonPress()
                                                    numericDialogDateIso = selectedIso
                                                    numericDialogHabit = habit
                                                } else {
                                                    haptics.habitCheck(!done)
                                                    onToggleHabitOnDate(habit, selectedIso)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            done -> Icon(Icons.Outlined.Check, contentDescription = "Done", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                                            partial -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                                            skipped -> Text("–", style = MaterialTheme.typography.labelLarge, color = colors.skipped)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                }

                                TaskIconTile(
                                    iconKey = habit.iconKey,
                                    category = habit.category,
                                    isCompleted = state == HabitDayState.COMPLETED,
                                    size = 34.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.sharedTaskBounds("task_title_${habit.id}")
                                    )
                                    val metaParts = buildList {
                                        add(habit.category)
                                        habit.startTimeMinutes?.let { add(formatTime12Hour(it)) }
                                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                            val valNow = selLog?.recordedValue ?: 0.0
                                            add("${valNow.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim())
                                        }
                                        if (stats != null) {
                                            add("${stats.currentStreak}d")
                                            add("${stats.completionRatePercent}%")
                                        }
                                    }
                                    Text(
                                        text = metaParts.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!showArchived) {
                                    IconButton(
                                        onClick = {
                                            haptics.buttonPress()
                                            onToggleTopThree(habit)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (habit.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Star priority",
                                            tint = if (habit.isTopThree) colors.accent else colors.textTertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Box {
                                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "Task options", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        shape = RoundedCornerShape(ExecutingRadii.md),
                                        containerColor = colors.surfaceElevated
                                    ) {
                                        if (!showArchived) {
                                            if (!isFutureSelected) {
                                                DropdownMenuItem(
                                                    text = { Text("Skip ${formatFriendlyDate(selectedDate, today)}") },
                                                    onClick = {
                                                        menuOpen = false
                                                        onSetExplicitState(habit, selectedIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Edit") },
                                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuOpen = false
                                                    editingTask = habit
                                                    showTaskSheet = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Duplicate") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuOpen = false
                                                    onDuplicateHabit(habit)
                                                }
                                            )
                                            if (index > 0 && canDragReorderTasks && localTaskOrder[index - 1].isTopThree == habit.isTopThree) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Up") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        val mutable = localTaskOrder.toMutableList()
                                                        val tmp = mutable[index - 1]
                                                        mutable[index - 1] = mutable[index]
                                                        mutable[index] = tmp
                                                        onReorderHabits(mutable.map { it.id })
                                                    }
                                                )
                                            }
                                            if (index < localTaskOrder.lastIndex && canDragReorderTasks && localTaskOrder[index + 1].isTopThree == habit.isTopThree) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Down") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        val mutable = localTaskOrder.toMutableList()
                                                        val tmp = mutable[index + 1]
                                                        mutable[index + 1] = mutable[index]
                                                        mutable[index] = tmp
                                                        onReorderHabits(mutable.map { it.id })
                                                    }
                                                )
                                            }
                                        }
                                        DropdownMenuItem(
                                            text = { Text(if (showArchived) "Restore" else "Archive") },
                                            leadingIcon = {
                                                Icon(
                                                    if (showArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                menuOpen = false
                                                onArchiveHabit(habit.id, !showArchived)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = colors.danger) },
                                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp)) },
                                            onClick = {
                                                menuOpen = false
                                                deleteConfirmHabit = habit
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val rowMotionMod = (if (!isDraggingThis) {
                        Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        )
                    } else Modifier)
                        .zIndex(if (isDraggingThis || isSettlingThis) 10f else 0f)
                        .graphicsLayer {
                            translationY = translationYNow
                            if (isDraggingThis) {
                                scaleX = 1.02f
                                scaleY = 1.02f
                            }
                        }

                    if (!showArchived && !isFutureSelected) {
                        val swipeState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { target ->
                                when (target) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        haptics.habitCheck(true)
                                        if (habit.type == HabitType.NUMERICAL && state != HabitDayState.COMPLETED) {
                                            onLogHabitValue(habit, selectedIso, habit.targetValue.coerceAtLeast(1.0))
                                        } else {
                                            onSetExplicitState(habit, selectedIso, HabitDayState.COMPLETED)
                                        }
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        haptics.buttonPress()
                                        onSetExplicitState(habit, selectedIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                    }
                                    SwipeToDismissBoxValue.Settled -> Unit
                                }
                                false
                            }
                        )
                        SwipeToDismissBox(
                            state = swipeState,
                            modifier = rowMotionMod,
                            enableDismissFromStartToEnd = draggingTaskId == null,
                            enableDismissFromEndToStart = draggingTaskId == null,
                            backgroundContent = {
                                val dir = swipeState.dismissDirection
                                val isDoneSwipe = dir == SwipeToDismissBoxValue.StartToEnd
                                val bgColor = when (dir) {
                                    SwipeToDismissBoxValue.StartToEnd -> colors.success.copy(alpha = 0.22f)
                                    SwipeToDismissBoxValue.EndToStart -> colors.surfaceMuted
                                    else -> colors.background
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(ExecutingRadii.lg))
                                        .background(bgColor)
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = if (isDoneSwipe) Arrangement.Start else Arrangement.End
                                ) {
                                    if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.success, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Done", style = MaterialTheme.typography.labelLarge, color = colors.success)
                                    } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                        Text("Skip", style = MaterialTheme.typography.labelLarge, color = colors.skipped)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(Icons.Outlined.SkipNext, contentDescription = null, tint = colors.skipped, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        ) {
                            cardContent()
                        }
                    } else {
                        Box(modifier = rowMotionMod) {
                            cardContent()
                        }
                    }
                }
            }

            // 3. History Card: Compact 7-day strip -> expands to real monthly calendar grid
            if (!showArchived && activeHabits.isNotEmpty()) {
                item(key = "tasks_history_card") {
                    Spacer(modifier = Modifier.height(6.dp))
                    ExecutingCard(elevated = true, customPadding = PaddingValues(16.dp)) {
                        val periodTitle = remember(historyExpanded, gridAnchorDate) {
                            if (!historyExpanded) {
                                val start = gridAnchorDate.minusDays((gridAnchorDate.dayOfWeek.value - 1).toLong())
                                val end = start.plusDays(6)
                                val fmt = DateTimeFormatter.ofPattern("d MMM")
                                "${start.format(fmt)} – ${end.format(fmt)}"
                            } else {
                                YearMonth.from(gridAnchorDate).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                            }
                        }

                        // Summary stats row driven by ExecutionStatsCalculator (never hardcoded)
                        val ym = remember(gridAnchorDate) { YearMonth.from(gridAnchorDate) }
                        val monthStart = ym.atDay(1)
                        val monthEnd = minOf(ym.atEndOfMonth(), today)
                        val historySummaryStats = remember(activeHabits, allLogs, ym, today) {
                            val overallStats = ExecutionStatsCalculator.computeStats(
                                habits = activeHabits,
                                logs = allLogs,
                                startDate = monthStart,
                                endDate = if (monthStart.isAfter(today)) monthStart else monthEnd,
                                today = today
                            )
                            val curStreak = overallStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
                            val bestStreak = overallStats.habitStats.values.maxOfOrNull { it.longestStreak } ?: 0
                            val consistency = if (monthStart.isAfter(today)) null else overallStats.completionSummary.ratePercent
                            Triple(curStreak, bestStreak, consistency)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("History", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(periodTitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (gridAnchorDate != today) {
                                    TextButton(
                                        onClick = {
                                            haptics.buttonPress()
                                            gridAnchorDate = today
                                            inspectedMonthDay = null
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Today", color = colors.accent, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        inspectedMonthDay = null
                                        gridAnchorDate = if (!historyExpanded) gridAnchorDate.minusWeeks(1) else gridAnchorDate.minusMonths(1)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = colors.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        inspectedMonthDay = null
                                        gridAnchorDate = if (!historyExpanded) gridAnchorDate.plusWeeks(1) else gridAnchorDate.plusMonths(1)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", tint = colors.textPrimary)
                                }
                                IconButton(
                                    onClick = { showLegendDialog = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = "Legend", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics.segmentSwitch()
                                        historyExpanded = !historyExpanded
                                        inspectedMonthDay = null
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (historyExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = if (historyExpanded) "Collapse to 7 days" else "Expand to month calendar",
                                        tint = colors.accent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Summary Row: Current Streak, Best Streak, Consistency %
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.sm))
                                .background(colors.surfaceRecessed)
                                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.sm))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HistoryStatItem("CURRENT", "${historySummaryStats.first}d", colors.accent)
                            HistoryStatItem("BEST", "${historySummaryStats.second}d", colors.textPrimary)
                            HistoryStatItem(
                                label = "CONSISTENCY",
                                value = historySummaryStats.third?.let { "$it%" } ?: "—",
                                valueColor = colors.success
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!historyExpanded) {
                            val weekStart = remember(gridAnchorDate) {
                                gridAnchorDate.minusDays((gridAnchorDate.dayOfWeek.value - 1).toLong())
                            }
                            val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                days.forEach { d ->
                                    val isToday = d == today
                                    val isFuture = d.isAfter(today)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isToday) colors.accentSoft else colors.surfaceRecessed)
                                            .alpha(if (isFuture) 0.5f else 1f)
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isToday) colors.accent else colors.textTertiary
                                        )
                                        Text(
                                            text = "${d.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isToday) colors.accent else colors.textPrimary
                                        )
                                    }
                                }
                            }

                            ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                activeHabits.forEach { task ->
                                    val logsMap = remember(logsByHabit[task.id]) {
                                        logsByHabit[task.id].orEmpty().associateBy { it.dateIso }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = task.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { onOpenHabitDetail(task.id) }
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            days.forEach { d ->
                                                val dIso = d.toString()
                                                val isFuture = d.isAfter(today)
                                                val st = HabitScheduleEngine.resolveDayState(task, d, logsMap[dIso], today)
                                                val bg = when {
                                                    isFuture -> colors.background
                                                    st == HabitDayState.COMPLETED -> colors.success
                                                    st == HabitDayState.PARTIALLY_COMPLETED -> colors.accentSoft
                                                    st == HabitDayState.MISSED -> colors.dangerSoft
                                                    st == HabitDayState.INTENTIONALLY_SKIPPED -> colors.surfaceMuted
                                                    st == HabitDayState.PENDING -> colors.surfaceRecessed
                                                    else -> colors.background
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(34.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(bg)
                                                        .border(
                                                            width = if (d == today) ExecutingBorders.standard else ExecutingBorders.hairline,
                                                            color = if (d == today) colors.accentBorder else colors.borderSubtle,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .alpha(if (isFuture) 0.45f else 1f)
                                                        .clickable(enabled = !isFuture && st != HabitDayState.NOT_SCHEDULED) {
                                                            if (task.type == HabitType.NUMERICAL && st != HabitDayState.COMPLETED) {
                                                                haptics.buttonPress()
                                                                numericDialogDateIso = dIso
                                                                numericDialogHabit = task
                                                            } else {
                                                                haptics.habitCheck(st != HabitDayState.COMPLETED)
                                                                onToggleHabitOnDate(task, dIso)
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isFuture) {
                                                        Icon(Icons.Outlined.Lock, contentDescription = "Locked", tint = colors.textTertiary, modifier = Modifier.size(12.dp))
                                                    } else {
                                                        when (st) {
                                                            HabitDayState.COMPLETED -> Icon(Icons.Outlined.Check, contentDescription = "Done", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                                                            HabitDayState.PARTIALLY_COMPLETED -> Text("◐", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                                            HabitDayState.MISSED -> Text("×", style = MaterialTheme.typography.labelMedium, color = colors.danger)
                                                            HabitDayState.INTENTIONALLY_SKIPPED -> Text("–", style = MaterialTheme.typography.labelMedium, color = colors.skipped)
                                                            HabitDayState.PENDING -> Text("○", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                                            HabitDayState.NOT_SCHEDULED -> Text("·", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary.copy(alpha = 0.4f))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Expanded real Mon–Sun calendar grid with check / dash / locked future
                            val firstDay = ym.atDay(1)
                            val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceAtLeast(0)
                            val daysInMonth = ym.lengthOfMonth()
                            val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEach { lbl ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (row in 0 until (totalCells / 7)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        for (col in 0 until 7) {
                                            val cellIdx = row * 7 + col
                                            val dayNum = cellIdx - leadingBlanks + 1
                                            if (dayNum in 1..daysInMonth) {
                                                val date = ym.atDay(dayNum)
                                                val isFuture = date.isAfter(today)
                                                val isToday = date == today
                                                val summary = remember(activeHabits, allLogs, date, today, isFuture) {
                                                    if (isFuture) null
                                                    else AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, date, date, today)
                                                }
                                                val rate = summary?.ratePercent
                                                val allCompleted = summary != null && summary.scheduledCount > 0 && summary.completedCount == summary.scheduledCount
                                                val allSkipped = summary != null && summary.scheduledCount == 0 && summary.skippedCount > 0
                                                val cellBg = when {
                                                    isFuture -> colors.background
                                                    allCompleted -> colors.success
                                                    allSkipped -> colors.surfaceMuted
                                                    summary == null || summary.scheduledCount == 0 -> colors.surfaceRecessed
                                                    rate == 0 -> colors.dangerSoft
                                                    rate != null && rate < 50 -> colors.accentSoft
                                                    else -> colors.success.copy(alpha = 0.55f)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(cellBg)
                                                        .border(
                                                            width = if (isToday || inspectedMonthDay == date) ExecutingBorders.standard else ExecutingBorders.hairline,
                                                            color = when {
                                                                inspectedMonthDay == date -> colors.textPrimary
                                                                isToday -> colors.accent
                                                                else -> colors.borderSubtle
                                                            },
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .alpha(if (isFuture) 0.4f else 1f)
                                                        .clickable(enabled = !isFuture) {
                                                            haptics.calendarSelect()
                                                            inspectedMonthDay = if (inspectedMonthDay == date) null else date
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = "$dayNum",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFeatureSettings = "tnum",
                                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                                            ),
                                                            color = if (!isFuture && (allCompleted || (rate != null && rate >= 60))) colors.onAccent else colors.textPrimary
                                                        )
                                                        when {
                                                            isFuture -> Icon(
                                                                Icons.Outlined.Lock,
                                                                contentDescription = "Locked",
                                                                tint = colors.textTertiary,
                                                                modifier = Modifier.size(10.dp)
                                                            )
                                                            allCompleted -> Icon(
                                                                Icons.Outlined.Check,
                                                                contentDescription = "Completed",
                                                                tint = colors.onAccent,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                            allSkipped -> Text(
                                                                text = "–",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.skipped
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            inspectedMonthDay?.let { selDate ->
                                val daySum = remember(activeHabits, allLogs, selDate, today) {
                                    AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, selDate, selDate, today)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${formatFriendlyDateWithDay(selDate, today)} · ${
                                            when {
                                                daySum.scheduledCount == 0 && daySum.skippedCount > 0 -> "Skipped (${daySum.skippedCount})"
                                                daySum.scheduledCount == 0 -> "No tasks"
                                                else -> "${daySum.completedCount}/${daySum.scheduledCount} (${daySum.ratePercent ?: 0}%)"
                                            }
                                        }",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Open week →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent,
                                        modifier = Modifier.clickable {
                                            gridAnchorDate = selDate
                                            historyExpanded = false
                                            inspectedMonthDay = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Journal quick access card
            item(key = "journal_card") {
                ExecutingCard(onClick = onOpenJournal, elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text("Journal", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "Private local notebook & daily debrief",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Text("Open →", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                    }
                }
            }
        }
    }

    if (showLegendDialog) {
        AlertDialog(
            onDismissRequest = { showLegendDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("History Legend", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendItemRow(bgColor = colors.success, symbol = "✓", textColor = colors.onAccent, label = "Done")
                    LegendItemRow(bgColor = colors.accentSoft, symbol = "◐", textColor = colors.accent, label = "Partial")
                    LegendItemRow(bgColor = colors.surfaceMuted, symbol = "–", textColor = colors.skipped, label = "Skipped")
                    LegendItemRow(bgColor = colors.dangerSoft, symbol = "×", textColor = colors.danger, label = "Missed")
                    LegendItemRow(bgColor = colors.surfaceRecessed, symbol = "○", textColor = colors.textTertiary, label = "Pending")
                    LegendItemRow(bgColor = colors.background, symbol = "", textColor = colors.textTertiary, label = "Future (locked)", isLocked = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLegendDialog = false }) {
                    Text("Close", color = colors.accent)
                }
            }
        )
    }

    if (showTaskSheet) {
        TaskEditorSheet(
            initial = editingTask,
            goals = goals,
            defaultDateIso = selectedIso,
            defaultScheduleType = sheetDefaultSchedule,
            defaultStartMinutes = sheetDefaultStartMin,
            defaultTopThree = editingTask?.isTopThree ?: false,
            onDismiss = {
                showTaskSheet = false
                editingTask = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                haptics.saveSuccess()
                onSaveTask(saved)
                showTaskSheet = false
                editingTask = null
            }
        )
    }

    numericDialogHabit?.let { habit ->
        val cur = logsByHabit[habit.id]?.firstOrNull { it.dateIso == numericDialogDateIso }?.recordedValue ?: 0.0
        NumericHabitLogDialog(
            habit = habit,
            currentValue = cur,
            onDismiss = { numericDialogHabit = null },
            onSave = { v ->
                haptics.saveSuccess()
                onLogHabitValue(habit, numericDialogDateIso, v)
                numericDialogHabit = null
            }
        )
    }

    deleteConfirmHabit?.let { habit ->
        ExecutingConfirmDialog(
            title = "Delete \"${habit.name}\"?",
            message = "This permanently removes the task and all historical logs. Consider archiving instead to preserve history.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteTask(habit.id)
                deleteConfirmHabit = null
            },
            onDismiss = { deleteConfirmHabit = null }
        )
    }

    if (showRolloverDialog) {
        val selectedIds = remember(pastIncompleteOnceTasks) {
            mutableStateListOf<Long>().apply { addAll(pastIncompleteOnceTasks.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = { showRolloverDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Move Unfinished Tasks", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Select tasks to roll over to ${formatFriendlyDate(selectedDate, today)}:", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    pastIncompleteOnceTasks.take(10).forEach { t ->
                        val checked = t.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { if (checked) selectedIds.remove(t.id) else selectedIds.add(t.id) }
                            )
                            Column {
                                Text(t.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("From ${formatFriendlyDateIso(t.startDateIso, today)}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRolloverTasks(selectedIds.toList(), selectedIso)
                        showRolloverDialog = false
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Move") }
            },
            dismissButton = {
                TextButton(onClick = { showRolloverDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showTemplatesSheet) {
        TasksTemplatesSheet(
            selectedIso = selectedIso,
            timedTasks = timedTasks,
            customTemplates = customTemplates,
            deletedBuiltInIds = deletedBuiltInTemplateIds,
            onDismiss = { showTemplatesSheet = false },
            onApply = { tpl ->
                onApplyTemplateDay(tpl, selectedIso)
                showTemplatesSheet = false
            },
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            onDeleteBuiltInTemplate = onDeleteBuiltInTemplate,
            onRestoreDefaultTemplates = onRestoreDefaultTemplates
        )
    }
}

@Composable
private fun HistoryStatItem(
    label: String,
    value: String,
    valueColor: Color
) {
    val colors = ExecutingTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textTertiary
        )
    }
}

@Composable
private fun StatusSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.textSecondary
        )
    }
}

@Composable
private fun LegendItemRow(
    bgColor: Color,
    symbol: String,
    textColor: Color,
    label: String,
    isLocked: Boolean = false
) {
    val colors = ExecutingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(bgColor)
                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isLocked) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = textColor, modifier = Modifier.size(13.dp))
            } else {
                Text(symbol, style = MaterialTheme.typography.labelMedium, color = textColor)
            }
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasksTemplatesSheet(
    selectedIso: String,
    timedTasks: List<HabitEntity>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInIds: Set<String>,
    onDismiss: () -> Unit,
    onApply: (StarterTemplate) -> Unit,
    onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (Long) -> Unit,
    onDeleteBuiltInTemplate: (String) -> Unit,
    onRestoreDefaultTemplates: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        customTemplates.mapNotNull { entity ->
            runCatching { entity to Json.decodeFromString<StarterTemplate>(entity.payloadJson) }.getOrNull()
        }
    }
    val visibleBuiltIns = remember(deletedBuiltInIds) {
        BuiltInTemplates.ALL.filterNot { it.id in deletedBuiltInIds }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Day Templates", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text("Apply or manage blueprints for ${formatFriendlyDateIso(selectedIso)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                Button(
                    onClick = { showCreateCustom = true },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("+ Add Template", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (parsedCustom.isNotEmpty()) {
                Text("YOUR TEMPLATES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                parsedCustom.forEach { (entity, tpl) ->
                    ExecutingCard(onClick = { onApply(tpl) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = "${tpl.timeBlocks.size} timed tasks · ${tpl.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteCustomTemplate(entity.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template", tint = colors.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BUILT-IN TEMPLATES", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                if (deletedBuiltInIds.isNotEmpty()) {
                    TextButton(onClick = onRestoreDefaultTemplates) {
                        Text("Restore defaults", color = colors.accent)
                    }
                }
            }
            if (visibleBuiltIns.isEmpty()) {
                ExecutingCard(recessed = true) {
                    Text(
                        text = "All built-in templates hidden. Tap Restore defaults above to bring them back.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            } else {
                visibleBuiltIns.forEach { tpl ->
                    ExecutingCard(onClick = { onApply(tpl) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    text = if (tpl.timeBlocks.isNotEmpty()) "${tpl.timeBlocks.size} timed tasks · ${tpl.description}" else tpl.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeleteBuiltInTemplate(tpl.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete template", tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreateCustom) {
        var tplName by remember { mutableStateOf("") }
        var tplDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCustom = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Add Day Template", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (timedTasks.isNotEmpty()) {
                            "Saves today's ${timedTasks.size} timed task(s) as a reusable template."
                        } else {
                            "Creates a custom focus template with a 90-minute Deep Work task."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        label = { Text("Template Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors()
                    )
                    OutlinedTextField(
                        value = tplDesc,
                        onValueChange = { tplDesc = it },
                        label = { Text("Description (optional)") },
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tplName.isNotBlank()) {
                            val blocks = if (timedTasks.isNotEmpty()) {
                                timedTasks.mapNotNull { t ->
                                    val s = t.startTimeMinutes ?: return@mapNotNull null
                                    TemplateTimeBlockItem(t.name, t.category, s, (s + t.durationMinutes).coerceAtMost(1440))
                                }
                            } else {
                                listOf(TemplateTimeBlockItem("${tplName.trim()} Session", "Deep Work", 9 * 60, 10 * 60 + 30))
                            }
                            val tpl = StarterTemplate(
                                id = "tasks_${System.currentTimeMillis()}",
                                name = tplName.trim(),
                                category = "Custom",
                                description = tplDesc.trim().ifBlank { "Custom day blueprint" },
                                habits = emptyList(),
                                timeBlocks = blocks
                            )
                            onSaveCustomTemplate(
                                CustomTemplateEntity(
                                    name = tpl.name,
                                    description = tpl.description,
                                    category = "Custom",
                                    payloadJson = Json.encodeToString(tpl)
                                )
                            )
                            showCreateCustom = false
                        }
                    },
                    enabled = tplName.isNotBlank(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save Template") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
fun NumericHabitLogDialog(
    habit: HabitEntity,
    currentValue: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val colors = ExecutingTheme.colors
    var valueText by remember(habit, currentValue) {
        mutableStateOf(if (currentValue > 0.0) currentValue.toInt().toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(habit.name, color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target: ${habit.targetValue.toInt()} ${habit.unit}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Recorded ${habit.unit.ifBlank { "value" }}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(valueText.toDoubleOrNull() ?: 0.0) },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

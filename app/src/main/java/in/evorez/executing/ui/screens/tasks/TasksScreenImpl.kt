package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.abs

internal class TasksScreenProps(
    val activeHabits: List<HabitEntity>,
    val archivedHabits: List<HabitEntity>,
    val allLogs: List<HabitLogEntity>,
    val goals: List<GoalWithMilestones>,
    val customTemplates: List<CustomTemplateEntity>,
    val deletedBuiltInTemplateIds: Set<String>,
    val journalEntries: List<JournalEntryEntity>,
    val trackers: List<PersonalTrackerEntity>,
    val trackerLogs: List<TrackerLogEntity>,
    val appLockEnabled: Boolean,
    val onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    val onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    val onSetExplicitState: (HabitEntity, String, HabitDayState) -> Unit,
    val onSaveTask: (HabitEntity) -> Unit,
    val onDuplicateHabit: (HabitEntity) -> Unit,
    val onToggleTopThree: (HabitEntity) -> Unit,
    val onArchiveHabit: (Long, Boolean) -> Unit,
    val onDeleteTask: (Long) -> Unit,
    val onReorderHabits: (List<Long>) -> Unit,
    val onRolloverTasks: (List<Long>, String) -> Unit,
    val onApplyTemplateDay: (StarterTemplate, String) -> Unit,
    val onSaveCustomTemplate: (CustomTemplateEntity) -> Unit,
    val onDeleteCustomTemplate: (Long) -> Unit,
    val onDeleteBuiltInTemplate: (String) -> Unit,
    val onRestoreDefaultTemplates: () -> Unit,
    val onEnsureRemindersEnabled: () -> Unit,
    val onOpenHabitDetail: (Long) -> Unit,
    val onOpenRoutines: () -> Unit,
    val onOpenCalendar: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onOpenJournal: () -> Unit,
    val allTasks: List<TaskEntity>,
    val onToggleTask: (TaskEntity) -> Unit,
    val settings: AppSettings,
    val onUpdateSettings: (((AppSettings) -> AppSettings) -> Unit)?
)

@Composable
fun TasksScreen(
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    customTemplates: List<CustomTemplateEntity>,
    deletedBuiltInTemplateIds: Set<String> = emptySet(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    appLockEnabled: Boolean = false,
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
    onOpenJournal: () -> Unit,
    allTasks: List<TaskEntity> = emptyList(),
    onToggleTask: (TaskEntity) -> Unit = {},
    settings: AppSettings = AppSettings(),
    onUpdateSettings: (((AppSettings) -> AppSettings) -> Unit)? = null
) {
    TasksScreenImpl(
        TasksScreenProps(
            activeHabits = activeHabits,
            archivedHabits = archivedHabits,
            allLogs = allLogs,
            goals = goals,
            customTemplates = customTemplates,
            deletedBuiltInTemplateIds = deletedBuiltInTemplateIds,
            journalEntries = journalEntries,
            trackers = trackers,
            trackerLogs = trackerLogs,
            appLockEnabled = appLockEnabled,
            onToggleHabitOnDate = onToggleHabitOnDate,
            onLogHabitValue = onLogHabitValue,
            onSetExplicitState = onSetExplicitState,
            onSaveTask = onSaveTask,
            onDuplicateHabit = onDuplicateHabit,
            onToggleTopThree = onToggleTopThree,
            onArchiveHabit = onArchiveHabit,
            onDeleteTask = onDeleteTask,
            onReorderHabits = onReorderHabits,
            onRolloverTasks = onRolloverTasks,
            onApplyTemplateDay = onApplyTemplateDay,
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            onDeleteBuiltInTemplate = onDeleteBuiltInTemplate,
            onRestoreDefaultTemplates = onRestoreDefaultTemplates,
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onOpenHabitDetail = onOpenHabitDetail,
            onOpenRoutines = onOpenRoutines,
            onOpenCalendar = onOpenCalendar,
            onOpenGoals = onOpenGoals,
            onOpenJournal = onOpenJournal,
            allTasks = allTasks,
            onToggleTask = onToggleTask,
            settings = settings,
            onUpdateSettings = onUpdateSettings
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun TasksScreenImpl(props: TasksScreenProps) {
    val activeHabits = props.activeHabits
    val archivedHabits = props.archivedHabits
    val allLogs = props.allLogs
    val goals = props.goals
    val customTemplates = props.customTemplates
    val deletedBuiltInTemplateIds = props.deletedBuiltInTemplateIds
    val journalEntries = props.journalEntries
    val trackers = props.trackers
    val trackerLogs = props.trackerLogs
    val appLockEnabled = props.appLockEnabled
    val onToggleHabitOnDate = props.onToggleHabitOnDate
    val onLogHabitValue = props.onLogHabitValue
    val onSetExplicitState = props.onSetExplicitState
    val onSaveTask = props.onSaveTask
    val onDuplicateHabit = props.onDuplicateHabit
    val onToggleTopThree = props.onToggleTopThree
    val onArchiveHabit = props.onArchiveHabit
    val onDeleteTask = props.onDeleteTask
    val onReorderHabits = props.onReorderHabits
    val onRolloverTasks = props.onRolloverTasks
    val onApplyTemplateDay = props.onApplyTemplateDay
    val onSaveCustomTemplate = props.onSaveCustomTemplate
    val onDeleteCustomTemplate = props.onDeleteCustomTemplate
    val onDeleteBuiltInTemplate = props.onDeleteBuiltInTemplate
    val onRestoreDefaultTemplates = props.onRestoreDefaultTemplates
    val onEnsureRemindersEnabled = props.onEnsureRemindersEnabled
    val onOpenHabitDetail = props.onOpenHabitDetail
    val onOpenRoutines = props.onOpenRoutines
    val onOpenCalendar = props.onOpenCalendar
    val onOpenGoals = props.onOpenGoals
    val onOpenJournal = props.onOpenJournal
    val allTasks = props.allTasks
    val onToggleTask = props.onToggleTask
    val settings = props.settings
    val onUpdateSettings = props.onUpdateSettings

    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val today = rememberCurrentLocalDate()
    var selectedDateIso by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val selectedIso = selectedDate.toString()
    val isFutureSelected = selectedDate.isAfter(today)
    val canCompleteSelectedDate = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    val friendlySelected = remember(selectedDate, today) { formatFriendlyDateWithDay(selectedDate, today) }

    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var tasksWidgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showTasksWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var tasksReplacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val classicTimelineStyle = remember(colors, settings.liteMode) {
        UniversalTimelineStyle(
            accent = colors.accent,
            onAccent = colors.onAccent,
            inkPrimary = colors.textPrimary,
            inkSecondary = colors.textSecondary,
            inkMuted = colors.textTertiary,
            cardBg = colors.surfaceElevated,
            cardBorder = colors.borderSubtle,
            chipBg = colors.surface,
            railColor = colors.borderSubtle,
            isDark = colors.isDark,
            isLite = settings.liteMode
        )
    }
    val classicLogsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val classicTasksByDate = remember(allTasks) {
        allTasks.groupBy { it.dateIso }
    }
    val classicMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val classicMoodByDate = remember(trackerLogs, classicMoodTrackerId) {
        if (classicMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == classicMoodTrackerId }
            .associate { it.dateIso to kotlin.math.round(it.value).toInt().coerceIn(1, 5) }
    }
    val classicJournalsByDate = remember(journalEntries) {
        journalEntries.groupBy { it.dateIso }
    }
    val classicTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = listState,
        timelineStartIndex = 1,
        active = showTimelineView
    )
    val allKnownHabits = remember(activeHabits, archivedHabits) {
        (activeHabits + archivedHabits).distinctBy { it.id }
    }
    val tasksWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.CLASSIC)
    }
    val tasksBoardData = remember(settings, activeHabits, allKnownHabits, allLogs, trackers, trackerLogs, journalEntries, goals) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allKnownHabits,
            allLogs = allLogs,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal }
        )
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var showArchived by remember { mutableStateOf(false) }
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }

    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HabitEntity?>(null) }
    var sheetDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var sheetDefaultStartMin by remember { mutableStateOf<Int?>(null) }
    var numericDialogHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var numericDialogDateIso by remember { mutableStateOf(today.toString()) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showRolloverDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showFutureDateSheet by remember { mutableStateOf(false) }

    var streakPulseCounter by remember { mutableIntStateOf(0) }
    var streakBannerTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    LaunchedEffect(streakBannerTarget, streakPulseCounter) {
        if (streakBannerTarget != null) {
            delay(2500L)
            streakBannerTarget = null
        }
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsForSelectedDate = remember(allLogs, selectedIso) {
        allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
    }
    val completedOnceIds = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.habitId }.toSet()
    }

    val dayTasks = remember(allKnownHabits, logsForSelectedDate, selectedDate) {
        HabitScheduleEngine.habitsForDate(allKnownHabits, logsForSelectedDate, selectedDate)
    }
    val topPriorityResolution = remember(allKnownHabits, logsForSelectedDate, allTasks, settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allKnownHabits,
            logsForTargetDate = logsForSelectedDate,
            allTasks = allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val timedTasks = remember(dayTasks, topPriorityHabitIds) {
        dayTasks
            .filter { it.startTimeMinutes != null }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                    .thenBy { it.startTimeMinutes ?: Int.MAX_VALUE }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val pastIncompleteOnceTasks = remember(activeHabits, completedOnceIds, selectedIso) {
        activeHabits.filter {
            it.scheduleType == ScheduleType.ONCE &&
                it.startDateIso < selectedIso &&
                it.id !in completedOnceIds
        }
    }

    val sourceList = remember(showArchived, archivedHabits, activeHabits, dayTasks, selectedDate, today) {
        when {
            showArchived -> archivedHabits
            selectedDate != today -> dayTasks
            else -> (activeHabits + dayTasks).distinctBy { it.id }
        }
    }
    var habitStatsById by remember { mutableStateOf<Map<Long, HabitStatsSummary>>(emptyMap()) }
    LaunchedEffect(sourceList, allLogs, today) {
        habitStatsById = withContext(Dispatchers.Default) {
            ExecutionStatsCalculator.computeStats(sourceList, allLogs, today, today, today = today).habitStats
        }
    }

    val categories = remember(sourceList) {
        listOf("All") + sourceList.map { it.category }.distinct().sorted()
    }

    val filteredCanonical = remember(sourceList, searchQuery, selectedCategory, topPriorityHabitIds) {
        sourceList
            .filter { h ->
                (selectedCategory == "All" || h.category == selectedCategory) &&
                    (searchQuery.isBlank() || h.name.contains(searchQuery, ignoreCase = true) ||
                        h.description.contains(searchQuery, ignoreCase = true))
            }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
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

    // Edge auto-scroll loop while dragging a Task card
    LaunchedEffect(draggingTaskId) {
        val activeTaskId = draggingTaskId ?: return@LaunchedEffect
        val edgeZonePx = with(density) { 78.dp.toPx() }
        val maxStepPx = with(density) { 14.dp.toPx() }

        while (draggingTaskId != null) {
            withFrameNanos { }
            val key = "task_$activeTaskId"
            val currentOffset = taskDragOffsetY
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
                    taskDragOffsetY += consumed
                    checkTaskSwap(activeTaskId)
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
            .executingTopSafePadding()
            .padding(top = 6.dp)
    ) {
        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.ui_filter_tasks_by_name_or_note)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = executingTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Compact weekly calendar strip by default; expands smoothly into monthly picker
        val tasksCalendarController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
        LaunchedEffect(selectedDate) {
            if (tasksCalendarController.selectedDate != selectedDate) {
                tasksCalendarController.selectDate(selectedDate)
            }
        }
        val tasksCalLogsByHabitDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            UniversalExpandableCalendar(
                controller = tasksCalendarController,
                style = defaultBasicCalendarStyle().copy(
                    cellAspectSquare = false,
                    cellHeight = 36.dp,
                    useShortWeekdayLabels = true
                ),
                today = today,
                visualCacheKey = Triple(allKnownHabits, tasksCalLogsByHabitDate, classicJournalsByDate),
                onDateSelected = { day ->
                    selectedDateIso = day.toString()
                },
                onDateLongClick = { day ->
                    selectedDateIso = day.toString()
                    showFutureDateSheet = true
                },
                dayVisualFor = { d ->
                    val iso = d.toString()
                    val dayLogMap = classicLogsByDateAndHabit[iso].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(allKnownHabits, dayLogMap, d)
                    val done = sched.count {
                        HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        sched.isNotEmpty() && done == sched.size -> CalendarCompletionStatus.ALL_DONE
                        done > 0 -> CalendarCompletionStatus.PARTIAL
                        sched.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = done > 0 || sched.isNotEmpty(),
                        hasSecondaryDot = classicJournalsByDate.containsKey(iso)
                    )
                }
            )
        }

        // Quick navigation pills + compact Search & Create controls (no top header bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedDate != today) {
                    item {
                        ExecutingPillChip("Today", false, {
                            haptics.calendarSelect()
                            selectedDateIso = today.toString()
                        })
                    }
                }
                item { ExecutingPillChip("Routines", false, onOpenRoutines) }
                item { ExecutingPillChip("Journal", false, onOpenJournal) }
                item { ExecutingPillChip("Templates", false, { showTemplatesSheet = true }) }
                item { ExecutingPillChip("Calendar", false, onOpenCalendar) }
                item { ExecutingPillChip("Goals", false, onOpenGoals) }
            }
            IconButton(onClick = { searchExpanded = !searchExpanded }, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.a11y_search_tasks),
                    tint = if (searchExpanded) colors.accent else colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    haptics.buttonPress()
                    manageTaskActions = !manageTaskActions
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = if (manageTaskActions) "Done managing tasks" else "Manage tasks",
                    tint = if (manageTaskActions) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    haptics.buttonPress()
                    openNewTaskSheet(schedule = ScheduleType.DAILY, startMinutes = null)
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_create_task), tint = colors.accent, modifier = Modifier.size(20.dp))
            }
        }

        AnimatedVisibility(
            visible = streakBannerTarget != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            streakBannerTarget?.let { (hId, hName) ->
                val liveStreak = (habitStatsById[hId]?.currentStreak ?: 0).coerceAtLeast(1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(colors.accentSoft)
                        .border(ExecutingBorders.hairline, colors.accentBorder, RoundedCornerShape(ExecutingRadii.pill))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$liveStreak day streak · $hName",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Tasks",
                style = classicTimelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = classicTimelineState,
                    style = classicTimelineStyle
                )
            }
        }

        val densityTokens = ExecutingTheme.density
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(densityTokens.listSpacing)
        ) {
            item(key = "classic_tasks_top_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    UniversalWidgetBoardSection(
                        hostEdition = AppEdition.CLASSIC,
                        layout = tasksWidgetLayout,
                        data = tasksBoardData,
                        editMode = tasksWidgetEditMode,
                        sectionTitle = "HABITS WIDGETS",
                        lazyListState = listState,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        showHeaderWhenEmpty = false,
                        onEnterEditMode = {
                            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                                tasksWidgetEditMode = true
                            }
                        },
                        onExitEditMode = { tasksWidgetEditMode = false },
                        onOpenGalleryForPlacement = {
                            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                                tasksReplacingWidgetId = null
                                showTasksWidgetGallery = true
                            }
                        },
                        onReplaceWidget = { id, _ ->
                            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                                tasksReplacingWidgetId = id
                                showTasksWidgetGallery = true
                            }
                        },
                        onUpdateLayout = { next ->
                            onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                        },
                        onToggleHabitToday = { h -> onToggleHabitOnDate(h, today.toString()) },
                        onOpenHabitDetail = onOpenHabitDetail,
                        onOpenHabits = {},
                        onOpenGoals = onOpenGoals
                    )
                }
            }

            if (showTimelineView) {
                universalCompactTimelineItems(
                    state = classicTimelineState,
                    style = classicTimelineStyle,
                    habits = allKnownHabits,
                    logsByDateAndHabit = classicLogsByDateAndHabit,
                    tasksByDate = classicTasksByDate,
                    onToggleHabitOnDate = { h, d -> onToggleHabitOnDate(h, d.toString()) },
                    onToggleTask = onToggleTask,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onQuickAddForDate = { d ->
                        selectedDateIso = d.toString()
                        openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = null)
                    },
                    keyPrefix = "classic_tl",
                    moodByDate = classicMoodByDate,
                    journalsByDate = classicJournalsByDate,
                    onOpenJournal = onOpenJournal,
                    appLockEnabled = settings.appLockEnabled,
                    showJournalPreviews = settings.canShowJournalPreviews()
                )
            } else {
                tasksScreenDayItems(
                    props = props,
                    colors = colors,
                    haptics = haptics,
                    reducedMotion = reducedMotion,
                    today = today,
                    selectedDate = selectedDate,
                    selectedIso = selectedIso,
                    isFutureSelected = isFutureSelected,
                    canCompleteSelectedDate = canCompleteSelectedDate,
                    showArchived = showArchived,
                    onShowArchivedChange = { showArchived = it },
                    selectedCategory = selectedCategory,
                    onSelectedCategoryChange = { selectedCategory = it },
                    categories = categories,
                    classicTasksByDate = classicTasksByDate,
                    searchQuery = searchQuery,
                    localTaskOrder = localTaskOrder,
                    logsByHabit = logsByHabit,
                    habitStatsById = habitStatsById,
                    manageTaskActions = manageTaskActions,
                    canDragReorderTasks = canDragReorderTasks,
                    dayTasks = dayTasks,
                    logsForSelectedDate = logsForSelectedDate,
                    pastIncompleteOnceTasks = pastIncompleteOnceTasks,
                    onEditHabit = {
                        editingTask = it
                        showTaskSheet = true
                    },
                    onDeleteConfirm = { deleteConfirmHabit = it },
                    onOpenNumeric = {
                        numericDialogDateIso = selectedIso
                        numericDialogHabit = it
                    },
                    onStreakTrigger = { id, name ->
                        streakPulseCounter++
                        streakBannerTarget = id to name
                    },
                    onOpenNewTaskDaily = { openNewTaskSheet(ScheduleType.DAILY, null) },
                    onShowFutureDateSheet = { showFutureDateSheet = true },
                    onShowRolloverDialog = { showRolloverDialog = true }
                )
            }
        }
    }

    TasksScreenModals(
        props = props,
        colors = colors,
        haptics = haptics,
        today = today,
        selectedDate = selectedDate,
        selectedIso = selectedIso,
        logsByHabit = logsByHabit,
        dayTasks = dayTasks,
        timedTasks = timedTasks,
        pastIncompleteOnceTasks = pastIncompleteOnceTasks,
        tasksWidgetLayout = tasksWidgetLayout,
        tasksBoardData = tasksBoardData,
        showTaskSheet = showTaskSheet,
        editingTask = editingTask,
        sheetDefaultSchedule = sheetDefaultSchedule,
        sheetDefaultStartMin = sheetDefaultStartMin,
        numericDialogHabit = numericDialogHabit,
        numericDialogDateIso = numericDialogDateIso,
        deleteConfirmHabit = deleteConfirmHabit,
        showRolloverDialog = showRolloverDialog,
        showTemplatesSheet = showTemplatesSheet,
        showFutureDateSheet = showFutureDateSheet,
        showTasksWidgetGallery = showTasksWidgetGallery,
        tasksReplacingWidgetId = tasksReplacingWidgetId,
        onDismissTaskSheet = {
            showTaskSheet = false
            editingTask = null
        },
        onDismissNumericDialog = { numericDialogHabit = null },
        onDismissDeleteConfirm = { deleteConfirmHabit = null },
        onDismissRolloverDialog = { showRolloverDialog = false },
        onDismissTemplatesSheet = { showTemplatesSheet = false },
        onDismissFutureDateSheet = { showFutureDateSheet = false },
        onOpenNewTaskOnce = { openNewTaskSheet(schedule = ScheduleType.ONCE, startMinutes = null) },
        onShowTemplatesSheet = { showTemplatesSheet = true },
        onDismissWidgetGallery = {
            tasksReplacingWidgetId = null
            showTasksWidgetGallery = false
        },
        onClearReplacingWidgetId = { tasksReplacingWidgetId = null }
    )
}

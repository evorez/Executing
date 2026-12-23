package `in`.evorez.executing.ui.screens.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Unarchive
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateTimeBlockItem
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateIso
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.sharedTaskBounds
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private class TasksScreenProps(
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
private fun TasksScreenImpl(props: TasksScreenProps) {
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
                placeholder = { Text("Filter tasks by name or note...") },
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
                    contentDescription = "Search tasks",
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
                Icon(Icons.Outlined.Add, contentDescription = "Create task", tint = colors.accent, modifier = Modifier.size(20.dp))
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


private fun LazyListScope.tasksScreenDayItems(
    props: TasksScreenProps,
    colors: `in`.evorez.executing.ui.theme.ExecutingColors,
    haptics: `in`.evorez.executing.platform.haptics.ExecutingHapticsController,
    reducedMotion: Boolean,
    today: LocalDate,
    selectedDate: LocalDate,
    selectedIso: String,
    isFutureSelected: Boolean,
    canCompleteSelectedDate: Boolean,
    showArchived: Boolean,
    onShowArchivedChange: (Boolean) -> Unit,
    selectedCategory: String,
    onSelectedCategoryChange: (String) -> Unit,
    categories: List<String>,
    classicTasksByDate: Map<String, List<TaskEntity>>,
    searchQuery: String,
    localTaskOrder: List<HabitEntity>,
    logsByHabit: Map<Long, List<HabitLogEntity>>,
    habitStatsById: Map<Long, HabitStatsSummary>,
    manageTaskActions: Boolean,
    canDragReorderTasks: Boolean,
    dayTasks: List<HabitEntity>,
    logsForSelectedDate: Map<Long, HabitLogEntity>,
    pastIncompleteOnceTasks: List<HabitEntity>,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteConfirm: (HabitEntity) -> Unit,
    onOpenNumeric: (HabitEntity) -> Unit,
    onStreakTrigger: (Long, String) -> Unit,
    onOpenNewTaskDaily: () -> Unit,
    onShowFutureDateSheet: () -> Unit,
    onShowRolloverDialog: () -> Unit
) {

            // Task List Section (Active/Archived + Simplified Category Filters, prioritized right below calendar)
            item(key = "tasks_list_controls") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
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
                            label = "Active (${props.activeHabits.size})",
                            selected = !showArchived,
                            onClick = {
                                onShowArchivedChange(false)
                                onSelectedCategoryChange("All")
                            }
                        )
                        StatusSegmentChip(
                            label = "Archived (${props.archivedHabits.size})",
                            selected = showArchived,
                            onClick = {
                                onShowArchivedChange(true)
                                onSelectedCategoryChange("All")
                            }
                        )
                    }
                }

                if (categories.size > 2) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it }) { cat ->
                            ExecutingPillChip(
                                label = cat,
                                selected = selectedCategory == cat,
                                onClick = { onSelectedCategoryChange(cat) }
                            )
                        }
                    }
                }
            }

            val classicDayTasks = if (!showArchived) classicTasksByDate[selectedIso].orEmpty().filter {
                val q = searchQuery.trim().lowercase()
                q.isEmpty() || it.title.lowercase().contains(q)
            } else emptyList()

            if (classicDayTasks.isNotEmpty()) {
                item(key = "classic_day_tasks_$selectedIso") {
                    val classicPhase4 = LocalPhase4Actions.current
                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedIso)
                    ExecutingCard(customPadding = PaddingValues(0.dp)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "PLANNED TASKS (${classicDayTasks.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary,
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
                            )
                            classicDayTasks.forEachIndexed { idx, task ->
                                val isSkipped = !task.isCompleted &&
                                    "${task.id}|${task.dateIso}" in (classicPhase4?.skippedTaskKeys.orEmpty())
                                ExecutingSwipeActionRow(
                                    enabled = canCompleteSel,
                                    isCompleted = task.isCompleted,
                                    isSkipped = isSkipped,
                                    shape = RoundedCornerShape(14.dp),
                                    liteMode = props.settings.liteMode,
                                    reduceMotion = reducedMotion,
                                    onSwipeComplete = {
                                        if (classicPhase4 != null) classicPhase4.swipeCompleteTask(task)
                                        else props.onToggleTask(task)
                                    },
                                    onSwipeSkip = {
                                        classicPhase4?.swipeSkipTask?.invoke(task)
                                    },
                                    onSwipeUnskip = {
                                        classicPhase4?.unskipTask?.invoke(task)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.surface)
                                            .clickable(enabled = canCompleteSel) {
                                                haptics.habitCheck(!task.isCompleted)
                                                props.onToggleTask(task)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (canCompleteSel) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (task.isCompleted) colors.success else Color.Transparent)
                                                    .border(
                                                        width = if (task.isCompleted) 0.dp else 1.8.dp,
                                                        color = if (task.isCompleted) Color.Transparent else colors.textTertiary,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        haptics.habitCheck(!task.isCompleted)
                                                        props.onToggleTask(task)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (task.isCompleted) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Completed",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else null
                                            ),
                                            color = if (task.isCompleted || isSkipped) colors.textTertiary else colors.textPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!task.isCompleted && !isSkipped && classicPhase4 != null) {
                                            IconButton(
                                                onClick = {
                                                    haptics.buttonPress()
                                                    classicPhase4.launchFocusForTask(task)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = "Focus on ${task.title}",
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        if (isSkipped && canCompleteSel && classicPhase4 != null) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = colors.surfaceMuted,
                                                border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable {
                                                        haptics.buttonPress()
                                                        classicPhase4.unskipTask(task)
                                                    }
                                            ) {
                                                Text(
                                                    text = "Restore",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.accent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (idx < classicDayTasks.lastIndex) {
                                    ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (localTaskOrder.isEmpty() && classicDayTasks.isEmpty()) {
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
                        onAction = if (!showArchived) ({ onOpenNewTaskDaily() }) else null
                    )
                }
            } else {
                val remainingTasks = localTaskOrder.filter { habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                    val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today)
                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                }
                val completedTasks = localTaskOrder.filter { habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                    HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today) == HabitDayState.COMPLETED
                }
                val skippedTasks = localTaskOrder.filter { habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                    HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today) == HabitDayState.INTENTIONALLY_SKIPPED
                }

                if (remainingTasks.isNotEmpty()) {
                    item(key = "remaining_tasks_unified_card") {
                        val listPolicy = ExecutingTheme.motionPolicy
                        ExecutingCard(customPadding = PaddingValues(0.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!listPolicy.isOff && remainingTasks.size <= 40) {
                                            Modifier.animateContentSize(
                                                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.componentSpec(listPolicy)
                                            )
                                        } else Modifier
                                    )
                            ) {
                                remainingTasks.forEachIndexed { index, habit ->
                                    val hLogs = logsByHabit[habit.id].orEmpty()
                                    val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                                    val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today)
                                    val stats = habitStatsById[habit.id]
                                    TasksScreenHabitRow(
                                        habit = habit,
                                        selLog = selLog,
                                        state = state,
                                        stats = stats,
                                        showArchived = showArchived,
                                        showManageActions = manageTaskActions,
                                        canCompleteDate = canCompleteSelectedDate,
                                        selectedDate = selectedDate,
                                        selectedIso = selectedIso,
                                        today = today,
                                        canMoveUp = index > 0 && canDragReorderTasks && remainingTasks[index - 1].isTopThree == habit.isTopThree,
                                        canMoveDown = index < remainingTasks.lastIndex && canDragReorderTasks && remainingTasks[index + 1].isTopThree == habit.isTopThree,
                                        onOpenDetail = { props.onOpenHabitDetail(habit.id) },
                                        onEdit = {
                                            onEditHabit(habit)
                                        },
                                        onToggleTopThree = { props.onToggleTopThree(habit) },
                                        onSkip = { props.onSetExplicitState(habit, selectedIso, HabitDayState.INTENTIONALLY_SKIPPED) },
                                        onDuplicate = { props.onDuplicateHabit(habit) },
                                        onMoveUp = {
                                            val fullIdx = localTaskOrder.indexOfFirst { it.id == habit.id }
                                            if (fullIdx > 0) {
                                                val mutable = localTaskOrder.toMutableList()
                                                val tmp = mutable[fullIdx - 1]
                                                mutable[fullIdx - 1] = mutable[fullIdx]
                                                mutable[fullIdx] = tmp
                                                props.onReorderHabits(mutable.map { it.id })
                                            }
                                        },
                                        onMoveDown = {
                                            val fullIdx = localTaskOrder.indexOfFirst { it.id == habit.id }
                                            if (fullIdx in 0 until localTaskOrder.lastIndex) {
                                                val mutable = localTaskOrder.toMutableList()
                                                val tmp = mutable[fullIdx + 1]
                                                mutable[fullIdx + 1] = mutable[fullIdx]
                                                mutable[fullIdx] = tmp
                                                props.onReorderHabits(mutable.map { it.id })
                                            }
                                        },
                                        onArchive = { props.onArchiveHabit(habit.id, !showArchived) },
                                        onDelete = { onDeleteConfirm(habit) },
                                        onOpenNumeric = {
                                                                                        onOpenNumeric(habit)
                                        },
                                        onToggleDone = { willComplete ->
                                            if (willComplete) {
                                                onStreakTrigger(habit.id, habit.name)
                                            }
                                            props.onToggleHabitOnDate(habit, selectedIso)
                                        },
                                        onSwipeDone = {
                                            onStreakTrigger(habit.id, habit.name)
                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                props.onLogHabitValue(habit, selectedIso, HabitScheduleEngine.effectiveTargetValue(habit))
                                            } else {
                                                props.onSetExplicitState(habit, selectedIso, HabitDayState.COMPLETED)
                                            }
                                        }
                                    )
                                    if (index < remainingTasks.lastIndex) {
                                        ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (completedTasks.isNotEmpty()) {
                    item(key = "completed_tasks_unified_card") {
                        var completedSectionExpanded by rememberSaveable { mutableStateOf(false) }
                        ExecutingCard(customPadding = PaddingValues(0.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.buttonPress()
                                        completedSectionExpanded = !completedSectionExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Completed (${completedTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.success
                                )
                                Icon(
                                    imageVector = if (completedSectionExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            val tasksPolicy = ExecutingTheme.motionPolicy
                            AnimatedVisibility(
                                visible = completedSectionExpanded,
                                enter = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelEnter(tasksPolicy),
                                exit = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelExit(tasksPolicy)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    completedTasks.forEachIndexed { index, habit ->
                                        ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                        val hLogs = logsByHabit[habit.id].orEmpty()
                                        val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                                        val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today)
                                        val stats = habitStatsById[habit.id]
                                        TasksScreenHabitRow(
                                            habit = habit,
                                            selLog = selLog,
                                            state = state,
                                            stats = stats,
                                            showArchived = showArchived,
                                            showManageActions = manageTaskActions,
                                            canCompleteDate = canCompleteSelectedDate,
                                            selectedDate = selectedDate,
                                            selectedIso = selectedIso,
                                            today = today,
                                            canMoveUp = false,
                                            canMoveDown = false,
                                            onOpenDetail = { props.onOpenHabitDetail(habit.id) },
                                            onEdit = {
                                                onEditHabit(habit)
                                                },
                                            onToggleTopThree = { props.onToggleTopThree(habit) },
                                            onSkip = { props.onSetExplicitState(habit, selectedIso, HabitDayState.INTENTIONALLY_SKIPPED) },
                                            onDuplicate = { props.onDuplicateHabit(habit) },
                                            onMoveUp = {},
                                            onMoveDown = {},
                                            onArchive = { props.onArchiveHabit(habit.id, !showArchived) },
                                            onDelete = { onDeleteConfirm(habit) },
                                            onOpenNumeric = {
                                                                                                onOpenNumeric(habit)
                                            },
                                            onToggleDone = { props.onToggleHabitOnDate(habit, selectedIso) },
                                            onSwipeDone = {
                                                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                    props.onLogHabitValue(habit, selectedIso, HabitScheduleEngine.effectiveTargetValue(habit))
                                                } else {
                                                    props.onSetExplicitState(habit, selectedIso, HabitDayState.COMPLETED)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (skippedTasks.isNotEmpty()) {
                    item(key = "skipped_tasks_unified_card") {
                        var skippedSectionExpanded by rememberSaveable { mutableStateOf(false) }
                        ExecutingCard(customPadding = PaddingValues(0.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.buttonPress()
                                        skippedSectionExpanded = !skippedSectionExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Skipped (${skippedTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.skipped
                                )
                                Icon(
                                    imageVector = if (skippedSectionExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            val tasksPolicy = ExecutingTheme.motionPolicy
                            AnimatedVisibility(
                                visible = skippedSectionExpanded,
                                enter = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelEnter(tasksPolicy),
                                exit = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelExit(tasksPolicy)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    skippedTasks.forEach { habit ->
                                        ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                        val hLogs = logsByHabit[habit.id].orEmpty()
                                        val selLog = hLogs.firstOrNull { it.dateIso == selectedIso }
                                        val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today)
                                        val stats = habitStatsById[habit.id]
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            TasksScreenHabitRow(
                                                habit = habit,
                                                selLog = selLog,
                                                state = state,
                                                stats = stats,
                                                showArchived = showArchived,
                                                showManageActions = manageTaskActions,
                                                canCompleteDate = canCompleteSelectedDate,
                                                selectedDate = selectedDate,
                                                selectedIso = selectedIso,
                                                today = today,
                                                canMoveUp = false,
                                                canMoveDown = false,
                                                onOpenDetail = { props.onOpenHabitDetail(habit.id) },
                                                onEdit = {
                                                    onEditHabit(habit)
                                                        },
                                                onToggleTopThree = { props.onToggleTopThree(habit) },
                                                onSkip = { props.onSetExplicitState(habit, selectedIso, HabitDayState.INTENTIONALLY_SKIPPED) },
                                                onDuplicate = { props.onDuplicateHabit(habit) },
                                                onMoveUp = {},
                                                onMoveDown = {},
                                                onArchive = { props.onArchiveHabit(habit.id, !showArchived) },
                                                onDelete = { onDeleteConfirm(habit) },
                                                onOpenNumeric = {
                                                                                                        onOpenNumeric(habit)
                                                },
                                                onToggleDone = {
                                                    if (canCompleteSelectedDate) {
                                                        props.onSetExplicitState(habit, selectedIso, HabitDayState.PENDING)
                                                    }
                                                },
                                                onSwipeDone = {
                                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                        props.onLogHabitValue(habit, selectedIso, HabitScheduleEngine.effectiveTargetValue(habit))
                                                    } else {
                                                        props.onSetExplicitState(habit, selectedIso, HabitDayState.COMPLETED)
                                                    }
                                                }
                                            )
                                            if (canCompleteSelectedDate) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = colors.surfaceMuted,
                                                        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable {
                                                                haptics.buttonPress()
                                                                props.onSetExplicitState(habit, selectedIso, HabitDayState.PENDING)
                                                            }
                                                    ) {
                                                        Text(
                                                            text = "Restore to Pending",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = colors.accent,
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
                }
            }

            if (isFutureSelected) {
                item(key = "future_date_banner") {
                    ExecutingCard(onClick = { onShowFutureDateSheet() }, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Upcoming · ${formatFriendlyDateWithDay(selectedDate, today)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Long-press any date or tap here to add a task or apply a template.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Text("+ Add", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                    }
                }
            }

            if (pastIncompleteOnceTasks.isNotEmpty()) {
                item(key = "rollover_banner") {
                    ExecutingCard(onClick = { onShowRolloverDialog() }, accentBorder = true) {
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

            // Detailed Day Summary collapsed by default, flat without nested expandables
            item(key = "selected_day_details") {
                val dayCompleted = remember(dayTasks, logsForSelectedDate, selectedDate, today) {
                    dayTasks.filter {
                        HabitScheduleEngine.resolveDayState(it, selectedDate, logsForSelectedDate[it.id], today) == HabitDayState.COMPLETED
                    }
                }
                val dayIncomplete = remember(dayTasks, logsForSelectedDate, selectedDate, today) {
                    dayTasks.filter {
                        val st = HabitScheduleEngine.resolveDayState(it, selectedDate, logsForSelectedDate[it.id], today)
                        st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                    }
                }
                val dayTrackerLogsById = remember(props.trackerLogs, selectedIso) {
                    props.trackerLogs.filter { it.dateIso == selectedIso }.associateBy { it.trackerId }
                }
                val enabledTrackers = remember(props.trackers) { props.trackers.filter { it.isEnabled } }
                val moodTracker = remember(props.trackers) { props.trackers.firstOrNull { it.key == "mood" } }
                val moodValue = moodTracker?.let { dayTrackerLogsById[it.id]?.value?.toInt() }
                val dayJournals = remember(props.journalEntries, selectedIso) {
                    props.journalEntries.filter { it.dateIso == selectedIso }
                }

                var showDetailsExpanded by rememberSaveable(selectedIso) { mutableStateOf(false) }

                ExecutingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                showDetailsExpanded = !showDetailsExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "DAY SUMMARY · ${formatFriendlyDateWithDay(selectedDate, today).uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            val moodChip = moodValue?.let { v ->
                                " · ${MoodEmojis.emojiFor(v)}"
                            }.orEmpty()
                            Text(
                                text = "${dayCompleted.size} done · ${dayIncomplete.size} remaining${if (dayJournals.isNotEmpty()) " · ${dayJournals.size} note" else ""}$moodChip",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (enabledTrackers.isNotEmpty() || dayTrackerLogsById.isNotEmpty() || dayJournals.isNotEmpty()) {
                            Icon(
                                imageVector = if (showDetailsExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (showDetailsExpanded) "Collapse day details" else "Expand day details",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val detailsPolicy = ExecutingTheme.motionPolicy
                    AnimatedVisibility(
                        visible = showDetailsExpanded,
                        enter = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelEnter(detailsPolicy),
                        exit = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelExit(detailsPolicy)
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (enabledTrackers.isNotEmpty() || dayTrackerLogsById.isNotEmpty()) {
                                enabledTrackers.forEach { tr ->
                                    val tl = dayTrackerLogsById[tr.id]
                                    val valTxt = if (tl == null) "Not recorded" else if (tr.key == "mood") {
                                        MoodEmojis.emojiFor(kotlin.math.round(tl.value).toInt())
                                    } else {
                                        val n = if (tl.value % 1.0 == 0.0) tl.value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", tl.value)
                                        if (tr.unit.isNotBlank()) "$n ${tr.unit}" else n
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(tr.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                        Text(valTxt, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = if (tl != null) colors.accent else colors.textTertiary)
                                    }
                                }
                            }

                            if (dayJournals.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                                        .background(colors.surfaceRecessed)
                                        .clickable { props.onOpenJournal() }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (props.appLockEnabled) {
                                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = "${dayJournals.size} journal ${if (dayJournals.size == 1) "entry" else "entries"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "View →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TasksScreenModals(
    props: TasksScreenProps,
    colors: `in`.evorez.executing.ui.theme.ExecutingColors,
    haptics: `in`.evorez.executing.platform.haptics.ExecutingHapticsController,
    today: LocalDate,
    selectedDate: LocalDate,
    selectedIso: String,
    logsByHabit: Map<Long, List<HabitLogEntity>>,
    dayTasks: List<HabitEntity>,
    timedTasks: List<HabitEntity>,
    pastIncompleteOnceTasks: List<HabitEntity>,
    tasksWidgetLayout: List<`in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance>,
    tasksBoardData: UniversalWidgetBoardData,
    showTaskSheet: Boolean,
    editingTask: HabitEntity?,
    sheetDefaultSchedule: ScheduleType,
    sheetDefaultStartMin: Int?,
    numericDialogHabit: HabitEntity?,
    numericDialogDateIso: String,
    deleteConfirmHabit: HabitEntity?,
    showRolloverDialog: Boolean,
    showTemplatesSheet: Boolean,
    showFutureDateSheet: Boolean,
    showTasksWidgetGallery: Boolean,
    tasksReplacingWidgetId: String?,
    onDismissTaskSheet: () -> Unit,
    onDismissNumericDialog: () -> Unit,
    onDismissDeleteConfirm: () -> Unit,
    onDismissRolloverDialog: () -> Unit,
    onDismissTemplatesSheet: () -> Unit,
    onDismissFutureDateSheet: () -> Unit,
    onOpenNewTaskOnce: () -> Unit,
    onShowTemplatesSheet: () -> Unit,
    onDismissWidgetGallery: () -> Unit,
    onClearReplacingWidgetId: () -> Unit
) {
    if (showTaskSheet) {
        TaskEditorSheet(
            initial = editingTask,
            goals = props.goals,
            defaultDateIso = selectedIso,
            defaultScheduleType = sheetDefaultSchedule,
            defaultStartMinutes = sheetDefaultStartMin,
            defaultTopThree = editingTask?.isTopThree ?: false,
            trackers = props.trackers,
            habitLogs = props.allLogs,
            trackerLogs = props.trackerLogs,
            waterCupSizeMl = props.settings.waterCupSizeMl,
            onDismiss = onDismissTaskSheet,
            onEnsureRemindersEnabled = props.onEnsureRemindersEnabled,
            onSave = { saved ->
                props.onSaveTask(saved)
                onDismissTaskSheet()
            }
        )
    }

    numericDialogHabit?.let { habit ->
        val p4 = LocalPhase4Actions.current
        if (p4 != null) {
            LaunchedEffect(habit.id, numericDialogDateIso) {
                p4.openQuickLogForHabit(habit, numericDialogDateIso)
                onDismissNumericDialog()
            }
        } else {
            val habitLogs = logsByHabit[habit.id].orEmpty()
            QuickLogBottomSheet(
                target = QuickLogTarget.HabitTarget(
                    habit = habit,
                    logs = habitLogs,
                    linkedTracker = null
                ),
                initialDateIso = numericDialogDateIso,
                waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
                onDismiss = onDismissNumericDialog,
                onSaveHabitValue = { h, dIso, v, _ ->
                    haptics.saveSuccess()
                    props.onLogHabitValue(h, dIso, v)
                },
                onSaveTrackerValue = { _, _, _, _ -> }
            )
        }
    }

    deleteConfirmHabit?.let { habit ->
        ExecutingConfirmDialog(
            title = "Delete \"${habit.name}\"?",
            message = "This permanently removes the task and all historical logs. Consider archiving instead to preserve history.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                props.onDeleteTask(habit.id)
                onDismissDeleteConfirm()
            },
            onDismiss = onDismissDeleteConfirm
        )
    }

    if (showRolloverDialog) {
        val selectedIds = remember(pastIncompleteOnceTasks) {
            mutableStateListOf<Long>().apply { addAll(pastIncompleteOnceTasks.map { it.id }) }
        }
        AlertDialog(
            onDismissRequest = onDismissRolloverDialog,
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
                        props.onRolloverTasks(selectedIds.toList(), selectedIso)
                        onDismissRolloverDialog()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Move") }
            },
            dismissButton = {
                TextButton(onClick = onDismissRolloverDialog) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showTemplatesSheet) {
        TasksTemplatesSheet(
            selectedIso = selectedIso,
            timedTasks = timedTasks,
            customTemplates = props.customTemplates,
            deletedBuiltInIds = props.deletedBuiltInTemplateIds,
            onDismiss = onDismissTemplatesSheet,
            onApply = { tpl ->
                props.onApplyTemplateDay(tpl, selectedIso)
                onDismissTemplatesSheet()
            },
            onSaveCustomTemplate = props.onSaveCustomTemplate,
            onDeleteCustomTemplate = props.onDeleteCustomTemplate,
            onDeleteBuiltInTemplate = props.onDeleteBuiltInTemplate,
            onRestoreDefaultTemplates = props.onRestoreDefaultTemplates
        )
    }

    if (showFutureDateSheet) {
        FutureDateActionsSheet(
            date = selectedDate,
            today = today,
            scheduledCount = dayTasks.size,
            onDismiss = onDismissFutureDateSheet,
            onAddTask = {
                onDismissFutureDateSheet()
                onOpenNewTaskOnce()
            },
            onApplyTemplate = {
                onDismissFutureDateSheet()
                onShowTemplatesSheet()
            },
            onOpenJournal = {
                onDismissFutureDateSheet()
                props.onOpenJournal()
            }
        )
    }

    if (showTasksWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(props.settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.CLASSIC,
            currentLayout = tasksWidgetLayout,
            data = tasksBoardData,
            initialPlacement = UniversalWidgetPlacement.HABITS_TOP,
            replacingWidgetId = tasksReplacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(tasksWidgetLayout, kind, useOriginStyle, slot)
                props.onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                onDismissWidgetGallery()
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(tasksWidgetLayout, targetId, newKind, useOriginStyle)
                props.onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                onClearReplacingWidgetId()
                onDismissWidgetGallery()
            },
            onDismiss = onDismissWidgetGallery
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FutureDateActionsSheet(
    date: LocalDate,
    today: LocalDate,
    scheduledCount: Int,
    onDismiss: () -> Unit,
    onAddTask: () -> Unit,
    onApplyTemplate: () -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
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
            Text(
                text = formatFriendlyDateWithDay(date, today),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )
            Text(
                text = if (scheduledCount == 0) "Nothing planned for this upcoming date yet."
                else "$scheduledCount task${if (scheduledCount == 1) "" else "s"} scheduled for this date.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            ExecutingCard(onClick = onAddTask, accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Add Task", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Includes time, reminder & alarm options", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            ExecutingCard(onClick = onApplyTemplate) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Apply Day Template", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Load a blueprint onto ${formatFriendlyDate(date, today)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            ExecutingCard(onClick = onOpenJournal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open Journal", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Write notes or plan ahead", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("View Scheduled Tasks", color = colors.textSecondary)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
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
    val phase4Actions = LocalPhase4Actions.current
    var showCreateCustom by remember { mutableStateOf(false) }

    val parsedCustom = remember(customTemplates) {
        val parserJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        customTemplates.mapNotNull { entity ->
            runCatching { entity to parserJson.decodeFromString<StarterTemplate>(entity.payloadJson) }.getOrNull()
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (phase4Actions != null) {
                        Button(
                            onClick = {
                                onDismiss()
                                phase4Actions.openSmartPaste(selectedIso)
                            },
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surface, contentColor = colors.accent),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = "Smart Paste", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Smart Paste", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { showCreateCustom = true },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("+ Add", style = MaterialTheme.typography.labelMedium)
                    }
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
private fun TasksCollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceRecessed)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptics.buttonPress()
                    onToggle()
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 6.dp)) {
                content()
            }
        }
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
    val haptics = LocalExecutingHaptics.current
    val maxTarget = HabitScheduleEngine.effectiveTargetValue(habit).toFloat().coerceAtLeast(1f)
    var sliderVal by remember(habit.id, currentValue) {
        mutableFloatStateOf(currentValue.toFloat().coerceIn(0f, maxTarget))
    }
    val roundedVal = sliderVal.roundToInt()
    val targetInt = maxTarget.roundToInt()
    val effectiveUnit = when {
        habit.unit.isNotBlank() -> habit.unit
        habit.type == HabitType.DURATION -> "min"
        else -> ""
    }
    val unitSuffix = if (effectiveUnit.isNotBlank()) " $effectiveUnit" else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(habit.name, color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$roundedVal / $targetInt$unitSuffix",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (roundedVal >= targetInt) colors.success else colors.accent
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceRecessed,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    sliderVal = (sliderVal - 1f).coerceIn(0f, maxTarget)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("−", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceRecessed,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    sliderVal = (sliderVal + 1f).coerceIn(0f, maxTarget)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
                Slider(
                    value = sliderVal,
                    onValueChange = { next ->
                        val prevInt = sliderVal.roundToInt()
                        sliderVal = next
                        if (next.roundToInt() != prevInt) {
                            haptics.sliderDetent()
                        }
                    },
                    valueRange = 0f..maxTarget,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.surfaceRecessed
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = colors.successSoft,
                        border = BorderStroke(ExecutingBorders.hairline, colors.success.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(ExecutingRadii.pill))
                            .clickable {
                                haptics.habitCheck(true)
                                onSave(maxTarget.toDouble())
                            }
                    ) {
                        Text(
                            text = "Complete ($targetInt$unitSuffix)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.success,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(roundedVal.toDouble()) },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TasksScreenHabitRow(
    habit: HabitEntity,
    selLog: HabitLogEntity?,
    state: HabitDayState,
    stats: HabitStatsSummary?,
    showArchived: Boolean,
    showManageActions: Boolean,
    canCompleteDate: Boolean,
    selectedDate: LocalDate,
    selectedIso: String,
    today: LocalDate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onToggleTopThree: () -> Unit,
    onSkip: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenNumeric: () -> Unit,
    onToggleDone: (Boolean) -> Unit,
    onSwipeDone: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    val liteMode = `in`.evorez.executing.ui.theme.LocalAppSettings.current.liteMode
    val phase4Actions = LocalPhase4Actions.current
    var menuOpen by remember { mutableStateOf(false) }
    val done = state == HabitDayState.COMPLETED
    val partial = state == HabitDayState.PARTIALLY_COMPLETED
    val skipped = state == HabitDayState.INTENTIONALLY_SKIPPED

    if (!showArchived && canCompleteDate) {
        ExecutingSwipeActionRow(
            enabled = true,
            isCompleted = done,
            isSkipped = skipped,
            shape = RoundedCornerShape(14.dp),
            liteMode = liteMode,
            reduceMotion = reduceMotion,
            onSwipeComplete = {
                if (phase4Actions != null) {
                    phase4Actions.swipeCompleteHabit(habit, selectedIso)
                } else {
                    onSwipeDone()
                }
            },
            onSwipeSkip = {
                if (phase4Actions != null) {
                    phase4Actions.swipeSkipHabit(habit, selectedIso)
                } else {
                    onSkip()
                }
            },
            onSwipeUnskip = {
                phase4Actions?.unskipHabit?.invoke(habit, selectedIso)
            }
        ) {
            TasksScreenHabitRowInner(
                habit = habit,
                selLog = selLog,
                done = done,
                partial = partial,
                skipped = skipped,
                stats = stats,
                showArchived = showArchived,
                showManageActions = showManageActions,
                canCompleteDate = canCompleteDate,
                selectedDate = selectedDate,
                today = today,
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onOpenDetail = onOpenDetail,
                onEdit = onEdit,
                onToggleTopThree = onToggleTopThree,
                onSkip = onSkip,
                onDuplicate = onDuplicate,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onArchive = onArchive,
                onDelete = onDelete,
                onOpenNumeric = onOpenNumeric,
                onToggleDone = onToggleDone
            )
        }
    } else {
        TasksScreenHabitRowInner(
            habit = habit,
            selLog = selLog,
            done = done,
            partial = partial,
            skipped = skipped,
            stats = stats,
            showArchived = showArchived,
            showManageActions = showManageActions,
            canCompleteDate = canCompleteDate,
            selectedDate = selectedDate,
            today = today,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            menuOpen = menuOpen,
            onMenuOpenChange = { menuOpen = it },
            onOpenDetail = onOpenDetail,
            onEdit = onEdit,
            onToggleTopThree = onToggleTopThree,
            onSkip = onSkip,
            onDuplicate = onDuplicate,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onArchive = onArchive,
            onDelete = onDelete,
            onOpenNumeric = onOpenNumeric,
            onToggleDone = onToggleDone
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TasksScreenHabitRowInner(
    habit: HabitEntity,
    selLog: HabitLogEntity?,
    done: Boolean,
    partial: Boolean,
    skipped: Boolean,
    stats: HabitStatsSummary?,
    showArchived: Boolean,
    showManageActions: Boolean,
    canCompleteDate: Boolean,
    selectedDate: LocalDate,
    today: LocalDate,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onToggleTopThree: () -> Unit,
    onSkip: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onOpenNumeric: () -> Unit,
    onToggleDone: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    var showLongPressOptions by remember { mutableStateOf(false) }

    if (showLongPressOptions) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showLongPressOptions = false },
            onEdit = onEdit,
            onDetails = onOpenDetail,
            onDelete = onDelete
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedTaskBounds("task_card_${habit.id}")
            .background(colors.surface)
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = {
                    haptics.buttonPress()
                    showLongPressOptions = true
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TaskIconTile(
            iconKey = habit.iconKey,
            category = habit.category,
            emoji = habit.emoji,
            colorKey = habit.colorKey,
            customColorHex = habit.customColorHex,
            isCompleted = done,
            size = 34.dp,
            habitName = habit.name
        )
        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            val titleColor by animateColorAsState(
                targetValue = if (done) colors.textTertiary else colors.textPrimary,
                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec(ExecutingTheme.motionPolicy),
                label = "taskTitleColor"
            )
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (done) TextDecoration.LineThrough else null
                ),
                color = titleColor,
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
                    add("${stats.completionRatePercent}%")
                }
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!showArchived) {
            if (habit.reminderMode == ReminderMode.ALARM) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = "Alarm",
                    tint = Color(0xFFFB7185),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            } else if (habit.reminderMode == ReminderMode.NOTIFICATION) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notification",
                    tint = Color(0xFF60A5FA),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            val p4 = LocalPhase4Actions.current
            val appSettings = ExecutingTheme.settings
            if (!done && !showArchived && canCompleteDate && p4 != null &&
                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
            ) {
                HabitSmartQuickActionPill(
                    habit = habit,
                    log = selLog,
                    linkedTracker = null,
                    waterCupSizeMl = appSettings.waterCupSizeMl,
                    onToggleBoolean = { onToggleDone(!done) },
                    onQuickIncrement = { delta ->
                        p4.incrementHabitQuickly(habit, selectedDate.toString(), delta)
                    },
                    onOpenQuickLog = onOpenNumeric,
                    onLaunchFocus = {
                        p4.launchFocusForHabit(habit, selLog?.recordedValue ?: 0.0)
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            val hStreak = stats?.currentStreak ?: 0
            if (hStreak > 0) {
                val flameColor = Color(0xFFFF9F43)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(flameColor.copy(alpha = if (done) 0.22f else 0.12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = flameColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${hStreak}d",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = flameColor
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }
            if (showManageActions) {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onToggleTopThree()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (habit.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Star priority",
                        tint = if (habit.isTopThree) colors.accent else colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onEdit()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit task",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onDelete()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete task",
                        tint = colors.danger,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (showManageActions) {
            Box {
                IconButton(onClick = { onMenuOpenChange(true) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Task options", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { onMenuOpenChange(false) },
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    containerColor = colors.surfaceElevated
                ) {
                    if (!showArchived) {
                        if (canCompleteDate) {
                            DropdownMenuItem(
                                text = { Text("Skip ${formatFriendlyDate(selectedDate, today)}") },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onSkip()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                onMenuOpenChange(false)
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                onMenuOpenChange(false)
                                onDuplicate()
                            }
                        )
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text("Move Up") },
                                leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onMoveUp()
                                }
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text("Move Down") },
                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    onMenuOpenChange(false)
                                    onMoveDown()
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
                            onMenuOpenChange(false)
                            onArchive()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = colors.danger) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp)) },
                        onClick = {
                            onMenuOpenChange(false)
                            onDelete()
                        }
                    )
                }
            }
        }

        if (!showArchived && canCompleteDate) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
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
                    .clickable {
                        val willComplete = !done
                        haptics.habitCheck(willComplete)
                        onToggleDone(willComplete)
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    done -> Icon(Icons.Outlined.Check, contentDescription = "Done", tint = colors.onAccent, modifier = Modifier.size(15.dp))
                    partial -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                    skipped -> Text("–", style = MaterialTheme.typography.labelLarge, color = colors.skipped)
                }
            }
        }
    }
}

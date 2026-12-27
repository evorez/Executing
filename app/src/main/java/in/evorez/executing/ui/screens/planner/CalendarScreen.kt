package `in`.evorez.executing.ui.screens.planner

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.ResolvedTimetableOccurrence
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.ExecutionScoreBreakdown
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Immutable
private data class CalendarDayCellData(
    val dayNum: Int,
    val date: LocalDate,
    val iso: String,
    val scheduledCount: Int,
    val doneCount: Int,
    val missedCount: Int,
    val hasTasksOrBlocks: Boolean,
    val hasExtraRecords: Boolean
)

@Immutable
private data class CalendarHabitItemState(
    val habit: HabitEntity,
    val log: HabitLogEntity?,
    val displayState: HabitDayState
)

@Immutable
private data class CalendarSelectedDayData(
    val selectedDate: LocalDate,
    val selIso: String,
    val isFutureDate: Boolean,
    val selHabits: List<CalendarHabitItemState>,
    val selDone: Int,
    val selPartial: Int,
    val selSkipped: Int,
    val selMissed: Int,
    val selPending: Int,
    val selRate: Int,
    val selTasks: List<TaskEntity>,
    val selBlocks: List<PlannerBlockEntity>,
    val selJournals: List<JournalEntryEntity>,
    val selTrackerLogsById: Map<Long, TrackerLogEntity>,
    val selFocus: List<FocusSessionEntity>,
    val enabledTrackers: List<PersonalTrackerEntity>,
    val scoreBreakdown: ExecutionScoreBreakdown
)

@Immutable
private data class CalendarPreparedData(
    val month: YearMonth,
    val cellsByDay: Map<Int, CalendarDayCellData>,
    val selectedDay: CalendarSelectedDayData
)

private class ParsedHabitSchedule(
    val habit: HabitEntity,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val customDates: Set<String>
) {
    fun isScheduledOn(date: LocalDate, iso: String): Boolean {
        val effectiveStart = startDate ?: date
        if (date.isBefore(effectiveStart)) return false
        if (endDate != null && date.isAfter(endDate)) return false

        if (habit.scheduleType != ScheduleType.CUSTOM &&
            HabitScheduleEngine.isDayInMask(habit.restDaysMask, date.dayOfWeek)
        ) {
            return false
        }

        return when (habit.scheduleType) {
            ScheduleType.ONCE -> date == effectiveStart
            ScheduleType.HOURLY -> true
            ScheduleType.DAILY -> true
            ScheduleType.SELECTED_WEEKDAYS -> HabitScheduleEngine.isDayInMask(habit.scheduleDaysMask, date.dayOfWeek)
            ScheduleType.WEEKLY_FREQUENCY -> true
            ScheduleType.MONTHLY_FREQUENCY -> true
            ScheduleType.YEARLY -> {
                date.month == effectiveStart.month &&
                    date.dayOfMonth == minOf(effectiveStart.dayOfMonth, date.lengthOfMonth())
            }
            ScheduleType.EVERY_N_DAYS -> {
                val interval = habit.intervalDays.coerceAtLeast(1)
                val diff = ChronoUnit.DAYS.between(effectiveStart, date)
                diff >= 0 && (diff % interval == 0L)
            }
            ScheduleType.CUSTOM -> iso in customDates
        }
    }

    fun resolveDayState(
        date: LocalDate,
        iso: String,
        log: HabitLogEntity?,
        today: LocalDate
    ): HabitDayState {
        if (!isScheduledOn(date, iso)) {
            return when (log?.state) {
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                else -> HabitDayState.NOT_SCHEDULED
            }
        }
        if (log != null) {
            return when (log.state) {
                HabitDayState.INTENTIONALLY_SKIPPED -> HabitDayState.INTENTIONALLY_SKIPPED
                HabitDayState.COMPLETED -> HabitDayState.COMPLETED
                HabitDayState.PARTIALLY_COMPLETED -> HabitDayState.PARTIALLY_COMPLETED
                HabitDayState.MISSED -> HabitDayState.MISSED
                HabitDayState.PENDING -> if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
                HabitDayState.NOT_SCHEDULED -> HabitDayState.NOT_SCHEDULED
            }
        }
        return if (date.isBefore(today)) HabitDayState.MISSED else HabitDayState.PENDING
    }
}

private fun prepareCalendarData(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    blocks: List<PlannerBlockEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    scoreWeights: ExecutionScoreWeights
): CalendarPreparedData {
    val monthPrefix = month.toString() // e.g. "2026-12"
    val selIso = selectedDate.toString()

    // Single-pass filtering scoped strictly to the visible month and selected date
    val logsByDate = HashMap<String, MutableList<HabitLogEntity>>(36)
    for (log in logs) {
        val d = log.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            logsByDate.getOrPut(d) { ArrayList() }.add(log)
        }
    }

    val tasksByDate = HashMap<String, MutableList<TaskEntity>>(36)
    for (t in tasks) {
        val d = t.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            tasksByDate.getOrPut(d) { ArrayList() }.add(t)
        }
    }

    val blocksByDate = HashMap<String, MutableList<PlannerBlockEntity>>(36)
    for (b in blocks) {
        val d = b.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            blocksByDate.getOrPut(d) { ArrayList() }.add(b)
        }
    }

    val journalByDate = HashMap<String, MutableList<JournalEntryEntity>>(36)
    for (j in journalEntries) {
        val d = j.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            journalByDate.getOrPut(d) { ArrayList() }.add(j)
        }
    }

    val trackerLogsByDate = HashMap<String, MutableList<TrackerLogEntity>>(36)
    for (tl in trackerLogs) {
        val d = tl.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            trackerLogsByDate.getOrPut(d) { ArrayList() }.add(tl)
        }
    }

    val focusByDate = HashMap<String, MutableList<FocusSessionEntity>>(36)
    for (f in focusSessions) {
        val d = f.dateIso
        if (d.startsWith(monthPrefix) || d == selIso) {
            focusByDate.getOrPut(d) { ArrayList() }.add(f)
        }
    }

    // Parse habit dates once instead of 42x per habit
    val parsedHabits = habits.map { h ->
        ParsedHabitSchedule(
            habit = h,
            startDate = runCatching { LocalDate.parse(h.startDateIso) }.getOrNull(),
            endDate = h.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
            customDates = if (h.scheduleType == ScheduleType.CUSTOM && h.customDatesCsv.isNotBlank()) {
                h.customDatesCsv.split(",").mapTo(HashSet()) { it.trim() }
            } else {
                emptySet()
            }
        )
    }

    val daysInMonth = month.lengthOfMonth()
    val cellsByDay = HashMap<Int, CalendarDayCellData>(daysInMonth)
    for (dayNum in 1..daysInMonth) {
        val date = month.atDay(dayNum)
        val iso = date.toString()
        val dLogs = logsByDate[iso].orEmpty()
        val dLogMap = if (dLogs.isEmpty()) emptyMap() else dLogs.associateBy { it.habitId }
        val isAfterToday = date.isAfter(today)

        var scheduledCount = 0
        var doneCount = 0
        var missedCount = 0

        for (ph in parsedHabits) {
            val h = ph.habit
            val log = dLogMap[h.id]
            val hasRecord = HabitScheduleEngine.hasHistoricalRecord(log)
            if ((!h.isArchived || hasRecord) && (ph.isScheduledOn(date, iso) || hasRecord)) {
                val state = ph.resolveDayState(date, iso, log, today)
                if (state != HabitDayState.INTENTIONALLY_SKIPPED && state != HabitDayState.NOT_SCHEDULED) {
                    scheduledCount++
                }
                if (state == HabitDayState.COMPLETED) {
                    doneCount++
                } else if (!isAfterToday && state == HabitDayState.MISSED) {
                    missedCount++
                }
            }
        }

        val hasTasksOrBlocks = !tasksByDate[iso].isNullOrEmpty() || !blocksByDate[iso].isNullOrEmpty()
        val hasExtraRecords = !journalByDate[iso].isNullOrEmpty() ||
            !trackerLogsByDate[iso].isNullOrEmpty() ||
            !focusByDate[iso].isNullOrEmpty()

        cellsByDay[dayNum] = CalendarDayCellData(
            dayNum = dayNum,
            date = date,
            iso = iso,
            scheduledCount = scheduledCount,
            doneCount = doneCount,
            missedCount = missedCount,
            hasTasksOrBlocks = hasTasksOrBlocks,
            hasExtraRecords = hasExtraRecords
        )
    }

    // Selected date details
    val isFutureDate = selectedDate.isAfter(today)
    val selLogs = logsByDate[selIso].orEmpty()
    val selLogMap = if (selLogs.isEmpty()) emptyMap() else selLogs.associateBy { it.habitId }
    val selTasks = tasksByDate[selIso].orEmpty()
    val selBlocks = blocksByDate[selIso].orEmpty().sortedBy { it.startMinutes }
    val selJournals = journalByDate[selIso].orEmpty()
    val selTrackerLogs = trackerLogsByDate[selIso].orEmpty()
    val selTrackerLogMap = if (selTrackerLogs.isEmpty()) emptyMap() else selTrackerLogs.associateBy { it.trackerId }
    val selFocus = focusByDate[selIso].orEmpty()
    val enabledTrackers = trackers.filter { it.isEnabled }.sortedBy { it.sortOrder }

    val selHabitStates = ArrayList<CalendarHabitItemState>()
    var selDone = 0
    var selPartial = 0
    var selSkipped = 0
    var selMissed = 0
    var selPending = 0

    for (ph in parsedHabits) {
        val h = ph.habit
        val log = selLogMap[h.id]
        val hasRecord = HabitScheduleEngine.hasHistoricalRecord(log)
        if ((!h.isArchived || hasRecord) && (ph.isScheduledOn(selectedDate, selIso) || hasRecord)) {
            val rawState = ph.resolveDayState(selectedDate, selIso, log, today)
            val displayState = if (isFutureDate && rawState == HabitDayState.MISSED) {
                HabitDayState.PENDING
            } else {
                rawState
            }
            selHabitStates.add(CalendarHabitItemState(habit = h, log = log, displayState = displayState))
            when (rawState) {
                HabitDayState.COMPLETED -> selDone++
                HabitDayState.PARTIALLY_COMPLETED -> selPartial++
                HabitDayState.INTENTIONALLY_SKIPPED -> selSkipped++
                HabitDayState.MISSED -> if (!isFutureDate) selMissed++
                HabitDayState.PENDING -> selPending++
                HabitDayState.NOT_SCHEDULED -> Unit
            }
        }
    }

    val selRate = if (isFutureDate) {
        0
    } else {
        AnalyticsCalculator.completionRateForRange(habits, selLogs, selectedDate, selectedDate, today) ?: 0
    }
    val scoreBreakdown = ExecutionScoreCalculator.calculateForDate(
        date = selectedDate,
        habits = habits,
        logsForDate = selLogs,
        tasksForDate = selTasks,
        journalEntriesForDate = selJournals,
        trackerLogsForDate = selTrackerLogs,
        weights = scoreWeights,
        today = today
    )

    return CalendarPreparedData(
        month = month,
        cellsByDay = cellsByDay,
        selectedDay = CalendarSelectedDayData(
            selectedDate = selectedDate,
            selIso = selIso,
            isFutureDate = isFutureDate,
            selHabits = selHabitStates,
            selDone = selDone,
            selPartial = selPartial,
            selSkipped = selSkipped,
            selMissed = selMissed,
            selPending = selPending,
            selRate = selRate,
            selTasks = selTasks,
            selBlocks = selBlocks,
            selJournals = selJournals,
            selTrackerLogsById = selTrackerLogMap,
            selFocus = selFocus,
            enabledTrackers = enabledTrackers,
            scoreBreakdown = scoreBreakdown
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    blocks: List<PlannerBlockEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    goals: List<GoalWithMilestones> = emptyList(),
    scoreWeights: ExecutionScoreWeights,
    appLockEnabled: Boolean,
    onBack: () -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    onSetHabitState: (HabitEntity, String, HabitDayState) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSaveTask: (HabitEntity) -> Unit = {},
    onOpenHabitDetail: (Long) -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit = {},
    onLogTrackerValue: (Long, String, Double) -> Unit,
    onDeleteTrackerLog: (Long, String) -> Unit,
    onOpenJournal: () -> Unit,
    settings: AppSettings = AppSettings(),
    onUpdateSettings: (((AppSettings) -> AppSettings) -> Unit)? = null,
    initialDateIso: String? = null,
    onConsumeInitialDate: () -> Unit = {},
    timetableBatches: List<TimetableBatchEntity> = emptyList(),
    timetableEntries: List<TimetableEntryEntity> = emptyList(),
    timetableOverrides: List<TimetableOccurrenceOverrideEntity> = emptyList(),
    onOpenTimetableImport: (() -> Unit)? = null,
    onSkipTimetableDate: (Long, String) -> Unit = { _, _ -> },
    onUnskipTimetableDate: (Long, String) -> Unit = { _, _ -> },
    onEditTimetableSingle: (Long, String, String, String, String, Int, Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onEditTimetableFuture: (Long, String, String, String, String, Int, Int, Boolean, Int) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSetTimetableBatchPaused: (Long, Boolean) -> Unit = { _, _ -> },
    onSetTimetableBatchArchived: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteTimetableBatch: (Long) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val today = rememberCurrentLocalDate()
    val calListState = rememberLazyListState()
    var plannerWidgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showPlannerWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var plannerReplacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    val plannerEdition = settings.appEdition
    val plannerWidgetLayout = remember(settings.universalWidgetLayoutsJson, plannerEdition) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, plannerEdition)
    }
    val plannerBoardData = remember(settings, habits, logs, tasks, blocks, focusSessions, trackers, trackerLogs, journalEntries) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = habits.filter { !it.isArchived },
            allHabits = habits,
            allLogs = logs,
            allTasks = tasks,
            allBlocks = blocks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries
        )
    }
    val calendarController = rememberUniversalCalendarController(
        initialSelectedDate = initialDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today,
        initialExpanded = false
    )
    LaunchedEffect(initialDateIso) {
        val parsed = initialDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed != null) {
            calendarController.selectDate(parsed)
            onConsumeInitialDate()
        }
    }
    val currentMonth = calendarController.visibleMonth
    val selectedDate = calendarController.selectedDate

    var numericHabitEdit by remember { mutableStateOf<HabitEntity?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var trackerEdit by remember { mutableStateOf<PersonalTrackerEntity?>(null) }
    var showFutureActionsSheet by remember { mutableStateOf(false) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var taskEditorDefaultStartMin by remember { mutableStateOf<Int?>(null) }
    var editingTimetableOccurrence by remember { mutableStateOf<ResolvedTimetableOccurrence?>(null) }
    var showManageTimetablesDialog by remember { mutableStateOf(false) }

    val dayTimetableOccurrences = remember(selectedDate, timetableBatches, timetableEntries, timetableOverrides) {
        TimetableScheduleResolver.occurrencesForDate(
            date = selectedDate,
            batches = timetableBatches,
            entries = timetableEntries,
            overrides = timetableOverrides,
            includeSkipped = true
        )
    }

    var preparedData by remember { mutableStateOf<CalendarPreparedData?>(null) }

    // Heavy grouping, schedule evaluation, and execution score math run strictly off the main thread
    LaunchedEffect(
        currentMonth,
        selectedDate,
        habits,
        logs,
        tasks,
        blocks,
        journalEntries,
        trackers,
        trackerLogs,
        focusSessions,
        scoreWeights
    ) {
        val result = withContext(Dispatchers.Default) {
            prepareCalendarData(
                month = currentMonth,
                selectedDate = selectedDate,
                today = today,
                habits = habits,
                logs = logs,
                tasks = tasks,
                blocks = blocks,
                journalEntries = journalEntries,
                trackers = trackers,
                trackerLogs = trackerLogs,
                focusSessions = focusSessions,
                scoreWeights = scoreWeights
            )
        }
        preparedData = result
    }

    val selIso = selectedDate.toString()
    val isFutureDate = selectedDate.isAfter(today)
    val canCompleteSelectedDate = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    val monthCells = if (preparedData?.month == currentMonth) preparedData?.cellsByDay else null
    val selectedDay = if (preparedData?.selectedDay?.selectedDate == selectedDate) preparedData?.selectedDay else null

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        val plannerJournalStyle = remember(colors, settings.liteMode) {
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
        ExecutingTopBar(
            title = "Calendar",
            subtitle = DateLabels.monthYear(currentMonth.month, currentMonth.year),
            onBack = onBack,
            actions = {
                if (phase4Actions != null) {
                    TextButton(onClick = {
                        haptics.buttonPress()
                        phase4Actions.openDayClosing()
                    }) {
                        Text(stringResource(R.string.ui_close_day), color = colors.accent, style = MaterialTheme.typography.labelMedium)
                    }
                }
                UniversalJournalPillChip(
                    style = plannerJournalStyle,
                    onClick = onOpenJournal,
                    modifier = Modifier.padding(end = 6.dp)
                )
                if (selectedDate != today || currentMonth != YearMonth.from(today)) {
                    IconButton(
                        onClick = {
                            haptics.calendarSelect()
                            calendarController.jumpToToday(today)
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.Today, contentDescription = stringResource(R.string.a11y_jump_to_today), tint = colors.accent)
                    }
                }
            }
        )

        val logsByHabitDate = remember(logs) { logs.associateBy { it.habitId to it.dateIso } }
        val activeHabits = remember(habits) { habits.filter { !it.isArchived } }
        val basicCalendarStyle = defaultBasicCalendarStyle().copy(
            cellAspectSquare = false,
            cellHeight = 42.dp
        )

        LazyColumn(
            state = calListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = `in`.evorez.executing.ui.components.LocalExecutingBottomClearance.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "classic_planner_top_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = plannerEdition,
                    layout = plannerWidgetLayout,
                    data = plannerBoardData,
                    editMode = plannerWidgetEditMode,
                    sectionTitle = "PLANNER WIDGETS",
                    lazyListState = calListState,
                    placement = UniversalWidgetPlacement.PLANNER_TOP,
                    showHeaderWhenEmpty = false,
                    onEnterEditMode = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                            plannerWidgetEditMode = true
                        }
                    },
                    onExitEditMode = { plannerWidgetEditMode = false },
                    onOpenGalleryForPlacement = {
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                            plannerReplacingWidgetId = null
                            showPlannerWidgetGallery = true
                        }
                    },
                    onReplaceWidget = { id, _ ->
                        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                            plannerReplacingWidgetId = id
                            showPlannerWidgetGallery = true
                        }
                    },
                    onUpdateLayout = { next ->
                        onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, plannerEdition, next) }
                    },
                    onToggleHabitToday = { h -> onToggleHabitOnDate(h, today.toString()) },
                    onToggleTask = onToggleTask,
                    onOpenHabitDetail = onOpenHabitDetail
                )
            }

            // Compact weekly strip by default; expands smoothly into the full monthly calendar
            item(key = "universal_calendar") {
                UniversalExpandableCalendar(
                    controller = calendarController,
                    style = basicCalendarStyle,
                    today = today,
                    visualCacheKey = Triple(activeHabits, logsByHabitDate, monthCells),
                    onDateLongClick = { showFutureActionsSheet = true },
                    dayVisualFor = { date ->
                        val cell = if (YearMonth.from(date) == currentMonth) monthCells?.get(date.dayOfMonth) else null
                        if (cell != null) {
                            val status = when {
                                cell.scheduledCount > 0 && cell.doneCount == cell.scheduledCount -> CalendarCompletionStatus.ALL_DONE
                                cell.doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                                cell.missedCount > 0 && date.isBefore(today) -> CalendarCompletionStatus.MISSED
                                cell.hasTasksOrBlocks || cell.hasExtraRecords -> CalendarCompletionStatus.PLANNED
                                else -> CalendarCompletionStatus.NONE
                            }
                            CalendarDayCellVisual(
                                status = status,
                                hasPrimaryDot = cell.doneCount > 0,
                                hasSecondaryDot = cell.hasTasksOrBlocks,
                                hasTertiaryDot = cell.hasExtraRecords
                            )
                        } else {
                            val iso = date.toString()
                            val dayLogMap = logs.filter { it.dateIso == iso }.associateBy { it.habitId }
                            val scheduled = HabitScheduleEngine.habitsForDate(habits, dayLogMap, date)
                            val done = scheduled.count {
                                HabitScheduleEngine.resolveDayState(it, date, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                            }
                            val missed = scheduled.count {
                                HabitScheduleEngine.resolveDayState(it, date, dayLogMap[it.id], today) == HabitDayState.MISSED
                            }
                            val status = when {
                                scheduled.isNotEmpty() && done == scheduled.size -> CalendarCompletionStatus.ALL_DONE
                                done > 0 -> CalendarCompletionStatus.PARTIAL
                                missed > 0 && date.isBefore(today) -> CalendarCompletionStatus.MISSED
                                else -> CalendarCompletionStatus.NONE
                            }
                            CalendarDayCellVisual(
                                status = status,
                                hasPrimaryDot = done > 0
                            )
                        }
                    }
                )
            }

            // Legend
            item(key = "legend") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(colors.success, "All Done")
                    LegendDot(colors.accent, "Activity")
                    LegendDot(colors.warning, "Planned")
                    LegendDot(colors.danger, "Missed")
                }
            }

            // 1. Daily Overview Header Card
            item(key = "day_overview") {
                val shape = RoundedCornerShape(ExecutingRadii.md)
                val statusLabel = when {
                    selectedDate == today -> "TODAY"
                    isFutureDate -> "UPCOMING"
                    else -> "HISTORY"
                }
                val selHabitsSize = selectedDay?.selHabits?.size ?: 0
                val selDone = selectedDay?.selDone ?: 0
                val selPartial = selectedDay?.selPartial ?: 0
                val selSkipped = selectedDay?.selSkipped ?: 0
                val selEffectiveScheduled = (selHabitsSize - selSkipped).coerceAtLeast(0)
                val selMissed = selectedDay?.selMissed ?: 0
                val selPending = selectedDay?.selPending ?: 0
                val selRate = selectedDay?.selRate ?: 0
                val scoreBreakdown = selectedDay?.scoreBreakdown
                val selFocus = selectedDay?.selFocus.orEmpty()
                val selTrackerLogsSize = selectedDay?.selTrackerLogsById?.size ?: 0
                val selJournalsSize = selectedDay?.selJournals?.size ?: 0
                val selPlanCount = (selectedDay?.selTasks?.size ?: 0) + (selectedDay?.selBlocks?.size ?: 0)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = colors.surface,
                    border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.accentSoft)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${selectedDate.format(DateTimeFormatter.ofPattern("EEEE")).uppercase()} · $statusLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .background(colors.accent)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                val badgeText = when {
                                    selectedDay == null -> "Loading…"
                                    isFutureDate -> "$selHabitsSize scheduled"
                                    selEffectiveScheduled == 0 && scoreBreakdown?.totalScore == null -> "No data"
                                    selEffectiveScheduled == 0 -> "Score ${scoreBreakdown?.totalScore}"
                                    else -> {
                                        val scoreTxt = scoreBreakdown?.totalScore?.let { " · Score $it" } ?: ""
                                        "$selRate% · $selDone/$selEffectiveScheduled$scoreTxt"
                                    }
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.onAccent
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OverviewPill("Completed", if (selectedDay == null) "—" else "$selDone", colors.success)
                            OverviewPill(
                                label = if (isFutureDate) "Scheduled" else "Pending",
                                value = if (selectedDay == null) "—" else "${if (isFutureDate) selHabitsSize else selPending + selPartial}",
                                color = colors.textPrimary
                            )
                            OverviewPill("Skipped", if (selectedDay == null) "—" else "$selSkipped", colors.skipped)
                            OverviewPill("Missed", if (selectedDay == null) "—" else "$selMissed", if (isFutureDate) colors.textTertiary else colors.danger)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceElevated)
                                .border(ExecutingBorders.hairline, colors.borderSubtle)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val focusMinutes = ExecutionStatsCalculator.summarizeFocus(selFocus).totalMinutes
                            Text(
                                text = "Focus ${focusMinutes}m · Trackers $selTrackerLogsSize · Notes $selJournalsSize",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                            Text(
                                text = "Scheduled $selPlanCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.accent
                            )
                        }
                        if (isFutureDate) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFutureActionsSheet = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.ui_add_task_or_schedule_for_this_date),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent
                                )
                                Text(stringResource(R.string.ui_add_2), style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                        }
                    }
                }
            }

            // 2. Tasks / Habits Section (collapsible card, right-side check circle, tap->detail, long-press->edit)
            item(key = "day_tasks") {
                val selHabitItems = selectedDay?.selHabits.orEmpty()
                var tasksExpanded by rememberSaveable { mutableStateOf(true) }
                ExecutingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                tasksExpanded = !tasksExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TASKS & HABITS (${selHabitItems.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Icon(
                            imageVector = if (tasksExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (tasksExpanded) "Collapse" else "Expand",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = tasksExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            if (selectedDay == null) {
                                Text(stringResource(R.string.ui_loading_scheduled_tasks),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary
                                )
                            } else if (selHabitItems.isEmpty()) {
                                Text(stringResource(R.string.ui_no_tasks_scheduled_for_this_date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                ) {
                                    selHabitItems.forEachIndexed { idx, item ->
                                        val h = item.habit
                                        val log = item.log
                                        val displayState = item.displayState
                                        val stateLabel = when (displayState) {
                                            HabitDayState.COMPLETED -> "Completed"
                                            HabitDayState.PARTIALLY_COMPLETED -> "Partial"
                                            HabitDayState.INTENTIONALLY_SKIPPED -> "Skipped"
                                            HabitDayState.MISSED -> "Missed"
                                            HabitDayState.PENDING -> if (isFutureDate) "Scheduled" else "Pending"
                                            HabitDayState.NOT_SCHEDULED -> "Off day"
                                        }
                                        val stateColor = when (displayState) {
                                            HabitDayState.COMPLETED -> colors.success
                                            HabitDayState.PARTIALLY_COMPLETED -> colors.accent
                                            HabitDayState.INTENTIONALLY_SKIPPED -> colors.skipped
                                            HabitDayState.MISSED -> colors.danger
                                            else -> colors.textTertiary
                                        }

                                        ExecutingSwipeActionRow(
                                            enabled = canCompleteSelectedDate,
                                            isCompleted = displayState == HabitDayState.COMPLETED,
                                            isSkipped = displayState == HabitDayState.INTENTIONALLY_SKIPPED,
                                            shape = RoundedCornerShape(10.dp),
                                            liteMode = settings.liteMode,
                                            reduceMotion = ExecutingTheme.reduceMotion,
                                            onSwipeComplete = {
                                                if (phase4Actions != null) {
                                                    phase4Actions.swipeCompleteHabit(h, selIso)
                                                } else {
                                                    onSetHabitState(h, selIso, HabitDayState.COMPLETED)
                                                }
                                            },
                                            onSwipeSkip = {
                                                if (phase4Actions != null) {
                                                    phase4Actions.swipeSkipHabit(h, selIso)
                                                } else {
                                                    onSetHabitState(h, selIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                                }
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(colors.surfaceRecessed)
                                                    .combinedClickable(
                                                        onClick = { onOpenHabitDetail(h.id) },
                                                        onLongClick = {
                                                            haptics.buttonPress()
                                                            editingHabit = h
                                                        }
                                                    )
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                `in`.evorez.executing.ui.components.TaskIconTile(
                                                    iconKey = h.iconKey,
                                                    category = h.category,
                                                    emoji = h.emoji,
                                                    colorKey = h.colorKey,
                                                    customColorHex = h.customColorHex,
                                                    size = 28.dp
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = h.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            textDecoration = if (displayState == HabitDayState.COMPLETED) TextDecoration.LineThrough else null
                                                        ),
                                                        color = if (displayState == HabitDayState.COMPLETED) colors.textSecondary else colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val subText = if (h.type == HabitType.NUMERICAL || h.type == HabitType.DURATION) {
                                                        val effTarget = HabitScheduleEngine.effectiveTargetValue(h).toInt()
                                                        val recorded = log?.recordedValue
                                                        val unitTxt = h.unit.ifBlank { if (h.type == HabitType.DURATION) "min" else "" }
                                                        val p = if (recorded != null) "${recorded.toInt()}/$effTarget $unitTxt".trim()
                                                        else "Target $effTarget $unitTxt".trim()
                                                        "$p · $stateLabel"
                                                    } else stateLabel
                                                    Text(subText, style = MaterialTheme.typography.labelSmall, color = stateColor)
                                                }
                                                if (canCompleteSelectedDate && (h.type == HabitType.NUMERICAL || h.type == HabitType.DURATION)) {
                                                    Text(stringResource(R.string.ui_log),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.accent,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                haptics.buttonPress()
                                                                if (phase4Actions != null) {
                                                                    phase4Actions.openQuickLogForHabit(h, selIso)
                                                                } else {
                                                                    numericHabitEdit = h
                                                                }
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                if (canCompleteSelectedDate && displayState != HabitDayState.INTENTIONALLY_SKIPPED && displayState != HabitDayState.COMPLETED) {
                                                    Text(stringResource(R.string.ui_skip),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textTertiary,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                haptics.buttonPress()
                                                                if (phase4Actions != null) {
                                                                    phase4Actions.swipeSkipHabit(h, selIso)
                                                                } else {
                                                                    onSetHabitState(h, selIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                                                }
                                                            }
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                if (canCompleteSelectedDate) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(if (displayState == HabitDayState.COMPLETED) colors.success else colors.surfaceElevated)
                                                            .border(ExecutingBorders.hairline, stateColor, CircleShape)
                                                            .clickable {
                                                                haptics.habitCheck(displayState != HabitDayState.COMPLETED)
                                                                onToggleHabitOnDate(h, selIso)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (displayState == HabitDayState.COMPLETED) {
                                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (idx < selHabitItems.lastIndex) {
                                            ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Daily Plan, Priorities, Scheduled Times & Focus Sessions (collapsible)
            item(key = "day_plan_and_focus") {
                val selTasks = selectedDay?.selTasks.orEmpty()
                val selBlocks = selectedDay?.selBlocks.orEmpty()
                val selFocus = selectedDay?.selFocus.orEmpty()
                val totalPlanItems = selTasks.size + selBlocks.size + selFocus.size
                var planExpanded by rememberSaveable { mutableStateOf(true) }
                val topPriorityResolution = remember(selectedDate, habits, logs, selTasks, settings.skippedTaskKeys, today) {
                    val logsMap = logs.filter { it.dateIso == selIso }.associateBy { it.habitId }
                    TopPriorityEngine.resolveForDate(
                        targetDate = selectedDate,
                        allHabits = habits,
                        logsForTargetDate = logsMap,
                        allTasks = selTasks,
                        skippedTaskKeys = settings.skippedTaskKeys,
                        today = today
                    )
                }
                val top3 = topPriorityResolution.topPriorityTasks
                val top3Ids = top3.map { it.id }.toSet()
                val generalTasks = selTasks.filter { it.id !in top3Ids }
                ExecutingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                planExpanded = !planExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("DAILY PLAN & FOCUS ($totalPlanItems)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Icon(
                            imageVector = if (planExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (planExpanded) "Collapse" else "Expand",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = planExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                    if (selectedDay == null) {
                        Text(stringResource(R.string.ui_loading_daily_plan), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else if (selTasks.isEmpty() && selBlocks.isEmpty() && selFocus.isEmpty()) {
                        Text(
                            text = if (isFutureDate) "No priorities or timed tasks scheduled for this upcoming date yet."
                            else "No priorities, timed tasks, or focus sessions recorded on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (top3.isNotEmpty()) {
                                Text(stringResource(R.string.ui_top_priorities), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                top3.forEach { t ->
                                    val isSkipped = !t.isCompleted &&
                                        "${t.id}|${t.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    ExecutingSwipeActionRow(
                                        enabled = canCompleteSelectedDate,
                                        isCompleted = t.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = settings.liteMode,
                                        reduceMotion = ExecutingTheme.reduceMotion,
                                        onSwipeComplete = {
                                            if (phase4Actions != null) phase4Actions.swipeCompleteTask(t)
                                            else onToggleTask(t)
                                        },
                                        onSwipeSkip = {
                                            phase4Actions?.swipeSkipTask?.invoke(t)
                                        },
                                        onSwipeUnskip = {
                                            phase4Actions?.unskipTask?.invoke(t)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = canCompleteSelectedDate) {
                                                    haptics.habitCheck(!t.isCompleted)
                                                    onToggleTask(t)
                                                }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (canCompleteSelectedDate) {
                                                Text(
                                                    text = when {
                                                        t.isCompleted -> "✓"
                                                        isSkipped -> "⏭"
                                                        else -> "○"
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = when {
                                                        t.isCompleted -> colors.success
                                                        isSkipped -> colors.skipped
                                                        else -> colors.accent
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Text(
                                                text = if (isSkipped) "${t.title} · Skipped" else t.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = if (t.isCompleted || isSkipped) TextDecoration.LineThrough else null
                                                ),
                                                color = if (t.isCompleted || isSkipped) colors.textTertiary else colors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!t.isCompleted && !isSkipped && phase4Actions != null) {
                                                IconButton(
                                                    onClick = {
                                                        haptics.buttonPress()
                                                        phase4Actions.launchFocusForTask(t)
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Timer,
                                                        contentDescription = "Focus on ${t.title}",
                                                        tint = colors.accent,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            if (isSkipped && phase4Actions != null) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.accent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            haptics.buttonPress()
                                                            phase4Actions.unskipTask(t)
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (generalTasks.isNotEmpty()) {
                                Text(stringResource(R.string.ui_planned_tasks), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                generalTasks.forEach { t ->
                                    val isSkipped = !t.isCompleted &&
                                        "${t.id}|${t.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    ExecutingSwipeActionRow(
                                        enabled = canCompleteSelectedDate,
                                        isCompleted = t.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(8.dp),
                                        liteMode = settings.liteMode,
                                        reduceMotion = ExecutingTheme.reduceMotion,
                                        onSwipeComplete = {
                                            if (phase4Actions != null) phase4Actions.swipeCompleteTask(t)
                                            else onToggleTask(t)
                                        },
                                        onSwipeSkip = {
                                            phase4Actions?.swipeSkipTask?.invoke(t)
                                        },
                                        onSwipeUnskip = {
                                            phase4Actions?.unskipTask?.invoke(t)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = canCompleteSelectedDate) {
                                                    haptics.habitCheck(!t.isCompleted)
                                                    onToggleTask(t)
                                                }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (canCompleteSelectedDate) {
                                                Text(
                                                    text = when {
                                                        t.isCompleted -> "✓"
                                                        isSkipped -> "⏭"
                                                        else -> "○"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = when {
                                                        t.isCompleted -> colors.success
                                                        isSkipped -> colors.skipped
                                                        else -> colors.textTertiary
                                                    }
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Text(
                                                text = if (isSkipped) "${t.title} · Skipped" else t.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    textDecoration = if (t.isCompleted || isSkipped) TextDecoration.LineThrough else null
                                                ),
                                                color = if (t.isCompleted || isSkipped) colors.textTertiary else colors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSkipped && phase4Actions != null) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.accent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            haptics.buttonPress()
                                                            phase4Actions.unskipTask(t)
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (selBlocks.isNotEmpty()) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 2.dp))
                                Text(stringResource(R.string.ui_scheduled_times), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                selBlocks.forEach { b ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "▣ ${formatTimeRange12Hour(b.startMinutes, b.endMinutes)} · ${b.title}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (b.isCompleted) colors.textTertiary else colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!b.isCompleted && phase4Actions != null) {
                                            IconButton(
                                                onClick = {
                                                    haptics.buttonPress()
                                                    phase4Actions.launchFocusForPlannerBlock(b)
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = "Focus on ${b.title}",
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (selFocus.isNotEmpty()) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 2.dp))
                                Text(stringResource(R.string.ui_focus_sessions), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                selFocus.forEach { f ->
                                    val mins = (f.elapsedSeconds / 60).coerceAtLeast(1)
                                    Text(
                                        text = "● ${f.label.ifBlank { f.mode.name }} · ${mins} min${if (f.completed) " (Completed)" else ""}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (f.completed) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                        }
                    }
                }
            }

            // 3b. Student Timetable (Isolated from Habit Stats / Execution Score / Ranks / Top 3)
            if (timetableBatches.isNotEmpty() || onOpenTimetableImport != null) {
                item(key = "day_timetable") {
                    ExecutingCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CLASS TIMETABLE (${dayTimetableOccurrences.count { !it.isSkippedForDate }})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (timetableBatches.isNotEmpty()) {
                                        Text(stringResource(R.string.a11y_manage),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textSecondary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showManageTimetablesDialog = true }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (onOpenTimetableImport != null) {
                                        Text(stringResource(R.string.ui_manage),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onOpenTimetableImport() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (dayTimetableOccurrences.isEmpty()) {
                                Text(
                                    text = if (timetableBatches.isEmpty()) {
                                        "Add a class timetable manually without affecting habit scores or streaks."
                                    } else {
                                        "No classes scheduled on this day."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            } else {
                                dayTimetableOccurrences.forEach { occ ->
                                    val barColor = `in`.evorez.executing.domain.engine.TimetableSubjectPalette
                                        .resolveArgb(occ.colorKey)?.let(::Color) ?: colors.accent
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceRecessed)
                                            .clickable { editingTimetableOccurrence = occ }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (occ.isSkippedForDate) colors.textTertiary else barColor)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = buildString {
                                                    append(occ.subject)
                                                    if (occ.slotKind.isBreakOrLunch) append(" · ${occ.slotKind.label}")
                                                    if (occ.isSkippedForDate) append(" · Skipped")
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    textDecoration = if (occ.isSkippedForDate) TextDecoration.LineThrough else null
                                                ),
                                                color = if (occ.isSkippedForDate) colors.textTertiary else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildString {
                                                append(formatTimeRange12Hour(occ.startMinutes, occ.endMinutes))
                                                if (occ.room.isNotBlank()) append(" · ${occ.room}")
                                                if (occ.instructor.isNotBlank()) append(" · ${occ.instructor}")
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = colors.textSecondary
                                            )
                                        }
                                        if (occ.isSkippedForDate) {
                                            Text(stringResource(R.string.ui_restore),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.accent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onUnskipTimetableDate(occ.entryId, selIso) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        } else {
                                            Text(stringResource(R.string.ui_skip),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textTertiary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSkipTimetableDate(occ.entryId, selIso) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Personal Trackers (collapsible)
            item(key = "day_trackers") {
                val enabledTrackers = selectedDay?.enabledTrackers.orEmpty()
                val selTrackerLogs = selectedDay?.selTrackerLogsById.orEmpty()
                var trackersExpanded by rememberSaveable { mutableStateOf(false) }
                ExecutingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                trackersExpanded = !trackersExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERSONAL TRACKERS (${selTrackerLogs.size}/${enabledTrackers.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Icon(
                            imageVector = if (trackersExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                            contentDescription = if (trackersExpanded) "Collapse" else "Expand",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = trackersExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                    if (selectedDay == null) {
                        Text(stringResource(R.string.ui_loading_trackers), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else if (enabledTrackers.isEmpty()) {
                        Text(stringResource(R.string.ui_no_trackers_enabled), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            enabledTrackers.forEach { tracker ->
                                val log = selTrackerLogs[tracker.id]
                                val valueText = if (log == null) {
                                    "Not recorded"
                                } else if (tracker.key == "mood") {
                                    MoodEmojis.emojiFor(kotlin.math.round(log.value).toInt())
                                } else {
                                    val numTxt = if (log.value % 1.0 == 0.0) log.value.toInt().toString()
                                    else String.format(java.util.Locale.US, "%.1f", log.value)
                                    if (tracker.unit.isNotBlank()) "$numTxt ${tracker.unit}" else numTxt
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tracker.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = if (log != null) colors.accent else colors.textTertiary
                                        )
                                    }
                                    if (!isFutureDate) {
                                        IconButton(
                                            onClick = {
                                                haptics.buttonPress()
                                                if (phase4Actions != null) {
                                                    phase4Actions.openQuickLogForTracker(tracker, selIso)
                                                } else {
                                                    trackerEdit = tracker
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_tracker_record), tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        if (log != null) {
                                            IconButton(
                                                onClick = {
                                                    haptics.destructiveAction()
                                                    onDeleteTrackerLog(tracker.id, selIso)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_clear_tracker_record), tint = colors.danger, modifier = Modifier.size(16.dp))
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

            // 5. Journal & Daily Debrief (collapsible, respecting App Lock privacy)
            item(key = "day_journal") {
                val selJournals = selectedDay?.selJournals.orEmpty()
                var journalExpanded by rememberSaveable(selIso) { mutableStateOf(true) }
                ExecutingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                journalExpanded = !journalExpanded
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("JOURNAL & DEBRIEF (${selJournals.size})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_open_journal),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable {
                                        haptics.buttonPress()
                                        onOpenJournal()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Icon(
                                imageVector = if (journalExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (journalExpanded) "Collapse" else "Expand",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    AnimatedVisibility(visible = journalExpanded) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                    if (selectedDay == null) {
                        Text(stringResource(R.string.ui_loading_journal_entries), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    } else if (selJournals.isEmpty()) {
                        Text(stringResource(R.string.ui_no_journal_or_debrief_entries_recorded_on_this_date), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else if (appLockEnabled || !settings.showJournalPreviews) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (appLockEnabled) {
                                    "${selJournals.size} private reflection${if (selJournals.size == 1) "" else "s"} recorded (protected by App Lock)."
                                } else {
                                    "${selJournals.size} journal ${if (selJournals.size == 1) "entry" else "entries"} recorded. Open Journal to view."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = (if (entry.isDailyDebrief) "Daily Debrief" else entry.title.ifBlank { entry.style.displayName }),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        maxLines = 4,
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
    }

    numericHabitEdit?.let { habit ->
        if (phase4Actions != null) {
            LaunchedEffect(habit.id, selIso) {
                phase4Actions.openQuickLogForHabit(habit, selIso)
                numericHabitEdit = null
            }
        } else {
            val logsForHabit = selectedDay?.selHabits?.firstOrNull { it.habit.id == habit.id }?.log?.let { listOf(it) }.orEmpty()
            QuickLogBottomSheet(
                target = QuickLogTarget.HabitTarget(
                    habit = habit,
                    logs = logsForHabit,
                    linkedTracker = null
                ),
                initialDateIso = selIso,
                waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
                onDismiss = { numericHabitEdit = null },
                onSaveHabitValue = { h, dIso, v, _ ->
                    haptics.saveSuccess()
                    onLogHabitValue(h, dIso, v)
                },
                onSaveTrackerValue = { _, _, _, _ -> }
            )
        }
    }

    trackerEdit?.let { tracker ->
        val cur = selectedDay?.selTrackerLogsById?.get(tracker.id)?.value
        var draft by remember(tracker.id, selIso) { mutableStateOf(cur?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { trackerEdit = null },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("${tracker.name} (${selectedDate.format(DateTimeFormatter.ofPattern("d MMM"))})", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Value${if (tracker.unit.isNotBlank()) " (${tracker.unit})" else ""}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = draft.trim().toDoubleOrNull()
                        if (parsed != null) {
                            haptics.saveSuccess()
                            onLogTrackerValue(tracker.id, selIso, parsed.coerceIn(tracker.minScale, tracker.maxScale))
                            trackerEdit = null
                        }
                    },
                    enabled = draft.trim().toDoubleOrNull() != null,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text(stringResource(R.string.ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { trackerEdit = null }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }

    if (showFutureActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFutureActionsSheet = false },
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
                    text = formatFriendlyDateWithDay(selectedDate, today),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Plan ahead for ${formatFriendlyDate(selectedDate, today)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                ExecutingCard(
                    onClick = {
                        showFutureActionsSheet = false
                        taskEditorDefaultStartMin = null
                        showTaskEditor = true
                    },
                    accentBorder = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_add_task_2), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(stringResource(R.string.ui_includes_time_reminder_alarm_options), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                    }
                }
                ExecutingCard(
                    onClick = {
                        showFutureActionsSheet = false
                        onOpenJournal()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.EditNote, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_open_journal), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(stringResource(R.string.ui_capture_notes_or_intentions), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Text("→", color = colors.accent, style = MaterialTheme.typography.titleMedium)
                    }
                }
                TextButton(
                    onClick = { showFutureActionsSheet = false },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.ui_view_day_summary), color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showTaskEditor || editingHabit != null) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            defaultDateIso = selectedDate.toString(),
            defaultScheduleType = ScheduleType.ONCE,
            defaultStartMinutes = taskEditorDefaultStartMin,
            defaultTopThree = false,
            onDismiss = {
                showTaskEditor = false
                editingHabit = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveTask(saved)
                showTaskEditor = false
                editingHabit = null
            }
        )
    }

    if (showPlannerWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.CLASSIC,
            currentLayout = plannerWidgetLayout,
            data = plannerBoardData,
            initialPlacement = UniversalWidgetPlacement.PLANNER_TOP,
            replacingWidgetId = plannerReplacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(plannerWidgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                showPlannerWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(plannerWidgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings?.invoke { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.CLASSIC, next) }
                plannerReplacingWidgetId = null
                showPlannerWidgetGallery = false
            },
            onDismiss = {
                plannerReplacingWidgetId = null
                showPlannerWidgetGallery = false
            }
        )
    }

    editingTimetableOccurrence?.let { occ ->
        TimetableOccurrenceEditDialog(
            occurrence = occ,
            onDismiss = { editingTimetableOccurrence = null },
            onSkipDate = {
                onSkipTimetableDate(occ.entryId, occ.dateIso)
                editingTimetableOccurrence = null
            },
            onSaveSingle = { subj, rm, inst, st, en ->
                onEditTimetableSingle(occ.entryId, occ.dateIso, subj, rm, inst, st, en)
                editingTimetableOccurrence = null
            },
            onSaveFuture = { subj, rm, inst, st, en ->
                onEditTimetableFuture(occ.entryId, occ.dateIso, subj, rm, inst, st, en, true, 10)
                editingTimetableOccurrence = null
            }
        )
    }

    if (showManageTimetablesDialog) {
        AlertDialog(
            onDismissRequest = { showManageTimetablesDialog = false },
            containerColor = colors.surface,
            title = { Text(stringResource(R.string.ui_manage_timetables), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (timetableBatches.isEmpty()) {
                        Text(stringResource(R.string.ui_no_timetables_created_yet), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        timetableBatches.forEach { batch ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceRecessed)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = batch.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                    Text(
                                    text = buildString {
                                        append("From ${batch.startDateIso}")
                                        if (batch.endDateIso != null) append(" to ${batch.endDateIso}")
                                        if (batch.isPaused) append(" · Paused")
                                        if (batch.isArchived) append(" · Archived")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onSetTimetableBatchPaused(batch.id, !batch.isPaused) }) {
                                        Text(if (batch.isPaused) "Resume" else "Pause", color = colors.accent)
                                    }
                                    TextButton(onClick = { onSetTimetableBatchArchived(batch.id, !batch.isArchived) }) {
                                        Text(if (batch.isArchived) "Unarchive" else "Archive", color = colors.textSecondary)
                                    }
                                    TextButton(onClick = { onDeleteTimetableBatch(batch.id) }) {
                                        Text(stringResource(R.string.a11y_delete), color = colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageTimetablesDialog = false }) {
                    Text(stringResource(R.string.a11y_done), color = colors.accent)
                }
            }
        )
    }
}

@Composable
private fun TimetableOccurrenceEditDialog(
    occurrence: ResolvedTimetableOccurrence,
    onDismiss: () -> Unit,
    onSkipDate: () -> Unit,
    onSaveSingle: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit,
    onSaveFuture: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit
) {
    val colors = ExecutingTheme.colors
    var subject by remember(occurrence) { mutableStateOf(occurrence.subject) }
    var room by remember(occurrence) { mutableStateOf(occurrence.room) }
    var instructor by remember(occurrence) { mutableStateOf(occurrence.instructor) }
    var startMin by remember(occurrence) { mutableStateOf(occurrence.startMinutes) }
    var endMin by remember(occurrence) { mutableStateOf(occurrence.endMinutes) }
    var applyFuture by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Edit Class (${occurrence.dateIso})", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(stringResource(R.string.ui_subject)) },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it.take(40) },
                        label = { Text(stringResource(R.string.ui_room)) },
                        singleLine = true,
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = instructor,
                        onValueChange = { instructor = it.take(60) },
                        label = { Text(stringResource(R.string.ui_instructor)) },
                        singleLine = true,
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { startMin = (startMin - 15).coerceAtLeast(0) }) {
                        Text("-15m (${formatTime12Hour(startMin)})", color = colors.accent)
                    }
                    TextButton(onClick = { endMin = (endMin + 15).coerceAtMost(1440) }) {
                        Text("+15m (${formatTime12Hour(endMin)})", color = colors.accent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (!applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (!applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = false }
                    ) {
                        Text(stringResource(R.string.ui_this_date_only),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = true }
                    ) {
                        Text(stringResource(R.string.ui_this_future),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanSubj = subject.trim().ifBlank { occurrence.subject }
                    if (applyFuture) onSaveFuture(cleanSubj, room, instructor, startMin, endMin)
                    else onSaveSingle(cleanSubj, room, instructor, startMin, endMin)
                },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) { Text(stringResource(R.string.ui_save)) }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onSkipDate) {
                    Text(stringResource(R.string.ui_skip_date), color = colors.danger)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        }
    )
}

@Composable
private fun OverviewPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textTertiary)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textSecondary)
    }
}

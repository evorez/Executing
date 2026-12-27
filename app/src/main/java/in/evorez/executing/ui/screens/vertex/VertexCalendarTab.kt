package `in`.evorez.executing.ui.screens.vertex

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.unskipTask
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VertexCalendarTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    allLogs: List<HabitLogEntity> = emptyList(),
    allTasks: List<TaskEntity> = emptyList(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String = LocalDate.now().toString(),
    onSelectDate: (String) -> Unit = {},
    today: LocalDate,
    widgetCtx: VertexWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onToggleTask: (TaskEntity) -> Unit = {},
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val resolved = ExecutingTheme.resolved
    val phase4Actions = LocalPhase4Actions.current
    val haptics = LocalExecutingHaptics.current
    val calListState = rememberLazyListState()
    var showTimelineView by rememberSaveable { mutableStateOf(false) }

    val initialCalDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val calendarController = rememberUniversalCalendarController(initialSelectedDate = initialCalDate, initialExpanded = false)
    val selectedDate = calendarController.selectedDate
    LaunchedEffect(selectedDate) {
        onSelectDate(selectedDate.toString())
    }

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val selectedDayLogs = logsByDate[selectedIso].orEmpty()
    val selectedScheduled = remember(allHabits, selectedDayLogs, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
    }
    val selectedDoneCount = remember(selectedScheduled, selectedDayLogs, selectedDate, today) {
        selectedScheduled.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, selectedDayLogs[it.id], today) == HabitDayState.COMPLETED
        }
    }
    var filter by rememberSaveable { mutableStateOf(VertexTaskFilter.ALL) }
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var completedTasksExpanded by rememberSaveable { mutableStateOf(false) }
    val filteredAllTasks = remember(activeHabits, allHabits, filter, selectedDate, selectedDayLogs) {
        when (filter) {
            VertexTaskFilter.ALL -> activeHabits
            VertexTaskFilter.TODAY -> HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
            VertexTaskFilter.RECURRING -> activeHabits.filter { it.scheduleType != ScheduleType.ONCE }
        }
    }
    val activeLogsForList = selectedDayLogs
    val activeDateIsoForList = selectedIso
    val remainingFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter {
            val st = activeLogsForList[it.id]?.state
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }
    val completedFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter { activeLogsForList[it.id]?.state == HabitDayState.COMPLETED }
    }
    val skippedFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter { activeLogsForList[it.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED }
    }

    val currentOverallStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0
    val longestStreak = statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    val vertexTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.accent,
            onAccent = palette.onAccent,
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.cardSoft,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val timelineLogsByDate = remember(allLogs, logsByDate) {
        if (logsByDate.isNotEmpty()) logsByDate
        else allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val moodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val moodByDate = remember(trackerLogs, moodTrackerId) {
        if (moodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == moodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val vertexTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = calListState,
        timelineStartIndex = 2,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Tasks",
                style = vertexTimelineStyle,
                onSelectTimeline = { showTimelineView = it },
                trailingContent = {
                    UniversalJournalPillChip(style = vertexTimelineStyle, onClick = onOpenJournal)
                }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = vertexTimelineState,
                    style = vertexTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = calListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(14.dp)
        ) {
            item(key = "vertex_cal_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    VertexWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Habits Widgets",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            item(key = "vertex_cal_planner_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    VertexWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.PLANNER_TOP,
                        sectionTitle = "Planner Widgets",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = vertexTimelineState,
                style = vertexTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = timelineLogsByDate,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    val iso = d.toString()
                    val done = timelineLogsByDate[iso]?.get(h.id)?.state == HabitDayState.COMPLETED
                    onCheckHabit(h, iso, done)
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onAddForDate,
                keyPrefix = "vertex_tl",
                moodByDate = moodByDate,
                journalsByDate = journalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {

        // Compact weekly calendar by default; expands smoothly into full monthly heatmap
        item {
            val vertexCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerCornerRadius = 20.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardSoft,
                navButtonIcon = palette.inkPrimary,
                accent = palette.accent,
                onAccent = palette.onAccent,
                selectedBg = palette.accent,
                selectedBorder = palette.inkPrimary,
                selectedText = palette.onAccent,
                todayBorder = palette.accent,
                todayText = palette.accent,
                defaultCellBg = palette.cardSoft,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkPrimary,
                futureMutedText = palette.inkSecondary,
                allDoneBg = palette.accent,
                allDoneText = palette.onAccent,
                partialBg = palette.accent.copy(alpha = 0.42f),
                missedBg = palette.cardSoft,
                plannedBg = palette.accentSoft,
                primaryDotColor = palette.accent,
                secondaryDotColor = palette.flameOrange,
                tertiaryDotColor = palette.inkPrimary,
                cellCornerRadius = 10.dp,
                cellAspectSquare = false,
                cellHeight = 38.dp
            )
            UniversalExpandableCalendar(
                controller = calendarController,
                style = vertexCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logsByDate, journalsByDate),
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { d ->
                    val dIso = d.toString()
                    val dLogs = logsByDate[dIso].orEmpty()
                    val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    val done = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                    }
                    val ratio = if (scheduled.isEmpty()) 0f else done.toFloat() / scheduled.size.toFloat()
                    val status = when {
                        d.isAfter(today) && scheduled.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        scheduled.isNotEmpty() && ratio >= 0.99f -> CalendarCompletionStatus.ALL_DONE
                        ratio > 0f -> CalendarCompletionStatus.PARTIAL
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = scheduled.isNotEmpty(),
                        hasSecondaryDot = journalsByDate.containsKey(dIso)
                    )
                }
            )
        }

        val selJournals = journalsByDate[selectedIso].orEmpty()
        if (selJournals.isNotEmpty()) {
            item(key = "vertex_day_journals") {
                VertexGlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "JOURNAL (${selJournals.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                            Text(stringResource(R.string.ui_open_journal_2),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier.clickable { onOpenJournal() }
                            )
                        }
                        if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (appLockEnabled) {
                                        "${selJournals.size} private reflection(s)"
                                    } else {
                                        "${selJournals.size} journal ${if (selJournals.size == 1) "entry" else "entries"} · Tap Open Journal to view"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            selJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .clickable { onOpenJournal() }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.style.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accent
                                        )
                                        entry.moodLevel?.let { lvl ->
                                            Text(text = MoodEmojis.emojiFor(lvl), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Selected Date Summary Header (no duplicate task list; single unified Finished/Unfinished list below)
        item {
            VertexGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatFriendlyDateWithDay(selectedDate, today),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                selectedScheduled.isEmpty() -> "No tasks or habits scheduled"
                                selectedDate.isAfter(today) -> "${selectedScheduled.size} scheduled"
                                else -> "$selectedDoneCount of ${selectedScheduled.size} completed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedDate != today) {
                            Surface(
                                modifier = Modifier.clickable {
                                    haptics.calendarSelect()
                                    calendarController.jumpToToday(today)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSoft,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.40f))
                            ) {
                                Text(stringResource(R.string.a11y_today),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                onAddForDate(selectedDate)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.a11y_add), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    manageTaskActions = !manageTaskActions
                                },
                            shape = CircleShape,
                            color = if (manageTaskActions) palette.accentSoft else palette.cardSoft,
                            border = BorderStroke(1.dp, if (manageTaskActions) palette.accent else palette.cardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = if (manageTaskActions) "Done managing tasks" else "Manage tasks",
                                    tint = if (manageTaskActions) palette.accent else palette.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Single Unified Tasks Section (Finished / Unfinished with streaks on rows)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VertexTaskFilter.entries.forEach { f ->
                        val selected = f == filter
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    haptics.segmentSwitch()
                                    filter = f
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        val selectedDateTasks = tasksByDate[activeDateIsoForList].orEmpty()
        if (filteredAllTasks.isEmpty() && selectedDateTasks.isEmpty()) {
            item {
                VertexGlassCard {
                    Text(stringResource(R.string.ui_no_tasks_here_tap_add_to_schedule_one),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            if (selectedDateTasks.isNotEmpty()) {
                item(key = "vertex_planned_tasks_$activeDateIsoForList") {
                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList)
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "PLANNED TASKS (${selectedDateTasks.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
                            )
                            selectedDateTasks.forEachIndexed { idx, task ->
                                val isSkipped = !task.isCompleted &&
                                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = canCompleteSel && phase4Actions != null,
                                    isCompleted = task.isCompleted,
                                    isSkipped = isSkipped,
                                    shape = RoundedCornerShape(14.dp),
                                    liteMode = resolved.liteMode,
                                    reduceMotion = ExecutingTheme.reduceMotion,
                                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                    onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.cardBg)
                                            .clickable(enabled = canCompleteSel) {
                                                haptics.habitCheck(!task.isCompleted)
                                                onToggleTask(task)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSkipped && canCompleteSel && phase4Actions != null) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = palette.accentSoft,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable {
                                                        haptics.buttonPress()
                                                        phase4Actions.unskipTask(task)
                                                    }
                                            ) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accent,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (canCompleteSel) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (task.isCompleted) palette.accent else Color.Transparent)
                                                    .border(
                                                        width = 2.dp,
                                                        color = if (task.isCompleted) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        haptics.habitCheck(!task.isCompleted)
                                                        onToggleTask(task)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (task.isCompleted) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = stringResource(R.string.a11y_completed),
                                                        tint = palette.onAccent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (idx < selectedDateTasks.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (remainingFilteredTasks.isNotEmpty()) {
                item {
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingFilteredTasks.forEachIndexed { idx, habit ->
                                val log = activeLogsForList[habit.id]
                                val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                VertexHabitRow(
                                    habit = habit,
                                    log = log,
                                    streak = streak,
                                    isCompleted = false,
                                    onCheck = { onCheckHabit(habit, activeDateIsoForList, false) },
                                    onClick = { onOpenHabitDetail(habit.id) },
                                    onEdit = { onEditHabit(habit) },
                                    onDelete = { onDeleteHabit(habit.id) },
                                    showEditActions = manageTaskActions,
                                    canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                    dateIso = activeDateIsoForList
                                )
                                if (idx < remainingFilteredTasks.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (completedFilteredTasks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    completedTasksExpanded = !completedTasksExpanded
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed (${completedFilteredTasks.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (completedTasksExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = completedTasksExpanded) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    completedFilteredTasks.forEachIndexed { idx, habit ->
                                        val log = activeLogsForList[habit.id]
                                        val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                        VertexHabitRow(
                                            habit = habit,
                                            log = log,
                                            streak = streak,
                                            isCompleted = true,
                                            onCheck = { onCheckHabit(habit, activeDateIsoForList, true) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            onDelete = { onDeleteHabit(habit.id) },
                                            showEditActions = manageTaskActions,
                                            canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                            dateIso = activeDateIsoForList
                                        )
                                        if (idx < completedFilteredTasks.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.55f),
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (skippedFilteredTasks.isNotEmpty()) {
                item {
                    var skippedTasksExpanded by rememberSaveable(activeDateIsoForList) { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    skippedTasksExpanded = !skippedTasksExpanded
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skipped (${skippedFilteredTasks.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (skippedTasksExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = skippedTasksExpanded) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    skippedFilteredTasks.forEachIndexed { idx, habit ->
                                        val log = activeLogsForList[habit.id]
                                        val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                        VertexHabitRow(
                                            habit = habit,
                                            log = log,
                                            streak = streak,
                                            isCompleted = false,
                                            onCheck = { onCheckHabit(habit, activeDateIsoForList, false) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            onDelete = { onDeleteHabit(habit.id) },
                                            showEditActions = manageTaskActions,
                                            canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                            dateIso = activeDateIsoForList
                                        )
                                        if (idx < skippedFilteredTasks.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.55f),
                                                modifier = Modifier.padding(horizontal = 16.dp)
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(R.string.ui_current_streak_2), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(
                            text = "$currentOverallStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.flameOrange
                        )
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(R.string.ui_longest_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(
                            text = "$longestStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }
            }
        }

        item(key = "vertex_bottom_spacer") {
            Spacer(Modifier.height(4.dp))
        }
        }
    }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = formatFriendlyDateWithDay(targetDate, today),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_quick_actions_for_this_date),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    VertexGlassCard(
                        onClick = {
                            haptics.buttonPress()
                            calendarController.selectDate(targetDate)
                            onAddForDate(targetDate)
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent)
                            Text(stringResource(R.string.ui_create_task_habit_for_this_date), color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        VertexGlassCard(
                            onClick = {
                                haptics.buttonPress()
                                calendarController.selectDate(today)
                                longPressedDate = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.inkSecondary)
                                Text(stringResource(R.string.a11y_jump_to_today), color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text(stringResource(R.string.a11y_close), color = palette.accent)
                }
            }
        )
    }
}

/* -------------------------------------------------------------------------- */
/*                           4. INSIGHTS / STATS TAB                          */
/* -------------------------------------------------------------------------- */

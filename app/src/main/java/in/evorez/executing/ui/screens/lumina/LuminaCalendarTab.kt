package `in`.evorez.executing.ui.screens.lumina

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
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
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlin.math.roundToInt
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LuminaCalendarTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: LuminaWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onDeleteHabit: (Long) -> Unit = {},
    onAddHabitForDate: () -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalLuminaColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val calListState = rememberLazyListState()
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val luminaCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    LaunchedEffect(selectedDate) {
        if (luminaCalController.selectedDate != selectedDate) {
            luminaCalController.selectDate(selectedDate)
        }
    }
    val visibleMonth = luminaCalController.visibleMonth
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    val selectedDayLogs = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }
    val selectedDayHabits = remember(allHabits, selectedDayLogs, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
    }

    val rescuedDates = ExecutingTheme.settings
    val currentStreak = remember(activeHabits, logsByHabit, today, rescuedDates) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, rescuedDates).currentStreak } ?: 0
    }
    val bestStreak = remember(activeHabits, logsByHabit, today, rescuedDates) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, rescuedDates).longestStreak } ?: 0
    }
    val monthRate = remember(allHabits, allLogs, visibleMonth, today) {
        ExecutionStatsCalculator.summarizeRange(
            allHabits,
            allLogs,
            visibleMonth.atDay(1),
            visibleMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it },
            today
        ).ratePercent ?: 0
    }
    val totalActiveDays = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.dateIso }.distinct().size
    }

    val milestoneTarget = when {
        bestStreak >= 30 -> 30
        bestStreak >= 14 -> 14
        else -> 7
    }
    val milestoneUnlocked = bestStreak >= milestoneTarget
    val luminaTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.violet,
            onAccent = resolveAccentOnColor(palette.violet),
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.cardBg.copy(alpha = 0.72f),
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val luminaMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val luminaMoodByDate = remember(trackerLogs, luminaMoodTrackerId) {
        if (luminaMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == luminaMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val luminaJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val luminaTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = calListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_tasks),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                UniversalJournalPillChip(style = luminaTimelineStyle, onClick = onOpenJournal)
            }
            Text(stringResource(R.string.ui_build_consistency_and_grow_your_streaks_over_time),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Tasks",
                style = luminaTimelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = luminaTimelineState,
                    style = luminaTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = calListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = LocalLuminaBottomClearance.current),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "lumina_habits_widgets") {
                Column(
                    modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Tasks & Habits",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                    LuminaWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.PLANNER_TOP,
                        sectionTitle = "Planner",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = luminaTimelineState,
                style = luminaTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    haptics.habitCheck(true)
                    onToggleHabit(h, d.toString())
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = { d ->
                    onSelectDate(d.toString())
                    onAddHabitForDate()
                },
                keyPrefix = "lumina_tl",
                moodByDate = luminaMoodByDate,
                journalsByDate = luminaJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {

        // Compact weekly calendar by default; expands smoothly into Lumina Monthly Calendar
        item {
            val luminaCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerCornerRadius = 22.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardBg,
                navButtonIcon = palette.inkPrimary,
                accent = palette.violet,
                onAccent = resolveAccentOnColor(palette.violet),
                selectedBg = palette.violet,
                selectedBorder = palette.violet,
                selectedText = resolveAccentOnColor(palette.violet),
                todayBorder = palette.violet.copy(alpha = 0.65f),
                todayText = palette.violet,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkPrimary,
                futureMutedText = palette.inkSecondary,
                allDoneBg = palette.emerald.copy(alpha = 0.14f),
                allDoneText = palette.inkPrimary,
                partialBg = palette.violet.copy(alpha = 0.12f),
                missedBg = Color.Transparent,
                plannedBg = palette.cardBg.copy(alpha = 0.65f),
                primaryDotColor = palette.emerald,
                secondaryDotColor = palette.violet,
                tertiaryDotColor = palette.inkMuted,
                cellCornerRadius = 12.dp,
                cellAspectSquare = false,
                cellHeight = 40.dp,
                useShortWeekdayLabels = true
            )
            UniversalExpandableCalendar(
                controller = luminaCalController,
                style = luminaCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logsByDate, luminaJournalsByDate),
                onDateSelected = { d -> onSelectDate(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { date ->
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, date)
                    val doneCount = dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        date.isAfter(today) && dSched.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        dSched.isNotEmpty() && doneCount == dSched.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        dSched.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = dSched.isNotEmpty(),
                        hasSecondaryDot = luminaJournalsByDate.containsKey(iso),
                        showCheckmarkOnAllDone = true
                    )
                }
            )
        }

        val selJournals = luminaJournalsByDate[selectedDateIso].orEmpty()
        if (selJournals.isNotEmpty()) {
            item(key = "lumina_cal_journals") {
                LuminaGlassCard(cornerRadius = 18.dp) {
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
                                text = "Journal (${selJournals.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_open),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.violet,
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
                                        "${selJournals.size} journal ${if (selJournals.size == 1) "entry" else "entries"} · Tap Open to read"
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
                                        .clip(RoundedCornerShape(12.dp))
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
                                            color = palette.violet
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

        // Selected Date Tasks (flat pending list + single collapsed completed expansion, no nested expandables)
        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = if (manageTaskActions) palette.violetSoft else palette.cardSoft,
                                border = BorderStroke(1.dp, if (manageTaskActions) palette.violet else palette.cardBorder),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        manageTaskActions = !manageTaskActions
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (manageTaskActions) Icons.Outlined.Check else Icons.Outlined.Settings,
                                        contentDescription = if (manageTaskActions) "Done managing tasks" else "Manage tasks",
                                        tint = if (manageTaskActions) palette.violet else palette.inkSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violetSoft,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onAddHabitForDate()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.ui_add_habit), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.violet)
                                }
                            }
                        }
                    }

                    val selectedDayTasks = tasksByDate[selectedDateIso].orEmpty()
                    if (selectedDayHabits.isEmpty() && selectedDayTasks.isEmpty()) {
                        Text(stringResource(R.string.ui_no_habits_or_tasks_scheduled_on_this_date),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    } else {
                            val luminaPhase4 = LocalPhase4Actions.current
                            val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                            val remainingDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            val completedDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            val skippedDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingDayHabits.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.cardSoft.copy(alpha = 0.55f))
                                    ) {
                                        remainingDayHabits.forEachIndexed { idx, habit ->
                                            val hStreak = remember(habit, logsByHabit, today, rescuedDates) {
                                                StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today, rescuedDates).currentStreak
                                            }
                                            val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                            LuminaTodayHabitRow(
                                                habit = habit,
                                                log = selectedDayLogs[habit.id],
                                                isDone = false,
                                                dateIso = selectedDateIso,
                                                streakDays = hStreak,
                                                canComplete = canCompleteSel,
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onLongClick = {
                                                    haptics.buttonPress()
                                                    longPressedHabit = habit
                                                },
                                                onCheck = {
                                                    if (!canCompleteSel) return@LuminaTodayHabitRow
                                                    haptics.habitCheck(true)
                                                    onToggleHabit(habit, selectedDateIso)
                                                },
                                                trailingExtra = if (manageTaskActions) {
                                                    {
                                                        IconButton(
                                                            onClick = {
                                                                haptics.buttonPress()
                                                                onEditHabit(habit)
                                                            },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_task), tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                haptics.buttonPress()
                                                                onDeleteHabit(habit.id)
                                                            },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_task), tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                        }
                                                    }
                                                } else null
                                            )
                                            if (idx < remainingDayHabits.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.divider,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (completedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedDayHabits.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.55f))
                                        ) {
                                            completedDayHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, logsByHabit, today, rescuedDates) {
                                                    StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today, rescuedDates).currentStreak
                                                }
                                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                                LuminaTodayHabitRow(
                                                    habit = habit,
                                                    log = selectedDayLogs[habit.id],
                                                    isDone = true,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaTodayHabitRow
                                                        haptics.habitCheck(false)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    },
                                                    trailingExtra = if (manageTaskActions) {
                                                        {
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onEditHabit(habit)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_task), tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onDeleteHabit(habit.id)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_task), tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    } else null
                                                )
                                                if (idx < completedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedDayTasks.isNotEmpty()) {
                                    Text(
                                        text = "Tasks (${selectedDayTasks.size})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.cardSoft.copy(alpha = 0.55f)),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        selectedDayTasks.forEachIndexed { idx, task ->
                                            val isSkipped = !task.isCompleted &&
                                                "${task.id}|${task.dateIso}" in (luminaPhase4?.skippedTaskKeys.orEmpty())
                                            `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                                enabled = canCompleteSel && luminaPhase4 != null,
                                                isCompleted = task.isCompleted,
                                                isSkipped = isSkipped,
                                                shape = RoundedCornerShape(14.dp),
                                                liteMode = resolved.liteMode,
                                                reduceMotion = ExecutingTheme.reduceMotion,
                                                onSwipeComplete = { luminaPhase4?.swipeCompleteTask?.invoke(task) },
                                                onSwipeSkip = { luminaPhase4?.swipeSkipTask?.invoke(task) },
                                                onSwipeUnskip = { luminaPhase4?.unskipTask?.invoke(task) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(palette.cardSoft.copy(alpha = 0.92f))
                                                        .clickable(enabled = canCompleteSel) {
                                                            haptics.habitCheck(!task.isCompleted)
                                                            onToggleTask(task)
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                                        ),
                                                        color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isSkipped && canCompleteSel && luminaPhase4 != null) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = palette.violetSoft,
                                                            modifier = Modifier.clickable {
                                                                haptics.buttonPress()
                                                                luminaPhase4.unskipTask(task)
                                                            }
                                                        ) {
                                                            Text(stringResource(R.string.ui_restore),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = palette.violet,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                    if (canCompleteSel) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(26.dp)
                                                                .clip(CircleShape)
                                                                .background(if (task.isCompleted) palette.emerald else Color.Transparent)
                                                                .border(
                                                                    width = if (task.isCompleted) 0.dp else 1.8.dp,
                                                                    color = if (task.isCompleted) Color.Transparent else palette.inkMuted.copy(alpha = 0.5f),
                                                                    shape = CircleShape
                                                                )
                                                                .clickable {
                                                                    haptics.habitCheck(!task.isCompleted)
                                                                    onToggleTask(task)
                                                                },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (task.isCompleted) {
                                                                Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_done), tint = Color.White, modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (idx < selectedDayTasks.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.divider,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (skippedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                skippedExpanded = !skippedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Skipped (${skippedDayHabits.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = skippedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.55f))
                                        ) {
                                            skippedDayHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, logsByHabit, today, rescuedDates) {
                                                    StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today, rescuedDates).currentStreak
                                                }
                                                LuminaTodayHabitRow(
                                                    habit = habit,
                                                    log = selectedDayLogs[habit.id],
                                                    isDone = false,
                                                    dateIso = selectedDateIso,
                                                    streakDays = hStreak,
                                                    canComplete = canCompleteSel,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    },
                                                    onCheck = {
                                                        if (!canCompleteSel) return@LuminaTodayHabitRow
                                                        haptics.habitCheck(true)
                                                        onToggleHabit(habit, selectedDateIso)
                                                    },
                                                    trailingExtra = if (manageTaskActions) {
                                                        {
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onEditHabit(habit)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_task), tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                                            }
                                                            IconButton(
                                                                onClick = {
                                                                    haptics.buttonPress()
                                                                    onDeleteHabit(habit.id)
                                                                },
                                                                modifier = Modifier.size(26.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_task), tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                    } else null
                                                )
                                                if (idx < skippedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 12.dp)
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

        // 4-Stat Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = palette.orange,
                    value = "$currentStreak days",
                    label = "Current Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.EmojiEvents,
                    iconTint = Color(0xFFEAB308),
                    value = "$bestStreak days",
                    label = "Best Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.violet,
                    value = "$monthRate%",
                    label = "Completion Rate"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.CalendarToday,
                    iconTint = palette.indigo,
                    value = "$totalActiveDays days",
                    label = "Total Days Active"
                )
            }
        }

        // Consistency Champion Milestone Banner
        item {
            LuminaGlassCard(
                cornerRadius = 22.dp,
                borderColor = palette.violet.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(palette.violet, palette.indigo))),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$milestoneTarget",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(stringResource(R.string.ui_days),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(stringResource(R.string.ui_consistency_champion),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (milestoneUnlocked) {
                                "You've reached a $milestoneTarget+ day streak! Keep the momentum going."
                            } else {
                                "Reach a $milestoneTarget-day streak ($bestStreak/$milestoneTarget days so far)."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (milestoneUnlocked) palette.emeraldSoft else palette.violetSoft
                    ) {
                        Text(
                            text = if (milestoneUnlocked) "✓ Unlocked" else "$bestStreak/$milestoneTarget",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (milestoneUnlocked) palette.emerald else palette.violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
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
                    text = formatFriendlyDateWithDay(targetDate),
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
                    LuminaGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            haptics.buttonPress()
                            onSelectDate(targetDate.toString())
                            onAddHabitForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_create_task_habit_for_this_date), color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        LuminaGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                haptics.buttonPress()
                                onSelectDate(today.toString())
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
                    Text(stringResource(R.string.a11y_close), color = palette.violet)
                }
            }
        )
    }
}

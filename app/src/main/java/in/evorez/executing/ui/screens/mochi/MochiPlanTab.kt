package `in`.evorez.executing.ui.screens.mochi

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.unskipTask
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MochiHabitRowCard(
    habit: HabitEntity,
    log: HabitLogEntity?,
    isCompleted: Boolean,
    canComplete: Boolean,
    dateIso: String = log?.dateIso ?: LocalDate.now().toString(),
    allLogs: List<HabitLogEntity>,
    onCheckToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showDetails: Boolean = true
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    var showMenu by remember { mutableStateOf(false) }

    val subtitle = remember(habit, log, isCompleted) {
        when (habit.type) {
            HabitType.NUMERICAL, HabitType.DURATION -> {
                val target = HabitScheduleEngine.effectiveTargetValue(habit)
                val targetInt = if (target % 1.0 == 0.0) target.toInt().toString() else target.toString()
                val cur = log?.recordedValue ?: if (isCompleted) target else 0.0
                val curInt = if (cur % 1.0 == 0.0) cur.toInt().toString() else cur.toString()
                val unitLabel = habit.unit.ifBlank { if (habit.type == HabitType.DURATION) "min" else "times" }
                "$curInt / $targetInt $unitLabel"
            }
            HabitType.AVOIDANCE -> if (isCompleted) "Avoided today" else "Stay clean today"
            HabitType.BOOLEAN -> {
                val rem = habit.reminderTimeMinutes?.let { formatTime12Hour(it) }
                rem ?: habit.category.ifBlank { "Daily habit" }
            }
        }
    }

    val rescuedDates = appSettings
    val streak = remember(habit.id, allLogs, rescuedDates) {
        StreakCalculator.calculate(
            habit,
            allLogs.filter { it.habitId == habit.id },
            LocalDate.now(),
            rescuedDates
        ).currentStreak
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isCompleted,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(22.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        MochiClayCard(
            cornerRadius = 22.dp,
            elevated = true,
            padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpenDetail,
                    onLongClick = {
                        haptics.buttonPress()
                        showMenu = true
                    }
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MochiClayIcon3D(
                    iconKey = habit.iconKey,
                    category = habit.category,
                    size = 44.dp,
                    habitName = habit.name,
                    emoji = habit.emoji,
                    colorKey = habit.colorKey,
                    customColorHex = habit.customColorHex
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (showDetails && streak > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.clayWell,
                                border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.25f)),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    MochiClayFlame3D(size = 13.dp, animate = false)
                                    Text(
                                        text = "${streak}d",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.flameOrange
                                    )
                                }
                            }
                        }
                    }
                    if (showDetails) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (canComplete && !isCompleted && phase4Actions != null &&
                    (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                ) {
                    HabitSmartQuickActionPill(
                        habit = habit,
                        log = log,
                        linkedTracker = null,
                        waterCupSizeMl = appSettings.waterCupSizeMl,
                        onToggleBoolean = onCheckToggle,
                        onQuickIncrement = { delta ->
                            phase4Actions.incrementHabitQuickly(habit, dateIso, delta)
                        },
                        onOpenQuickLog = {
                            phase4Actions.openQuickLogForHabit(habit, dateIso)
                        },
                        onLaunchFocus = {
                            phase4Actions.launchFocusForHabit(habit, log?.recordedValue ?: 0.0)
                        }
                    )
                }

                if (isSkipped && canComplete && phase4Actions != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.purpleSoft,
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            phase4Actions.unskipHabit(habit, dateIso)
                        }
                    ) {
                        Text(stringResource(R.string.ui_restore),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.purpleBottom,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                if (canComplete) {
                    MochiClayCheckmark(
                        checked = isCompleted,
                        enabled = true,
                        onClick = onCheckToggle,
                        size = 32.dp
                    )
                }
            }
        }
    }

    if (showMenu) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showMenu = false },
            onEdit = onEdit,
            onDetails = onOpenDetail,
            onDelete = onDelete
        )
    }
}

@Composable
internal fun MochiPlanTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: MochiWidgetHostContext,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenCreateHabit: () -> Unit
) {
    val palette = LocalMochiColors.current
    val today = rememberCurrentLocalDate()
    val planListState = rememberLazyListState()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val canCompleteSelectedDate = remember(selectedDate, today) {
        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    }
    val calController = rememberUniversalCalendarController(
        initialSelectedDate = selectedDate,
        initialExpanded = false
    )
    LaunchedEffect(selectedDate) {
        if (calController.selectedDate != selectedDate) calController.selectDate(selectedDate)
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }
    val scheduledHabits = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
    }
    val dayTasks = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val selJournals = remember(journalsByDate, selectedDateIso) { journalsByDate[selectedDateIso].orEmpty() }
    var planCompletedExpanded by rememberSaveable { mutableStateOf(false) }
    var planSkippedExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        state = planListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalMochiBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "mochi_plan_habits_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HABITS_TOP,
                sectionTitle = "Habits Widgets",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "mochi_plan_cal") {
            UniversalExpandableCalendar(
                controller = calController,
                style = UniversalCalendarStyle(
                    containerBg = palette.clayElevated,
                    containerBorder = palette.cardBorder,
                    containerCornerRadius = 24.dp,
                    titleColor = palette.inkPrimary,
                    weekdayColor = palette.inkMuted,
                    navButtonBg = palette.clayWell,
                    navButtonIcon = palette.inkPrimary,
                    accent = palette.purpleBottom,
                    onAccent = resolveAccentOnColor(palette.purpleBottom),
                    selectedBg = palette.purpleBottom,
                    selectedBorder = Color.White.copy(alpha = 0.45f),
                    selectedText = resolveAccentOnColor(palette.purpleBottom),
                    todayBorder = palette.purpleTop,
                    todayText = palette.purpleBottom,
                    defaultCellBg = palette.clayWell,
                    defaultCellBorder = Color.Transparent,
                    defaultCellText = palette.inkPrimary,
                    futureMutedText = palette.inkMuted,
                    allDoneBg = palette.mint.copy(alpha = 0.20f),
                    allDoneText = palette.inkPrimary,
                    partialBg = palette.purpleSoft,
                    missedBg = palette.rose.copy(alpha = 0.14f),
                    plannedBg = palette.gold.copy(alpha = 0.16f),
                    primaryDotColor = palette.mint,
                    secondaryDotColor = palette.flameOrange,
                    tertiaryDotColor = palette.purpleBottom,
                    cellCornerRadius = 12.dp
                ),
                visualCacheKey = Triple(allHabits, logsByDate, journalsByDate),
                dayVisualFor = { day: LocalDate ->
                    val iso = day.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, day)
                    val done = dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        dSched.isEmpty() -> CalendarCompletionStatus.NONE
                        day.isAfter(today) -> CalendarCompletionStatus.PLANNED
                        done == dSched.size -> CalendarCompletionStatus.ALL_DONE
                        done > 0 -> CalendarCompletionStatus.PARTIAL
                        day.isBefore(today) -> CalendarCompletionStatus.MISSED
                        else -> CalendarCompletionStatus.SCHEDULED
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasSecondaryDot = journalsByDate.containsKey(iso)
                    )
                },
                onDateSelected = { onSelectDate(it.toString()) }
            )
        }

        item(key = "mochi_plan_actions") {
            val planJournalStyle = remember(palette) {
                UniversalTimelineStyle(
                    accent = palette.purpleBottom,
                    onAccent = resolveAccentOnColor(palette.purpleBottom),
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.clayElevated,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.clayWell,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = false
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MochiClayButton(
                    text = "+ New Habit",
                    onClick = onOpenCreateHabit,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                )
                MochiClayButton(
                    text = "Routines",
                    onClick = onOpenRoutines,
                    secondary = true,
                    height = 44.dp,
                    modifier = Modifier.weight(0.75f)
                )
                UniversalJournalPillChip(style = planJournalStyle, onClick = onOpenJournal)
            }
        }

        item(key = "mochi_plan_top_widgets") {
            MochiWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "Planner Widgets",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "mochi_plan_day_header") {
            Text(
                text = formatFriendlyDateWithDay(selectedDate, today),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.inkPrimary
            )
        }

        if (scheduledHabits.isEmpty() && dayTasks.isEmpty()) {
            item(key = "mochi_plan_empty") {
                MochiClayCard(cornerRadius = 24.dp, padding = PaddingValues(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MochiClayClipboard3D(size = 84.dp)
                        Text(stringResource(R.string.ui_clear_schedule), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text(stringResource(R.string.ui_no_habits_or_tasks_scheduled_for_this_date), style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            val pendingPlanHabits = scheduledHabits.filter {
                val st = HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedPlanHabits = scheduledHabits.filter {
                HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today) == HabitDayState.COMPLETED
            }
            val skippedPlanHabits = scheduledHabits.filter {
                HabitScheduleEngine.resolveDayState(it, selectedDate, selectedLogsMap[it.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            items(pendingPlanHabits, key = { "plan_habit_${it.id}" }) { habit ->
                MochiHabitRowCard(
                    habit = habit,
                    log = selectedLogsMap[habit.id],
                    isCompleted = false,
                    canComplete = canCompleteSelectedDate,
                    dateIso = selectedDateIso,
                    allLogs = allLogs,
                    onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                    onOpenDetail = { onOpenHabitDetail(habit.id) },
                    onEdit = { onEditHabit(habit) },
                    onDelete = { onDeleteHabit(habit.id) },
                    showDetails = true
                )
            }

            items(dayTasks, key = { "plan_task_${it.id}" }) { task ->
                val phase4Actions = LocalPhase4Actions.current
                val appSettings = ExecutingTheme.settings
                val reduceMotion = ExecutingTheme.reduceMotion
                val isSkipped = !task.isCompleted &&
                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = canCompleteSelectedDate && phase4Actions != null,
                    isCompleted = task.isCompleted,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(20.dp),
                    liteMode = appSettings.liteMode,
                    reduceMotion = reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                    onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                ) {
                    MochiClayCard(cornerRadius = 20.dp, padding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary
                                )
                                Text(stringResource(R.string.ui_task), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                            if (isSkipped && canCompleteSelectedDate && phase4Actions != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.purpleSoft,
                                    modifier = Modifier.clickable { phase4Actions.unskipTask(task) }
                                ) {
                                    Text(stringResource(R.string.ui_restore),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.purpleBottom,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            if (canCompleteSelectedDate) {
                                MochiClayCheckmark(
                                    checked = task.isCompleted,
                                    enabled = true,
                                    onClick = { onToggleTask(task) },
                                    size = 30.dp
                                )
                            }
                        }
                    }
                }
            }

            if (completedPlanHabits.isNotEmpty()) {
                item(key = "mochi_plan_completed_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable { planCompletedExpanded = !planCompletedExpanded }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Completed (${completedPlanHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (planCompletedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (planCompletedExpanded) {
                    items(completedPlanHabits, key = { "plan_done_habit_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = true,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = true
                        )
                    }
                }
            }

            if (skippedPlanHabits.isNotEmpty()) {
                item(key = "mochi_plan_skipped_header") {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.clayElevated,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier.clickable { planSkippedExpanded = !planSkippedExpanded }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Skipped (${skippedPlanHabits.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (planSkippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (planSkippedExpanded) {
                    items(skippedPlanHabits, key = { "plan_skipped_habit_${it.id}" }) { habit ->
                        MochiHabitRowCard(
                            habit = habit,
                            log = selectedLogsMap[habit.id],
                            isCompleted = false,
                            canComplete = canCompleteSelectedDate,
                            dateIso = selectedDateIso,
                            allLogs = allLogs,
                            onCheckToggle = { onToggleHabit(habit, selectedDateIso) },
                            onOpenDetail = { onOpenHabitDetail(habit.id) },
                            onEdit = { onEditHabit(habit) },
                            onDelete = { onDeleteHabit(habit.id) },
                            showDetails = true
                        )
                    }
                }
            }
        }

        if (selJournals.isNotEmpty()) {
            item(key = "mochi_plan_journals") {
                MochiClayCard(cornerRadius = 22.dp, padding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                color = palette.purpleBottom,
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.clayWell)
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
                                            color = palette.purpleBottom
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
    }
}

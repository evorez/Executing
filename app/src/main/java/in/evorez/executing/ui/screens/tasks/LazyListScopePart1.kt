package `in`.evorez.executing.ui.screens.tasks

import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.unskipTask
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.util.Locale

internal fun LazyListScope.tasksScreenDayItems(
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
                                                        contentDescription = stringResource(R.string.a11y_completed),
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
                                                Text(stringResource(R.string.ui_restore),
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
                            "Nothing planned for this date yet."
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
                                                        Text(stringResource(R.string.ui_restore_to_pending),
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
                            }
                            Text(stringResource(R.string.ui_add_3), style = MaterialTheme.typography.labelLarge, color = colors.accent)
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
                            Text(stringResource(R.string.ui_review), color = colors.accent, style = MaterialTheme.typography.labelLarge)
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
                                    Text(stringResource(R.string.ui_view_2),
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

package com.evorez.executing.ui.screens.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.HabitStatsSummary
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingConfirmDialog
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingPillChip
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.sharedTaskBounds
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitsScreen(
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    onToggleHabit: (HabitEntity) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    onSetExplicitState: (HabitEntity, String, HabitDayState) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDuplicateHabit: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onReorderHabits: (List<Long>) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenTemplates: () -> Unit,
    onEnsureRemindersEnabled: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }

    var searchQuery by remember { mutableStateOf("") }
    var searchExpanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showArchived by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var numericDialogHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var numericDialogDateIso by remember { mutableStateOf(todayIso) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }

    // History card state: compact 7-day strip (default) <-> expanded monthly calendar heatmap
    var historyExpanded by remember { mutableStateOf(false) }
    var showLegendDialog by remember { mutableStateOf(false) }
    var gridAnchorDate by remember { mutableStateOf(today) }
    var inspectedMonthDay by remember { mutableStateOf<LocalDate?>(null) }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val sourceList = if (showArchived) archivedHabits else activeHabits
    val habitStatsById by produceState(
        initialValue = emptyMap<Long, HabitStatsSummary>(),
        key1 = sourceList,
        key2 = allLogs,
        key3 = today
    ) {
        value = withContext(Dispatchers.Default) {
            ExecutionStatsCalculator.computeStats(sourceList, allLogs, today, today, today = today).habitStats
        }
    }
    val categories = remember(sourceList) {
        listOf("All") + sourceList.map { it.category }.distinct().sorted()
    }

    val filtered = remember(sourceList, searchQuery, selectedCategory) {
        sourceList.filter { h ->
            (selectedCategory == "All" || h.category == selectedCategory) &&
                (searchQuery.isBlank() || h.name.contains(searchQuery, ignoreCase = true) ||
                    h.description.contains(searchQuery, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Tasks",
            subtitle = "${activeHabits.size} active",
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
                IconButton(onClick = {
                    haptics.buttonPress()
                    showCreateSheet = true
                }, modifier = Modifier.size(36.dp)) {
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

        // Row 1: Separated Active / Archived control (+ Templates)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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
                onClick = onOpenTemplates
            )
        }

        // Row 2: Dedicated Category Filters
        if (categories.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Check,
                        title = if (showArchived) "No archived tasks" else "No tasks yet",
                        message = if (showArchived) {
                            "Archived tasks preserve their complete history here."
                        } else {
                            "Build your daily execution system one clear task at a time."
                        },
                        actionLabel = if (!showArchived) "Create Task" else null,
                        onAction = if (!showArchived) ({ showCreateSheet = true }) else null
                    )
                }
            } else {
                itemsIndexed(filtered, key = { _, h -> h.id }) { index, habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val todayLog = hLogs.firstOrNull { it.dateIso == todayIso }
                    val state = HabitScheduleEngine.resolveDayState(habit, today, todayLog, today)
                    val stats = habitStatsById[habit.id]
                    var menuOpen by remember { mutableStateOf(false) }

                    val cardContent: @Composable () -> Unit = {
                        ExecutingCard(
                            modifier = Modifier.sharedTaskBounds("task_card_${habit.id}"),
                            onClick = { onOpenHabitDetail(habit.id) },
                            elevated = state == HabitDayState.COMPLETED
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!showArchived) {
                                    val done = state == HabitDayState.COMPLETED
                                    val partial = state == HabitDayState.PARTIALLY_COMPLETED
                                    val skipped = state == HabitDayState.INTENTIONALLY_SKIPPED
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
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
                                                if (habit.type == HabitType.NUMERICAL && !done) {
                                                    haptics.buttonPress()
                                                    numericDialogDateIso = todayIso
                                                    numericDialogHabit = habit
                                                } else {
                                                    haptics.habitCheck(!done)
                                                    onToggleHabit(habit)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            done -> Icon(Icons.Outlined.Check, contentDescription = "Done", tint = colors.onAccent, modifier = Modifier.size(16.dp))
                                            partial -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                                            skipped -> Text("–", style = MaterialTheme.typography.labelLarge, color = colors.skipped)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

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
                                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                            val valNow = todayLog?.recordedValue ?: 0.0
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
                                        color = colors.textSecondary
                                    )
                                }

                                Box {
                                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "Task options", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(
                                        expanded = menuOpen,
                                        onDismissRequest = { menuOpen = false },
                                        shape = RoundedCornerShape(ExecutingRadii.md),
                                        containerColor = colors.surfaceElevated
                                    ) {
                                        if (!showArchived) {
                                            DropdownMenuItem(
                                                text = { Text("Skip today") },
                                                onClick = {
                                                    menuOpen = false
                                                    onSetExplicitState(habit, todayIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Edit") },
                                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                onClick = {
                                                    menuOpen = false
                                                    editingHabit = habit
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
                                            if (index > 0 && selectedCategory == "All" && searchQuery.isBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Up") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        val ids = activeHabits.map { it.id }.toMutableList()
                                                        val curIdx = ids.indexOf(habit.id)
                                                        if (curIdx > 0) {
                                                            val tmp = ids[curIdx - 1]
                                                            ids[curIdx - 1] = ids[curIdx]
                                                            ids[curIdx] = tmp
                                                            onReorderHabits(ids)
                                                        }
                                                    }
                                                )
                                            }
                                            if (index < filtered.lastIndex && selectedCategory == "All" && searchQuery.isBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("Move Down") },
                                                    leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                    onClick = {
                                                        menuOpen = false
                                                        val ids = activeHabits.map { it.id }.toMutableList()
                                                        val curIdx = ids.indexOf(habit.id)
                                                        if (curIdx >= 0 && curIdx < ids.lastIndex) {
                                                            val tmp = ids[curIdx + 1]
                                                            ids[curIdx + 1] = ids[curIdx]
                                                            ids[curIdx] = tmp
                                                            onReorderHabits(ids)
                                                        }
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

                    if (!showArchived) {
                        val swipeState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { target ->
                                when (target) {
                                    SwipeToDismissBoxValue.StartToEnd -> {
                                        haptics.habitCheck(true)
                                        if (habit.type == HabitType.NUMERICAL && state != HabitDayState.COMPLETED) {
                                            onLogHabitValue(habit, todayIso, habit.targetValue.coerceAtLeast(1.0))
                                        } else {
                                            onSetExplicitState(habit, todayIso, HabitDayState.COMPLETED)
                                        }
                                    }
                                    SwipeToDismissBoxValue.EndToStart -> {
                                        haptics.buttonPress()
                                        onSetExplicitState(habit, todayIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                    }
                                    SwipeToDismissBoxValue.Settled -> Unit
                                }
                                false // Spring card back cleanly after triggering action
                            }
                        )
                        SwipeToDismissBox(
                            state = swipeState,
                            modifier = Modifier.animateItem(
                                fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                                placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                                fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                            ),
                            enableDismissFromStartToEnd = true,
                            enableDismissFromEndToStart = true,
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
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                                placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                                fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                            )
                        ) {
                            cardContent()
                        }
                    }
                }
            }

            // Compact "History" Card: 7-day strip -> expands to monthly calendar heatmap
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
                                        contentDescription = if (historyExpanded) "Collapse to 7 days" else "Expand to month heatmap",
                                        tint = colors.accent
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (!historyExpanded) {
                            // 7-day strip: Task name ABOVE full-width cells, future days locked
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
                            // Expanded monthly calendar heatmap
                            val ym = remember(gridAnchorDate) { YearMonth.from(gridAnchorDate) }
                            val firstDay = ym.atDay(1)
                            val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceAtLeast(0)
                            val daysInMonth = ym.lengthOfMonth()
                            val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7
                            val monthSummary = remember(activeHabits, allLogs, ym, today) {
                                val s = ym.atDay(1)
                                val e = minOf(ym.atEndOfMonth(), today)
                                if (s.isAfter(today)) null
                                else AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, s, e, today)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = monthSummary?.ratePercent?.let { "$it% completion" } ?: "No data",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.accent
                                )
                                Text(
                                    text = "${monthSummary?.completedCount ?: 0}/${monthSummary?.scheduledCount ?: 0} done",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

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
                                                val cellBg = when {
                                                    isFuture -> colors.background
                                                    summary == null || summary.scheduledCount == 0 -> colors.surfaceRecessed
                                                    rate == 0 -> colors.dangerSoft
                                                    rate != null && rate < 50 -> colors.accentSoft
                                                    rate != null && rate < 100 -> colors.success.copy(alpha = 0.55f)
                                                    else -> colors.success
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
                                                        .alpha(if (isFuture) 0.45f else 1f)
                                                        .clickable(enabled = !isFuture) {
                                                            haptics.calendarSelect()
                                                            inspectedMonthDay = if (inspectedMonthDay == date) null else date
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontFeatureSettings = "tnum",
                                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (!isFuture && rate != null && rate >= 60) colors.onAccent else colors.textPrimary
                                                    )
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
                                            if (daySum.scheduledCount == 0) "No tasks"
                                            else "${daySum.completedCount}/${daySum.scheduledCount} (${daySum.ratePercent ?: 0}%)"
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

    if (showCreateSheet || editingHabit != null) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            onDismiss = {
                showCreateSheet = false
                editingHabit = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                haptics.saveSuccess()
                onSaveHabit(saved)
                showCreateSheet = false
                editingHabit = null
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
                onDeleteHabit(habit.id)
                deleteConfirmHabit = null
            },
            onDismiss = { deleteConfirmHabit = null }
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
    bgColor: androidx.compose.ui.graphics.Color,
    symbol: String,
    textColor: androidx.compose.ui.graphics.Color,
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

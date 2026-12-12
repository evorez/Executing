package `in`.evorez.executing.ui.screens.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class UnifiedGridPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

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
    onOpenTemplates: () -> Unit
) {
    val colors = ExecutingTheme.colors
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
    var gridPeriod by remember { mutableStateOf(UnifiedGridPeriod.DAILY) }
    var gridAnchorDate by remember { mutableStateOf(today) }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val sourceList = if (showArchived) archivedHabits else activeHabits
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
            subtitle = "${activeHabits.size} active tasks",
            actions = {
                IconButton(onClick = { searchExpanded = !searchExpanded }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search tasks",
                        tint = if (searchExpanded) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = {
                    haptics.buttonPress()
                    onOpenRoutines()
                }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Outlined.Loop, contentDescription = "Routines", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = {
                    haptics.buttonPress()
                    showCreateSheet = true
                }, modifier = Modifier.size(38.dp)) {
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

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ExecutingPillChip(
                    label = "Active (${activeHabits.size})",
                    selected = !showArchived,
                    onClick = { showArchived = false }
                )
            }
            item {
                ExecutingPillChip(
                    label = "Archived (${archivedHabits.size})",
                    selected = showArchived,
                    onClick = { showArchived = true }
                )
            }
            items(categories.filter { it != "All" }) { cat ->
                ExecutingPillChip(
                    label = cat,
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) "All" else cat }
                )
            }
            item {
                ExecutingPillChip(label = "Templates", selected = false, onClick = onOpenTemplates)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = ExecutingSpacing.navClearance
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
                    val stats = remember(habit, hLogs, today) { StreakCalculator.calculate(habit, hLogs, today) }
                    var menuOpen by remember { mutableStateOf(false) }

                    ExecutingCard(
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
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                done -> colors.accent
                                                partial -> colors.accentSoft
                                                else -> colors.surfaceElevated
                                            }
                                        )
                                        .border(
                                            width = ExecutingBorders.standard,
                                            color = if (done) colors.accent else colors.border,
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
                                    if (done) {
                                        Icon(Icons.Outlined.Check, contentDescription = "Completed", tint = colors.onAccent, modifier = Modifier.size(16.dp))
                                    } else if (partial) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaParts = buildList {
                                    add(habit.category)
                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        val valNow = todayLog?.recordedValue ?: 0.0
                                        add("${valNow.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim())
                                    }
                                    add("${stats.currentStreak}d")
                                    add("${stats.completionRatePercent}%")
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
                                // Smooth Rounded Dropdown Menu matching Image 5
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                    shape = RoundedCornerShape(ExecutingRadii.md),
                                    containerColor = colors.surfaceElevated
                                ) {
                                    if (!showArchived) {
                                        DropdownMenuItem(
                                            text = { Text("Skip today intentionally") },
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
            }

            // Single Authoritative Unified Daily Grid (Daily, Weekly, Monthly, Yearly)
            if (!showArchived && activeHabits.isNotEmpty()) {
                item(key = "tasks_bottom_grid_overview") {
                    Spacer(modifier = Modifier.height(6.dp))
                    ExecutingCard(elevated = true, customPadding = PaddingValues(16.dp)) {
                        val periodTitle = remember(gridPeriod, gridAnchorDate, today) {
                            when (gridPeriod) {
                                UnifiedGridPeriod.DAILY, UnifiedGridPeriod.WEEKLY -> {
                                    val start = gridAnchorDate.minusDays((gridAnchorDate.dayOfWeek.value - 1).toLong())
                                    val end = start.plusDays(6)
                                    val fmt = DateTimeFormatter.ofPattern("MMM d")
                                    "${start.format(fmt)} – ${end.format(fmt)}"
                                }
                                UnifiedGridPeriod.MONTHLY -> {
                                    YearMonth.from(gridAnchorDate).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
                                }
                                UnifiedGridPeriod.YEARLY -> "${gridAnchorDate.year}"
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("TASK MATRIX", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text("Daily Grid", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(periodTitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (gridAnchorDate != today) {
                                    TextButton(onClick = {
                                        haptics.buttonPress()
                                        gridAnchorDate = today
                                    }) {
                                        Text("Today", color = colors.accent)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        gridAnchorDate = when (gridPeriod) {
                                            UnifiedGridPeriod.DAILY, UnifiedGridPeriod.WEEKLY -> gridAnchorDate.minusWeeks(1)
                                            UnifiedGridPeriod.MONTHLY -> gridAnchorDate.minusMonths(1)
                                            UnifiedGridPeriod.YEARLY -> gridAnchorDate.minusYears(1)
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous period", tint = colors.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        gridAnchorDate = when (gridPeriod) {
                                            UnifiedGridPeriod.DAILY, UnifiedGridPeriod.WEEKLY -> gridAnchorDate.plusWeeks(1)
                                            UnifiedGridPeriod.MONTHLY -> gridAnchorDate.plusMonths(1)
                                            UnifiedGridPeriod.YEARLY -> gridAnchorDate.plusYears(1)
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next period", tint = colors.textPrimary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(UnifiedGridPeriod.entries) { period ->
                                ExecutingPillChip(
                                    label = period.label,
                                    selected = gridPeriod == period,
                                    onClick = {
                                        haptics.segmentSwitch()
                                        gridPeriod = period
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        when (gridPeriod) {
                            UnifiedGridPeriod.DAILY, UnifiedGridPeriod.MONTHLY -> {
                                val dates = remember(gridPeriod, gridAnchorDate) {
                                    if (gridPeriod == UnifiedGridPeriod.DAILY) {
                                        val start = gridAnchorDate.minusDays((gridAnchorDate.dayOfWeek.value - 1).toLong())
                                        (0..6).map { start.plusDays(it.toLong()) }
                                    } else {
                                        val ym = YearMonth.from(gridAnchorDate)
                                        (1..ym.lengthOfMonth()).map { ym.atDay(it) }
                                    }
                                }
                                val hScroll = rememberScrollState()
                                val nameColW = 118.dp
                                val cellSize = 34.dp

                                // Symbolic legend
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("✓ Done", style = MaterialTheme.typography.labelSmall, color = colors.success)
                                    Text("◐ Part", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    Text("– Skip", style = MaterialTheme.typography.labelSmall, color = colors.skipped)
                                    Text("✕ Miss", style = MaterialTheme.typography.labelSmall, color = colors.danger)
                                }

                                // Sticky header row with synchronized horizontal scroll
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TASK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary,
                                        modifier = Modifier.width(nameColW).padding(start = 4.dp)
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(hScroll),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        dates.forEach { d ->
                                            val isToday = d == today
                                            Column(
                                                modifier = Modifier
                                                    .width(cellSize)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isToday) colors.accentSoft else colors.surfaceRecessed)
                                                    .padding(vertical = 2.dp),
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
                                }
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                                activeHabits.forEachIndexed { rIdx, task ->
                                    if (rIdx > 0) Spacer(modifier = Modifier.height(8.dp))
                                    val logsMap = remember(logsByHabit[task.id]) {
                                        logsByHabit[task.id].orEmpty().associateBy { it.dateIso }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = task.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .width(nameColW)
                                                .clickable { onOpenHabitDetail(task.id) }
                                                .padding(end = 8.dp)
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(hScroll),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            dates.forEach { d ->
                                                val dIso = d.toString()
                                                val isFuture = d.isAfter(today)
                                                val st = HabitScheduleEngine.resolveDayState(task, d, logsMap[dIso], today)
                                                val bg = when (st) {
                                                    HabitDayState.COMPLETED -> colors.accent
                                                    HabitDayState.PARTIALLY_COMPLETED -> colors.accentSoft
                                                    HabitDayState.MISSED -> colors.dangerSoft
                                                    HabitDayState.INTENTIONALLY_SKIPPED -> colors.surfaceMuted
                                                    HabitDayState.PENDING -> colors.surfaceRecessed
                                                    HabitDayState.NOT_SCHEDULED -> colors.background
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(cellSize)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(bg)
                                                        .border(
                                                            width = if (d == today) ExecutingBorders.standard else ExecutingBorders.hairline,
                                                            color = if (d == today) colors.accentBorder else colors.borderSubtle,
                                                            shape = RoundedCornerShape(9.dp)
                                                        )
                                                        .clickable(enabled = st != HabitDayState.NOT_SCHEDULED && !isFuture) {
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
                                                    when (st) {
                                                        HabitDayState.COMPLETED -> Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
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

                            UnifiedGridPeriod.WEEKLY -> {
                                val weekStart = remember(gridAnchorDate) {
                                    gridAnchorDate.minusDays((gridAnchorDate.dayOfWeek.value - 1).toLong())
                                }
                                val days = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
                                val weekRate = remember(activeHabits, allLogs, weekStart, today) {
                                    AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, weekStart, weekStart.plusDays(6), today) ?: 0
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("WEEKLY EXECUTION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                    Text(
                                        text = "$weekRate%",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                        color = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                                    val gap = 10.dp.toPx()
                                    val barW = (size.width - gap * 6) / 7f
                                    days.forEachIndexed { idx, d ->
                                        val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                                        val done = sched.count { h ->
                                            val l = logsByHabit[h.id]?.firstOrNull { it.dateIso == d.toString() }
                                            HabitScheduleEngine.resolveDayState(h, d, l, today) == HabitDayState.COMPLETED
                                        }
                                        val frac = if (sched.isEmpty()) 0.08f else (done.toFloat() / sched.size).coerceIn(0.08f, 1f)
                                        val h = size.height * frac
                                        drawRoundRect(
                                            color = if (done == 0) colors.surfaceMuted else colors.accent,
                                            topLeft = Offset(idx * (barW + gap), size.height - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    days.forEach { d ->
                                        Text(
                                            text = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (d == today) colors.accent else colors.textTertiary
                                        )
                                    }
                                }
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    activeHabits.forEach { h ->
                                        val hLogs = logsByHabit[h.id].orEmpty().associateBy { it.dateIso }
                                        val sched = days.count { HabitScheduleEngine.isScheduledOn(h, it) && !it.isAfter(today) }
                                        val done = days.count { d ->
                                            !d.isAfter(today) && HabitScheduleEngine.resolveDayState(h, d, hLogs[d.toString()], today) == HabitDayState.COMPLETED
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(h.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("$done/$sched", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
                                        }
                                    }
                                }
                            }

                            UnifiedGridPeriod.YEARLY -> {
                                val year = gridAnchorDate.year
                                val yearStart = LocalDate.of(year, 1, 1)
                                val yearEnd = minOf(LocalDate.of(year, 12, 31), today)
                                val yearRate = remember(activeHabits, allLogs, year, today) {
                                    if (yearStart.isAfter(today)) 0
                                    else AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, yearStart, yearEnd, today) ?: 0
                                }
                                val monthlyRates = remember(activeHabits, allLogs, year, today) {
                                    (1..12).map { m ->
                                        val ym = YearMonth.of(year, m)
                                        val s = ym.atDay(1)
                                        val e = minOf(ym.atEndOfMonth(), today)
                                        val rate = if (s.isAfter(today)) null else AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, s, e, today)
                                        ym to rate
                                    }
                                }
                                val totalYearCompleted = remember(activeHabits, allLogs, year) {
                                    val prefix = "$year-"
                                    allLogs.count { it.dateIso.startsWith(prefix) && it.state == HabitDayState.COMPLETED }
                                }
                                val yearCells = remember(activeHabits, allLogs, year, today) {
                                    val end = if (year == today.year) today else LocalDate.of(year, 12, 31)
                                    val daysInYear = if (end.isBefore(yearStart)) 0 else java.time.temporal.ChronoUnit.DAYS.between(yearStart, end).toInt()
                                    if (daysInYear <= 0) emptyList()
                                    else AnalyticsCalculator.buildAnnualHeatmap(activeHabits, allLogs, end, daysBack = daysInYear)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("$year CONSISTENCY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                        Text("$totalYearCompleted check-ins logged", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    Text(
                                        text = "$yearRate%",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                                        color = colors.accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                // Compact 52-week contribution heatmap (scrollable, zero 365-column table bloat)
                                if (yearCells.isNotEmpty()) {
                                    val cols = (yearCells.size + 6) / 7
                                    val cellPx = 10.dp
                                    val gapPx = 3.dp
                                    Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                        Canvas(
                                            modifier = Modifier
                                                .width((cellPx + gapPx) * cols)
                                                .height((cellPx + gapPx) * 7)
                                        ) {
                                            val c = cellPx.toPx()
                                            val g = gapPx.toPx()
                                            yearCells.forEachIndexed { idx, cell ->
                                                val col = idx / 7
                                                val row = idx % 7
                                                val fill = when {
                                                    cell.scheduledCount == 0 || cell.intensity <= 0f -> colors.surfaceMuted
                                                    cell.intensity < 0.4f -> colors.accent.copy(alpha = 0.35f)
                                                    cell.intensity < 0.75f -> colors.accent.copy(alpha = 0.68f)
                                                    else -> colors.accent
                                                }
                                                drawRoundRect(
                                                    color = fill,
                                                    topLeft = Offset(col * (c + g), row * (c + g)),
                                                    size = Size(c, c),
                                                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text("MONTHLY BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Spacer(modifier = Modifier.height(8.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                                    val gap = 6.dp.toPx()
                                    val barW = (size.width - gap * 11) / 12f
                                    monthlyRates.forEachIndexed { idx, (_, rate) ->
                                        val frac = ((rate ?: 0) / 100f).coerceIn(0.08f, 1f)
                                        val h = size.height * frac
                                        drawRoundRect(
                                            color = if (rate == null || rate == 0) colors.surfaceMuted else colors.accent,
                                            topLeft = Offset(idx * (barW + gap), size.height - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    monthlyRates.forEach { (ym, _) ->
                                        Text(
                                            text = ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary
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

    if (showCreateSheet || editingHabit != null) {
        HabitEditorSheet(
            initial = editingHabit,
            goals = goals,
            onDismiss = {
                showCreateSheet = false
                editingHabit = null
            },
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    initial: HabitEntity?,
    goals: List<GoalWithMilestones>,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Discipline") }
    var type by remember(initial) { mutableStateOf(initial?.type ?: HabitType.BOOLEAN) }
    var targetStr by remember(initial) { mutableStateOf(initial?.targetValue?.toInt()?.toString() ?: "1") }
    var unit by remember(initial) { mutableStateOf(initial?.unit.orEmpty()) }
    var scheduleType by remember(initial) { mutableStateOf(initial?.scheduleType ?: ScheduleType.DAILY) }
    var linkedGoalId by remember(initial) { mutableStateOf(initial?.linkedGoalId) }

    val selectedDays = remember(initial) {
        mutableStateListOf<DayOfWeek>().apply {
            val mask = initial?.scheduleDaysMask ?: 0b1111111
            DayOfWeek.entries.forEachIndexed { idx, dow ->
                if ((mask and (1 shl idx)) != 0) add(dow)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Task Name") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Cue or Minimum Target (optional)") },
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Discipline", "Health", "Focus", "Study", "Fitness", "Mindfulness", "Planning").forEach { cat ->
                    ExecutingPillChip(cat, category == cat, { category = cat })
                }
            }

            Text("TRACKING TYPE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExecutingPillChip("Checkoff", type == HabitType.BOOLEAN, { type = HabitType.BOOLEAN })
                ExecutingPillChip("Numeric", type == HabitType.NUMERICAL, { type = HabitType.NUMERICAL })
                ExecutingPillChip("Duration", type == HabitType.DURATION, { type = HabitType.DURATION; if (unit.isBlank()) unit = "min" })
                ExecutingPillChip("Avoidance", type == HabitType.AVOIDANCE, { type = HabitType.AVOIDANCE })
            }

            if (type == HabitType.NUMERICAL || type == HabitType.DURATION) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit (min, pages, L)") },
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text("SCHEDULE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExecutingPillChip("Daily", scheduleType == ScheduleType.DAILY, { scheduleType = ScheduleType.DAILY })
                ExecutingPillChip("Weekdays", scheduleType == ScheduleType.SELECTED_WEEKDAYS, { scheduleType = ScheduleType.SELECTED_WEEKDAYS })
                ExecutingPillChip("X / Week", scheduleType == ScheduleType.WEEKLY_FREQUENCY, { scheduleType = ScheduleType.WEEKLY_FREQUENCY })
            }

            if (scheduleType == ScheduleType.SELECTED_WEEKDAYS) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { dow ->
                        val active = dow in selectedDays
                        ExecutingPillChip(
                            label = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            selected = active,
                            onClick = { if (active && selectedDays.size > 1) selectedDays.remove(dow) else if (!active) selectedDays.add(dow) }
                        )
                    }
                }
            }

            if (goals.isNotEmpty()) {
                Text("LINK TO GOAL", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip("None", linkedGoalId == null, { linkedGoalId = null })
                    goals.forEach { g ->
                        ExecutingPillChip(g.goal.title, linkedGoalId == g.goal.id, { linkedGoalId = g.goal.id })
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        var mask = 0
                        DayOfWeek.entries.forEachIndexed { idx, dow ->
                            if (dow in selectedDays) mask = mask or (1 shl idx)
                        }
                        val target = targetStr.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                        onSave(
                            (initial ?: HabitEntity(name = name.trim(), startDateIso = LocalDate.now().toString())).copy(
                                name = name.trim(),
                                description = description.trim(),
                                category = category,
                                type = type,
                                targetValue = target,
                                unit = unit.trim(),
                                scheduleType = scheduleType,
                                scheduleDaysMask = if (mask == 0) 0b1111111 else mask,
                                linkedGoalId = linkedGoalId
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(if (initial == null) "Create Task" else "Save Changes")
            }
            Spacer(modifier = Modifier.height(18.dp))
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

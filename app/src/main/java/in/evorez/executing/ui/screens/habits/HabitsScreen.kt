package `in`.evorez.executing.ui.screens.habits

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HabitsScreen(
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    onToggleHabit: (HabitEntity) -> Unit,
    onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    onSetExplicitState: (HabitEntity, String, HabitDayState) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDuplicateHabit: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onReorderHabits: (List<Long>) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenDailyGrid: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val reduced = ExecutingTheme.settings.reducedMotion
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    var showArchived by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var numericDialogHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var deleteConfirmHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val baseList = if (showArchived) archivedHabits else activeHabits
    val categories = remember(baseList) {
        baseList.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val displayed = remember(baseList, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        baseList.filter { h ->
            (selectedCategory == null || h.category == selectedCategory) &&
                (q.isEmpty() || h.name.lowercase().contains(q) || h.category.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = "Habits",
            subtitle = "${activeHabits.size} active systems",
            actions = {
                IconButton(onClick = { searchVisible = !searchVisible }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search habits", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenDailyGrid, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.GridOn, contentDescription = "Daily Grid", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onOpenRoutines, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Repeat, contentDescription = "Routines", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showCreateSheet = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Habit", tint = colors.accent, modifier = Modifier.size(22.dp))
                }
            }
        )

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter by name or category...") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.textTertiary)
                        }
                    }
                },
                colors = executingTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExecutingPillChip(
                label = "Active (${activeHabits.size})",
                selected = !showArchived,
                onClick = {
                    showArchived = false
                    selectedCategory = null
                }
            )
            ExecutingPillChip(
                label = "Archived (${archivedHabits.size})",
                selected = showArchived,
                onClick = {
                    showArchived = true
                    selectedCategory = null
                }
            )
            if (categories.size > 1) {
                categories.forEach { cat ->
                    ExecutingPillChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
            ExecutingPillChip(label = "Templates", selected = false, onClick = onOpenTemplates)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (displayed.isEmpty()) {
                item {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Layers,
                        title = if (showArchived) "No archived habits" else "Build your execution system",
                        message = if (showArchived) "Archived habits preserve their complete historical records here."
                        else "Start by creating a single daily habit or importing a starter discipline blueprint.",
                        actionLabel = if (showArchived) null else "Create Habit",
                        onAction = if (showArchived) null else { { showCreateSheet = true } }
                    )
                }
            } else {
                itemsIndexed(displayed, key = { _, item -> item.id }) { index, habit ->
                    val hLogs = logsByHabit[habit.id].orEmpty()
                    val todayLog = hLogs.firstOrNull { it.dateIso == todayIso }
                    val state = HabitScheduleEngine.resolveDayState(habit, today, todayLog, today)
                    val stats = remember(habit, hLogs, today) { StreakCalculator.calculate(habit, hLogs, today) }
                    val isDone = state == HabitDayState.COMPLETED
                    val fraction = HabitScheduleEngine.progressFraction(habit, todayLog)

                    val ringBg by animateColorAsState(
                        targetValue = when (state) {
                            HabitDayState.COMPLETED -> colors.successSoft
                            HabitDayState.INTENTIONALLY_SKIPPED -> colors.surfaceMuted
                            else -> colors.surfaceElevated
                        },
                        animationSpec = ExecutingMotion.crispTween(reduced, 180),
                        label = "habitRingBg"
                    )
                    val ringBorder by animateColorAsState(
                        targetValue = if (isDone) colors.success else colors.border,
                        animationSpec = ExecutingMotion.crispTween(reduced, 180),
                        label = "habitRingBorder"
                    )

                    var menuExpanded by remember { mutableStateOf(false) }

                    ExecutingCard(onClick = { onOpenHabitDetail(habit.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!showArchived) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(ringBg)
                                        .border(1.dp, ringBorder, CircleShape)
                                        .clickable {
                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                numericDialogHabit = habit
                                            } else {
                                                onToggleHabit(habit)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (state) {
                                        HabitDayState.COMPLETED -> Icon(Icons.Rounded.Check, contentDescription = "Done", tint = colors.success, modifier = Modifier.size(18.dp))
                                        HabitDayState.INTENTIONALLY_SKIPPED -> Text("–", color = colors.skipped)
                                        HabitDayState.NOT_SCHEDULED -> Text("·", color = colors.textTertiary)
                                        else -> if (habit.type == HabitType.AVOIDANCE) {
                                            Text("⊘", color = colors.textTertiary, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isDone) colors.textSecondary else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val detailText = buildString {
                                    append(habit.category)
                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        val cur = todayLog?.recordedValue ?: 0.0
                                        append(" · ${cur.toInt()}/${habit.targetValue.toInt()} ${habit.unit}")
                                    }
                                    append(" · ${stats.currentStreak}d · ${stats.completionRatePercent}%")
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (fraction > 0f && !isDone) {
                                    Spacer(modifier = Modifier.height(7.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.5.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = colors.accent,
                                        trackColor = colors.surfaceMuted
                                    )
                                }
                            }

                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "Habit options", tint = colors.textTertiary)
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (!showArchived) {
                                        DropdownMenuItem(
                                            text = { Text("Skip today intentionally") },
                                            onClick = {
                                                menuExpanded = false
                                                onSetExplicitState(habit, todayIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Edit") },
                                            onClick = {
                                                menuExpanded = false
                                                editingHabit = habit
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Duplicate") },
                                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                menuExpanded = false
                                                onDuplicateHabit(habit)
                                            }
                                        )
                                        if (selectedCategory == null && searchQuery.isBlank() && index > 0) {
                                            DropdownMenuItem(
                                                text = { Text("Move Up") },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    val ids = activeHabits.map { it.id }.toMutableList()
                                                    val id = ids.removeAt(index)
                                                    ids.add(index - 1, id)
                                                    onReorderHabits(ids)
                                                }
                                            )
                                        }
                                        if (selectedCategory == null && searchQuery.isBlank() && index < activeHabits.lastIndex) {
                                            DropdownMenuItem(
                                                text = { Text("Move Down") },
                                                leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    val ids = activeHabits.map { it.id }.toMutableList()
                                                    val id = ids.removeAt(index)
                                                    ids.add(index + 1, id)
                                                    onReorderHabits(ids)
                                                }
                                            )
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (showArchived) "Restore" else "Archive") },
                                        leadingIcon = {
                                            Icon(
                                                if (showArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onArchiveHabit(habit.id, !showArchived)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = colors.danger) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.danger) },
                                        onClick = {
                                            menuExpanded = false
                                            deleteConfirmHabit = habit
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

    if (showCreateSheet || editingHabit != null) {
        HabitEditorSheet(
            initial = editingHabit,
            goals = goals,
            onDismiss = {
                showCreateSheet = false
                editingHabit = null
            },
            onSave = { saved ->
                onSaveHabit(saved)
                showCreateSheet = false
                editingHabit = null
            }
        )
    }

    numericDialogHabit?.let { habit ->
        val existing = logsByHabit[habit.id]?.firstOrNull { it.dateIso == todayIso }?.recordedValue ?: 0.0
        NumericHabitLogDialog(
            habit = habit,
            currentValue = existing,
            onDismiss = { numericDialogHabit = null },
            onSave = { value ->
                onLogHabitValue(habit, todayIso, value)
                numericDialogHabit = null
            }
        )
    }

    deleteConfirmHabit?.let { habit ->
        ExecutingConfirmDialog(
            title = "Delete Habit?",
            message = "Deleting \"${habit.name}\" permanently removes its completion history. Archive instead if you want to keep your stats.",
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
fun NumericHabitLogDialog(
    habit: HabitEntity,
    currentValue: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val colors = ExecutingTheme.colors
    var valueText by remember { mutableStateOf(if (currentValue > 0.0) currentValue.toInt().toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        containerColor = colors.surfaceElevated,
        title = { Text(habit.name, color = colors.textPrimary, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Target: ${habit.targetValue.toInt()} ${habit.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Progress (${habit.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val step = if (habit.type == HabitType.DURATION) 15 else 1
                    OutlinedButton(
                        onClick = {
                            val cur = valueText.toDoubleOrNull() ?: 0.0
                            valueText = (cur + step).toInt().toString()
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text("+$step ${habit.unit}", color = colors.textPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            valueText = habit.targetValue.toInt().toString()
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text("Complete (${habit.targetValue.toInt()})", color = colors.accent)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(valueText.toDoubleOrNull() ?: 0.0) },
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        }
    )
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
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Discipline") }
    var type by remember { mutableStateOf(initial?.type ?: HabitType.BOOLEAN) }
    var targetStr by remember { mutableStateOf((initial?.targetValue ?: 1.0).toInt().toString()) }
    var unit by remember { mutableStateOf(initial?.unit ?: if (type == HabitType.DURATION) "min" else "") }
    var scheduleType by remember { mutableStateOf(initial?.scheduleType ?: ScheduleType.DAILY) }
    var weekdaysMask by remember { mutableIntStateOf(initial?.scheduleDaysMask ?: 0b1111111) }
    var restMask by remember { mutableIntStateOf(initial?.restDaysMask ?: 0) }
    var intervalStr by remember { mutableStateOf((initial?.intervalDays ?: 2).toString()) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: false) }
    var reminderHour by remember { mutableIntStateOf((initial?.reminderTimeMinutes ?: (9 * 60)) / 60) }
    var reminderMin by remember { mutableIntStateOf((initial?.reminderTimeMinutes ?: (9 * 60)) % 60) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var linkedGoalId by remember { mutableStateOf(initial?.linkedGoalId) }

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
                text = if (initial == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Habit Name") },
                placeholder = { Text("e.g., Read 20 pages") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            ExecutingHairlineDivider()
            Text("HABIT TYPE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitType.entries.forEach { t ->
                    ExecutingPillChip(
                        label = t.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = type == t,
                        onClick = {
                            type = t
                            if (t == HabitType.DURATION && unit.isBlank()) unit = "min"
                            if (t == HabitType.DURATION && (targetStr.toIntOrNull() ?: 1) <= 1) targetStr = "30"
                        }
                    )
                }
            }

            if (type == HabitType.NUMERICAL || type == HabitType.DURATION) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetStr,
                        onValueChange = { targetStr = it },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit (pages, min, L)") },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            ExecutingHairlineDivider()
            Text("SCHEDULE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ScheduleType.DAILY to "Daily",
                    ScheduleType.SELECTED_WEEKDAYS to "Weekdays",
                    ScheduleType.EVERY_N_DAYS to "Every N Days",
                    ScheduleType.WEEKLY_FREQUENCY to "Weekly Goal"
                ).forEach { (st, lbl) ->
                    ExecutingPillChip(label = lbl, selected = scheduleType == st, onClick = { scheduleType = st })
                }
            }

            if (scheduleType == ScheduleType.SELECTED_WEEKDAYS) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        val active = HabitScheduleEngine.isDayInMask(weekdaysMask, d)
                        ExecutingPillChip(
                            label = d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            selected = active,
                            onClick = {
                                val bit = HabitScheduleEngine.dayBit(d)
                                weekdaysMask = weekdaysMask xor bit
                            }
                        )
                    }
                }
            } else if (scheduleType == ScheduleType.EVERY_N_DAYS) {
                OutlinedTextField(
                    value = intervalStr,
                    onValueChange = { intervalStr = it },
                    label = { Text("Repeat every N days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text("REST DAYS (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { d ->
                    val isRest = HabitScheduleEngine.isDayInMask(restMask, d)
                    ExecutingPillChip(
                        label = d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        selected = isRest,
                        onClick = { restMask = restMask xor HabitScheduleEngine.dayBit(d) }
                    )
                }
            }

            ExecutingHairlineDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily Reminder", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (reminderEnabled) {
                        Text("%02d:%02d".format(reminderHour, reminderMin), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    }
                }
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
            if (reminderEnabled) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { reminderHour = (reminderHour + 1) % 24 }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                        Text("Hour: %02d".format(reminderHour), color = colors.textPrimary)
                    }
                    OutlinedButton(onClick = { reminderMin = (reminderMin + 15) % 60 }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                        Text("Min: %02d".format(reminderMin), color = colors.textPrimary)
                    }
                }
            }

            if (goals.isNotEmpty()) {
                Text("LINK GOAL (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExecutingPillChip(label = "None", selected = linkedGoalId == null, onClick = { linkedGoalId = null })
                    goals.forEach { g ->
                        ExecutingPillChip(
                            label = g.goal.title,
                            selected = linkedGoalId == g.goal.id,
                            onClick = { linkedGoalId = g.goal.id }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / cues") },
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) return@Button
                    val target = when (type) {
                        HabitType.BOOLEAN, HabitType.AVOIDANCE -> 1.0
                        HabitType.NUMERICAL, HabitType.DURATION -> (targetStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
                    }
                    onSave(
                        (initial ?: HabitEntity(name = trimmed, startDateIso = LocalDate.now().toString())).copy(
                            name = trimmed,
                            description = description.trim(),
                            category = category.trim().ifBlank { "Discipline" },
                            type = type,
                            targetValue = target,
                            unit = unit.trim(),
                            scheduleType = scheduleType,
                            scheduleDaysMask = if (weekdaysMask == 0) 0b1111111 else weekdaysMask,
                            restDaysMask = restMask,
                            intervalDays = (intervalStr.toIntOrNull() ?: 2).coerceAtLeast(1),
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderHour * 60 + reminderMin else null,
                            linkedGoalId = linkedGoalId,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text("Save Habit", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

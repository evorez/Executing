package `in`.evorez.executing.ui.screens.habits

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoutinesScreen(
    routines: List<RoutineWithHabits>,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onBack: () -> Unit,
    onSaveRoutine: (RoutineEntity, List<Long>) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val liteMode = LocalAppSettings.current.liteMode
    val phase4Actions = LocalPhase4Actions.current
    val bottomClearance = LocalExecutingBottomClearance.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val logsToday = remember(allLogs, todayIso) { allLogs.filter { it.dateIso == todayIso } }
    val logsTodayByHabit = remember(logsToday) { logsToday.associateBy { it.habitId } }

    var editingRoutine by remember { mutableStateOf<RoutineWithHabits?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var runningRoutine by remember { mutableStateOf<RoutineWithHabits?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Routines",
            subtitle = "Sequential task stacks",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreate = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create Routine", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (routines.isEmpty()) {
                item {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Repeat,
                        title = "No routines created yet",
                        message = "Group existing tasks into Morning, Deep Work, or Evening stacks without creating duplicate records.",
                        actionLabel = "Create Routine",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(routines, key = { it.routine.id }) { rwh ->
                    val (done, total) = AnalyticsCalculator.routineCompletionToday(rwh, logsToday)
                    val pct = if (total == 0) 0f else done.toFloat() / total
                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rwh.routine.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    text = "$done of $total steps complete today",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { phase4Actions?.launchFocusForRoutine?.invoke(rwh) },
                                    enabled = rwh.habits.isNotEmpty() && phase4Actions != null
                                ) {
                                    Icon(Icons.Outlined.Timer, contentDescription = "Focus Routine", tint = colors.accent)
                                }
                                IconButton(onClick = { runningRoutine = rwh }, enabled = rwh.habits.isNotEmpty()) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = "Run Routine", tint = colors.accent)
                                }
                                IconButton(onClick = { editingRoutine = rwh }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Routine", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { onDeleteRoutine(rwh.routine.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Routine", tint = colors.danger)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                            color = colors.accent,
                            trackColor = colors.surfaceMuted
                        )
                        if (rwh.habits.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            rwh.habits.forEachIndexed { idx, h ->
                                if (idx > 0) {
                                    ExecutingHairlineDivider(indentStart = 28.dp, modifier = Modifier.padding(vertical = 4.dp))
                                }
                                val logState = logsTodayByHabit[h.id]?.state
                                val completed = logState == HabitDayState.COMPLETED
                                val skipped = logState == HabitDayState.INTENTIONALLY_SKIPPED
                                ExecutingSwipeActionRow(
                                    enabled = true,
                                    isCompleted = completed,
                                    isSkipped = skipped,
                                    shape = RoundedCornerShape(10.dp),
                                    liteMode = liteMode,
                                    reduceMotion = reducedMotion,
                                    onSwipeComplete = {
                                        if (phase4Actions != null) {
                                            phase4Actions.swipeCompleteHabit(h, todayIso)
                                        } else if (!completed) {
                                            onToggleHabit(h)
                                        }
                                    },
                                    onSwipeSkip = if (phase4Actions != null) {
                                        { phase4Actions.swipeSkipHabit(h, todayIso) }
                                    } else {
                                        null
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { onToggleHabit(h) },
                                                onLongClick = {
                                                    phase4Actions?.openQuickLogForHabit(h, todayIso)
                                                }
                                            )
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "0${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colors.textTertiary,
                                            modifier = Modifier.width(24.dp)
                                        )
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = when {
                                                completed -> colors.success
                                                skipped -> colors.skipped
                                                else -> colors.textTertiary
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (skipped) "${h.name} · Skipped" else h.name,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = if (completed || skipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (completed || skipped) colors.textTertiary else colors.textPrimary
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

    if (showCreate || editingRoutine != null) {
        RoutineEditorSheet(
            initial = editingRoutine,
            allHabits = activeHabits,
            onDismiss = {
                showCreate = false
                editingRoutine = null
            },
            onSave = { routine, habitIds ->
                onSaveRoutine(routine, habitIds)
                showCreate = false
                editingRoutine = null
            }
        )
    }

    runningRoutine?.let { rwh ->
        SequentialRoutineRunnerSheet(
            routine = rwh,
            logsToday = logsTodayByHabit,
            onToggleHabit = onToggleHabit,
            onFocusStep = { h ->
                runningRoutine = null
                val curVal = logsTodayByHabit[h.id]?.recordedValue ?: 0.0
                phase4Actions?.launchFocusForHabit?.invoke(h, curVal)
            },
            onDismiss = { runningRoutine = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineEditorSheet(
    initial: RoutineWithHabits?,
    allHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (RoutineEntity, List<Long>) -> Unit
) {
    val colors = ExecutingTheme.colors
    var name by remember { mutableStateOf(initial?.routine?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.routine?.description.orEmpty()) }
    var sequential by remember { mutableStateOf(initial?.routine?.sequentialExecution ?: true) }
    val selectedIds = remember {
        mutableStateListOf<Long>().apply {
            addAll(initial?.habits?.map { it.id }.orEmpty())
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
            Text(if (initial == null) "New Routine" else "Edit Routine", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Routine Name") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sequential Step Runner", color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = sequential, onCheckedChange = { sequential = it })
            }
            ExecutingHairlineDivider()
            Text("SELECT TASKS (LINKED)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            allHabits.forEach { h ->
                val checked = h.id in selectedIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { if (checked) selectedIds.remove(h.id) else selectedIds.add(h.id) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { if (checked) selectedIds.remove(h.id) else selectedIds.add(h.id) })
                    Text(h.name, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val r = (initial?.routine ?: RoutineEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim(),
                        sequentialExecution = sequential
                    )
                    onSave(r, selectedIds.toList())
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text("Save Routine")
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SequentialRoutineRunnerSheet(
    routine: RoutineWithHabits,
    logsToday: Map<Long, HabitLogEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onFocusStep: (HabitEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var stepIndex by remember { mutableIntStateOf(0) }
    val habits = routine.habits
    val current = habits.getOrNull(stepIndex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(routine.routine.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.accent)
            if (current == null) {
                Text("Routine complete!", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text("Done") }
            } else {
                val isDone = logsToday[current.id]?.state == HabitDayState.COMPLETED
                Text("Step ${stepIndex + 1} of ${habits.size}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Text(current.name, style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                if (current.description.isNotBlank()) {
                    Text(current.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (!isDone) onToggleHabit(current)
                            if (stepIndex < habits.lastIndex) stepIndex++ else onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(if (isDone) "Next" else "Complete & Next")
                    }
                    OutlinedButton(
                        onClick = { onFocusStep(current) },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = "Focus Step", tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { if (stepIndex < habits.lastIndex) stepIndex++ else onDismiss() },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text("Skip Step", color = colors.textSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

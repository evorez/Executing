package `in`.evorez.executing.ui.screens.planner

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    goals: List<GoalWithMilestones>,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    onBack: () -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onSaveGoal: (GoalEntity, List<String>?) -> Unit
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Goals",
            subtitle = "Connect ambitions to daily execution",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreate = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_create_goal), tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.Flag,
                        title = "Define a meaningful goal",
                        message = "Create short-term, monthly, or long-term goals with milestones and linked daily tasks.",
                        actionLabel = "Create Goal",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(goals, key = { it.goal.id }) { gwm ->
                    val linkedTasks = tasks.filter { it.linkedGoalId == gwm.goal.id }
                    val linkedHabits = habits.filter { it.linkedGoalId == gwm.goal.id }
                    val pct = AnalyticsCalculator.computeGoalProgress(gwm, linkedTasks, linkedHabits, logs)
                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        onClick = { onOpenGoalDetail(gwm.goal.id) },
                        elevated = true
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gwm.goal.horizon.name.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(gwm.goal.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                            Text(
                                text = pct?.let { "${(it * 100).roundToInt()}%" } ?: "Active",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.accent
                            )
                        }
                        if (gwm.goal.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(gwm.goal.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (pct != null) {
                            val animatedPct by animateFloatAsState(
                                targetValue = pct.coerceIn(0f, 1f),
                                animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(ExecutingTheme.motionPolicy),
                                label = "goalProgress"
                            )
                            LinearProgressIndicator(
                                progress = { animatedPct },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp)),
                                color = colors.accent,
                                trackColor = colors.surfaceMuted
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(
                            text = "${gwm.milestones.size} milestones · ${linkedHabits.size} linked tasks · ${linkedTasks.size} priorities",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        GoalEditorSheet(
            onDismiss = { showCreate = false },
            onSave = { goal, milestones ->
                onSaveGoal(goal, milestones)
                showCreate = false
            }
        )
    }
}

@Composable
fun GoalDetailScreen(
    goalWithMilestones: GoalWithMilestones?,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    onBack: () -> Unit,
    onSaveGoal: (GoalEntity) -> Unit,
    onAddMilestone: (Long, String) -> Unit,
    onToggleMilestone: (MilestoneEntity) -> Unit,
    onDeleteMilestone: (Long) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onStartFocus: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    if (goalWithMilestones == null) {
        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
            ExecutingTopBar(title = "Goal Details", onBack = onBack)
        }
        return
    }
    val goal = goalWithMilestones.goal
    val linkedHabits = habits.filter { it.linkedGoalId == goal.id }
    val linkedTasks = tasks.filter { it.linkedGoalId == goal.id }
    val progress = AnalyticsCalculator.computeGoalProgress(goalWithMilestones, linkedTasks, linkedHabits, logs)

    var newMilestoneTitle by remember { mutableStateOf("") }
    var showProgressDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = goal.title,
            subtitle = goal.horizon.name.lowercase().replace('_', ' '),
            onBack = onBack,
            actions = {
                TextButton(onClick = onStartFocus) {
                    Text(stringResource(R.string.shortcut_focus_short), color = colors.accent)
                }
                IconButton(onClick = {
                    onDeleteGoal(goal.id)
                    onBack()
                }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_goal), tint = colors.danger)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.ui_progress), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text(
                            text = progress?.let { "${(it * 100).roundToInt()}%" } ?: "Active",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.accent
                        )
                    }
                    if (progress != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                            color = colors.accent,
                            trackColor = colors.surfaceMuted
                        )
                    }
                    if (goal.targetValue != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} ${goal.unit}", color = colors.textSecondary)
                            OutlinedButton(onClick = { showProgressDialog = true }, shape = RoundedCornerShape(ExecutingRadii.pill)) {
                                Text(stringResource(R.string.ui_update), color = colors.textPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSaveGoal(
                                goal.copy(
                                    isCompleted = !goal.isCompleted,
                                    completedAtMillis = if (!goal.isCompleted) System.currentTimeMillis() else null
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (goal.isCompleted) colors.surfaceMuted else colors.textPrimary,
                            contentColor = if (goal.isCompleted) colors.textPrimary else colors.background
                        ),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(if (goal.isCompleted) "Reopen Goal" else "Mark Goal Complete")
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_milestones), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(8.dp))
                    goalWithMilestones.milestones.forEachIndexed { idx, m ->
                        if (idx > 0) ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMilestone(m) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (m.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (m.isCompleted) colors.success else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (m.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (m.isCompleted) colors.textTertiary else colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteMilestone(m.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove), tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMilestoneTitle,
                            onValueChange = { newMilestoneTitle = it },
                            placeholder = { Text(stringResource(R.string.ui_add_milestone)) },
                            singleLine = true,
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newMilestoneTitle.isNotBlank()) {
                                    onAddMilestone(goal.id, newMilestoneTitle)
                                    newMilestoneTitle = ""
                                }
                            },
                            enabled = newMilestoneTitle.isNotBlank(),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                        ) { Text(stringResource(R.string.a11y_add)) }
                    }
                }
            }

            item {
                ExecutingCard(recessed = true) {
                    Text("LINKED DAILY TASKS (${linkedHabits.size})", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (linkedHabits.isEmpty()) {
                        Text(stringResource(R.string.ui_link_tasks_to_this_goal_inside_the_task_editor), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        linkedHabits.forEach { h ->
                            Text("· ${h.name}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showProgressDialog) {
        var valStr by remember { mutableStateOf(goal.currentValue.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showProgressDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text(stringResource(R.string.ui_update_goal_progress), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = valStr,
                    onValueChange = { valStr = it },
                    label = { Text("Current (${goal.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveGoal(goal.copy(currentValue = valStr.toDoubleOrNull() ?: goal.currentValue))
                        showProgressDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text(stringResource(R.string.ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showProgressDialog = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalEditorSheet(
    onDismiss: () -> Unit,
    onSave: (GoalEntity, List<String>) -> Unit
) {
    val colors = ExecutingTheme.colors
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var horizon by remember { mutableStateOf(GoalHorizon.MONTHLY) }
    var targetValueStr by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var milestoneLines by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.ui_new_goal), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.ui_goal_title)) }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(stringResource(R.string.ui_why_this_matters)) }, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors(), modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalHorizon.entries.forEach { h ->
                    ExecutingPillChip(
                        label = h.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                        selected = horizon == h,
                        onClick = { horizon = h }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = targetValueStr,
                    onValueChange = { targetValueStr = it },
                    label = { Text(stringResource(R.string.ui_numeric_target_opt)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text(stringResource(R.string.ui_unit)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = milestoneLines,
                onValueChange = { milestoneLines = it },
                label = { Text(stringResource(R.string.ui_milestones_one_per_line)) },
                minLines = 2,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val goal = GoalEntity(
                        title = title.trim(),
                        description = description.trim(),
                        horizon = horizon,
                        targetValue = targetValueStr.toDoubleOrNull(),
                        unit = unit.trim()
                    )
                    val milestones = milestoneLines.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(goal, milestones)
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text(stringResource(R.string.a11y_create_goal))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

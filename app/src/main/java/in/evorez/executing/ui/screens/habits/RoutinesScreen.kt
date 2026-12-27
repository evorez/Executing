package `in`.evorez.executing.ui.screens.habits

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Stop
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.GuidedRoutineSessionState
import `in`.evorez.executing.domain.engine.formatDurationClock
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.platform.haptics.ExecutingSoundEngine
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingSwipeActionRow
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoutinesScreen(
    routines: List<RoutineWithHabits>,
    routineCrossRefs: List<RoutineHabitCrossRef> = emptyList(),
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onBack: () -> Unit,
    onSaveRoutine: (RoutineEntity, List<Long>) -> Unit,
    onSaveRoutineWithSteps: ((RoutineEntity, List<RoutineHabitCrossRef>) -> Unit)? = null,
    onDeleteRoutine: (Long) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onStartGuidedRoutine: ((RoutineWithHabits) -> Unit)? = null,
    onPauseGuidedRoutine: (() -> Unit)? = null,
    onResumeGuidedRoutine: (() -> Unit)? = null,
    onCompleteGuidedStep: (() -> Unit)? = null,
    onSkipGuidedStep: (() -> Unit)? = null,
    onPreviousGuidedStep: (() -> Unit)? = null,
    onAddGuidedExtraTime: ((Int) -> Unit)? = null,
    onTickGuidedRoutine: (() -> Unit)? = null,
    onStopGuidedRoutine: (() -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val reducedMotion = ExecutingTheme.reduceMotion
    val settings = LocalAppSettings.current
    val liteMode = settings.liteMode
    val phase4Actions = LocalPhase4Actions.current
    val bottomClearance = LocalExecutingBottomClearance.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val logsToday = remember(allLogs, todayIso) { allLogs.filter { it.dateIso == todayIso } }
    val logsTodayByHabit = remember(logsToday) { logsToday.associateBy { it.habitId } }

    var editingRoutine by remember { mutableStateOf<RoutineWithHabits?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var runningChecklistRoutine by remember { mutableStateOf<RoutineWithHabits?>(null) }
    var showGuidedSheet by remember { mutableStateOf(false) }

    val activeGuidedState = remember(settings.guidedRoutineStateJson) {
        GuidedRoutineEngine.decodeState(settings.guidedRoutineStateJson)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Routines",
            subtitle = "Checklist & guided stacks",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreate = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_create_routine), tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeGuidedState != null && activeGuidedState.phase != GuidedRoutinePhase.IDLE) {
                item(key = "guided_recovery_banner") {
                    ExecutingCard(elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeGuidedState.phase == GuidedRoutinePhase.COMPLETED) {
                                        "GUIDED SUMMARY"
                                    } else {
                                        "ACTIVE GUIDED ROUTINE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Text(
                                    text = activeGuidedState.routineName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Step ${activeGuidedState.currentStepIndex + 1} of ${activeGuidedState.steps.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onStopGuidedRoutine?.invoke() },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text(stringResource(R.string.ui_stop), color = colors.textSecondary)
                                }
                                Button(
                                    onClick = { showGuidedSheet = true },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    )
                                ) {
                                    Text(if (activeGuidedState.phase == GuidedRoutinePhase.PAUSED_STEP) "Resume" else "Open")
                                }
                            }
                        }
                    }
                }
            }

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
                    val refsForRoutine = remember(routineCrossRefs, rwh.routine.id) {
                        routineCrossRefs.filter { it.routineId == rwh.routine.id }.associateBy { it.habitId }
                    }
                    val orderedHabits = remember(rwh.habits, refsForRoutine) {
                        rwh.habits.sortedBy { refsForRoutine[it.id]?.orderIndex ?: Int.MAX_VALUE }
                    }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(rwh.routine.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    if (rwh.routine.guidedModeEnabled) {
                                        Surface(
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            color = colors.accentSoft
                                        ) {
                                            Text(stringResource(R.string.ui_guided),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "$done of $total steps complete today",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { phase4Actions?.launchFocusForRoutine?.invoke(rwh) },
                                    enabled = orderedHabits.isNotEmpty() && phase4Actions != null
                                ) {
                                    Icon(Icons.Outlined.Timer, contentDescription = stringResource(R.string.a11y_focus_routine), tint = colors.accent)
                                }
                                IconButton(
                                    onClick = {
                                        if (rwh.routine.guidedModeEnabled && onStartGuidedRoutine != null) {
                                            onStartGuidedRoutine(rwh)
                                            showGuidedSheet = true
                                        } else {
                                            runningChecklistRoutine = rwh.copy(habits = orderedHabits)
                                        }
                                    },
                                    enabled = orderedHabits.isNotEmpty()
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.a11y_run_routine), tint = colors.accent)
                                }
                                IconButton(onClick = { editingRoutine = rwh }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_routine), tint = colors.textSecondary)
                                }
                                IconButton(onClick = { onDeleteRoutine(rwh.routine.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_routine), tint = colors.danger)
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
                        if (orderedHabits.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            orderedHabits.forEachIndexed { idx, h ->
                                if (idx > 0) {
                                    ExecutingHairlineDivider(indentStart = 28.dp, modifier = Modifier.padding(vertical = 4.dp))
                                }
                                val ref = refsForRoutine[h.id]
                                val stepDurLabel = if (rwh.routine.guidedModeEnabled && ref?.isTimedStep == true && (ref.stepDurationSeconds ?: 0) > 0) {
                                    " · ${((ref.stepDurationSeconds ?: 60) / 60).coerceAtLeast(1)}m"
                                } else {
                                    ""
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
                                        TaskIconTile(
                                            iconKey = h.iconKey,
                                            category = h.category,
                                            habitName = h.name,
                                            emoji = h.emoji,
                                            colorKey = h.colorKey,
                                            customColorHex = h.customColorHex,
                                            isCompleted = completed,
                                            size = 24.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = buildString {
                                                append(h.name)
                                                if (skipped) append(" · Skipped")
                                                else append(stepDurLabel)
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = if (completed || skipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (completed || skipped) colors.textTertiary else colors.textPrimary,
                                            modifier = Modifier.weight(1f)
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
        val initRefs = remember(editingRoutine, routineCrossRefs) {
            editingRoutine?.let { rwh ->
                routineCrossRefs.filter { it.routineId == rwh.routine.id }.associateBy { it.habitId }
            }.orEmpty()
        }
        RoutineEditorSheet(
            initial = editingRoutine,
            initialRefs = initRefs,
            allHabits = activeHabits,
            onDismiss = {
                showCreate = false
                editingRoutine = null
            },
            onSave = { routine, steps ->
                if (onSaveRoutineWithSteps != null) {
                    onSaveRoutineWithSteps(routine, steps)
                } else {
                    onSaveRoutine(routine, steps.map { it.habitId })
                }
                showCreate = false
                editingRoutine = null
            }
        )
    }

    runningChecklistRoutine?.let { rwh ->
        SequentialRoutineRunnerSheet(
            routine = rwh,
            logsToday = logsTodayByHabit,
            onToggleHabit = onToggleHabit,
            onFocusStep = { h ->
                runningChecklistRoutine = null
                val curVal = logsTodayByHabit[h.id]?.recordedValue ?: 0.0
                phase4Actions?.launchFocusForHabit?.invoke(h, curVal)
            },
            onDismiss = { runningChecklistRoutine = null }
        )
    }

    if (showGuidedSheet && activeGuidedState != null && activeGuidedState.phase != GuidedRoutinePhase.IDLE) {
        GuidedRoutineRunnerSheet(
            state = activeGuidedState,
            onPause = { onPauseGuidedRoutine?.invoke() },
            onResume = { onResumeGuidedRoutine?.invoke() },
            onCompleteStep = { onCompleteGuidedStep?.invoke() },
            onSkipStep = { onSkipGuidedStep?.invoke() },
            onPreviousStep = { onPreviousGuidedStep?.invoke() },
            onAddExtraMinute = { onAddGuidedExtraTime?.invoke(60) },
            onTick = { onTickGuidedRoutine?.invoke() },
            onStop = {
                onStopGuidedRoutine?.invoke()
                showGuidedSheet = false
            },
            onDismiss = { showGuidedSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineEditorSheet(
    initial: RoutineWithHabits?,
    initialRefs: Map<Long, RoutineHabitCrossRef>,
    allHabits: List<HabitEntity>,
    onDismiss: () -> Unit,
    onSave: (RoutineEntity, List<RoutineHabitCrossRef>) -> Unit
) {
    val colors = ExecutingTheme.colors
    var name by remember { mutableStateOf(initial?.routine?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.routine?.description.orEmpty()) }
    var sequential by remember { mutableStateOf(initial?.routine?.sequentialExecution ?: true) }
    var guidedMode by remember { mutableStateOf(initial?.routine?.guidedModeEnabled ?: false) }
    var autoNext by remember { mutableStateOf(initial?.routine?.autoNextStep ?: true) }
    var transitionCountdownSec by remember { mutableIntStateOf(initial?.routine?.transitionCountdownSeconds ?: 3) }
    var stepSound by remember { mutableStateOf(initial?.routine?.stepSoundEnabled ?: true) }
    var stepHaptics by remember { mutableStateOf(initial?.routine?.stepHapticsEnabled ?: true) }

    val selectedIds = remember {
        mutableStateListOf<Long>().apply {
            val ordered = initial?.habits.orEmpty().sortedBy { initialRefs[it.id]?.orderIndex ?: Int.MAX_VALUE }
            addAll(ordered.map { it.id })
        }
    }
    val stepTimedMap = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            allHabits.forEach { h ->
                val ref = initialRefs[h.id]
                put(h.id, ref?.isTimedStep ?: (h.type == `in`.evorez.executing.domain.model.HabitType.DURATION))
            }
        }
    }
    val stepMinutesMap = remember {
        mutableStateMapOf<Long, Int>().apply {
            allHabits.forEach { h ->
                val ref = initialRefs[h.id]
                val mins = ((ref?.stepDurationSeconds ?: (h.durationMinutes * 60)) / 60).coerceIn(1, 180)
                put(h.id, mins)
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (initial == null) "New Routine" else "Edit Routine", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.ui_routine_name)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.ui_description)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ui_sequential_step_runner), color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = sequential, onCheckedChange = { sequential = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ui_guided_timer_mode), color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = guidedMode, onCheckedChange = { guidedMode = it })
            }
            if (guidedMode) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_auto_advance_next_step), color = colors.textPrimary, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = autoNext, onCheckedChange = { autoNext = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_countdown), color = colors.textSecondary, style = MaterialTheme.typography.bodySmall)
                    listOf(0, 3, 5).forEach { sec ->
                        ExecutingPillChip(
                            label = if (sec == 0) "Off" else "${sec}s",
                            selected = transitionCountdownSec == sec,
                            onClick = { transitionCountdownSec = sec }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_step_haptics), color = colors.textPrimary, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = stepHaptics, onCheckedChange = { stepHaptics = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.ui_step_completion_sound), color = colors.textPrimary, style = MaterialTheme.typography.bodySmall)
                    Switch(checked = stepSound, onCheckedChange = { stepSound = it })
                }
            }
            ExecutingHairlineDivider()
            Text(stringResource(R.string.ui_select_tasks_linked), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            allHabits.forEach { h ->
                val checked = h.id in selectedIds
                val isTimed = stepTimedMap[h.id] ?: false
                val mins = stepMinutesMap[h.id] ?: h.durationMinutes.coerceAtLeast(1)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { if (checked) selectedIds.remove(h.id) else selectedIds.add(h.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { if (checked) selectedIds.remove(h.id) else selectedIds.add(h.id) })
                        TaskIconTile(
                            iconKey = h.iconKey,
                            category = h.category,
                            habitName = h.name,
                            emoji = h.emoji,
                            colorKey = h.colorKey,
                            customColorHex = h.customColorHex,
                            size = 24.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(h.name, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                    if (checked && guidedMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 40.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExecutingPillChip(
                                label = if (isTimed) "Timed" else "Manual",
                                selected = isTimed,
                                onClick = { stepTimedMap[h.id] = !isTimed }
                            )
                            if (isTimed) {
                                OutlinedButton(
                                    onClick = { stepMinutesMap[h.id] = (mins - 1).coerceAtLeast(1) },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("-", color = colors.textPrimary) }
                                Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                OutlinedButton(
                                    onClick = { stepMinutesMap[h.id] = (mins + 1).coerceAtMost(180) },
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("+", color = colors.textPrimary) }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val r = (initial?.routine ?: RoutineEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim(),
                        sequentialExecution = sequential,
                        guidedModeEnabled = guidedMode,
                        autoNextStep = autoNext,
                        transitionCountdownSeconds = transitionCountdownSec,
                        stepSoundEnabled = stepSound,
                        stepHapticsEnabled = stepHaptics
                    )
                    val stepRefs = selectedIds.distinct().mapIndexed { idx, hid ->
                        val isTimed = stepTimedMap[hid] ?: false
                        val mins = (stepMinutesMap[hid] ?: 5).coerceIn(1, 180)
                        RoutineHabitCrossRef(
                            routineId = r.id,
                            habitId = hid,
                            orderIndex = idx,
                            isTimedStep = isTimed,
                            stepDurationSeconds = if (isTimed) mins * 60 else null
                        )
                    }
                    onSave(r, stepRefs)
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
            ) {
                Text(stringResource(R.string.ui_save_routine))
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuidedRoutineRunnerSheet(
    state: GuidedRoutineSessionState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCompleteStep: () -> Unit,
    onSkipStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onAddExtraMinute: () -> Unit,
    onTick: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    var nowRt by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.phase, state.currentStepIndex) {
        while (state.phase == GuidedRoutinePhase.RUNNING_STEP || state.phase == GuidedRoutinePhase.TRANSITION_COUNTDOWN) {
            onTick()
            nowRt++
            delay(500L)
        }
    }

    val curRt = remember(nowRt, state) { SystemClock.elapsedRealtime() }
    val curWall = remember(nowRt, state) { System.currentTimeMillis() }
    val step = state.currentStep
    val overallPct = GuidedRoutineEngine.overallProgress(state)
    val etaSeconds = GuidedRoutineEngine.remainingEstimatedDurationSeconds(state, curRt, curWall)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(state.routineName.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                if (state.phase != GuidedRoutinePhase.COMPLETED && etaSeconds > 0) {
                    Text(
                        text = "${formatDurationClock(etaSeconds)} left",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { overallPct },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                color = colors.accent,
                trackColor = colors.surfaceMuted
            )

            when {
                state.phase == GuidedRoutinePhase.COMPLETED || step == null -> {
                    Text(stringResource(R.string.ui_routine_complete), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text(
                        text = "${state.completedHabitIds.size} completed · ${state.skippedHabitIds.size} skipped · ${formatDurationClock(state.totalActiveDurationSeconds)} active",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                    Button(
                        onClick = onStop,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                    ) {
                        Text(stringResource(R.string.ui_finish))
                    }
                }
                state.phase == GuidedRoutinePhase.TRANSITION_COUNTDOWN -> {
                    val transSec = GuidedRoutineEngine.transitionRemainingSeconds(state, curRt, curWall)
                    Text(stringResource(R.string.ui_up_next), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text(state.nextStep?.title.orEmpty(), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    Text("Starting in ${transSec}s", style = MaterialTheme.typography.titleLarge, color = colors.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) { Text(stringResource(R.string.a11y_pause), color = colors.textPrimary) }
                        OutlinedButton(
                            onClick = onStop,
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) { Text(stringResource(R.string.ui_stop), color = colors.danger) }
                    }
                }
                else -> {
                    val stepProgress = GuidedRoutineEngine.currentStepProgress(state, curRt, curWall)
                    val remainingSec = GuidedRoutineEngine.currentStepRemainingSeconds(state, curRt, curWall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = stepProgress,
                            centerLabel = if (step.isTimed) formatDurationClock(remainingSec) else "Manual",
                            size = 76.dp,
                            strokeWidth = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Step ${state.currentStepIndex + 1} of ${state.steps.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Text(step.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            if (step.description.isNotBlank()) {
                                Text(step.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }

                    if (state.nextStep != null) {
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            color = colors.surface,
                            border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Next: ${state.nextStep?.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = onPreviousStep,
                            enabled = state.currentStepIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = stringResource(R.string.a11y_previous_step), tint = colors.textPrimary)
                        }
                        if (state.phase == GuidedRoutinePhase.PAUSED_STEP) {
                            OutlinedButton(
                                onClick = onResume,
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.a11y_resume), tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            OutlinedButton(
                                onClick = onPause,
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = stringResource(R.string.a11y_pause), tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (step.isTimed) {
                            OutlinedButton(
                                onClick = onAddExtraMinute,
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) { Text("+1m", color = colors.textPrimary) }
                        }
                        Button(
                            onClick = {
                                if (state.stepHapticsEnabled) haptics.habitComplete()
                                if (state.stepSoundEnabled) ExecutingSoundEngine.playComplete(context, true)
                                onCompleteStep()
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                        ) {
                            Text(stringResource(R.string.ui_complete))
                        }
                        IconButton(onClick = onSkipStep) {
                            Icon(Icons.Outlined.SkipNext, contentDescription = stringResource(R.string.a11y_skip_step), tint = colors.textSecondary)
                        }
                        IconButton(onClick = onStop) {
                            Icon(Icons.Outlined.Stop, contentDescription = stringResource(R.string.a11y_stop_routine), tint = colors.danger)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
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
                Text(stringResource(R.string.ui_routine_complete_2), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text(stringResource(R.string.a11y_done)) }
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
                        Icon(Icons.Outlined.Timer, contentDescription = stringResource(R.string.a11y_focus_step), tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { if (stepIndex < habits.lastIndex) stepIndex++ else onDismiss() },
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(stringResource(R.string.ui_skip_step), color = colors.textSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

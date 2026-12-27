package `in`.evorez.executing.ui.screens.habits

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.components.TaskIconTile
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.sharedTaskBounds
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@Composable
fun HabitDetailScreen(
    habit: HabitEntity?,
    logs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    onBack: () -> Unit,
    onToggleDate: (HabitEntity, String) -> Unit,
    onLogValueDate: (HabitEntity, String, Double) -> Unit,
    onSetExplicitState: (HabitEntity, String, HabitDayState) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onArchive: (Long, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    commitments: List<CommitmentChallengeEntity> = emptyList(),
    onCompleteCommitment: (CommitmentChallengeEntity) -> Unit = {},
    onRescheduleCommitment: (CommitmentChallengeEntity) -> Unit = {},
    onDismissCommitment: (CommitmentChallengeEntity) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    if (habit == null) {
        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
            ExecutingTopBar(title = "Task Details", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ui_task_not_found), color = colors.textSecondary)
            }
        }
        return
    }

    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val appSettings = ExecutingTheme.settings
    val habitProtectedDates = remember(
        habit.id,
        habit.streakProtectionEnabled,
        appSettings.streakProtectionHistoryJson,
        appSettings.streakRescuedDateIsos
    ) {
        if (!habit.streakProtectionEnabled) {
            emptySet()
        } else {
            StreakFreezeEngine.protectedDatesForHabit(
                habitId = habit.id,
                history = StreakFreezeEngine.decodeHistory(appSettings.streakProtectionHistoryJson),
                fallbackProtectedIsos = appSettings.streakRescuedDateIsos
            )
        }
    }
    val stats = remember(habit, logs, today, habitProtectedDates) {
        StreakCalculator.calculate(habit, logs, today, habitProtectedDates)
    }
    val logsByDate = remember(logs) { logs.associateBy { it.dateIso } }
    val todayState = HabitScheduleEngine.resolveDayState(habit, today, logsByDate[todayIso], today)
    val phase4Actions = LocalPhase4Actions.current

    var showEdit by remember { mutableStateOf(false) }
    var showNumericDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val last84Days = remember(today) {
        (83 downTo 0).map { today.minusDays(it.toLong()) }
    }

    val recent14Days = remember(today) {
        (0..13).map { today.minusDays(it.toLong()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = habit.name,
            subtitle = "${habit.category} · ${habit.scheduleType.name.lowercase().replace('_', ' ')}",
            onBack = onBack,
            titleModifier = Modifier.sharedTaskBounds("task_title_${habit.id}"),
            actions = {
                TaskIconTile(
                    iconKey = habit.iconKey,
                    category = habit.category,
                    emoji = habit.emoji,
                    colorKey = habit.colorKey,
                    customColorHex = habit.customColorHex,
                    isCompleted = todayState == HabitDayState.COMPLETED,
                    size = 34.dp,
                    habitName = habit.name
                )
                IconButton(onClick = { showEdit = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_task), tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        onArchive(habit.id, !habit.isArchived)
                        onBack()
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Outlined.Archive, contentDescription = stringResource(R.string.a11y_archive_task), tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_task), tint = colors.danger, modifier = Modifier.size(20.dp))
                }
            }
        )

        val bottomClearance = LocalExecutingBottomClearance.current
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "hero_stats") {
                ExecutingCard(
                    modifier = Modifier.sharedTaskBounds("task_card_${habit.id}"),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = stats.completionRatePercent / 100f,
                            centerLabel = "${stats.completionRatePercent}%",
                            centerSubLabel = "Rate",
                            size = 100.dp
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DetailMetric("CURRENT", "${stats.currentStreak}d")
                            Box(
                                modifier = Modifier
                                    .width(ExecutingBorders.hairline)
                                    .height(28.dp)
                                    .background(colors.borderSubtle)
                            )
                            DetailMetric("BEST", "${stats.longestStreak}d")
                            Box(
                                modifier = Modifier
                                    .width(ExecutingBorders.hairline)
                                    .height(28.dp)
                                    .background(colors.borderSubtle)
                            )
                            DetailMetric("DONE", "${stats.totalCompleted}/${stats.totalScheduled}")
                        }
                    }
                    if (habit.streakProtectionEnabled && appSettings.streakFreezeEnabled && habitProtectedDates.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Protected by Streak Freeze (${habitProtectedDates.size} day${if (habitProtectedDates.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onToggleDate(habit, todayIso) },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (todayState == HabitDayState.COMPLETED) colors.success else colors.textPrimary,
                                contentColor = if (todayState == HabitDayState.COMPLETED) colors.onAccent else colors.background
                            )
                        ) {
                            Text(if (todayState == HabitDayState.COMPLETED) "Completed Today" else "Complete Today")
                        }
                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                            OutlinedButton(
                                onClick = {
                                    if (phase4Actions != null) {
                                        phase4Actions.openQuickLogForHabit(habit, todayIso)
                                    } else {
                                        showNumericDialog = true
                                    }
                                },
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text(stringResource(R.string.ui_log))
                            }
                        }
                        if (habit.type == HabitType.DURATION && phase4Actions != null && todayState != HabitDayState.COMPLETED) {
                            OutlinedButton(
                                onClick = {
                                    val recorded = logsByDate[todayIso]?.recordedValue ?: 0.0
                                    phase4Actions.launchFocusForHabit(habit, recorded)
                                },
                                modifier = Modifier.height(46.dp),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text(stringResource(R.string.shortcut_focus_short), color = colors.accent)
                            }
                        }
                        OutlinedButton(
                            onClick = { onSetExplicitState(habit, todayIso, HabitDayState.INTENTIONALLY_SKIPPED) },
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text(stringResource(R.string.ui_skip_rest), color = colors.textSecondary)
                        }
                    }
                    if (habit.linkedTrackerId != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_linked_to_personal_tracker),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            Text(stringResource(R.string.ui_unlink),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.clickable {
                                    phase4Actions?.unlinkHabitFromTracker?.invoke(habit.id)
                                        ?: onSaveHabit(habit.copy(linkedTrackerId = null))
                                }
                            )
                        }
                    }
                }
            }

            val habitCommitments = commitments.filter { it.habitId == habit.id }
            val activeCommitments = habitCommitments.filter {
                it.status == CommitmentEngine.STATUS_ACTIVE || it.status == CommitmentEngine.STATUS_RESCHEDULED
            }
            if (activeCommitments.isNotEmpty()) {
                item(key = "active_commitments") {
                    ExecutingCard(elevated = true, accentBorder = true) {
                        Text(stringResource(R.string.ui_supportive_reset_commitments),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        activeCommitments.forEachIndexed { idx, challenge ->
                            if (idx > 0) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                            }
                            Text(
                                text = CommitmentEngine.supportivePromptFor(challenge),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Missed ${challenge.missedDateIso} · Window until ${challenge.deadlineDateIso ?: "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExecutingPillChip(
                                    label = "Done",
                                    selected = true,
                                    onClick = { onCompleteCommitment(challenge) }
                                )
                                ExecutingPillChip(
                                    label = "+1d",
                                    selected = false,
                                    onClick = { onRescheduleCommitment(challenge) }
                                )
                                ExecutingPillChip(
                                    label = "Dismiss",
                                    selected = false,
                                    onClick = { onDismissCommitment(challenge) }
                                )
                            }
                        }
                    }
                }
            }

            val resolvedCommitments = habitCommitments
                .filter { it.status == CommitmentEngine.STATUS_COMPLETED || it.status == CommitmentEngine.STATUS_DISMISSED }
                .sortedByDescending { it.updatedAtMillis }
                .take(5)
            if (resolvedCommitments.isNotEmpty()) {
                item(key = "commitment_history") {
                    ExecutingCard(recessed = true) {
                        Text(stringResource(R.string.ui_commitment_history),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        resolvedCommitments.forEachIndexed { idx, item ->
                            if (idx > 0) ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.commitmentText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Missed ${item.missedDateIso}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                                Text(
                                    text = if (item.status == CommitmentEngine.STATUS_COMPLETED) "Completed" else "Dismissed",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (item.status == CommitmentEngine.STATUS_COMPLETED) colors.success else colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }

            item(key = "heatmap") {
                ExecutingCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_12_week_matrix), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text(stringResource(R.string.ui_84_days), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(94.dp)
                    ) {
                        val cols = 12
                        val rows = 7
                        val gap = 4.dp.toPx()
                        val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtMost(24.dp.toPx())
                        val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtMost(cellW)
                        last84Days.forEachIndexed { idx, d ->
                            val col = idx / rows
                            val row = idx % rows
                            val log = logsByDate[d.toString()]
                            val st = HabitScheduleEngine.resolveDayState(habit, d, log, today)
                            val isProtected = habit.streakProtectionEnabled &&
                                st == HabitDayState.MISSED &&
                                d.toString() in habitProtectedDates
                            val color = when {
                                isProtected -> colors.accent.copy(alpha = 0.65f)
                                st == HabitDayState.COMPLETED -> colors.accent
                                st == HabitDayState.PARTIALLY_COMPLETED -> colors.accent.copy(alpha = 0.5f)
                                st == HabitDayState.MISSED -> colors.danger.copy(alpha = 0.25f)
                                st == HabitDayState.INTENTIONALLY_SKIPPED -> colors.skipped.copy(alpha = 0.35f)
                                st == HabitDayState.NOT_SCHEDULED -> colors.surfaceRecessed
                                else -> colors.surfaceElevated
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(col * (cellW + gap), row * (cellH + gap)),
                                size = Size(cellW, cellH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }

            if (habit.notes.isNotBlank() || habit.description.isNotBlank()) {
                item(key = "notes_cue") {
                    ExecutingCard(recessed = true) {
                        Text(stringResource(R.string.ui_notes_cue), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (habit.description.isNotBlank()) {
                            Text(habit.description, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                        if (habit.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(habit.notes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }

            item(key = "recent_header") {
                SectionHeader("Recent History")
            }

            item(key = "recent_list") {
                ExecutingCard {
                    Column {
                        recent14Days.forEachIndexed { idx, d ->
                            if (idx > 0) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                            }
                            val iso = d.toString()
                            val log = logsByDate[iso]
                            val st = HabitScheduleEngine.resolveDayState(habit, d, log, today)
                            val isEditable = HabitScheduleEngine.isCompletionAllowedForDate(d, today)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isEditable) { onToggleDate(habit, iso) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = formatFriendlyDate(d, today),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isEditable) colors.textPrimary else colors.textSecondary
                                    )
                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        val v = log?.recordedValue ?: 0.0
                                        Text(
                                            text = "${v.toInt()} / ${habit.targetValue.toInt()} ${habit.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                                val statusText = st.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
                                Text(
                                    text = if (isEditable) statusText else "$statusText · Locked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (st) {
                                        HabitDayState.COMPLETED -> colors.success
                                        HabitDayState.MISSED -> colors.danger
                                        HabitDayState.PARTIALLY_COMPLETED -> colors.accent
                                        else -> colors.textSecondary
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        TaskEditorSheet(
            initial = habit,
            goals = goals,
            trackers = trackers,
            habitLogs = logs,
            trackerLogs = trackerLogs,
            waterCupSizeMl = appSettings.waterCupSizeMl,
            onDismiss = { showEdit = false },
            onSave = { updated ->
                onSaveHabit(updated)
                showEdit = false
            }
        )
    }

    if (showNumericDialog) {
        val linkedTracker = habit.linkedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
        QuickLogBottomSheet(
            target = QuickLogTarget.HabitTarget(
                habit = habit,
                logs = logs,
                linkedTracker = linkedTracker
            ),
            initialDateIso = todayIso,
            waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
            onDismiss = { showNumericDialog = false },
            onSaveHabitValue = { h, dIso, v, _ ->
                onLogValueDate(h, dIso, v)
            },
            onSaveTrackerValue = { _, _, _, _ -> }
        )
    }

    if (showDeleteDialog) {
        ExecutingConfirmDialog(
            title = "Delete Task?",
            message = "Permanently delete \"${habit.name}\" and all recorded logs?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDelete(habit.id)
                showDeleteDialog = false
                onBack()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun DetailMetric(label: String, value: String) {
    val colors = ExecutingTheme.colors
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.textPrimary
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
    }
}

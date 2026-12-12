package com.evorez.executing.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    initial: HabitEntity?,
    goals: List<GoalWithMilestones>,
    defaultDateIso: String = LocalDate.now().toString(),
    defaultScheduleType: ScheduleType = ScheduleType.DAILY,
    defaultStartMinutes: Int? = null,
    defaultTopThree: Boolean = false,
    onDismiss: () -> Unit,
    onEnsureRemindersEnabled: (() -> Unit)? = null,
    onSave: (HabitEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var scheduleType by remember(initial, defaultScheduleType) {
        mutableStateOf(initial?.scheduleType ?: defaultScheduleType)
    }
    var startDateIso by remember(initial, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
    var frequencyTarget by remember(initial) {
        mutableIntStateOf((initial?.frequencyTarget ?: 3).coerceIn(1, 7))
    }
    var startTimeMinutes by remember(initial, defaultStartMinutes) {
        mutableStateOf(initial?.startTimeMinutes ?: initial?.reminderTimeMinutes ?: defaultStartMinutes)
    }
    var durationMinutes by remember(initial) {
        mutableIntStateOf((initial?.durationMinutes ?: 30).coerceIn(15, 720))
    }
    var reminderMode by remember(initial) {
        mutableStateOf(
            when {
                initial == null -> ReminderMode.NONE
                initial.reminderMode != ReminderMode.NONE -> initial.reminderMode
                initial.reminderEnabled -> ReminderMode.NOTIFICATION
                else -> ReminderMode.NONE
            }
        )
    }
    var isTopThree by remember(initial, defaultTopThree) {
        mutableStateOf(initial?.isTopThree ?: defaultTopThree)
    }

    var showMore by remember(initial) { mutableStateOf(false) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Discipline") }
    var type by remember(initial) { mutableStateOf(initial?.type ?: HabitType.BOOLEAN) }
    var targetStr by remember(initial) { mutableStateOf(initial?.targetValue?.toInt()?.toString() ?: "1") }
    var unit by remember(initial) { mutableStateOf(initial?.unit.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var linkedGoalId by remember(initial) { mutableStateOf(initial?.linkedGoalId) }

    var showTimePicker by remember { mutableStateOf(false) }

    var hasNotifPerm by remember { mutableStateOf(NotificationChannels.hasNotificationPermission(context)) }
    var canExactAlarm by remember { mutableStateOf(NotificationChannels.canScheduleExactAlarms(context)) }
    var canFullScreen by remember { mutableStateOf(NotificationChannels.canUseFullScreenIntent(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = NotificationChannels.hasNotificationPermission(context)
                canExactAlarm = NotificationChannels.canScheduleExactAlarms(context)
                canFullScreen = NotificationChannels.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted && NotificationChannels.hasNotificationPermission(context)
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (initial == null) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = if (isTopThree) colors.accentSoft else colors.surface,
                    border = BorderStroke(1.dp, if (isTopThree) colors.accent.copy(alpha = 0.6f) else colors.border),
                    modifier = Modifier.clickable { isTopThree = !isTopThree }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Top 3",
                            tint = if (isTopThree) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Top 3",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isTopThree) colors.textPrimary else colors.textSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Task Name") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text("SCHEDULE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExecutingPillChip("Once", scheduleType == ScheduleType.ONCE, { scheduleType = ScheduleType.ONCE })
                ExecutingPillChip("Daily", scheduleType == ScheduleType.DAILY, { scheduleType = ScheduleType.DAILY })
                ExecutingPillChip(
                    "Weekdays",
                    scheduleType == ScheduleType.SELECTED_WEEKDAYS,
                    { scheduleType = ScheduleType.SELECTED_WEEKDAYS }
                )
                ExecutingPillChip(
                    "X/Week",
                    scheduleType == ScheduleType.WEEKLY_FREQUENCY,
                    { scheduleType = ScheduleType.WEEKLY_FREQUENCY }
                )
            }

            if (scheduleType == ScheduleType.ONCE) {
                val parsedDate = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(LocalDate.now())
                val today = LocalDate.now()
                val dateLabel = when (parsedDate) {
                    today -> "Today ($parsedDate)"
                    today.plusDays(1) -> "Tomorrow ($parsedDate)"
                    else -> parsedDate.toString()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExecutingPillChip(
                        label = "Today",
                        selected = parsedDate == today,
                        onClick = { startDateIso = today.toString() }
                    )
                    ExecutingPillChip(
                        label = "Tomorrow",
                        selected = parsedDate == today.plusDays(1),
                        onClick = { startDateIso = today.plusDays(1).toString() }
                    )
                    if (parsedDate != today && parsedDate != today.plusDays(1)) {
                        ExecutingPillChip(label = dateLabel, selected = true, onClick = {})
                    }
                }
            }

            if (scheduleType == ScheduleType.SELECTED_WEEKDAYS) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { dow ->
                        val active = dow in selectedDays
                        ExecutingPillChip(
                            label = dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                            selected = active,
                            onClick = {
                                if (active && selectedDays.size > 1) selectedDays.remove(dow)
                                else if (!active) selectedDays.add(dow)
                            }
                        )
                    }
                }
            }

            if (scheduleType == ScheduleType.WEEKLY_FREQUENCY) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { count ->
                        ExecutingPillChip(
                            label = "${count}x",
                            selected = frequencyTarget == count,
                            onClick = { frequencyTarget = count }
                        )
                    }
                }
            }

            Text("TIME & DURATION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = if (startTimeMinutes != null) colors.accentSoft else colors.surface,
                    border = BorderStroke(
                        1.dp,
                        if (startTimeMinutes != null) colors.accent.copy(alpha = 0.6f) else colors.border
                    ),
                    modifier = Modifier.clickable { showTimePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (startTimeMinutes != null) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = startTimeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "Add time",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                    }
                }

                if (startTimeMinutes != null) {
                    IconButton(
                        onClick = {
                            startTimeMinutes = null
                            reminderMode = ReminderMode.NONE
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear time",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val standardDurations = listOf(15, 30, 60)
                val durationOptions = if (durationMinutes !in standardDurations) {
                    (standardDurations + durationMinutes).sorted()
                } else {
                    standardDurations
                }
                durationOptions.forEach { mins ->
                    ExecutingPillChip(
                        label = "${mins}m",
                        selected = durationMinutes == mins,
                        onClick = { durationMinutes = mins }
                    )
                }
            }

            Text("REMINDER", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderModeChip(
                    label = "None",
                    icon = Icons.Rounded.NotificationsOff,
                    selected = reminderMode == ReminderMode.NONE,
                    modifier = Modifier.weight(1f),
                    onClick = { reminderMode = ReminderMode.NONE }
                )
                ReminderModeChip(
                    label = "Notification",
                    icon = Icons.Rounded.Notifications,
                    selected = reminderMode == ReminderMode.NOTIFICATION,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        reminderMode = ReminderMode.NOTIFICATION
                        if (startTimeMinutes == null) startTimeMinutes = 9 * 60
                    }
                )
                ReminderModeChip(
                    label = "Alarm",
                    icon = Icons.Rounded.Alarm,
                    selected = reminderMode == ReminderMode.ALARM,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        reminderMode = ReminderMode.ALARM
                        if (startTimeMinutes == null) startTimeMinutes = 9 * 60
                    }
                )
            }

            if (reminderMode != ReminderMode.NONE && (!hasNotifPerm || (reminderMode == ReminderMode.ALARM && (!canExactAlarm || !canFullScreen)))) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (reminderMode == ReminderMode.ALARM) {
                                "Permissions needed for reliable ringing alarms"
                            } else {
                                "Notification permission needed to deliver reminders"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!hasNotifPerm) {
                                OutlinedButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationChannels.hasPostNotificationsPermission(context)
                                        ) {
                                            AppLockManager.suppressNextRelockForSystemActivity()
                                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Allow Notifications", color = colors.textPrimary)
                                }
                            }
                            if (reminderMode == ReminderMode.ALARM && !canExactAlarm) {
                                OutlinedButton(
                                    onClick = {
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        NotificationChannels.openExactAlarmSettings(context)
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Exact Alarm Access", color = colors.textPrimary)
                                }
                            }
                            if (reminderMode == ReminderMode.ALARM && !canFullScreen) {
                                OutlinedButton(
                                    onClick = {
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        NotificationChannels.openFullScreenIntentSettings(context)
                                    },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Full-Screen Alarm", color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible "More" section: Category, Tracking Type, Cue, Linked Goal
            Surface(
                shape = RoundedCornerShape(ExecutingRadii.md),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMore = !showMore }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "More (Category, Tracking Type)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    Icon(
                        imageVector = if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }
            }

            AnimatedVisibility(visible = showMore) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Discipline", "Health", "Focus", "Study", "Fitness", "Mindfulness", "Planning").forEach { cat ->
                            ExecutingPillChip(cat, category == cat, { category = cat })
                        }
                    }

                    Text("TRACKING TYPE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExecutingPillChip("Checkoff", type == HabitType.BOOLEAN, { type = HabitType.BOOLEAN })
                        ExecutingPillChip("Numeric", type == HabitType.NUMERICAL, { type = HabitType.NUMERICAL })
                        ExecutingPillChip(
                            "Duration",
                            type == HabitType.DURATION,
                            {
                                type = HabitType.DURATION
                                if (unit.isBlank()) unit = "min"
                            }
                        )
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

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Cue or Notes (optional)") },
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (goals.isNotEmpty()) {
                        Text("LINK TO GOAL", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExecutingPillChip("None", linkedGoalId == null, { linkedGoalId = null })
                            goals.forEach { g ->
                                ExecutingPillChip(g.goal.title, linkedGoalId == g.goal.id, { linkedGoalId = g.goal.id })
                            }
                        }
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
                        val effectiveStartTime = if (reminderMode != ReminderMode.NONE) {
                            startTimeMinutes ?: 9 * 60
                        } else {
                            startTimeMinutes
                        }
                        if (reminderMode != ReminderMode.NONE) {
                            onEnsureRemindersEnabled?.invoke()
                        }
                        val base = initial ?: HabitEntity(name = name.trim(), startDateIso = startDateIso)
                        onSave(
                            base.copy(
                                name = name.trim(),
                                description = description.trim(),
                                category = category,
                                type = type,
                                targetValue = target,
                                unit = unit.trim(),
                                scheduleType = scheduleType,
                                scheduleDaysMask = if (mask == 0) 0b1111111 else mask,
                                frequencyTarget = frequencyTarget,
                                startDateIso = if (scheduleType == ScheduleType.ONCE || initial == null) startDateIso else base.startDateIso,
                                startTimeMinutes = effectiveStartTime,
                                durationMinutes = durationMinutes,
                                reminderEnabled = reminderMode != ReminderMode.NONE && effectiveStartTime != null,
                                reminderTimeMinutes = if (reminderMode != ReminderMode.NONE) effectiveStartTime else null,
                                reminderMode = reminderMode,
                                isTopThree = isTopThree,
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
                Text(if (initial == null) "Create Task" else "Save Changes", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }

    if (showTimePicker) {
        val initMins = startTimeMinutes ?: 9 * 60
        val pickerState = rememberTimePickerState(
            initialHour = (initMins / 60).coerceIn(0, 23),
            initialMinute = (initMins % 60).coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Select Time", color = colors.textPrimary) },
            text = {
                TimePicker(
                    state = pickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surface,
                        selectorColor = colors.accent,
                        containerColor = colors.surfaceElevated,
                        timeSelectorSelectedContainerColor = colors.accentSoft,
                        timeSelectorUnselectedContainerColor = colors.surface,
                        timeSelectorSelectedContentColor = colors.accent,
                        timeSelectorUnselectedContentColor = colors.textPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        startTimeMinutes = pickerState.hour * 60 + pickerState.minute
                        showTimePicker = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ReminderModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Surface(
        shape = RoundedCornerShape(ExecutingRadii.pill),
        color = if (selected) colors.accentSoft else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.accent else colors.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

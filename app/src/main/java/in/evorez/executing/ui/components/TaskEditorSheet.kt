package `in`.evorez.executing.ui.components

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import `in`.evorez.executing.domain.engine.formatTime12Hour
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
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.LinkConflictSummary
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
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
    trackers: List<PersonalTrackerEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    waterCupSizeMl: Int = 250,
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
    var hourlyIntervalHours by remember(initial) {
        mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12))
    }
    var startTimeMinutes by remember(initial, defaultStartMinutes) {
        mutableStateOf(initial?.startTimeMinutes ?: defaultStartMinutes)
    }
    var reminderTimeMinutes by remember(initial) {
        mutableStateOf(initial?.reminderTimeMinutes)
    }
    var reminderTimeModified by remember(initial) { mutableStateOf(false) }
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
    var linkedTrackerId by remember(initial) { mutableStateOf(initial?.linkedTrackerId) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current

    var showTimePicker by remember { mutableStateOf(false) }

    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(`in`.evorez.executing.data.preferences.AppSettings())
        if (updated.notificationsEnabled) {
            onEnsureRemindersEnabled?.invoke()
        }
        updated
    }
    val hasNotifPerm = notifController.hasSystemPermission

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
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (initial == null) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (initial == null && phase4Actions != null) {
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable {
                                onDismiss()
                                phase4Actions.openSmartPaste(startDateIso)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = "Paste Multiple",
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Paste Multiple",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent
                                )
                            }
                        }
                    }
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
                ExecutingPillChip("Hourly", scheduleType == ScheduleType.HOURLY, { scheduleType = ScheduleType.HOURLY })
                ExecutingPillChip("Today", scheduleType == ScheduleType.ONCE, { scheduleType = ScheduleType.ONCE })
                ExecutingPillChip("Daily", scheduleType == ScheduleType.DAILY, { scheduleType = ScheduleType.DAILY })
                ExecutingPillChip("Weekly", scheduleType == ScheduleType.WEEKLY_FREQUENCY, { scheduleType = ScheduleType.WEEKLY_FREQUENCY })
                ExecutingPillChip("Weekdays", scheduleType == ScheduleType.SELECTED_WEEKDAYS, { scheduleType = ScheduleType.SELECTED_WEEKDAYS })
                ExecutingPillChip("Monthly", scheduleType == ScheduleType.MONTHLY_FREQUENCY, { scheduleType = ScheduleType.MONTHLY_FREQUENCY })
                ExecutingPillChip("Yearly", scheduleType == ScheduleType.YEARLY, { scheduleType = ScheduleType.YEARLY })
            }

            if (scheduleType == ScheduleType.HOURLY) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4, 6).forEach { hrs ->
                        ExecutingPillChip(
                            label = "Every ${hrs}h",
                            selected = hourlyIntervalHours == hrs,
                            onClick = { hourlyIntervalHours = hrs }
                        )
                    }
                }
            }

            if (scheduleType == ScheduleType.ONCE || scheduleType == ScheduleType.YEARLY) {
                val parsedDate = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(LocalDate.now())
                val today = LocalDate.now()
                val dateLabel = formatFriendlyDate(parsedDate, today)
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
                            text = startTimeMinutes?.let { formatTime12Hour(it) } ?: "Add time",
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

            if (reminderMode != ReminderMode.NONE && !hasNotifPerm) {
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Allow notifications to receive reminders",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { notifController.requestEnable() },
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text("Allow", color = colors.textPrimary)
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

                    Text("GOAL TYPE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExecutingPillChip(
                            label = "Count",
                            selected = type == HabitType.NUMERICAL,
                            onClick = {
                                type = HabitType.NUMERICAL
                                if ((targetStr.toDoubleOrNull() ?: 1.0) <= 1.0) targetStr = "2"
                            }
                        )
                        ExecutingPillChip(
                            label = "Duration",
                            selected = type == HabitType.DURATION,
                            onClick = {
                                type = HabitType.DURATION
                                if ((targetStr.toDoubleOrNull() ?: 1.0) <= 1.0) targetStr = "30"
                                if (unit.isBlank()) unit = "min"
                            }
                        )
                        ExecutingPillChip(
                            label = "None",
                            selected = type == HabitType.BOOLEAN || type == HabitType.AVOIDANCE,
                            onClick = {
                                type = HabitType.BOOLEAN
                                targetStr = "1"
                                unit = ""
                            }
                        )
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

                        if (trackers.isNotEmpty()) {
                            val probeHabit = (initial ?: HabitEntity(name = name.ifBlank { "Probe" }, startDateIso = startDateIso))
                                .copy(type = type, unit = unit)
                            val compatibleTrackers = LinkedTrackerEngine.compatibleTrackersForHabit(probeHabit, trackers)
                            if (compatibleTrackers.isNotEmpty()) {
                                Text("LINK TO TRACKER (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ExecutingPillChip("None", linkedTrackerId == null, { linkedTrackerId = null })
                                    compatibleTrackers.forEach { tr ->
                                        ExecutingPillChip(
                                            label = "${tr.name} (${tr.unit})",
                                            selected = linkedTrackerId == tr.id,
                                            onClick = {
                                                linkedTrackerId = tr.id
                                                if (unit.isBlank()) unit = tr.unit
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = "Independent targets stay intact; logs stay synced with unit conversion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        linkedTrackerId = null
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
        val rawTarget = targetStr.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
        val resolvedType = type
        val target = if (resolvedType == HabitType.BOOLEAN || resolvedType == HabitType.AVOIDANCE) 1.0 else rawTarget
                        val effectiveStartTime = startTimeMinutes
                        val effectiveReminderTime = when {
                            reminderMode == ReminderMode.NONE -> null
                            reminderTimeModified -> reminderTimeMinutes ?: effectiveStartTime ?: 9 * 60
                            else -> reminderTimeMinutes ?: effectiveStartTime ?: 9 * 60
                        }
                        if (reminderMode != ReminderMode.NONE) {
                            onEnsureRemindersEnabled?.invoke()
                        }
                        val base = initial ?: HabitEntity(name = name.trim(), startDateIso = startDateIso)
                        val resolvedIconKey = `in`.evorez.executing.ui.components.inferHabitIconKey(
                            name = name.trim(),
                            category = category,
                            currentKey = initial?.iconKey ?: ""
                        )
                        val resolvedTrackerId = if (resolvedType == HabitType.NUMERICAL || resolvedType == HabitType.DURATION) linkedTrackerId else null
                        val candidateHabit = base.copy(
                            name = name.trim(),
                            description = description.trim(),
                            category = category,
                            iconKey = resolvedIconKey,
                            type = resolvedType,
                            targetValue = target,
                            unit = if (resolvedType == HabitType.BOOLEAN) "" else unit.trim(),
                            scheduleType = scheduleType,
                            scheduleDaysMask = if (mask == 0) 0b1111111 else mask,
                            intervalDays = if (scheduleType == ScheduleType.HOURLY) hourlyIntervalHours else base.intervalDays,
                            frequencyTarget = frequencyTarget,
                            startDateIso = if (scheduleType == ScheduleType.ONCE || scheduleType == ScheduleType.YEARLY || initial == null) startDateIso else base.startDateIso,
                            startTimeMinutes = effectiveStartTime,
                            durationMinutes = durationMinutes,
                            reminderEnabled = reminderMode != ReminderMode.NONE && effectiveReminderTime != null,
                            reminderTimeMinutes = effectiveReminderTime,
                            reminderMode = reminderMode,
                            isTopThree = isTopThree,
                            linkedGoalId = linkedGoalId,
                            linkedTrackerId = resolvedTrackerId
                        )

                        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                        val todayIso = LocalDate.now().toString()
                        val conflict = if (initial != null &&
                            selectedTracker != null &&
                            initial.linkedTrackerId != selectedTracker.id &&
                            phase4Actions != null
                        ) {
                            LinkedTrackerEngine.detectLinkConflict(
                                habit = candidateHabit,
                                tracker = selectedTracker,
                                habitLogs = habitLogs,
                                trackerLogs = trackerLogs,
                                dateIso = todayIso,
                                waterCupSizeMl = waterCupSizeMl
                            )
                        } else null

                        if (conflict != null && conflict.hasConflict && selectedTracker != null) {
                            pendingLinkConflict = Triple(candidateHabit, selectedTracker, conflict)
                        } else {
                            onSave(candidateHabit)
                        }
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
        val initMins = reminderTimeMinutes ?: startTimeMinutes ?: 9 * 60
        ExecutingTimePickerDialog(
            initialMinutes = initMins,
            title = if (reminderMode == ReminderMode.ALARM) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = name.trim().ifBlank { "New Task" },
            taskSubtitle = scheduleType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
            taskIconKey = initial?.iconKey ?: "",
            taskCategory = category,
            repeatLabel = when (scheduleType) {
                ScheduleType.DAILY -> "Every day"
                ScheduleType.ONCE -> "One time"
                ScheduleType.HOURLY -> "Every ${hourlyIntervalHours}h"
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> "Weekly"
                ScheduleType.MONTHLY_FREQUENCY -> "Monthly"
                ScheduleType.YEARLY -> "Yearly"
                else -> "Custom"
            },
            showReminderToggle = true,
            initialReminderEnabled = reminderMode != ReminderMode.NONE,
            initialReminderMode = if (reminderMode == ReminderMode.NONE) ReminderMode.NOTIFICATION else reminderMode,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                val picked = h * 60 + m
                if (startTimeMinutes == null) startTimeMinutes = picked
                reminderTimeMinutes = picked
                reminderTimeModified = true
                showTimePicker = false
            },
            onConfirmWithOptions = { h, m, enabled, mode ->
                val picked = h * 60 + m
                if (startTimeMinutes == null) startTimeMinutes = picked
                reminderTimeMinutes = if (enabled) picked else null
                reminderTimeModified = true
                reminderMode = if (enabled) mode else ReminderMode.NONE
                if (enabled) {
                    notifController.requestEnable()
                    onEnsureRemindersEnabled?.invoke()
                }
                showTimePicker = false
            }
        )
    }

    pendingLinkConflict?.let { (candidateHabit, selectedTracker, conflict) ->
        TrackerLinkConflictDialog(
            habitName = candidateHabit.name,
            trackerName = selectedTracker.name,
            conflict = conflict,
            onSelectStrategy = { strategy ->
                pendingLinkConflict = null
                // Save habit without overwriting link, then apply explicit transactional link + resolution
                onSave(candidateHabit.copy(linkedTrackerId = null))
                phase4Actions?.linkHabitToTracker?.invoke(
                    candidateHabit.id,
                    selectedTracker.id,
                    strategy,
                    conflict.dateIso
                )
            },
            onDismiss = { pendingLinkConflict = null }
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
                maxLines = 2
            )
        }
    }
}

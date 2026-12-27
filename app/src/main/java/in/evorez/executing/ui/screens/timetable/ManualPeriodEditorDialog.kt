package `in`.evorez.executing.ui.screens.timetable

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.domain.engine.ManualTimetableDraftSlot
import `in`.evorez.executing.domain.engine.ResolvedTimetableOccurrence
import `in`.evorez.executing.domain.engine.TimetableManualEditorEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TimetableSlotKind
import `in`.evorez.executing.domain.engine.TimetableSubjectPalette
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.formatTimeRange12Hour
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDate
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

internal fun ManualPeriodCard(
    slot: ManualTimetableDraftSlot,
    onEdit: () -> Unit,
    onChange: (ManualTimetableDraftSlot) -> Unit,
    onRemove: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val colorBar = TimetableSubjectPalette.resolveArgb(slot.colorKey)?.let(::Color) ?: colors.accent
    ExecutingCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEdit() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colorBar)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = slot.subject.ifBlank {
                                when (slot.slotKind) {
                                    TimetableSlotKind.BREAK -> "Break"
                                    TimetableSlotKind.LUNCH -> "Lunch Break"
                                    TimetableSlotKind.CLASS -> "Tap to set subject"
                                }
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (slot.subject.isBlank() && slot.slotKind == TimetableSlotKind.CLASS) colors.textTertiary else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (slot.slotKind.isBreakOrLunch) {
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                color = colorBar.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = slot.slotKind.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorBar,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(formatTimeRange12Hour(slot.startMinutes, slot.endMinutes))
                            if (!slot.slotKind.isBreakOrLunch && slot.room.isNotBlank()) append(" · ${slot.room}")
                            if (!slot.slotKind.isBreakOrLunch && slot.instructor.isNotBlank()) append(" · ${slot.instructor}")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary
                    )
                }
                if (!slot.slotKind.isBreakOrLunch) {
                    IconButton(
                        onClick = { onChange(slot.copy(reminderEnabled = !slot.reminderEnabled)) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (slot.reminderEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = stringResource(R.string.a11y_toggle_class_reminder),
                            tint = if (slot.reminderEnabled) colors.accent else colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_period), tint = colors.accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_remove_period), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ManualPeriodEditorDialog(
    initialSlot: ManualTimetableDraftSlot,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ManualTimetableDraftSlot, Set<Int>) -> Unit
) {
    val colors = ExecutingTheme.colors
    var slotKind by remember(initialSlot) { mutableStateOf(initialSlot.slotKind) }
    var subject by remember(initialSlot) { mutableStateOf(initialSlot.subject) }
    var room by remember(initialSlot) { mutableStateOf(initialSlot.room) }
    var instructor by remember(initialSlot) { mutableStateOf(initialSlot.instructor) }
    var selectedDays by remember(initialSlot) { mutableStateOf(setOf(initialSlot.dayOfWeek)) }
    var startMin by remember(initialSlot) { mutableIntStateOf(initialSlot.startMinutes) }
    var endMin by remember(initialSlot) { mutableIntStateOf(initialSlot.endMinutes) }
    var colorKey by remember(initialSlot) { mutableStateOf(initialSlot.colorKey) }
    var reminderEnabled by remember(initialSlot) { mutableStateOf(initialSlot.reminderEnabled) }
    var reminderOffset by remember(initialSlot) { mutableIntStateOf(initialSlot.reminderOffsetMinutes) }
    var timePickerIsStart by remember { mutableStateOf<Boolean?>(null) }

    val canSave = slotKind.isBreakOrLunch || subject.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (isNew) "Add Period" else "Edit Period",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Slot Kind: Class / Break / Lunch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimetableSlotKind.entries.forEach { kind ->
                        val active = slotKind == kind
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accent else colors.surfaceRecessed,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    slotKind = kind
                                    if (kind == TimetableSlotKind.BREAK && subject.isBlank()) subject = "Short Break"
                                    if (kind == TimetableSlotKind.LUNCH && subject.isBlank()) subject = "Lunch Break"
                                    if (kind.isBreakOrLunch) reminderEnabled = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (kind == TimetableSlotKind.BREAK) {
                                    Icon(Icons.Outlined.Coffee, contentDescription = null, modifier = Modifier.size(13.dp), tint = if (active) colors.onAccent else colors.textSecondary)
                                    Spacer(Modifier.width(4.dp))
                                } else if (kind == TimetableSlotKind.LUNCH) {
                                    Icon(Icons.Outlined.Restaurant, contentDescription = null, modifier = Modifier.size(13.dp), tint = if (active) colors.onAccent else colors.textSecondary)
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) colors.onAccent else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(if (slotKind.isBreakOrLunch) "Slot Label" else "Subject *") },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!slotKind.isBreakOrLunch) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = room,
                            onValueChange = { room = it.take(40) },
                            label = { Text(stringResource(R.string.ui_classroom_opt)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = instructor,
                            onValueChange = { instructor = it.take(60) },
                            label = { Text(stringResource(R.string.ui_teacher_opt)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Weekday selection
                Text(
                    text = if (isNew) "Repeat on Days" else "Weekday",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DayOfWeek.entries.forEach { dow ->
                        val active = dow.value in selectedDays
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = if (active) colors.accentSoft else colors.surfaceRecessed,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier.clickable {
                                selectedDays = if (isNew) {
                                    if (active && selectedDays.size > 1) selectedDays - dow.value else selectedDays + dow.value
                                } else {
                                    setOf(dow.value)
                                }
                            }
                        ) {
                            Text(
                                text = dow.name.take(3),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Time pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { timePickerIsStart = true },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                        Spacer(Modifier.width(4.dp))
                        Text(formatTime12Hour(startMin), color = colors.textPrimary)
                    }
                    OutlinedButton(
                        onClick = { timePickerIsStart = false },
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.accent)
                        Spacer(Modifier.width(4.dp))
                        Text(formatTime12Hour(endMin), color = colors.textPrimary)
                    }
                }

                // Subject color picker
                Text(stringResource(R.string.ui_color), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimetableSubjectPalette.options.forEach { opt ->
                        val selected = colorKey == opt.key
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(opt.argbLong))
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) colors.textPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = opt.key },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = opt.label, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }

                if (!slotKind.isBreakOrLunch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (reminderEnabled) "Remind ${reminderOffset}m before" else "Class reminder",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    if (reminderEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                val active = reminderOffset == mins
                                Surface(
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    color = if (active) colors.accentSoft else colors.surfaceRecessed,
                                    border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                                    modifier = Modifier.clickable { reminderOffset = mins }
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val safeDay = selectedDays.firstOrNull() ?: initialSlot.dayOfWeek
                    onSave(
                        initialSlot.copy(
                            slotKind = slotKind,
                            subject = subject.trim().ifBlank { slotKind.label },
                            room = room.trim(),
                            instructor = instructor.trim(),
                            dayOfWeek = safeDay,
                            startMinutes = startMin,
                            endMinutes = endMin,
                            colorKey = colorKey,
                            reminderEnabled = reminderEnabled,
                            reminderOffsetMinutes = reminderOffset
                        ),
                        selectedDays
                    )
                }
            ) {
                Text(stringResource(R.string.ui_save), color = if (canSave) colors.accent else colors.textTertiary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )

    timePickerIsStart?.let { isStart ->
        ExecutingTimePickerDialog(
            initialMinutes = if (isStart) startMin else endMin,
            title = if (isStart) "Start Time" else "End Time",
            taskTitle = subject.ifBlank { slotKind.label },
            onDismiss = { timePickerIsStart = null },
            onConfirm = { h, m ->
                val mins = h * 60 + m
                if (isStart) {
                    startMin = mins.coerceIn(0, 1430)
                    if (endMin <= startMin + 5) {
                        endMin = (startMin + 60).coerceAtMost(1440)
                    }
                } else {
                    endMin = mins.coerceIn(startMin + 5, 1440)
                }
                timePickerIsStart = null
            }
        )
    }
}

@Composable
internal fun TimetableWeeklyOccurrenceDialog(
    occurrence: ResolvedTimetableOccurrence,
    onDismiss: () -> Unit,
    onSkipDate: () -> Unit,
    onSaveSingle: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int) -> Unit,
    onSaveFuture: (subject: String, room: String, instructor: String, startMin: Int, endMin: Int, reminderEnabled: Boolean, reminderOffset: Int) -> Unit
) {
    val colors = ExecutingTheme.colors
    var subject by remember(occurrence) { mutableStateOf(occurrence.subject) }
    var room by remember(occurrence) { mutableStateOf(occurrence.room) }
    var instructor by remember(occurrence) { mutableStateOf(occurrence.instructor) }
    var startMin by remember(occurrence) { mutableIntStateOf(occurrence.startMinutes) }
    var endMin by remember(occurrence) { mutableIntStateOf(occurrence.endMinutes) }
    var applyFuture by remember { mutableStateOf(false) }
    var reminderEnabled by remember(occurrence) { mutableStateOf(occurrence.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Edit Period (${occurrence.dateIso})", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(120) },
                    label = { Text(stringResource(R.string.ui_subject_label)) },
                    singleLine = true,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!occurrence.slotKind.isBreakOrLunch) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = room,
                            onValueChange = { room = it.take(40) },
                            label = { Text(stringResource(R.string.ui_classroom)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = instructor,
                            onValueChange = { instructor = it.take(60) },
                            label = { Text(stringResource(R.string.ui_teacher)) },
                            singleLine = true,
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { startMin = (startMin - 15).coerceAtLeast(0) }) {
                        Text("-15m (${formatTime12Hour(startMin)})", color = colors.accent)
                    }
                    TextButton(onClick = { endMin = (endMin + 15).coerceAtMost(1440) }) {
                        Text("+15m (${formatTime12Hour(endMin)})", color = colors.accent)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (!applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (!applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = false }
                    ) {
                        Text(stringResource(R.string.ui_this_date_only), style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (applyFuture) colors.accentSoft else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (applyFuture) colors.accent else colors.border),
                        modifier = Modifier.clickable { applyFuture = true }
                    ) {
                        Text(stringResource(R.string.ui_this_future), style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
                if (applyFuture && !occurrence.slotKind.isBreakOrLunch) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_class_reminder), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                }
                TextButton(onClick = onSkipDate) {
                    Text("Skip ${occurrence.dateIso}", color = colors.danger)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank(),
                onClick = {
                    if (applyFuture) {
                        onSaveFuture(subject, room, instructor, startMin, endMin, reminderEnabled, occurrence.reminderOffsetMinutes)
                    } else {
                        onSaveSingle(subject, room, instructor, startMin, endMin)
                    }
                }
            ) {
                Text(stringResource(R.string.ui_save), color = colors.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

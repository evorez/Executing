package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.LinkConflictSummary
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.TrackerLinkConflictDialog
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.submitHabitEditorSave
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class VertexGoalKind(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

private enum class VertexScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private data class VertexCategoryPreset(
    val name: String,
    val iconKey: String
)

private val VertexCategories = listOf(
    VertexCategoryPreset("Discipline", "energy"),
    VertexCategoryPreset("Fitness", "training"),
    VertexCategoryPreset("Work", "work"),
    VertexCategoryPreset("Mindfulness", "meditation"),
    VertexCategoryPreset("Health", "water"),
    VertexCategoryPreset("Learning", "reading")
)

private data class VertexSwatch(val key: String, val color: Color)

private val VertexSwatches = listOf(
    VertexSwatch("ACCENT", Color(0xFF7CFF1B)),
    VertexSwatch("BLUE", Color(0xFF3B82F6)),
    VertexSwatch("RED", Color(0xFFEF4444)),
    VertexSwatch("GREEN", Color(0xFF10B981)),
    VertexSwatch("PINK", Color(0xFFEC4899)),
    VertexSwatch("AMBER", Color(0xFFF59E0B)),
    VertexSwatch("PURPLE", Color(0xFF8B5CF6)),
    VertexSwatch("CYAN", Color(0xFF06B6D4))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VertexTaskCreatorSheet(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    defaultScheduleType: ScheduleType = ScheduleType.ONCE,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    waterCupSizeMl: Int = 250,
    onDismiss: () -> Unit,
    onEnsureRemindersEnabled: (() -> Unit)? = null,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val saveScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showTimePicker by remember { mutableStateOf(false) }
    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(`in`.evorez.executing.data.preferences.AppSettings())
        if (updated.notificationsEnabled) onEnsureRemindersEnabled?.invoke()
    }

    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var isTopThree by rememberSaveable(initial?.id) { mutableStateOf(initial?.isTopThree ?: false) }
    var showMoreOptions by rememberSaveable(initial?.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var persistedHabitId by rememberSaveable(initial?.id) { mutableStateOf(initial?.id?.takeIf { it > 0L }) }
    val titleFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initial == null) {
        if (initial == null) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }
    val initialCategoryMatch = remember(initial) {
        VertexCategories.firstOrNull { it.name.equals(initial?.category, ignoreCase = true) }
    }
    var selectedCategory by remember(initial) {
        mutableStateOf(initialCategoryMatch ?: VertexCategories.first())
    }
    var categoryModified by remember(initial) { mutableStateOf(false) }
    var selectedColorKey by remember(initial) {
        mutableStateOf(initial?.colorKey ?: VertexSwatches.first().key)
    }
    var customIconKey by remember(initial) { mutableStateOf(initial?.iconKey.orEmpty()) }
    var emoji by remember(initial) { mutableStateOf(initial?.emoji.orEmpty()) }
    var customColorHex by remember(initial) { mutableStateOf(initial?.customColorHex) }
    var reminderSoundUri by remember(initial) { mutableStateOf(initial?.reminderSoundUri.orEmpty()) }
    var reminderVibrationEnabled by remember(initial) { mutableStateOf(initial?.reminderVibrationEnabled ?: true) }
    var linkedTrackerId by remember(initial) { mutableStateOf(initial?.linkedTrackerId) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current
    var goalKind by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.DURATION -> VertexGoalKind.DURATION
                HabitType.NUMERICAL -> VertexGoalKind.COUNT
                HabitType.BOOLEAN, HabitType.AVOIDANCE -> VertexGoalKind.NONE
                null -> if (defaultScheduleType == ScheduleType.ONCE) VertexGoalKind.NONE else VertexGoalKind.COUNT
            }
        )
    }
    var goalModified by remember(initial) { mutableStateOf(false) }
    var targetValue by remember(initial) {
        mutableIntStateOf((initial?.targetValue?.toInt() ?: if (goalKind == VertexGoalKind.DURATION) 20 else 1).coerceAtLeast(1))
    }
    var scheduleChoice by remember(initial, defaultScheduleType) {
        mutableStateOf(
            when (initial?.scheduleType ?: defaultScheduleType) {
                ScheduleType.HOURLY -> VertexScheduleChoice.HOURLY
                ScheduleType.ONCE -> VertexScheduleChoice.TODAY
                ScheduleType.DAILY -> VertexScheduleChoice.DAILY
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> VertexScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> VertexScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> VertexScheduleChoice.YEARLY
                else -> VertexScheduleChoice.DAILY
            }
        )
    }
    var scheduleModified by remember(initial) { mutableStateOf(false) }
    var hourlyInterval by remember(initial) {
        mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12))
    }
    var selectedDateIso by rememberSaveable(initial?.id, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
    var reminderEnabled by remember(initial) {
        mutableStateOf(initial?.reminderEnabled ?: (initial?.reminderTimeMinutes != null))
    }
    var reminderMode by remember(initial) {
        mutableStateOf(
            when {
                initial == null -> ReminderMode.NOTIFICATION
                initial.reminderMode != ReminderMode.NONE -> initial.reminderMode
                initial.reminderEnabled -> ReminderMode.NOTIFICATION
                else -> ReminderMode.NOTIFICATION
            }
        )
    }
    var reminderMinutes by remember(initial) {
        mutableIntStateOf(initial?.reminderTimeMinutes ?: (8 * 60 + 30))
    }

    val parsedColor = remember(selectedColorKey, palette.accent) {
        if (selectedColorKey == "ACCENT") {
            palette.accent
        } else {
            VertexSwatches.firstOrNull { it.key == selectedColorKey }?.color ?: palette.accent
        }
    }

                        val goalUnitLabel = when (goalKind) {
                            VertexGoalKind.COUNT -> initial?.unit?.takeIf { it.isNotBlank() } ?: if (targetValue == 1) "time" else "times"
                            VertexGoalKind.DURATION -> initial?.unit?.takeIf { it.isNotBlank() } ?: "min"
                            VertexGoalKind.NONE -> "check-in"
                        }

    val hasUnsavedChanges = remember(initial, title, selectedDateIso, reminderEnabled, isTopThree) {
        if (initial == null) {
            title.isNotBlank() || isTopThree
        } else {
            title.trim() != initial.name ||
                selectedDateIso != initial.startDateIso ||
                isTopThree != initial.isTopThree
        }
    }

    fun requestClose() {
        if (hasUnsavedChanges && !isSubmitting) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = { requestClose() },
        sheetState = sheetState,
        containerColor = palette.cardBg.copy(alpha = 0.98f),
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) "Create Habit & Task" else "Edit Habit & Task",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (initial == null && phase4Actions != null) {
                        IconButton(
                            onClick = {
                                haptics.buttonPress()
                                onDismiss()
                                phase4Actions.openSmartPaste(selectedDateIso)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.cardSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = stringResource(R.string.a11y_paste_multiple),
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { requestClose() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.cardSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.a11y_close),
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live PREVIEW
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ui_preview_2),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.inkMuted
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VertexCategoryTile(
                            iconKey = customIconKey.ifBlank { selectedCategory.iconKey },
                            category = selectedCategory.name,
                            size = 42.dp,
                            habitName = title,
                            emoji = emoji,
                            colorKey = selectedColorKey,
                            customColorHex = customColorHex
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title.trim().ifEmpty { "Habit or task name" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (title.isBlank()) palette.inkMuted else palette.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val scheduleSummary = when (scheduleChoice) {
                                VertexScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                                VertexScheduleChoice.TODAY -> runCatching {
                                    LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("MMM d"))
                                }.getOrDefault("Today")
                                else -> scheduleChoice.label
                            }
                            Text(
                                text = buildString {
                                    if (goalKind == VertexGoalKind.NONE) {
                                        append("Check-in · $scheduleSummary")
                                    } else {
                                        append("0/$targetValue $goalUnitLabel · $scheduleSummary")
                                    }
                                    if (reminderEnabled) {
                                        append(" · ${formatTime12Hour(reminderMinutes)}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(2.dp, parsedColor, CircleShape)
                        )
                    }
                }
            }

            // Habit / Task Name
            val appSettings = `in`.evorez.executing.ui.theme.LocalAppSettings.current
            `in`.evorez.executing.ui.components.HabitAppearanceRow(
                habitName = title.ifBlank { "Habit" },
                category = selectedCategory.name,
                iconKey = customIconKey.ifBlank { selectedCategory.iconKey },
                emoji = emoji,
                colorKey = selectedColorKey,
                customColorHex = customColorHex,
                recentEmojis = appSettings.recentHabitEmojis,
                recentColorHexes = appSettings.recentHabitColorHexes,
                onApply = { newIcon, newEmoji, newColorKey, newCustomHex ->
                    customIconKey = newIcon
                    emoji = newEmoji
                    selectedColorKey = newColorKey
                    customColorHex = newCustomHex
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.ui_habit_or_task_name),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(titleFocusRequester)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(stringResource(R.string.ui_what_needs_to_get_done),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.inkMuted
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            // Schedule (Hourly, Today, Daily, Weekly, Monthly, Yearly)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_schedule_2),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VertexScheduleChoice.entries.forEach { choice ->
                        val selected = scheduleChoice == choice
                        Surface(
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                scheduleChoice = choice
                                scheduleModified = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.accentSoft else palette.cardSoft,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.cardBorder
                            )
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                if (scheduleChoice == VertexScheduleChoice.HOURLY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4, 6).forEach { hrs ->
                            val selected = hourlyInterval == hrs
                            Surface(
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    hourlyInterval = hrs
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder)
                            ) {
                                Text(
                                    text = "Every ${hrs}h",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) palette.onAccent else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                run {
                    val today = rememberCurrentLocalDate()
                    val tomorrow = remember(today) { today.plusDays(1) }
                    val customDateLabel = if (selectedDateIso != today.toString() && selectedDateIso != tomorrow.toString()) {
                        runCatching {
                            LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("MMM d"))
                        }.getOrDefault(selectedDateIso)
                    } else {
                        "Select Date"
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Today" to today.toString(),
                            "Tomorrow" to tomorrow.toString()
                        ).forEach { (label, iso) ->
                            val selected = selectedDateIso == iso
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        selectedDateIso = iso
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) palette.onAccent else palette.inkSecondary
                                    )
                                }
                            }
                        }
                        val isCustom = selectedDateIso != today.toString() && selectedDateIso != tomorrow.toString()
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    haptics.buttonPress()
                                    showDatePicker = true
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCustom) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (isCustom) palette.accent else palette.cardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = customDateLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isCustom) palette.onAccent else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Time & Reminder
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSoft,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showTimePicker = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (reminderEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(stringResource(R.string.ui_time_reminder_2),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (reminderEnabled) {
                                    "At ${formatTime12Hour(reminderMinutes)} (tap to change)"
                                } else {
                                    "Off · Tap to pick time"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                    if (reminderEnabled) {
                        TextButton(
                            onClick = {
                                haptics.buttonPress()
                                reminderEnabled = false
                                reminderMode = ReminderMode.NONE
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(stringResource(R.string.a11y_clear), style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enable ->
                            reminderEnabled = enable
                            if (enable) {
                                notifController.requestEnable()
                                onEnsureRemindersEnabled?.invoke()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.onAccent,
                            checkedTrackColor = palette.accent
                        )
                    )
                }
            }
            if (reminderEnabled) {
                `in`.evorez.executing.ui.components.HabitSoundPickerRow(
                    soundUriToken = reminderSoundUri,
                    vibrationEnabled = reminderVibrationEnabled,
                    isAlarmMode = reminderMode == ReminderMode.ALARM,
                    onSoundChanged = { reminderSoundUri = it },
                    onVibrationChanged = { reminderVibrationEnabled = it }
                )
            }

            // Goal Target
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_goal_target),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VertexGoalKind.entries.forEach { kind ->
                        val selected = goalKind == kind
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    haptics.buttonPress()
                                    goalKind = kind
                                    goalModified = true
                                    if (kind == VertexGoalKind.DURATION && targetValue < 5) targetValue = 20
                                    if (kind == VertexGoalKind.COUNT && targetValue > 20) targetValue = 1
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.accentSoft else palette.cardSoft,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.cardBorder
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.accent else palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                if (goalKind != VertexGoalKind.NONE) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardSoft,
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$targetValue",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = goalUnitLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val step = if (goalKind == VertexGoalKind.DURATION) 5 else 1
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        targetValue = (targetValue - step).coerceAtLeast(1)
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.cardBg)
                                        .border(1.dp, palette.cardBorder, CircleShape)
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.a11y_decrease), tint = palette.inkPrimary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        targetValue = (targetValue + step).coerceAtMost(240)
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_increase), tint = palette.onAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Category grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_category_2),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VertexCategories.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val selected = selectedCategory == preset
                                val catStyle = vertexCategoryStyle(preset.iconKey, preset.name, palette.isDark)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.buttonPress()
                                            selectedCategory = preset
                                            categoryModified = true
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.accentSoft else palette.cardSoft,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else palette.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = catStyle.icon,
                                            contentDescription = null,
                                            tint = catStyle.iconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) palette.accent else palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible More Options (Priority, Color, Linked Tracker)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        haptics.buttonPress()
                        showMoreOptions = !showMoreOptions
                    },
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSoft,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showMoreOptions) "Hide More Options" else "More Options (Priority, Color, Sync)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.inkSecondary
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_pin_to_top_3_priorities),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_feature_this_item_in_your_daily_top_3),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Switch(
                            checked = isTopThree,
                            onCheckedChange = {
                                haptics.buttonPress()
                                isTopThree = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }

                    // Color swatches
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.ui_color),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            VertexSwatches.forEach { swatch ->
                                val selected = selectedColorKey == swatch.key
                                val swatchColor = if (swatch.key == "ACCENT") palette.accent else swatch.color
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.buttonPress()
                                            selectedColorKey = swatch.key
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .then(
                                                if (selected) Modifier.border(3.dp, palette.inkPrimary, CircleShape)
                                                else Modifier
                                            )
                                    )
                                }
                            }
                        }
                    }

                    if (goalKind != VertexGoalKind.NONE && trackers.isNotEmpty()) {
                        val probeType = if (goalKind == VertexGoalKind.DURATION) HabitType.DURATION else HabitType.NUMERICAL
                        val probeHabit = (initial ?: HabitEntity(name = title.ifBlank { "Probe" }, startDateIso = selectedDateIso))
                            .copy(type = probeType, unit = initial?.unit.orEmpty())
                        val compatible = LinkedTrackerEngine.compatibleTrackersForHabit(probeHabit, trackers)
                        if (compatible.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.ui_link_to_personal_tracker_optional),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf<PersonalTrackerEntity?>(null).plus(compatible).forEach { tr ->
                                        val selected = linkedTrackerId == tr?.id
                                        Surface(
                                            modifier = Modifier.clickable {
                                                haptics.buttonPress()
                                                linkedTrackerId = tr?.id
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) palette.accentSoft else palette.cardSoft,
                                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder)
                                        ) {
                                            Text(
                                                text = tr?.let { "${it.name} (${it.unit})" } ?: "None",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) palette.accent else palette.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (saveErrorMessage != null) {
                Text(
                    text = saveErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty() && !isSubmitting) {
                        isSubmitting = true
                        haptics.saveSuccess()
                        val mappedType = when {
                            !goalModified && initial?.type == HabitType.AVOIDANCE -> HabitType.AVOIDANCE
                            goalKind == VertexGoalKind.COUNT -> HabitType.NUMERICAL
                            goalKind == VertexGoalKind.DURATION -> HabitType.DURATION
                            else -> HabitType.BOOLEAN
                        }
                        val resolvedCategory = if (!categoryModified && initial != null && initial.category.isNotBlank()) {
                            initial.category
                        } else {
                            selectedCategory.name
                        }
                        val resolvedUnit = when (mappedType) {
                            HabitType.DURATION -> initial?.unit?.takeIf { it.isNotBlank() } ?: "min"
                            HabitType.NUMERICAL -> initial?.unit.orEmpty()
                            HabitType.BOOLEAN, HabitType.AVOIDANCE -> ""
                        }
                        val resolvedIconKey = when {
                            customIconKey.isNotBlank() -> customIconKey
                            initial != null && !categoryModified && initial.iconKey.isNotBlank() -> initial.iconKey
                            else -> `in`.evorez.executing.ui.components.inferHabitIconKey(
                                name = trimmed,
                                category = resolvedCategory,
                                currentKey = selectedCategory.iconKey
                            )
                        }
                        val resolvedScheduleType = if (!scheduleModified && initial != null) initial.scheduleType else scheduleChoice.type
                        val resolvedFrequencyTarget = if (!scheduleModified && initial != null) {
                            initial.frequencyTarget
                        } else {
                            when (scheduleChoice) {
                                VertexScheduleChoice.WEEKLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 3
                                VertexScheduleChoice.MONTHLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 12
                                else -> initial?.frequencyTarget ?: 1
                            }
                        }
                        val resolvedStartDate = if (!scheduleModified && initial != null) {
                            selectedDateIso
                        } else if (scheduleChoice == VertexScheduleChoice.TODAY || scheduleChoice == VertexScheduleChoice.YEARLY || initial == null) {
                            selectedDateIso
                        } else {
                            selectedDateIso
                        }
                        val resolvedTrackerId = if (goalKind == VertexGoalKind.NONE) null else linkedTrackerId
                        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                        val finalUnit = if (resolvedUnit.isBlank() && selectedTracker != null) selectedTracker.unit else resolvedUnit
                        val base = initial ?: HabitEntity(
                            name = trimmed,
                            category = resolvedCategory,
                            iconKey = resolvedIconKey,
                            colorKey = selectedColorKey,
                            type = mappedType,
                            targetValue = if (goalKind == VertexGoalKind.NONE) 1.0 else targetValue.toDouble(),
                            unit = finalUnit,
                            scheduleType = resolvedScheduleType,
                            startDateIso = resolvedStartDate,
                            startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            durationMinutes = if (mappedType == HabitType.DURATION) targetValue else 30,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = if (reminderEnabled) reminderMode else ReminderMode.NONE,
                            linkedTrackerId = resolvedTrackerId
                        )
                        if (reminderEnabled) onEnsureRemindersEnabled?.invoke()
                        val candidateHabit = base.copy(
                            name = trimmed,
                            category = resolvedCategory,
                            iconKey = resolvedIconKey,
                            emoji = emoji.trim(),
                            colorKey = selectedColorKey,
                            customColorHex = customColorHex,
                            type = mappedType,
                            targetValue = if (goalKind == VertexGoalKind.NONE) 1.0 else targetValue.toDouble(),
                            unit = finalUnit,
                            durationMinutes = if (mappedType == HabitType.DURATION) targetValue else base.durationMinutes,
                            scheduleType = resolvedScheduleType,
                            intervalDays = if (resolvedScheduleType == ScheduleType.HOURLY) hourlyInterval else base.intervalDays,
                            frequencyTarget = resolvedFrequencyTarget,
                            startDateIso = resolvedStartDate,
                            startTimeMinutes = if (reminderEnabled) (base.startTimeMinutes ?: reminderMinutes) else null,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = if (reminderEnabled) reminderMode else ReminderMode.NONE,
                            reminderSoundUri = reminderSoundUri,
                            reminderVibrationEnabled = reminderVibrationEnabled,
                            isTopThree = isTopThree,
                            linkedTrackerId = resolvedTrackerId
                        )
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
                                dateIso = LocalDate.now().toString(),
                                waterCupSizeMl = waterCupSizeMl
                            )
                        } else null
                        if (conflict != null && conflict.hasConflict && selectedTracker != null) {
                            isSubmitting = false
                            pendingLinkConflict = Triple(candidateHabit, selectedTracker, conflict)
                        } else {
                            submitHabitEditorSave(
                                scope = saveScope,
                                phase4Actions = phase4Actions,
                                candidate = candidateHabit,
                                alreadySavedHabitId = persistedHabitId,
                                onRecordPersistedHabitId = { persistedHabitId = it },
                                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                haptics = haptics,
                                onFallbackSyncSave = onSave,
                                onPersistedClose = { onDismiss() },
                                onSubmittingChanged = { isSubmitting = it },
                                onError = { saveErrorMessage = it }
                            )
                        }
                    }
                },
                enabled = title.trim().isNotEmpty() && !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                    disabledContainerColor = palette.accentSoft,
                    disabledContentColor = palette.inkMuted
                )
            ) {
                Text(
                    text = if (initial == null) "Save" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = reminderMinutes,
            title = if (reminderMode == ReminderMode.ALARM) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = title.trim().ifBlank { "New Task" },
            taskSubtitle = "${scheduleChoice.label} task",
            taskIconKey = selectedCategory.iconKey,
            taskCategory = selectedCategory.name,
            repeatLabel = when (scheduleChoice) {
                VertexScheduleChoice.DAILY -> "Every day"
                VertexScheduleChoice.TODAY -> "Today only"
                VertexScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                VertexScheduleChoice.WEEKLY -> "Weekly"
                VertexScheduleChoice.MONTHLY -> "Monthly"
                VertexScheduleChoice.YEARLY -> "Yearly"
            },
            showReminderToggle = true,
            initialReminderEnabled = reminderEnabled,
            initialReminderMode = reminderMode,
            onDismiss = { showTimePicker = false },
            onClearTime = {
                reminderEnabled = false
                reminderMode = ReminderMode.NONE
                showTimePicker = false
            },
            onConfirm = { hour, minute ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = true
                notifController.requestEnable()
                onEnsureRemindersEnabled?.invoke()
                showTimePicker = false
            },
            onConfirmWithOptions = { hour, minute, enabled, mode ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = enabled
                reminderMode = if (enabled) mode else ReminderMode.NOTIFICATION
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
                isSubmitting = true
                submitHabitEditorSave(
                    scope = saveScope,
                    phase4Actions = phase4Actions,
                    candidate = candidateHabit.copy(linkedTrackerId = null),
                    alreadySavedHabitId = persistedHabitId,
                    postSaveLink = Triple(selectedTracker.id, strategy, conflict.dateIso),
                    onRecordPersistedHabitId = { persistedHabitId = it },
                    onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                    haptics = haptics,
                    onFallbackSyncSave = { saved ->
                        onSave(saved)
                        phase4Actions?.linkHabitToTracker?.invoke(
                            saved.id,
                            selectedTracker.id,
                            strategy,
                            conflict.dateIso
                        )
                    },
                    onPersistedClose = { onDismiss() },
                    onSubmittingChanged = { isSubmitting = it },
                    onError = { saveErrorMessage = it }
                )
            },
            onDismiss = { pendingLinkConflict = null }
        )
    }

    if (showDatePicker) {
        val currentMillis = remember(selectedDateIso) {
            runCatching {
                LocalDate.parse(selectedDateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse { System.currentTimeMillis() }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = currentMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDateIso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ui_select), color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_discard_unsaved_changes), color = palette.inkPrimary) },
            text = { Text(stringResource(R.string.ui_your_current_draft_will_be_lost_if_you_close_now), color = palette.inkSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.a11y_discard), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.ui_keep_editing), color = palette.accent)
                }
            }
        )
    }
}

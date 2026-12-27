package `in`.evorez.executing.ui.screens.lumina

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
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
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.components.inferHabitIconKey
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.submitHabitEditorSave
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class LuminaScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.SELECTED_WEEKDAYS),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private enum class LuminaGoalType(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

private val LuminaIconChoices = listOf(
    "laptop", "water", "fitness", "reading", "sleep", "mindfulness", "coding", "journal"
)

private val LuminaCategories = listOf(
    "Work & Productivity", "Health", "Fitness", "Learning", "Wellness", "Hydration", "Sleep", "Discipline"
)

private val LuminaSwatches = listOf(
    "violet" to Color(0xFF7C3AED),
    "sky" to Color(0xFF3B82F6),
    "rose" to Color(0xFFEC4899),
    "emerald" to Color(0xFF34D399),
    "amber" to Color(0xFFFB923C)
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LuminaCreateHabitScreen(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    waterCupSizeMl: Int = 250,
    onEnsureRemindersEnabled: () -> Unit = {},
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val saveScope = rememberCoroutineScope()
    var showReminderTimePicker by remember { mutableStateOf(false) }

    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(initial?.notes ?: "") }
    var selectedDateIso by rememberSaveable(initial?.id, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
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
    var iconKey by remember(initial) {
        mutableStateOf(initial?.iconKey?.takeIf { it.isNotBlank() } ?: "laptop")
    }
    var emoji by remember(initial) { mutableStateOf(initial?.emoji.orEmpty()) }
    var customColorHex by remember(initial) { mutableStateOf(initial?.customColorHex) }
    var reminderSoundUri by remember(initial) { mutableStateOf(initial?.reminderSoundUri.orEmpty()) }
    var reminderVibrationEnabled by remember(initial) { mutableStateOf(initial?.reminderVibrationEnabled ?: true) }
    var iconManuallyPicked by remember(initial) { mutableStateOf(initial != null) }
    var showAllIcons by remember { mutableStateOf(false) }

    var scheduleChoice by remember(initial) {
        mutableStateOf(
            when (initial?.scheduleType) {
                ScheduleType.HOURLY -> LuminaScheduleChoice.HOURLY
                ScheduleType.ONCE -> LuminaScheduleChoice.TODAY
                ScheduleType.DAILY -> LuminaScheduleChoice.DAILY
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> LuminaScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> LuminaScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> LuminaScheduleChoice.YEARLY
                else -> LuminaScheduleChoice.TODAY
            }
        )
    }
    var scheduleModified by remember(initial) { mutableStateOf(false) }
    var showAllSchedules by remember { mutableStateOf(false) }
    var selectedDaysMask by remember(initial) {
        mutableIntStateOf(
            initial?.scheduleDaysMask?.takeIf { it != 0 }
                ?: HabitScheduleEngine.maskFromDays(
                    setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY
                    )
                )
        )
    }
    var hourlyInterval by remember(initial) { mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12)) }
    var reminderEnabled by remember(initial) {
        mutableStateOf(initial?.let { it.reminderEnabled || it.reminderMode != ReminderMode.NONE } ?: false)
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
        mutableIntStateOf(initial?.reminderTimeMinutes ?: initial?.startTimeMinutes ?: (11 * 60))
    }
    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(`in`.evorez.executing.data.preferences.AppSettings())
        if (updated.notificationsEnabled) {
            reminderEnabled = true
            onEnsureRemindersEnabled()
        }
    }
    var smartReminders by remember { mutableStateOf(true) }
    var focusModeLinked by remember(initial) {
        mutableStateOf(initial?.type == HabitType.DURATION || initial == null)
    }

    var goalType by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.NUMERICAL -> LuminaGoalType.COUNT
                HabitType.BOOLEAN, HabitType.AVOIDANCE -> LuminaGoalType.NONE
                else -> LuminaGoalType.DURATION
            }
        )
    }
    var goalModified by remember(initial) { mutableStateOf(false) }
    var targetValue by remember(initial) {
        mutableIntStateOf(
            when (initial?.type) {
                HabitType.NUMERICAL -> initial.targetValue.toInt().coerceIn(1, 360)
                HabitType.DURATION -> (initial.targetValue.takeIf { it > 1.0 }?.toInt() ?: initial.durationMinutes).coerceIn(5, 360)
                else -> 50
            }
        )
    }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "") }
    var category by remember(initial) {
        mutableStateOf(initial?.category?.takeIf { it.isNotBlank() } ?: "Work & Productivity")
    }
    var showCategories by remember { mutableStateOf(false) }
    var colorKey by remember(initial) {
        mutableStateOf(
            initial?.colorKey?.takeIf { key -> LuminaSwatches.any { it.first == key } } ?: "violet"
        )
    }
    var linkedTrackerId by remember(initial) { mutableStateOf(initial?.linkedTrackerId) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current

    val visual = luminaHabitVisual(iconKey, colorKey)
    val selectedColor = LuminaSwatches.firstOrNull { it.first == colorKey }?.second ?: palette.violet
    val displayTitle = title.trim().ifEmpty { "Deep Work" }

    val repeatSummary = remember(scheduleChoice, selectedDaysMask, hourlyInterval) {
        when (scheduleChoice) {
            LuminaScheduleChoice.HOURLY -> "Every $hourlyInterval hr"
            LuminaScheduleChoice.TODAY -> "Today only"
            LuminaScheduleChoice.DAILY -> "Every day"
            LuminaScheduleChoice.WEEKLY -> {
                val days = DayOfWeek.entries.filter { (selectedDaysMask and HabitScheduleEngine.dayBit(it)) != 0 }
                when {
                    days.size == 7 -> "Every day"
                    days == listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY) -> "Mon – Fri"
                    days.isEmpty() -> "Weekly"
                    else -> days.joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
                }
            }
            LuminaScheduleChoice.MONTHLY -> "Monthly"
            LuminaScheduleChoice.YEARLY -> "Yearly"
        }
    }

    val targetChipLabel = when (goalType) {
        LuminaGoalType.DURATION -> "$targetValue ${unit.trim().ifBlank { "min" }}"
        LuminaGoalType.COUNT -> "$targetValue ${unit.trim().ifBlank { if (targetValue == 1) "time" else "times" }}"
        LuminaGoalType.NONE -> "None"
    }

    val hasUnsavedChanges = remember(initial, title, notes, selectedDateIso, isTopThree) {
        if (initial == null) {
            title.isNotBlank() || notes.isNotBlank() || isTopThree
        } else {
            title.trim() != initial.name ||
                notes.trim() != initial.notes ||
                selectedDateIso != initial.startDateIso ||
                isTopThree != initial.isTopThree
        }
    }

    fun requestClose() {
        if (hasUnsavedChanges && !isSubmitting) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = hasUnsavedChanges && !isSubmitting) {
        showDiscardDialog = true
    }

    val safeInsets = rememberSafeAreaInsets()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding()
            .padding(start = safeInsets.start, end = safeInsets.end, bottom = safeInsets.imeBottom),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Back + Title Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.size(48.dp),
                        cornerRadius = 999.dp,
                        onClick = {
                            haptics.buttonPress()
                            requestClose()
                        }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.a11y_back),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (initial != null) "Edit Habit" else "New Habit",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 26.sp
                            ),
                            color = palette.inkPrimary
                        )
                    }
                }
                if (initial == null && phase4Actions != null) {
                    androidx.compose.material3.IconButton(
                        onClick = {
                            haptics.buttonPress()
                            onBack()
                            phase4Actions.openSmartPaste(defaultDateIso)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.cardBg)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = stringResource(R.string.a11y_paste_multiple),
                            tint = palette.violet,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Live Hero Preview Card (matches 1167.png)
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val previewAccentBg = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                        colorKey = colorKey,
                        customColorHex = customColorHex,
                        isDark = palette.isDark
                    )?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: visual.badgeBg
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(previewAccentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewIconKey = if (iconManuallyPicked) iconKey else inferHabitIconKey(title, category, "")
                        if (emoji.isNotBlank()) {
                            Text(text = emoji, fontSize = 26.sp)
                        } else {
                            Image(
                                painter = painterResource(id = fluentHabitIconRes(previewIconKey, category, title)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = notes.trim().ifEmpty {
                                "Focused, distraction-free time to make real progress."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = palette.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.peachSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = palette.orange,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (initial != null) "Active" else "New habit",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                        color = palette.inkPrimary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violetSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = palette.violet,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "$repeatSummary, $targetChipLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                                        color = palette.violet
                                    )
                                }
                            }
                        }
                    }

                    // Rising 5-bar indicator on right
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        listOf(10.dp, 16.dp, 22.dp, 30.dp, 38.dp).forEachIndexed { idx, h ->
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(h)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(selectedColor.copy(alpha = 0.25f + idx * 0.16f))
                            )
                        }
                    }
                }
            }
        }

        // Appearance Row (Emoji, Icon, Accent Color)
        item {
            val appSettings = `in`.evorez.executing.ui.theme.LocalAppSettings.current
            `in`.evorez.executing.ui.components.HabitAppearanceRow(
                habitName = title.ifBlank { "Habit" },
                category = category,
                iconKey = iconKey,
                emoji = emoji,
                colorKey = colorKey,
                customColorHex = customColorHex,
                recentEmojis = appSettings.recentHabitEmojis,
                recentColorHexes = appSettings.recentHabitColorHexes,
                onApply = { newIcon, newEmoji, newColorKey, newCustomHex ->
                    iconKey = newIcon
                    emoji = newEmoji
                    colorKey = newColorKey
                    customColorHex = newCustomHex
                    iconManuallyPicked = true
                }
            )
        }

        // Habit Name Row
        item {
            LuminaFormRowCard(
                icon = Icons.Outlined.TextFields,
                iconTint = palette.violet,
                title = "Name",
                subtitle = ""
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardSoft)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (title.isEmpty()) {
                            Text(stringResource(R.string.ui_what_needs_to_get_done),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(palette.violet),
                            modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                        )
                    }
                    if (title.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.a11y_clear),
                            tint = palette.inkMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { title = "" }
                        )
                    }
                }
            }
        }

        // Icon + Color Theme 2-Column Card Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(0.92f),
                        cornerRadius = 18.dp,
                        onClick = {
                            haptics.buttonPress()
                            showAllIcons = !showAllIcons
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = palette.violet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(stringResource(R.string.ui_icon),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Text(stringResource(R.string.ui_choose),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.inkSecondary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(visual.badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(visual.icon, contentDescription = null, tint = selectedColor, modifier = Modifier.size(17.dp))
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.weight(1.35f),
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = palette.violet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(stringResource(R.string.ui_color),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                LuminaSwatches.forEach { (key, swatch) ->
                                    val selected = key == colorKey
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 2.dp else 0.dp,
                                                color = if (selected) palette.inkPrimary else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                colorKey = key
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showAllIcons) {
                    LuminaGlassCard(cornerRadius = 18.dp) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminaIconChoices.forEach { key ->
                                val selected = key == iconKey
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) selectedColor.copy(alpha = 0.22f) else palette.cardSoft)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) selectedColor else palette.cardBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            haptics.segmentSwitch()
                                            iconKey = key
                                            iconManuallyPicked = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = fluentHabitIconRes(key)),
                                        contentDescription = key,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Frequency Card (supports all 6 schedule choices cleanly)
        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(0.95f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                            Column {
                                Text(stringResource(R.string.ui_frequency), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_how_often), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(LuminaScheduleChoice.DAILY, LuminaScheduleChoice.WEEKLY).forEach { opt ->
                                val sel = scheduleChoice == opt
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violet else palette.cardSoft,
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        scheduleChoice = opt
                                        scheduleModified = true
                                    }
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (sel) Color.White else palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            val customSelected = scheduleChoice !in listOf(LuminaScheduleChoice.DAILY, LuminaScheduleChoice.WEEKLY)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (customSelected) palette.violet else palette.cardSoft,
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    showAllSchedules = !showAllSchedules
                                }
                            ) {
                                Text(
                                    text = if (customSelected) scheduleChoice.label else "More",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (customSelected) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAllSchedules) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LuminaScheduleChoice.entries.forEach { opt ->
                                val sel = scheduleChoice == opt
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violet else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (sel) palette.violet else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        scheduleChoice = opt
                                        scheduleModified = true
                                    }
                                ) {
                                    Text(
                                        text = opt.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) Color.White else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Repeat Days pills when Weekly is active
                    AnimatedVisibility(visible = scheduleChoice == LuminaScheduleChoice.WEEKLY) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ui_repeat_days),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DayOfWeek.entries.forEach { day ->
                                    val bit = HabitScheduleEngine.dayBit(day)
                                    val active = (selectedDaysMask and bit) != 0
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) palette.violet else palette.cardSoft,
                                        modifier = Modifier.clickable {
                                            haptics.segmentSwitch()
                                            val next = selectedDaysMask xor bit
                                            if (next != 0) selectedDaysMask = next
                                        }
                                    ) {
                                        Text(
                                            text = day.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                            color = if (active) Color.White else palette.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = scheduleChoice == LuminaScheduleChoice.HOURLY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.ui_repeat_interval), style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LuminaStepCircle(Icons.Outlined.Remove) { if (hourlyInterval > 1) hourlyInterval-- }
                                Text("Every $hourlyInterval hr", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                LuminaStepCircle(Icons.Outlined.Add) { if (hourlyInterval < 12) hourlyInterval++ }
                            }
                        }
                    }

                    run {
                        val today = rememberCurrentLocalDate()
                        val tomorrow = remember(today) { today.plusDays(1) }
                        val customLabel = if (selectedDateIso != today.toString() && selectedDateIso != tomorrow.toString()) {
                            runCatching { LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("MMM d")) }
                                .getOrDefault(selectedDateIso)
                        } else {
                            "Select Date"
                        }
                        val isCustom = selectedDateIso != today.toString() && selectedDateIso != tomorrow.toString()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Today" to today.toString(), "Tomorrow" to tomorrow.toString()).forEach { (lbl, iso) ->
                                val active = selectedDateIso == iso
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) palette.violet else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (active) palette.violet else palette.cardBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            haptics.segmentSwitch()
                                            selectedDateIso = iso
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                        Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) Color.White else palette.inkPrimary)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isCustom) palette.violet else palette.cardSoft,
                                border = BorderStroke(1.dp, if (isCustom) palette.violet else palette.cardBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        showDatePicker = true
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    Text(customLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (isCustom) Color.White else palette.inkPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reminder Time Card
        item {
            LuminaFormRowCard(
                icon = Icons.Outlined.NotificationsActive,
                iconTint = palette.violet,
                title = "Reminder Time",
                subtitle = if (reminderEnabled) "When should we remind you?" else "Off · Tap to pick time"
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSoft,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                haptics.buttonPress()
                                showReminderTimePicker = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.violet, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Set time",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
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
                            Text(stringResource(R.string.a11y_clear), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            haptics.segmentSwitch()
                            reminderEnabled = enabled
                            if (enabled) {
                                notifController.requestEnable()
                                onEnsureRemindersEnabled()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = resolveAccentOnColor(palette.violet),
                            checkedTrackColor = palette.violet,
                            uncheckedThumbColor = palette.inkMuted,
                            uncheckedTrackColor = palette.cardSoft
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
                    onVibrationChanged = { reminderVibrationEnabled = it },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Goal Type + Target Value Card
        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                            Column {
                                Text(stringResource(R.string.ui_goal_type_2), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_how_will_you_track), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            LuminaGoalType.entries.forEach { gt ->
                                val sel = goalType == gt
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violetSoft else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (sel) palette.violet else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        goalType = gt
                                        goalModified = true
                                        if (gt == LuminaGoalType.DURATION && targetValue < 5) targetValue = 30
                                        if (gt == LuminaGoalType.COUNT && targetValue > 20) targetValue = 8
                                    }
                                ) {
                                    Text(
                                        text = gt.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (sel) palette.violet else palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = goalType != LuminaGoalType.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.ui_target_value),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.cardSoft)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                LuminaStepCircle(Icons.Outlined.Remove) {
                                    val step = if (goalType == LuminaGoalType.DURATION) 5 else 1
                                    if (targetValue > step) targetValue -= step
                                }
                                Text(
                                    text = if (goalType == LuminaGoalType.DURATION) "$targetValue min" else "$targetValue",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                LuminaStepCircle(Icons.Outlined.Add) {
                                    val step = if (goalType == LuminaGoalType.DURATION) 5 else 1
                                    if (targetValue < 240) targetValue += step
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LuminaFormRowCard(
                    icon = Icons.Outlined.FolderOpen,
                    iconTint = palette.violet,
                    title = "Category",
                    subtitle = "Keep your habits organized",
                    onClick = { showCategories = !showCategories }
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSoft,
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Outlined.WorkOutline, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                AnimatedVisibility(visible = showCategories) {
                    LuminaGlassCard(cornerRadius = 18.dp) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LuminaCategories.forEach { cat ->
                                val sel = cat == category
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violet else palette.cardSoft,
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        category = cat
                                        showCategories = false
                                    }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) Color.White else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible More Options (Priority, Smart Reminders, Focus Mode, Notes, Linked Tracker)
        item {
            LuminaGlassCard(
                cornerRadius = 18.dp,
                onClick = {
                    haptics.buttonPress()
                    showMoreOptions = !showMoreOptions
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showMoreOptions) "Hide More Options" else "More Options (Priority, Notes, Sync)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.violet
                    )
                }
            }
        }

        if (showMoreOptions) {
            item {
                LuminaGlassCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.ui_pin_to_top_3_priorities), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_feature_this_habit_in_daily_top_3), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                            }
                            Switch(
                                checked = isTopThree,
                                onCheckedChange = {
                                    haptics.segmentSwitch()
                                    isTopThree = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = resolveAccentOnColor(palette.violet),
                                    checkedTrackColor = palette.violet,
                                    uncheckedThumbColor = palette.inkMuted,
                                    uncheckedTrackColor = palette.cardSoft
                                )
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(stringResource(R.string.ui_smart_reminders), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                    Text(stringResource(R.string.ui_gentle_nudges_around_your_routine), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                                }
                            }
                            Switch(
                                checked = smartReminders,
                                onCheckedChange = {
                                    haptics.segmentSwitch()
                                    smartReminders = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = resolveAccentOnColor(palette.violet),
                                    checkedTrackColor = palette.violet,
                                    uncheckedThumbColor = palette.inkMuted,
                                    uncheckedTrackColor = palette.cardSoft
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.HourglassEmpty, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(stringResource(R.string.ui_focus_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                    Text(stringResource(R.string.ui_pair_this_habit_with_focus_timer), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                                }
                            }
                            Switch(
                                checked = focusModeLinked,
                                onCheckedChange = {
                                    haptics.segmentSwitch()
                                    focusModeLinked = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = resolveAccentOnColor(palette.violet),
                                    checkedTrackColor = palette.violet,
                                    uncheckedThumbColor = palette.inkMuted,
                                    uncheckedTrackColor = palette.cardSoft
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(0.75f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(stringResource(R.string.ui_notes), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                    Text(stringResource(R.string.ui_motivation_or_tips), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = palette.inkSecondary)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.cardSoft)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                if (notes.isEmpty()) {
                                    Text(stringResource(R.string.ui_no_distractions_stay_steady), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                                }
                                BasicTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    maxLines = 2,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.inkPrimary),
                                    cursorBrush = SolidColor(palette.violet),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (goalType != LuminaGoalType.NONE && trackers.isNotEmpty()) {
                val probeType = if (goalType == LuminaGoalType.DURATION) HabitType.DURATION else HabitType.NUMERICAL
                val probeHabit = (initial ?: HabitEntity(name = title.ifBlank { "Probe" }, startDateIso = selectedDateIso))
                    .copy(type = probeType, unit = unit)
                val compatible = LinkedTrackerEngine.compatibleTrackersForHabit(probeHabit, trackers)
                if (compatible.isNotEmpty()) {
                    item {
                        LuminaGlassCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.ui_link_to_personal_tracker), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_optional_sync_logs_while_keeping_separate_goals), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf<PersonalTrackerEntity?>(null).plus(compatible).forEach { tr ->
                                        val selected = linkedTrackerId == tr?.id
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) palette.violetSoft else palette.cardSoft,
                                            border = BorderStroke(1.dp, if (selected) palette.violet else palette.cardBorder),
                                            modifier = Modifier.clickable {
                                                haptics.buttonPress()
                                                linkedTrackerId = tr?.id
                                                if (tr != null && unit.isBlank()) unit = tr.unit
                                            }
                                        ) {
                                            Text(
                                                text = tr?.let { "${it.name} (${it.unit})" } ?: "None",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) palette.violet else palette.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

        if (saveErrorMessage != null) {
            item {
                Text(
                    text = saveErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Schedule Summary Card (matches 1167.png lavender summary card)
        item {
            LuminaGlassCard(
                cornerRadius = 20.dp,
                tint = palette.violetSoft.copy(alpha = 0.72f),
                borderColor = palette.violet.copy(alpha = 0.22f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                        Column {
                            Text(stringResource(R.string.ui_schedule_summary), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_a_quick_look_at_how_this_habit_will_run), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(repeatSummary, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_cadence), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Off",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_reminder_2), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(targetChipLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_per_session), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
            }
        }

        // Full-width Gradient Create Habit CTA
        item {
            val canSubmit = title.trim().isNotEmpty() && !isSubmitting
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (canSubmit) {
                            Brush.horizontalGradient(listOf(palette.violet, palette.indigo))
                        } else {
                            Brush.horizontalGradient(listOf(palette.cardSoft, palette.cardSoft))
                        }
                    )
                    .clickable(enabled = canSubmit) {
                        isSubmitting = true
                        val resolvedType = when {
                            !goalModified && initial?.type == HabitType.AVOIDANCE -> HabitType.AVOIDANCE
                            goalType == LuminaGoalType.DURATION -> HabitType.DURATION
                            goalType == LuminaGoalType.COUNT -> HabitType.NUMERICAL
                            else -> HabitType.BOOLEAN
                        }
                        val resolvedUnit = when (resolvedType) {
                            HabitType.DURATION -> unit.trim().ifBlank { "min" }
                            HabitType.NUMERICAL -> unit.trim().ifBlank { "times" }
                            HabitType.BOOLEAN, HabitType.AVOIDANCE -> ""
                        }
                        val resolvedScheduleType = if (!scheduleModified && initial != null) initial.scheduleType else scheduleChoice.type
                        val resolvedDaysMask = when {
                            scheduleChoice == LuminaScheduleChoice.WEEKLY -> selectedDaysMask
                            initial != null -> initial.scheduleDaysMask
                            else -> 0b1111111
                        }
                        val resolvedFreqTarget = if (!scheduleModified && initial != null) {
                            initial.frequencyTarget
                        } else {
                            when (scheduleChoice) {
                                LuminaScheduleChoice.WEEKLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 5
                                LuminaScheduleChoice.MONTHLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 12
                                else -> initial?.frequencyTarget ?: 1
                            }
                        }
                        val resolvedTrackerId = if (goalType == LuminaGoalType.NONE) null else linkedTrackerId
                        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                        val base = initial ?: HabitEntity(name = title.trim().ifEmpty { "Deep Work" }, startDateIso = defaultDateIso)
                        val entity = base.copy(
                            name = title.trim().ifEmpty { "Deep Work" },
                            description = notes.trim().ifEmpty { base.description },
                            category = category,
                            iconKey = if (iconManuallyPicked) iconKey else inferHabitIconKey(title.trim(), category, ""),
                            emoji = emoji.trim(),
                            colorKey = colorKey,
                            customColorHex = customColorHex,
                            type = resolvedType,
                            targetValue = when (resolvedType) {
                                HabitType.DURATION, HabitType.NUMERICAL -> targetValue.toDouble()
                                else -> 1.0
                            },
                            unit = resolvedUnit,
                            scheduleType = resolvedScheduleType,
                            scheduleDaysMask = resolvedDaysMask,
                            frequencyTarget = resolvedFreqTarget,
                            intervalDays = if (resolvedScheduleType == ScheduleType.HOURLY) hourlyInterval else base.intervalDays,
                            startDateIso = selectedDateIso,
                            startTimeMinutes = if (reminderEnabled) (base.startTimeMinutes ?: reminderMinutes) else null,
                            durationMinutes = if (resolvedType == HabitType.DURATION) targetValue else base.durationMinutes,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = if (reminderEnabled) reminderMode else ReminderMode.NONE,
                            reminderSoundUri = reminderSoundUri,
                            reminderVibrationEnabled = reminderVibrationEnabled,
                            isTopThree = isTopThree,
                            notes = notes.trim(),
                            linkedTrackerId = resolvedTrackerId
                        )
                        val conflict = if (initial != null &&
                            selectedTracker != null &&
                            initial.linkedTrackerId != selectedTracker.id &&
                            phase4Actions != null
                        ) {
                            LinkedTrackerEngine.detectLinkConflict(
                                habit = entity,
                                tracker = selectedTracker,
                                habitLogs = habitLogs,
                                trackerLogs = trackerLogs,
                                dateIso = LocalDate.now().toString(),
                                waterCupSizeMl = waterCupSizeMl
                            )
                        } else null
                        if (conflict != null && conflict.hasConflict && selectedTracker != null) {
                            isSubmitting = false
                            pendingLinkConflict = Triple(entity, selectedTracker, conflict)
                        } else {
                            submitHabitEditorSave(
                                scope = saveScope,
                                phase4Actions = phase4Actions,
                                candidate = entity,
                                alreadySavedHabitId = persistedHabitId,
                                onRecordPersistedHabitId = { persistedHabitId = it },
                                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                haptics = haptics,
                                onFallbackSyncSave = onSave,
                                onPersistedClose = { onBack() },
                                onSubmittingChanged = { isSubmitting = it },
                                onError = { saveErrorMessage = it }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val ctaOnColor = resolveAccentOnColor(palette.violet)
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = ctaOnColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (initial != null) "Save Changes" else "Create Habit",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ctaOnColor
                    )
                }
            }
        }
    }

    if (showReminderTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = reminderMinutes,
            title = if (reminderMode == ReminderMode.ALARM) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = title.trim().ifBlank { "New Habit" },
            taskSubtitle = "${scheduleChoice.label} habit",
            taskIconKey = iconKey,
            taskCategory = category,
            repeatLabel = when (scheduleChoice) {
                LuminaScheduleChoice.DAILY -> "Every day"
                LuminaScheduleChoice.TODAY -> "Today only"
                LuminaScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                LuminaScheduleChoice.WEEKLY -> "Weekly"
                LuminaScheduleChoice.MONTHLY -> "Monthly"
                LuminaScheduleChoice.YEARLY -> "Yearly"
            },
            showReminderToggle = true,
            initialReminderEnabled = reminderEnabled,
            initialReminderMode = reminderMode,
            onDismiss = { showReminderTimePicker = false },
            onClearTime = {
                reminderEnabled = false
                reminderMode = ReminderMode.NONE
                showReminderTimePicker = false
            },
            onConfirm = { h, m ->
                reminderMinutes = h * 60 + m
                reminderEnabled = true
                notifController.requestEnable()
                onEnsureRemindersEnabled()
                showReminderTimePicker = false
            },
            onConfirmWithOptions = { h, m, enabled, mode ->
                reminderMinutes = h * 60 + m
                reminderEnabled = enabled
                reminderMode = if (enabled) mode else ReminderMode.NOTIFICATION
                if (enabled) {
                    notifController.requestEnable()
                    onEnsureRemindersEnabled()
                }
                showReminderTimePicker = false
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
                    onPersistedClose = { onBack() },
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
                    Text(stringResource(R.string.ui_select), color = palette.violet, fontWeight = FontWeight.Bold)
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
            text = { Text(stringResource(R.string.ui_your_current_draft_will_be_lost_if_you_go_back_now), color = palette.inkSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.a11y_discard), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.ui_keep_editing), color = palette.violet)
                }
            }
        )
    }
}

@Composable
private fun LuminaFormRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(cornerRadius = 18.dp, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.weight(0.95f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing()
        }
    }
}

@Composable
private fun LuminaStepCircle(icon: ImageVector, onClick: () -> Unit) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable {
                haptics.buttonPress()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(15.dp))
    }
}

package `in`.evorez.executing.ui.screens.neon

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.unit.Dp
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
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.components.inferHabitIconKey
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.submitHabitEditorSave
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class NeonScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private enum class NeonGoalType(val label: String) {
    DURATION("Duration"),
    COUNT("Count"),
    NONE("None")
}

private val NeonIconChoices = listOf(
    "laptop", "reading", "fitness", "mindfulness", "water", "sleep", "coding", "journal"
)

private val NeonCategories = listOf(
    "Productivity", "Fitness", "Learning", "Mindfulness", "Hydration", "Sleep", "Work", "Discipline"
)

private val NeonSwatches = listOf(
    "cyan" to Color(0xFF00F5D4),
    "magenta" to Color(0xFFFF00B8),
    "lime" to Color(0xFFB5FF00),
    "violet" to Color(0xFF8B35FF),
    "sapphire" to Color(0xFF00E5FF)
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NeonCreateHabitScreen(
    initial: HabitEntity? = null,
    currentStreak: Int = 0,
    defaultDateIso: String = LocalDate.now().toString(),
    bottomClearance: Dp = 104.dp,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    waterCupSizeMl: Int = 250,
    onCancelEdit: (() -> Unit)? = null,
    onEnsureRemindersEnabled: (() -> Unit)? = null,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val saveScope = rememberCoroutineScope()
    var showTimePicker by remember { mutableStateOf(false) }
    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(`in`.evorez.executing.data.preferences.AppSettings())
        if (updated.notificationsEnabled) onEnsureRemindersEnabled?.invoke()
    }

    var title by rememberSaveable(initial?.id) { mutableStateOf(initial?.name ?: "") }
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
                ScheduleType.HOURLY -> NeonScheduleChoice.HOURLY
                ScheduleType.ONCE -> NeonScheduleChoice.TODAY
                ScheduleType.DAILY -> NeonScheduleChoice.DAILY
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> NeonScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> NeonScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> NeonScheduleChoice.YEARLY
                else -> NeonScheduleChoice.TODAY
            }
        )
    }
    var scheduleModified by remember(initial) { mutableStateOf(false) }
    var showAllSchedules by remember { mutableStateOf(false) }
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
        mutableIntStateOf(initial?.reminderTimeMinutes ?: initial?.startTimeMinutes ?: (10 * 60))
    }
    var goalType by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.NUMERICAL -> NeonGoalType.COUNT
                HabitType.BOOLEAN, HabitType.AVOIDANCE -> NeonGoalType.NONE
                else -> NeonGoalType.DURATION
            }
        )
    }
    var goalModified by remember(initial) { mutableStateOf(false) }
    var targetValue by remember(initial) {
        mutableIntStateOf(
            when (initial?.type) {
                HabitType.DURATION -> (initial.targetValue.takeIf { it > 1.0 }?.toInt() ?: initial.durationMinutes).coerceAtLeast(1)
                else -> (initial?.targetValue?.toInt() ?: 60).coerceAtLeast(1)
            }
        )
    }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "") }
    var selectedCategory by remember(initial) {
        mutableStateOf(initial?.category?.takeIf { it.isNotBlank() } ?: "Productivity")
    }
    var showCategories by remember { mutableStateOf(false) }
    var selectedColorKey by remember(initial) {
        mutableStateOf(initial?.colorKey?.takeIf { k -> NeonSwatches.any { it.first == k } } ?: "cyan")
    }
    var linkedTrackerId by remember(initial) { mutableStateOf(initial?.linkedTrackerId) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current

    val activeSwatch = NeonSwatches.firstOrNull { it.first == selectedColorKey }?.second ?: palette.cyan
    val previewScheduleLabel = remember(initial, scheduleChoice, scheduleModified) {
        if (!scheduleModified && initial != null) {
            when (initial.scheduleType) {
                ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
                ScheduleType.EVERY_N_DAYS -> "Every ${initial.intervalDays}d"
                ScheduleType.CUSTOM -> "Custom"
                else -> scheduleChoice.label
            }
        } else {
            scheduleChoice.label
        }
    }
    val previewUnitSuffix = unit.trim().ifBlank { if (targetValue == 1) "time" else "times" }

    val hasUnsavedChanges = remember(initial, title, selectedDateIso, isTopThree) {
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
            onCancelEdit?.invoke()
        }
    }

    BackHandler(enabled = onCancelEdit != null && hasUnsavedChanges && !isSubmitting) {
        showDiscardDialog = true
    }

    val safeInsets = rememberSafeAreaInsets()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding()
            .padding(start = safeInsets.start, end = safeInsets.end, bottom = safeInsets.imeBottom),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (initial == null) "New Habit" else "Edit Habit",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                }
                if (initial == null && phase4Actions != null) {
                    androidx.compose.material3.IconButton(
                        onClick = {
                            haptics.buttonPress()
                            onCancelEdit?.invoke()
                            phase4Actions.openSmartPaste(defaultDateIso)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.cardSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = stringResource(R.string.a11y_paste_multiple),
                            tint = palette.cyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (onCancelEdit != null) {
                    TextButton(
                        onClick = { requestClose() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.a11y_cancel),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.cyan
                        )
                    }
                }
            }
        }

        // Hero Preview Card (Cyberpunk Mission Preview)
        item {
            NeonGlassCard(
                cornerRadius = 20.dp,
                borderBrush = Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.65f), palette.magenta.copy(alpha = 0.7f)))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    NeonCyberCityHeaderArt(
                        modifier = Modifier.matchParentSize()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val badgeShape = CyberChamferShape(cutDp = 8.dp)
                        val resolvedPreviewSwatch = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                            colorKey = selectedColorKey,
                            customColorHex = customColorHex,
                            isDark = palette.isDark
                        ) ?: activeSwatch
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(badgeShape)
                                .background(resolvedPreviewSwatch.copy(alpha = 0.16f))
                                .border(1.4.dp, resolvedPreviewSwatch, badgeShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val previewIconKey = if (iconManuallyPicked) iconKey else inferHabitIconKey(title, selectedCategory, "")
                            if (emoji.isNotBlank()) {
                                Text(text = emoji, fontSize = 24.sp)
                            } else {
                                Image(
                                    painter = painterResource(id = fluentHabitIconRes(previewIconKey, selectedCategory, title)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                    Text(
                                        text = title.trim().ifEmpty { "Deep Work" },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.cardSoft,
                                    border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.7f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.flameOrange, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = if (initial != null) "$currentStreak-day streak" else "New habit",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = palette.inkPrimary
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$selectedCategory · $previewScheduleLabel" +
                                    when (goalType) {
                                        NeonGoalType.DURATION -> " · $targetValue ${unit.trim().ifBlank { "min" }}"
                                        NeonGoalType.COUNT -> " · $targetValue $previewUnitSuffix"
                                        NeonGoalType.NONE -> ""
                                    },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Appearance row (Emoji, Icon, Accent Color)
        item {
            val appSettings = `in`.evorez.executing.ui.theme.LocalAppSettings.current
            `in`.evorez.executing.ui.components.HabitAppearanceRow(
                habitName = title.ifBlank { "Habit" },
                category = selectedCategory,
                iconKey = iconKey,
                emoji = emoji,
                colorKey = selectedColorKey,
                customColorHex = customColorHex,
                recentEmojis = appSettings.recentHabitEmojis,
                recentColorHexes = appSettings.recentHabitColorHexes,
                onApply = { newIcon, newEmoji, newColorKey, newCustomHex ->
                    iconKey = newIcon
                    emoji = newEmoji
                    selectedColorKey = newColorKey
                    customColorHex = newCustomHex
                    iconManuallyPicked = true
                }
            )
        }

        // Habit Name row
        item {
            NeonSettingRowCard(
                icon = Icons.Outlined.Edit,
                title = "Name",
                subtitle = ""
            ) {
                Box(
                    modifier = Modifier
                        .width(155.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.cardSoft)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(palette.cyan),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(stringResource(R.string.ui_what_needs_to_get_done), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                    )
                }
            }
        }

        // Icon row
        item {
            NeonGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonRowLeadIcon(Icons.Outlined.GridView)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_icon), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_choose_an_icon), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NeonIconChoices.take(4).forEach { key ->
                                val selected = iconKey == key
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) palette.cyan.copy(alpha = 0.18f) else palette.cardSoft)
                                        .border(1.2.dp, if (selected) palette.cyan else palette.cardBorder, CircleShape)
                                        .clickable {
                                            haptics.buttonPress()
                                            iconKey = key
                                            iconManuallyPicked = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = fluentHabitIconRes(key)),
                                        contentDescription = key,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardSoft)
                                    .border(1.dp, palette.cardBorder, CircleShape)
                                    .clickable { showAllIcons = !showAllIcons },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.MoreHoriz, contentDescription = stringResource(R.string.a11y_more_icons), tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    AnimatedVisibility(visible = showAllIcons) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonIconChoices.drop(4).forEach { key ->
                                val selected = iconKey == key
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.cyan.copy(alpha = 0.2f) else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (selected) palette.cyan else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.buttonPress()
                                        iconKey = key
                                        iconManuallyPicked = true
                                    }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Image(
                                            painter = painterResource(id = fluentHabitIconRes(key)),
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(key.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = palette.inkPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Frequency row (All 6 schedules!)
        item {
            NeonGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonRowLeadIcon(Icons.Outlined.CalendarToday)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_frequency), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_how_often_do_you_do_it), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.cardSoft,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.clickable { showAllSchedules = !showAllSchedules }
                        ) {
                            Text(
                                text = if (showAllSchedules) "Less" else "More",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.cyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val visibleChoices = if (showAllSchedules) NeonScheduleChoice.entries
                        else listOf(NeonScheduleChoice.DAILY, NeonScheduleChoice.WEEKLY, NeonScheduleChoice.TODAY, NeonScheduleChoice.HOURLY)
                        visibleChoices.forEach { choice ->
                            val selected = scheduleChoice == choice
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, if (selected) palette.cyan else palette.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (selected) Modifier.background(Brush.horizontalGradient(listOf(palette.cyan, palette.violet)))
                                        else Modifier.background(palette.cardSoft)
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        scheduleChoice = choice
                                        scheduleModified = true
                                    }
                            ) {
                                Text(
                                    text = choice.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    if (scheduleChoice == NeonScheduleChoice.HOURLY) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_interval), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            listOf(1, 2, 3, 4, 6).forEach { hrs ->
                                val active = hourlyInterval == hrs
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) palette.cyan.copy(alpha = 0.2f) else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (active) palette.cyan else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        hourlyInterval = hrs
                                        scheduleModified = true
                                    }
                                ) {
                                    Text("${hrs}h", style = MaterialTheme.typography.labelSmall, color = if (active) palette.cyan else palette.inkPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                }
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
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) palette.cyan.copy(alpha = 0.22f) else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (active) palette.cyan else palette.cardBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            haptics.buttonPress()
                                            selectedDateIso = iso
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                        Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) palette.cyan else palette.inkPrimary)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCustom) palette.cyan.copy(alpha = 0.22f) else palette.cardSoft,
                                border = BorderStroke(1.dp, if (isCustom) palette.cyan else palette.cardBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        showDatePicker = true
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                                    Text(customLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (isCustom) palette.cyan else palette.inkPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reminder Time (12h AM/PM)
        item {
            NeonSettingRowCard(
                icon = Icons.Outlined.NotificationsActive,
                title = "Reminder Time",
                subtitle = if (reminderEnabled) "Get a reminder to stay on track." else "Off · Tap to pick time"
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSoft,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showTimePicker = true }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Set time",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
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
                        onCheckedChange = { enable ->
                            haptics.buttonPress()
                            reminderEnabled = enable
                            if (enable) {
                                notifController.requestEnable()
                                onEnsureRemindersEnabled?.invoke()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = resolveAccentOnColor(palette.cyan),
                            checkedTrackColor = palette.cyan,
                            uncheckedThumbColor = palette.inkSecondary,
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

        // Goal Type (spacious card so labels never truncate)
        item {
            NeonGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonRowLeadIcon(Icons.Outlined.TrackChanges)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_goal_type_2), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_what_are_you_tracking), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(NeonGoalType.COUNT, NeonGoalType.DURATION, NeonGoalType.NONE).forEach { gt ->
                            val selected = goalType == gt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .then(
                                        if (selected) Modifier.background(Brush.horizontalGradient(listOf(palette.cyan, palette.violet)))
                                        else Modifier.background(palette.cardSoft).border(1.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                                    )
                                    .clickable {
                                        haptics.segmentSwitch()
                                        goalType = gt
                                        goalModified = true
                                        if (gt == NeonGoalType.COUNT && targetValue <= 1 && initial?.type != HabitType.NUMERICAL) targetValue = 2
                                        if (gt == NeonGoalType.DURATION) {
                                            if (targetValue < 10) targetValue = 30
                                            if (unit.isBlank()) unit = "min"
                                        }
                                        if (gt == NeonGoalType.NONE) targetValue = 1
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(gt.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else palette.inkSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Duration or Count stepper
        if (goalType != NeonGoalType.NONE) {
            item {
                NeonGlassCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonRowLeadIcon(Icons.Outlined.HourglassEmpty)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (goalType == NeonGoalType.DURATION) "Duration" else "Target Count", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_how_much_each_time), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NeonCircleIconButton(
                                    icon = Icons.Outlined.Remove,
                                    contentDescription = stringResource(R.string.a11y_decrease),
                                    onClick = {
                                        haptics.buttonPress()
                                        val step = if (goalType == NeonGoalType.DURATION) 5 else 1
                                        targetValue = (targetValue - step).coerceAtLeast(1)
                                    },
                                    size = 30.dp
                                )
                                Text(
                                    text = if (goalType == NeonGoalType.DURATION) "$targetValue min" else "$targetValue",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                NeonCircleIconButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.a11y_increase),
                                    onClick = {
                                        haptics.buttonPress()
                                        val step = if (goalType == NeonGoalType.DURATION) 5 else 1
                                        targetValue = (targetValue + step).coerceAtMost(360)
                                    },
                                    size = 30.dp
                                )
                            }
                        }
                        if (goalType == NeonGoalType.COUNT) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.ui_unit), style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                                Box(
                                    modifier = Modifier
                                        .width(155.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    BasicTextField(
                                        value = unit,
                                        onValueChange = { unit = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.inkPrimary, fontWeight = FontWeight.SemiBold),
                                        cursorBrush = SolidColor(palette.cyan),
                                        decorationBox = { inner ->
                                            if (unit.isEmpty()) {
                                                Text(stringResource(R.string.ui_cups_pages_times), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category row
        item {
            NeonGlassCard(cornerRadius = 16.dp, onClick = { showCategories = !showCategories }) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonRowLeadIcon(Icons.Outlined.Layers)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_category_2), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_group_your_habit), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardSoft,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.WorkOutline, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(14.dp))
                                Text(selectedCategory, style = MaterialTheme.typography.labelMedium, color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    AnimatedVisibility(visible = showCategories) {
                        val categoryChoices = remember(selectedCategory) {
                            (listOf(selectedCategory) + NeonCategories).distinct()
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categoryChoices.forEach { cat ->
                                val active = selectedCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) palette.cyan.copy(alpha = 0.2f) else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (active) palette.cyan else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.buttonPress()
                                        selectedCategory = cat
                                        showCategories = false
                                    }
                                ) {
                                    Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) palette.cyan else palette.inkPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible More Options (Priority, Color, Linked Tracker)
        item {
            NeonGlassCard(cornerRadius = 16.dp, onClick = {
                haptics.buttonPress()
                showMoreOptions = !showMoreOptions
            }) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (showMoreOptions) "Hide More Options" else "More Options (Priority, Color, Sync)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = if (showMoreOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.cyan
                        )
                    }
                    AnimatedVisibility(visible = showMoreOptions) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ui_pin_to_top_3_priorities), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                    Text(stringResource(R.string.ui_feature_this_mission_in_daily_top_3), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                                }
                                Switch(
                                    checked = isTopThree,
                                    onCheckedChange = {
                                        haptics.buttonPress()
                                        isTopThree = it
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.cyan)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.ui_color), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NeonSwatches.forEach { (key, col) ->
                                        val selected = selectedColorKey == key
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptics.buttonPress()
                                                    selectedColorKey = key
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(col)
                                                    .then(if (selected) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier)
                                            )
                                        }
                                    }
                                }
                            }

                            if (goalType != NeonGoalType.NONE && trackers.isNotEmpty()) {
                                val probeType = if (goalType == NeonGoalType.DURATION) HabitType.DURATION else HabitType.NUMERICAL
                                val probeHabit = (initial ?: HabitEntity(name = title.ifBlank { "Probe" }, startDateIso = selectedDateIso))
                                    .copy(type = probeType, unit = unit)
                                val compatible = LinkedTrackerEngine.compatibleTrackersForHabit(probeHabit, trackers)
                                if (compatible.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.ui_link_to_personal_tracker), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf<PersonalTrackerEntity?>(null).plus(compatible).forEach { tr ->
                                                val active = linkedTrackerId == tr?.id
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (active) palette.cyan.copy(alpha = 0.2f) else palette.cardSoft,
                                                    border = BorderStroke(1.dp, if (active) palette.cyan else palette.cardBorder),
                                                    modifier = Modifier.clickable {
                                                        haptics.buttonPress()
                                                        linkedTrackerId = tr?.id
                                                        if (tr != null && unit.isBlank()) unit = tr.unit
                                                    }
                                                ) {
                                                    Text(
                                                        text = tr?.let { "${it.name} (${it.unit})" } ?: "None",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (active) palette.cyan else palette.inkPrimary,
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

        // Gradient CTA button (+ Create Habit)
        item {
            val enabled = title.trim().isNotEmpty() && !isSubmitting
            val ctaShape = CyberChamferShape(cutDp = 11.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(ctaShape)
                    .background(
                        if (enabled) Brush.horizontalGradient(listOf(palette.lime, palette.cyan, palette.magenta))
                        else Brush.horizontalGradient(listOf(palette.cardSoft, palette.cardSoft))
                    )
                    .border(
                        width = 1.dp,
                        color = if (enabled) Color.White.copy(alpha = 0.35f) else palette.cardBorder,
                        shape = ctaShape
                    )
                    .clickable(enabled = enabled) {
                        isSubmitting = true
                        haptics.saveSuccess()
                        val trimmed = title.trim()
                        val mappedType = when {
                            !goalModified && initial?.type == HabitType.AVOIDANCE -> HabitType.AVOIDANCE
                            goalType == NeonGoalType.COUNT -> HabitType.NUMERICAL
                            goalType == NeonGoalType.DURATION -> HabitType.DURATION
                            else -> HabitType.BOOLEAN
                        }
                        val resolvedTarget = if (goalType == NeonGoalType.NONE) 1.0 else targetValue.toDouble()
                        val resolvedUnit = when (mappedType) {
                            HabitType.DURATION -> unit.trim().ifBlank { "min" }
                            HabitType.NUMERICAL -> unit.trim()
                            HabitType.BOOLEAN, HabitType.AVOIDANCE -> ""
                        }
                        val resolvedIconKey = if (iconManuallyPicked) iconKey else inferHabitIconKey(trimmed, selectedCategory, "")
                        val resolvedScheduleType = if (!scheduleModified && initial != null) initial.scheduleType else scheduleChoice.type
                        val resolvedInterval = if (resolvedScheduleType == ScheduleType.HOURLY) hourlyInterval else (initial?.intervalDays ?: 2)
                        val resolvedFrequencyTarget = if (!scheduleModified && initial != null) {
                            initial.frequencyTarget
                        } else {
                            when (scheduleChoice) {
                                NeonScheduleChoice.WEEKLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 3
                                NeonScheduleChoice.MONTHLY -> initial?.frequencyTarget?.takeIf { it > 0 } ?: 12
                                else -> initial?.frequencyTarget ?: 1
                            }
                        }
                        val resolvedStartDate = selectedDateIso
                        val resolvedTrackerId = if (goalType == NeonGoalType.NONE) null else linkedTrackerId
                        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                        val base = initial ?: HabitEntity(
                            name = trimmed,
                            category = selectedCategory,
                            iconKey = resolvedIconKey,
                            colorKey = selectedColorKey,
                            type = mappedType,
                            targetValue = resolvedTarget,
                            unit = resolvedUnit,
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
                            category = selectedCategory,
                            iconKey = resolvedIconKey,
                            emoji = emoji.trim(),
                            colorKey = selectedColorKey,
                            customColorHex = customColorHex,
                            type = mappedType,
                            targetValue = resolvedTarget,
                            unit = resolvedUnit,
                            durationMinutes = if (mappedType == HabitType.DURATION) targetValue else base.durationMinutes,
                            scheduleType = resolvedScheduleType,
                            intervalDays = resolvedInterval,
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
                                onPersistedClose = { onCancelEdit?.invoke() },
                                onSubmittingChanged = { isSubmitting = it },
                                onError = { saveErrorMessage = it }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = if (enabled) Color(0xFF050814) else palette.inkMuted, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (initial == null) "CREATE HABIT" else "SAVE CHANGES",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                        color = if (enabled) Color(0xFF050814) else palette.inkMuted
                    )
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = reminderMinutes,
            title = if (reminderMode == ReminderMode.ALARM) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = title.trim().ifBlank { "New Mission" },
            taskSubtitle = "${scheduleChoice.label} mission",
            taskIconKey = iconKey,
            taskCategory = selectedCategory,
            repeatLabel = when (scheduleChoice) {
                NeonScheduleChoice.DAILY -> "Every day"
                NeonScheduleChoice.TODAY -> "Today only"
                NeonScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                NeonScheduleChoice.WEEKLY -> "Weekly"
                NeonScheduleChoice.MONTHLY -> "Monthly"
                NeonScheduleChoice.YEARLY -> "Yearly"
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
            onConfirm = { h, m ->
                reminderMinutes = h * 60 + m
                reminderEnabled = true
                notifController.requestEnable()
                onEnsureRemindersEnabled?.invoke()
                showTimePicker = false
            },
            onConfirmWithOptions = { h, m, enabled, mode ->
                reminderMinutes = h * 60 + m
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
                    onPersistedClose = { onCancelEdit?.invoke() },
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
                    Text(stringResource(R.string.ui_select), color = palette.cyan, fontWeight = FontWeight.Bold)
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
            text = { Text(stringResource(R.string.ui_your_current_draft_will_be_lost_if_you_exit_now), color = palette.inkSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onCancelEdit?.invoke()
                    }
                ) {
                    Text(stringResource(R.string.a11y_discard), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.ui_keep_editing), color = palette.cyan)
                }
            }
        )
    }
}

@Composable
private fun NeonRowLeadIcon(icon: ImageVector) {
    val palette = LocalNeonColors.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.violet.copy(alpha = 0.16f))
            .border(1.dp, palette.violet.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.violet, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun NeonSettingRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(cornerRadius = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeonRowLeadIcon(icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            trailing()
        }
    }
}

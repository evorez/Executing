package `in`.evorez.executing.ui.screens.mochi

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import `in`.evorez.executing.domain.model.HabitScheduleSpec
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.TrackerLinkConflictDialog
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.components.submitHabitEditorSave
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val MochiIconChoices = listOf(
    "book" to "Reading",
    "workout" to "Fitness",
    "water" to "Hydration",
    "medit" to "Mindfulness",
    "code" to "Deep Work",
    "sleep" to "Sleep",
    "journal" to "Journal",
    "focus" to "Focus"
)

private enum class MochiFreqTab(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    CUSTOM("Custom")
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MochiCreateHabitScreen(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    waterCupSizeMl: Int = 250,
    onEnsureRemindersEnabled: () -> Unit,
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalMochiColors.current
    val haptics = LocalExecutingHaptics.current
    val saveScope = rememberCoroutineScope()
    val reduced = ExecutingTheme.reduceMotion

    val parsedInitialSpec = remember(initial?.id) {
        if (initial == null) {
            HabitScheduleSpec(type = ScheduleType.ONCE)
        } else {
            HabitScheduleSpec(
                type = initial.scheduleType,
                weekdays = HabitScheduleEngine.daysFromMask(initial.scheduleDaysMask),
                targetPerPeriod = initial.frequencyTarget,
                intervalDays = initial.intervalDays,
                customDatesIso = initial.customDatesCsv
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            )
        }
    }

    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by rememberSaveable(initial?.id) { mutableStateOf(initial?.iconKey ?: "book") }
    var emoji by rememberSaveable(initial?.id) { mutableStateOf(initial?.emoji.orEmpty()) }
    var colorKey by rememberSaveable(initial?.id) { mutableStateOf(initial?.colorKey.orEmpty()) }
    var customColorHex by rememberSaveable(initial?.id) { mutableStateOf(initial?.customColorHex) }
    var reminderSoundUri by rememberSaveable(initial?.id) { mutableStateOf(initial?.reminderSoundUri.orEmpty()) }
    var reminderVibrationEnabled by rememberSaveable(initial?.id) { mutableStateOf(initial?.reminderVibrationEnabled ?: true) }
    var iconManuallyPicked by rememberSaveable(initial?.id) { mutableStateOf(initial != null) }
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category ?: "Reading") }
    var habitType by rememberSaveable(initial?.id) { mutableStateOf(initial?.type ?: HabitType.BOOLEAN) }
    var targetText by rememberSaveable(initial?.id) {
        mutableStateOf(
            if ((initial?.targetValue ?: 1.0) > 1.0) {
                val t = initial?.targetValue ?: 20.0
                if (t % 1.0 == 0.0) t.toInt().toString() else t.toString()
            } else "20"
        )
    }
    var unit by rememberSaveable(initial?.id) { mutableStateOf(initial?.unit ?: "pages") }
    var durationMin by rememberSaveable(initial?.id) { mutableIntStateOf(initial?.durationMinutes ?: 20) }

    var freqTab by rememberSaveable(initial?.id) {
        mutableStateOf(
            when (parsedInitialSpec.type) {
                ScheduleType.DAILY -> MochiFreqTab.DAILY
                ScheduleType.SELECTED_WEEKDAYS, ScheduleType.WEEKLY_FREQUENCY -> MochiFreqTab.WEEKLY
                else -> MochiFreqTab.CUSTOM
            }
        )
    }
    var selectedWeekdays by remember(initial?.id) { mutableStateOf(parsedInitialSpec.weekdays) }
    var weeklyTarget by rememberSaveable(initial?.id) { mutableIntStateOf(parsedInitialSpec.targetPerPeriod.coerceIn(1, 7)) }
    var customScheduleType by rememberSaveable(initial?.id) {
        mutableStateOf(
            if (parsedInitialSpec.type in listOf(ScheduleType.ONCE, ScheduleType.EVERY_N_DAYS, ScheduleType.MONTHLY_FREQUENCY)) {
                parsedInitialSpec.type
            } else {
                ScheduleType.ONCE
            }
        )
    }
    var intervalDays by rememberSaveable(initial?.id) { mutableIntStateOf(parsedInitialSpec.intervalDays.coerceIn(2, 30)) }

    var reminderEnabled by rememberSaveable(initial?.id) {
        mutableStateOf(initial != null && (initial.reminderEnabled || initial.reminderMode != ReminderMode.NONE))
    }
    var reminderAlarm by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.reminderMode == ReminderMode.ALARM)
    }
    var reminderMinutes by rememberSaveable(initial?.id) {
        mutableIntStateOf(initial?.reminderTimeMinutes ?: (20 * 60)) // 08:00 PM matching reference
    }
    var isTopThree by rememberSaveable(initial?.id) { mutableStateOf(initial?.isTopThree ?: false) }
    var linkedTrackerId by rememberSaveable(initial?.id) { mutableStateOf(initial?.linkedTrackerId) }
    var selectedDateIso by rememberSaveable(initial?.id, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
    var showMoreOptions by rememberSaveable(initial?.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current
    var showTimePicker by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var persistedHabitId by rememberSaveable(initial?.id) { mutableStateOf(initial?.id?.takeIf { it > 0L }) }
    val titleFocusRequester = remember { FocusRequester() }
    LaunchedEffect(initial == null) {
        if (initial == null) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val notifPerm = rememberNotificationPermissionController { updater ->
        if (updater(`in`.evorez.executing.data.preferences.AppSettings()).notificationsEnabled) {
            onEnsureRemindersEnabled()
        }
    }

    // Soft spring entrance matching MOCHI bottom sheet feel
    val slideOffset = remember { Animatable(if (reduced) 0f else 48f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            slideOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 360f))
        }
    }

    val hasUnsavedChanges = remember(initial, name, selectedDateIso, isTopThree) {
        if (initial == null) {
            name.isNotBlank() || isTopThree
        } else {
            name.trim() != initial.name ||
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding()
            .padding(start = safeInsets.start, end = safeInsets.end, bottom = safeInsets.imeBottom)
            .graphicsLayer { translationY = slideOffset.value }
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MochiClayCard(
            cornerRadius = 30.dp,
            padding = PaddingValues(18.dp)
        ) {
            // Top Sheet Header: New Habit + Paste Multiple + X clay circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                .background(palette.clayWell)
                                .border(1.dp, palette.divider, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = stringResource(R.string.a11y_paste_multiple),
                                tint = palette.purpleBottom,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.clayWell,
                        border = BorderStroke(1.dp, palette.divider),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                haptics.buttonPress()
                                requestClose()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.a11y_close),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Habit name recessed clay field
            Text(stringResource(R.string.ui_habit_name),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            MochiClayWell(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (name.isEmpty()) {
                    Text(stringResource(R.string.ui_what_needs_to_get_done),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = palette.inkPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(palette.purpleBottom),
                    modifier = Modifier.fillMaxWidth().focusRequester(titleFocusRequester)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Icon 3D clay tiles row
            Text(stringResource(R.string.ui_icon),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MochiIconChoices.forEach { (key, catLabel) ->
                    val isSelected = iconKey == key && emoji.isBlank()
                    MochiClayIcon3D(
                        iconKey = key,
                        category = catLabel,
                        size = 48.dp,
                        selected = isSelected,
                        colorKey = colorKey,
                        customColorHex = customColorHex,
                        modifier = Modifier.clickable {
                            haptics.segmentSwitch()
                            iconKey = key
                            emoji = ""
                            iconManuallyPicked = true
                            category = catLabel
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            val appSettings = `in`.evorez.executing.ui.theme.LocalAppSettings.current
            `in`.evorez.executing.ui.components.HabitAppearanceRow(
                habitName = name.ifBlank { "Habit" },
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

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Measurement Type pills
            Text(stringResource(R.string.ui_tracking_style),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    HabitType.BOOLEAN to "Check",
                    HabitType.NUMERICAL to "Amount",
                    HabitType.DURATION to "Timer",
                    HabitType.AVOIDANCE to "Avoid"
                ).forEach { (type, lbl) ->
                    val sel = habitType == type
                    MochiPillToggle(
                        label = lbl,
                        selected = sel,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.segmentSwitch()
                            habitType = type
                            if (type == HabitType.DURATION && unit.isBlank()) unit = "min"
                        }
                    )
                }
            }

            AnimatedVisibility(visible = habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (habitType == HabitType.NUMERICAL) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MochiClayWell(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 14.dp,
                                padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    Text(stringResource(R.string.ui_target), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                    BasicTextField(
                                        value = targetText,
                                        onValueChange = { v -> targetText = v.filter { it.isDigit() || it == '.' } },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = palette.inkPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(palette.purpleBottom),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            MochiClayWell(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 14.dp,
                                padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column {
                                    Text(stringResource(R.string.ui_unit), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                    BasicTextField(
                                        value = unit,
                                        onValueChange = { unit = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = palette.inkPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        cursorBrush = SolidColor(palette.purpleBottom),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 15, 20, 30, 45, 60).forEach { mins ->
                                MochiPillToggle(
                                    label = "${mins}m",
                                    selected = durationMin == mins,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.segmentSwitch()
                                        durationMin = mins
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Frequency pills (Daily / Weekly / Custom)
            Text(stringResource(R.string.ui_frequency),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MochiFreqTab.entries.forEach { tab ->
                    MochiPillToggle(
                        label = tab.label,
                        selected = freqTab == tab,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.segmentSwitch()
                            freqTab = tab
                        }
                    )
                }
            }

            AnimatedVisibility(visible = freqTab == MochiFreqTab.WEEKLY) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val sel = day in selectedWeekdays
                            Surface(
                                shape = CircleShape,
                                color = if (sel) palette.purpleBottom else palette.clayWell,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable {
                                        haptics.buttonPress()
                                        val next = if (sel && selectedWeekdays.size > 1) {
                                            selectedWeekdays - day
                                        } else {
                                            selectedWeekdays + day
                                        }
                                        selectedWeekdays = next
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = day.name.take(1),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (sel) Color.White else palette.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = freqTab == MochiFreqTab.CUSTOM) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ScheduleType.EVERY_N_DAYS to "Every $intervalDays days",
                            ScheduleType.WEEKLY_FREQUENCY to "$weeklyTarget× per week",
                            ScheduleType.ONCE to "One-time ($defaultDateIso)"
                        ).forEach { (st, lbl) ->
                            MochiPillToggle(
                                label = lbl,
                                selected = customScheduleType == st,
                                onClick = {
                                    haptics.segmentSwitch()
                                    customScheduleType = st
                                }
                            )
                        }
                    }
                    if (customScheduleType == ScheduleType.EVERY_N_DAYS) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5, 7).forEach { n ->
                                MochiPillToggle(
                                    label = "${n}d",
                                    selected = intervalDays == n,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.segmentSwitch()
                                        intervalDays = n
                                    }
                                )
                            }
                        }
                    } else if (customScheduleType == ScheduleType.WEEKLY_FREQUENCY) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..6).forEach { c ->
                                MochiPillToggle(
                                    label = "${c}×",
                                    selected = weeklyTarget == c,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.segmentSwitch()
                                        weeklyTarget = c
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Start Date chips (Today / Tomorrow / Select Date)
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
                    MochiPillToggle(
                        label = "Today",
                        selected = selectedDateIso == today.toString(),
                        onClick = {
                            haptics.segmentSwitch()
                            selectedDateIso = today.toString()
                        }
                    )
                    MochiPillToggle(
                        label = "Tomorrow",
                        selected = selectedDateIso == tomorrow.toString(),
                        onClick = {
                            haptics.segmentSwitch()
                            selectedDateIso = tomorrow.toString()
                        }
                    )
                    MochiPillToggle(
                        label = customLabel,
                        selected = isCustom,
                        onClick = {
                            haptics.buttonPress()
                            showDatePicker = true
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Reminder recessed clay row ("Set time" + "08:00 PM")
            Text(stringResource(R.string.ui_reminder_2),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            MochiClayWell(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.buttonPress()
                        if (!reminderEnabled) {
                            reminderEnabled = true
                            notifPerm.requestEnable()
                        }
                        showTimePicker = true
                    },
                cornerRadius = 18.dp,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (reminderEnabled) "Reminder time" else "Set time",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.inkSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatTime12Hour(reminderMinutes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (reminderEnabled) palette.purpleBottom else palette.inkPrimary
                        )
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                reminderEnabled = enabled
                                if (enabled) {
                                    notifPerm.requestEnable()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = resolveAccentOnColor(palette.purpleBottom),
                                checkedTrackColor = palette.purpleBottom
                            )
                        )
                    }
                }
            }

            AnimatedVisibility(visible = reminderEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MochiPillToggle(
                            label = "Notification",
                            selected = !reminderAlarm,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.segmentSwitch()
                                reminderAlarm = false
                            }
                        )
                        MochiPillToggle(
                            label = "Full Alarm",
                            selected = reminderAlarm,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.segmentSwitch()
                                reminderAlarm = true
                            }
                        )
                    }
                    TextButton(
                        onClick = {
                            haptics.buttonPress()
                            reminderEnabled = false
                            reminderAlarm = false
                        },
                        modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.ui_clear_time), style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                    }
                    `in`.evorez.executing.ui.components.HabitSoundPickerRow(
                        soundUriToken = reminderSoundUri,
                        vibrationEnabled = reminderVibrationEnabled,
                        isAlarmMode = reminderAlarm,
                        onSoundChanged = { reminderSoundUri = it },
                        onVibrationChanged = { reminderVibrationEnabled = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Collapsible More Options (Top 3 Priority & Linked Tracker)
            MochiClayWell(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable {
                        haptics.buttonPress()
                        showMoreOptions = !showMoreOptions
                    },
                cornerRadius = 18.dp,
                padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showMoreOptions) "Hide More Options" else "More Options (Priority & Sync)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.purpleBottom
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_pin_to_top_priorities),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.inkSecondary
                        )
                        Switch(
                            checked = isTopThree,
                            onCheckedChange = {
                                haptics.buttonPress()
                                isTopThree = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = resolveAccentOnColor(palette.purpleBottom),
                                checkedTrackColor = palette.purpleBottom
                            )
                        )
                    }

                    if ((habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION) && trackers.isNotEmpty()) {
                        val probeHabit = (initial ?: HabitEntity(name = name.ifBlank { "Probe" }, startDateIso = selectedDateIso))
                            .copy(type = habitType, unit = unit)
                        val compatible = LinkedTrackerEngine.compatibleTrackersForHabit(probeHabit, trackers)
                        if (compatible.isNotEmpty()) {
                            Text(stringResource(R.string.ui_link_to_personal_tracker_optional),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf<PersonalTrackerEntity?>(null).plus(compatible).forEach { tr ->
                                    MochiPillToggle(
                                        label = tr?.let { "${it.name} (${it.unit})" } ?: "None",
                                        selected = linkedTrackerId == tr?.id,
                                        onClick = {
                                            haptics.segmentSwitch()
                                            linkedTrackerId = tr?.id
                                            if (tr != null && unit.isBlank()) unit = tr.unit
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (saveErrorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = saveErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Full-width purple gradient CTA button
            val trimmedName = name.trim()
            MochiClayButton(
                text = if (initial == null) "Create Habit" else "Save Changes",
                enabled = trimmedName.isNotEmpty() && !isSubmitting,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (isSubmitting) return@MochiClayButton
                    isSubmitting = true
                    val preserveUnmappedCustom = initial != null &&
                        freqTab == MochiFreqTab.CUSTOM &&
                        initial.scheduleType !in listOf(
                            ScheduleType.DAILY,
                            ScheduleType.SELECTED_WEEKDAYS,
                            ScheduleType.WEEKLY_FREQUENCY,
                            ScheduleType.ONCE,
                            ScheduleType.EVERY_N_DAYS,
                            ScheduleType.MONTHLY_FREQUENCY
                        )
                    val scheduleSpec = when {
                        preserveUnmappedCustom -> HabitScheduleSpec(
                            type = initial!!.scheduleType,
                            weekdays = HabitScheduleEngine.daysFromMask(initial.scheduleDaysMask),
                            targetPerPeriod = initial.frequencyTarget,
                            intervalDays = initial.intervalDays,
                            customDatesIso = initial.customDatesCsv
                                .split(",")
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .toSet()
                        )
                        freqTab == MochiFreqTab.DAILY -> HabitScheduleSpec(type = ScheduleType.DAILY)
                        freqTab == MochiFreqTab.WEEKLY -> if (initial?.scheduleType == ScheduleType.WEEKLY_FREQUENCY) {
                            HabitScheduleSpec(
                                type = ScheduleType.WEEKLY_FREQUENCY,
                                weekdays = selectedWeekdays,
                                targetPerPeriod = weeklyTarget
                            )
                        } else {
                            HabitScheduleSpec(
                                type = ScheduleType.SELECTED_WEEKDAYS,
                                weekdays = selectedWeekdays
                            )
                        }
                        else -> when (customScheduleType) {
                            ScheduleType.ONCE -> HabitScheduleSpec(
                                type = ScheduleType.ONCE,
                                customDatesIso = setOf(selectedDateIso)
                            )
                            ScheduleType.WEEKLY_FREQUENCY -> HabitScheduleSpec(
                                type = ScheduleType.WEEKLY_FREQUENCY,
                                targetPerPeriod = weeklyTarget
                            )
                            ScheduleType.MONTHLY_FREQUENCY -> HabitScheduleSpec(
                                type = ScheduleType.MONTHLY_FREQUENCY,
                                targetPerPeriod = initial?.frequencyTarget ?: 12
                            )
                            else -> HabitScheduleSpec(
                                type = ScheduleType.EVERY_N_DAYS,
                                intervalDays = intervalDays
                            )
                        }
                    }

                    val parsedTarget = when (habitType) {
                        HabitType.NUMERICAL -> targetText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0
                        HabitType.DURATION -> durationMin.toDouble().coerceAtLeast(1.0)
                        else -> 1.0
                    }
                    val resolvedUnit = when (habitType) {
                        HabitType.DURATION -> "min"
                        HabitType.NUMERICAL -> unit.trim().ifEmpty { "times" }
                        else -> ""
                    }
                    val resolvedMode = when {
                        !reminderEnabled -> ReminderMode.NONE
                        reminderAlarm -> ReminderMode.ALARM
                        else -> ReminderMode.NOTIFICATION
                    }
                    if (reminderEnabled) {
                        onEnsureRemindersEnabled()
                    }
                    val entity = (initial ?: HabitEntity(name = trimmedName, startDateIso = selectedDateIso)).copy(
                        name = trimmedName,
                        category = category,
                        type = habitType,
                        targetValue = parsedTarget,
                        unit = resolvedUnit,
                        durationMinutes = if (habitType == HabitType.DURATION) durationMin else (initial?.durationMinutes ?: durationMin),
                        scheduleType = scheduleSpec.type,
                        scheduleDaysMask = HabitScheduleEngine.maskFromDays(scheduleSpec.weekdays),
                        frequencyTarget = scheduleSpec.targetPerPeriod,
                        intervalDays = scheduleSpec.intervalDays,
                        customDatesCsv = scheduleSpec.customDatesIso.sorted().joinToString(","),
                        startDateIso = selectedDateIso,
                        reminderEnabled = reminderEnabled,
                        reminderMode = resolvedMode,
                        reminderSoundUri = reminderSoundUri,
                        reminderVibrationEnabled = reminderVibrationEnabled,
                        startTimeMinutes = if (reminderEnabled) (initial?.startTimeMinutes ?: reminderMinutes) else null,
                        reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                        isTopThree = isTopThree,
                        emoji = emoji.trim(),
                        colorKey = colorKey,
                        customColorHex = customColorHex,
                        iconKey = if (iconManuallyPicked) {
                            iconKey
                        } else {
                            `in`.evorez.executing.ui.components.inferHabitIconKey(name.trim(), category, "")
                        }
                    )
                        val resolvedTrackerId = if (habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION) linkedTrackerId else null
                        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
                        val finalEntity = entity.copy(linkedTrackerId = resolvedTrackerId)
                        val conflict = if (initial != null &&
                            selectedTracker != null &&
                            initial.linkedTrackerId != selectedTracker.id &&
                            phase4Actions != null
                        ) {
                            LinkedTrackerEngine.detectLinkConflict(
                                habit = finalEntity,
                                tracker = selectedTracker,
                                habitLogs = habitLogs,
                                trackerLogs = trackerLogs,
                                dateIso = LocalDate.now().toString(),
                                waterCupSizeMl = waterCupSizeMl
                            )
                        } else null
                        if (conflict != null && conflict.hasConflict && selectedTracker != null) {
                            isSubmitting = false
                            pendingLinkConflict = Triple(finalEntity, selectedTracker, conflict)
                        } else {
                            submitHabitEditorSave(
                                scope = saveScope,
                                phase4Actions = phase4Actions,
                                candidate = finalEntity,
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
                }
            )
        }
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = reminderMinutes,
            title = if (reminderAlarm) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = name.trim().ifBlank { "New Habit" },
            taskSubtitle = "${freqTab.label} habit",
            taskIconKey = iconKey,
            taskCategory = category,
            repeatLabel = when (freqTab) {
                MochiFreqTab.DAILY -> "Every day"
                MochiFreqTab.WEEKLY -> "Weekly"
                MochiFreqTab.CUSTOM -> "Custom"
            },
            showReminderToggle = true,
            initialReminderEnabled = reminderEnabled,
            initialReminderMode = if (reminderAlarm) ReminderMode.ALARM else ReminderMode.NOTIFICATION,
            onDismiss = { showTimePicker = false },
            onClearTime = {
                reminderEnabled = false
                reminderAlarm = false
                showTimePicker = false
            },
            onConfirm = { hour, minute ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = true
                notifPerm.requestEnable()
                onEnsureRemindersEnabled()
                showTimePicker = false
            },
            onConfirmWithOptions = { hour, minute, enabled, mode ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = enabled
                reminderAlarm = mode == ReminderMode.ALARM
                if (enabled) {
                    notifPerm.requestEnable()
                    onEnsureRemindersEnabled()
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
                    Text(stringResource(R.string.ui_select), color = palette.purpleBottom, fontWeight = FontWeight.Bold)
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
            containerColor = palette.clayElevated,
            title = { Text(stringResource(R.string.ui_discard_unsaved_changes), color = palette.inkPrimary) },
            text = { Text(stringResource(R.string.ui_your_current_draft_will_be_lost_if_you_close_now), color = palette.inkSecondary) },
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
                    Text(stringResource(R.string.ui_keep_editing), color = palette.purpleBottom)
                }
            }
        )
    }
}

@Composable
private fun MochiPillToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMochiColors.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) palette.purpleBottom else palette.clayWell
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.28f) else palette.divider,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = if (selected) Color.White else palette.inkPrimary,
            maxLines = 2
        )
    }
}

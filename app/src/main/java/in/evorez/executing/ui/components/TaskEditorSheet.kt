package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.AccountabilityKind
import `in`.evorez.executing.domain.engine.AccountabilityPresetCatalog
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.LinkConflictSummary
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.notifications.NotificationChannels
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

private data class TaskEditorSeed(
    val name: String,
    val scheduleType: ScheduleType,
    val startDateIso: String,
    val frequencyTarget: Int,
    val hourlyIntervalHours: Int,
    val startTimeMinutes: Int?,
    val reminderTimeMinutes: Int?,
    val durationMinutes: Int,
    val reminderMode: ReminderMode,
    val isTopThree: Boolean,
    val category: String,
    val iconKey: String,
    val emoji: String,
    val colorKey: String,
    val customColorHex: Long?,
    val reminderSoundUri: String,
    val reminderVibrationEnabled: Boolean,
    val streakProtectionEnabled: Boolean,
    val commitmentEnabled: Boolean,
    val commitmentText: String,
    val commitmentDeadlineDays: Int,
    val type: HabitType,
    val targetStr: String,
    val unit: String,
    val description: String,
    val linkedGoalId: Long?,
    val linkedTrackerId: Long?,
    val persistedHabitId: Long?
)

private fun buildTaskEditorSeed(
    initial: HabitEntity?,
    defaultDateIso: String,
    defaultScheduleType: ScheduleType,
    defaultStartMinutes: Int?,
    defaultTopThree: Boolean
): TaskEditorSeed {
    if (initial == null) {
        return TaskEditorSeed(
            name = "",
            scheduleType = defaultScheduleType,
            startDateIso = defaultDateIso,
            frequencyTarget = 3,
            hourlyIntervalHours = 2,
            startTimeMinutes = defaultStartMinutes,
            reminderTimeMinutes = null,
            durationMinutes = 30,
            reminderMode = ReminderMode.NONE,
            isTopThree = defaultTopThree,
            category = "Discipline",
            iconKey = "",
            emoji = "",
            colorKey = "",
            customColorHex = null,
            reminderSoundUri = "",
            reminderVibrationEnabled = true,
            streakProtectionEnabled = true,
            commitmentEnabled = false,
            commitmentText = "",
            commitmentDeadlineDays = 2,
            type = HabitType.BOOLEAN,
            targetStr = "1",
            unit = "",
            description = "",
            linkedGoalId = null,
            linkedTrackerId = null,
            persistedHabitId = null
        )
    }
    val mode = when {
        initial.reminderMode != ReminderMode.NONE -> initial.reminderMode
        initial.reminderEnabled -> ReminderMode.NOTIFICATION
        else -> ReminderMode.NONE
    }
    val tVal = initial.targetValue
    val tStr = if (tVal % 1.0 == 0.0) tVal.toInt().toString() else tVal.toString()
    return TaskEditorSeed(
        name = initial.name,
        scheduleType = initial.scheduleType,
        startDateIso = initial.startDateIso,
        frequencyTarget = initial.frequencyTarget.coerceIn(1, 7),
        hourlyIntervalHours = initial.intervalDays.coerceIn(1, 12),
        startTimeMinutes = initial.startTimeMinutes ?: defaultStartMinutes,
        reminderTimeMinutes = initial.reminderTimeMinutes,
        durationMinutes = initial.durationMinutes.coerceIn(15, 720),
        reminderMode = mode,
        isTopThree = initial.isTopThree,
        category = initial.category,
        iconKey = initial.iconKey,
        emoji = initial.emoji,
        colorKey = initial.colorKey,
        customColorHex = initial.customColorHex,
        reminderSoundUri = initial.reminderSoundUri,
        reminderVibrationEnabled = initial.reminderVibrationEnabled,
        streakProtectionEnabled = initial.streakProtectionEnabled,
        commitmentEnabled = initial.commitmentEnabled,
        commitmentText = initial.commitmentText,
        commitmentDeadlineDays = initial.commitmentDeadlineDays.coerceIn(1, 7),
        type = initial.type,
        targetStr = tStr,
        unit = initial.unit,
        description = initial.description,
        linkedGoalId = initial.linkedGoalId,
        linkedTrackerId = initial.linkedTrackerId,
        persistedHabitId = initial.id.takeIf { it > 0L }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    initial: HabitEntity?,
    goals: List<GoalWithMilestones>,
    defaultDateIso: String = LocalDate.now().toString(),
    defaultScheduleType: ScheduleType = ScheduleType.ONCE,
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
    val haptics = LocalExecutingHaptics.current
    val saveScope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val initId = initial?.id
    val seed = remember(initId, defaultDateIso, defaultScheduleType, defaultStartMinutes, defaultTopThree) {
        buildTaskEditorSeed(initial, defaultDateIso, defaultScheduleType, defaultStartMinutes, defaultTopThree)
    }

    var name by rememberSaveable(initId) { mutableStateOf(seed.name) }
    var scheduleType by rememberSaveable(initId, defaultScheduleType) {
        mutableStateOf(seed.scheduleType)
    }
    var startDateIso by rememberSaveable(initId, defaultDateIso) {
        mutableStateOf(seed.startDateIso)
    }
    var frequencyTarget by rememberSaveable(initId) {
        mutableIntStateOf(seed.frequencyTarget)
    }
    var hourlyIntervalHours by rememberSaveable(initId) {
        mutableIntStateOf(seed.hourlyIntervalHours)
    }
    var startTimeMinutes by rememberSaveable(initId, defaultStartMinutes) {
        mutableStateOf(seed.startTimeMinutes)
    }
    var reminderTimeMinutes by rememberSaveable(initId) {
        mutableStateOf(seed.reminderTimeMinutes)
    }
    var reminderTimeModified by rememberSaveable(initId) { mutableStateOf(false) }
    var durationMinutes by rememberSaveable(initId) {
        mutableIntStateOf(seed.durationMinutes)
    }
    var reminderMode by rememberSaveable(initId) {
        mutableStateOf(seed.reminderMode)
    }
    var isTopThree by rememberSaveable(initId, defaultTopThree) {
        mutableStateOf(seed.isTopThree)
    }

    var showMore by rememberSaveable(initId) { mutableStateOf(false) }
    var category by rememberSaveable(initId) { mutableStateOf(seed.category) }
    var iconKey by rememberSaveable(initId) { mutableStateOf(seed.iconKey) }
    var emoji by rememberSaveable(initId) { mutableStateOf(seed.emoji) }
    var colorKey by rememberSaveable(initId) { mutableStateOf(seed.colorKey) }
    var customColorHex by rememberSaveable(initId) { mutableStateOf(seed.customColorHex) }
    var reminderSoundUri by rememberSaveable(initId) { mutableStateOf(seed.reminderSoundUri) }
    var reminderVibrationEnabled by rememberSaveable(initId) { mutableStateOf(seed.reminderVibrationEnabled) }
    var streakProtectionEnabled by rememberSaveable(initId) { mutableStateOf(seed.streakProtectionEnabled) }
    var commitmentEnabled by rememberSaveable(initId) { mutableStateOf(seed.commitmentEnabled) }
    var commitmentText by rememberSaveable(initId) { mutableStateOf(seed.commitmentText) }
    var commitmentDeadlineDays by rememberSaveable(initId) { mutableStateOf(seed.commitmentDeadlineDays) }
    val appSettings = ExecutingTheme.settings
    val initialAccountability = remember(initId, appSettings.commitmentAccountabilityConfigsJson) {
        val hid = initId ?: -1L
        CommitmentEngine.decodeConfigs(appSettings.commitmentAccountabilityConfigsJson)[hid]
            ?: AccountabilityCommitmentConfig(habitId = hid)
    }
    var accountabilityKind by rememberSaveable(initId) { mutableStateOf(initialAccountability.kind) }
    var voluntaryDonationAmountLabel by rememberSaveable(initId) { mutableStateOf(initialAccountability.optionalAmountLabel) }
    var voluntaryDonationCauseLabel by rememberSaveable(initId) { mutableStateOf(initialAccountability.optionalCauseLabel) }
    var type by rememberSaveable(initId) { mutableStateOf(seed.type) }
    var targetStr by rememberSaveable(initId) {
        mutableStateOf(seed.targetStr)
    }
    var unit by rememberSaveable(initId) { mutableStateOf(seed.unit) }
    var description by rememberSaveable(initId) { mutableStateOf(seed.description) }
    var linkedGoalId by rememberSaveable(initId) { mutableStateOf(seed.linkedGoalId) }
    var linkedTrackerId by rememberSaveable(initId) { mutableStateOf(seed.linkedTrackerId) }
    var pendingLinkConflict by remember { mutableStateOf<Triple<HabitEntity, PersonalTrackerEntity, LinkConflictSummary>?>(null) }
    val phase4Actions = LocalPhase4Actions.current

    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }
    var persistedHabitId by rememberSaveable(initId) { mutableStateOf(seed.persistedHabitId) }
    val titleFocusRequester = remember { FocusRequester() }

    LaunchedEffect(initial == null) {
        if (initial == null) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val hasUnsavedChanges = remember(
        initial,
        name,
        description,
        category,
        iconKey,
        emoji,
        colorKey,
        customColorHex,
        scheduleType,
        startDateIso,
        startTimeMinutes,
        isTopThree,
        reminderMode,
        defaultStartMinutes,
        defaultTopThree
    ) {
        if (initial == null) {
            name.isNotBlank() ||
                description.isNotBlank() ||
                iconKey.isNotBlank() ||
                emoji.isNotBlank() ||
                colorKey.isNotBlank() ||
                customColorHex != null ||
                startTimeMinutes != defaultStartMinutes ||
                isTopThree != defaultTopThree ||
                reminderMode != ReminderMode.NONE
        } else {
            name.trim() != initial.name ||
                description.trim() != initial.description ||
                category != initial.category ||
                iconKey != initial.iconKey ||
                emoji != initial.emoji ||
                colorKey != initial.colorKey ||
                customColorHex != initial.customColorHex ||
                reminderSoundUri != initial.reminderSoundUri ||
                reminderVibrationEnabled != initial.reminderVibrationEnabled ||
                scheduleType != initial.scheduleType ||
                startDateIso != initial.startDateIso ||
                startTimeMinutes != initial.startTimeMinutes ||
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

    val todayIso = LocalDate.now().toString()
    fun submitCurrentDraft() {
        if (name.isBlank() || isSubmitting) return
        isSubmitting = true
        saveErrorMessage = null
        var mask = 0
        DayOfWeek.entries.forEachIndexed { idx, dow ->
            if (dow in selectedDays) mask = mask or (1 shl idx)
        }
        val rawTarget = targetStr.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0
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
        val resolvedIconKey = inferHabitIconKey(
            name = name.trim(),
            category = category,
            currentKey = iconKey
        )
        val resolvedTrackerId = if (resolvedType == HabitType.NUMERICAL || resolvedType == HabitType.DURATION) linkedTrackerId else null
        val candidateHabit = base.copy(
            name = name.trim(),
            description = description.trim(),
            category = category,
            iconKey = resolvedIconKey,
            emoji = emoji.trim(),
            colorKey = colorKey,
            customColorHex = customColorHex,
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
            reminderSoundUri = reminderSoundUri,
            reminderVibrationEnabled = reminderVibrationEnabled,
            streakProtectionEnabled = streakProtectionEnabled,
            commitmentEnabled = commitmentEnabled,
            commitmentText = commitmentText.trim(),
            commitmentDeadlineDays = commitmentDeadlineDays,
            isTopThree = isTopThree,
            linkedGoalId = linkedGoalId,
            linkedTrackerId = resolvedTrackerId
        )
        val selectedTracker = resolvedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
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
            isSubmitting = false
            pendingLinkConflict = Triple(candidateHabit, selectedTracker, conflict)
        } else {
            submitHabitEditorSave(
                scope = saveScope,
                phase4Actions = phase4Actions,
                candidate = candidateHabit,
                alreadySavedHabitId = persistedHabitId,
                onRecordPersistedHabitId = { savedId ->
                    persistedHabitId = savedId
                    if (commitmentEnabled && savedId > 0L) {
                        phase4Actions?.saveAccountabilityConfig(
                            savedId,
                            AccountabilityCommitmentConfig(
                                habitId = savedId,
                                kind = accountabilityKind,
                                optionalAmountLabel = voluntaryDonationAmountLabel.trim(),
                                optionalCauseLabel = voluntaryDonationCauseLabel.trim(),
                                isNonFinancial = accountabilityKind != AccountabilityKind.VOLUNTARY_DONATION_REMINDER
                            )
                        )
                    }
                },
                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                haptics = haptics,
                onFallbackSyncSave = onSave,
                onPersistedClose = { onDismiss() },
                onSubmittingChanged = { isSubmitting = it },
                onError = { saveErrorMessage = it }
            )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { requestClose() },
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) "New Task" else "Edit Task",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (initial == null && phase4Actions != null) {
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    phase4Actions.openSmartPaste(startDateIso)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = stringResource(R.string.a11y_paste_multiple),
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { requestClose() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.a11y_close),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.ui_what_needs_to_get_done)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitCurrentDraft() }),
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    colors = executingTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                )

                val appSettings = `in`.evorez.executing.ui.theme.LocalAppSettings.current
                HabitAppearanceRow(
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
                    }
                )

                // Quick Schedule Row: Today · Tomorrow · Calendar · Time
                val parsedDate = runCatching { LocalDate.parse(startDateIso) }.getOrDefault(LocalDate.now())
                val today = LocalDate.now()
                val dateLabel = formatFriendlyDate(parsedDate, today)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (parsedDate != today && parsedDate != today.plusDays(1)) colors.accentSoft else colors.surface,
                        border = BorderStroke(
                            1.dp,
                            if (parsedDate != today && parsedDate != today.plusDays(1)) colors.accent else colors.border
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showDatePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = stringResource(R.string.a11y_select_date),
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (parsedDate != today && parsedDate != today.plusDays(1)) dateLabel else "Date",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (startTimeMinutes != null) colors.accentSoft else colors.surface,
                        border = BorderStroke(
                            1.dp,
                            if (startTimeMinutes != null) colors.accent.copy(alpha = 0.6f) else colors.border
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showTimePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = stringResource(R.string.a11y_set_time),
                                tint = if (startTimeMinutes != null) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = startTimeMinutes?.let { formatTime12Hour(it) } ?: "Time",
                                style = MaterialTheme.typography.labelMedium,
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
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.a11y_clear_time),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Quick Meta Row: Top 3 Priority Star · Reminder · Category pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (isTopThree) colors.accentSoft else colors.surface,
                        border = BorderStroke(1.dp, if (isTopThree) colors.accent.copy(alpha = 0.6f) else colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { isTopThree = !isTopThree }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = stringResource(R.string.a11y_top_3_priority),
                                tint = if (isTopThree) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(stringResource(R.string.ui_top_3),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isTopThree) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        color = if (reminderMode != ReminderMode.NONE) colors.accentSoft else colors.surface,
                        border = BorderStroke(1.dp, if (reminderMode != ReminderMode.NONE) colors.accent.copy(alpha = 0.6f) else colors.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable {
                                if (reminderMode == ReminderMode.NONE) {
                                    reminderMode = ReminderMode.NOTIFICATION
                                    if (startTimeMinutes == null) startTimeMinutes = 9 * 60
                                } else {
                                    reminderMode = ReminderMode.NONE
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (reminderMode != ReminderMode.NONE) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                contentDescription = stringResource(R.string.a11y_toggle_reminder),
                                tint = if (reminderMode != ReminderMode.NONE) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (reminderMode == ReminderMode.NONE) "Remind" else reminderMode.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reminderMode != ReminderMode.NONE) colors.textPrimary else colors.textSecondary
                            )
                        }
                    }
                    listOf("Discipline", "Health", "Focus", "Study", "Fitness", "Mindfulness", "Planning").forEach { cat ->
                        ExecutingPillChip(cat, category == cat, { category = cat })
                    }
                }

                // Collapsed Progressive Disclosure (Repeat, Habit Type, Target, Duration, Linked Trackers, Notes, Goal)
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { showMore = !showMore }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ui_more_options),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Icon(
                            imageVector = if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showMore) "Collapse options" else "Expand options",
                            tint = colors.textSecondary
                        )
                    }
                }

                val editorPolicy = ExecutingTheme.motionPolicy
                AnimatedVisibility(
                    visible = showMore,
                    enter = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelEnter(editorPolicy),
                    exit = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.panelExit(editorPolicy)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.ui_repeat_schedule), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExecutingPillChip("Once", scheduleType == ScheduleType.ONCE, { scheduleType = ScheduleType.ONCE })
                            ExecutingPillChip("Daily", scheduleType == ScheduleType.DAILY, { scheduleType = ScheduleType.DAILY })
                            ExecutingPillChip("Weekly", scheduleType == ScheduleType.WEEKLY_FREQUENCY, { scheduleType = ScheduleType.WEEKLY_FREQUENCY })
                            ExecutingPillChip("Weekdays", scheduleType == ScheduleType.SELECTED_WEEKDAYS, { scheduleType = ScheduleType.SELECTED_WEEKDAYS })
                            ExecutingPillChip("Hourly", scheduleType == ScheduleType.HOURLY, { scheduleType = ScheduleType.HOURLY })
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

                        Text(stringResource(R.string.ui_duration), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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

                        Text(stringResource(R.string.ui_reminder), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                    Text(stringResource(R.string.ui_allow_notifications_to_receive_reminders),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.warning,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { notifController.requestEnable() },
                                        shape = RoundedCornerShape(ExecutingRadii.pill)
                                    ) {
                                        Text(stringResource(R.string.ui_allow), color = colors.textPrimary)
                                    }
                                }
                            }
                        }

                        if (reminderMode != ReminderMode.NONE) {
                            HabitSoundPickerRow(
                                soundUriToken = reminderSoundUri,
                                vibrationEnabled = reminderVibrationEnabled,
                                isAlarmMode = reminderMode == ReminderMode.ALARM,
                                onSoundChanged = { reminderSoundUri = it },
                                onVibrationChanged = { reminderVibrationEnabled = it }
                            )
                        }

                        Text(stringResource(R.string.ui_goal_type), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                    label = { Text(stringResource(R.string.ui_target)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(ExecutingRadii.sm),
                                    colors = executingTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = unit,
                                    onValueChange = { unit = it },
                                    label = { Text(stringResource(R.string.ui_unit_min_pages_l)) },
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
                                    Text(stringResource(R.string.ui_link_to_tracker_optional), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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
                                    Text(stringResource(R.string.ui_independent_targets_stay_intact_logs_stay_synced_with_uni),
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
                            label = { Text(stringResource(R.string.ui_cue_or_notes_optional)) },
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (goals.isNotEmpty()) {
                            Text(stringResource(R.string.ui_link_to_goal), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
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

                        if (scheduleType != ScheduleType.ONCE) {
                            ExecutingHairlineDivider()
                            Text(stringResource(R.string.ui_streak_protection_reset_step), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ui_allow_streak_freeze), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text(stringResource(R.string.ui_let_freeze_tokens_protect_missed_days), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Switch(
                                    checked = streakProtectionEnabled,
                                    onCheckedChange = { streakProtectionEnabled = it }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ui_voluntary_reset_commitment), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text(stringResource(R.string.ui_suggest_a_small_reset_step_after_a_genuine_miss), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Switch(
                                    checked = commitmentEnabled,
                                    onCheckedChange = { commitmentEnabled = it }
                                )
                            }
                            if (commitmentEnabled) {
                                Text(stringResource(R.string.ui_accountability_style_no_penalties_or_payments),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AccountabilityKind.entries.forEach { kind ->
                                        ExecutingPillChip(
                                            label = kind.label,
                                            selected = accountabilityKind == kind,
                                            onClick = { accountabilityKind = kind }
                                        )
                                    }
                                }
                                if (accountabilityKind == AccountabilityKind.VOLUNTARY_DONATION_REMINDER) {
                                    Text(stringResource(R.string.ui_voluntary_reminder_only_executing_never_charges_money_hol),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AccountabilityPresetCatalog.PRESETS.filter { !it.isNonFinancial }.forEach { preset ->
                                            ExecutingPillChip(
                                                label = preset.title,
                                                selected = false,
                                                onClick = {
                                                    if (commitmentText.isBlank()) {
                                                        commitmentText = preset.defaultWording
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = voluntaryDonationAmountLabel,
                                        onValueChange = { voluntaryDonationAmountLabel = it },
                                        label = { Text("Optional personal pledge note (e.g. $5)") },
                                        singleLine = true,
                                        colors = executingTextFieldColors(),
                                        shape = RoundedCornerShape(ExecutingRadii.sm),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = voluntaryDonationCauseLabel,
                                        onValueChange = { voluntaryDonationCauseLabel = it },
                                        label = { Text(stringResource(R.string.ui_optional_charity_or_cause_reminder)) },
                                        singleLine = true,
                                        colors = executingTextFieldColors(),
                                        shape = RoundedCornerShape(ExecutingRadii.sm),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AccountabilityPresetCatalog.PRESETS.filter { it.isNonFinancial }.forEach { preset ->
                                            ExecutingPillChip(
                                                label = preset.title,
                                                selected = commitmentText == preset.defaultWording,
                                                onClick = { commitmentText = preset.defaultWording }
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = commitmentText,
                                    onValueChange = { commitmentText = it },
                                    label = { Text(stringResource(R.string.ui_supportive_reset_step_e_g_5_min_minimum)) },
                                    singleLine = true,
                                    colors = executingTextFieldColors(),
                                    shape = RoundedCornerShape(ExecutingRadii.sm),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 2, 3, 7).forEach { d ->
                                        ExecutingPillChip(
                                            label = if (d == 1) "Same day" else "${d}d window",
                                            selected = commitmentDeadlineDays == d,
                                            onClick = { commitmentDeadlineDays = d }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky bottom action bar always reachable above keyboard
            HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
            if (saveErrorMessage != null) {
                Text(
                    text = saveErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { requestClose() },
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
                if (initial != null && phase4Actions != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            phase4Actions.launchFocusForHabit(initial, 0.0)
                        },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.a11y_start_focus),
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Button(
                    onClick = { submitCurrentDraft() },
                    enabled = name.isNotBlank() && !isSubmitting,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    if (initial == null) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (initial == null) "Add Task" else "Save Changes", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showDatePicker) {
        val currentMillis = remember(startDateIso) {
            runCatching {
                LocalDate.parse(startDateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrElse { System.currentTimeMillis() }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = currentMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            startDateIso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ui_select), color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = colors.surfaceElevated,
            shape = RoundedCornerShape(ExecutingRadii.lg),
            title = { Text(stringResource(R.string.ui_discard_changes), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.ui_you_have_unsaved_edits_in_this_task), color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.a11y_discard), color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.ui_keep_editing), color = colors.textPrimary)
                }
            }
        )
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
            onClearTime = {
                startTimeMinutes = null
                reminderTimeMinutes = null
                reminderMode = ReminderMode.NONE
                showTimePicker = false
            },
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
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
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

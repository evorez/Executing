package `in`.evorez.executing.ui.components

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.CanonicalUnit
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.QuickLogKind
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingMotionTokens
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

sealed class QuickLogTarget {
    data class HabitTarget(
        val habit: HabitEntity,
        val logs: List<HabitLogEntity>,
        val linkedTracker: PersonalTrackerEntity? = null
    ) : QuickLogTarget()

    data class TrackerTarget(
        val tracker: PersonalTrackerEntity,
        val logs: List<TrackerLogEntity>,
        val linkedHabitsCount: Int = 0
    ) : QuickLogTarget()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickLogBottomSheet(
    target: QuickLogTarget,
    initialDateIso: String,
    waterCupSizeMl: Int = 250,
    onDismiss: () -> Unit,
    onSaveHabitValue: (HabitEntity, String, Double, String) -> Unit,
    onSaveTrackerValue: (Long, String, Double, String) -> Unit,
    onClearTrackerLog: ((Long, String) -> Unit)? = null,
    onLaunchFocusForHabit: ((HabitEntity, Double) -> Unit)? = null,
    onCommitHabitValue: (suspend (HabitEntity, String, Double, String) -> String?)? = null,
    onCommitTrackerValue: (suspend (Long, String, Double, String) -> String?)? = null
) {
    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val edition = resolved.edition
    val policy = ExecutingTheme.motionPolicy
    val haptics = LocalExecutingHaptics.current
    val coroutineScope = rememberCoroutineScope()
    val style = remember(edition, colors, resolved) {
        QuickLogEditionStyle.resolve(edition, colors, resolved)
    }

    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val yesterday = remember(today) { today.minusDays(1) }
    val yesterdayIso = remember(yesterday) { yesterday.toString() }

    val targetKey = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> "habit_${target.habit.id}"
            is QuickLogTarget.TrackerTarget -> "tracker_${target.tracker.id}"
        }
    }
    val allowExtendedPastDates = target is QuickLogTarget.TrackerTarget && target.linkedHabitsCount == 0

    val initialSafeDate = remember(initialDateIso, today, allowExtendedPastDates) {
        val parsed = runCatching { LocalDate.parse(initialDateIso) }.getOrNull()
        when {
            parsed == null || parsed.isAfter(today) -> todayIso
            !allowExtendedPastDates && parsed.isBefore(yesterday) -> todayIso
            else -> parsed.toString()
        }
    }

    var selectedDateIso by rememberSaveable(targetKey, initialSafeDate) {
        mutableStateOf(initialSafeDate)
    }

    val kind = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> QuickLogEngine.resolveHabitQuickLogKind(target.habit, target.linkedTracker)
            is QuickLogTarget.TrackerTarget -> QuickLogEngine.resolveTrackerQuickLogKind(target.tracker)
        }
    }
    val unitLabel = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> LinkedTrackerEngine.effectiveHabitUnit(target.habit)
            is QuickLogTarget.TrackerTarget -> target.tracker.unit
        }
    }
    val configuredTarget: Double? = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> HabitScheduleEngine.effectiveTargetValue(target.habit)
            is QuickLogTarget.TrackerTarget -> target.tracker.dailyTarget?.takeIf { it > 0.0 }
        }
    }
    val trackerStep: Double? = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> target.linkedTracker?.step?.takeIf { it > 0.0 }
            is QuickLogTarget.TrackerTarget -> target.tracker.step.takeIf { it > 0.0 }
        }
    }
    val maxLimit = remember(target, configuredTarget) {
        when (target) {
            is QuickLogTarget.HabitTarget -> ((configuredTarget ?: 1.0) * 4.0).coerceAtLeast(1000.0)
            is QuickLogTarget.TrackerTarget -> target.tracker.maxScale.coerceAtLeast(configuredTarget ?: 10.0)
        }
    }
    val minLimit = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget -> 0.0
            is QuickLogTarget.TrackerTarget -> target.tracker.minScale.coerceAtLeast(0.0)
        }
    }
    val stepAmount = remember(kind, configuredTarget, unitLabel, waterCupSizeMl, trackerStep) {
        QuickLogEngine.stepAmountFor(kind, configuredTarget, unitLabel, waterCupSizeMl, trackerStep)
    }

    val currentLoggedForSelectedDate = remember(target, selectedDateIso) {
        when (target) {
            is QuickLogTarget.HabitTarget ->
                target.logs.firstOrNull { it.habitId == target.habit.id && it.dateIso == selectedDateIso }?.recordedValue ?: 0.0
            is QuickLogTarget.TrackerTarget ->
                target.logs.firstOrNull { it.trackerId == target.tracker.id && it.dateIso == selectedDateIso }?.value ?: 0.0
        }
    }
    val currentStateForSelectedDate = remember(target, selectedDateIso) {
        when (target) {
            is QuickLogTarget.HabitTarget ->
                target.logs.firstOrNull { it.habitId == target.habit.id && it.dateIso == selectedDateIso }?.state
            is QuickLogTarget.TrackerTarget -> null
        }
    }
    val currentNoteForSelectedDate = remember(target, selectedDateIso) {
        when (target) {
            is QuickLogTarget.HabitTarget ->
                target.logs.firstOrNull { it.habitId == target.habit.id && it.dateIso == selectedDateIso }?.note.orEmpty()
            is QuickLogTarget.TrackerTarget ->
                target.logs.firstOrNull { it.trackerId == target.tracker.id && it.dateIso == selectedDateIso }?.note.orEmpty()
        }
    }

    var draftValue by rememberSaveable(targetKey, selectedDateIso) {
        mutableDoubleStateOf(
            if (kind == QuickLogKind.MOOD && currentLoggedForSelectedDate <= 0.0) 3.0
            else currentLoggedForSelectedDate
        )
    }
    var sleepHours by rememberSaveable(targetKey, selectedDateIso) {
        val totalMin = (currentLoggedForSelectedDate * 60.0).roundToInt().coerceIn(0, 14 * 60)
        mutableIntStateOf(totalMin / 60)
    }
    var sleepMinutes by rememberSaveable(targetKey, selectedDateIso) {
        val totalMin = (currentLoggedForSelectedDate * 60.0).roundToInt().coerceIn(0, 14 * 60)
        mutableIntStateOf(totalMin % 60)
    }
    var manualEntryOpen by rememberSaveable(targetKey, selectedDateIso) {
        mutableStateOf(false)
    }
    var manualText by rememberSaveable(targetKey, selectedDateIso) {
        mutableStateOf(LinkedTrackerEngine.formatQuantity(draftValue))
    }
    var noteExpanded by rememberSaveable(targetKey, selectedDateIso) {
        mutableStateOf(currentNoteForSelectedDate.isNotBlank())
    }
    var noteText by rememberSaveable(targetKey, selectedDateIso) {
        mutableStateOf(currentNoteForSelectedDate)
    }
    var showDateDialog by rememberSaveable(targetKey) {
        mutableStateOf(false)
    }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sleepHours, sleepMinutes, kind) {
        if (kind == QuickLogKind.SLEEP) {
            draftValue = when (LinkedTrackerEngine.parseUnit(unitLabel)) {
                CanonicalUnit.MINUTE -> (sleepHours * 60 + sleepMinutes).toDouble()
                else -> LinkedTrackerEngine.roundClean(sleepHours + sleepMinutes / 60.0)
            }
        }
    }

    val isDirty = QuickLogEngine.isDraftDirty(
        draftValue = draftValue,
        draftNote = noteText,
        persistedValue = if (kind == QuickLogKind.MOOD && currentLoggedForSelectedDate <= 0.0) 3.0 else currentLoggedForSelectedDate,
        persistedNote = currentNoteForSelectedDate
    )

    val parsedManual = if (manualEntryOpen) manualText.trim().toDoubleOrNull() else draftValue
    val validationError = when {
        kind == QuickLogKind.SLEEP || kind == QuickLogKind.BOOLEAN || kind == QuickLogKind.AVOIDANCE -> null
        manualEntryOpen && (parsedManual == null || !parsedManual.isFinite()) -> "Enter a valid number"
        (parsedManual ?: 0.0) < minLimit -> "Minimum is ${LinkedTrackerEngine.formatQuantity(minLimit, unitLabel)}"
        target is QuickLogTarget.TrackerTarget && (parsedManual ?: 0.0) > target.tracker.maxScale ->
            "Maximum is ${LinkedTrackerEngine.formatQuantity(target.tracker.maxScale, unitLabel)}"
        else -> null
    }

    fun applyDraftValue(next: Double) {
        val clamped = next.coerceIn(minLimit, maxLimit)
        draftValue = clamped
        manualText = LinkedTrackerEngine.formatQuantity(clamped)
        showDiscardConfirm = false
        saveError = null
    }

    fun attemptDismiss() {
        if (isSubmitting) return
        if (isDirty && !showDiscardConfirm) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    fun submitSave(finalVal: Double) {
        if (isSubmitting) return
        isSubmitting = true
        saveError = null
        val safeVal = finalVal.coerceIn(minLimit, maxLimit)
        haptics.habitCheck(safeVal >= (configuredTarget ?: 1.0))
        val trimmedNote = noteText.trim()
        when (target) {
            is QuickLogTarget.HabitTarget -> {
                val commitFn = onCommitHabitValue
                if (commitFn != null) {
                    coroutineScope.launch {
                        val err = commitFn(target.habit, selectedDateIso, safeVal, trimmedNote)
                        isSubmitting = false
                        if (err == null) {
                            onDismiss()
                        } else {
                            saveError = err
                        }
                    }
                } else {
                    onSaveHabitValue(target.habit, selectedDateIso, safeVal, trimmedNote)
                    onDismiss()
                }
            }
            is QuickLogTarget.TrackerTarget -> {
                val commitFn = onCommitTrackerValue
                if (commitFn != null) {
                    coroutineScope.launch {
                        val err = commitFn(target.tracker.id, selectedDateIso, safeVal, trimmedNote)
                        isSubmitting = false
                        if (err == null) {
                            onDismiss()
                        } else {
                            saveError = err
                        }
                    }
                } else {
                    onSaveTrackerValue(target.tracker.id, selectedDateIso, safeVal, trimmedNote)
                    onDismiss()
                }
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { next ->
            if (next == SheetValue.Hidden && isDirty && !showDiscardConfirm && !isSubmitting) {
                showDiscardConfirm = true
                false
            } else {
                !isSubmitting
            }
        }
    )

    BackHandler(enabled = isDirty && !showDiscardConfirm && !isSubmitting) {
        showDiscardConfirm = true
    }

    val titleText = when (target) {
        is QuickLogTarget.HabitTarget -> target.habit.name
        is QuickLogTarget.TrackerTarget -> target.tracker.name
    }
    val subtitleText = when (target) {
        is QuickLogTarget.HabitTarget -> {
            val linkNote = target.linkedTracker?.let { " · Synced with ${it.name}" }.orEmpty()
            when (target.habit.type) {
                HabitType.BOOLEAN -> "Daily completion$linkNote"
                HabitType.AVOIDANCE -> "Avoidance target · Clean day confirmation$linkNote"
                HabitType.DURATION -> "Target: ${QuickLogEngine.formatDurationMinutes(configuredTarget ?: 30.0)}$linkNote"
                HabitType.NUMERICAL -> "Target: ${LinkedTrackerEngine.formatQuantity(configuredTarget ?: 1.0, unitLabel)}$linkNote"
            }
        }
        is QuickLogTarget.TrackerTarget -> {
            val tgtText = configuredTarget?.let {
                "Target: ${LinkedTrackerEngine.formatQuantity(it, unitLabel)}"
            } ?: "Self-reported tracker"
            val syncText = if (target.linkedHabitsCount > 0) " · Synced (${target.linkedHabitsCount})" else ""
            "$tgtText$syncText"
        }
    }

    val isUnitTarget = QuickLogEngine.isBinaryUnitTarget(
        kind = kind,
        target = configuredTarget,
        unit = unitLabel,
        currentValue = draftValue
    )

    val useSlider = !isUnitTarget && (
        kind == QuickLogKind.NUMERICAL ||
            kind == QuickLogKind.DURATION ||
            kind == QuickLogKind.HYDRATION ||
            kind == QuickLogKind.TRACKER_TARGET ||
            (kind == QuickLogKind.TRACKER_UNBOUNDED && target is QuickLogTarget.TrackerTarget && target.tracker.maxScale <= 500.0)
        )

    val sliderMax = remember(configuredTarget, draftValue, maxLimit, target) {
        val baseScaleMax = when (target) {
            is QuickLogTarget.HabitTarget -> configuredTarget ?: 1.0
            is QuickLogTarget.TrackerTarget -> target.tracker.maxScale
        }
        QuickLogEngine.computeSliderMax(
            target = configuredTarget,
            currentValue = draftValue,
            scaleMax = baseScaleMax
        ).coerceAtMost(maxLimit)
    }

    val presets = remember(kind, configuredTarget, unitLabel, waterCupSizeMl) {
        QuickLogEngine.buildQuickPresets(kind, configuredTarget, unitLabel, waterCupSizeMl)
    }

    ModalBottomSheet(
        onDismissRequest = { attemptDismiss() },
        sheetState = sheetState,
        containerColor = style.sheetBg,
        shape = RoundedCornerShape(topStart = ExecutingRadii.xl, topEnd = ExecutingRadii.xl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header: [Icon] Habit Title / Target + [Close (48dp)]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (target) {
                    is QuickLogTarget.HabitTarget -> {
                        TaskIconTile(
                            iconKey = target.habit.iconKey,
                            category = target.habit.category,
                            emoji = target.habit.emoji,
                            colorKey = target.habit.colorKey,
                            customColorHex = target.habit.customColorHex,
                            isCompleted = (configuredTarget != null && draftValue >= configuredTarget) ||
                                currentStateForSelectedDate == HabitDayState.COMPLETED,
                            size = 42.dp,
                            habitName = target.habit.name
                        )
                    }
                    is QuickLogTarget.TrackerTarget -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = style.accentSoft,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (target.tracker.key == "water") Icons.Outlined.WaterDrop else Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = style.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = style.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { attemptDismiss() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_close), tint = style.textSecondary)
                }
            }

            // Unsaved dismissal confirmation banner
            AnimatedVisibility(
                visible = showDiscardConfirm,
                enter = ExecutingMotionTokens.panelEnter(policy),
                exit = ExecutingMotionTokens.panelExit(policy)
            ) {
                Surface(
                    shape = RoundedCornerShape(style.cardCornerRadius),
                    color = colors.warning.copy(alpha = 0.14f),
                    border = BorderStroke(ExecutingBorders.hairline, colors.warning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.ui_discard_unsaved_progress),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = style.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { showDiscardConfirm = false },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.ui_keep), color = style.accent, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = { onDismiss() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.a11y_discard), color = colors.danger, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 2. Date Selector: [Today] [Yesterday] [Choose Date]
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SheetDateChip(
                    label = "Today",
                    selected = selectedDateIso == todayIso,
                    style = style,
                    onClick = {
                        haptics.calendarSelect()
                        selectedDateIso = todayIso
                        showDiscardConfirm = false
                        saveError = null
                    }
                )
                SheetDateChip(
                    label = "Yesterday",
                    selected = selectedDateIso == yesterdayIso,
                    style = style,
                    onClick = {
                        haptics.calendarSelect()
                        selectedDateIso = yesterdayIso
                        showDiscardConfirm = false
                        saveError = null
                    }
                )
                val customDateActive = selectedDateIso != todayIso && selectedDateIso != yesterdayIso
                val chooseLabel = if (customDateActive) {
                    runCatching {
                        LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("MMM d"))
                    }.getOrDefault("Choose Date")
                } else {
                    "Choose Date"
                }
                SheetDateChip(
                    label = chooseLabel,
                    selected = customDateActive,
                    style = style,
                    leadingIcon = Icons.Outlined.CalendarMonth,
                    onClick = {
                        haptics.buttonPress()
                        showDateDialog = true
                    }
                )
            }

            // 3. Habit-type-intelligent body
            when (kind) {
                QuickLogKind.BOOLEAN -> {
                    val isDone = currentStateForSelectedDate == HabitDayState.COMPLETED || draftValue >= 1.0
                    Surface(
                        shape = RoundedCornerShape(style.cardCornerRadius),
                        color = style.cardBg,
                        border = BorderStroke(ExecutingBorders.hairline, style.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isDone) "Completed for this day" else "Ready to complete",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDone) style.success else style.textPrimary
                            )
                            Text(stringResource(R.string.ui_tip_tap_the_checkbox_or_swipe_right_on_any_card_to_comple),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                QuickLogKind.AVOIDANCE -> {
                    val isClean = currentStateForSelectedDate == HabitDayState.COMPLETED || draftValue >= 1.0
                    Surface(
                        shape = RoundedCornerShape(style.cardCornerRadius),
                        color = style.cardBg,
                        border = BorderStroke(ExecutingBorders.hairline, style.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = if (isClean) style.success else style.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isClean) "Clean day confirmed" else "Confirm clean day",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = style.textPrimary
                                )
                            }
                            Text(stringResource(R.string.ui_success_means_avoiding_this_habit_for_the_selected_day),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.habitCheck(true)
                                        applyDraftValue(1.0)
                                    },
                                    shape = RoundedCornerShape(style.pillCornerRadius),
                                    border = BorderStroke(
                                        1.dp,
                                        if (draftValue >= 1.0) style.success else style.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = style.success, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.ui_clean_day),
                                        color = if (draftValue >= 1.0) style.success else style.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        applyDraftValue(0.0)
                                    },
                                    shape = RoundedCornerShape(style.pillCornerRadius),
                                    border = BorderStroke(
                                        1.dp,
                                        if (draftValue < 1.0 && currentStateForSelectedDate == HabitDayState.MISSED) colors.danger else style.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(stringResource(R.string.ui_slip_recorded),
                                        color = style.textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                QuickLogKind.MOOD -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val curMood = draftValue.roundToInt().coerceIn(1, 5)
                        MoodEmojis.entries.forEach { (level, emoji) ->
                            val selected = curMood == level
                            val moodLabel = MoodEmojis.labelFor(level)
                            Surface(
                                shape = RoundedCornerShape(style.cardCornerRadius),
                                color = if (selected) style.accentSoft else style.cardBg,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) style.accent else style.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(style.cardCornerRadius))
                                    .semantics { contentDescription = moodLabel }
                                    .clickable {
                                        haptics.segmentSwitch()
                                        applyDraftValue(level.toDouble())
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                        }
                    }
                }

                QuickLogKind.SLEEP -> {
                    Surface(
                        shape = RoundedCornerShape(style.cardCornerRadius),
                        color = style.cardBg,
                        border = BorderStroke(ExecutingBorders.hairline, style.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StepperColumn(
                                    label = "HOURS",
                                    valueText = "${sleepHours}h",
                                    onDecrement = {
                                        haptics.buttonPress()
                                        sleepHours = (sleepHours - 1).coerceAtLeast(0)
                                    },
                                    onIncrement = {
                                        haptics.buttonPress()
                                        sleepHours = (sleepHours + 1).coerceAtMost(14)
                                    }
                                )
                                StepperColumn(
                                    label = "MINUTES",
                                    valueText = "${sleepMinutes}m",
                                    onDecrement = {
                                        haptics.buttonPress()
                                        val nextMin = sleepMinutes - 15
                                        if (nextMin < 0 && sleepHours > 0) {
                                            sleepHours -= 1
                                            sleepMinutes = 45
                                        } else {
                                            sleepMinutes = nextMin.coerceAtLeast(0)
                                        }
                                    },
                                    onIncrement = {
                                        haptics.buttonPress()
                                        val nextMin = sleepMinutes + 15
                                        if (nextMin >= 60 && sleepHours < 14) {
                                            sleepHours += 1
                                            sleepMinutes = 0
                                        } else {
                                            sleepMinutes = nextMin.coerceAtMost(45)
                                        }
                                    }
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(6 to 30, 7 to 0, 7 to 30, 8 to 0).forEach { (h, m) ->
                                    val selected = sleepHours == h && sleepMinutes == m
                                    SheetPresetChip(
                                        label = if (m == 0) "${h}h" else "${h}h ${m}m",
                                        subLabel = null,
                                        selected = selected,
                                        style = style,
                                        onClick = {
                                            haptics.buttonPress()
                                            sleepHours = h
                                            sleepMinutes = m
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // NUMERICAL, DURATION, HYDRATION, TRACKER_TARGET, TRACKER_UNBOUNDED
                    Surface(
                        shape = RoundedCornerShape(style.cardCornerRadius),
                        color = style.cardBg,
                        border = BorderStroke(ExecutingBorders.hairline, style.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Hero live numerical + percentage readout (tap to open manual entry)
                            val heroText = QuickLogEngine.formatHeroReadout(draftValue, configuredTarget, unitLabel, kind)
                            val pctValue = QuickLogEngine.computePercent(draftValue, configuredTarget)
                            val pctText = if (configuredTarget != null && configuredTarget > 0.0) {
                                if (draftValue > configuredTarget) {
                                    "${QuickLogEngine.formatPercent(draftValue, configuredTarget)} · Over target"
                                } else {
                                    QuickLogEngine.formatPercent(draftValue, configuredTarget)
                                }
                            } else {
                                null
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) {
                                        haptics.buttonPress()
                                        manualText = LinkedTrackerEngine.formatQuantity(draftValue)
                                        manualEntryOpen = !manualEntryOpen
                                    }
                                    .padding(vertical = 4.dp)
                                    .semantics {
                                        contentDescription = "$heroText. Tap to type an exact value."
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = heroText,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (configuredTarget != null && draftValue >= configuredTarget) {
                                            style.success
                                        } else {
                                            style.textPrimary
                                        }
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.a11y_edit_value),
                                        tint = style.textTertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                if (pctText != null) {
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (pctValue >= 100.0) style.success else style.accent
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = manualEntryOpen,
                                enter = ExecutingMotionTokens.panelEnter(policy),
                                exit = ExecutingMotionTokens.panelExit(policy)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = manualText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }
                                            if (filtered.count { it == '.' } <= 1) {
                                                manualText = filtered
                                                filtered.toDoubleOrNull()?.let { v ->
                                                    if (v.isFinite() && v >= minLimit && v <= maxLimit) {
                                                        draftValue = v
                                                    }
                                                }
                                            }
                                        },
                                        label = {
                                            Text(
                                                if (kind == QuickLogKind.DURATION) "Duration ($unitLabel)"
                                                else if (unitLabel.isNotBlank()) "Exact value ($unitLabel)"
                                                else "Exact value"
                                            )
                                        },
                                        isError = validationError != null,
                                        supportingText = validationError?.let { err -> { Text(err) } },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                manualText.toDoubleOrNull()?.let { v ->
                                                    applyDraftValue(v)
                                                }
                                                manualEntryOpen = false
                                            }
                                        ),
                                        shape = RoundedCornerShape(ExecutingRadii.sm),
                                        colors = executingTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            manualText.toDoubleOrNull()?.let { v -> applyDraftValue(v) }
                                            manualEntryOpen = false
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(stringResource(R.string.a11y_done), color = style.accent, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            if (isUnitTarget) {
                                // Target of 1 requires minimal interaction: direct 1-tap toggle without clumsy 0..1 slider
                                val targetNum = configuredTarget ?: 1.0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SheetPresetChip(
                                        label = "0 · Not Done",
                                        subLabel = null,
                                        selected = draftValue < targetNum,
                                        style = style,
                                        onClick = {
                                            haptics.buttonPress()
                                            applyDraftValue(0.0)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SheetPresetChip(
                                        label = "1 · Target Met",
                                        subLabel = null,
                                        selected = draftValue >= targetNum,
                                        style = style,
                                        onClick = {
                                            haptics.buttonPress()
                                            applyDraftValue(targetNum)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                // [−] Interactive Progress Slider [+]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StepCircleButton48(
                                        icon = Icons.Outlined.Remove,
                                        contentDescription = stringResource(R.string.a11y_decrease_value),
                                        background = style.cardSoftBg,
                                        border = style.cardBorder,
                                        tint = style.textPrimary,
                                        onClick = {
                                            haptics.buttonPress()
                                            applyDraftValue(draftValue - stepAmount)
                                        }
                                    )

                                    if (useSlider) {
                                        ExecutingInteractiveProgressSlider(
                                            value = draftValue,
                                            maxRange = sliderMax,
                                            targetValue = configuredTarget,
                                            kind = kind,
                                            unitLabel = unitLabel,
                                            style = style,
                                            valueFormatter = { v ->
                                                QuickLogEngine.formatValueOnly(v, unitLabel, kind)
                                            },
                                            onValueChange = { next ->
                                                draftValue = next
                                                manualText = LinkedTrackerEngine.formatQuantity(next)
                                                showDiscardConfirm = false
                                                saveError = null
                                            },
                                            trackerStep = trackerStep,
                                            accessibilityLabel = titleText,
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Step: ±${QuickLogEngine.formatValueOnly(stepAmount, unitLabel, kind)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.textSecondary
                                            )
                                        }
                                    }

                                    StepCircleButton48(
                                        icon = Icons.Outlined.Add,
                                        contentDescription = stringResource(R.string.a11y_increase_value),
                                        background = style.accentSoft,
                                        border = style.accent.copy(alpha = 0.45f),
                                        tint = style.accent,
                                        onClick = {
                                            haptics.buttonPress()
                                            applyDraftValue(draftValue + stepAmount)
                                        }
                                    )
                                }
                            }

                            if (useSlider) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 56.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (kind == QuickLogKind.DURATION) "0m" else "0",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = style.textTertiary
                                    )
                                    if (configuredTarget != null && configuredTarget < sliderMax) {
                                        Text(
                                            text = "Target ${QuickLogEngine.formatValueOnly(configuredTarget, "", kind, preferWholeIntegers = true)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = style.success
                                        )
                                    }
                                    Text(
                                        text = QuickLogEngine.formatValueOnly(
                                            value = sliderMax,
                                            unit = "",
                                            kind = kind,
                                            preferWholeIntegers = QuickLogEngine.isWholeNumber(sliderMax)
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = style.textTertiary
                                    )
                                }
                            }

                            if (kind == QuickLogKind.HYDRATION) {
                                val cupText = LinkedTrackerEngine.formatQuantity(stepAmount, unitLabel)
                                Text(
                                    text = "Cup size: ${waterCupSizeMl} ml ($cupText)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.textSecondary
                                )
                            }
                        }
                    }

                    // 4. Quick Presets ([25%] [50%] [75%] [100%] or hydration / duration equivalents)
                    if (presets.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { preset ->
                                val isSelected = !preset.isAdditive &&
                                    kotlin.math.abs(draftValue - preset.value) < 0.01
                                SheetPresetChip(
                                    label = preset.label,
                                    subLabel = preset.subLabel,
                                    selected = isSelected,
                                    style = style,
                                    onClick = {
                                        haptics.buttonPress()
                                        val nextVal = if (preset.isAdditive) {
                                            draftValue + preset.value
                                        } else {
                                            preset.value
                                        }
                                        applyDraftValue(nextVal)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 5. Duration Focus Timer option (never fabricates history)
            if (kind == QuickLogKind.DURATION &&
                target is QuickLogTarget.HabitTarget &&
                onLaunchFocusForHabit != null
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onLaunchFocusForHabit(target.habit, currentLoggedForSelectedDate)
                    },
                    shape = RoundedCornerShape(style.pillCornerRadius),
                    border = BorderStroke(1.dp, style.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = style.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ui_start_focus_timer), color = style.accent, fontWeight = FontWeight.SemiBold)
                }
            }

            // 6. Collapsible [ Add optional note ▾ ]
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            haptics.buttonPress()
                            noteExpanded = !noteExpanded
                        }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (noteText.isNotBlank()) "Note: ${noteText.trim()}" else "Add optional note",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (noteExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (noteExpanded) "Collapse note" else "Expand note",
                        tint = style.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(
                    visible = noteExpanded,
                    enter = ExecutingMotionTokens.panelEnter(policy),
                    exit = ExecutingMotionTokens.panelExit(policy)
                ) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = {
                            noteText = it
                            saveError = null
                        },
                        label = { Text(stringResource(R.string.ui_note_optional)) },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (saveError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.danger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$saveError Your draft is preserved.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.danger,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 7. Action Bar: Secondary Reset + [ Save Progress ] [ ✓ Complete ]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (kind == QuickLogKind.BOOLEAN || kind == QuickLogKind.AVOIDANCE) {
                    TextButton(
                        onClick = {
                            if (isSubmitting) return@TextButton
                            haptics.buttonPress()
                            when (target) {
                                is QuickLogTarget.HabitTarget -> submitSave(0.0)
                                is QuickLogTarget.TrackerTarget -> {
                                    isSubmitting = true
                                    onClearTrackerLog?.invoke(target.tracker.id, selectedDateIso)
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.a11y_reset), color = style.textSecondary)
                    }
                    Button(
                        onClick = {
                            val saveVal = if (kind == QuickLogKind.BOOLEAN) 1.0 else draftValue
                            submitSave(saveVal)
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(style.pillCornerRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.accent,
                            contentColor = style.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (kind == QuickLogKind.AVOIDANCE) {
                                if (draftValue >= 1.0) "Save Clean Day" else "Save Log"
                            } else {
                                "Complete"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (isSubmitting) return@IconButton
                            haptics.buttonPress()
                            when (target) {
                                is QuickLogTarget.HabitTarget -> submitSave(0.0)
                                is QuickLogTarget.TrackerTarget -> {
                                    isSubmitting = true
                                    onClearTrackerLog?.invoke(target.tracker.id, selectedDateIso)
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Reset logged progress" }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = stringResource(R.string.a11y_reset),
                            tint = style.textSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = { submitSave(parsedManual ?: draftValue) },
                        enabled = validationError == null && !isSubmitting,
                        shape = RoundedCornerShape(style.pillCornerRadius),
                        border = BorderStroke(1.dp, style.cardBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.ui_save_progress),
                            color = style.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }

                    val completeTargetVal = QuickLogEngine.resolveCompleteTargetValue(
                        existingLogged = currentLoggedForSelectedDate,
                        draftValue = parsedManual ?: draftValue,
                        target = configuredTarget ?: maxLimit
                    )
                    Button(
                        onClick = { submitSave(completeTargetVal) },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(style.pillCornerRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.accent,
                            contentColor = style.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_complete),
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showDateDialog) {
        if (allowExtendedPastDates) {
            val todayEndMillis = remember(today) {
                today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }
            val initialMillis = remember(selectedDateIso) {
                runCatching {
                    LocalDate.parse(selectedDateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                }.getOrDefault(todayEndMillis)
            }
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = initialMillis,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        return utcTimeMillis <= todayEndMillis
                    }
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDateDialog = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                                if (!picked.isAfter(today)) {
                                    selectedDateIso = picked.toString()
                                }
                            }
                            showDateDialog = false
                        }
                    ) {
                        Text(stringResource(R.string.ui_select), color = style.accent)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDateDialog = false }) {
                        Text(stringResource(R.string.a11y_cancel), color = style.textSecondary)
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        } else {
            // Habits & linked trackers enforce Today / Yesterday eligibility (never future dates or > 1d past)
            AlertDialog(
                onDismissRequest = { showDateDialog = false },
                containerColor = style.sheetBg,
                shape = RoundedCornerShape(style.cardCornerRadius),
                title = { Text(stringResource(R.string.ui_choose_eligible_date), color = style.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Today (${today.format(DateTimeFormatter.ofPattern("MMM d"))})" to todayIso,
                            "Yesterday (${yesterday.format(DateTimeFormatter.ofPattern("MMM d"))})" to yesterdayIso
                        ).forEach { (label, iso) ->
                            val selected = selectedDateIso == iso
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) style.accentSoft else style.cardBg,
                                border = BorderStroke(1.dp, if (selected) style.accent else style.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.calendarSelect()
                                        selectedDateIso = iso
                                        showDateDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) style.accent else style.textPrimary
                                    )
                                    if (selected) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = style.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Text(stringResource(R.string.ui_future_dates_and_older_history_are_locked_to_protect_stre),
                            style = MaterialTheme.typography.labelSmall,
                            color = style.textTertiary
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDateDialog = false }) {
                        Text(stringResource(R.string.a11y_close), color = style.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun SheetDateChip(
    label: String,
    selected: Boolean,
    style: QuickLogEditionStyle,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(style.pillCornerRadius),
        color = if (selected) style.accentSoft else style.cardBg,
        border = BorderStroke(1.dp, if (selected) style.accent else style.cardBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.pillCornerRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) style.accent else style.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) style.accent else style.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SheetPresetChip(
    label: String,
    subLabel: String?,
    selected: Boolean,
    style: QuickLogEditionStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(style.pillCornerRadius),
        color = if (selected) style.accentSoft else style.cardSoftBg,
        border = BorderStroke(1.dp, if (selected) style.accent else style.cardBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.pillCornerRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (selected) style.accent else style.textPrimary,
                maxLines = 1
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (selected) style.accent else style.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StepCircleButton48(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    background: Color,
    border: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = background,
        border = BorderStroke(ExecutingBorders.hairline, border),
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun StepperColumn(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(ExecutingBorders.hairline, colors.border),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.textPrimary
            )
            Surface(
                shape = CircleShape,
                color = colors.accentSoft,
                border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onIncrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase $label", tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

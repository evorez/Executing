package `in`.evorez.executing.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.CanonicalUnit
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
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
    onLaunchFocusForHabit: ((HabitEntity, Double) -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val todayIso = remember(today) { today.toString() }
    val yesterday = remember(today) { today.minusDays(1) }
    val yesterdayIso = remember(yesterday) { yesterday.toString() }

    val isHabitTarget = target is QuickLogTarget.HabitTarget
    val allowExtendedPastDates = target is QuickLogTarget.TrackerTarget && target.linkedHabitsCount == 0

    val initialSafeDate = remember(initialDateIso, today, allowExtendedPastDates) {
        val parsed = runCatching { LocalDate.parse(initialDateIso) }.getOrNull()
        when {
            parsed == null || parsed.isAfter(today) -> todayIso
            !allowExtendedPastDates && parsed.isBefore(yesterday) -> todayIso
            else -> parsed.toString()
        }
    }
    var selectedDateIso by remember(target, initialSafeDate) { mutableStateOf(initialSafeDate) }

    val trackerKey = when (target) {
        is QuickLogTarget.HabitTarget -> target.linkedTracker?.key
        is QuickLogTarget.TrackerTarget -> target.tracker.key
    }
    val unitLabel = when (target) {
        is QuickLogTarget.HabitTarget -> LinkedTrackerEngine.effectiveHabitUnit(target.habit)
        is QuickLogTarget.TrackerTarget -> target.tracker.unit
    }
    val isSleepMode = trackerKey == "sleep"
    val isMoodMode = trackerKey == "mood"
    val isWaterMode = trackerKey == "water"
    val isEnergyMode = trackerKey == "energy"
    val isDurationHabit = target is QuickLogTarget.HabitTarget && target.habit.type == HabitType.DURATION

    val maxLimit = when (target) {
        is QuickLogTarget.HabitTarget -> {
            val t = HabitScheduleEngine.effectiveTargetValue(target.habit)
            (t * 4.0).coerceAtLeast(1000.0)
        }
        is QuickLogTarget.TrackerTarget -> target.tracker.maxScale.coerceAtLeast(10.0)
    }
    val minLimit = when (target) {
        is QuickLogTarget.HabitTarget -> 0.0
        is QuickLogTarget.TrackerTarget -> target.tracker.minScale.coerceAtLeast(0.0)
    }
    val stepAmount = when (target) {
        is QuickLogTarget.HabitTarget -> LinkedTrackerEngine.quickStepForHabit(target.habit, target.linkedTracker, waterCupSizeMl)
        is QuickLogTarget.TrackerTarget -> when (target.tracker.key) {
            "water" -> LinkedTrackerEngine.waterCupDeltaInTrackerUnit(target.tracker, waterCupSizeMl)
            else -> target.tracker.step.coerceAtLeast(0.25)
        }
    }

    val currentLoggedForSelectedDate = remember(target, selectedDateIso) {
        when (target) {
            is QuickLogTarget.HabitTarget ->
                target.logs.firstOrNull { it.habitId == target.habit.id && it.dateIso == selectedDateIso }?.recordedValue ?: 0.0
            is QuickLogTarget.TrackerTarget ->
                target.logs.firstOrNull { it.trackerId == target.tracker.id && it.dateIso == selectedDateIso }?.value ?: 0.0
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

    val recentEntry = remember(target) {
        when (target) {
            is QuickLogTarget.HabitTarget ->
                target.logs.filter { it.habitId == target.habit.id && it.recordedValue > 0.0 }
                    .maxByOrNull { it.dateIso }
                    ?.let { it.dateIso to it.recordedValue }
            is QuickLogTarget.TrackerTarget ->
                target.logs.filter { it.trackerId == target.tracker.id && it.value > 0.0 }
                    .maxByOrNull { it.dateIso }
                    ?.let { it.dateIso to it.value }
        }
    }

    var inputText by remember(target, selectedDateIso) {
        mutableStateOf(
            if (currentLoggedForSelectedDate > 0.0) LinkedTrackerEngine.formatQuantity(currentLoggedForSelectedDate)
            else if (isMoodMode) "3"
            else "0"
        )
    }
    var sleepHours by remember(target, selectedDateIso) {
        val totalMin = (currentLoggedForSelectedDate * 60.0).roundToInt().coerceIn(0, 14 * 60)
        mutableIntStateOf(totalMin / 60)
    }
    var sleepMinutes by remember(target, selectedDateIso) {
        val totalMin = (currentLoggedForSelectedDate * 60.0).roundToInt().coerceIn(0, 14 * 60)
        mutableIntStateOf(totalMin % 60)
    }
    var noteText by remember(target, selectedDateIso) {
        mutableStateOf(currentNoteForSelectedDate)
    }

    LaunchedEffect(sleepHours, sleepMinutes, isSleepMode) {
        if (isSleepMode) {
            val decimalVal = when (LinkedTrackerEngine.parseUnit(unitLabel)) {
                CanonicalUnit.MINUTE -> (sleepHours * 60 + sleepMinutes).toDouble()
                else -> LinkedTrackerEngine.roundClean(sleepHours + sleepMinutes / 60.0)
            }
            inputText = LinkedTrackerEngine.formatQuantity(decimalVal)
        }
    }

    val parsedNumeric = inputText.trim().toDoubleOrNull()
    val validationError = when {
        isSleepMode -> null
        parsedNumeric == null || !parsedNumeric.isFinite() -> "Enter a valid number"
        parsedNumeric < 0.0 -> "Value cannot be negative"
        isMoodMode && (parsedNumeric < 1.0 || parsedNumeric > 5.0) -> "Choose a mood from 1 to 5"
        target is QuickLogTarget.TrackerTarget && parsedNumeric > target.tracker.maxScale ->
            "Maximum is ${LinkedTrackerEngine.formatQuantity(target.tracker.maxScale, unitLabel)}"
        else -> null
    }

    val titleText = when (target) {
        is QuickLogTarget.HabitTarget -> target.habit.name
        is QuickLogTarget.TrackerTarget -> target.tracker.name
    }
    val subtitleText = when (target) {
        is QuickLogTarget.HabitTarget -> {
            val tgt = HabitScheduleEngine.effectiveTargetValue(target.habit)
            val linkNote = target.linkedTracker?.let { " · Synced with ${it.name}" }.orEmpty()
            "Target: ${LinkedTrackerEngine.formatQuantity(tgt, unitLabel)}$linkNote"
        }
        is QuickLogTarget.TrackerTarget -> {
            val tgtText = target.tracker.dailyTarget?.let {
                "Target: ${LinkedTrackerEngine.formatQuantity(it, unitLabel)}"
            } ?: "Self-reported tracker"
            val syncText = if (target.linkedHabitsCount > 0) " · Synced (${target.linkedHabitsCount})" else ""
            "$tgtText$syncText"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(topStart = ExecutingRadii.xl, topEnd = ExecutingRadii.xl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(titleText, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(subtitleText, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                }
            }

            // Date selector (Today / Yesterday, plus optional recent day for standalone unlinked trackers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExecutingPillChip(
                    label = "Today",
                    selected = selectedDateIso == todayIso,
                    onClick = {
                        haptics.calendarSelect()
                        selectedDateIso = todayIso
                    }
                )
                ExecutingPillChip(
                    label = "Yesterday",
                    selected = selectedDateIso == yesterdayIso,
                    onClick = {
                        haptics.calendarSelect()
                        selectedDateIso = yesterdayIso
                    }
                )
                if (allowExtendedPastDates) {
                    val twoDaysAgoIso = today.minusDays(2).toString()
                    val twoDaysLabel = today.minusDays(2).format(DateTimeFormatter.ofPattern("MMM d"))
                    ExecutingPillChip(
                        label = twoDaysLabel,
                        selected = selectedDateIso == twoDaysAgoIso,
                        onClick = {
                            haptics.calendarSelect()
                            selectedDateIso = twoDaysAgoIso
                        }
                    )
                }
            }

            if (recentEntry != null) {
                Text(
                    text = "Recent: ${LinkedTrackerEngine.formatQuantity(recentEntry.second, unitLabel)} on ${recentEntry.first}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary
                )
            }

            when {
                isMoodMode -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val curMood = parsedNumeric?.roundToInt() ?: 3
                        MoodEmojis.entries.forEach { (level, emoji) ->
                            val selected = curMood == level
                            Surface(
                                shape = RoundedCornerShape(ExecutingRadii.md),
                                color = if (selected) colors.accentSoft else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(ExecutingRadii.md))
                                    .clickable {
                                        haptics.buttonPress()
                                        inputText = level.toString()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(emoji, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "$level",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                isSleepMode -> {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.md),
                        color = colors.surfaceRecessed,
                        border = BorderStroke(ExecutingBorders.hairline, colors.borderSubtle),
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
                                    ExecutingPillChip(
                                        label = if (m == 0) "${h}h" else "${h}h ${m}m",
                                        selected = selected,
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
                    // Direct input + +/- steppers + unit + quick presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceRecessed,
                            border = BorderStroke(ExecutingBorders.hairline, colors.border),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    val cur = parsedNumeric ?: 0.0
                                    val next = (cur - stepAmount).coerceAtLeast(minLimit)
                                    inputText = LinkedTrackerEngine.formatQuantity(next)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease", tint = colors.textPrimary)
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    inputText = filtered
                                }
                            },
                            label = { Text(if (unitLabel.isNotBlank()) "Value ($unitLabel)" else "Value") },
                            isError = validationError != null,
                            supportingText = validationError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(ExecutingRadii.sm),
                            colors = executingTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            shape = CircleShape,
                            color = colors.accentSoft,
                            border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    val cur = parsedNumeric ?: 0.0
                                    val next = (cur + stepAmount).coerceAtMost(maxLimit)
                                    inputText = LinkedTrackerEngine.formatQuantity(next)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Add, contentDescription = "Increase", tint = colors.accent)
                            }
                        }
                    }

                    if (isWaterMode) {
                        val cupStepText = LinkedTrackerEngine.formatQuantity(stepAmount, unitLabel)
                        Text(
                            text = "Cup size: ${waterCupSizeMl} ml ($cupStepText)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 3).forEach { cups ->
                                val delta = stepAmount * cups
                                ExecutingPillChip(
                                    label = "+$cups cup${if (cups > 1) "s" else ""}",
                                    selected = false,
                                    onClick = {
                                        haptics.buttonPress()
                                        val cur = parsedNumeric ?: 0.0
                                        val next = (cur + delta).coerceAtMost(maxLimit)
                                        inputText = LinkedTrackerEngine.formatQuantity(next)
                                    }
                                )
                            }
                        }
                    } else if (isEnergyMode) {
                        val maxInt = maxLimit.roundToInt().coerceIn(5, 10)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..maxInt).forEach { lvl ->
                                ExecutingPillChip(
                                    label = "$lvl",
                                    selected = parsedNumeric?.roundToInt() == lvl,
                                    onClick = {
                                        haptics.buttonPress()
                                        inputText = lvl.toString()
                                    }
                                )
                            }
                        }
                    } else if (isDurationHabit) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 10, 15, 30).forEach { mins ->
                                ExecutingPillChip(
                                    label = "+${mins}m",
                                    selected = false,
                                    onClick = {
                                        haptics.buttonPress()
                                        val cur = parsedNumeric ?: 0.0
                                        inputText = LinkedTrackerEngine.formatQuantity((cur + mins).coerceAtMost(maxLimit))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (isDurationHabit && target is QuickLogTarget.HabitTarget && onLaunchFocusForHabit != null) {
                OutlinedButton(
                    onClick = {
                        haptics.buttonPress()
                        onDismiss()
                        onLaunchFocusForHabit(target.habit, currentLoggedForSelectedDate)
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Focus Timer", color = colors.accent)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        haptics.buttonPress()
                        when (target) {
                            is QuickLogTarget.HabitTarget -> {
                                onSaveHabitValue(target.habit, selectedDateIso, 0.0, "")
                            }
                            is QuickLogTarget.TrackerTarget -> {
                                onClearTrackerLog?.invoke(target.tracker.id, selectedDateIso)
                            }
                        }
                        onDismiss()
                    }
                ) {
                    Text("Reset", color = colors.textSecondary)
                }

                Button(
                    onClick = {
                        val finalValue = when {
                            isSleepMode -> {
                                when (LinkedTrackerEngine.parseUnit(unitLabel)) {
                                    CanonicalUnit.MINUTE -> (sleepHours * 60 + sleepMinutes).toDouble()
                                    else -> LinkedTrackerEngine.roundClean(sleepHours + sleepMinutes / 60.0)
                                }
                            }
                            else -> parsedNumeric ?: 0.0
                        }
                        haptics.habitCheck(finalValue > 0.0)
                        when (target) {
                            is QuickLogTarget.HabitTarget ->
                                onSaveHabitValue(target.habit, selectedDateIso, finalValue, noteText.trim())
                            is QuickLogTarget.TrackerTarget ->
                                onSaveTrackerValue(target.tracker.id, selectedDateIso, finalValue, noteText.trim())
                        }
                        onDismiss()
                    },
                    enabled = validationError == null,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Save Log", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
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
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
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
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onIncrement)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase $label", tint = colors.accent, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

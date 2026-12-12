package `in`.evorez.executing.ui.screens.trackers

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private enum class TrackerChartPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Composable
fun TrackersScreen(
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    onBack: () -> Unit,
    onSetEnabled: (PersonalTrackerEntity, Boolean) -> Unit,
    onLogValue: (Long, String, Double) -> Unit,
    onDeleteLog: (Long, String) -> Unit,
    onUpdateTarget: (PersonalTrackerEntity, Double?) -> Unit,
    onSaveCustomTracker: (PersonalTrackerEntity) -> Unit,
    onDeleteCustomTracker: (Long) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedDateIso = selectedDate.toString()

    var chartPeriod by remember { mutableStateOf(TrackerChartPeriod.DAILY) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var directInputTracker by remember { mutableStateOf<PersonalTrackerEntity?>(null) }
    var editTargetTracker by remember { mutableStateOf<PersonalTrackerEntity?>(null) }

    val logsByTracker = remember(trackerLogs) { trackerLogs.groupBy { it.trackerId } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Personal Tracker",
            subtitle = "Self-reported lifestyle logs",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        showCreateCustom = true
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Custom Tracker", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Historical Date Selector + Chart Period Filter
            item(key = "tracker_controls_header") {
                ExecutingCard(customPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                haptics.calendarSelect()
                                selectedDate = selectedDate.minusDays(1)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day", tint = colors.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (selectedDate == today) "TODAY" else selectedDate.format(DateTimeFormatter.ofPattern("EEEE")).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            Text(
                                text = selectedDate.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDate != today) {
                                IconButton(
                                    onClick = {
                                        haptics.calendarSelect()
                                        selectedDate = today
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Outlined.Today, contentDescription = "Today", tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (selectedDate.isBefore(today)) {
                                        haptics.calendarSelect()
                                        selectedDate = selectedDate.plusDays(1)
                                    }
                                },
                                enabled = selectedDate.isBefore(today),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next day",
                                    tint = if (selectedDate.isBefore(today)) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TrackerChartPeriod.entries) { period ->
                            ExecutingPillChip(
                                label = period.label,
                                selected = chartPeriod == period,
                                onClick = {
                                    haptics.segmentSwitch()
                                    chartPeriod = period
                                }
                            )
                        }
                    }
                }
            }

            items(trackers, key = { it.id }) { tracker ->
                val tLogs = logsByTracker[tracker.id].orEmpty()
                val logByDate = remember(tLogs) { tLogs.associateBy { it.dateIso } }
                val dateEntry = logByDate[selectedDateIso]
                val isMood = tracker.key == "mood"

                ExecutingCard(elevated = tracker.isEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tracker.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val targetSubtitle = when {
                                    isMood -> "1–5 discrete mood scale"
                                    tracker.dailyTarget != null -> "Target ${formatTrackerNumber(tracker.dailyTarget)} ${tracker.unit}".trim()
                                    else -> tracker.unit.ifBlank { "Custom unit" }
                                }
                                Text(
                                    text = targetSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textTertiary,
                                    modifier = Modifier.clickable(enabled = !isMood) {
                                        haptics.buttonPress()
                                        editTargetTracker = tracker
                                    }
                                )
                                if (!isMood) {
                                    Icon(
                                        Icons.Outlined.Edit,
                                        contentDescription = "Edit target",
                                        tint = colors.textTertiary,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clickable {
                                                haptics.buttonPress()
                                                editTargetTracker = tracker
                                            }
                                    )
                                }
                            }
                        }
                        if (!tracker.isBuiltIn) {
                            IconButton(onClick = {
                                haptics.destructiveAction()
                                onDeleteCustomTracker(tracker.id)
                            }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete tracker", tint = colors.danger)
                            }
                        }
                        Switch(
                            checked = tracker.isEnabled,
                            onCheckedChange = {
                                haptics.buttonPress()
                                onSetEnabled(tracker, it)
                            }
                        )
                    }

                    if (tracker.isEnabled) {
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                        if (isMood) {
                            val moods = listOf(5 to "😄", 4 to "🙂", 3 to "😐", 2 to "🙁", 1 to "😞")
                            val loggedInt = dateEntry?.value?.toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (loggedInt == null) "Not recorded" else "Mood: $loggedInt / 5",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (loggedInt == null) colors.textTertiary else colors.accent
                                )
                                if (dateEntry != null) {
                                    Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.danger,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.destructiveAction()
                                                onDeleteLog(tracker.id, selectedDateIso)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                moods.forEach { (level, emoji) ->
                                    val selected = loggedInt == level
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.accentSoft else colors.surfaceRecessed)
                                            .border(
                                                width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                                color = if (selected) colors.accent else colors.borderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                onLogValue(tracker.id, selectedDateIso, level.toDouble())
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                        } else {
                            // Transient slider state so dragging never hammers Room/Widgets per pixel
                            val persistedVal = dateEntry?.value
                            var sliderDraft by remember(tracker.id, selectedDateIso, persistedVal) {
                                mutableFloatStateOf(
                                    (persistedVal ?: tracker.minScale)
                                        .toFloat()
                                        .coerceIn(tracker.minScale.toFloat(), tracker.maxScale.toFloat())
                                )
                            }
                            var isSliding by remember(tracker.id, selectedDateIso) { mutableStateOf(false) }
                            var lastDetentBucket by remember(tracker.id, selectedDateIso, persistedVal) {
                                mutableIntStateOf((((persistedVal ?: tracker.minScale) - tracker.minScale) / tracker.step.coerceAtLeast(0.1)).roundToInt())
                            }
                            val shownValue = if (isSliding) sliderDraft.toDouble() else persistedVal

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.buttonPress()
                                            directInputTracker = tracker
                                        }
                                        .padding(end = 8.dp)
                                ) {
                                    if (shownValue == null) {
                                        Text(
                                            text = "Not recorded",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textTertiary
                                        )
                                        Text(
                                            text = "Tap to enter or slide",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = formatTrackerNumber(shownValue),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = colors.textPrimary
                                            )
                                            if (tracker.unit.isNotBlank()) {
                                                Text(
                                                    text = tracker.unit,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.textSecondary,
                                                    modifier = Modifier.padding(bottom = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (dateEntry != null) {
                                        IconButton(
                                            onClick = {
                                                haptics.destructiveAction()
                                                onDeleteLog(tracker.id, selectedDateIso)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear log", tint = colors.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    StepCircleButton("–") {
                                        haptics.buttonPress()
                                        val base = persistedVal ?: tracker.minScale
                                        val next = (base - tracker.step).coerceIn(tracker.minScale, tracker.maxScale)
                                        onLogValue(tracker.id, selectedDateIso, next)
                                    }
                                    StepCircleButton("+") {
                                        haptics.buttonPress()
                                        val base = persistedVal ?: tracker.minScale
                                        val next = (base + tracker.step).coerceIn(tracker.minScale, tracker.maxScale)
                                        onLogValue(tracker.id, selectedDateIso, next)
                                    }
                                }
                            }

                            Slider(
                                value = sliderDraft,
                                onValueChange = { raw ->
                                    isSliding = true
                                    val stepped = (Math.round((raw - tracker.minScale) / tracker.step) * tracker.step + tracker.minScale)
                                        .coerceIn(tracker.minScale, tracker.maxScale)
                                    sliderDraft = stepped.toFloat()
                                    val bucket = ((stepped - tracker.minScale) / tracker.step.coerceAtLeast(0.1)).roundToInt()
                                    if (bucket != lastDetentBucket) {
                                        lastDetentBucket = bucket
                                        haptics.sliderDetent()
                                    }
                                },
                                onValueChangeFinished = {
                                    isSliding = false
                                    haptics.saveSuccess()
                                    onLogValue(tracker.id, selectedDateIso, sliderDraft.toDouble())
                                },
                                valueRange = tracker.minScale.toFloat()..tracker.maxScale.toFloat()
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        TrackerPeriodChart(
                            tracker = tracker,
                            logsByDate = logByDate,
                            anchorDate = selectedDate,
                            period = chartPeriod
                        )
                    }
                }
            }
        }
    }

    // Direct numeric entry dialog
    directInputTracker?.let { tracker ->
        val existing = logsByTracker[tracker.id]?.firstOrNull { it.dateIso == selectedDateIso }?.value
        var draft by remember(tracker.id, selectedDateIso) {
            mutableStateOf(existing?.let { formatTrackerNumber(it) } ?: "")
        }
        val parsed = draft.trim().toDoubleOrNull()
        val inRange = parsed != null && parsed in tracker.minScale..tracker.maxScale
        AlertDialog(
            onDismissRequest = { directInputTracker = null },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("${tracker.name} Entry", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Value${if (tracker.unit.isNotBlank()) " (${tracker.unit})" else ""}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Allowed range: ${formatTrackerNumber(tracker.minScale)} – ${formatTrackerNumber(tracker.maxScale)} ${tracker.unit}".trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (draft.isNotEmpty() && !inRange) colors.danger else colors.textTertiary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (parsed != null && inRange) {
                            haptics.saveSuccess()
                            onLogValue(tracker.id, selectedDateIso, parsed)
                            directInputTracker = null
                        }
                    },
                    enabled = inRange,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { directInputTracker = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    // Edit daily target dialog
    editTargetTracker?.let { tracker ->
        var targetDraft by remember(tracker.id) {
            mutableStateOf(tracker.dailyTarget?.let { formatTrackerNumber(it) } ?: "")
        }
        AlertDialog(
            onDismissRequest = { editTargetTracker = null },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Daily Target · ${tracker.name}", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = targetDraft,
                    onValueChange = { targetDraft = it },
                    label = { Text("Target (${tracker.unit.ifBlank { "units" }})") },
                    placeholder = { Text("Leave blank for no target") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = targetDraft.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                        if (targetDraft.isBlank() || (parsed != null && parsed >= tracker.minScale && parsed <= tracker.maxScale)) {
                            haptics.saveSuccess()
                            onUpdateTarget(tracker, parsed)
                            editTargetTracker = null
                        }
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editTargetTracker = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showCreateCustom) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("") }
        var targetStr by remember { mutableStateOf("10") }
        var maxStr by remember { mutableStateOf("20") }

        AlertDialog(
            onDismissRequest = { showCreateCustom = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("New Custom Tracker", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tracker Name") }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g., km, pages)") }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Daily Target") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = maxStr, onValueChange = { maxStr = it }, label = { Text("Max Scale") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            haptics.saveSuccess()
                            onSaveCustomTracker(
                                PersonalTrackerEntity(
                                    key = "custom_${System.currentTimeMillis()}",
                                    name = name.trim(),
                                    unit = unit.trim().ifBlank { "units" },
                                    dailyTarget = targetStr.toDoubleOrNull(),
                                    minScale = 0.0,
                                    maxScale = (maxStr.toDoubleOrNull() ?: 20.0).coerceAtLeast(1.0),
                                    step = 1.0,
                                    isBuiltIn = false,
                                    isEnabled = true,
                                    sortOrder = trackers.size
                                )
                            )
                            showCreateCustom = false
                        }
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun TrackerPeriodChart(
    tracker: PersonalTrackerEntity,
    logsByDate: Map<String, TrackerLogEntity>,
    anchorDate: LocalDate,
    period: TrackerChartPeriod
) {
    val colors = ExecutingTheme.colors
    val isMood = tracker.key == "mood"

    val buckets: List<Pair<String, Double?>> = remember(tracker.id, logsByDate, anchorDate, period) {
        when (period) {
            TrackerChartPeriod.DAILY -> {
                (6 downTo 0).map { offset ->
                    val d = anchorDate.minusDays(offset.toLong())
                    val lbl = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    lbl to logsByDate[d.toString()]?.value
                }
            }
            TrackerChartPeriod.WEEKLY -> {
                (7 downTo 0).map { w ->
                    val end = anchorDate.minusWeeks(w.toLong())
                    val start = end.minusDays(6)
                    val vals = (0..6).mapNotNull { logsByDate[start.plusDays(it.toLong()).toString()]?.value }
                    "W${8 - w}" to vals.takeIf { it.isNotEmpty() }?.average()
                }
            }
            TrackerChartPeriod.MONTHLY -> {
                val ym = YearMonth.from(anchorDate)
                (1..ym.lengthOfMonth()).map { day ->
                    val d = ym.atDay(day)
                    day.toString() to logsByDate[d.toString()]?.value
                }
            }
            TrackerChartPeriod.YEARLY -> {
                val y = anchorDate.year
                (1..12).map { m ->
                    val ym = YearMonth.of(y, m)
                    val vals = (1..ym.lengthOfMonth()).mapNotNull { logsByDate[ym.atDay(it).toString()]?.value }
                    ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()) to vals.takeIf { it.isNotEmpty() }?.average()
                }
            }
        }
    }

    val recordedValues = buckets.mapNotNull { it.second }
    val avg = recordedValues.takeIf { it.isNotEmpty() }?.average()
    val summary = if (avg == null) {
        "No entries in ${period.label.lowercase()} view"
    } else {
        "Avg ${formatTrackerNumber(avg)} ${tracker.unit} · ${recordedValues.size} recorded".trim()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${period.label.uppercase()} TREND", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            Text(summary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
        }

        if (recordedValues.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceRecessed),
                contentAlignment = Alignment.Center
            ) {
                Text("Log an entry to render chart", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            }
        } else {
            val range = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
            Canvas(modifier = Modifier.fillMaxWidth().height(52.dp)) {
                val count = buckets.size.coerceAtLeast(1)
                val gap = if (count > 16) 2.dp.toPx() else 6.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())

                // Dashed target line when dailyTarget is configured
                tracker.dailyTarget?.let { target ->
                    val tFrac = ((target - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                    val y = size.height * (1f - tFrac)
                    drawLine(
                        color = colors.accent.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                buckets.forEachIndexed { idx, (_, v) ->
                    val x = idx * (barW + gap)
                    if (v == null) {
                        // Subtle baseline dot/tick for unrecorded days (never drawn as 0 value!)
                        drawRoundRect(
                            color = colors.surfaceMuted.copy(alpha = 0.65f),
                            topLeft = Offset(x, size.height - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    } else if (isMood) {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                        val cy = size.height * (1f - norm).coerceIn(0.12f, 0.88f)
                        drawCircle(
                            color = colors.accent,
                            radius = (barW * 0.24f).coerceIn(3.5.dp.toPx(), 6.dp.toPx()),
                            center = Offset(x + barW * 0.5f, cy)
                        )
                    } else {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0.10f, 1f)
                        val h = size.height * norm
                        val metTarget = tracker.dailyTarget?.let { v >= it } ?: true
                        drawRoundRect(
                            color = if (metTarget) colors.accent else colors.accent.copy(alpha = 0.6f),
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            if (buckets.size <= 12) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    buckets.forEach { (lbl, _) ->
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }
        }
    }
}

private fun formatTrackerNumber(v: Double): String {
    return "%.2f".format(v).trimEnd('0').trimEnd('.')
}

@Composable
private fun StepCircleButton(label: String, onClick: () -> Unit) {
    val colors = ExecutingTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(ExecutingBorders.hairline, colors.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
    }
}

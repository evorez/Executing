package `in`.evorez.executing.ui.screens.trackers

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.QuickLogEngine
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingInteractiveProgressSlider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.QuickLogEditionStyle
import `in`.evorez.executing.ui.components.pressScale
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
    onDeleteCustomTracker: (Long) -> Unit,
    initialTrackerKey: String? = null,
    onConsumeInitialTrackerKey: () -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val today = rememberCurrentLocalDate()
    var selectedDateIso by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    var chartPeriod by rememberSaveable { mutableStateOf(TrackerChartPeriod.DAILY) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var directInputTracker by remember { mutableStateOf<PersonalTrackerEntity?>(null) }
    var editTargetTracker by remember { mutableStateOf<PersonalTrackerEntity?>(null) }

    val logsByTracker = remember(trackerLogs) { trackerLogs.groupBy { it.trackerId } }
    val listState = rememberLazyListState()

    LaunchedEffect(initialTrackerKey, trackers) {
        val targetKey = initialTrackerKey?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val idx = trackers.indexOfFirst { it.key.equals(targetKey, ignoreCase = true) }
        if (idx >= 0) {
            // +1 accounts for the "tracker_controls_header" item
            listState.animateScrollToItem(idx + 1)
        }
        onConsumeInitialTrackerKey()
    }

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
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.a11y_add_custom_tracker), tint = colors.accent)
                }
            }
        )

        LazyColumn(
            state = listState,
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
                                selectedDateIso = selectedDate.minusDays(1).toString()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.a11y_previous_day), tint = colors.textPrimary)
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
                                        selectedDateIso = today.toString()
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Outlined.Today, contentDescription = stringResource(R.string.a11y_today), tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (selectedDate.isBefore(today)) {
                                        haptics.calendarSelect()
                                        selectedDateIso = selectedDate.plusDays(1).toString()
                                    }
                                },
                                enabled = selectedDate.isBefore(today),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.a11y_next_day),
                                    tint = if (selectedDate.isBefore(today)) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }

                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TrackerChartPeriod.entries, key = { it.name }) { period ->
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
                                    isMood -> "Emoji mood scale"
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
                                        contentDescription = stringResource(R.string.a11y_edit_target),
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
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_tracker), tint = colors.danger)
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
                            val moods = MoodEmojis.entries
                            val loggedInt = dateEntry?.value?.toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (loggedInt == null) {
                                        "Not recorded"
                                    } else {
                                        "${MoodEmojis.emojiFor(loggedInt)} ${MoodEmojis.labelFor(loggedInt)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (loggedInt == null) colors.textTertiary else colors.accent
                                )
                                if (dateEntry != null) {
                                    Text(stringResource(R.string.a11y_clear),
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
                                    val moodLabel = MoodEmojis.labelFor(level)
                                    val trackerPolicy = ExecutingTheme.motionPolicy
                                    val moodBg by animateColorAsState(
                                        targetValue = if (selected) colors.accentSoft else colors.surfaceRecessed,
                                        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec(trackerPolicy),
                                        label = "moodBg"
                                    )
                                    val moodBorder by animateColorAsState(
                                        targetValue = if (selected) colors.accent else colors.borderSubtle,
                                        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.microSpec(trackerPolicy),
                                        label = "moodBorder"
                                    )
                                    val moodScale by animateFloatAsState(
                                        targetValue = if (selected && !trackerPolicy.isOff) 1.07f else 1f,
                                        animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.pressSpring(trackerPolicy),
                                        label = "moodScale"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .graphicsLayer {
                                                scaleX = moodScale
                                                scaleY = moodScale
                                            }
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(moodBg)
                                            .border(
                                                width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                                color = moodBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .semantics {
                                                contentDescription = moodLabel
                                            }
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
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    if (shownValue == null) {
                                        Text(
                                            text = "0 ${tracker.unit}".trim(),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textTertiary
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            `in`.evorez.executing.ui.components.ExecutingAnimatedCounter(
                                                valueText = formatTrackerNumber(shownValue),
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
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptics.buttonPress()
                                            directInputTracker = tracker
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Enter ${tracker.name} value",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (dateEntry != null) {
                                        IconButton(
                                            onClick = {
                                                haptics.destructiveAction()
                                                onDeleteLog(tracker.id, selectedDateIso)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_clear_log), tint = colors.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    StepCircleButton("–", contentDesc = "Decrease ${tracker.name}") {
                                        haptics.buttonPress()
                                        val delta = if (tracker.key == "water") {
                                            LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, appSettings.waterCupSizeMl)
                                        } else tracker.step
                                        if (phase4Actions != null) {
                                            phase4Actions.incrementTrackerQuickly(tracker.id, selectedDateIso, -delta)
                                        } else {
                                            val base = persistedVal ?: tracker.minScale
                                            val next = LinkedTrackerEngine.roundClean(base - delta).coerceIn(tracker.minScale, tracker.maxScale)
                                            onLogValue(tracker.id, selectedDateIso, next)
                                        }
                                    }
                                    StepCircleButton("+", contentDesc = "Increase ${tracker.name}") {
                                        haptics.buttonPress()
                                        val delta = if (tracker.key == "water") {
                                            LinkedTrackerEngine.waterCupDeltaInTrackerUnit(tracker, appSettings.waterCupSizeMl)
                                        } else tracker.step
                                        if (phase4Actions != null) {
                                            phase4Actions.incrementTrackerQuickly(tracker.id, selectedDateIso, delta)
                                        } else {
                                            val base = persistedVal ?: tracker.minScale
                                            val next = LinkedTrackerEngine.roundClean(base + delta).coerceIn(tracker.minScale, tracker.maxScale)
                                            onLogValue(tracker.id, selectedDateIso, next)
                                        }
                                    }
                                }
                            }

                            val targetVal = tracker.dailyTarget?.takeIf { it > 0.0 }
                            if (targetVal != null) {
                                val quickKind = QuickLogEngine.resolveTrackerQuickLogKind(tracker)
                                val sliderStyle = QuickLogEditionStyle.resolve(
                                    ExecutingTheme.resolved.edition,
                                    colors,
                                    ExecutingTheme.resolved
                                )
                                val sliderMax = QuickLogEngine.computeSliderMax(
                                    target = targetVal,
                                    currentValue = sliderDraft.toDouble(),
                                    scaleMax = tracker.maxScale
                                ).coerceAtMost(tracker.maxScale)

                                ExecutingInteractiveProgressSlider(
                                    value = sliderDraft.toDouble(),
                                    maxRange = sliderMax,
                                    targetValue = targetVal,
                                    kind = quickKind,
                                    unitLabel = tracker.unit,
                                    style = sliderStyle,
                                    valueFormatter = { v ->
                                        QuickLogEngine.formatValueOnly(v, tracker.unit, quickKind)
                                    },
                                    onValueChange = { next ->
                                        isSliding = true
                                        sliderDraft = next.toFloat().coerceIn(tracker.minScale.toFloat(), sliderMax.toFloat())
                                    },
                                    trackerStep = tracker.step.takeIf { it > 0.0 },
                                    accessibilityLabel = tracker.name
                                )

                                if (isSliding) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                isSliding = false
                                                sliderDraft = (persistedVal ?: tracker.minScale)
                                                    .toFloat()
                                                    .coerceIn(tracker.minScale.toFloat(), tracker.maxScale.toFloat())
                                            }
                                        ) {
                                            Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                                        }
                                        Button(
                                            onClick = {
                                                isSliding = false
                                                haptics.saveSuccess()
                                                onLogValue(tracker.id, selectedDateIso, sliderDraft.toDouble())
                                            },
                                            shape = RoundedCornerShape(ExecutingRadii.pill),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.accent,
                                                contentColor = colors.onAccent
                                            )
                                        ) {
                                            Text(stringResource(R.string.ui_save))
                                        }
                                    }
                                }

                                val targetFrac = ((shownValue ?: 0.0) / targetVal).toFloat().coerceIn(0f, 1f)
                                val animLevel by animateFloatAsState(
                                    targetValue = targetFrac,
                                    animationSpec = `in`.evorez.executing.ui.theme.ExecutingMotionTokens.contentSpec(ExecutingTheme.motionPolicy),
                                    label = "trackerWaterLevel"
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.surfaceRecessed)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animLevel)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (animLevel >= 1f) colors.success else colors.accent)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        TrackerPeriodChart(
                            tracker = tracker,
                            logsByDate = logByDate,
                            anchorDate = selectedDate,
                            period = chartPeriod,
                            onRequestLog = {
                                haptics.buttonPress()
                                if (!isMood) {
                                    directInputTracker = tracker
                                }
                            }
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
                ) { Text(stringResource(R.string.ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { directInputTracker = null }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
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
                    placeholder = { Text(stringResource(R.string.ui_leave_blank_for_no_target)) },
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
                ) { Text(stringResource(R.string.ui_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editTargetTracker = null }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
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
            title = { Text(stringResource(R.string.ui_new_custom_tracker), color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.ui_tracker_name)) }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text(stringResource(R.string.ui_unit_e_g_km_pages)) }, singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text(stringResource(R.string.ui_daily_target)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = maxStr, onValueChange = { maxStr = it }, label = { Text(stringResource(R.string.ui_max_scale)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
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
                ) { Text(stringResource(R.string.a11y_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustom = false }) { Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary) }
            }
        )
    }
}

private data class TrackerChartPoint(
    val shortLabel: String,
    val detailLabel: String,
    val value: Double?
)

@Composable
private fun TrackerPeriodChart(
    tracker: PersonalTrackerEntity,
    logsByDate: Map<String, TrackerLogEntity>,
    anchorDate: LocalDate,
    period: TrackerChartPeriod,
    onRequestLog: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val isMood = tracker.key == "mood"

    val buckets: List<TrackerChartPoint> = remember(tracker.id, logsByDate, anchorDate, period) {
        when (period) {
            TrackerChartPeriod.DAILY -> {
                (6 downTo 0).map { offset ->
                    val d = anchorDate.minusDays(offset.toLong())
                    val lbl = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    val full = d.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                    TrackerChartPoint(lbl, full, logsByDate[d.toString()]?.value)
                }
            }
            TrackerChartPeriod.WEEKLY -> {
                (7 downTo 0).map { w ->
                    val end = anchorDate.minusWeeks(w.toLong())
                    val start = end.minusDays(6)
                    val vals = (0..6).mapNotNull { logsByDate[start.plusDays(it.toLong()).toString()]?.value }
                    val fmt = DateTimeFormatter.ofPattern("d MMM")
                    TrackerChartPoint(
                        shortLabel = "W${8 - w}",
                        detailLabel = "${start.format(fmt)} – ${end.format(fmt)}",
                        value = vals.takeIf { it.isNotEmpty() }?.average()
                    )
                }
            }
            TrackerChartPeriod.MONTHLY -> {
                val ym = YearMonth.from(anchorDate)
                (1..ym.lengthOfMonth()).map { day ->
                    val d = ym.atDay(day)
                    TrackerChartPoint(
                        shortLabel = day.toString(),
                        detailLabel = d.format(DateTimeFormatter.ofPattern("d MMM yyyy")),
                        value = logsByDate[d.toString()]?.value
                    )
                }
            }
            TrackerChartPeriod.YEARLY -> {
                val y = anchorDate.year
                (1..12).map { m ->
                    val ym = YearMonth.of(y, m)
                    val vals = (1..ym.lengthOfMonth()).mapNotNull { logsByDate[ym.atDay(it).toString()]?.value }
                    TrackerChartPoint(
                        shortLabel = ym.month.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        detailLabel = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        value = vals.takeIf { it.isNotEmpty() }?.average()
                    )
                }
            }
        }
    }

    var inspectedIdx by remember(tracker.id, anchorDate, period) { mutableStateOf<Int?>(null) }

    val recordedValues = buckets.mapNotNull { it.value }
    val avg = recordedValues.takeIf { it.isNotEmpty() }?.average()
    val summary = if (avg == null) {
        null
    } else if (isMood) {
        "Avg ${MoodEmojis.emojiFor(avg.roundToInt())} · ${recordedValues.size}/${buckets.size} recorded"
    } else {
        val unitLabel = if (tracker.unit.isNotBlank()) " ${tracker.unit}" else ""
        "Avg ${formatTrackerNumber(avg)}$unitLabel · ${recordedValues.size}/${buckets.size} recorded"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${period.label.uppercase()} TREND", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
            }
        }

        if (recordedValues.isEmpty()) {
            Text(
                text = "No entries in ${period.label.lowercase()} view",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceRecessed)
                    .clickable(onClick = onRequestLog)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        } else {
            val range = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val targetText = when {
                    isMood -> "Mood emojis"
                    tracker.dailyTarget != null -> "Target ${formatTrackerNumber(tracker.dailyTarget!!)} ${tracker.unit}".trim()
                    else -> "Scale ${formatTrackerNumber(tracker.minScale)}–${formatTrackerNumber(tracker.maxScale)}"
                }
                Text(targetText, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                Text(stringResource(R.string.ui_tap_bar_dot_to_inspect), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .pointerInput(buckets) {
                        detectTapGestures { offset ->
                            val count = buckets.size.coerceAtLeast(1)
                            val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                            haptics.calendarSelect()
                            inspectedIdx = if (inspectedIdx == idx) null else idx
                        }
                    }
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val gap = if (count > 16) 2.5.dp.toPx() else 6.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())

                // Dashed target line when dailyTarget is configured
                tracker.dailyTarget?.let { target ->
                    val tFrac = ((target - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                    val y = size.height * (1f - tFrac)
                    drawLine(
                        color = colors.accent.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                // For mood/discrete trackers, connect ONLY adjacent recorded entries (never interpolate missing days)
                if (isMood) {
                    var prevCenter: Offset? = null
                    var prevIdx = -2
                    buckets.forEachIndexed { idx, pt ->
                        val v = pt.value
                        if (v == null) {
                            prevCenter = null
                        } else {
                            val x = idx * (barW + gap) + barW * 0.5f
                            val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                            val cy = size.height * (1f - norm).coerceIn(0.14f, 0.86f)
                            val curCenter = Offset(x, cy)
                            if (prevCenter != null && prevIdx == idx - 1) {
                                drawLine(
                                    color = colors.accent.copy(alpha = 0.45f),
                                    start = prevCenter!!,
                                    end = curCenter,
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                            prevCenter = curCenter
                            prevIdx = idx
                        }
                    }
                }

                buckets.forEachIndexed { idx, pt ->
                    val v = pt.value
                    val x = idx * (barW + gap)
                    val selected = inspectedIdx == idx
                    if (v == null) {
                        // Subtle baseline tick for unrecorded days (never drawn as 0 value!)
                        drawRoundRect(
                            color = if (selected) colors.textSecondary else colors.surfaceMuted.copy(alpha = 0.65f),
                            topLeft = Offset(x, size.height - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    } else if (isMood) {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0f, 1f)
                        val cy = size.height * (1f - norm).coerceIn(0.14f, 0.86f)
                        val radius = (barW * 0.24f).coerceIn(4.dp.toPx(), 6.5.dp.toPx())
                        drawCircle(
                            color = if (selected) colors.textPrimary else colors.accent,
                            radius = if (selected) radius * 1.25f else radius,
                            center = Offset(x + barW * 0.5f, cy)
                        )
                    } else {
                        val norm = ((v - tracker.minScale) / range).toFloat().coerceIn(0.10f, 1f)
                        val h = size.height * norm
                        val metTarget = tracker.dailyTarget?.let { v >= it } ?: true
                        drawRoundRect(
                            color = when {
                                selected -> colors.textPrimary
                                metTarget -> colors.accent
                                else -> colors.accent.copy(alpha = 0.6f)
                            },
                            topLeft = Offset(x, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            if (buckets.size <= 12) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    buckets.forEachIndexed { idx, pt ->
                        Text(
                            text = pt.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inspectedIdx == idx) colors.accent else colors.textTertiary
                        )
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("1", "8", "15", "22", "${buckets.size}").forEach { lbl ->
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }

            inspectedIdx?.let { idx ->
                buckets.getOrNull(idx)?.let { pt ->
                    val valLabel = pt.value?.let { v ->
                        if (isMood) {
                            MoodEmojis.emojiFor(v.roundToInt())
                        } else {
                            "${formatTrackerNumber(v)} ${tracker.unit}".trim()
                        }
                    } ?: "Not recorded"
                    Text(
                        text = "${pt.detailLabel} · $valLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.accent
                    )
                }
            }
        }
    }
}

private fun formatTrackerNumber(v: Double): String {
    return "%.2f".format(v).trimEnd('0').trimEnd('.')
}

@Composable
private fun StepCircleButton(
    label: String,
    contentDesc: String = label,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .pressScale(interactionSource, targetScale = 0.90f)
                .clip(CircleShape)
                .background(colors.surface)
                .border(ExecutingBorders.hairline, colors.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        }
    }
}

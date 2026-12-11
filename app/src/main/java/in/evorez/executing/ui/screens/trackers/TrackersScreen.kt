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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@Composable
fun TrackersScreen(
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    onBack: () -> Unit,
    onSetEnabled: (PersonalTrackerEntity, Boolean) -> Unit,
    onLogValue: (Long, String, Double) -> Unit,
    onSaveCustomTracker: (PersonalTrackerEntity) -> Unit,
    onDeleteCustomTracker: (Long) -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val logsByTracker = remember(trackerLogs) { trackerLogs.groupBy { it.trackerId } }

    var showCreateCustom by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Personal Trackers",
            subtitle = "Self-reported lifestyle logs",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCreateCustom = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Custom Tracker", tint = colors.accent)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Personal lifestyle logs for self-awareness only (not medical diagnostics).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary
                )
            }

            items(trackers, key = { it.id }) { tracker ->
                val tLogs = logsByTracker[tracker.id].orEmpty()
                val todayEntry = tLogs.firstOrNull { it.dateIso == todayIso }
                val todayValue = todayEntry?.value ?: tracker.minScale
                val logByDate = remember(tLogs) { tLogs.associateBy { it.dateIso } }
                val isMood = tracker.key == "mood"

                ExecutingCard(elevated = tracker.isEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tracker.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = if (isMood) "Tap an emoji to log today's mood"
                                else tracker.dailyTarget?.let { "Target $it ${tracker.unit}" } ?: tracker.unit,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        if (!tracker.isBuiltIn) {
                            IconButton(onClick = { onDeleteCustomTracker(tracker.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete tracker", tint = colors.danger)
                            }
                        }
                        Switch(
                            checked = tracker.isEnabled,
                            onCheckedChange = { onSetEnabled(tracker, it) }
                        )
                    }

                    if (tracker.isEnabled) {
                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                        if (isMood) {
                            // 5 Tactile Mood Emoji Cards instead of slider
                            val moods = listOf(5 to "😄", 4 to "🙂", 3 to "😐", 2 to "🙁", 1 to "😞")
                            val loggedInt = todayEntry?.value?.toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                moods.forEach { (level, emoji) ->
                                    val selected = loggedInt == level
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.accentSoft else colors.surfaceRecessed)
                                            .border(
                                                width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                                color = if (selected) colors.accent else colors.borderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onLogValue(tracker.id, todayIso, level.toDouble()) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "%.2f".format(todayValue).trimEnd('0').trimEnd('.'),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = tracker.unit,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StepCircleButton("–") {
                                        onLogValue(tracker.id, todayIso, (todayValue - tracker.step).coerceAtLeast(tracker.minScale))
                                    }
                                    StepCircleButton("+") {
                                        onLogValue(tracker.id, todayIso, (todayValue + tracker.step).coerceAtMost(tracker.maxScale))
                                    }
                                }
                            }

                            Slider(
                                value = todayValue.toFloat().coerceIn(tracker.minScale.toFloat(), tracker.maxScale.toFloat()),
                                onValueChange = { raw ->
                                    val stepped = (Math.round(raw / tracker.step) * tracker.step)
                                        .coerceIn(tracker.minScale, tracker.maxScale)
                                    onLogValue(tracker.id, todayIso, stepped)
                                },
                                valueRange = tracker.minScale.toFloat()..tracker.maxScale.toFloat()
                            )
                        }

                        // 7-day trend bars
                        val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
                        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                            val gap = 6.dp.toPx()
                            val barW = (size.width - gap * 6) / 7f
                            val range = (tracker.maxScale - tracker.minScale).coerceAtLeast(1.0)
                            days.forEachIndexed { idx, d ->
                                val v = logByDate[d.toString()]?.value
                                val frac = if (v == null) 0.1f else ((v - tracker.minScale) / range).toFloat().coerceIn(0.14f, 1f)
                                val h = size.height * frac
                                drawRoundRect(
                                    color = if (v == null) colors.surfaceMuted else colors.accent,
                                    topLeft = Offset(idx * (barW + gap), size.height - h),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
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
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Daily Target") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                    OutlinedTextField(value = maxStr, onValueChange = { maxStr = it }, label = { Text("Max Scale") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(ExecutingRadii.sm), colors = executingTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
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

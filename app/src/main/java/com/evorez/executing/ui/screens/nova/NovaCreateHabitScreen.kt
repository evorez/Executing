package com.evorez.executing.ui.screens.nova

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import java.time.DayOfWeek
import java.time.LocalDate

private enum class NovaScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.SELECTED_WEEKDAYS),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private val NovaIconChoices = listOf("fitness", "reading", "water", "code", "sleep", "mind", "journal", "bolt")
private val NovaSwatches = listOf(
    "coral" to Color(0xFFEF4444),
    "blue" to Color(0xFF2563EB),
    "cyan" to Color(0xFF0EA5E9),
    "violet" to Color(0xFF7C3AED),
    "emerald" to Color(0xFF16A34A),
    "amber" to Color(0xFFF97316)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NovaCreateHabitScreen(
    initial: HabitEntity? = null,
    goals: List<GoalWithMilestones> = emptyList(),
    defaultDateIso: String = LocalDate.now().toString(),
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalNovaColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current

    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var iconKey by remember(initial) { mutableStateOf(initial?.iconKey?.ifBlank { "fitness" } ?: "fitness") }
    var colorKey by remember(initial) { mutableStateOf(initial?.colorKey?.ifBlank { "violet" } ?: "violet") }
    var category by remember(initial) { mutableStateOf(initial?.category?.ifBlank { "Morning" } ?: "Morning") }
    var habitType by remember(initial) { mutableStateOf(initial?.type ?: HabitType.DURATION) }
    var targetValue by remember(initial) {
        mutableIntStateOf(
            when (initial?.type) {
                HabitType.DURATION -> initial.durationMinutes.coerceIn(5, 240)
                HabitType.NUMERICAL -> initial.targetValue.toInt().coerceIn(1, 200)
                else -> 30
            }
        )
    }
    var unit by remember(initial) { mutableStateOf(initial?.unit?.ifBlank { "min" } ?: "min") }
    var scheduleChoice by remember(initial) {
        mutableStateOf(
            when (initial?.scheduleType) {
                ScheduleType.HOURLY -> NovaScheduleChoice.HOURLY
                ScheduleType.ONCE -> NovaScheduleChoice.TODAY
                ScheduleType.SELECTED_WEEKDAYS, ScheduleType.WEEKLY_FREQUENCY -> NovaScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> NovaScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> NovaScheduleChoice.YEARLY
                else -> NovaScheduleChoice.DAILY
            }
        )
    }
    var selectedDaysMask by remember(initial) {
        mutableIntStateOf(
            initial?.scheduleDaysMask?.takeIf { it != 0 }
                ?: HabitScheduleEngine.maskFromDays(
                    setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                )
        )
    }
    var hourlyInterval by remember(initial) { mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12)) }
    var reminderEnabled by remember(initial) { mutableStateOf(initial?.reminderEnabled ?: true) }
    var reminderMinutes by remember(initial) { mutableIntStateOf(initial?.reminderTimeMinutes ?: (8 * 60)) }
    var linkedGoalId by remember(initial) { mutableStateOf(initial?.linkedGoalId) }

    val vis = novaHabitVisual(iconKey, colorKey)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable {
                            haptics.buttonPress()
                            onBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(
                        text = if (initial != null) "Edit Habit" else "Create Habit",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text("Fuel your daily momentum.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
                }
            }
        }

        // Preview Bento Card with left color accent stripe
        item {
            NovaGlassCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(4.dp, 40.dp).clip(RoundedCornerShape(999.dp)).background(vis.tint))
                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(vis.tileBg), contentAlignment = Alignment.Center) {
                        Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name.trim().ifEmpty { "Workout" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (habitType == HabitType.DURATION) "$targetValue min • $category" else "${scheduleChoice.label} • $category",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = palette.emeraldSoft) {
                        Text(scheduleChoice.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.emerald, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
        }

        // Name & Notes
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Habit Title", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.glassSoft).padding(horizontal = 14.dp, vertical = 12.dp)) {
                        if (name.isEmpty()) Text("Workout, Read, Drink Water...", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(palette.purple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text("Notes", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.glassSoft).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        if (notes.isEmpty()) Text("Optional reminder or intention...", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        BasicTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.inkPrimary),
                            cursorBrush = SolidColor(palette.purple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Icon, Color & Category
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Style & Color Accent", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NovaIconChoices.forEach { key ->
                            val iv = novaHabitVisual(key, colorKey)
                            val sel = iconKey == key
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.violetSoft else palette.glassSoft)
                                    .border(if (sel) 1.5.dp else 1.dp, if (sel) palette.purple else palette.glassBorder, RoundedCornerShape(12.dp))
                                    .clickable { iconKey = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(iv.icon, contentDescription = key, tint = iv.tint, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NovaSwatches.forEach { (key, col) ->
                            val sel = colorKey == key
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(if (sel) 2.5.dp else 0.dp, Color.White, CircleShape)
                                    .clickable { colorKey = key },
                                contentAlignment = Alignment.Center
                            ) {
                                if (sel) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Morning", "Daily", "Fitness", "Learning", "Health", "Focus").forEach { cat ->
                            val sel = category == cat
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purple else palette.glassSoft,
                                modifier = Modifier.clickable { category = cat }
                            ) {
                                Text(cat, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else palette.inkSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }
        }

        // Schedule + Target + Reminder
        item {
            NovaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = palette.purple, modifier = Modifier.size(16.dp))
                        Text("Schedule & Target", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        NovaScheduleChoice.entries.forEach { choice ->
                            val sel = scheduleChoice == choice
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purple else palette.glassSoft,
                                modifier = Modifier.clickable { scheduleChoice = choice }
                            ) {
                                Text(choice.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else palette.inkSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                    AnimatedVisibility(visible = scheduleChoice == NovaScheduleChoice.WEEKLY) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            DayOfWeek.entries.forEach { day ->
                                val bit = HabitScheduleEngine.dayBit(day)
                                val active = (selectedDaysMask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) palette.purple else palette.glassSoft)
                                        .clickable {
                                            val next = selectedDaysMask xor bit
                                            if (next != 0) selectedDaysMask = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(day.name.take(1), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) Color.White else palette.inkSecondary)
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = scheduleChoice == NovaScheduleChoice.HOURLY) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Interval", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Less", tint = palette.inkPrimary, modifier = Modifier.size(20.dp).clickable { if (hourlyInterval > 1) hourlyInterval-- })
                                Text("Every $hourlyInterval hr", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Icon(Icons.Outlined.Add, contentDescription = "More", tint = palette.inkPrimary, modifier = Modifier.size(20.dp).clickable { if (hourlyInterval < 12) hourlyInterval++ })
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(
                            HabitType.DURATION to "Duration",
                            HabitType.NUMERICAL to "Count",
                            HabitType.BOOLEAN to "Check",
                            HabitType.AVOIDANCE to "Avoid"
                        ).forEach { (type, lbl) ->
                            val sel = habitType == type
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.emerald else palette.glassSoft,
                                modifier = Modifier.clickable {
                                    habitType = type
                                    if (type == HabitType.DURATION) unit = "min"
                                    else if (type == HabitType.NUMERICAL && unit == "min") unit = "units"
                                }
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (sel) Color.White else palette.inkSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }

                    AnimatedVisibility(visible = habitType == HabitType.DURATION || habitType == HabitType.NUMERICAL) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (habitType == HabitType.DURATION) "Session length" else "Daily target", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.glassSoft).clickable {
                                    val step = if (habitType == HabitType.DURATION) 5 else 1
                                    targetValue = (targetValue - step).coerceAtLeast(if (habitType == HabitType.DURATION) 5 else 1)
                                }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Remove, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(16.dp)) }
                                Text(if (habitType == HabitType.DURATION) "$targetValue min" else "$targetValue $unit", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.glassSoft).clickable {
                                    val step = if (habitType == HabitType.DURATION) 5 else 1
                                    targetValue = (targetValue + step).coerceAtMost(240)
                                }, contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(16.dp)) }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.orange, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Reminder", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.purple,
                                    modifier = Modifier.clickable(enabled = reminderEnabled) {
                                        TimePickerDialog(context, { _, h, m -> reminderMinutes = h * 60 + m }, reminderMinutes / 60, reminderMinutes % 60, false).show()
                                    }
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.purple)
                        )
                    }

                    if (goals.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            goals.take(4).forEach { g ->
                                val sel = linkedGoalId == g.goal.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.purple else palette.glassSoft,
                                    modifier = Modifier.clickable { linkedGoalId = if (sel) null else g.goal.id }
                                ) {
                                    Text(g.goal.title, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White else palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = palette.purple.copy(alpha = 0.40f))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF7B61FF), Color(0xFF5433FF))))
                    .clickable {
                        haptics.saveSuccess()
                        val entity = HabitEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim().ifEmpty { "Workout" },
                            description = notes.trim(),
                            category = category,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            type = habitType,
                            targetValue = if (habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION) targetValue.toDouble() else 1.0,
                            unit = when (habitType) {
                                HabitType.DURATION -> "min"
                                HabitType.NUMERICAL -> unit
                                else -> ""
                            },
                            scheduleType = scheduleChoice.type,
                            scheduleDaysMask = if (scheduleChoice == NovaScheduleChoice.WEEKLY) selectedDaysMask else (initial?.scheduleDaysMask ?: 0b1111111),
                            frequencyTarget = if (scheduleChoice == NovaScheduleChoice.WEEKLY) 5 else 1,
                            intervalDays = if (scheduleChoice == NovaScheduleChoice.HOURLY) hourlyInterval else (initial?.intervalDays ?: 2),
                            startDateIso = initial?.startDateIso ?: defaultDateIso,
                            startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            durationMinutes = if (habitType == HabitType.DURATION) targetValue else 30,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = if (reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE,
                            notes = notes.trim(),
                            linkedGoalId = linkedGoalId,
                            sortOrder = initial?.sortOrder ?: 0,
                            isArchived = initial?.isArchived ?: false,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        onSave(entity)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(if (initial != null) "Save Habit" else "Create Habit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
    }
}

package com.evorez.executing.ui.screens.halo

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.ui.unit.sp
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

private enum class HaloScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.SELECTED_WEEKDAYS),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private val HaloIconChoices = listOf(
    "fitness", "reading", "water", "code", "sleep", "mindfulness", "journal", "bolt"
)

private val HaloColorSwatches = listOf(
    "violet" to Color(0xFF6B4EFF),
    "blue" to Color(0xFF2563EB),
    "rose" to Color(0xFFEC4899),
    "cyan" to Color(0xFF0EA5E9),
    "emerald" to Color(0xFF10B981),
    "amber" to Color(0xFFF59E0B)
)

private val HaloCategories = listOf(
    "Fitness", "Learning", "Health", "Skill", "Wellness", "Productivity", "Sleep"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HaloCreateHabitScreen(
    initial: HabitEntity? = null,
    goals: List<GoalWithMilestones> = emptyList(),
    defaultDateIso: String = LocalDate.now().toString(),
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalHaloColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current

    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var iconKey by remember(initial) { mutableStateOf(initial?.iconKey?.ifBlank { "fitness" } ?: "fitness") }
    var colorKey by remember(initial) { mutableStateOf(initial?.colorKey?.ifBlank { "violet" } ?: "violet") }
    var category by remember(initial) { mutableStateOf(initial?.category?.ifBlank { "Fitness" } ?: "Fitness") }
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
    var unit by remember(initial) {
        mutableStateOf(
            initial?.unit?.ifBlank {
                if (habitType == HabitType.DURATION) "min" else "times"
            } ?: "min"
        )
    }
    var scheduleChoice by remember(initial) {
        mutableStateOf(
            when (initial?.scheduleType) {
                ScheduleType.HOURLY -> HaloScheduleChoice.HOURLY
                ScheduleType.ONCE -> HaloScheduleChoice.TODAY
                ScheduleType.SELECTED_WEEKDAYS, ScheduleType.WEEKLY_FREQUENCY -> HaloScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> HaloScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> HaloScheduleChoice.YEARLY
                else -> HaloScheduleChoice.DAILY
            }
        )
    }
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
    var reminderEnabled by remember(initial) { mutableStateOf(initial?.reminderEnabled ?: true) }
    var reminderMinutes by remember(initial) { mutableIntStateOf(initial?.reminderTimeMinutes ?: (9 * 60)) }
    var linkedGoalId by remember(initial) { mutableStateOf(initial?.linkedGoalId) }

    val visual = haloHabitVisual(iconKey, colorKey)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HaloCircleActionButton(
                    icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = {
                        haptics.buttonPress()
                        onBack()
                    }
                )
                Column {
                    Text(
                        text = if (initial != null) "Edit Habit" else "New Habit",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Small actions. Big results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
            }
        }

        // Live Preview Card
        item {
            HaloCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visual.tileBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name.trim().ifEmpty { "Morning Workout" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = when (habitType) {
                            HabitType.DURATION -> "$targetValue min • $category"
                            HabitType.NUMERICAL -> "$targetValue $unit • $category"
                            HabitType.AVOIDANCE -> "Avoidance • $category"
                            HabitType.BOOLEAN -> "${scheduleChoice.label} • $category"
                        }
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.lavenderSoft
                    ) {
                        Text(
                            text = scheduleChoice.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.purple,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Name & Notes Card
        item {
            HaloCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Habit Name", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSoft)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (name.isEmpty()) {
                            Text("e.g. Workout, Read 20 pages, Drink Water", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(palette.purple),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text("Notes (optional)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (notes.isEmpty()) {
                            Text("Motivation or cue...", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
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

        // Icon, Color & Category Card
        item {
            HaloCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Icon & Color", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HaloIconChoices.forEach { key ->
                            val iv = haloHabitVisual(key, colorKey)
                            val sel = iconKey == key
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.lavenderSoft else palette.cardSoft)
                                    .border(
                                        if (sel) 1.5.dp else 1.dp,
                                        if (sel) palette.purple else palette.cardBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        haptics.buttonPress()
                                        iconKey = key
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(iv.icon, contentDescription = key, tint = iv.tint, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HaloColorSwatches.forEach { (key, col) ->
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
                                if (sel) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        HaloCategories.forEach { cat ->
                            val sel = category == cat
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purple else palette.cardSoft,
                                modifier = Modifier.clickable { category = cat }
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Schedule & Weekday Pills
        item {
            HaloCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = palette.purple, modifier = Modifier.size(16.dp))
                        Text("Schedule", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        HaloScheduleChoice.entries.forEach { choice ->
                            val sel = scheduleChoice == choice
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purple else palette.cardSoft,
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    scheduleChoice = choice
                                }
                            ) {
                                Text(
                                    text = choice.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = scheduleChoice == HaloScheduleChoice.WEEKLY) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val bit = HabitScheduleEngine.dayBit(day)
                                val active = (selectedDaysMask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) palette.purple else palette.cardSoft)
                                        .clickable {
                                            val next = selectedDaysMask xor bit
                                            if (next != 0) selectedDaysMask = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.name.take(1),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) Color.White else palette.inkSecondary
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = scheduleChoice == HaloScheduleChoice.HOURLY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Repeat every", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HaloCircleActionButton(Icons.Outlined.Remove, "Decrease") { if (hourlyInterval > 1) hourlyInterval-- }
                                Text("$hourlyInterval hr", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                HaloCircleActionButton(Icons.Outlined.Add, "Increase") { if (hourlyInterval < 12) hourlyInterval++ }
                            }
                        }
                    }
                }
            }
        }

        // Goal Type & Target Value + Reminder + Goal Link
        item {
            HaloCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Tracking Type", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(
                            HabitType.DURATION to "Duration",
                            HabitType.NUMERICAL to "Count",
                            HabitType.BOOLEAN to "Yes / No",
                            HabitType.AVOIDANCE to "Avoid"
                        ).forEach { (type, lbl) ->
                            val sel = habitType == type
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (sel) palette.purple else palette.cardSoft,
                                modifier = Modifier.clickable {
                                    habitType = type
                                    if (type == HabitType.DURATION) unit = "min"
                                    else if (type == HabitType.NUMERICAL && unit == "min") unit = "glasses"
                                }
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = habitType == HabitType.DURATION || habitType == HabitType.NUMERICAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (habitType == HabitType.DURATION) "Duration Target" else "Daily Target",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HaloCircleActionButton(Icons.Outlined.Remove, "Decrease") {
                                    val step = if (habitType == HabitType.DURATION) 5 else 1
                                    targetValue = (targetValue - step).coerceAtLeast(if (habitType == HabitType.DURATION) 5 else 1)
                                }
                                Text(
                                    text = if (habitType == HabitType.DURATION) "$targetValue min" else "$targetValue $unit",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                HaloCircleActionButton(Icons.Outlined.Add, "Increase") {
                                    val step = if (habitType == HabitType.DURATION) 5 else 1
                                    targetValue = (targetValue + step).coerceAtMost(240)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.purple, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Reminder", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(
                                    text = if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.purple,
                                    modifier = Modifier.clickable(enabled = reminderEnabled) {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> reminderMinutes = h * 60 + m },
                                            reminderMinutes / 60,
                                            reminderMinutes % 60,
                                            false
                                        ).show()
                                    }
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.purple
                            )
                        )
                    }

                    if (goals.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = palette.purple, modifier = Modifier.size(15.dp))
                            Text("Link Goal (optional)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkSecondary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            goals.take(4).forEach { g ->
                                val sel = linkedGoalId == g.goal.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.purple else palette.cardSoft,
                                    modifier = Modifier.clickable {
                                        linkedGoalId = if (sel) null else g.goal.id
                                    }
                                ) {
                                    Text(
                                        text = g.goal.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) Color.White else palette.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Primary CTA
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = palette.purple.copy(alpha = 0.35f),
                        spotColor = palette.purple.copy(alpha = 0.35f)
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(palette.blue, palette.purple)))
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
                            scheduleDaysMask = if (scheduleChoice == HaloScheduleChoice.WEEKLY) selectedDaysMask else (initial?.scheduleDaysMask ?: 0b1111111),
                            frequencyTarget = if (scheduleChoice == HaloScheduleChoice.WEEKLY) 5 else 1,
                            intervalDays = if (scheduleChoice == HaloScheduleChoice.HOURLY) hourlyInterval else (initial?.intervalDays ?: 2),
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
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Text(
                        text = if (initial != null) "Save Changes" else "Create Habit",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

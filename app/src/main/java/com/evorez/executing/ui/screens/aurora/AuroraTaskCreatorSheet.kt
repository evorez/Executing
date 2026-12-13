package com.evorez.executing.ui.screens.aurora

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class AuroraGoalKind(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

private enum class AuroraScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private data class AuroraCategoryPreset(
    val name: String,
    val iconKey: String
)

private val AuroraCategories = listOf(
    AuroraCategoryPreset("Wellness", "meditation"),
    AuroraCategoryPreset("Fitness", "training"),
    AuroraCategoryPreset("Work", "work"),
    AuroraCategoryPreset("Mindfulness", "mindfulness"),
    AuroraCategoryPreset("Health", "water"),
    AuroraCategoryPreset("Learning", "reading")
)

private data class AuroraSwatch(val key: String, val color: Color)

private val AuroraSwatches = listOf(
    AuroraSwatch("ACCENT", Color(0xFF6B3DF5)),
    AuroraSwatch("BLUE", Color(0xFF3B82F6)),
    AuroraSwatch("RED", Color(0xFFEF4444)),
    AuroraSwatch("GREEN", Color(0xFF10B981)),
    AuroraSwatch("PINK", Color(0xFFEC4899)),
    AuroraSwatch("AMBER", Color(0xFFF59E0B)),
    AuroraSwatch("PURPLE", Color(0xFF8B5CF6)),
    AuroraSwatch("SLATE", Color(0xFF64748B))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuroraTaskCreatorSheet(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    defaultScheduleType: ScheduleType = ScheduleType.DAILY,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalAuroraColors.current
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var selectedCategory by remember(initial) {
        mutableStateOf(
            AuroraCategories.firstOrNull { it.name.equals(initial?.category, ignoreCase = true) }
                ?: AuroraCategories.first()
        )
    }
    var selectedColorKey by remember(initial) {
        mutableStateOf(initial?.colorKey ?: AuroraSwatches.first().key)
    }
    var goalKind by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.DURATION -> AuroraGoalKind.DURATION
                HabitType.NUMERICAL -> AuroraGoalKind.COUNT
                else -> if (defaultScheduleType == ScheduleType.ONCE) AuroraGoalKind.NONE else AuroraGoalKind.COUNT
            }
        )
    }
    var targetValue by remember(initial) {
        mutableIntStateOf((initial?.targetValue?.toInt() ?: if (goalKind == AuroraGoalKind.DURATION) 20 else 1).coerceAtLeast(1))
    }
    var scheduleChoice by remember(initial, defaultScheduleType) {
        mutableStateOf(
            when (initial?.scheduleType ?: defaultScheduleType) {
                ScheduleType.HOURLY -> AuroraScheduleChoice.HOURLY
                ScheduleType.ONCE -> AuroraScheduleChoice.TODAY
                ScheduleType.DAILY -> AuroraScheduleChoice.DAILY
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> AuroraScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> AuroraScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> AuroraScheduleChoice.YEARLY
                else -> AuroraScheduleChoice.DAILY
            }
        )
    }
    var hourlyInterval by remember(initial) {
        mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12))
    }
    var selectedDateIso by remember(initial, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
    var reminderEnabled by remember(initial) {
        mutableStateOf(initial?.reminderEnabled ?: (initial?.reminderTimeMinutes != null))
    }
    var reminderMinutes by remember(initial) {
        mutableIntStateOf(initial?.reminderTimeMinutes ?: (8 * 60 + 30))
    }

    val parsedColor = remember(selectedColorKey) {
        AuroraSwatches.firstOrNull { it.key == selectedColorKey }?.color ?: palette.purplePrimary
    }

    val goalUnitLabel = when (goalKind) {
        AuroraGoalKind.COUNT -> if (targetValue == 1) "time" else "times"
        AuroraGoalKind.DURATION -> "min"
        AuroraGoalKind.NONE -> "check-in"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardBg,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) "Create Habit & Task" else "Edit Habit & Task",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.cardSoft)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Live PREVIEW card
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.inkMuted
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuroraCategoryTile(
                            iconKey = selectedCategory.iconKey,
                            category = selectedCategory.name,
                            size = 42.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title.trim().ifEmpty { "Habit or task name" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (title.isBlank()) palette.inkMuted else palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val scheduleSummary = when (scheduleChoice) {
                                AuroraScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                                AuroraScheduleChoice.TODAY -> runCatching {
                                    LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("MMM d"))
                                }.getOrDefault("Today")
                                else -> scheduleChoice.label
                            }
                            Text(
                                text = buildString {
                                    if (goalKind == AuroraGoalKind.NONE) {
                                        append("Check-in · $scheduleSummary")
                                    } else {
                                        append("0/$targetValue $goalUnitLabel · $scheduleSummary")
                                    }
                                    if (reminderEnabled) {
                                        append(" · ${formatTime12Hour(reminderMinutes)}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(2.dp, parsedColor, CircleShape)
                        )
                    }
                }
            }

            // Habit / Task Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Habit or Task Name",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.purplePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(
                                    text = "e.g., Drink water, Ship design review...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.inkMuted
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            // Schedule (Hourly, Today, Daily, Weekly, Monthly, Yearly)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuroraScheduleChoice.entries.forEach { choice ->
                        val selected = scheduleChoice == choice
                        Surface(
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                scheduleChoice = choice
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.purpleSoft else palette.cardSoft,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.purplePrimary else palette.cardBorder
                            )
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.purplePrimary else palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                if (scheduleChoice == AuroraScheduleChoice.HOURLY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4, 6).forEach { hrs ->
                            val selected = hourlyInterval == hrs
                            Surface(
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    hourlyInterval = hrs
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.purplePrimary else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.purplePrimary else palette.cardBorder)
                            ) {
                                Text(
                                    text = "Every ${hrs}h",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (scheduleChoice == AuroraScheduleChoice.TODAY) {
                    val today = remember { LocalDate.now() }
                    val tomorrow = remember { today.plusDays(1) }
                    val options = listOf(
                        "Today" to today.toString(),
                        "Tomorrow" to tomorrow.toString()
                    ).let { base ->
                        if (defaultDateIso != today.toString() && defaultDateIso != tomorrow.toString()) {
                            val label = runCatching {
                                LocalDate.parse(defaultDateIso).format(DateTimeFormatter.ofPattern("MMM d"))
                            }.getOrDefault(defaultDateIso)
                            base + (label to defaultDateIso)
                        } else {
                            base
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { (label, iso) ->
                            val selected = selectedDateIso == iso
                            Surface(
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    selectedDateIso = iso
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.purplePrimary else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.purplePrimary else palette.cardBorder)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Time & Reminder
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSoft,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        reminderMinutes = hour * 60 + minute
                                        reminderEnabled = true
                                    },
                                    reminderMinutes / 60,
                                    reminderMinutes % 60,
                                    false
                                ).show()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.purpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (reminderEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = palette.purplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Time & Reminder",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (reminderEnabled) {
                                    "At ${formatTime12Hour(reminderMinutes)} (tap to change)"
                                } else {
                                    "Off · Tap to pick time"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.purplePrimary
                        )
                    )
                }
            }

            // Goal Target
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Goal Target",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuroraGoalKind.entries.forEach { kind ->
                        val selected = goalKind == kind
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    haptics.buttonPress()
                                    goalKind = kind
                                    if (kind == AuroraGoalKind.DURATION && targetValue < 5) targetValue = 20
                                    if (kind == AuroraGoalKind.COUNT && targetValue > 20) targetValue = 1
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.purpleSoft else palette.cardSoft,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.purplePrimary else palette.cardBorder
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.purplePrimary else palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                if (goalKind != AuroraGoalKind.NONE) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardSoft,
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$targetValue",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = goalUnitLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val step = if (goalKind == AuroraGoalKind.DURATION) 5 else 1
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        targetValue = (targetValue - step).coerceAtLeast(1)
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.cardBg)
                                        .border(1.dp, palette.cardBorder, CircleShape)
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease", tint = palette.inkPrimary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonPress()
                                        targetValue = (targetValue + step).coerceAtMost(240)
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.purplePrimary)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Category grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuroraCategories.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val selected = selectedCategory == preset
                                val catStyle = auroraCategoryStyle(preset.iconKey, preset.name, palette.isDark)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.buttonPress()
                                            selectedCategory = preset
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.purpleSoft else palette.cardSoft,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.purplePrimary else palette.cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = catStyle.icon,
                                            contentDescription = null,
                                            tint = catStyle.iconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) palette.purplePrimary else palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Color swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AuroraSwatches.forEach { swatch ->
                        val selected = selectedColorKey == swatch.key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, palette.inkPrimary, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    haptics.buttonPress()
                                    selectedColorKey = swatch.key
                                }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) {
                        haptics.saveSuccess()
                        val mappedType = when (goalKind) {
                            AuroraGoalKind.COUNT -> if (targetValue > 1) HabitType.NUMERICAL else HabitType.BOOLEAN
                            AuroraGoalKind.DURATION -> HabitType.DURATION
                            AuroraGoalKind.NONE -> HabitType.BOOLEAN
                        }
                        val base = initial ?: HabitEntity(
                            name = trimmed,
                            category = selectedCategory.name,
                            iconKey = selectedCategory.iconKey,
                            colorKey = selectedColorKey,
                            type = mappedType,
                            targetValue = if (goalKind == AuroraGoalKind.NONE) 1.0 else targetValue.toDouble(),
                            unit = if (goalKind == AuroraGoalKind.DURATION) "min" else "",
                            scheduleType = scheduleChoice.type,
                            startDateIso = selectedDateIso,
                            startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = if (reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE
                        )
                        onSave(
                            base.copy(
                                name = trimmed,
                                category = selectedCategory.name,
                                iconKey = selectedCategory.iconKey,
                                colorKey = selectedColorKey,
                                type = mappedType,
                                targetValue = if (goalKind == AuroraGoalKind.NONE) 1.0 else targetValue.toDouble(),
                                unit = if (goalKind == AuroraGoalKind.DURATION) "min" else "",
                                scheduleType = scheduleChoice.type,
                                intervalDays = if (scheduleChoice == AuroraScheduleChoice.HOURLY) hourlyInterval else base.intervalDays,
                                frequencyTarget = when (scheduleChoice) {
                                    AuroraScheduleChoice.WEEKLY -> 3
                                    AuroraScheduleChoice.MONTHLY -> 12
                                    else -> base.frequencyTarget
                                },
                                startDateIso = if (scheduleChoice == AuroraScheduleChoice.TODAY || scheduleChoice == AuroraScheduleChoice.YEARLY || initial == null) selectedDateIso else base.startDateIso,
                                startTimeMinutes = if (reminderEnabled) reminderMinutes else base.startTimeMinutes,
                                reminderEnabled = reminderEnabled,
                                reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                                reminderMode = if (reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE
                            )
                        )
                    }
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.purplePrimary,
                    contentColor = Color.White,
                    disabledContainerColor = palette.purpleSoft,
                    disabledContentColor = palette.inkMuted
                )
            ) {
                Text(
                    text = if (initial == null) "Save" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

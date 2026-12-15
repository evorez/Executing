package com.evorez.executing.ui.screens.obsidian

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Alarm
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.evorez.executing.ui.components.ExecutingTimePickerDialog
import com.evorez.executing.ui.components.fluentHabitIconRes
import com.evorez.executing.ui.components.inferHabitIconKey
import com.evorez.executing.ui.components.rememberNotificationPermissionController
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class ObsidianGoalKind(val label: String) {
    COUNT("Count"),
    DURATION("Duration"),
    NONE("None")
}

private enum class ObsidianScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.WEEKLY_FREQUENCY),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

private data class ObsidianCategoryPreset(
    val name: String,
    val iconKey: String
)

private val ObsidianCategories = listOf(
    ObsidianCategoryPreset("Fitness", "fitness"),
    ObsidianCategoryPreset("Reading", "reading"),
    ObsidianCategoryPreset("Coding", "coding"),
    ObsidianCategoryPreset("Mindfulness", "mindfulness"),
    ObsidianCategoryPreset("Nutrition", "nutrition"),
    ObsidianCategoryPreset("Hydration", "hydration"),
    ObsidianCategoryPreset("Journal", "journal"),
    ObsidianCategoryPreset("Work", "work")
)

private data class ObsidianSwatch(val key: String, val color: Color)

private val ObsidianSwatches = listOf(
    ObsidianSwatch("amethyst", Color(0xFF9333EA)),
    ObsidianSwatch("violet", Color(0xFFA855F7)),
    ObsidianSwatch("sapphire", Color(0xFF38BDF8)),
    ObsidianSwatch("emerald", Color(0xFF34D399)),
    ObsidianSwatch("amber", Color(0xFFF59E0B)),
    ObsidianSwatch("crimson", Color(0xFFEC4899))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ObsidianTaskCreatorSheet(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    onDismiss: () -> Unit,
    onEnsureRemindersEnabled: (() -> Unit)? = null,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showTimePicker by remember { mutableStateOf(false) }
    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(com.evorez.executing.data.preferences.AppSettings())
        if (updated.notificationsEnabled) onEnsureRemindersEnabled?.invoke()
    }

    var title by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var selectedCategory by remember(initial) {
        mutableStateOf(
            ObsidianCategories.firstOrNull {
                it.name.equals(initial?.category, ignoreCase = true) ||
                    it.iconKey.equals(initial?.iconKey, ignoreCase = true)
            } ?: ObsidianCategories.first()
        )
    }
    var selectedColorKey by remember(initial) {
        mutableStateOf(initial?.colorKey?.takeIf { key -> ObsidianSwatches.any { it.key == key } } ?: "amethyst")
    }
    var goalKind by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.DURATION -> ObsidianGoalKind.DURATION
                HabitType.NUMERICAL -> ObsidianGoalKind.COUNT
                else -> ObsidianGoalKind.NONE
            }
        )
    }
    var targetValue by remember(initial) {
        mutableIntStateOf((initial?.targetValue?.toInt() ?: 20).coerceAtLeast(1))
    }
    var scheduleChoice by remember(initial) {
        mutableStateOf(
            when (initial?.scheduleType) {
                ScheduleType.HOURLY -> ObsidianScheduleChoice.HOURLY
                ScheduleType.ONCE -> ObsidianScheduleChoice.TODAY
                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> ObsidianScheduleChoice.WEEKLY
                ScheduleType.MONTHLY_FREQUENCY -> ObsidianScheduleChoice.MONTHLY
                ScheduleType.YEARLY -> ObsidianScheduleChoice.YEARLY
                else -> ObsidianScheduleChoice.DAILY
            }
        )
    }
    var hourlyInterval by remember(initial) {
        mutableIntStateOf((initial?.intervalDays ?: 2).coerceIn(1, 12))
    }
    var selectedDateIso by remember(initial, defaultDateIso) {
        mutableStateOf(initial?.startDateIso ?: defaultDateIso)
    }
    var reminderEnabled by remember(initial) { mutableStateOf(initial?.reminderEnabled ?: false) }
    var reminderMode by remember(initial) {
        mutableStateOf(
            when {
                initial == null -> ReminderMode.NOTIFICATION
                initial.reminderMode != ReminderMode.NONE -> initial.reminderMode
                initial.reminderEnabled -> ReminderMode.NOTIFICATION
                else -> ReminderMode.NOTIFICATION
            }
        )
    }
    var reminderMinutes by remember(initial) {
        mutableIntStateOf(initial?.reminderTimeMinutes ?: (9 * 60))
    }

    val selectedSwatch = ObsidianSwatches.firstOrNull { it.key == selectedColorKey }?.color ?: palette.accent

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF0C0B14) else Color.White,
        contentColor = palette.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (initial == null) "New Obsidian Habit" else "Edit Habit",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Configure schedule, target & reminder",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
                IconButton(onClick = {
                    haptics.buttonPress()
                    onDismiss()
                }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.inkSecondary)
                }
            }

            // Live Preview Card
            ObsidianGlassCard(cornerRadius = 18.dp, highlighted = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(selectedSwatch.copy(alpha = 0.22f))
                            .border(1.dp, selectedSwatch.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewKey = inferHabitIconKey(title, selectedCategory.name, selectedCategory.iconKey)
                        Image(
                            painter = painterResource(
                                id = fluentHabitIconRes(previewKey, selectedCategory.name, title)
                            ),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.trim().ifEmpty { "Deep Work Session" },
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            append(selectedCategory.name)
                            append(" · ")
                            append(scheduleChoice.label)
                            if (goalKind == ObsidianGoalKind.DURATION) append(" · ${targetValue} min")
                            if (goalKind == ObsidianGoalKind.COUNT) append(" · ${targetValue}x")
                            if (reminderEnabled) append(" · ${formatTime12Hour(reminderMinutes)}")
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Title input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "NAME",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = palette.inkMuted
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSoft)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.accentBright),
                        decorationBox = { inner ->
                            if (title.isEmpty()) {
                                Text(
                                    text = "e.g., Morning Exercise, Read 20 pages...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.inkMuted
                                )
                            }
                            inner()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Schedule selector (All 6 schedules)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SCHEDULE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = palette.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObsidianScheduleChoice.entries.forEach { choice ->
                        val selected = scheduleChoice == choice
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder),
                            modifier = Modifier.clickable {
                                haptics.segmentSwitch()
                                scheduleChoice = choice
                            }
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color.White else palette.inkPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if (scheduleChoice == ObsidianScheduleChoice.HOURLY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Every", style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                        listOf(1, 2, 3, 4, 6).forEach { hrs ->
                            val active = hourlyInterval == hrs
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) palette.accentSoft else palette.cardSoft,
                                border = BorderStroke(1.dp, if (active) palette.accent else palette.cardBorder),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    hourlyInterval = hrs
                                }
                            ) {
                                Text(
                                    text = "${hrs}h",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) palette.accentBright else palette.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (scheduleChoice == ObsidianScheduleChoice.TODAY || scheduleChoice == ObsidianScheduleChoice.YEARLY) {
                    val today = remember { LocalDate.now() }
                    val parsed = remember(selectedDateIso) {
                        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            today to "Today",
                            today.plusDays(1) to "Tomorrow",
                            today.plusDays(7) to "Next Week"
                        ).forEach { (d, lbl) ->
                            val iso = d.toString()
                            val active = selectedDateIso == iso
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) palette.accentSoft else palette.cardSoft,
                                border = BorderStroke(1.dp, if (active) palette.accent else palette.cardBorder),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    selectedDateIso = iso
                                }
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) palette.accentBright else palette.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = parsed.format(DateTimeFormatter.ofPattern("MMM d")),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }

            // Goal Target
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "GOAL TARGET",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = palette.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObsidianGoalKind.entries.forEach { kind ->
                        val selected = goalKind == kind
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    haptics.segmentSwitch()
                                    goalKind = kind
                                    if (kind == ObsidianGoalKind.COUNT && targetValue > 20) targetValue = 3
                                    if (kind == ObsidianGoalKind.DURATION && targetValue < 5) targetValue = 20
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder)
                        ) {
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else palette.inkPrimary,
                                modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                if (goalKind != ObsidianGoalKind.NONE) {
                    ObsidianGlassCard(cornerRadius = 14.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (goalKind == ObsidianGoalKind.DURATION) "Duration (min)" else "Target Count",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ObsidianCircleIconButton(
                                    icon = Icons.Outlined.Remove,
                                    contentDescription = "Decrease",
                                    onClick = {
                                        haptics.buttonPress()
                                        val step = if (goalKind == ObsidianGoalKind.DURATION) 5 else 1
                                        targetValue = (targetValue - step).coerceAtLeast(1)
                                    },
                                    size = 30.dp
                                )
                                Text(
                                    text = if (goalKind == ObsidianGoalKind.DURATION) "$targetValue min" else "$targetValue",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                ObsidianCircleIconButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = "Increase",
                                    onClick = {
                                        haptics.buttonPress()
                                        val step = if (goalKind == ObsidianGoalKind.DURATION) 5 else 1
                                        targetValue = (targetValue + step).coerceAtMost(360)
                                    },
                                    size = 30.dp
                                )
                            }
                        }
                    }
                }
            }

            // Reminder (12-hour format)
            ObsidianGlassCard(cornerRadius = 16.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = palette.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text("Reminder", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text("Schedule push notification", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enable ->
                                haptics.buttonPress()
                                reminderEnabled = enable
                                if (enable) {
                                    notifController.requestEnable()
                                    onEnsureRemindersEnabled?.invoke()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.gold,
                                uncheckedThumbColor = palette.inkSecondary,
                                uncheckedTrackColor = palette.cardSoft
                            )
                        )
                    }
                    if (reminderEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.cardSoft)
                                .clickable { showTimePicker = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (reminderMode == ReminderMode.ALARM) Icons.Outlined.Alarm else Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = palette.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (reminderMode == ReminderMode.ALARM) "Alarm Time" else "Reminder Time",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                            Text(
                                text = formatTime12Hour(reminderMinutes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.gold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ReminderMode.NOTIFICATION to "Notification",
                                ReminderMode.ALARM to "Full Alarm"
                            ).forEach { (mode, label) ->
                                val active = reminderMode == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.segmentSwitch()
                                            reminderMode = mode
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) palette.goldSoft else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (active) palette.gold else palette.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (mode == ReminderMode.ALARM) Icons.Outlined.Alarm else Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (active) palette.gold else palette.inkSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (active) palette.inkPrimary else palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Categories
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = palette.inkMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObsidianCategories.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) palette.accentSoft else palette.cardSoft,
                            border = BorderStroke(1.dp, if (active) palette.accent else palette.cardBorder),
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                selectedCategory = cat
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = fluentHabitIconRes(cat.iconKey, cat.name)
                                    ),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.inkPrimary else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Color swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ACCENT TAG",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = palette.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ObsidianSwatches.forEach { swatch ->
                        val selected = selectedColorKey == swatch.key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .then(
                                    if (selected) Modifier.border(3.dp, palette.inkPrimary, CircleShape)
                                    else Modifier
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
                            ObsidianGoalKind.COUNT -> if (targetValue > 1) HabitType.NUMERICAL else HabitType.BOOLEAN
                            ObsidianGoalKind.DURATION -> HabitType.DURATION
                            ObsidianGoalKind.NONE -> HabitType.BOOLEAN
                        }
                        val resolvedIconKey = inferHabitIconKey(trimmed, selectedCategory.name, selectedCategory.iconKey)
                        val resolvedMode = if (reminderEnabled) reminderMode else ReminderMode.NONE
                        val base = initial ?: HabitEntity(
                            name = trimmed,
                            category = selectedCategory.name,
                            iconKey = resolvedIconKey,
                            colorKey = selectedColorKey,
                            type = mappedType,
                            targetValue = if (goalKind == ObsidianGoalKind.NONE) 1.0 else targetValue.toDouble(),
                            unit = if (goalKind == ObsidianGoalKind.DURATION) "min" else "",
                            scheduleType = scheduleChoice.type,
                            startDateIso = selectedDateIso,
                            startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderEnabled = reminderEnabled,
                            reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                            reminderMode = resolvedMode
                        )
                        if (reminderEnabled) onEnsureRemindersEnabled?.invoke()
                        onSave(
                            base.copy(
                                name = trimmed,
                                category = selectedCategory.name,
                                iconKey = resolvedIconKey,
                                colorKey = selectedColorKey,
                                type = mappedType,
                                targetValue = if (goalKind == ObsidianGoalKind.NONE) 1.0 else targetValue.toDouble(),
                                unit = if (goalKind == ObsidianGoalKind.DURATION) "min" else "",
                                scheduleType = scheduleChoice.type,
                                intervalDays = if (scheduleChoice == ObsidianScheduleChoice.HOURLY) hourlyInterval else base.intervalDays,
                                frequencyTarget = when (scheduleChoice) {
                                    ObsidianScheduleChoice.WEEKLY -> 3
                                    ObsidianScheduleChoice.MONTHLY -> 12
                                    else -> base.frequencyTarget
                                },
                                startDateIso = if (scheduleChoice == ObsidianScheduleChoice.TODAY || scheduleChoice == ObsidianScheduleChoice.YEARLY || initial == null) selectedDateIso else base.startDateIso,
                                startTimeMinutes = if (reminderEnabled) reminderMinutes else base.startTimeMinutes,
                                reminderEnabled = reminderEnabled,
                                reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                                reminderMode = resolvedMode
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
                    containerColor = palette.gold,
                    contentColor = Color(0xFF100C18),
                    disabledContainerColor = palette.goldSoft,
                    disabledContentColor = palette.inkMuted
                )
            ) {
                Text(
                    text = if (initial == null) "Save Habit" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = reminderMinutes,
            title = if (reminderMode == ReminderMode.ALARM) "Set Alarm Time" else "Set Reminder Time",
            taskTitle = title.trim().ifBlank { "New Obsidian Habit" },
            taskSubtitle = "${scheduleChoice.label} habit",
            taskIconKey = selectedCategory.iconKey,
            taskCategory = selectedCategory.name,
            repeatLabel = when (scheduleChoice) {
                ObsidianScheduleChoice.DAILY -> "Every day"
                ObsidianScheduleChoice.TODAY -> "Today only"
                ObsidianScheduleChoice.HOURLY -> "Every ${hourlyInterval}h"
                ObsidianScheduleChoice.WEEKLY -> "Weekly"
                ObsidianScheduleChoice.MONTHLY -> "Monthly"
                ObsidianScheduleChoice.YEARLY -> "Yearly"
            },
            showReminderToggle = true,
            initialReminderEnabled = reminderEnabled,
            initialReminderMode = reminderMode,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = true
                notifController.requestEnable()
                onEnsureRemindersEnabled?.invoke()
                showTimePicker = false
            },
            onConfirmWithOptions = { hour, minute, enabled, mode ->
                reminderMinutes = hour * 60 + minute
                reminderEnabled = enabled
                reminderMode = if (enabled) mode else ReminderMode.NOTIFICATION
                if (enabled) {
                    notifController.requestEnable()
                    onEnsureRemindersEnabled?.invoke()
                }
                showTimePicker = false
            }
        )
    }
}

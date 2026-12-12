package com.evorez.executing.ui.screens.stride

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ReminderMode
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrideTaskCreatorSheet(
    initial: HabitEntity? = null,
    defaultDateIso: String = LocalDate.now().toString(),
    defaultScheduleType: ScheduleType = ScheduleType.DAILY,
    onDismiss: () -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var iconKey by remember(initial) { mutableStateOf(initial?.iconKey ?: "dumbbell") }
    var scheduleType by remember(initial, defaultScheduleType) {
        mutableStateOf(initial?.scheduleType ?: defaultScheduleType)
    }
    var reminderEnabled by remember(initial) {
        mutableStateOf((initial?.reminderMode ?: ReminderMode.NONE) != ReminderMode.NONE)
    }
    var reminderMinutes by remember(initial) {
        mutableIntStateOf(initial?.startTimeMinutes ?: (19 * 60))
    }
    var goalType by remember(initial) {
        mutableStateOf(
            when (initial?.type) {
                HabitType.NUMERICAL -> HabitType.NUMERICAL
                HabitType.DURATION -> HabitType.DURATION
                else -> HabitType.BOOLEAN
            }
        )
    }
    var targetValue by remember(initial) {
        mutableDoubleStateOf(
            when {
                initial == null -> 30.0
                initial.type == HabitType.DURATION -> initial.targetValue.coerceAtLeast(5.0)
                initial.type == HabitType.NUMERICAL -> initial.targetValue.coerceAtLeast(1.0)
                else -> 30.0
            }
        )
    }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Health & Fitness") }
    var swatchIndex by remember { mutableIntStateOf(0) }
    var showTimePicker by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onEnsureRemindersEnabled()
        }
    }

    val iconOptions = listOf(
        "dumbbell" to "Workout",
        "water" to "Water",
        "book" to "Read",
        "lotus" to "Meditate",
        "moon" to "Sleep",
        "work" to "Focus",
        "edit" to "Journal"
    )
    val categories = listOf(
        "Health & Fitness",
        "Discipline",
        "Study",
        "Mindfulness",
        "Focus",
        "Planning"
    )
    val swatchColors = listOf(
        Color(0xFF7B4BFF),
        Color(0xFF7CC0FF),
        Color(0xFF7CE7B5),
        Color(0xFFFED876),
        Color(0xFFFFA59A),
        Color(0xFFF39AF5)
    )

    val previewTargetLabel = when (goalType) {
        HabitType.DURATION -> "0 / ${targetValue.toInt()} min"
        HabitType.NUMERICAL -> "0 / ${targetValue.toInt()}"
        else -> if (reminderEnabled) formatTime12Hour(reminderMinutes) else "Daily goal"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StridePalette.CanvasBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            StrideSunriseBackdrop(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(1.dp, StridePalette.CardBorder, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close",
                            tint = StridePalette.InkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (initial == null) "Add New Habit" else "Edit Habit",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = StridePalette.InkPrimary
                        )
                        Text(
                            text = "Create a new habit and set it up your way.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StridePalette.InkSecondary
                        )
                    }
                }

                // Live PREVIEW deep purple gradient card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(StridePalette.HeroTop, StridePalette.HeroBottom)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PREVIEW",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StrideCategoryTile(iconKey = iconKey, category = category, size = 48.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name.trim().ifEmpty { "Workout" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "🔥 3-day streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.width(96.dp)
                            ) {
                                Text(
                                    text = previewTargetLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { 0.2f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = StridePalette.PurpleRingActive,
                                    trackColor = StridePalette.PurpleRingTrack
                                )
                            }
                        }
                    }
                }

                // Habit Name row
                StrideFieldRowCard(icon = Icons.Outlined.Edit, label = "Habit Name") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Workout") },
                        singleLine = true,
                        trailingIcon = {
                            if (name.isNotEmpty()) {
                                IconButton(onClick = { name = "" }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = StridePalette.InkSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StridePalette.PurplePrimary,
                            unfocusedBorderColor = StridePalette.CardBorder,
                            focusedTextColor = StridePalette.InkPrimary,
                            unfocusedTextColor = StridePalette.InkPrimary,
                            focusedContainerColor = StridePalette.CardSoftLavender,
                            unfocusedContainerColor = StridePalette.CardSoftLavender
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Icon Selector
                StrideFieldRowCard(icon = Icons.Outlined.Image, label = "Icon") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconOptions.forEach { (key, _) ->
                            val selected = iconKey == key
                            val style = strideCategoryStyle(key, category)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) StridePalette.PurpleSoft else StridePalette.CardSoftLavender)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) StridePalette.PurplePrimary else StridePalette.CardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { iconKey = key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = style.icon,
                                    contentDescription = key,
                                    tint = if (selected) StridePalette.PurplePrimary else style.iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Frequency
                StrideFieldRowCard(icon = Icons.Outlined.EventRepeat, label = "Frequency") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ScheduleType.DAILY to "Daily",
                            ScheduleType.WEEKLY_FREQUENCY to "Weekly",
                            ScheduleType.ONCE to "Once"
                        ).forEach { (st, lbl) ->
                            StrideOptionPill(
                                label = lbl,
                                selected = scheduleType == st,
                                onClick = { scheduleType = st }
                            )
                        }
                    }
                }

                // Reminder Time
                StrideFieldRowCard(icon = Icons.Outlined.Notifications, label = "Reminder") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StridePalette.CardSoftLavender,
                            border = BorderStroke(1.dp, StridePalette.CardBorder),
                            modifier = Modifier.clickable {
                                reminderEnabled = true
                                showTimePicker = true
                            }
                        ) {
                            Text(
                                text = formatTime12Hour(reminderMinutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = StridePalette.InkPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationChannels.hasPostNotificationsPermission(context)
                                ) {
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = StridePalette.PurplePrimary
                            )
                        )
                    }
                }

                // Goal Target
                StrideCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StridePalette.CardSoftLavender),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Flag, contentDescription = null, tint = StridePalette.InkSecondary, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "Goal Target",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = StridePalette.InkPrimary,
                                modifier = Modifier.width(88.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StrideOptionPill("Count", goalType == HabitType.NUMERICAL) {
                                    goalType = HabitType.NUMERICAL
                                    if (targetValue > 20) targetValue = 8.0
                                }
                                StrideOptionPill("Duration", goalType == HabitType.DURATION) {
                                    goalType = HabitType.DURATION
                                    if (targetValue < 5) targetValue = 30.0
                                }
                                StrideOptionPill("None", goalType == HabitType.BOOLEAN) {
                                    goalType = HabitType.BOOLEAN
                                }
                            }
                        }

                        if (goalType != HabitType.BOOLEAN) {
                            val step = if (goalType == HabitType.DURATION) 5.0 else 1.0
                            val unit = if (goalType == HabitType.DURATION) "min" else "times"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(StridePalette.CardSoftLavender)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { targetValue = (targetValue - step).coerceAtLeast(step) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease", tint = StridePalette.PurplePrimary)
                                }
                                Text(
                                    text = "${targetValue.toInt()} $unit",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StridePalette.InkPrimary
                                )
                                IconButton(
                                    onClick = { targetValue = (targetValue + step).coerceAtMost(360.0) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase", tint = StridePalette.PurplePrimary)
                                }
                            }
                        }
                    }
                }

                // Category
                StrideFieldRowCard(icon = Icons.Outlined.Category, label = "Category") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            StrideOptionPill(label = cat, selected = category == cat) {
                                category = cat
                            }
                        }
                    }
                }

                // Color
                StrideFieldRowCard(icon = Icons.Outlined.Palette, label = "Color") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        swatchColors.forEachIndexed { idx, c ->
                            val selected = swatchIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, StridePalette.InkPrimary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { swatchIndex = idx }
                            )
                        }
                    }
                }

                // Gradient CTA button
                val canSave = name.trim().isNotEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            if (canSave) {
                                Brush.horizontalGradient(listOf(Color(0xFF7B4BFF), Color(0xFF5D35D6)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFFBDB4DA), Color(0xFFBDB4DA)))
                            }
                        )
                        .clickable(enabled = canSave) {
                            haptics.saveSuccess()
                            if (reminderEnabled) onEnsureRemindersEnabled()
                            val unitStr = when (goalType) {
                                HabitType.DURATION -> "min"
                                HabitType.NUMERICAL -> "times"
                                else -> ""
                            }
                            val entity = (initial ?: HabitEntity(name = name.trim(), startDateIso = defaultDateIso)).copy(
                                name = name.trim(),
                                iconKey = iconKey,
                                category = category,
                                scheduleType = scheduleType,
                                startDateIso = initial?.startDateIso ?: defaultDateIso,
                                type = goalType,
                                targetValue = if (goalType == HabitType.BOOLEAN) 1.0 else targetValue,
                                unit = unitStr,
                                startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                                durationMinutes = if (goalType == HabitType.DURATION) targetValue.toInt().coerceIn(5, 360) else (initial?.durationMinutes ?: 30),
                                reminderMode = if (reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE
                            )
                            onSave(entity)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (initial == null) "+ Create Habit" else "Save Changes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = (reminderMinutes / 60).coerceIn(0, 23),
            initialMinute = (reminderMinutes % 60).coerceIn(0, 59),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = Color.White,
            title = { Text("Select Reminder Time", color = StridePalette.InkPrimary) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    reminderMinutes = pickerState.hour * 60 + pickerState.minute
                    showTimePicker = false
                }) {
                    Text("Set", color = StridePalette.PurplePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = StridePalette.InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun StrideFieldRowCard(
    icon: ImageVector,
    label: String,
    content: @Composable () -> Unit
) {
    StrideCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StridePalette.CardSoftLavender),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = StridePalette.InkSecondary, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = StridePalette.InkPrimary,
                modifier = Modifier.width(78.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

@Composable
private fun StrideOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (selected) StridePalette.PurplePrimary else StridePalette.CardSoftLavender,
        border = BorderStroke(1.dp, if (selected) StridePalette.PurplePrimary else StridePalette.CardBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) Color.White else StridePalette.InkSecondary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

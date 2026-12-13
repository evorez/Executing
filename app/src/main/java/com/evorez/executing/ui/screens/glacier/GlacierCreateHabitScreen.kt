package com.evorez.executing.ui.screens.glacier

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

private data class GlacierQuickCategory(
    val title: String,
    val countLabel: String,
    val icon: ImageVector,
    val tileLightBg: Color,
    val tileDarkBg: Color,
    val accentColor: Color,
    val defaultHabitName: String,
    val defaultNotes: String,
    val iconKey: String,
    val colorKey: String
)

private val glacierQuickCategories = listOf(
    GlacierQuickCategory(
        "Fitness", "4 habits", Icons.Outlined.FitnessCenter,
        Color(0xFFEEF2FF), Color(0xFF1E294D), Color(0xFF4F46E5),
        "Morning Workout", "30 min • Morning", "fitness", "violet"
    ),
    GlacierQuickCategory(
        "Learning", "3 habits", Icons.Outlined.AutoStories,
        Color(0xFFF3ECFF), Color(0xFF281F47), Color(0xFF7C3AED),
        "Read 20 Pages", "Evening • Learning", "read", "purple"
    ),
    GlacierQuickCategory(
        "Health", "4 habits", Icons.Outlined.FavoriteBorder,
        Color(0xFFFFEDF2), Color(0xFF3E1C2A), Color(0xFFEC4899),
        "Drink 8 Glasses of Water", "All Day • Health", "water", "cyan"
    ),
    GlacierQuickCategory(
        "Productivity", "3 habits", Icons.Outlined.Code,
        Color(0xFFE7F5FF), Color(0xFF172C47), Color(0xFF0284C7),
        "Deep Focus Block", "45 min • Work", "code", "blue"
    ),
    GlacierQuickCategory(
        "Lifestyle", "2 habits", Icons.Outlined.Bedtime,
        Color(0xFFFFF8E6), Color(0xFF3A2D15), Color(0xFFD97706),
        "Digital Sunset", "10:00 PM • Evening", "sleep", "amber"
    ),
    GlacierQuickCategory(
        "Mindfulness", "2 habits", Icons.Outlined.SelfImprovement,
        Color(0xFFE7FAEF), Color(0xFF153425), Color(0xFF16A34A),
        "10 Min Meditation", "Morning • Calm", "mind", "emerald"
    )
)

private enum class GlacierScheduleChoice(val label: String, val type: ScheduleType) {
    HOURLY("Hourly", ScheduleType.HOURLY),
    TODAY("Today", ScheduleType.ONCE),
    DAILY("Daily", ScheduleType.DAILY),
    WEEKLY("Weekly", ScheduleType.SELECTED_WEEKDAYS),
    MONTHLY("Monthly", ScheduleType.MONTHLY_FREQUENCY),
    YEARLY("Yearly", ScheduleType.YEARLY)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlacierCreateHabitScreen(
    existingHabit: HabitEntity?,
    goals: List<GoalWithMilestones>,
    defaultDateIso: String = LocalDate.now().toString(),
    onBack: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    val palette = LocalGlacierColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val isEditing = existingHabit != null
    var mode by remember { mutableStateOf(if (isEditing) "CUSTOM" else "QUICK") }

    var name by remember(existingHabit?.id) { mutableStateOf(existingHabit?.name ?: "") }
    var notes by remember(existingHabit?.id) { mutableStateOf(existingHabit?.description ?: existingHabit?.notes ?: "") }
    var category by remember(existingHabit?.id) { mutableStateOf(existingHabit?.category ?: "Fitness") }
    var iconKey by remember(existingHabit?.id) { mutableStateOf(existingHabit?.iconKey ?: "fitness") }
    var colorKey by remember(existingHabit?.id) { mutableStateOf(existingHabit?.colorKey ?: "blue") }
    var habitType by remember(existingHabit?.id) { mutableStateOf(existingHabit?.type ?: HabitType.BOOLEAN) }
    var scheduleChoice by remember(existingHabit?.id) {
        mutableStateOf(
            GlacierScheduleChoice.entries.firstOrNull { it.type == existingHabit?.scheduleType }
                ?: GlacierScheduleChoice.DAILY
        )
    }
    var selectedDaysMask by remember(existingHabit?.id) {
        mutableIntStateOf(existingHabit?.scheduleDaysMask ?: 0b0010101)
    }
    var frequencyTarget by remember(existingHabit?.id) {
        mutableStateOf((existingHabit?.frequencyTarget ?: 4).toString())
    }
    var hourlyInterval by remember(existingHabit?.id) {
        mutableStateOf((existingHabit?.intervalDays ?: 2).toString())
    }
    var targetValueText by remember(existingHabit?.id) {
        mutableStateOf(
            existingHabit?.targetValue?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }
                ?: "30"
        )
    }
    var unitLabel by remember(existingHabit?.id) { mutableStateOf(existingHabit?.unit?.ifBlank { "min" } ?: "min") }
    var reminderEnabled by remember(existingHabit?.id) { mutableStateOf(existingHabit?.reminderEnabled ?: false) }
    var reminderMinutes by remember(existingHabit?.id) {
        mutableIntStateOf(existingHabit?.reminderTimeMinutes ?: 8 * 60)
    }
    var linkedGoalId by remember(existingHabit?.id) { mutableStateOf(existingHabit?.linkedGoalId) }

    GlacierFrostBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEditing) "Edit Habit" else "Add Habit",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }

            if (!isEditing) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.iceSoft)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("QUICK" to "Quick Add", "CUSTOM" to "Custom").forEach { (key, label) ->
                            val selected = mode == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (selected) palette.cardBg else Color.Transparent)
                                    .clickable { mode = key }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.inkPrimary else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (mode == "QUICK" && !isEditing) {
                    Text(
                        text = "Choose a Category",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    glacierQuickCategories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { cat ->
                                val bg = if (palette.isDark) cat.tileDarkBg else cat.tileLightBg
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(bg)
                                        .border(1.dp, cat.accentColor.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                                        .clickable {
                                            category = cat.title
                                            iconKey = cat.iconKey
                                            colorKey = cat.colorKey
                                            if (name.isBlank()) name = cat.defaultHabitName
                                            if (notes.isBlank()) notes = cat.defaultNotes
                                            mode = "CUSTOM"
                                        }
                                        .padding(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(cat.icon, contentDescription = null, tint = cat.accentColor, modifier = Modifier.size(20.dp))
                                        }
                                        Text(
                                            text = cat.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = cat.countLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Or create your own",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)
                    )
                    Button(
                        onClick = { mode = "CUSTOM" },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.blue, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Create Custom Habit", fontWeight = FontWeight.Bold)
                    }
                } else {
                    GlacierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Habit Name") },
                                placeholder = { Text("e.g. Morning Workout") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.blue,
                                    unfocusedBorderColor = palette.cardBorder,
                                    focusedTextColor = palette.inkPrimary,
                                    unfocusedTextColor = palette.inkPrimary
                                )
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notes / Time Window") },
                                placeholder = { Text("e.g. 30 min • Morning") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.blue,
                                    unfocusedBorderColor = palette.cardBorder,
                                    focusedTextColor = palette.inkPrimary,
                                    unfocusedTextColor = palette.inkPrimary
                                )
                            )

                            Text("Category & Icon", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("Fitness", "fitness", "violet"),
                                    Triple("Learning", "read", "purple"),
                                    Triple("Health", "water", "cyan"),
                                    Triple("Productivity", "code", "blue"),
                                    Triple("Mindfulness", "mind", "emerald"),
                                    Triple("Lifestyle", "sleep", "amber")
                                ).forEach { (cat, ic, col) ->
                                    val selected = category.equals(cat, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) palette.blue else palette.iceSoft)
                                            .clickable {
                                                category = cat
                                                iconKey = ic
                                                colorKey = col
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) Color.White else palette.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    GlacierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Tracking Mode", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "Checkoff" to HabitType.BOOLEAN,
                                    "Duration" to HabitType.DURATION,
                                    "Count" to HabitType.NUMERICAL,
                                    "Avoid" to HabitType.AVOIDANCE
                                ).forEach { (label, t) ->
                                    val selected = habitType == t
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) palette.blue else palette.iceSoft)
                                            .clickable {
                                                habitType = t
                                                if (t == HabitType.DURATION) unitLabel = "min"
                                                if (t == HabitType.NUMERICAL && unitLabel == "min") unitLabel = "glasses"
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) Color.White else palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (habitType == HabitType.DURATION || habitType == HabitType.NUMERICAL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = targetValueText,
                                        onValueChange = { targetValueText = it },
                                        label = { Text(if (habitType == HabitType.DURATION) "Minutes" else "Target") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    if (habitType == HabitType.NUMERICAL) {
                                        OutlinedTextField(
                                            value = unitLabel,
                                            onValueChange = { unitLabel = it },
                                            label = { Text("Unit") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            Text("Schedule", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlacierScheduleChoice.entries.forEach { choice ->
                                    val selected = scheduleChoice == choice
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) palette.blue else palette.iceSoft)
                                            .clickable { scheduleChoice = choice }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = choice.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) Color.White else palette.inkPrimary
                                        )
                                    }
                                }
                            }

                            if (scheduleChoice == GlacierScheduleChoice.WEEKLY) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DayOfWeek.entries.forEach { day ->
                                        val active = HabitScheduleEngine.isDayInMask(selectedDaysMask, day)
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(if (active) palette.blue else palette.iceSoft)
                                                .clickable {
                                                    val next = selectedDaysMask xor HabitScheduleEngine.dayBit(day)
                                                    if (next != 0) selectedDaysMask = next
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = day.name.take(1),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (active) Color.White else palette.inkPrimary
                                            )
                                        }
                                    }
                                }
                            } else if (scheduleChoice == GlacierScheduleChoice.MONTHLY || scheduleChoice == GlacierScheduleChoice.YEARLY) {
                                OutlinedTextField(
                                    value = frequencyTarget,
                                    onValueChange = { frequencyTarget = it.filter { c -> c.isDigit() } },
                                    label = { Text(if (scheduleChoice == GlacierScheduleChoice.MONTHLY) "Times per Month" else "Times per Year") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            } else if (scheduleChoice == GlacierScheduleChoice.HOURLY) {
                                OutlinedTextField(
                                    value = hourlyInterval,
                                    onValueChange = { hourlyInterval = it.filter { c -> c.isDigit() } },
                                    label = { Text("Repeat Every (Hours)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }

                    GlacierCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (reminderEnabled) {
                                            TimePickerDialog(
                                                context,
                                                { _, hour, min -> reminderMinutes = hour * 60 + min },
                                                reminderMinutes / 60,
                                                reminderMinutes % 60,
                                                false
                                            ).show()
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.blue)
                                    Column {
                                        Text("Habit Reminder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                        Text(
                                            text = if (reminderEnabled) "${formatTime12Hour(reminderMinutes)} (tap to pick)" else "Off",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = reminderEnabled,
                                    onCheckedChange = { reminderEnabled = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.blue)
                                )
                            }

                            if (goals.isNotEmpty()) {
                                Text("Link Goal (Optional)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    goals.take(6).forEach { g ->
                                        val sel = linkedGoalId == g.goal.id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) palette.blue else palette.iceSoft)
                                                .clickable { linkedGoalId = if (sel) null else g.goal.id }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = g.goal.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) Color.White else palette.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            if (cleanName.isNotEmpty()) {
                                haptics.saveSuccess()
                                val targetNum = targetValueText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 1.0
                                val entity = HabitEntity(
                                    id = existingHabit?.id ?: 0L,
                                    name = cleanName,
                                    description = notes.trim(),
                                    category = category,
                                    iconKey = iconKey,
                                    colorKey = colorKey,
                                    type = habitType,
                                    targetValue = if (habitType == HabitType.NUMERICAL || habitType == HabitType.DURATION) targetNum else 1.0,
                                    unit = when (habitType) {
                                        HabitType.DURATION -> "min"
                                        HabitType.NUMERICAL -> unitLabel.trim().ifBlank { "times" }
                                        else -> ""
                                    },
                                    scheduleType = scheduleChoice.type,
                                    scheduleDaysMask = if (scheduleChoice == GlacierScheduleChoice.WEEKLY) selectedDaysMask else (existingHabit?.scheduleDaysMask ?: 0b1111111),
                                    frequencyTarget = frequencyTarget.toIntOrNull()?.coerceAtLeast(1) ?: 4,
                                    intervalDays = hourlyInterval.toIntOrNull()?.coerceAtLeast(1) ?: 2,
                                    startDateIso = existingHabit?.startDateIso ?: defaultDateIso,
                                    startTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                                    durationMinutes = if (habitType == HabitType.DURATION) targetNum.toInt() else 30,
                                    reminderEnabled = reminderEnabled,
                                    reminderTimeMinutes = if (reminderEnabled) reminderMinutes else null,
                                    reminderMode = if (reminderEnabled) ReminderMode.NOTIFICATION else ReminderMode.NONE,
                                    notes = notes.trim(),
                                    linkedGoalId = linkedGoalId,
                                    sortOrder = existingHabit?.sortOrder ?: 0,
                                    isArchived = existingHabit?.isArchived ?: false,
                                    createdAtMillis = existingHabit?.createdAtMillis ?: System.currentTimeMillis()
                                )
                                onSave(entity)
                            }
                        },
                        enabled = name.trim().isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.blue, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEditing) "Save Changes" else "Create Habit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

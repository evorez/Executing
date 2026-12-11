package `in`.evorez.executing.ui.screens.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    tasks: List<TaskEntity>,
    blocks: List<PlannerBlockEntity>,
    onBack: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }

    val logsByDate = remember(logs) { logs.groupBy { it.dateIso } }
    val tasksByDate = remember(tasks) { tasks.groupBy { it.dateIso } }
    val blocksByDate = remember(blocks) { blocks.groupBy { it.dateIso } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Calendar",
            subtitle = "${currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
            onBack = onBack,
            actions = {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                }
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                }
            }
        )

        val firstDay = currentMonth.atDay(1)
        val leadingBlanks = (firstDay.dayOfWeek.value - 1) // Mon=0..Sun=6
        val daysInMonth = currentMonth.lengthOfMonth()
        val totalSlots = leadingBlanks + daysInMonth
        val rows = (totalSlots + 6) / 7

        val selIso = selectedDate.toString()
        val selLogs = logsByDate[selIso].orEmpty()
        val selTasks = tasksByDate[selIso].orEmpty()
        val selBlocks = blocksByDate[selIso].orEmpty()

        val selScheduled = habits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
        val selDone = selScheduled.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogs.firstOrNull { it.habitId == h.id }, today) == HabitDayState.COMPLETED
        }
        val selRate = if (selScheduled.isEmpty()) 0 else (selDone * 100) / selScheduled.size

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until 7) {
                                val slot = r * 7 + c
                                val dayNum = slot - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNum)
                                    val iso = date.toString()
                                    val dLogs = logsByDate[iso].orEmpty()
                                    val dTasks = tasksByDate[iso].orEmpty()
                                    val dBlocks = blocksByDate[iso].orEmpty()
                                    val sched = habits.filter { HabitScheduleEngine.isScheduledOn(it, date) }
                                    val done = sched.count { h ->
                                        HabitScheduleEngine.resolveDayState(h, date, dLogs.firstOrNull { it.habitId == h.id }, today) == HabitDayState.COMPLETED
                                    }
                                    val missed = sched.count { h ->
                                        HabitScheduleEngine.resolveDayState(h, date, dLogs.firstOrNull { it.habitId == h.id }, today) == HabitDayState.MISSED
                                    }
                                    val isSel = date == selectedDate
                                    val isToday = date == today

                                    val cellFill = when {
                                        isSel -> colors.accent
                                        sched.isNotEmpty() && done == sched.size -> colors.successSoft
                                        done > 0 -> colors.accentSoft
                                        missed > 0 && date.isBefore(today) -> colors.dangerSoft
                                        dTasks.isNotEmpty() || dBlocks.isNotEmpty() -> colors.warningSoft
                                        else -> colors.surface
                                    }
                                    val cellTextColor = when {
                                        isSel -> colors.onAccent
                                        isToday -> colors.accent
                                        else -> colors.textPrimary
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cellFill)
                                            .border(
                                                width = if (isToday || isSel) ExecutingBorders.focused else ExecutingBorders.hairline,
                                                color = when {
                                                    isSel -> colors.accent
                                                    isToday -> colors.accent
                                                    else -> colors.borderSubtle
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedDate = date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = cellTextColor
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (done > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.5.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSel) colors.onAccent else colors.success)
                                                    )
                                                }
                                                if (dTasks.isNotEmpty() || dBlocks.isNotEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.5.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSel) colors.onAccent.copy(alpha = 0.7f) else colors.warning)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Legend Pill Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(colors.success, "All Done")
                    LegendDot(colors.accent, "Partial")
                    LegendDot(colors.warning, "Planned")
                    LegendDot(colors.danger, "Missed")
                }
            }

            // Selected Day Card with Colored Header & Colored Footer
            item {
                val shape = RoundedCornerShape(ExecutingRadii.md)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = colors.surface,
                    border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Colored Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.accentSoft)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE")).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accent
                                )
                                Text(
                                    text = selectedDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .background(colors.accent)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "$selRate% · $selDone/${selScheduled.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.onAccent
                                )
                            }
                        }

                        // Body Content
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selScheduled.isEmpty() && selTasks.isEmpty() && selBlocks.isEmpty()) {
                                Text("No items scheduled on this date.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            } else {
                                selScheduled.forEach { h ->
                                    val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selLogs.firstOrNull { it.habitId == h.id }, today)
                                    val dotColor = when (st) {
                                        HabitDayState.COMPLETED -> colors.success
                                        HabitDayState.PARTIALLY_COMPLETED -> colors.accent
                                        HabitDayState.MISSED -> colors.danger
                                        else -> colors.textTertiary
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                                        Text(h.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        Text(
                                            text = st.name.lowercase().replace('_', ' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dotColor
                                        )
                                    }
                                }
                                if (selTasks.isNotEmpty() || selBlocks.isNotEmpty()) {
                                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 2.dp))
                                }
                                selTasks.forEach { t ->
                                    Text(
                                        text = "${if (t.isCompleted) "✓" else "○"} ${t.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (t.isCompleted) colors.success else colors.textPrimary
                                    )
                                }
                                selBlocks.forEach { b ->
                                    Text(
                                        text = "▣ %02d:%02d–%02d:%02d · ${b.title}".format(
                                            b.startMinutes / 60, b.startMinutes % 60, b.endMinutes / 60, b.endMinutes % 60
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.accent
                                    )
                                }
                            }
                        }

                        // Colored Footer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceElevated)
                                .border(ExecutingBorders.hairline, colors.borderSubtle)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tasks ${selDone}/${selScheduled.size} · Priorities ${selTasks.size} · Blocks ${selBlocks.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                            Text(
                                text = if (selectedDate == today) "TODAY" else selectedDate.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textSecondary)
    }
}

package `in`.evorez.executing.ui.screens.planner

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.components.ExecutingCard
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
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    val selectedIso = selectedDate.toString()

    val firstOfMonth = currentMonth.atDay(1)
    val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1)
    val totalDays = currentMonth.lengthOfMonth()

    val selectedBlocks = remember(blocks, selectedIso) { blocks.filter { it.dateIso == selectedIso }.sortedBy { it.startMinutes } }
    val selectedTasks = remember(tasks, selectedIso) { tasks.filter { it.dateIso == selectedIso } }
    val selectedHabitLogs = remember(logs, selectedIso) { logs.filter { it.dateIso == selectedIso }.associateBy { it.habitId } }
    val scheduledHabits = remember(habits, selectedDate) { habits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Calendar",
            subtitle = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            onBack = onBack,
            actions = {
                TextButton(onClick = {
                    currentMonth = YearMonth.from(today)
                    selectedDate = today
                }) {
                    Text("Today", color = colors.textPrimary)
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
            }
            Text(currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { w ->
                Text(
                    text = w,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExecutingCard(elevated = true) {
                    val cells = leadingBlanks + totalDays
                    val rows = (cells + 6) / 7
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                for (c in 0 until 7) {
                                    val dayNum = r * 7 + c - leadingBlanks + 1
                                    if (dayNum in 1..totalDays) {
                                        val d = currentMonth.atDay(dayNum)
                                        val iso = d.toString()
                                        val isSelected = d == selectedDate
                                        val isToday = d == today
                                        val hasDot = blocks.any { it.dateIso == iso } || tasks.any { it.dateIso == iso } ||
                                            logs.any { it.dateIso == iso && it.state == HabitDayState.COMPLETED }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(ExecutingRadii.sm))
                                                .background(if (isSelected) colors.textPrimary else colors.surface)
                                                .border(
                                                    width = if (isToday && !isSelected) ExecutingBorders.standard else 0.dp,
                                                    color = if (isToday && !isSelected) colors.accentBorder else colors.surface,
                                                    shape = RoundedCornerShape(ExecutingRadii.sm)
                                                )
                                                .clickable { selectedDate = d },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFeatureSettings = "tnum",
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    color = when {
                                                        isSelected -> colors.background
                                                        isToday -> colors.accent
                                                        else -> colors.textPrimary
                                                    }
                                                )
                                                if (hasDot) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(colors.accent))
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ExecutingCard {
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE · MMM d, yyyy")).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Scheduled Habits (${scheduledHabits.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (scheduledHabits.isEmpty()) {
                        Text("None scheduled.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        scheduledHabits.forEach { h ->
                            val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selectedHabitLogs[h.id], today)
                            Text("· ${h.name} — ${st.name.lowercase().replace('_', ' ')}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("Time Blocks (${selectedBlocks.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (selectedBlocks.isEmpty()) {
                        Text("No time blocks.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        selectedBlocks.forEach { b ->
                            Text("· %02d:%02d %s".format(b.startMinutes / 60, b.startMinutes % 60, b.title), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Text("Tasks (${selectedTasks.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (selectedTasks.isEmpty()) {
                        Text("No tasks.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        selectedTasks.forEach { t ->
                            Text("· ${if (t.isCompleted) "[Done] " else ""}${t.title}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

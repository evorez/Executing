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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.screens.habits.NumericHabitLogDialog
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
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    scoreWeights: ExecutionScoreWeights,
    appLockEnabled: Boolean,
    onBack: () -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onLogHabitValue: (HabitEntity, String, Double) -> Unit,
    onSetHabitState: (HabitEntity, String, HabitDayState) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onLogTrackerValue: (Long, String, Double) -> Unit,
    onDeleteTrackerLog: (Long, String) -> Unit,
    onOpenJournal: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }

    var numericHabitEdit by remember { mutableStateOf<HabitEntity?>(null) }
    var trackerEdit by remember { mutableStateOf<PersonalTrackerEntity?>(null) }

    val logsByDate = remember(logs) { logs.groupBy { it.dateIso } }
    val tasksByDate = remember(tasks) { tasks.groupBy { it.dateIso } }
    val blocksByDate = remember(blocks) { blocks.groupBy { it.dateIso } }
    val journalByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val trackerLogsByDate = remember(trackerLogs) { trackerLogs.groupBy { it.dateIso } }
    val focusByDate = remember(focusSessions) { focusSessions.groupBy { it.dateIso } }
    val enabledTrackers = remember(trackers) { trackers.filter { it.isEnabled }.sortedBy { it.sortOrder } }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Calendar",
            subtitle = "${currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
            onBack = onBack,
            actions = {
                if (selectedDate != today || currentMonth != YearMonth.from(today)) {
                    IconButton(
                        onClick = {
                            haptics.calendarSelect()
                            selectedDate = today
                            currentMonth = YearMonth.from(today)
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Outlined.Today, contentDescription = "Jump to Today", tint = colors.accent)
                    }
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        currentMonth = currentMonth.minusMonths(1)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                }
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        currentMonth = currentMonth.plusMonths(1)
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                }
            }
        )

        val firstDay = currentMonth.atDay(1)
        val leadingBlanks = (firstDay.dayOfWeek.value - 1)
        val daysInMonth = currentMonth.lengthOfMonth()
        val totalSlots = leadingBlanks + daysInMonth
        val rows = (totalSlots + 6) / 7

        val selIso = selectedDate.toString()
        val isFutureDate = selectedDate.isAfter(today)
        val selLogs = logsByDate[selIso].orEmpty()
        val selLogMap = remember(selLogs) { selLogs.associateBy { it.habitId } }
        val selTasks = tasksByDate[selIso].orEmpty()
        val selBlocks = blocksByDate[selIso].orEmpty().sortedBy { it.startMinutes }
        val selJournals = journalByDate[selIso].orEmpty()
        val selTrackerLogs = trackerLogsByDate[selIso].orEmpty().associateBy { it.trackerId }
        val selFocus = focusByDate[selIso].orEmpty()

        val selHabits = remember(habits, selLogMap, selectedDate) {
            habits.filter { (!it.isArchived || selLogMap.containsKey(it.id)) && HabitScheduleEngine.isScheduledOn(it, selectedDate) }
        }
        val selDone = selHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogMap[h.id], today) == HabitDayState.COMPLETED
        }
        val selPartial = selHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogMap[h.id], today) == HabitDayState.PARTIALLY_COMPLETED
        }
        val selSkipped = selHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogMap[h.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
        }
        val selMissed = if (isFutureDate) 0 else selHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogMap[h.id], today) == HabitDayState.MISSED
        }
        val selPending = selHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selLogMap[h.id], today) == HabitDayState.PENDING
        }
        val selRate = if (selHabits.isEmpty()) 0 else (selDone * 100) / selHabits.size

        val scoreBreakdown = remember(
            selectedDate, habits, selLogs, selTasks, selJournals, selTrackerLogs, scoreWeights, today
        ) {
            ExecutionScoreCalculator.calculateForDate(
                date = selectedDate,
                habits = habits,
                logsForDate = selLogs,
                tasksForDate = selTasks,
                journalEntriesForDate = selJournals,
                trackerLogsForDate = selTrackerLogs.values.toList(),
                weights = scoreWeights,
                today = today
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Grid
            item(key = "month_grid") {
                Column {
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
                                        val dLogMap = dLogs.associateBy { it.habitId }
                                        val dTasks = tasksByDate[iso].orEmpty()
                                        val dBlocks = blocksByDate[iso].orEmpty()
                                        val hasExtraRecords = journalByDate[iso].orEmpty().isNotEmpty() ||
                                            trackerLogsByDate[iso].orEmpty().isNotEmpty() ||
                                            focusByDate[iso].orEmpty().isNotEmpty()

                                        val sched = habits.filter { (!it.isArchived || dLogMap.containsKey(it.id)) && HabitScheduleEngine.isScheduledOn(it, date) }
                                        val done = sched.count { h ->
                                            HabitScheduleEngine.resolveDayState(h, date, dLogMap[h.id], today) == HabitDayState.COMPLETED
                                        }
                                        val missed = if (date.isAfter(today)) 0 else sched.count { h ->
                                            HabitScheduleEngine.resolveDayState(h, date, dLogMap[h.id], today) == HabitDayState.MISSED
                                        }
                                        val isSel = date == selectedDate
                                        val isToday = date == today

                                        val cellFill = when {
                                            isSel -> colors.accent
                                            sched.isNotEmpty() && done == sched.size -> colors.successSoft
                                            done > 0 -> colors.accentSoft
                                            missed > 0 && date.isBefore(today) -> colors.dangerSoft
                                            dTasks.isNotEmpty() || dBlocks.isNotEmpty() || hasExtraRecords -> colors.warningSoft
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
                                                .clickable {
                                                    haptics.calendarSelect()
                                                    selectedDate = date
                                                },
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
                                                                .background(if (isSel) colors.onAccent.copy(alpha = 0.75f) else colors.warning)
                                                        )
                                                    }
                                                    if (hasExtraRecords) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.5.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSel) colors.onAccent.copy(alpha = 0.6f) else colors.accent)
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
            }

            // Legend
            item(key = "legend") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(colors.success, "All Done")
                    LegendDot(colors.accent, "Activity")
                    LegendDot(colors.warning, "Planned")
                    LegendDot(colors.danger, "Missed")
                }
            }

            // 1. Daily Overview Header Card
            item(key = "day_overview") {
                val shape = RoundedCornerShape(ExecutingRadii.md)
                val statusLabel = when {
                    selectedDate == today -> "TODAY"
                    isFutureDate -> "UPCOMING"
                    else -> "HISTORY"
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shape,
                    color = colors.surface,
                    border = BorderStroke(ExecutingBorders.hairline, colors.accentBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                    text = "${selectedDate.format(DateTimeFormatter.ofPattern("EEEE")).uppercase()} · $statusLabel",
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
                                val badgeText = if (isFutureDate) {
                                    "${selHabits.size} scheduled"
                                } else {
                                    val scoreTxt = scoreBreakdown.totalScore?.let { " · Score $it" } ?: ""
                                    "$selRate% · $selDone/${selHabits.size}$scoreTxt"
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = colors.onAccent
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OverviewPill("Completed", "$selDone", colors.success)
                            OverviewPill(
                                label = if (isFutureDate) "Scheduled" else "Pending",
                                value = "${if (isFutureDate) selHabits.size else selPending + selPartial}",
                                color = colors.textPrimary
                            )
                            OverviewPill("Skipped", "$selSkipped", colors.skipped)
                            OverviewPill("Missed", "$selMissed", if (isFutureDate) colors.textTertiary else colors.danger)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceElevated)
                                .border(ExecutingBorders.hairline, colors.borderSubtle)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Focus ${selFocus.sumOf { it.elapsedSeconds } / 60}m · Trackers ${selTrackerLogs.size} · Notes ${selJournals.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                            Text(
                                text = "Plan ${selTasks.size + selBlocks.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            // 2. Tasks / Habits Section
            item(key = "day_tasks") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TASKS & HABITS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        if (!isFutureDate && selHabits.isNotEmpty()) {
                            Text("Tap to edit record", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (selHabits.isEmpty()) {
                        Text(
                            text = "No tasks scheduled for this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selHabits.forEach { h ->
                                val log = selLogMap[h.id]
                                val rawState = HabitScheduleEngine.resolveDayState(h, selectedDate, log, today)
                                val displayState = if (isFutureDate && rawState == HabitDayState.MISSED) {
                                    HabitDayState.PENDING
                                } else {
                                    rawState
                                }
                                val stateLabel = when (displayState) {
                                    HabitDayState.COMPLETED -> "Completed"
                                    HabitDayState.PARTIALLY_COMPLETED -> "Partial"
                                    HabitDayState.INTENTIONALLY_SKIPPED -> "Skipped"
                                    HabitDayState.MISSED -> "Missed"
                                    HabitDayState.PENDING -> if (isFutureDate) "Scheduled" else "Pending"
                                    HabitDayState.NOT_SCHEDULED -> "Off day"
                                }
                                val stateColor = when (displayState) {
                                    HabitDayState.COMPLETED -> colors.success
                                    HabitDayState.PARTIALLY_COMPLETED -> colors.accent
                                    HabitDayState.INTENTIONALLY_SKIPPED -> colors.skipped
                                    HabitDayState.MISSED -> colors.danger
                                    else -> colors.textTertiary
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isFutureDate) {
                                            if (h.type == HabitType.NUMERICAL && displayState != HabitDayState.COMPLETED) {
                                                haptics.buttonPress()
                                                numericHabitEdit = h
                                            } else {
                                                haptics.habitCheck(displayState != HabitDayState.COMPLETED)
                                                onToggleHabitOnDate(h, selIso)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (displayState == HabitDayState.COMPLETED) colors.accent else colors.surfaceElevated)
                                            .border(ExecutingBorders.hairline, stateColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (displayState == HabitDayState.COMPLETED) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = h.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (h.type == HabitType.NUMERICAL || h.type == HabitType.DURATION) {
                                            val recorded = log?.recordedValue
                                            val progressTxt = if (recorded != null) {
                                                "${recorded.toInt()} / ${h.targetValue.toInt()} ${h.unit}".trim()
                                            } else {
                                                "Target ${h.targetValue.toInt()} ${h.unit}".trim()
                                            }
                                            Text(progressTxt, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                        }
                                    }
                                    if (!isFutureDate && displayState != HabitDayState.INTENTIONALLY_SKIPPED && displayState != HabitDayState.COMPLETED) {
                                        Text(
                                            text = "Skip",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textTertiary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    haptics.buttonPress()
                                                    onSetHabitState(h, selIso, HabitDayState.INTENTIONALLY_SKIPPED)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stateLabel, style = MaterialTheme.typography.labelSmall, color = stateColor)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Daily Plan, Priorities, Time Blocks & Focus Sessions
            item(key = "day_plan_and_focus") {
                val top3 = selTasks.filter { it.isTopThree }
                val generalTasks = selTasks.filter { !it.isTopThree }
                ExecutingCard {
                    Text("DAILY PLAN & FOCUS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (selTasks.isEmpty() && selBlocks.isEmpty() && selFocus.isEmpty()) {
                        Text(
                            text = if (isFutureDate) "No priorities or time blocks scheduled for this upcoming date yet."
                            else "No priorities, time blocks, or focus sessions recorded on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (top3.isNotEmpty()) {
                                Text("Top Priorities", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                top3.forEach { t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !isFutureDate) {
                                                haptics.habitCheck(!t.isCompleted)
                                                onToggleTask(t)
                                            }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (t.isCompleted) "✓" else "○",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (t.isCompleted) colors.success else colors.accent
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = t.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDecoration = if (t.isCompleted) TextDecoration.LineThrough else null
                                            ),
                                            color = if (t.isCompleted) colors.textTertiary else colors.textPrimary
                                        )
                                    }
                                }
                            }
                            if (generalTasks.isNotEmpty()) {
                                Text("Planned Tasks", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                generalTasks.forEach { t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !isFutureDate) {
                                                haptics.habitCheck(!t.isCompleted)
                                                onToggleTask(t)
                                            }
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (t.isCompleted) "✓" else "○",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (t.isCompleted) colors.success else colors.textTertiary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = t.title,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDecoration = if (t.isCompleted) TextDecoration.LineThrough else null
                                            ),
                                            color = if (t.isCompleted) colors.textTertiary else colors.textPrimary
                                        )
                                    }
                                }
                            }
                            if (selBlocks.isNotEmpty()) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 2.dp))
                                Text("Time Blocks", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                selBlocks.forEach { b ->
                                    Text(
                                        text = "▣ %02d:%02d–%02d:%02d · ${b.title}".format(
                                            b.startMinutes / 60, b.startMinutes % 60, b.endMinutes / 60, b.endMinutes % 60
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                            if (selFocus.isNotEmpty()) {
                                ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 2.dp))
                                Text("Focus Sessions", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                selFocus.forEach { f ->
                                    val mins = (f.elapsedSeconds / 60).coerceAtLeast(1)
                                    Text(
                                        text = "● ${f.label.ifBlank { f.mode.name }} · ${mins} min${if (f.completed) " (Completed)" else ""}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (f.completed) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Personal Trackers (explicit recorded vs not recorded — NEVER zero)
            item(key = "day_trackers") {
                ExecutingCard {
                    Text("PERSONAL TRACKER", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (enabledTrackers.isEmpty()) {
                        Text("No trackers enabled.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            enabledTrackers.forEach { tracker ->
                                val log = selTrackerLogs[tracker.id]
                                val valueText = if (log == null) {
                                    "Not recorded"
                                } else {
                                    val numTxt = if (log.value % 1.0 == 0.0) log.value.toInt().toString()
                                    else String.format("%.1f", log.value)
                                    if (tracker.unit.isNotBlank()) "$numTxt ${tracker.unit}" else numTxt
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tracker.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = if (log != null) colors.accent else colors.textTertiary
                                        )
                                    }
                                    if (!isFutureDate) {
                                        IconButton(
                                            onClick = {
                                                haptics.buttonPress()
                                                trackerEdit = tracker
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit tracker record", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        if (log != null) {
                                            IconButton(
                                                onClick = {
                                                    haptics.destructiveAction()
                                                    onDeleteTrackerLog(tracker.id, selIso)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear tracker record", tint = colors.danger, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Journal & Daily Debrief (respecting App Lock privacy)
            item(key = "day_journal") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("JOURNAL & DEBRIEF", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text(
                            text = "Open Journal",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable {
                                    haptics.buttonPress()
                                    onOpenJournal()
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (selJournals.isEmpty()) {
                        Text("No journal or debrief entries recorded on this date.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else if (appLockEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${selJournals.size} private reflection${if (selJournals.size == 1) "" else "s"} recorded (protected by App Lock).",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceRecessed)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = (if (entry.isDailyDebrief) "Daily Debrief" else entry.title.ifBlank { entry.style.displayName }),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    numericHabitEdit?.let { habit ->
        val selIso = selectedDate.toString()
        val cur = logsByDate[selIso].orEmpty().firstOrNull { it.habitId == habit.id }?.recordedValue ?: 0.0
        NumericHabitLogDialog(
            habit = habit,
            currentValue = cur,
            onDismiss = { numericHabitEdit = null },
            onSave = { v ->
                haptics.saveSuccess()
                onLogHabitValue(habit, selIso, v)
                numericHabitEdit = null
            }
        )
    }

    trackerEdit?.let { tracker ->
        val selIso = selectedDate.toString()
        val cur = trackerLogsByDate[selIso].orEmpty().firstOrNull { it.trackerId == tracker.id }?.value
        var draft by remember(tracker.id, selIso) { mutableStateOf(cur?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { trackerEdit = null },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("${tracker.name} (${selectedDate.format(DateTimeFormatter.ofPattern("d MMM"))})", color = colors.textPrimary) },
            text = {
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = draft.trim().toDoubleOrNull()
                        if (parsed != null) {
                            haptics.saveSuccess()
                            onLogTrackerValue(tracker.id, selIso, parsed.coerceIn(tracker.minScale, tracker.maxScale))
                            trackerEdit = null
                        }
                    },
                    enabled = draft.trim().toDoubleOrNull() != null,
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { trackerEdit = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun OverviewPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textTertiary)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ExecutingTheme.colors.textSecondary)
    }
}

package Com.Evorez.executing.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStats.activeOn
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.MoodLabels
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.core.evorezMonthSummary
import Com.Evorez.executing.core.hasHabitActivity
import Com.Evorez.executing.core.mondayFirstMonthGrid
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.ui.components.BlankLoadingCard
import Com.Evorez.executing.ui.components.EvoButton
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.EvoChipRow
import Com.Evorez.executing.ui.components.MonthPickerPopover
import Com.Evorez.executing.ui.components.SectionTitle
import Com.Evorez.executing.ui.components.StatTile
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class CalendarDayFilter(val label: String) {
    ALL("All"),
    HABITS("Habits"),
    DONE("Kya kiya / Done"),
    NOT_DONE("Kya nahi / Not done"),
    JOURNAL("Journal"),
}

@Composable
fun CalendarScreen(
    container: AppContainer,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val today = remember { LocalDate.now() }
    val grid = remember(month) { mondayFirstMonthGrid(month) }
    val habitsState = dao.observeHabits().collectAsLoadState()
    val settingsState = container.settings.settings.collectAsLoadState()
    val logsState = remember(month) {
        dao.observeHabitLogs(grid.first().toEpochDay(), grid.last().toEpochDay())
    }.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val settingsReady = settingsState.readyState()
    if (habitsReady == null || logsReady == null || settingsReady == null) {
        Column(
            modifier
                .fillMaxSize()
                .padding(
                    start = EvoTokens.ScreenPadding,
                    end = EvoTokens.ScreenPadding,
                    top = EvoTokens.Space8,
                    bottom = EvoTokens.ScrollEndClearance,
                ),
        ) {
            CalendarMonthBar(month = month, onMonthChange = onMonthChange, onToday = { onMonthChange(YearMonth.from(today)) })
            Spacer(Modifier.height(EvoTokens.CardGap))
            BlankLoadingCard()
        }
        return
    }
    val habits = habitsReady.value
    val logs = logsReady.value
    val trackerSettings = settingsReady.value
    val doneByDay = remember(logs) { HabitStats.doneIdsByDay(logs) }
    val summary = remember(habits, logs, month, today) {
        evorezMonthSummary(habits, logs, month, today)
    }
    var selectedDate by rememberSaveable { mutableStateOf(today) }
    var filter by rememberSaveable { mutableStateOf(CalendarDayFilter.ALL.ordinal) }
    val selectedEpoch = selectedDate.toEpochDay()
    val note = dao.observeNote(selectedEpoch).collectAsLoadState().readyState()?.value
    val tasks = dao.observeTasks(selectedEpoch).collectAsLoadState().readyState()?.value.orEmpty()
    val blocks = dao.observeTimeBlocks(selectedEpoch).collectAsLoadState().readyState()?.value.orEmpty()
    val tokens = LocalExecutingTokens.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val dayLogs = remember(logs, selectedEpoch) { logs.filter { it.epochDay == selectedEpoch } }
    val logByHabit = remember(dayLogs) { dayLogs.associateBy { it.habitId } }
    val detailHabits = remember(habits, dayLogs, selectedEpoch) {
        val loggedIds = dayLogs.map { it.habitId }.toSet()
        habits
            .filter { it.activeOn(selectedEpoch) || it.id in loggedIds }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    }
    val doneHabits = detailHabits.filter { logByHabit[it.id]?.status == HabitStatus.DONE }
    val notDoneHabits = detailHabits.filter { logByHabit[it.id]?.status != HabitStatus.DONE }
    val moodLabels = remember(trackerSettings.moodLabelsJson) {
        MoodLabels.decode(trackerSettings.moodLabelsJson)
    }
    val moodText = note?.moodScore?.let { score ->
        MoodScale.levelForScore(trackerSettings.moodScale, score, moodLabels)?.let { level ->
            "${level.emoji} ${level.label} (${level.score}/${MoodScale.max(trackerSettings.moodScale)})"
        }
    } ?: "Not logged"
    val waterGlasses = note?.waterGlasses ?: 0
    val waterText = "$waterGlasses / ${trackerSettings.waterGoal} glasses" +
        if (trackerSettings.waterGoal > 0 && waterGlasses >= trackerSettings.waterGoal) {
            " · Goal reached"
        } else {
            ""
        }
    val sleepText = note?.sleepHours?.let { hours ->
        "${trimNumber(hours)} h · Target ${trimNumber(trackerSettings.sleepTarget)} h"
    } ?: "Not logged · Target ${trimNumber(trackerSettings.sleepTarget)} h"
    val dailyIntention = if (trackerSettings.dailyIntentionDay == selectedEpoch) {
        trackerSettings.dailyIntentionText.trim()
    } else {
        ""
    }
    val activeFilter = CalendarDayFilter.entries[filter]

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EvoTokens.ScreenPadding,
            end = EvoTokens.ScreenPadding,
            top = EvoTokens.Space8,
            bottom = EvoTokens.ScrollEndClearance + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(EvoTokens.CardGap),
    ) {
        item(key = "calendar-month-bar") {
            CalendarMonthBar(
                month = month,
                onMonthChange = onMonthChange,
                onToday = {
                    selectedDate = today
                    onMonthChange(YearMonth.from(today))
                },
            )
        }
        item(key = "calendar-grid") {
            EvoCard(contentPadding = 6.dp) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth()) {
                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                            Text(
                                label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    grid.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                val inMonth = YearMonth.from(day) == month
                                val active = hasHabitActivity(habits, doneByDay, day.toEpochDay())
                                CalendarDayCell(
                                    date = day,
                                    inMonth = inMonth,
                                    activity = active,
                                    selected = day == selectedDate,
                                    today = day == today,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        selectedDate = day
                                        scope.launch {
                                            // Bring the complete day record into view;
                                            // month browsing and Planner navigation stay separate.
                                            listState.animateScrollToItem(3)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "calendar-day-filters") {
            EvoChipRow(
                options = CalendarDayFilter.entries.map { it.label },
                selectedIndex = filter,
                onSelect = { filter = it },
                geometryPrefix = "calendar-filter",
            )
        }
        item(key = "calendar-day-details") {
            DayDetailsCard(
                date = selectedDate,
                isToday = selectedDate == today,
                filter = activeFilter,
                mood = moodText,
                water = waterText,
                sleep = sleepText,
                doneHabits = doneHabits,
                notDoneHabits = notDoneHabits,
                logByHabit = logByHabit,
                tasks = tasks,
                blocks = blocks,
                noteText = note?.notesText.orEmpty(),
                intention = dailyIntention,
                onOpenPlanner = { onDaySelected(selectedDate) },
                onCycleHabit = { habit ->
                    scope.launch { container.repository.cycleHabitLog(habit, selectedEpoch) }
                },
                onSaveJournal = { text ->
                    scope.launch { container.repository.setNoteText(selectedEpoch, text) }
                },
            )
        }
        if (activeFilter == CalendarDayFilter.ALL) {
            item(key = "calendar-summary") {
                Column(Modifier.fillMaxWidth()) {
                    SectionTitle("Monthly Summary")
                    Spacer(Modifier.height(EvoTokens.Space8))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                        StatTile(
                            value = "${summary.completionPercent}%",
                            caption = "Completion",
                            icon = LucideIcons.ChartNoAxesColumnIncreasing,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = "${summary.bestStreak}",
                            caption = "Best Streak",
                            icon = LucideIcons.Flame,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = "${summary.activeHabitsThisMonth}",
                            caption = "Active This Month",
                            icon = LucideIcons.ListChecks,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item(key = "calendar-legend") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).background(tokens.success, CircleShape))
                    Spacer(Modifier.size(7.dp))
                    Text(
                        "Activity logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                    Spacer(Modifier.size(16.dp))
                    Box(
                        Modifier
                            .size(13.dp)
                            .background(tokens.accent, RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.size(7.dp))
                    Text(
                        "Selected day",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDetailsCard(
    date: LocalDate,
    isToday: Boolean,
    filter: CalendarDayFilter,
    mood: String,
    water: String,
    sleep: String,
    doneHabits: List<HabitEntity>,
    notDoneHabits: List<HabitEntity>,
    logByHabit: Map<Long, HabitLogEntity>,
    tasks: List<DailyTaskEntity>,
    blocks: List<DailyTimeBlockEntity>,
    noteText: String,
    intention: String,
    onOpenPlanner: () -> Unit,
    onCycleHabit: (HabitEntity) -> Unit,
    onSaveJournal: (String) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val formatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH) }
    var journalText by rememberSaveable(date, noteText) { mutableStateOf(noteText) }
    val showHabits = filter == CalendarDayFilter.ALL || filter == CalendarDayFilter.HABITS ||
        filter == CalendarDayFilter.DONE || filter == CalendarDayFilter.NOT_DONE
    val showJournal = filter == CalendarDayFilter.ALL || filter == CalendarDayFilter.JOURNAL
    val showTrackers = filter == CalendarDayFilter.ALL || filter == CalendarDayFilter.JOURNAL
    val showPlan = filter == CalendarDayFilter.ALL
    val doneRows = when (filter) {
        CalendarDayFilter.NOT_DONE -> emptyList()
        CalendarDayFilter.DONE -> doneHabits
        else -> if (filter == CalendarDayFilter.JOURNAL) emptyList() else doneHabits
    }
    val notDoneRows = when (filter) {
        CalendarDayFilter.DONE -> emptyList()
        CalendarDayFilter.NOT_DONE -> notDoneHabits
        else -> if (filter == CalendarDayFilter.JOURNAL) emptyList() else notDoneHabits
    }

    EvoCard(modifier = Modifier.evoGeometry("calendar-day-details")) {
        Column(
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Complete details for ${formatter.format(date)}" },
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isToday) "Today's details" else "Day details",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatter.format(date),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                TextButton(onClick = onOpenPlanner) {
                    Text("Open in Planner", color = tokens.accentText, maxLines = 1)
                }
            }
            Spacer(Modifier.height(12.dp))

            if (showTrackers) {
                SectionTitle("Mood, Water & Sleep")
                Spacer(Modifier.height(8.dp))
                DayInfoRow("Mood", mood)
                DayInfoRow("Water", water)
                DayInfoRow("Sleep", sleep)
                Spacer(Modifier.height(14.dp))
            }

            if (showHabits) {
                SectionTitle(
                    when (filter) {
                        CalendarDayFilter.DONE -> "Kya kiya · Done"
                        CalendarDayFilter.NOT_DONE -> "Kya nahi · Not done"
                        else -> "Habits"
                    },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${doneHabits.size} done · ${notDoneHabits.size} not done · ${doneHabits.size + notDoneHabits.size} tracked",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                if (doneRows.isEmpty() && notDoneRows.isEmpty()) {
                    Text(
                        "No habits match this filter for the selected day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                    )
                } else {
                    doneRows.forEach { habit ->
                        DayHabitRow(
                            habit = habit,
                            log = logByHabit[habit.id],
                            done = true,
                            onClick = { onCycleHabit(habit) },
                        )
                    }
                    notDoneRows.forEach { habit ->
                        DayHabitRow(
                            habit = habit,
                            log = logByHabit[habit.id],
                            done = false,
                            onClick = { onCycleHabit(habit) },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            if (showPlan) {
                if (intention.isNotBlank()) {
                    SectionTitle("Daily Intention")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        intention,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textPrimary,
                    )
                    Spacer(Modifier.height(14.dp))
                }
                SectionTitle("Plan & Tasks")
                Spacer(Modifier.height(8.dp))
                if (blocks.isEmpty() && tasks.isEmpty()) {
                    Text(
                        "No time blocks or tasks were planned.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textMuted,
                    )
                } else {
                    blocks.forEach { block ->
                        DayInfoRow(
                            "${block.startTime}–${block.endTime}",
                            block.title + if (block.isCompleted) " · Done" else " · Not done",
                        )
                    }
                    tasks.forEach { task ->
                        DayInfoRow(
                            if (task.slotType in TaskSlot.TOP3) "Top 3" else "Task",
                            task.title + if (task.isCompleted) " · Done" else " · Not done",
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            if (showJournal) {
                SectionTitle("Journal")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = journalText,
                    onValueChange = { journalText = it },
                    label = { Text("What happened today?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                EvoButton(
                    text = "Save journal",
                    onClick = { onSaveJournal(journalText) },
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (noteText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Saved entry: $noteText",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayInfoRow(label: String, value: String) {
    val tokens = LocalExecutingTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier.weight(0.42f),
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            modifier = Modifier.weight(0.58f),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun DayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    done: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(EvoTokens.ControlRadius))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(if (done) tokens.success.copy(alpha = 0.18f) else tokens.danger.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (done) "✓" else "×",
                color = if (done) tokens.success else tokens.danger,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${habit.icon} ${habit.title}",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    done && !log?.shortValue.isNullOrBlank() -> "Kya kiya · ${log?.shortValue}"
                    done -> "Kya kiya · Completed"
                    log?.status == HabitStatus.MISSED -> "Kya nahi · Marked not done"
                    else -> "Kya nahi · Not marked"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (done) tokens.success else tokens.textMuted,
            )
        }
        if (done) {
            Text(
                "DONE",
                fontFamily = LocalNumericFontFamily.current,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.success,
            )
        } else {
            Text(
                "NOT DONE",
                fontFamily = LocalNumericFontFamily.current,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.danger,
            )
        }
    }
}

@Composable
private fun CalendarMonthBar(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onToday: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(contentPadding = 4.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Previous month", tint = tokens.textPrimary)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                MonthPickerPopover(month = month, onMonthSelected = onMonthChange)
            }
            IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
                Icon(LucideIcons.ChevronRight, contentDescription = "Next month", tint = tokens.textPrimary)
            }
            TextButton(onClick = onToday, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Today", color = tokens.accentText)
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    inMonth: Boolean,
    activity: Boolean,
    selected: Boolean,
    today: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val description = buildString {
        append(DateLedger.formatDate(date))
        if (today) append(", today")
        if (!inMonth) append(", outside this month")
        append(if (activity) ", activity logged" else ", no activity")
        if (selected) append(", selected")
    }
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(EvoTokens.ControlRadius))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .background(
                    if (selected) tokens.accent else Color.Transparent,
                    RoundedCornerShape(EvoTokens.ControlRadius),
                )
                .then(
                    if (today && !selected) {
                        Modifier.border(1.dp, tokens.accentText, RoundedCornerShape(EvoTokens.ControlRadius))
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = LocalNumericFontFamily.current,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    selected -> tokens.onAccent
                    inMonth -> tokens.textPrimary
                    else -> tokens.textMuted.copy(alpha = 0.55f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(5.dp)
                .background(
                    if (activity) tokens.success else Color.Transparent,
                    CircleShape,
                ),
        )
    }
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

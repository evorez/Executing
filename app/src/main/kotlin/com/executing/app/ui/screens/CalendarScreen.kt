package com.executing.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitStats
import com.executing.app.core.HabitStatus
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.evorezMonthSummary
import com.executing.app.core.hasHabitActivity
import com.executing.app.core.mondayFirstMonthGrid
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.DailyTaskEntity
import com.executing.app.data.HabitEntity
import com.executing.app.data.HabitLogEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.Chip
import com.executing.app.ui.components.DebouncedTextField
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.MonthPickerPopover
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.components.StatTile
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.readyState
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private enum class CalendarDayFilter(val label: String) {
    ALL("All"),
    HABITS("Habits"),
    DONE("Kya kiya / Done"),
    NOT_DONE("Kya nahi / Not done"),
    BODY("Mood & body"),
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
    val scope = rememberCoroutineScope()
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(month) {
        dao.observeHabitLogs(grid.first().toEpochDay(), grid.last().toEpochDay())
    }.collectAsLoadState()
    var selectedDate by rememberSaveable(month) {
        mutableStateOf(if (YearMonth.from(today) == month) today else month.atDay(1))
    }
    var filterName by rememberSaveable { mutableStateOf(CalendarDayFilter.ALL.name) }
    val selectedEpoch = selectedDate.toEpochDay()
    val noteState = remember(selectedEpoch) {
        dao.observeNote(selectedEpoch)
    }.collectAsLoadState()
    val tasksState = remember(selectedEpoch) {
        dao.observeTasks(selectedEpoch)
    }.collectAsLoadState()
    val settingsState = container.settings.settings.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val tokens = LocalExecutingTokens.current

    if (habitsReady == null || logsReady == null) {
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
            CalendarMonthBar(
                month = month,
                onMonthChange = onMonthChange,
                onToday = {
                    selectedDate = today
                    onMonthChange(YearMonth.from(today))
                },
            )
            Spacer(Modifier.height(EvoTokens.CardGap))
            BlankLoadingCard()
        }
        return
    }

    val habits = habitsReady.value
    val logs = logsReady.value
    val note = noteState.readyState()?.value
    val tasks = tasksState.readyState()?.value.orEmpty()
    val settings = settingsState.readyState()?.value
    val doneByDay = remember(logs) { HabitStats.doneIdsByDay(logs) }
    val summary = remember(habits, logs, month, today) {
        evorezMonthSummary(habits, logs, month, today)
    }
    val filter = CalendarDayFilter.entries.firstOrNull { it.name == filterName }
        ?: CalendarDayFilter.ALL
    val dayLogs = remember(logs, selectedEpoch) {
        logs.filter { it.epochDay == selectedEpoch }
    }
    val dayLogByHabit = remember(dayLogs) {
        dayLogs.associateBy { it.habitId }
    }
    val activeHabits = remember(habits, selectedEpoch) {
        HabitStats.activeHabitsOn(habits, selectedEpoch)
    }
    val doneHabits = remember(activeHabits, dayLogByHabit) {
        activeHabits.filter { dayLogByHabit[it.id]?.status == HabitStatus.DONE }
    }
    val notDoneHabits = remember(activeHabits, dayLogByHabit) {
        activeHabits.filterNot { dayLogByHabit[it.id]?.status == HabitStatus.DONE }
    }
    val visibleHabits = when (filter) {
        CalendarDayFilter.DONE -> doneHabits
        CalendarDayFilter.NOT_DONE -> notDoneHabits
        else -> activeHabits
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EvoTokens.ScreenPadding,
            end = EvoTokens.ScreenPadding,
            top = EvoTokens.Space8,
            bottom = EvoTokens.ScrollEndClearance,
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
                                val selected = day == selectedDate
                                CalendarDayCell(
                                    date = day,
                                    inMonth = inMonth,
                                    activity = active,
                                    selected = selected,
                                    today = day == today,
                                    modifier = Modifier
                                        .weight(1f)
                                        .evoGeometry("calendar-day-${day.toEpochDay()}"),
                                    onClick = { selectedDate = day },
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "calendar-day-details") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .evoGeometry("calendar-day-detail"),
                verticalArrangement = Arrangement.spacedBy(EvoTokens.CardGap),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (selectedDate == today) "Today" else DateLedger.formatDate(selectedDate),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.textPrimary,
                        )
                        Text(
                            "${doneHabits.size} done · ${notDoneHabits.size} not done · ${activeHabits.size} active habits",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                    TextButton(
                        onClick = { onDaySelected(selectedDate) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Open Planner", color = tokens.accentText, maxLines = 1)
                    }
                }
                CalendarFilterRow(
                    selected = filter,
                    onSelect = { filterName = it.name },
                )
                if (filter == CalendarDayFilter.ALL ||
                    filter == CalendarDayFilter.HABITS ||
                    filter == CalendarDayFilter.DONE ||
                    filter == CalendarDayFilter.NOT_DONE
                ) {
                    DayHabitsCard(
                        filter = filter,
                        habits = visibleHabits,
                        logByHabit = dayLogByHabit,
                        doneCount = doneHabits.size,
                        activeCount = activeHabits.size,
                    )
                }
                if (filter == CalendarDayFilter.ALL || filter == CalendarDayFilter.BODY) {
                    DayBodyCard(note = note, settings = settings)
                    DayTasksCard(tasks = tasks)
                }
                if (filter == CalendarDayFilter.ALL || filter == CalendarDayFilter.JOURNAL) {
                    DayJournalCard(
                        date = selectedDate,
                        note = note,
                        onNoteChange = { text ->
                            scope.launch { container.repository.setNoteText(selectedEpoch, text) }
                        },
                    )
                }
            }
        }
        item(key = "calendar-summary") {
            Column(Modifier.fillMaxWidth()) {
                SectionTitle("Monthly Summary")
                Spacer(Modifier.height(EvoTokens.Space8))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap),
                ) {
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
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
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
                    "Selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CalendarFilterRow(
    selected: CalendarDayFilter,
    onSelect: (CalendarDayFilter) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .evoGeometry("calendar-filters"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CalendarDayFilter.entries.forEach { filter ->
            Box(Modifier.evoGeometry("calendar-filter-${filter.name}")) {
                Chip(
                    text = filter.label,
                    selected = filter == selected,
                    onClick = { onSelect(filter) },
                )
            }
        }
    }
}

@Composable
private fun DayHabitsCard(
    filter: CalendarDayFilter,
    habits: List<HabitEntity>,
    logByHabit: Map<Long, HabitLogEntity>,
    doneCount: Int,
    activeCount: Int,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                when (filter) {
                    CalendarDayFilter.DONE -> "Kya kiya / Done"
                    CalendarDayFilter.NOT_DONE -> "Kya nahi / Not done"
                    else -> "Habits"
                },
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
            )
            Text(
                "$doneCount of $activeCount completed",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            if (habits.isEmpty()) {
                Text(
                    when (filter) {
                        CalendarDayFilter.DONE -> "Nothing was marked done on this day."
                        CalendarDayFilter.NOT_DONE -> "No incomplete active habits on this day."
                        else -> "No active habits on this day."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                )
            } else {
                habits.forEachIndexed { index, habit ->
                    if (index > 0) Spacer(Modifier.height(8.dp))
                    DayHabitRow(habit = habit, log = logByHabit[habit.id])
                }
            }
        }
    }
}

@Composable
private fun DayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
) {
    val tokens = LocalExecutingTokens.current
    val done = log?.status == HabitStatus.DONE
    val missed = log?.status == HabitStatus.MISSED
    val status = when {
        done && !log?.shortValue.isNullOrBlank() -> "Done · ${log?.shortValue}"
        done -> "Done"
        missed -> "Not done"
        else -> "Not logged"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = "${habit.title}, $status"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${habit.icon} ${habit.title}",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            status,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                done -> tokens.success
                missed -> tokens.danger
                else -> tokens.textMuted
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DayBodyCard(
    note: DailyNoteEntity?,
    settings: Settings?,
) {
    val tokens = LocalExecutingTokens.current
    val scale = settings?.moodScale ?: MoodScale.CLEAN_5
    val labels = MoodLabels.decode(settings?.moodLabelsJson ?: MoodLabels.DEFAULT_JSON)
    val mood = note?.moodScore?.let { score ->
        MoodScale.levelForScore(scale, score, labels)?.let { level ->
            "${level.emoji} ${level.label} ($score/${MoodScale.max(scale)})"
        } ?: "$score/${MoodScale.max(scale)}"
    } ?: "Not logged"
    val sleep = note?.sleepHours?.let { hours ->
        if (hours % 1.0 == 0.0) "${hours.toInt()} h" else "$hours h"
    } ?: "Not logged"
    EvoCard(modifier = Modifier.fillMaxWidth().evoGeometry("calendar-day-body")) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Mood, water & sleep",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(10.dp))
            DayInfoRow(label = "Mood", value = mood)
            DayInfoRow(
                label = "Water",
                value = "${note?.waterGlasses ?: 0} / ${settings?.waterGoal ?: 8} glasses",
            )
            DayInfoRow(label = "Sleep", value = sleep)
        }
    }
}

@Composable
private fun DayInfoRow(label: String, value: String) {
    val tokens = LocalExecutingTokens.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DayTasksCard(tasks: List<DailyTaskEntity>) {
    val tokens = LocalExecutingTokens.current
    val realTasks = tasks.filter { it.title.isNotBlank() }
    val completed = realTasks.count { it.isCompleted }
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Planner tasks",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
            )
            Text(
                "$completed of ${realTasks.size} completed",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            if (realTasks.isEmpty()) {
                Text(
                    "No planner tasks tracked for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted,
                )
            } else {
                realTasks.forEach { task ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (task.isCompleted) "✓" else "○",
                            color = if (task.isCompleted) tokens.success else tokens.textMuted,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.isCompleted) tokens.textSecondary else tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayJournalCard(
    date: LocalDate,
    note: DailyNoteEntity?,
    onNoteChange: (String) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth().evoGeometry("calendar-journal")) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Journal",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
            )
            Text(
                "${DateLedger.formatShort(date)} · saved automatically",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            if (note?.notesText.isNullOrBlank()) {
                Text(
                    "No journal entry for this day yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textMuted,
                )
                Spacer(Modifier.height(6.dp))
            }
            DebouncedTextField(
                value = note?.notesText.orEmpty(),
                onDebouncedChange = onNoteChange,
                label = "Write about this day…",
                minLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "Journal entry" },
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
                    if (selected) tokens.accent else androidx.compose.ui.graphics.Color.Transparent,
                    RoundedCornerShape(EvoTokens.ControlRadius),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = NumericFont,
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
                    if (activity) tokens.success else androidx.compose.ui.graphics.Color.Transparent,
                    CircleShape,
                ),
        )
    }
}

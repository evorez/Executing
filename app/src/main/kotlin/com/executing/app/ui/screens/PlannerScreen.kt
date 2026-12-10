@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.executing.app.core.BlockColorTag
import com.executing.app.core.DateLedger
import com.executing.app.core.HomeMetrics
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.PresetQuotes
import com.executing.app.core.TaskSlot
import com.executing.app.core.TimeLedger
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.DailyTaskEntity
import com.executing.app.data.DailyTimeBlockEntity
import com.executing.app.data.Settings
import com.executing.app.data.TimeBlockTemplateEntity
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.Chip
import com.executing.app.ui.components.DebouncedTextField
import com.executing.app.ui.components.EmptyHint
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.EvoEmptyTrend
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.EvoCheckbox
import com.executing.app.ui.components.EvoSegmentedControl
import com.executing.app.ui.components.MonthPickerPopover
import com.executing.app.ui.components.ProgressRing
import com.executing.app.ui.components.TimeChip
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.components.monthSwipe
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private enum class PlannerSection(val label: String) {
    MOOD("Mood"),
    PLANNER("Planner"),
    JOURNAL("Journal"),
}

@Composable
fun TodayScreen(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
) {
    val dao = container.database.dao()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val epochDay = date.toEpochDay()
    val today = remember { LocalDate.now() }
    val weekStart = DateLedger.weekStart(date)
    val weekDays = remember(weekStart) { plannerWeekDays(weekStart) }
    val isWeekend = DateLedger.isWeekend(epochDay)

    val settingsState = container.settings.settings.collectAsLoadState()
    val blocksState = remember(epochDay) { dao.observeTimeBlocks(epochDay) }.collectAsLoadState()
    val tasksState = remember(epochDay) { dao.observeTasks(epochDay) }.collectAsLoadState()
    val noteState = remember(epochDay) { dao.observeNote(epochDay) }.collectAsLoadState()
    val templatesState = remember(isWeekend) { dao.observeTemplates(isWeekend) }.collectAsLoadState()
    val habitsState = dao.observeHabits().collectAsLoadState()
    val weekLogsState = remember(weekStart) {
        dao.observeHabitLogs(weekStart.toEpochDay(), weekStart.plusDays(6).toEpochDay())
    }.collectAsLoadState()
    val weekNotesState = remember(weekStart) {
        dao.observeNotesInRange(weekStart.toEpochDay(), weekStart.plusDays(6).toEpochDay())
    }.collectAsLoadState()
    val settingsReady = settingsState.readyState()
    val blocksReady = blocksState.readyState()
    val tasksReady = tasksState.readyState()
    val noteReady = noteState.readyState()
    val templatesReady = templatesState.readyState()
    val habitsReady = habitsState.readyState()
    val weekLogsReady = weekLogsState.readyState()
    val weekNotesReady = weekNotesState.readyState()

    var section by rememberSaveable { mutableStateOf(PlannerSection.PLANNER.ordinal) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showAddBlock by remember { mutableStateOf(false) }
    var blockEditor by remember { mutableStateOf<DailyTimeBlockEntity?>(null) }
    var moodDialogDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000L)
        }
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val loading = settingsReady == null || blocksReady == null || tasksReady == null ||
        noteReady == null || templatesReady == null || habitsReady == null ||
        weekLogsReady == null || weekNotesReady == null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding,
                end = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding,
                top = EvoTokens.Space8,
            ),
    ) {
        PlannerDateNavigator(
            date = date,
            today = today,
            weekDays = weekDays,
            completionForDay = { day ->
                if (habitsReady == null || weekLogsReady == null) {
                    0f
                } else {
                    HomeMetrics.completionForDay(
                        habitsReady.value,
                        weekLogsReady.value,
                        day.toEpochDay(),
                    )
                }
            },
            onDateChange = onDateChange,
        )
        Spacer(Modifier.height(EvoTokens.Space8))
        EvoSegmentedControl(
            options = PlannerSection.entries.map { it.label },
            selectedIndex = section,
            onSelect = { section = it },
            modifier = Modifier.fillMaxWidth().evoGeometry("planner-top"),
        )
        Spacer(Modifier.height(EvoTokens.Space8))
        if (loading) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                BlankLoadingCard()
            }
        } else {
            val settings = settingsReady!!.value
            val blocks = blocksReady!!.value
            val tasks = tasksReady!!.value
            val note = noteReady!!.value
            val templates = templatesReady!!.value
            val weekNotes = weekNotesReady!!.value
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when (PlannerSection.entries[section]) {
                    PlannerSection.MOOD -> MoodContent(
                        date = date,
                        today = today,
                        weekStart = weekStart,
                        settings = settings,
                        note = note,
                        weekNotes = weekNotes,
                        onMood = { day, score ->
                            scope.launch { container.repository.setMood(day, score) }
                        },
                        onSleep = { hours ->
                            scope.launch { container.repository.setSleepHours(epochDay, hours) }
                        },
                        onWater = {
                            scope.launch { container.repository.incrementWater(epochDay) }
                        },
                        onChartDayTap = { day -> moodDialogDay = day },
                    )

                    PlannerSection.PLANNER -> PlannerContent(
                        date = date,
                        today = today,
                        now = now,
                        blocks = blocks,
                        tasks = tasks,
                        isWeekend = isWeekend,
                        onLoadTemplate = {
                            scope.launch {
                                val loaded = container.repository.loadTemplateForDay(epochDay)
                                toast(
                                    if (loaded) {
                                        "Template loaded into this empty day."
                                    } else {
                                        "This day already has blocks; nothing was overwritten."
                                    },
                                )
                            }
                        },
                        onSaveTemplate = {
                            scope.launch {
                                container.repository.saveTodayAsTemplate(epochDay)
                                toast("${if (isWeekend) "Weekend" else "Weekday"} template saved.")
                            }
                        },
                        onEditTemplate = { showTemplateEditor = true },
                        onAddBlock = { showAddBlock = true },
                        onEditBlock = { blockEditor = it },
                        onToggleBlock = { block ->
                            scope.launch { container.repository.toggleTimeBlock(block) }
                        },
                        onTop3Change = { slot, text ->
                            scope.launch { container.repository.setTop3Task(epochDay, slot, text) }
                        },
                        onToggleTask = { task ->
                            scope.launch { container.repository.toggleTask(task) }
                        },
                        onDeleteTask = { task ->
                            scope.launch { container.repository.deleteTask(task) }
                        },
                        onMoveTask = { first, second ->
                            scope.launch { swapTaskOrder(container, first, second) }
                        },
                        onAddOtherTask = { title ->
                            scope.launch { container.repository.addOtherTask(epochDay, title) }
                        },
                        onRollOver = {
                            scope.launch {
                                val count = container.repository.rolloverTasksFromYesterday(epochDay)
                                toast(
                                    if (count == 0) {
                                        "No unfinished tasks to roll over."
                                    } else {
                                        "Rolled over $count unfinished task${if (count == 1) "" else "s"}."
                                    },
                                )
                            }
                        },
                    )

                    PlannerSection.JOURNAL -> JournalContent(
                        settings = settings,
                        note = note,
                        onNotesChange = { text ->
                            scope.launch { container.repository.setNoteText(epochDay, text) }
                        },
                        onSaveMantra = { quote ->
                            scope.launch { container.settings.setQuoteText(quote) }
                        },
                    )
                }
            }
        }
    }

    if (showTemplateEditor) {
        TemplateEditorDialog(
            isWeekend = isWeekend,
            templates = templatesReady?.value.orEmpty(),
            onDismiss = { showTemplateEditor = false },
            onSave = { rows ->
                scope.launch { container.repository.saveTemplateRows(isWeekend, rows) }
                showTemplateEditor = false
                toast("${if (isWeekend) "Weekend" else "Weekday"} template updated.")
            },
        )
    }
    if (showAddBlock || blockEditor != null) {
        TimeBlockEditorDialog(
            initial = blockEditor,
            epochDay = epochDay,
            sortOrder = (blocksReady?.value?.maxOfOrNull { it.sortOrder } ?: -1) + 1,
            onDismiss = {
                showAddBlock = false
                blockEditor = null
            },
            onSave = { block ->
                scope.launch { container.repository.saveTimeBlock(block) }
                showAddBlock = false
                blockEditor = null
            },
            onDelete = { block ->
                scope.launch { container.repository.deleteTimeBlock(block) }
                showAddBlock = false
                blockEditor = null
            },
        )
    }
    moodDialogDay?.let { day ->
        val settings = settingsReady?.value
        val levels = if (settings == null) {
            emptyList()
        } else {
            MoodScale.levels(settings.moodScale, MoodLabels.decode(settings.moodLabelsJson))
        }
        val current = weekNotesReady?.value
            ?.firstOrNull { it.epochDay == day }?.moodScore
        MoodPickerDialog(
            day = DateLedger.fromEpochDay(day),
            levels = levels,
            current = current,
            onDismiss = { moodDialogDay = null },
            onSave = { score ->
                scope.launch { container.repository.setMood(day, score) }
                moodDialogDay = null
            },
        )
    }
}

@Composable
private fun PlannerDateNavigator(
    date: LocalDate,
    today: LocalDate,
    weekDays: List<LocalDate>,
    completionForDay: (LocalDate) -> Float,
    onDateChange: (LocalDate) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val month = YearMonth.from(date)
    EvoCard(
        modifier = Modifier
            .fillMaxWidth()
            .monthSwipe(month) { selected ->
                onDateChange(
                    selected.atDay(date.dayOfMonth.coerceAtMost(selected.lengthOfMonth())),
                )
            },
        contentPadding = 8.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDateChange(date.minusDays(1)) }) {
                    Icon(
                        LucideIcons.ChevronLeft,
                        contentDescription = "Previous day",
                        tint = tokens.textPrimary,
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    MonthPickerPopover(
                        month = month,
                        onMonthSelected = { selected ->
                            onDateChange(
                                selected.atDay(date.dayOfMonth.coerceAtMost(selected.lengthOfMonth())),
                            )
                        },
                    )
                }
                IconButton(onClick = { onDateChange(date.plusDays(1)) }) {
                    Icon(
                        LucideIcons.ChevronRight,
                        contentDescription = "Next day",
                        tint = tokens.textPrimary,
                    )
                }
                TextButton(
                    onClick = { onDateChange(today) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Today", color = tokens.accentText, maxLines = 1)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth()) {
                weekDays.forEach { day ->
                    val selected = day == date
                    val isToday = day == today
                    val progress = completionForDay(day)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 62.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onDateChange(day) }
                            .semantics {
                                contentDescription = buildString {
                                    append(DateLedger.formatDate(day))
                                    if (isToday) append(", today")
                                    if (selected) append(", selected")
                                    append(", ${(progress * 100).roundToInt()} percent complete")
                                }
                            }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                selected || isToday -> tokens.accentText
                                else -> tokens.textSecondary
                            },
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(contentAlignment = Alignment.Center) {
                            if (selected) {
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .background(tokens.accent, CircleShape),
                                )
                            }
                            ProgressRing(
                                progress = progress,
                                diameter = 34.dp,
                                strokeWidth = 2.dp,
                            ) {
                                Text(
                                    day.dayOfMonth.toString(),
                                    fontFamily = NumericFont,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) tokens.onAccent else tokens.textPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodContent(
    date: LocalDate,
    today: LocalDate,
    weekStart: LocalDate,
    settings: Settings,
    note: DailyNoteEntity?,
    weekNotes: List<DailyNoteEntity>,
    onMood: (Long, Int?) -> Unit,
    onSleep: (Double?) -> Unit,
    onWater: () -> Unit,
    onChartDayTap: (Long) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val labels = remember(settings.moodLabelsJson) { MoodLabels.decode(settings.moodLabelsJson) }
    val levels = remember(settings.moodScale, labels) { MoodScale.levels(settings.moodScale, labels) }
    val maxScore = MoodScale.max(settings.moodScale)
    val selectedScore = note?.moodScore
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = EvoTokens.ScrollEndClearance),
    ) {
        EvoCard {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Mood this week",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Text(
                    "Monday to Sunday · tap a day to log or update",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                MoodWeekChart(
                    weekStart = weekStart,
                    weekNotes = weekNotes,
                    levels = levels,
                    maxScore = maxScore,
                    onDayTap = onChartDayTap,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        EvoCard {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (date == today) "Today's mood" else "Mood · ${DateLedger.formatShort(date)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Compact MoodScale labels use your saved scale and labels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                levels.chunked(3).forEach { rowLevels ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowLevels.forEach { level ->
                            MoodLevelButton(
                                level = level,
                                selected = selectedScore == level.score,
                                onClick = { onMood(date.toEpochDay(), level.score) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - rowLevels.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (selectedScore != null) {
                    TextButton(
                        onClick = { onMood(date.toEpochDay(), null) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Clear mood", color = tokens.textSecondary)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SleepWaterStrip(
            note = note,
            settings = settings,
            onSleep = onSleep,
            onWater = onWater,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MoodWeekChart(
    weekStart: LocalDate,
    weekNotes: List<DailyNoteEntity>,
    levels: List<MoodScale.Level>,
    maxScore: Int,
    onDayTap: (Long) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val points = remember(weekStart, weekNotes, maxScore) {
        moodChartPoints(weekStart, weekNotes, maxScore)
    }
    val days = remember(weekStart) { plannerWeekDays(weekStart) }
    if (points.isEmpty()) {
        EvoEmptyTrend(geometryId = "planner-mood-empty")
        return
    }
    val chartHeight = 176.dp
    Row(Modifier.fillMaxWidth().evoGeometry("planner-mood-chart")) {
        Column(Modifier.width(32.dp).height(chartHeight)) {
            levels.forEach { level ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .semantics {
                            contentDescription = "${level.score}, ${level.label}"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(level.emoji, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth().height(chartHeight)) {
                Canvas(Modifier.fillMaxSize()) {
                    val rows = maxScore.coerceAtLeast(1)
                    for (row in 0..rows) {
                        val y = size.height * row / rows
                        drawLine(
                            color = tokens.hairline,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    for (column in 0..7) {
                        val x = size.width * column / 7f
                        drawLine(
                            color = tokens.hairline.copy(alpha = 0.55f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    val chartPoints = points.map { point ->
                        Offset(
                            x = (point.dayIndex + 0.5f) / 7f * size.width,
                            y = (maxScore - point.score + 0.5f) / maxScore * size.height,
                        )
                    }
                    if (chartPoints.size >= 2) {
                        val line = smoothPath(chartPoints)
                        val area = Path().apply {
                            addPath(line)
                            lineTo(chartPoints.last().x, size.height)
                            lineTo(chartPoints.first().x, size.height)
                            close()
                        }
                        drawPath(
                            path = area,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    tokens.accent.copy(alpha = 0.30f),
                                    tokens.accent.copy(alpha = 0.02f),
                                ),
                            ),
                        )
                        drawPath(
                            path = line,
                            color = tokens.accentText,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    chartPoints.forEach { point ->
                        drawCircle(
                            color = tokens.cardElevated,
                            radius = 4.5.dp.toPx(),
                            center = point,
                        )
                        drawCircle(
                            color = tokens.accentText,
                            radius = 3.dp.toPx(),
                            center = point,
                        )
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    days.forEach { day ->
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(role = Role.Button) { onDayTap(day.toEpochDay()) }
                                .semantics {
                                    contentDescription = "Log mood for ${DateLedger.formatDate(day)}"
                                },
                        )
                    }
                }
                if (points.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No mood logged this week",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                days.forEach { day ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable(role = Role.Button) { onDayTap(day.toEpochDay()) }
                            .heightIn(min = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                            maxLines = 1,
                        )
                        Text(
                            day.dayOfMonth.toString(),
                            fontFamily = NumericFont,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun smoothPath(points: List<Offset>): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (index in 1 until points.size) {
        val previous = points[index - 1]
        val current = points[index]
        val midX = (previous.x + current.x) / 2f
        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
    }
}

@Composable
private fun MoodLevelButton(
    level: MoodScale.Level,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .background(
                if (selected) tokens.accent.copy(alpha = 0.18f) else tokens.cardElevated,
                RoundedCornerShape(12.dp),
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) tokens.accentText else tokens.hairline,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${level.score}, ${level.label}${if (selected) ", selected" else ""}"
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(level.emoji, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(
            level.score.toString(),
            fontFamily = NumericFont,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.accentText else tokens.textPrimary,
            maxLines = 1,
        )
        Text(
            level.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) tokens.accentText else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
        )
    }
}

@Composable
private fun SleepWaterStrip(
    note: DailyNoteEntity?,
    settings: Settings,
    onSleep: (Double?) -> Unit,
    onWater: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SLEEP",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
                Text(
                    formatHours(note?.sleepHours),
                    fontFamily = NumericFont,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary,
                )
                Row {
                    TextButton(
                        onClick = {
                            onSleep(((note?.sleepHours ?: 0.0) - 0.5).coerceIn(0.0, 14.0))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("−0.5h", color = tokens.textSecondary, maxLines = 1)
                    }
                    TextButton(
                        onClick = {
                            onSleep(((note?.sleepHours ?: 0.0) + 0.5).coerceIn(0.0, 14.0))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("+0.5h", color = tokens.accentText, maxLines = 1)
                    }
                }
            }
            Box(
                Modifier
                    .width(1.dp)
                    .height(76.dp)
                    .background(tokens.hairline),
            )
            Spacer(Modifier.width(EvoTokens.Space16))
            Column(Modifier.weight(1f)) {
                Text(
                    "WATER",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary,
                )
                Text(
                    "${note?.waterGlasses ?: 0} / ${settings.waterGoal}",
                    fontFamily = NumericFont,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.textPrimary,
                )
                Button(
                    onClick = onWater,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("+1 glass", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PlannerContent(
    date: LocalDate,
    today: LocalDate,
    now: LocalTime,
    blocks: List<DailyTimeBlockEntity>,
    tasks: List<DailyTaskEntity>,
    isWeekend: Boolean,
    onLoadTemplate: () -> Unit,
    onSaveTemplate: () -> Unit,
    onEditTemplate: () -> Unit,
    onAddBlock: () -> Unit,
    onEditBlock: (DailyTimeBlockEntity) -> Unit,
    onToggleBlock: (DailyTimeBlockEntity) -> Unit,
    onTop3Change: (String, String) -> Unit,
    onToggleTask: (DailyTaskEntity) -> Unit,
    onDeleteTask: (DailyTaskEntity) -> Unit,
    onMoveTask: (DailyTaskEntity, DailyTaskEntity) -> Unit,
    onAddOtherTask: (String) -> Unit,
    onRollOver: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        EvoCard {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Time blocks",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Text(
                    "${if (isWeekend) "Weekend" else "Weekday"} · tap a block to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(
                        text = "Load template",
                        onClick = onLoadTemplate,
                        modifier = Modifier.weight(1f),
                    )
                    Chip(
                        text = "Save template",
                        onClick = onSaveTemplate,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(
                        text = "Edit ${if (isWeekend) "weekend" else "weekday"}",
                        onClick = onEditTemplate,
                        modifier = Modifier.weight(1f),
                    )
                    Chip(
                        text = "+ Add block",
                        onClick = onAddBlock,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (blocks.isEmpty()) {
            EmptyState(
                title = "No time blocks yet",
                body = "Load the editable template or add a custom block to shape this day.",
                icon = LucideIcons.CalendarDays,
                actions = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(
                            text = "Load template",
                            onClick = onLoadTemplate,
                            modifier = Modifier.weight(1f),
                        )
                        Chip(
                            text = "+ Add block",
                            onClick = onAddBlock,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            )
        } else {
            blocks.forEach { block ->
                PlannerBlockRow(
                    block = block,
                    now = date == today && TimeLedger.isNowInBlock(now, block.startTime, block.endTime),
                    onToggle = { onToggleBlock(block) },
                    onEdit = { onEditBlock(block) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        TopThreeCard(
            tasks = tasks,
            onTop3Change = onTop3Change,
            onToggleTask = onToggleTask,
        )
        Spacer(Modifier.height(12.dp))
        OtherTasksCard(
            tasks = tasks,
            onToggleTask = onToggleTask,
            onDeleteTask = onDeleteTask,
            onMoveTask = onMoveTask,
            onAddOtherTask = onAddOtherTask,
            onRollOver = onRollOver,
        )
        Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("planner-end"))
    }
}

@Composable
private fun PlannerBlockRow(
    block: DailyTimeBlockEntity,
    now: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val shape = RoundedCornerShape(EvoTokens.CardRadius)
    val tag = BlockColorTag.from(block.colorTag)
    val duration = plannerBlockDuration(block.startTime, block.endTime)
    val subtitle = buildString {
        append(tag.label.substringBefore(" /"))
        if (duration != null) append(" · $duration")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(tokens.card, shape)
            .border(
                width = if (now) 1.5.dp else 1.dp,
                color = if (now) tokens.accent else tokens.hairline,
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onEdit)
            .padding(end = EvoTokens.CardGap, top = EvoTokens.Space4, bottom = EvoTokens.Space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EvoCheckbox(
            checked = block.isCompleted,
            onCheckedChange = { onToggle() },
            label = "${block.title} completed",
        )
        Box(
            Modifier
                .size(8.dp)
                .background(mutedBlockColor(tag), CircleShape),
        )
        Spacer(Modifier.width(EvoTokens.Space8))
        Column(Modifier.weight(1f)) {
            Text(
                block.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (block.isCompleted) tokens.textSecondary else tokens.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (now) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "NOW",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        TimeChip(text = TimeLedger.formatRange(block.startTime, block.endTime))
    }
}

private fun mutedBlockColor(tag: BlockColorTag): Color = when (tag) {
    BlockColorTag.ROUTINE -> EvoTokens.BlockRoutine
    BlockColorTag.PERSONAL -> EvoTokens.BlockPersonal
    BlockColorTag.DEEP_WORK -> EvoTokens.BlockDeepWork
    BlockColorTag.BREAK -> EvoTokens.BlockBreak
    BlockColorTag.CREATIVE -> EvoTokens.BlockCreative
    BlockColorTag.NIGHT -> EvoTokens.BlockNight
}

@Composable
private fun TopThreeCard(
    tasks: List<DailyTaskEntity>,
    onTop3Change: (String, String) -> Unit,
    onToggleTask: (DailyTaskEntity) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "Top 3",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(8.dp))
            TaskSlot.TOP3.forEachIndexed { index, slot ->
                val task = tasks.firstOrNull { it.slotType == slot }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${index + 1}.",
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.width(28.dp),
                    )
                    DebouncedTextField(
                        value = task?.title ?: "",
                        onDebouncedChange = { text -> onTop3Change(slot, text) },
                        label = "Focus ${index + 1}",
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(
                        checked = task?.isCompleted ?: false,
                        onCheckedChange = { if (task != null) onToggleTask(task) },
                        enabled = task != null && task.title.isNotBlank(),
                        modifier = Modifier.size(48.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun OtherTasksCard(
    tasks: List<DailyTaskEntity>,
    onToggleTask: (DailyTaskEntity) -> Unit,
    onDeleteTask: (DailyTaskEntity) -> Unit,
    onMoveTask: (DailyTaskEntity, DailyTaskEntity) -> Unit,
    onAddOtherTask: (String) -> Unit,
    onRollOver: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var newTask by rememberSaveable { mutableStateOf("") }
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Other tasks",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onRollOver,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Roll over", color = tokens.accentText, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newTask,
                    onValueChange = { newTask = it },
                    label = { Text("Add task") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = {
                        if (newTask.isNotBlank()) {
                            onAddOtherTask(newTask)
                            newTask = ""
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Add")
                }
            }
            Spacer(Modifier.height(8.dp))
            val otherTasks = tasks.filter { it.slotType == TaskSlot.OTHER }
            if (otherTasks.isEmpty()) {
                EmptyHint("No other tasks. Add one, or roll over unfinished tasks from yesterday.")
            } else {
                otherTasks.forEachIndexed { index, task ->
                    SwipeableTaskRow(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onDelete = { onDeleteTask(task) },
                        onMoveUp = if (index == 0) null else {
                            { onMoveTask(task, otherTasks[index - 1]) }
                        },
                        onMoveDown = if (index == otherTasks.lastIndex) null else {
                            { onMoveTask(task, otherTasks[index + 1]) }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SwipeableTaskRow(
    task: DailyTaskEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    val tokens = LocalExecutingTokens.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(tokens.danger.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    "Delete",
                    color = tokens.danger,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        content = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(tokens.cardElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggle) {
                    Icon(
                        if (task.isCompleted) {
                            Icons.Default.CheckCircle
                        } else {
                            Icons.Default.RadioButtonUnchecked
                        },
                        contentDescription = if (task.isCompleted) "Mark incomplete" else "Complete task",
                        tint = if (task.isCompleted) tokens.success else tokens.textSecondary,
                    )
                }
                Text(
                    task.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task.isCompleted) tokens.textSecondary else tokens.textPrimary,
                )
                if (onMoveUp != null) {
                    IconButton(onClick = onMoveUp) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "Move task up",
                            tint = tokens.textSecondary,
                        )
                    }
                }
                if (onMoveDown != null) {
                    IconButton(onClick = onMoveDown) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Move task down",
                            tint = tokens.textSecondary,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete task",
                        tint = tokens.textSecondary,
                    )
                }
            }
        },
    )
}

@Composable
private fun JournalContent(
    settings: Settings,
    note: DailyNoteEntity?,
    onNotesChange: (String) -> Unit,
    onSaveMantra: (String) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var editMantra by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = EvoTokens.ScrollEndClearance),
    ) {
        EvoCard {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "Notes / ideas",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Saved automatically after you pause typing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                DebouncedTextField(
                    value = note?.notesText ?: "",
                    onDebouncedChange = onNotesChange,
                    label = "Write it down…",
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        JournalMantraCard(
            quote = settings.quoteText,
            onEdit = { editMantra = true },
        )
        Spacer(Modifier.height(8.dp))
    }
    if (editMantra) {
        MantraEditorDialog(
            initial = settings.quoteText,
            onDismiss = { editMantra = false },
            onSave = {
                onSaveMantra(it)
                editMantra = false
            },
        )
    }
}

@Composable
private fun JournalMantraCard(
    quote: String,
    onEdit: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(EvoTokens.CardRadius))
            .clickable(role = Role.Button, onClick = onEdit),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "LIFE SIMULATION / MANTRA",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(EvoTokens.Space8))
            Text(
                text = lifeSimulationText(quote),
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap to edit your personal rules / mantra",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        }
    }
}

@Composable
private fun lifeSimulationText(quote: String) = buildAnnotatedString {
    val tokens = LocalExecutingTokens.current
    val phrase = "future you"
    val index = quote.lowercase(Locale.ENGLISH).indexOf(phrase)
    if (index >= 0) {
        val end = (index + phrase.length).let { base ->
            if (quote.getOrNull(base) == '.') base + 1 else base
        }
        append(quote.substring(0, index))
        withStyle(SpanStyle(color = tokens.accentText, fontWeight = FontWeight.Bold)) {
            append(quote.substring(index, end))
        }
        append(quote.substring(end))
    } else {
        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(quote) }
        if (quote.isNotBlank()) append("\n")
        append("Become your ")
        withStyle(SpanStyle(color = tokens.accentText, fontWeight = FontWeight.Bold)) {
            append("future you.")
        }
    }
}

@Composable
private fun MantraEditorDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var quote by rememberSaveable(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        title = { Text("Edit life simulation") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it },
                    label = { Text("Personal mantra") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                Text("Notebook presets", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                PresetQuotes.ALL.forEach { preset ->
                    TextButton(
                        onClick = { quote = preset },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            preset,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(quote) }) { Text("Save mantra") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MoodPickerDialog(
    day: LocalDate,
    levels: List<MoodScale.Level>,
    current: Int?,
    onDismiss: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(EvoTokens.CardRadius),
        title = { Text("Mood · ${DateLedger.formatShort(day)}") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                levels.forEach { level ->
                    TextButton(
                        onClick = { onSave(level.score) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            "${level.emoji}  ${level.score}  ${level.label}",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (current != null) {
                    TextButton(
                        onClick = { onSave(null) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            "Clear mood",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Start,
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private suspend fun swapTaskOrder(
    container: AppContainer,
    first: DailyTaskEntity,
    second: DailyTaskEntity,
) {
    container.repository.saveTask(first.copy(sortOrder = second.sortOrder))
    container.repository.saveTask(second.copy(sortOrder = first.sortOrder))
}

private fun formatHours(hours: Double?): String {
    if (hours == null) return "–"
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}
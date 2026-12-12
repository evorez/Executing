@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package Com.Evorez.executing.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.HabitViewMode
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.ui.components.BlankLoadingCard
import Com.Evorez.executing.ui.components.Chip
import Com.Evorez.executing.ui.components.EmptyState
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.components.EvoSegmentedControl
import Com.Evorez.executing.ui.components.InfoTooltip
import Com.Evorez.executing.ui.components.MonthPickerPopover
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.components.ledgerContainer
import Com.Evorez.executing.ui.motion.rememberReducedMotion
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalLedgerPalette
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class HabitsSection(val label: String) {
    DAILY_GRID("Daily Grid"),
    OVERVIEW("Overview"),
    MANAGE("Manage"),
}

private enum class GridMode(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
}

@Composable
fun HabitsScreen(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    compact: Boolean = false,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit = {},
) {
    val dao = container.database.dao()
    val settingsState = container.settings.settings.collectAsLoadState()
    val allHabitsState = dao.observeHabits().collectAsLoadState()
    val today = remember { LocalDate.now() }
    var section by rememberSaveable { mutableStateOf(HabitsSection.DAILY_GRID.ordinal) }
    var gridMode by rememberSaveable { mutableStateOf(GridMode.WEEK.ordinal) }
    var weekStart by rememberSaveable { mutableStateOf(DateLedger.weekStart(today)) }
    val weekEnd = weekStart.plusDays(6)
    val monthBounds = DateLedger.monthBounds(month)
    val logStart = min(weekStart.toEpochDay(), monthBounds.first)
    val logEnd = max(weekEnd.toEpochDay(), monthBounds.last)
    val logsState = remember(logStart, logEnd) {
        dao.observeHabitLogs(logStart, logEnd)
    }.collectAsLoadState()
    val settingsReady = settingsState.readyState()
    val allHabitsReady = allHabitsState.readyState()
    val logsReady = logsState.readyState()
    val scope = rememberCoroutineScope()
    var cellEditor by remember { mutableStateOf<CellEditorState?>(null) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editorHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var detailHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun onCellClick(habit: HabitEntity, epochDay: Long, current: HabitLogEntity?) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE && habit.valueFirst) {
            cellEditor = CellEditorState(habit, epochDay, current)
        } else {
            scope.launch { container.repository.cycleHabitLog(habit, epochDay) }
        }
    }

    fun onCellLongPress(habit: HabitEntity, epochDay: Long, current: HabitLogEntity?) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) {
            cellEditor = CellEditorState(habit, epochDay, current)
        }
    }

    fun openEditor(habit: HabitEntity?) {
        editorHabit = habit
        editorOpen = true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding,
                end = if (compact) EvoTokens.Space8 else EvoTokens.ScreenPadding,
                top = EvoTokens.Space8,
            ),
    ) {
        HabitsTopBar(
            section = HabitsSection.entries[section],
            onSectionChange = { section = it.ordinal },
            modifier = Modifier.evoGeometry("habits-top"),
        )
        Spacer(Modifier.height(EvoTokens.Space8))
        if (settingsReady == null || allHabitsReady == null || logsReady == null) {
            BlankLoadingCard()
            return@Column
        }
        val settings = settingsReady.value
        val allHabits = allHabitsReady.value
        val logs = logsReady.value
        val visibleHabits = remember(allHabits, month) { HabitStats.habitsForMonth(allHabits, month) }
        val weekDays = remember(weekStart) { List(7) { offset -> weekStart.plusDays(offset.toLong()) } }
        val weekHabits = remember(allHabits, weekStart) {
            weekDays.flatMap { day -> HabitStats.activeHabitsOn(allHabits, day.toEpochDay()) }
                .distinctBy { it.id }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }
        val currentMonth = YearMonth.from(today)
        val throughDay = when {
            month.isAfter(currentMonth) -> monthBounds.first - 1L
            month == currentMonth -> min(today.toEpochDay(), monthBounds.last)
            else -> monthBounds.last
        }
        val monthCompletion = monthlyProgressFor(
            habits = visibleHabits,
            logs = logs,
            month = month,
            throughDay = throughDay,
        )

        when (HabitsSection.entries[section]) {
            HabitsSection.DAILY_GRID -> DailyGridContent(
                gridMode = GridMode.entries[gridMode],
                onGridModeChange = { gridMode = it.ordinal },
                month = month,
                onMonthChange = onMonthChange,
                weekStart = weekStart,
                onWeekStartChange = { newStart ->
                    weekStart = newStart
                    onMonthChange(YearMonth.from(newStart))
                },
                today = today,
                monthHabits = visibleHabits,
                weekHabits = weekHabits,
                weekDays = weekDays,
                logs = logs,
                monthCompletion = monthCompletion,
                compact = compact,
                habitViewMode = settings.habitViewMode,
                onHabitViewModeChange = { mode ->
                    scope.launch { container.settings.setHabitViewMode(mode) }
                },
                onCellClick = ::onCellClick,
                onCellLongPress = ::onCellLongPress,
                onOpenManage = { section = HabitsSection.MANAGE.ordinal },
                onOpenCalendar = onOpenCalendar,
                onAddStarter = { title, mode, target, valueFirst ->
                    scope.launch {
                        container.repository.addHabit(
                            title = title,
                            icon = "•",
                            cellMode = mode,
                            targetHint = target,
                            valueFirst = valueFirst,
                        )
                    }
                },
            )

            HabitsSection.OVERVIEW -> OverviewContent(
                month = month,
                onMonthChange = onMonthChange,
                habits = allHabits,
                logs = logs,
                today = today,
                onOpenManage = { section = HabitsSection.MANAGE.ordinal },
                onOpenCalendar = onOpenCalendar,
            )

            HabitsSection.MANAGE -> ManageContent(
                habits = allHabits,
                onAdd = { openEditor(null) },
                onEdit = { openEditor(it) },
                onArchive = { habit ->
                    scope.launch { container.repository.archiveHabit(habit, !habit.isArchived) }
                },
                onReorder = { habit, direction ->
                    scope.launch { container.repository.reorderHabit(habit, direction) }
                },
                onOpenCalendar = onOpenCalendar,
                onOpenDetail = { habit -> detailHabitId = habit.id },
            )
        }
    }

    detailHabitId?.let { id ->
        Box(Modifier.fillMaxSize()) {
            HabitDetailScreen(
                habitId = id,
                container = container,
                onBack = { detailHabitId = null },
                onEdit = { habit ->
                    detailHabitId = null
                    openEditor(habit)
                },
                onArchive = { habit ->
                    scope.launch { container.repository.archiveHabit(habit, !habit.isArchived) }
                },
            )
        }
    }

    if (editorOpen) {
        HabitEditorDialog(
            initial = editorHabit,
            onDismiss = { editorOpen = false },
            onSave = { habit ->
                scope.launch {
                    if (habit.id == 0L) {
                        container.repository.addHabit(
                            title = habit.title,
                            icon = habit.icon,
                            cellMode = habit.cellMode,
                            targetHint = habit.targetHint,
                            valueFirst = habit.valueFirst,
                        )
                    } else {
                        container.repository.saveHabit(habit)
                    }
                }
                editorOpen = false
            },
        )
    }

    cellEditor?.let { state ->
        ValueCellEditorDialog(
            state = state,
            onDismiss = { cellEditor = null },
            onSave = { status, value ->
                scope.launch { container.repository.setHabitLog(state.habit, state.epochDay, status, value) }
                cellEditor = null
            },
        )
    }
}

@Composable
private fun HabitsTopBar(
    section: HabitsSection,
    onSectionChange: (HabitsSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    EvoSegmentedControl(
        options = HabitsSection.entries.map { it.label },
        selectedIndex = section.ordinal,
        onSelect = { onSectionChange(HabitsSection.entries[it]) },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun DailyGridContent(
    gridMode: GridMode,
    onGridModeChange: (GridMode) -> Unit,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    weekStart: LocalDate,
    onWeekStartChange: (LocalDate) -> Unit,
    today: LocalDate,
    monthHabits: List<HabitEntity>,
    weekHabits: List<HabitEntity>,
    weekDays: List<LocalDate>,
    logs: List<HabitLogEntity>,
    monthCompletion: Int?,
    compact: Boolean,
    habitViewMode: String,
    onHabitViewModeChange: (String) -> Unit,
    onCellClick: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onCellLongPress: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onOpenManage: () -> Unit,
    onOpenCalendar: () -> Unit,
    onAddStarter: (title: String, mode: String, target: String, valueFirst: Boolean) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = EvoTokens.ScrollEndClearance),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EvoSegmentedControl(
                options = GridMode.entries.map { it.label },
                selectedIndex = gridMode.ordinal,
                onSelect = { onGridModeChange(GridMode.entries[it]) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onOpenCalendar, modifier = Modifier.size(48.dp)) {
                Icon(
                    LucideIcons.CalendarDays,
                    contentDescription = "Open Calendar",
                    tint = tokens.accentText,
                )
            }
        }
        Spacer(Modifier.height(EvoTokens.Space8))
        if (gridMode == GridMode.WEEK) {
            WeekNavigator(
                weekStart = weekStart,
                onWeekStartChange = onWeekStartChange,
                today = today,
            )
            Spacer(Modifier.height(EvoTokens.Space8))
            if (weekHabits.isEmpty()) {
                HabitEmptyState(onOpenManage = onOpenManage, onAddStarter = onAddStarter)
            } else {
                WeekHabitGrid(
                    days = weekDays,
                    habits = weekHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = onCellClick,
                    onCellLongPress = onCellLongPress,
                )
            }
        } else {
            MonthNavigator(
                month = month,
                onMonthChange = onMonthChange,
                onOpenCalendar = onOpenCalendar,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(
                    text = "Split 1–15 / 16–${month.lengthOfMonth()}",
                    selected = habitViewMode == HabitViewMode.SPLIT,
                    onClick = { onHabitViewModeChange(HabitViewMode.SPLIT) },
                    modifier = Modifier.weight(1f),
                )
                Chip(
                    text = "Full",
                    selected = habitViewMode == HabitViewMode.CONTINUOUS,
                    onClick = { onHabitViewModeChange(HabitViewMode.CONTINUOUS) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(EvoTokens.Space8))
            if (monthHabits.isEmpty()) {
                HabitEmptyState(onOpenManage = onOpenManage, onAddStarter = onAddStarter)
            } else if (habitViewMode == HabitViewMode.CONTINUOUS) {
                MonthGridCard(
                    title = "Full month",
                    range = 1..month.lengthOfMonth(),
                    month = month,
                    habits = monthHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = onCellClick,
                    onCellLongPress = onCellLongPress,
                )
            } else {
                val ranges = DateLedger.splitMonth(month.year, month.monthValue)
                MonthGridCard(
                    title = "Days ${ranges[0].first}–${ranges[0].last}",
                    range = ranges[0],
                    month = month,
                    habits = monthHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = onCellClick,
                    onCellLongPress = onCellLongPress,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                MonthGridCard(
                    title = "Days ${ranges[1].first}–${ranges[1].last}",
                    range = ranges[1],
                    month = month,
                    habits = monthHabits,
                    logs = logs,
                    compact = compact,
                    onCellClick = onCellClick,
                    onCellLongPress = onCellLongPress,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        MonthlyProgressFooter(completion = monthCompletion, month = month)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap a day to mark it done, then missed, then clear. Long-press to enter an exact value.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
            modifier = Modifier.evoGeometry("habits-end"),
        )
    }
}

@Composable
private fun WeekNavigator(
    weekStart: LocalDate,
    onWeekStartChange: (LocalDate) -> Unit,
    today: LocalDate,
) {
    val tokens = LocalExecutingTokens.current
    val weekEnd = weekStart.plusDays(6)
    val label = if (weekStart.year == weekEnd.year) {
        "${DateLedger.formatShort(weekStart)} – ${DateLedger.formatShort(weekEnd)}, ${weekEnd.year}"
    } else {
        "${DateLedger.formatShort(weekStart)} ${weekStart.year} – ${DateLedger.formatShort(weekEnd)} ${weekEnd.year}"
    }
    EvoCard(contentPadding = 4.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onWeekStartChange(weekStart.minusWeeks(1)) }) {
                Icon(LucideIcons.ChevronLeft, contentDescription = "Previous week", tint = tokens.textPrimary)
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { onWeekStartChange(weekStart.plusWeeks(1)) }) {
                Icon(LucideIcons.ChevronRight, contentDescription = "Next week", tint = tokens.textPrimary)
            }
            TextButton(
                onClick = { onWeekStartChange(DateLedger.weekStart(today)) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Today", color = tokens.accentText, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MonthNavigator(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onOpenCalendar: (() -> Unit)? = null,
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
            if (onOpenCalendar != null) {
                IconButton(onClick = onOpenCalendar, modifier = Modifier.size(48.dp)) {
                    Icon(
                        LucideIcons.CalendarDays,
                        contentDescription = "Open Calendar",
                        tint = tokens.accentText,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekHabitGrid(
    days: List<LocalDate>,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    compact: Boolean,
    onCellClick: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onCellLongPress: (HabitEntity, Long, HabitLogEntity?) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val logsByKey = remember(logs) { logs.associateBy { it.habitId to it.epochDay } }
    val todayEpoch = LocalDate.now().toEpochDay()
    val leftWidth = if (compact) 88.dp else 108.dp
    val summaryWidth = EvoTokens.GridSummaryWidth
    val cellWidth = EvoTokens.GridCellWidth
    val rowHeight = EvoTokens.HabitRowHeight
    val gridWidth = cellWidth * days.size
    val tableHeight = rowHeight * (habits.size + 1)
    val scrollState = rememberScrollState()
    EvoCard(contentPadding = 0.dp) {
        Box(Modifier.fillMaxWidth().height(tableHeight)) {
            Row(Modifier.fillMaxSize()) {
                // S4: sticky habit labels remain visible while the day columns scroll.
                Column(
                    Modifier
                        .width(leftWidth)
                        .fillMaxHeight()
                        .evoGeometry("habits-sticky-labels"),
                ) {
                    Box(
                        Modifier
                            .width(leftWidth)
                            .height(rowHeight)
                            .background(tokens.cardElevated)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            "#  Habit",
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                        )
                    }
                    habits.forEachIndexed { index, habit ->
                        Box(
                            Modifier
                                .width(leftWidth)
                                .height(rowHeight)
                                .background(tokens.card)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                "${index + 1}. ${habit.icon} ${habit.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (habit.isArchived) tokens.textMuted else tokens.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(Modifier.weight(1f).horizontalScroll(scrollState)) {
                    Column(Modifier.width(gridWidth)) {
                        Row(Modifier.width(gridWidth).height(rowHeight)) {
                            days.forEach { day ->
                                val isToday = day.toEpochDay() == todayEpoch
                                Box(
                                    Modifier
                                        .width(cellWidth)
                                        .height(rowHeight)
                                        .background(if (isToday) tokens.accent else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isToday) tokens.onAccent else tokens.textSecondary,
                                            maxLines = 1,
                                        )
                                        Text(
                                            day.dayOfMonth.toString(),
                                            fontFamily = LocalNumericFontFamily.current,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isToday) tokens.onAccent else tokens.textPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                        habits.forEachIndexed { habitIndex, habit ->
                            Row(Modifier.width(gridWidth).height(rowHeight)) {
                                days.forEachIndexed { dayIndex, day ->
                                    val epochDay = day.toEpochDay()
                                    val log = logsByKey[habit.id to epochDay]
                                    HabitCell(
                                        log = log,
                                        width = cellWidth,
                                        height = rowHeight,
                                        today = epochDay == todayEpoch,
                                        description = "${habit.title}, ${DateLedger.formatDate(day)}",
                                        geometryId = if (habitIndex == 0 && dayIndex == 0) "habit-cell-first" else null,
                                        onClick = { onCellClick(habit, epochDay, log) },
                                        onLongClick = { onCellLongPress(habit, epochDay, log) },
                                    )
                                }
                            }
                        }
                    }
                }
                // S4: sticky sigma/completion column.
                Column(
                    Modifier
                        .width(summaryWidth)
                        .fillMaxHeight()
                        .evoGeometry("habits-sticky-sigma"),
                ) {
                    Box(
                        Modifier
                            .width(summaryWidth)
                            .height(rowHeight)
                            .background(tokens.cardElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Σ", fontFamily = LocalNumericFontFamily.current, color = tokens.textSecondary)
                    }
                    habits.forEach { habit ->
                        val done = HabitStats.rowDoneCount(
                            habit,
                            logs,
                            days.first().toEpochDay()..days.last().toEpochDay(),
                        )
                        Box(
                            Modifier
                                .width(summaryWidth)
                                .height(rowHeight)
                                .background(tokens.card),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$done/${days.size}",
                                fontFamily = LocalNumericFontFamily.current,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Canvas(Modifier.matchParentSize()) {
                val stroke = 1.dp.toPx()
                val left = leftWidth.toPx()
                val summary = summaryWidth.toPx()
                val row = rowHeight.toPx()
                val line = tokens.hairline
                drawLine(line, Offset(0f, 0f), Offset(0f, size.height), stroke)
                drawLine(line, Offset(left, 0f), Offset(left, size.height), stroke)
                val centerRight = (size.width - summary).coerceAtLeast(left)
                drawLine(line, Offset(centerRight, 0f), Offset(centerRight, size.height), stroke)
                drawLine(line, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
                if (centerRight > left) {
                    val scroll = scrollState.value.toFloat()
                    clipRect(left = left, top = 0f, right = centerRight, bottom = size.height) {
                        for (column in 1 until days.size) {
                            val x = left + column * cellWidth.toPx() - scroll
                            if (x > left && x < centerRight) {
                                drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                            }
                        }
                    }
                }
                for (rowIndex in 0..habits.size) {
                    val y = rowIndex * row
                    drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
                }
            }
        }
    }
}

@Composable
private fun MonthGridCard(
    title: String,
    range: IntRange,
    month: YearMonth,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    compact: Boolean,
    onCellClick: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onCellLongPress: (HabitEntity, Long, HabitLogEntity?) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(contentPadding = 0.dp) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                title,
                modifier = Modifier.padding(horizontal = EvoTokens.CardGap, vertical = EvoTokens.Space8),
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textSecondary,
            )
            HabitTable(
                range = range,
                month = month,
                habits = habits,
                logs = logs,
                compact = compact,
                onCellClick = onCellClick,
                onCellLongPress = onCellLongPress,
            )
        }
    }
}

@Composable
private fun MonthlyProgressFooter(
    completion: Int?,
    month: YearMonth,
) {
    val tokens = LocalExecutingTokens.current
    val fraction = ((completion ?: 0).coerceIn(0, 100)) / 100f
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Monthly Progress",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                    )
                    Text(
                        DateLedger.formatMonth(month),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                Text(
                    completion?.let { "$it%" } ?: "—",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (completion == null) tokens.textSecondary else tokens.accentText,
                )
            }
            Spacer(Modifier.height(EvoTokens.Space8))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(tokens.hairline, RoundedCornerShape(999.dp)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(tokens.accent, RoundedCornerShape(999.dp)),
                )
            }
        }
    }
}

@Composable
private fun HabitEmptyState(
    onOpenManage: () -> Unit,
    onAddStarter: (title: String, mode: String, target: String, valueFirst: Boolean) -> Unit,
) {
    EmptyState(
        title = "Start with one small habit",
        body = "Pick a starter chip or open Manage. Starter habits can be edited or archived later.",
        icon = LucideIcons.ListChecks,
        actions = {
            StarterHabitChips(onAddStarter)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onOpenManage,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Open Manage") }
        },
    )
}

@Composable
private fun StarterHabitChips(
    onAdd: (title: String, mode: String, target: String, valueFirst: Boolean) -> Unit,
) {
    val starters = listOf(
        StarterHabit("Drink water", HabitCellMode.CHECK_CROSS, "", false),
        StarterHabit("Read 20 pages", HabitCellMode.TIME_OR_VALUE, "20p", true),
        StarterHabit("Move 20 min", HabitCellMode.TIME_OR_VALUE, "20m", true),
        StarterHabit("Sleep 8 h", HabitCellMode.TIME_OR_VALUE, "8h", true),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        starters.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { starter ->
                    Chip(
                        text = "+ ${starter.title}",
                        onClick = { onAdd(starter.title, starter.mode, starter.target, starter.valueFirst) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class StarterHabit(
    val title: String,
    val mode: String,
    val target: String,
    val valueFirst: Boolean,
)

@Composable
private fun HabitTable(
    range: IntRange,
    month: YearMonth,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    compact: Boolean,
    onCellClick: (HabitEntity, Long, HabitLogEntity?) -> Unit,
    onCellLongPress: (HabitEntity, Long, HabitLogEntity?) -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val days = range.toList()
    val splitRange = days.size <= 16
    val cellWidth = EvoTokens.GridCellWidth
    val rowHeight = EvoTokens.HabitRowHeight
    val leftWidth = when {
        splitRange && compact -> 76.dp
        splitRange -> 84.dp
        compact -> 104.dp
        else -> 120.dp
    }
    val summaryWidth = EvoTokens.GridSummaryWidth
    val gridWidth = cellWidth * days.size
    val tableHeight = rowHeight * (habits.size + 1)
    val logsByKey = remember(logs) { logs.associateBy { it.habitId to it.epochDay } }
    val todayEpoch = LocalDate.now().toEpochDay()
    val dayStart = month.atDay(range.first).toEpochDay()
    val dayEnd = month.atDay(range.last).toEpochDay()
    val scrollState = rememberHabitGridScroll(month, range, cellWidth)

    Box(Modifier.fillMaxWidth().height(tableHeight)) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(leftWidth).fillMaxHeight()) {
                Box(
                    Modifier
                        .width(leftWidth)
                        .height(rowHeight)
                        .background(tokens.cardElevated)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        "  #  Habit",
                        fontFamily = LocalNumericFontFamily.current,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                    )
                }
                habits.forEachIndexed { index, habit ->
                    Box(
                        Modifier
                            .width(leftWidth)
                            .height(rowHeight)
                            .background(tokens.card)
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        InfoTooltip(
                            text = habit.title,
                            showOnLongPress = true,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "${index + 1}. ${habit.icon} ${habit.title}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = if (habit.isArchived) palette.muted else tokens.textPrimary,
                            )
                        }
                    }
                }
            }
            Row(Modifier.weight(1f).horizontalScroll(scrollState)) {
                Box(Modifier.width(gridWidth).fillMaxHeight()) {
                    Column(Modifier.width(gridWidth)) {
                        Row(Modifier.width(gridWidth).height(rowHeight)) {
                            days.forEach { day ->
                                val isToday = month.atDay(day).toEpochDay() == todayEpoch
                                Box(
                                    Modifier
                                        .width(cellWidth)
                                        .height(rowHeight)
                                        .background(if (isToday) tokens.accent else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.toString(),
                                        fontFamily = LocalNumericFontFamily.current,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday) tokens.onAccent else tokens.textPrimary,
                                    )
                                }
                            }
                        }
                        habits.forEach { habit ->
                            Row(Modifier.width(gridWidth).height(rowHeight)) {
                                days.forEach { day ->
                                    val epochDay = month.atDay(day).toEpochDay()
                                    val log = logsByKey[habit.id to epochDay]
                                    val isToday = epochDay == todayEpoch
                                    HabitCell(
                                        log = log,
                                        width = cellWidth,
                                        height = rowHeight,
                                        today = isToday,
                                        description = "${habit.title}, ${DateLedger.formatDate(month.atDay(day))}",
                                        onClick = { onCellClick(habit, epochDay, log) },
                                        onLongClick = { onCellLongPress(habit, epochDay, log) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.width(summaryWidth).fillMaxHeight()) {
                Box(
                    Modifier
                        .width(summaryWidth)
                        .height(rowHeight)
                        .background(tokens.cardElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Σ",
                        fontFamily = LocalNumericFontFamily.current,
                        color = tokens.textSecondary,
                    )
                }
                habits.forEach { habit ->
                    val done = HabitStats.rowDoneCount(habit, logs, dayStart..dayEnd)
                    Box(
                        Modifier
                            .width(summaryWidth)
                            .height(rowHeight)
                            .background(tokens.card),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$done/${days.size}",
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val stroke = 1.dp.toPx()
            val left = leftWidth.toPx()
            val summary = summaryWidth.toPx()
            val cell = cellWidth.toPx()
            val row = rowHeight.toPx()
            val centerRight = (size.width - summary).coerceAtLeast(left)
            val line = tokens.hairline
            drawLine(line, Offset(0f, 0f), Offset(0f, size.height), stroke)
            drawLine(line, Offset(left, 0f), Offset(left, size.height), stroke)
            drawLine(line, Offset(centerRight, 0f), Offset(centerRight, size.height), stroke)
            drawLine(line, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
            if (centerRight > left) {
                val scroll = scrollState.value.toFloat()
                clipRect(left = left, top = 0f, right = centerRight, bottom = size.height) {
                    for (column in 1 until days.size) {
                        val x = left + column * cell - scroll
                        if (x > left && x < centerRight) {
                            drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
                        }
                    }
                }
            }
            for (rowIndex in 0..habits.size) {
                val y = rowIndex * row
                drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
            }
        }
    }
}

@Composable
private fun rememberHabitGridScroll(
    month: YearMonth,
    range: IntRange,
    cellWidth: Dp,
): ScrollState {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val viewport = scrollState.viewportSize
    LaunchedEffect(month, range, viewport) {
        val today = LocalDate.now()
        val target = if (YearMonth.from(today) == month && today.dayOfMonth in range && viewport > 0) {
            val cell = with(density) { cellWidth.toPx() }
            val index = today.dayOfMonth - range.first
            (index * cell - (viewport - cell) / 2f).roundToInt()
        } else {
            0
        }
        scrollState.scrollTo(target.coerceAtLeast(0))
    }
    return scrollState
}

@Composable
private fun HabitCell(
    log: HabitLogEntity?,
    width: Dp,
    height: Dp,
    today: Boolean,
    description: String,
    geometryId: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalLedgerPalette.current
    val tokens = LocalExecutingTokens.current
    val text = log?.shortValue?.takeIf { it.isNotBlank() }
        ?: when (log?.status) {
            HabitStatus.DONE -> "✓"
            HabitStatus.MISSED -> "✗"
            HabitStatus.SKIPPED -> "–"
            else -> ""
        }
    val targetInk = when (log?.status) {
        HabitStatus.DONE -> palette.done
        HabitStatus.MISSED -> palette.missed
        HabitStatus.SKIPPED -> tokens.textMuted
        else -> tokens.textPrimary
    }
    val reduced = rememberReducedMotion()
    val ink by animateColorAsState(
        targetValue = targetInk,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "habit-cell-ink",
    )
    val todayColor by animateColorAsState(
        targetValue = if (today) tokens.accent.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "habit-cell-today",
    )
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(todayColor)
            .then(if (geometryId != null) Modifier.evoGeometry(geometryId) else Modifier)
            .combinedClickable(
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = "$description, ${cellStateLabel(log)}" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontFamily = LocalNumericFontFamily.current,
            style = if (text.length > 3) {
                MaterialTheme.typography.labelSmall
            } else {
                MaterialTheme.typography.titleSmall
            },
            color = ink,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

private fun cellStateLabel(log: HabitLogEntity?): String {
    val value = log?.shortValue?.takeIf { it.isNotBlank() }
    return when (log?.status) {
        HabitStatus.DONE -> if (value == null) "done" else "done, $value"
        HabitStatus.MISSED -> if (value == null) "missed" else "missed, $value"
        HabitStatus.SKIPPED -> if (value == null) "skipped" else "skipped, $value"
        else -> "not logged"
    }
}

@Composable
private fun OverviewContent(
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    today: LocalDate,
    onOpenManage: () -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val overview = remember(habits, logs, month, today) {
        habitOverviewForMonth(habits, logs, month, today)
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = EvoTokens.ScrollEndClearance),
    ) {
        MonthNavigator(
            month = month,
            onMonthChange = onMonthChange,
            onOpenCalendar = onOpenCalendar,
        )
        Spacer(Modifier.height(12.dp))
        val notStarted = month.isAfter(YearMonth.from(today))
        if (overview.isEmpty()) {
            EmptyState(
                title = if (notStarted) "This period hasn't started" else "No habits to review",
                body = if (notStarted) {
                    "This month is still ahead. Its completion, streaks and progress appear once it begins."
                } else {
                    "Add a habit in Manage to see completion, streaks and monthly progress."
                },
                icon = LucideIcons.ChartNoAxesColumnIncreasing,
                actions = {
                    if (!notStarted) {
                        Button(
                            onClick = onOpenManage,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text("Open Manage") }
                    }
                },
            )
        } else {
            overview.forEach { row ->
                OverviewCard(row = row)
                Spacer(Modifier.height(EvoTokens.Space8))
            }
        }
    }
}

@Composable
private fun OverviewCard(row: HabitOverviewRow) {
    val tokens = LocalExecutingTokens.current
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${row.habit.icon} ${row.habit.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${row.percent}%",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.accentText,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${row.done} / ${row.days} days",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Streak ${row.streak} d",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Spacer(Modifier.height(9.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(tokens.hairline, RoundedCornerShape(999.dp)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(row.percent.coerceIn(0, 100) / 100f)
                        .fillMaxHeight()
                        .background(tokens.accent, RoundedCornerShape(999.dp)),
                )
            }
        }
    }
}

@Composable
private fun ManageContent(
    habits: List<HabitEntity>,
    onAdd: () -> Unit,
    onEdit: (HabitEntity) -> Unit,
    onArchive: (HabitEntity) -> Unit,
    onReorder: (HabitEntity, Int) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDetail: (HabitEntity) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = EvoTokens.ScrollEndClearance),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onAdd,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("+ Add habit") }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onOpenCalendar, modifier = Modifier.size(48.dp)) {
                Icon(
                    LucideIcons.CalendarDays,
                    contentDescription = "Open Calendar",
                    tint = tokens.accentText,
                )
            }
        }
        Spacer(Modifier.height(EvoTokens.Space8))
        if (habits.isEmpty()) {
            EmptyState(
                title = "No habits yet",
                body = "Add your first habit, then choose check/cross or time/value tracking.",
                icon = LucideIcons.ListChecks,
            )
        } else {
            habits.forEachIndexed { index, habit ->
                ManageHabitRow(
                    habit = habit,
                    canMoveUp = index > 0,
                    canMoveDown = index < habits.lastIndex,
                    onEdit = { onEdit(habit) },
                    onArchive = { onArchive(habit) },
                    onMove = { direction -> onReorder(habit, direction) },
                    onOpen = { onOpenDetail(habit) },
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "Archiving hides a habit from future months while keeping all past cell history intact.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        }
    }
}

@Composable
private fun ManageHabitRow(
    habit: HabitEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onMove: (Int) -> Unit,
    onOpen: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(contentPadding = 8.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { onMove(-1) },
                    enabled = canMoveUp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowUp,
                        contentDescription = "Move ${habit.title} up",
                        tint = if (canMoveUp) tokens.textSecondary else tokens.hairline,
                    )
                }
                IconButton(
                    onClick = { onMove(1) },
                    enabled = canMoveDown,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Move ${habit.title} down",
                        tint = if (canMoveDown) tokens.textSecondary else tokens.hairline,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clickable(onClick = onOpen)
                    .heightIn(min = 48.dp)
                    .padding(vertical = 2.dp),
            ) {
                Text(
                    "${habit.icon} ${habit.title}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (habit.isArchived) tokens.textMuted else tokens.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) "Time / value" else "Check / cross")
                        if (habit.targetHint.isNotBlank()) append(" · ${habit.targetHint}")
                        if (habit.isArchived) append(" · Archived")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit ${habit.title}",
                    tint = tokens.textSecondary,
                )
            }
            IconButton(onClick = onArchive, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (habit.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                    contentDescription = if (habit.isArchived) "Unarchive ${habit.title}" else "Archive ${habit.title}",
                    tint = tokens.textSecondary,
                )
            }
        }
    }
}
@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package Com.Evorez.executing.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import Com.Evorez.executing.ui.components.EvoSheetDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.HabitCellMode
import Com.Evorez.executing.core.HomeMetrics
import Com.Evorez.executing.core.HomeWidgets
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.TaskSlot
import Com.Evorez.executing.core.HabitValueMath
import Com.Evorez.executing.core.MoodLabels
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.PresetQuotes
import Com.Evorez.executing.core.UiSettings
import Com.Evorez.executing.core.evorezGreeting
import Com.Evorez.executing.core.evorezGreetingSubtitle
import Com.Evorez.executing.core.habitDayDelta
import Com.Evorez.executing.core.habitDayProgress
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.DailyTaskEntity
import Com.Evorez.executing.data.DailyTimeBlockEntity
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.Settings
import Com.Evorez.executing.ui.components.BlankLoadingCard
import Com.Evorez.executing.ui.components.DeltaPill
import Com.Evorez.executing.ui.components.EvoButton
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.components.ProgressRing
import Com.Evorez.executing.ui.components.SectionTitle
import Com.Evorez.executing.ui.components.StatTile
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.motion.rememberReducedMotion
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    container: AppContainer,
    settings: Settings,
    uiSettings: UiSettings,
    onUpdateUiSettings: ((UiSettings) -> UiSettings) -> Unit,
    onOpenReview: () -> Unit,
    onOpenToday: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHabits: () -> Unit = onOpenReview,
    initialDebriefOpen: Boolean = false,
) {
    val dao = container.database.dao()
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val epochDay = today.toEpochDay()
    val historyStart = remember(today) { today.minusDays(3660).toEpochDay() }
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(historyStart, epochDay) {
        dao.observeHabitLogs(historyStart, epochDay)
    }.collectAsLoadState()
    val noteState = remember(epochDay) { dao.observeNote(epochDay) }.collectAsLoadState()
    val goalsState = dao.observeGoals().collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val noteReady = noteState.readyState()
    val goalsReady = goalsState.readyState()
    if (habitsReady == null || logsReady == null || noteReady == null || goalsReady == null) {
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
            BlankLoadingCard()
        }
        return
    }
    val habits = habitsReady.value
    val logs = logsReady.value
    val note = noteReady.value
    val goals = goalsReady.value
    val activeToday = HabitStats.activeHabitsOn(habits, epochDay)
    val todayProgress = habitDayProgress(habits, logs, epochDay)
    val yesterday = today.minusDays(1)
    val yesterdayEpoch = yesterday.toEpochDay()
    val yesterdayProgress = habitDayProgress(habits, logs, yesterdayEpoch)
    val yesterdayHasData = logs.any { it.epochDay == yesterdayEpoch }
    val delta = habitDayDelta(todayProgress, yesterdayProgress, yesterdayHasData)
    val streak = HabitStats.currentDailyStreak(habits, logs, epochDay)
    val month = YearMonth.from(today)
    val monthBounds = DateLedger.monthBounds(month)
    val monthCompletion = HabitStats.monthlyCompletion(
        habits = habits,
        logs = logs,
        startDay = monthBounds.first,
        endDay = monthBounds.last,
        throughDay = epochDay,
    )
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000L)
        }
    }
    var showAddHabit by rememberSaveable { mutableStateOf(false) }
    var editMantra by rememberSaveable { mutableStateOf(false) }
    var showDebrief by rememberSaveable(initialDebriefOpen) { mutableStateOf(initialDebriefOpen) }
    var cellEditor by remember { mutableStateOf<CellEditorState?>(null) }
    val haptic = LocalHapticFeedback.current
    val tokens = LocalExecutingTokens.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    // The hero is full height while the list rests and folds to a compact strip as soon as the
    // list scrolls. Derived from the list itself, so it follows the finger with no animation of
    // its own and never fights the scroll.
    val heroCollapse by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                val range = with(density) { EvoTokens.Space16.toPx() * 8f }
                (listState.firstVisibleItemScrollOffset / range).coerceIn(0f, 1f)
            }
        }
    }
    // U2: the zero-habit Start Here card is a first-emission affordance, not a
    // permanent empty-state replacement. It retires only when the ledger emits
    // a habit; cancelling the Add Habit dialog therefore keeps the card.
    var startHerePending by rememberSaveable { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(habits.isNotEmpty()) {
        if (habits.isNotEmpty()) startHerePending = false
    }

    fun currentLog(habit: HabitEntity) =
        logs.firstOrNull { it.habitId == habit.id && it.epochDay == epochDay }

    /** The big check target: done on the first tap, undone on the next. */
    fun onHabitCheck(habit: HabitEntity) {
        val current = currentLog(habit)
        scope.launch {
            if (current?.status == HabitStatus.DONE) {
                container.repository.setHabitLog(habit, epochDay, null, current.shortValue)
            } else {
                container.repository.setHabitLog(habit, epochDay, HabitStatus.DONE, current?.shortValue ?: "")
            }
        }
    }

    /** Value habits keep their count in the cell, so "+1" writes the next number there. */
    fun onHabitIncrement(habit: HabitEntity) {
        val current = currentLog(habit)
        val next = HabitValueMath.increment(current?.shortValue, 1)
        scope.launch { container.repository.setHabitLog(habit, epochDay, HabitStatus.DONE, next) }
    }

    /** Long press still reaches the exact keypad for a value habit, and "missed" for the rest. */
    fun onHabitLongPress(habit: HabitEntity) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) {
            cellEditor = CellEditorState(
                habit = habit,
                epochDay = epochDay,
                current = currentLog(habit),
            )
        } else {
            scope.launch { container.repository.cycleHabitLog(habit, epochDay) }
        }
    }

    val showStartHere = startHerePending && habits.isEmpty()
    // HOME-01: the dashboard order and visibility are the user's, stored as stable widget keys.
    val widgetOrder = remember(uiSettings.homeWidgetOrder) { HomeWidgets.decodeOrder(uiSettings.homeWidgetOrder) }
    val hiddenWidgets = remember(uiSettings.homeHiddenWidgets) { HomeWidgets.decodeHidden(uiSettings.homeHiddenWidgets) }
    val tasksState = remember(epochDay) { dao.observeTasks(epochDay) }.collectAsLoadState()
    val blocksState = remember(epochDay) { dao.observeTimeBlocks(epochDay) }.collectAsLoadState()
    val isoWeekNow = remember(today) { DateLedger.isoWeek(today) }
    val reviewState = remember(isoWeekNow) {
        dao.observeWeeklyReview(isoWeekNow.first, isoWeekNow.second)
    }.collectAsLoadState()
    val notesState = remember(historyStart, epochDay) {
        dao.observeNotesInRange(historyStart, epochDay)
    }.collectAsLoadState()
    val tasks = tasksState.readyState()?.value ?: emptyList()
    val blocks = blocksState.readyState()?.value ?: emptyList()
    val review = reviewState.readyState()?.value
    val notes = notesState.readyState()?.value ?: emptyList()

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EvoTokens.ScreenPadding,
            end = EvoTokens.ScreenPadding,
            top = EvoTokens.Space8,
            bottom = 0.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(EvoTokens.SectionGap),
    ) {
        widgetOrder.forEach { widget ->
            if (widget in hiddenWidgets) return@forEach
            when (widget) {
                HomeWidgets.GREETING -> {
                    item(key = "home-greeting") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .evoGeometry("home-greeting"),
                        ) {
                            Text(
                                text = "${evorezGreeting(now.hour)}.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = tokens.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${evorezGreetingSubtitle(now.hour)}  ·  ${DateLedger.formatDate(today)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // The hero belongs with the greeting: it is the top of the day, not a widget.
                    item(key = "home-hero") {
                        EvorezMountainHero(collapse = heroCollapse)
                    }

                    // With no habits yet, the first-run card sits directly under the hero, above
                    // every data widget, so it is visible without scrolling.
                    if (showStartHere) {
                        item(key = "home-start-here") {
                            EvoCard(modifier = Modifier.evoGeometry("home-start-here")) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(
                                        "Start here",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary,
                                    )
                                    Spacer(Modifier.height(EvoTokens.Space8))
                                    Text(
                                        "Load the Discipline Template or add one habit to begin your ledger.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.textSecondary,
                                    )
                                    Spacer(Modifier.height(EvoTokens.Space12))
                                    Row(horizontalArrangement = Arrangement.spacedBy(EvoTokens.Space12)) {
                                        EvoButton(
                                            text = "Discipline Template",
                                            onClick = {
                                                scope.launch { container.repository.seedFullDisciplineTemplate() }
                                            },
                                            primary = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .evoGeometry("home-start-template"),
                                        )
                                        EvoButton(
                                            text = "Add Habit",
                                            onClick = { showAddHabit = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .evoGeometry("home-start-add-habit"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HomeWidgets.SCORE -> item(key = "home-today-progress") {
                    EvoCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            ProgressRing(
                                progress = todayProgress.fraction,
                                diameter = EvoTokens.ProgressRingDiameter,
                                strokeWidth = 8.dp,
                            ) {
                                Text(
                                    "${todayProgress.percent}%",
                                    fontFamily = LocalNumericFontFamily.current,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary,
                                )
                            }
                            Spacer(Modifier.size(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${todayProgress.done} / ${todayProgress.active}",
                                    fontFamily = LocalNumericFontFamily.current,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    if (todayProgress.active == 0) "No habits active today" else "habits completed today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                )
                                if (delta != null) {
                                    Spacer(Modifier.height(8.dp))
                                    DeltaPill(delta = delta)
                                }
                            }
                        }
                    }
                }
                HomeWidgets.STREAK -> item(key = "home-stat-tiles") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                        StatTile(
                            value = "$streak",
                            caption = "Day Streak",
                            icon = LucideIcons.Flame,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = "$monthCompletion%",
                            caption = "This Month %",
                            icon = LucideIcons.CalendarCheck,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = "${goals.size}",
                            caption = "Goals",
                            icon = LucideIcons.Target,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button, onClick = onOpenReview),
                        )
                    }
                }
                HomeWidgets.NOW_NEXT -> item(key = "home-next-up") {
                    NextUpCard(
                        habits = activeToday,
                        logs = logs,
                        blocks = blocks,
                        epochDay = epochDay,
                        onCheck = { habit -> onHabitCheck(habit) },
                        onOpenPlan = onOpenToday,
                    )
                }
                HomeWidgets.TOP3 -> item(key = "home-top-three") {
                    TopThreeWidget(
                        tasks = tasks,
                        onToggle = { task -> scope.launch { container.repository.toggleTask(task) } },
                        onOpenPlan = onOpenToday,
                    )
                }
                HomeWidgets.WEEK_FOCUS -> item(key = "home-week-focus") {
                    WeekFocusCard(
                        focus = review?.nextWeekFocus.orEmpty(),
                        onOpenReview = onOpenReview,
                    )
                }
                HomeWidgets.WEEK_RINGS -> item(key = "home-week-rings") {
                    WeekRingsCard(habits = habits, logs = logs, today = today)
                }
                HomeWidgets.QUICK_LOGS -> item(key = "home-quick-actions") {
                    Column(Modifier.fillMaxWidth()) {
                        SectionTitle("Quick Actions")
                        Spacer(Modifier.height(EvoTokens.Space8))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                            QuickAction(
                                label = "Add habit",
                                icon = LucideIcons.Plus,
                                onClick = { showAddHabit = true },
                                modifier = Modifier.weight(1f),
                            )
                            QuickAction(
                                label = "Insights",
                                icon = LucideIcons.ChartNoAxesColumnIncreasing,
                                onClick = onOpenReview,
                                modifier = Modifier.weight(1f),
                            )
                            QuickAction(
                                label = "Plan day",
                                icon = LucideIcons.CalendarDays,
                                onClick = onOpenToday,
                                modifier = Modifier.weight(1f),
                            )
                            QuickAction(
                                label = "Debrief",
                                icon = LucideIcons.Moon,
                                onClick = { showDebrief = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                HomeWidgets.HEATMAP -> item(key = "home-heatmap") {
                    HomeHeatmapCard(habits = habits, logs = logs, today = today)
                }
                HomeWidgets.INSIGHTS -> item(key = "home-insights") {
                    HomeInsightsCard(
                        habits = habits,
                        logs = logs,
                        notes = notes,
                        today = today,
                        waterGoal = settings.waterGoal,
                    )
                }
                HomeWidgets.INTENTION -> item(key = "home-intention") {
                    IntentionCard(
                        intentionDay = settings.dailyIntentionDay,
                        intentionText = settings.dailyIntentionText,
                        epochDay = epochDay,
                        onSave = { text ->
                            scope.launch { container.settings.setDailyIntention(epochDay, text) }
                        },
                    )
                }
            }
        }
        val lastDataDay = maxOf(
            logs.maxOfOrNull { it.epochDay } ?: 0L,
            notes.maxOfOrNull { it.epochDay } ?: 0L,
        )
        val awayDays = if (lastDataDay == 0L) 0 else (epochDay - lastDataDay).toInt()
        if (awayDays >= 3) item(key = "home-comeback") {
            ComebackCard(
                awayDays = awayDays,
                onPlan = onOpenToday,
            )
        }
        if (!showStartHere) item(key = "home-habits-title") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Today's habits", modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenHabits, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("View All", color = tokens.accentText)
                }
            }
        }
        if (!showStartHere) item(key = "home-habit-list") {
            EvoCard(contentPadding = 0.dp) {
                if (activeToday.isEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "No habits active today",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Add a habit to start building your daily ledger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { showAddHabit = true }) { Text("Add habit") }
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(EvoTokens.Space8),
                        verticalArrangement = Arrangement.spacedBy(EvoTokens.Space8),
                    ) {
                        activeToday.forEach { habit ->
                            val log = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epochDay }
                            val valueHabit = habit.cellMode == HabitCellMode.TIME_OR_VALUE
                            TodayHabitCard(
                                habit = habit,
                                log = log,
                                onCheck = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onHabitCheck(habit)
                                },
                                onLongPress = { onHabitLongPress(habit) },
                                onIncrement = if (valueHabit) {
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onHabitIncrement(habit)
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
        item(key = "home-mood") {
            MoodEmojiRow(
                scale = settings.moodScale,
                labelsJson = settings.moodLabelsJson,
                selectedScore = note?.moodScore,
                onSelect = { score ->
                    scope.launch { container.repository.setMood(epochDay, score) }
                },
                onClear = { scope.launch { container.repository.setMood(epochDay, null) } },
            )
        }
        item(key = "home-mantra") {
            EditableMantraCard(
                quote = settings.quoteText,
                onEdit = { editMantra = true },
            )
        }
        item(key = "home-bottom-space") {
            Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("home-end"))
        }
    }

    if (showAddHabit) {
        HabitEditorDialog(
            initial = null,
            onDismiss = { showAddHabit = false },
            onSave = { habit ->
                scope.launch {
                    container.repository.addHabit(
                        title = habit.title,
                        icon = habit.icon,
                        cellMode = habit.cellMode,
                        targetHint = habit.targetHint,
                        valueFirst = habit.valueFirst,
                    )
                }
                showAddHabit = false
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

    if (showDebrief) {
        DebriefSheet(
            date = today,
            existingNoteText = note?.notesText.orEmpty(),
            existingMood = note?.moodScore,
            moodScale = settings.moodScale,
            onDismiss = { showDebrief = false },
            onSave = { worked, tomorrow, mood ->
                scope.launch {
                    val existing = note?.notesText.orEmpty()
                    val entry = buildString {
                        if (existing.isNotBlank()) append(existing).append("\n\n")
                        append("Debrief · ${DateLedger.formatDate(today)}")
                        if (worked.isNotBlank()) append("\nWorked: ").append(worked)
                        if (tomorrow.isNotBlank()) append("\nTomorrow: ").append(tomorrow)
                    }
                    container.repository.setNoteText(epochDay, entry)
                    if (mood != null) container.repository.setMood(epochDay, mood)
                    if (tomorrow.isNotBlank()) {
                        container.settings.setDailyIntention(epochDay + 1, tomorrow)
                    }
                }
            },
        )
    }

    if (editMantra) {
        MantraEditorDialog(
            initial = settings.quoteText,
            onDismiss = { editMantra = false },
            onSave = { quote ->
                scope.launch { container.settings.setQuoteText(quote) }
                editMantra = false
            },
        )
    }
}

/** COMEBACK-01: a factual welcome back - no guilt, no lost-streak theatre. */
@Composable
private fun ComebackCard(awayDays: Int, onPlan: () -> Unit) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth().evoGeometry("home-comeback-card")) {
        Text(
            "WELCOME BACK",
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (awayDays == 1) "One day away." else "$awayDays days away.",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "Nothing is lost. Streaks restart from the next check-in, and skipped days stay neutral.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        TextButton(onClick = onPlan) { Text("Plan today", color = tokens.accentText) }
    }
}

/** HOME-01: the one thing to do next, derived from live data rather than a fixed slot. */
@Composable
private fun NextUpCard(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    blocks: List<DailyTimeBlockEntity>,
    epochDay: Long,
    onCheck: (HabitEntity) -> Unit,
    onOpenPlan: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val doneIds = logs.asSequence()
        .filter { it.epochDay == epochDay && it.status == HabitStatus.DONE }
        .map { it.habitId }
        .toSet()
    val nextHabit = habits.firstOrNull { it.id !in doneIds }
    val nextBlock = blocks.firstOrNull { !it.isCompleted }
    EvoCard(modifier = Modifier.fillMaxWidth().evoGeometry("home-next-up-card")) {
        when {
            nextHabit != null -> {
                Text("NEXT UP", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(Modifier.height(4.dp))
                Text(
                    nextHabit.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "One tap closes the loop; the card advances on its own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                EvoButton(
                    text = "Mark done",
                    onClick = { onCheck(nextHabit) },
                    primary = true,
                    modifier = Modifier.fillMaxWidth().evoGeometry("home-next-up-check"),
                )
            }
            nextBlock != null -> {
                Text("NEXT BLOCK", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${nextBlock.startTime}–${nextBlock.endTime}",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.accentText,
                )
                Text(
                    nextBlock.title.ifBlank { "Untitled block" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textPrimary,
                )
                TextButton(onClick = onOpenPlan) { Text("Open plan") }
            }
            else -> {
                Text("ALL CLEAR", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Nothing is waiting on you.",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Plan tomorrow, or take the win and rest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                TextButton(onClick = onOpenPlan) { Text("Open plan") }
            }
        }
    }
}

/** HOME-01: today's top three, checkable straight from the dashboard. */
@Composable
private fun TopThreeWidget(
    tasks: List<DailyTaskEntity>,
    onToggle: (DailyTaskEntity) -> Unit,
    onOpenPlan: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val top = tasks.filter { it.slotType in TaskSlot.TOP3 && it.title.isNotBlank() }
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Top 3", modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenPlan) { Text("Plan", color = tokens.accentText) }
        }
        if (top.isEmpty()) {
            Text(
                "Name the three tasks that would make today count.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        } else {
            top.forEach { task ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Checkbox) { onToggle(task) }
                        .heightIn(min = 44.dp)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (task.isCompleted) LucideIcons.CircleCheck else LucideIcons.Circle,
                        contentDescription = null,
                        tint = if (task.isCompleted) tokens.success else tokens.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.isCompleted) tokens.textMuted else tokens.textPrimary,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** HOME-01: the one-line weekly focus from the weekly review, surfaced where it is used. */
@Composable
private fun WeekFocusCard(focus: String, onOpenReview: () -> Unit) {
    val tokens = LocalExecutingTokens.current
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Text("WEEKLY FOCUS", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
        Spacer(Modifier.height(4.dp))
        Text(
            focus.ifBlank { "Set one line to steer the week." },
            style = MaterialTheme.typography.titleMedium,
            color = tokens.textPrimary,
        )
        TextButton(onClick = onOpenReview) { Text("Open weekly review") }
    }
}

/** HOME-01: seven small rings, one per day, so the week reads at a glance. */
@Composable
private fun WeekRingsCard(habits: List<HabitEntity>, logs: List<HabitLogEntity>, today: LocalDate) {
    val tokens = LocalExecutingTokens.current
    val days = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val values = remember(habits, logs, days) {
        days.map { HomeMetrics.completionForDay(habits, logs, it.toEpochDay()) }
    }
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Text("SEVEN DAYS", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Seven day completion rings, ${days.first()} to ${days.last()}"
                },
            horizontalArrangement = Arrangement.spacedBy(EvoTokens.Space8),
        ) {
            days.forEachIndexed { index, day ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProgressRing(
                        progress = values[index],
                        diameter = 34.dp,
                        strokeWidth = 4.dp,
                    ) {
                        Text(
                            "${(values[index] * 100f).roundToInt()}",
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        day.dayOfWeek.name.take(1),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                    )
                }
            }
        }
    }
}

/** HOME-01: 12 weeks x 7 days, one cell per day, opacity by completion. */
@Composable
private fun HomeHeatmapCard(habits: List<HabitEntity>, logs: List<HabitLogEntity>, today: LocalDate) {
    val tokens = LocalExecutingTokens.current
    val weeks = 12
    val daysPerWeek = 7
    val start = remember(today) { today.minusDays((weeks * daysPerWeek - 1).toLong()) }
    val values = remember(habits, logs, start) {
        (0 until weeks * daysPerWeek).map { offset ->
            HomeMetrics.completionForDay(habits, logs, start.plusDays(offset.toLong()).toEpochDay())
        }
    }
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Text("12-WEEK HEATMAP", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
        Spacer(Modifier.height(10.dp))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .semantics {
                    contentDescription = "Twelve week heatmap; brighter cells mean more active habits were completed"
                },
        ) {
            val gap = 2.dp.toPx()
            val cell = ((size.width - gap * (weeks - 1)) / weeks)
                .coerceAtMost((size.height - gap * (daysPerWeek - 1)) / daysPerWeek)
            val gridWidth = cell * weeks + gap * (weeks - 1)
            val left = ((size.width - gridWidth) / 2f).coerceAtLeast(0f)
            values.forEachIndexed { index, value ->
                val week = index / daysPerWeek
                val day = index % daysPerWeek
                val colour = if (value <= 0.001f) {
                    tokens.hairline
                } else {
                    tokens.accent.copy(alpha = 0.25f + 0.75f * value.coerceIn(0f, 1f))
                }
                drawRoundRect(
                    color = colour,
                    topLeft = Offset(left + week * (cell + gap), day * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(
                DateLedger.formatDate(start),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                DateLedger.formatDate(today),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textMuted,
            )
        }
    }
}

/** HOME-01: local observations only - what happened, never advice. */
@Composable
private fun HomeInsightsCard(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    notes: List<Com.Evorez.executing.data.DailyNoteEntity>,
    today: LocalDate,
    waterGoal: Int,
) {
    val tokens = LocalExecutingTokens.current
    val observations = remember(habits, logs, notes, today, waterGoal) {
        HomeMetrics.observations(habits, logs, notes, today, waterGoal)
    }
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Text("OBSERVATIONS", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
        Spacer(Modifier.height(6.dp))
        if (observations.isEmpty()) {
            Text(
                "Fourteen recorded days unlock local observations. Nothing leaves this device.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
        } else {
            observations.forEach { line ->
                Text(
                    "· $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}

/** HOME-01: one line of intent for today, saved locally like every other setting. */
@Composable
private fun IntentionCard(
    intentionDay: Long,
    intentionText: String,
    epochDay: Long,
    onSave: (String) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(intentionText) { mutableStateOf(intentionText) }
    val current = if (intentionDay == epochDay) intentionText.trim() else ""
    EvoCard(modifier = Modifier.fillMaxWidth()) {
        Text("TODAY'S INTENTION", style = MaterialTheme.typography.labelMedium, color = tokens.textMuted)
        Spacer(Modifier.height(4.dp))
        if (!editing) {
            Text(
                current.ifBlank { "One line about the day you intend to have." },
                style = MaterialTheme.typography.titleMedium,
                color = if (current.isBlank()) tokens.textSecondary else tokens.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = { draft = current; editing = true }) {
                Text(if (current.isBlank()) "Set intention" else "Edit", color = tokens.accentText)
            }
        } else {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(120) },
                label = { Text("Intention") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { editing = false }) { Text("Cancel") }
                TextButton(onClick = {
                    onSave(draft.trim())
                    editing = false
                }) { Text("Save", color = tokens.accentText) }
            }
        }
    }
}

/**
 * One habit on the Today screen. The card itself is a 64dp row, the check target is 48dp, and the
 * whole card answers a horizontal swipe as well, so the loop is one gesture either way.
 */
@Composable
private fun TodayHabitCard(
    habit: HabitEntity,
    log: HabitLogEntity?,
    onCheck: () -> Unit,
    onLongPress: () -> Unit,
    onIncrement: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val valueHabit = onIncrement != null
    val done = log?.status == HabitStatus.DONE
    val missed = log?.status == HabitStatus.MISSED
    val progress = if (valueHabit) HabitValueMath.progressText(log?.shortValue, habit.targetHint) else null
    val fill by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "habit-check-fill",
    )
    val cardColor by animateColorAsState(
        targetValue = when {
            done -> tokens.success.copy(alpha = 0.10f)
            missed -> tokens.danger.copy(alpha = 0.08f)
            else -> tokens.cardElevated
        },
        animationSpec = if (reducedMotion) snap() else tween(220),
        label = "habit-card-color",
    )
    val swipeThreshold = with(density) { 56.dp.toPx() }
    val swipeX = remember(habit.id) { androidx.compose.animation.core.Animatable(0f) }
    val shape = RoundedCornerShape(16.dp)
    val description = buildString {
        append(habit.title)
        append(", ")
        append(
            when {
                done && valueHabit -> "done, " + (progress ?: "logged")
                done -> "done"
                missed -> "missed"
                valueHabit -> progress ?: "not logged"
                else -> "not logged"
            },
        )
    }

    Row(
        modifier
            .fillMaxWidth()
            .offset { IntOffset(swipeX.value.roundToInt(), 0) }
            .clip(shape)
            .background(cardColor)
            .border(1.dp, if (done) tokens.success.copy(alpha = 0.55f) else tokens.hairline, shape)
            .pointerInput(habit.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (swipeX.value >= swipeThreshold) onCheck()
                        scope.launch { swipeX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                    },
                    onDragCancel = { scope.launch { swipeX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) } },
                ) { change, dragAmount ->
                    change.consume()
                    val next = (swipeX.value + dragAmount).coerceIn(0f, swipeThreshold)
                    scope.launch { swipeX.snapTo(next) }
                }
            }
            .heightIn(min = 64.dp)
            .combinedClickable(
                role = Role.Button,
                onClick = onCheck,
                onLongClick = onLongPress,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                habit.icon,
                style = MaterialTheme.typography.titleMedium,
                color = if (done) tokens.textSecondary else tokens.textPrimary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                habit.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (done) tokens.textSecondary else tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
                valueHabit && progress != null -> progress
                valueHabit -> habit.targetHint.ifBlank { "Tap +1 to log" }
                done -> "Completed"
                missed -> "Missed"
                habit.targetHint.isNotBlank() -> habit.targetHint
                else -> ""
            }
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = if (valueHabit) LocalNumericFontFamily.current else null,
                    color = if (done || missed) tokens.textMuted else tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        if (onIncrement != null) {
            QuickIncrementButton(onClick = onIncrement)
            Spacer(Modifier.width(8.dp))
        }
        HabitCheckButton(
            done = done,
            fill = fill,
            onClick = onCheck,
            label = if (done) "Mark ${habit.title} as not done" else "Mark ${habit.title} as done",
        )
    }
}

/** The 48dp completion target: fills with a circular sweep as the habit is completed. */
@Composable
private fun HabitCheckButton(
    done: Boolean,
    fill: Float,
    onClick: () -> Unit,
    label: String,
) {
    val tokens = LocalExecutingTokens.current
    val iconTint by animateColorAsState(
        targetValue = if (done) tokens.success else tokens.textMuted,
        animationSpec = tween(220),
        label = "habit-check-tint",
    )
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tokens.success.copy(alpha = 0.14f * fill))
            .border(1.dp, if (done) tokens.success else tokens.hairline, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (fill > 0.01f) {
                drawArc(
                    color = tokens.success.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f * fill,
                    useCenter = true,
                )
            }
        }
        Icon(
            LucideIcons.Check,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** The "+1" of a value habit: a 48dp target, so it is as reachable as the check button. */
@Composable
private fun QuickIncrementButton(onClick: () -> Unit) {
    val tokens = LocalExecutingTokens.current
    Box(
        Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surface)
            .border(1.dp, tokens.hairline, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Add one" }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "+1",
            fontFamily = LocalNumericFontFamily.current,
            style = MaterialTheme.typography.titleSmall,
            color = tokens.accentText,
            maxLines = 1,
        )
    }
}

/** One tap on an emoji logs the mood: no sheet, no confirm step. */
@Composable
internal fun MoodEmojiRow(
    scale: String,
    labelsJson: String,
    selectedScore: Int?,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val haptic = LocalHapticFeedback.current
    val labels = remember(labelsJson) { MoodLabels.decode(labelsJson) }
    val levels = remember(scale, labels) { MoodScale.levels(scale, labels) }
    EvoCard {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Mood today",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                    )
                    Text(
                        if (selectedScore == null) {
                            "Tap one to log today's mood."
                        } else {
                            "Logged for today."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                if (selectedScore != null) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Clear", color = tokens.textSecondary) }
                }
            }
            Spacer(Modifier.height(EvoTokens.Space8))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EvoTokens.Space8),
            ) {
                levels.forEach { level ->
                    val selected = selectedScore == level.score
                    val emojiShape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(emojiShape)
                            .background(if (selected) tokens.accent.copy(alpha = 0.20f) else tokens.cardElevated)
                            .border(1.dp, if (selected) tokens.accent else tokens.hairline, emojiShape)
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(level.score)
                            }
                            .semantics { contentDescription = "Mood ${level.score}: ${level.label}" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(level.emoji, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(
        modifier = modifier
            .heightIn(min = 86.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = EvoTokens.Space8,
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accentText, modifier = Modifier.size(23.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Original deterministic vector landscape: no bitmap or network asset.
 *
 * [collapse] is 0 at rest and 1 once the Today list has scrolled: the hero folds from
 * [EvoTokens.HeroHeight] to [EvoTokens.HeroCompactHeight], which hands the day's habits the space
 * back instead of pinning a banner above them.
 */
@Composable
fun EvorezMountainHero(
    modifier: Modifier = Modifier,
    collapse: Float = 0f,
) {
    val tokens = LocalExecutingTokens.current
    val folded = collapse.coerceIn(0f, 1f)
    val height = EvoTokens.HeroHeight + (EvoTokens.HeroCompactHeight - EvoTokens.HeroHeight) * folded
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(EvoTokens.HeroRadius))
            .evoGeometry("home-hero")
            .background(tokens.card)
            .semantics { contentDescription = "Mountain ridges beneath a red sun" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(tokens.card)
            val sunCenter = Offset(w * 0.76f, h * 0.29f)
            val sunRadius = h * 0.16f
            drawCircle(
                color = tokens.accent,
                radius = sunRadius,
                center = sunCenter,
            )
            val back = Path().apply {
                moveTo(0f, h * 0.79f)
                lineTo(w * 0.12f, h * 0.52f)
                lineTo(w * 0.23f, h * 0.72f)
                lineTo(w * 0.39f, h * 0.34f)
                lineTo(w * 0.52f, h * 0.68f)
                lineTo(w * 0.65f, h * 0.45f)
                lineTo(w * 0.79f, h * 0.72f)
                lineTo(w * 0.90f, h * 0.53f)
                lineTo(w, h * 0.75f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(back, tokens.cardElevated)
            drawPath(
                back,
                color = tokens.accentText,
                style = Stroke(width = 1.dp.toPx()),
            )
            val middle = Path().apply {
                moveTo(0f, h * 0.84f)
                lineTo(w * 0.20f, h * 0.59f)
                lineTo(w * 0.36f, h * 0.79f)
                lineTo(w * 0.57f, h * 0.48f)
                lineTo(w * 0.73f, h * 0.76f)
                lineTo(w * 0.88f, h * 0.60f)
                lineTo(w, h * 0.80f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(middle, tokens.surface)
            drawPath(
                middle,
                color = tokens.accentText,
                style = Stroke(width = 1.dp.toPx()),
            )
            val front = Path().apply {
                moveTo(0f, h * 0.89f)
                lineTo(w * 0.16f, h * 0.66f)
                lineTo(w * 0.31f, h * 0.83f)
                lineTo(w * 0.49f, h * 0.57f)
                lineTo(w * 0.66f, h * 0.82f)
                lineTo(w * 0.82f, h * 0.64f)
                lineTo(w, h * 0.86f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(front, tokens.background)
            drawPath(
                front,
                color = tokens.accentText,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Text(
            "EXECUTE THE DAY",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .graphicsLayer { alpha = (1f - folded * 1.5f).coerceIn(0f, 1f) },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun EditableMantraCard(
    quote: String,
    onEdit: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onEdit),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "MANTRA",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            MantraText(quote = quote)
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
private fun MantraText(quote: String) {
    val tokens = LocalExecutingTokens.current
    val phrase = "future you"
    val index = quote.lowercase(Locale.ENGLISH).indexOf(phrase)
    if (index >= 0) {
        val end = (index + phrase.length).let { base ->
            if (quote.getOrNull(base) == '.') base + 1 else base
        }
        val annotated = buildAnnotatedString {
            append(quote.substring(0, index))
            withStyle(SpanStyle(color = tokens.accentText, fontWeight = FontWeight.Bold)) {
                append(quote.substring(index, end))
            }
            append(quote.substring(end))
        }
        Text(
            annotated,
            style = MaterialTheme.typography.titleLarge,
            fontStyle = FontStyle.Italic,
            color = tokens.textPrimary,
        )
    } else {
        val annotated = buildAnnotatedString {
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(quote) }
            if (quote.isNotBlank()) append("\n")
            append("Become your ")
            withStyle(SpanStyle(color = tokens.accentText, fontWeight = FontWeight.Bold)) {
                append("future you.")
            }
        }
        Text(
            annotated,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun MantraEditorDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var quote by rememberSaveable(initial) { mutableStateOf(initial) }
    EvoSheetDialog(
        onDismissRequest = onDismiss,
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

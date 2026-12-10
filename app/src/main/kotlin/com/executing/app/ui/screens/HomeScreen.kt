@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.executing.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitCellMode
import com.executing.app.core.HabitStats
import com.executing.app.core.HabitStatus
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.PresetQuotes
import com.executing.app.core.UiSettings
import com.executing.app.core.evorezGreeting
import com.executing.app.core.evorezGreetingSubtitle
import com.executing.app.core.habitDayDelta
import com.executing.app.core.habitDayProgress
import com.executing.app.data.AppContainer
import com.executing.app.data.HabitEntity
import com.executing.app.data.HabitLogEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.DeltaPill
import com.executing.app.ui.components.EvoButton
import com.executing.app.ui.components.EvoCard
import com.executing.app.ui.components.evoGeometry
import com.executing.app.ui.components.ProgressRing
import com.executing.app.ui.components.SectionTitle
import com.executing.app.ui.components.StatTile
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.EvoTokens
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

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
    var showMood by rememberSaveable { mutableStateOf(false) }
    var showAddHabit by rememberSaveable { mutableStateOf(false) }
    var editMantra by rememberSaveable { mutableStateOf(false) }
    var cellEditor by remember { mutableStateOf<CellEditorState?>(null) }
    val haptic = LocalHapticFeedback.current
    val tokens = LocalExecutingTokens.current
    // U2: the zero-habit Start Here card is a first-emission affordance, not a
    // permanent empty-state replacement. It retires only when the ledger emits
    // a habit; cancelling the Add Habit dialog therefore keeps the card.
    var startHerePending by rememberSaveable { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(habits.isNotEmpty()) {
        if (habits.isNotEmpty()) startHerePending = false
    }

    fun onHabitTap(habit: HabitEntity) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE && habit.valueFirst) {
            cellEditor = CellEditorState(
                habit = habit,
                epochDay = epochDay,
                current = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epochDay },
            )
        } else {
            scope.launch { container.repository.cycleHabitLog(habit, epochDay) }
        }
    }

    fun onHabitLongPress(habit: HabitEntity) {
        if (habit.cellMode == HabitCellMode.TIME_OR_VALUE) {
            cellEditor = CellEditorState(
                habit = habit,
                epochDay = epochDay,
                current = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epochDay },
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EvoTokens.ScreenPadding,
            end = EvoTokens.ScreenPadding,
            top = EvoTokens.Space8,
            bottom = 0.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(EvoTokens.SectionGap),
    ) {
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
        if (startHerePending && habits.isEmpty()) {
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
        item(key = "home-hero") {
            EvorezMountainHero()
        }
        item(key = "home-today-progress") {
            EvoCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(
                        progress = todayProgress.fraction,
                        diameter = EvoTokens.ProgressRingDiameter,
                        strokeWidth = 8.dp,
                    ) {
                        Text(
                            "${todayProgress.percent}%",
                            fontFamily = NumericFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                        )
                    }
                    Spacer(Modifier.size(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${todayProgress.done} / ${todayProgress.active}",
                            fontFamily = NumericFont,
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
        item(key = "home-stat-tiles") {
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
        val showStartHere = startHerePending && habits.isEmpty()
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
                    Column(Modifier.fillMaxWidth()) {
                        activeToday.forEachIndexed { index, habit ->
                            val log = logs.firstOrNull { it.habitId == habit.id && it.epochDay == epochDay }
                            TodayHabitRow(
                                habit = habit,
                                log = log,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onHabitTap(habit)
                                },
                                onLongClick = { onHabitLongPress(habit) },
                            )
                            if (index != activeToday.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .padding(horizontal = EvoTokens.Space16)
                                        .background(tokens.hairline),
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "home-quick-actions") {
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
                        label = "Log mood",
                        icon = LucideIcons.Smile,
                        onClick = { showMood = true },
                        modifier = Modifier.weight(1f),
                    )
                    QuickAction(
                        label = "Plan day",
                        icon = LucideIcons.CalendarDays,
                        onClick = onOpenToday,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item(key = "home-mood-prompt") {
            EvoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Button) { showMood = true },
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = note?.moodScore?.let { score ->
                            "${MoodScale.emoji(settings.moodScale, score)}  "
                        }.orEmpty() + "How are you feeling?",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (note?.moodScore == null) "Log mood" else "Update",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.accentText,
                    )
                }
            }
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

    if (showMood) {
        MoodCheckInSheet(
            scale = settings.moodScale,
            labelsJson = settings.moodLabelsJson,
            selectedScore = note?.moodScore,
            onDismiss = { showMood = false },
            onSelect = { score ->
                scope.launch { container.repository.setMood(epochDay, score) }
                showMood = false
            },
            onClear = {
                scope.launch { container.repository.setMood(epochDay, null) }
                showMood = false
            },
        )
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

@Composable
private fun TodayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val statusText = log?.shortValue?.takeIf { it.isNotBlank() } ?: when (log?.status) {
        HabitStatus.DONE -> "✓"
        HabitStatus.MISSED -> "✗"
        else -> ""
    }
    val statusColor = when (log?.status) {
        HabitStatus.DONE -> tokens.success
        HabitStatus.MISSED -> tokens.danger
        else -> tokens.textMuted
    }
    val description = buildString {
        append(habit.title)
        append(", ")
        append(
            when (log?.status) {
                HabitStatus.DONE -> "done"
                HabitStatus.MISSED -> "missed"
                else -> "not logged"
            },
        )
        if (statusText.isNotBlank() && statusText != "✓" && statusText != "✗") {
            append(", ")
            append(statusText)
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = EvoTokens.HomeHabitRowHeight)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = EvoTokens.Space16, vertical = EvoTokens.Space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(habit.icon, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.size(EvoTokens.CardGap))
        Column(Modifier.weight(1f)) {
            Text(
                habit.title,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (habit.targetHint.isNotBlank()) {
                Text(
                    habit.targetHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        Box(
            Modifier
                .size(34.dp)
                .background(
                    if (log == null) tokens.cardElevated else statusColor.copy(alpha = 0.13f),
                    RoundedCornerShape(EvoTokens.ControlRadius),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (statusText.isEmpty()) {
                Box(
                    Modifier
                        .size(EvoTokens.Space8)
                        .background(tokens.hairline, RoundedCornerShape(999.dp)),
                )
            } else {
                Text(
                    statusText,
                    fontFamily = NumericFont,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 3.dp),
                )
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

/** Original deterministic vector landscape: no bitmap or network asset. */
@Composable
fun EvorezMountainHero(modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(EvoTokens.HeroHeight)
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
                brush = Brush.radialGradient(
                    colors = listOf(
                        tokens.accent.copy(alpha = 0.48f),
                        tokens.accent.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = sunCenter,
                    radius = sunRadius * 2.1f,
                ),
                radius = sunRadius * 2.1f,
                center = sunCenter,
            )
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
                brush = Brush.linearGradient(
                    listOf(tokens.accentText.copy(alpha = 0.42f), Color.Transparent),
                ),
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
                brush = Brush.linearGradient(
                    listOf(tokens.accentText.copy(alpha = 0.32f), Color.Transparent),
                ),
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
                brush = Brush.linearGradient(
                    listOf(tokens.accentText.copy(alpha = 0.24f), Color.Transparent),
                ),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Text(
            "EXECUTE THE DAY",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
        )
    }
}

@Composable
private fun MoodCheckInSheet(
    scale: String,
    labelsJson: String,
    selectedScore: Int?,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val labels = remember(labelsJson) { MoodLabels.decode(labelsJson) }
    val levels = remember(scale, labels) { MoodScale.levels(scale, labels) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.card,
    ) {
        EvoCard(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            contentPadding = 16.dp,
        ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "How are you feeling?",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Saved to today's journal entry.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            levels.forEach { level ->
                val selected = selectedScore == level.score
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) tokens.accent.copy(alpha = 0.18f) else tokens.cardElevated)
                        .clickable(role = Role.Button) { onSelect(level.score) }
                        .padding(horizontal = EvoTokens.Space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(level.emoji, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.size(12.dp))
                    Text(
                        level.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) tokens.accentText else tokens.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            LucideIcons.Check,
                            contentDescription = "Selected",
                            tint = tokens.accentText,
                        )
                    }
                }
            }
            if (selectedScore != null) {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Clear today's mood", color = tokens.textSecondary) }
            }
        }
        }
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
    AlertDialog(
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

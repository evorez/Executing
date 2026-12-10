@file:OptIn(ExperimentalMaterial3Api::class)

package com.executing.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.HabitStats
import com.executing.app.core.HomeMetrics
import com.executing.app.core.HomeWidgets
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.TaskSlot
import com.executing.app.core.TimeLedger
import com.executing.app.core.UiSettings
import com.executing.app.data.AppContainer
import com.executing.app.data.DailyNoteEntity
import com.executing.app.data.DailyTaskEntity
import com.executing.app.data.DailyTimeBlockEntity
import com.executing.app.data.HabitEntity
import com.executing.app.data.HabitLogEntity
import com.executing.app.data.Settings
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.CompletionRing
import com.executing.app.ui.components.DebouncedTextField
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.l3Glass
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.LocalDisplayFontFamily
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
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
) {
    val dao = container.database.dao()
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val epochDay = today.toEpochDay()
    val historyStart = remember(today) { HomeMetrics.weekStart(today).minusWeeks(11).toEpochDay() }
    val week = remember(today) { DateLedger.isoWeek(today) }
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(historyStart, epochDay) {
        dao.observeHabitLogs(historyStart, epochDay)
    }.collectAsLoadState()
    val notesState = remember(historyStart, epochDay) {
        dao.observeNotesInRange(historyStart, epochDay)
    }.collectAsLoadState()
    val tasksState = remember(epochDay) { dao.observeTasks(epochDay) }.collectAsLoadState()
    val noteState = remember(epochDay) { dao.observeNote(epochDay) }.collectAsLoadState()
    val blocksState = remember(epochDay) { dao.observeTimeBlocks(epochDay) }.collectAsLoadState()
    val reviewState = remember(week) {
        dao.observeWeeklyReview(week.first, week.second)
    }.collectAsLoadState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val notesReady = notesState.readyState()
    val tasksReady = tasksState.readyState()
    val noteReady = noteState.readyState()
    val blocksReady = blocksState.readyState()
    val reviewReady = reviewState.readyState()
    if (
        habitsReady == null || logsReady == null || notesReady == null ||
        tasksReady == null || noteReady == null || blocksReady == null || reviewReady == null
    ) {
        Column(modifier = modifier.fillMaxWidth().padding(12.dp)) {
            BlankLoadingCard()
        }
        return
    }
    val habits = habitsReady.value
    val logs = logsReady.value
    val historyNotes = notesReady.value
    val tasks = tasksReady.value
    val note = noteReady.value
    val blocks = blocksReady.value
    val weekReview = reviewReady.value
    val execution = HomeMetrics.dailyExecution(
        habits = habits,
        logs = logs,
        tasks = tasks,
        note = note,
        waterGoal = settings.waterGoal,
        epochDay = epochDay,
    )
    val now by produceState(initialValue = LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000L)
        }
    }
    var showLayout by rememberSaveable { mutableStateOf(false) }
    var showScoreInfo by rememberSaveable { mutableStateOf(false) }
    val order = remember(uiSettings.homeWidgetOrder) { HomeWidgets.decodeOrder(uiSettings.homeWidgetOrder) }
    val hidden = remember(uiSettings.homeHiddenWidgets) { HomeWidgets.decodeHidden(uiSettings.homeHiddenWidgets) }
    val visible = order.filterNot { it in hidden }

    LaunchedEffect(week) {
        container.repository.ensureWeeklyReview(week.first, week.second)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "home-header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Home",
                        style = MaterialTheme.typography.headlineSmall,
                        color = LocalExecutingTokens.current.textPrimary,
                    )
                    Text(
                        DateLedger.formatDate(today),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalExecutingTokens.current.textSecondary,
                    )
                }
                IconButton(
                    onClick = { showLayout = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        LucideIcons.SlidersHorizontal,
                        contentDescription = "Edit Home layout",
                        tint = LocalExecutingTokens.current.textPrimary,
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item(key = "home-empty-layout") {
                EmptyState(
                    title = "Home is a blank canvas",
                    body = "Every widget is hidden. Open the layout editor to bring back the ones you use.",
                    icon = LucideIcons.House,
                    actions = {
                        SmallAction("Edit Home layout", { showLayout = true }, tone = PillTone.MINT)
                    },
                )
            }
        }
        items(visible, key = { it }) { widget ->
            HomeWidget(
                id = widget,
                habits = habits,
                logs = logs,
                historyNotes = historyNotes,
                tasks = tasks,
                note = note,
                blocks = blocks,
                settings = settings,
                execution = execution,
                weekFocus = weekReview?.nextWeekFocus.orEmpty(),
                now = now,
                today = today,
                onShowScoreInfo = { showScoreInfo = true },
                onOpenReview = onOpenReview,
                onOpenToday = onOpenToday,
                onMood = { score -> scope.launch { container.repository.setMood(epochDay, score) } },
                onSleep = { hours -> scope.launch { container.repository.setSleepHours(epochDay, hours) } },
                onWater = { scope.launch { container.repository.incrementWater(epochDay) } },
                onToggleTask = { task -> scope.launch { container.repository.toggleTask(task) } },
                onSaveIntention = { text ->
                    scope.launch { container.settings.setDailyIntention(epochDay, text) }
                },
            )
        }
    }

    if (showScoreInfo) {
        ScoreExplanationDialog(
            execution = execution,
            onDismiss = { showScoreInfo = false },
        )
    }
    if (showLayout) {
        HomeLayoutSheet(
            uiSettings = uiSettings,
            onDismiss = { showLayout = false },
            onUpdate = onUpdateUiSettings,
        )
    }
}

@Composable
private fun HomeWidget(
    id: String,
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    historyNotes: List<DailyNoteEntity>,
    tasks: List<DailyTaskEntity>,
    note: DailyNoteEntity?,
    blocks: List<DailyTimeBlockEntity>,
    settings: Settings,
    execution: com.executing.app.core.DailyExecution,
    weekFocus: String,
    now: LocalTime,
    today: LocalDate,
    onShowScoreInfo: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenToday: () -> Unit,
    onMood: (Int?) -> Unit,
    onSleep: (Double?) -> Unit,
    onWater: () -> Unit,
    onToggleTask: (DailyTaskEntity) -> Unit,
    onSaveIntention: (String) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    when (id) {
        HomeWidgets.GREETING -> GreetingWidget()
        HomeWidgets.SCORE -> PaperCard(
            "Execution Score",
            PillTone.MINT,
            trailing = {
                SmallAction("How it works", onShowScoreInfo, tone = PillTone.MINT)
            },
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CompletionRing(
                    progress = execution.score / 100f,
                    diameter = 108.dp,
                    strokeWidth = 8.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            execution.score.toString(),
                            fontFamily = NumericFont,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary,
                        )
                        Text(
                            HomeMetrics.gradeFor(execution.score),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentText,
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScoreRow("Habits · 50%", execution.habitPercent, "${execution.doneHabits}/${execution.activeHabits}")
                    ScoreRow("Top 3 · 30%", execution.topThreePercent, "${execution.topThreeDone}/3")
                    ScoreRow("Logs · 20%", execution.logsPercent, "${execution.logsDone}/3")
                }
            }
        }
        HomeWidgets.WEEK_FOCUS -> PaperCard("Weekly focus", PillTone.LAVENDER) {
            if (weekFocus.isBlank()) {
                EmptyState(
                    title = "No focus written yet",
                    body = "Write next week's focus in Review; it will appear here every day.",
                    icon = LucideIcons.NotebookTabs,
                    actions = { SmallAction("Open Review", onOpenReview, tone = PillTone.LAVENDER) },
                )
            } else {
                Text(
                    weekFocus,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
            }
        }
        HomeWidgets.TOP3 -> PaperCard("Top 3 today", PillTone.PINK) {
            val topTasks = TaskSlot.TOP3.map { slot -> tasks.firstOrNull { it.slotType == slot } }
            if (topTasks.all { it == null || it.title.isBlank() }) {
                EmptyState(
                    title = "No priorities set",
                    body = "Choose up to three outcomes that would make today count.",
                    icon = LucideIcons.Target,
                    actions = { SmallAction("Plan in Today", onOpenToday, tone = PillTone.PINK) },
                )
            } else {
                topTasks.forEachIndexed { index, task ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            fontFamily = NumericFont,
                            color = tokens.textMuted,
                            modifier = Modifier.width(26.dp),
                        )
                        Checkbox(
                            checked = task?.isCompleted ?: false,
                            onCheckedChange = { if (task != null) onToggleTask(task) },
                            enabled = task != null && task.title.isNotBlank(),
                        )
                        Text(
                            task?.title?.takeIf { it.isNotBlank() } ?: "Not set",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task?.title.isNullOrBlank()) tokens.textMuted else tokens.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        HomeWidgets.NOW_NEXT -> NowNextWidget(blocks = blocks, now = now, onOpenToday = onOpenToday)
        HomeWidgets.QUICK_LOGS -> QuickLogsWidget(
            settings = settings,
            note = note,
            onMood = onMood,
            onSleep = onSleep,
            onWater = onWater,
        )
        HomeWidgets.STREAK -> StreakWidget(habits = habits, logs = logs, today = today)
        HomeWidgets.HEATMAP -> HeatmapWidget(habits = habits, logs = logs, today = today)
        HomeWidgets.WEEK_RINGS -> WeekRingsWidget(habits = habits, logs = logs, today = today)
        HomeWidgets.INSIGHTS -> InsightsWidget(
            habits = habits,
            logs = logs,
            notes = historyNotes,
            today = today,
            waterGoal = settings.waterGoal,
        )
        HomeWidgets.INTENTION -> PaperCard("Daily intention", PillTone.CYAN) {
            val stored = if (settings.dailyIntentionDay == today.toEpochDay()) settings.dailyIntentionText else ""
            DebouncedTextField(
                value = stored,
                onDebouncedChange = onSaveIntention,
                label = "One sentence for today",
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Saved on this device and included in JSON backup. A new day starts blank.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }
        else -> Unit
    }
}

@Composable
private fun GreetingWidget() {
    val tokens = LocalExecutingTokens.current
    val hour = remember { LocalTime.now().hour }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .l1Glass(RoundedCornerShape(tokens.radii.large))
            .padding(18.dp),
    ) {
        Text(
            greeting,
            fontFamily = LocalDisplayFontFamily.current,
            style = MaterialTheme.typography.headlineSmall,
            color = tokens.textPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Make the next right action visible.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textSecondary,
        )
    }
}

@Composable
private fun ScoreRow(label: String, percent: Int, detail: String) {
    val tokens = LocalExecutingTokens.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary, modifier = Modifier.weight(1f))
            Text("$percent%", fontFamily = NumericFont, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
            Spacer(Modifier.width(8.dp))
            Text(detail, fontFamily = NumericFont, style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
        }
    }
}

@Composable
private fun NowNextWidget(
    blocks: List<DailyTimeBlockEntity>,
    now: LocalTime,
    onOpenToday: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val nowMinute = now.hour * 60 + now.minute
    fun startMinute(block: DailyTimeBlockEntity) = TimeLedger.parseMinutes(block.startTime) ?: 0
    val current = blocks.firstOrNull { TimeLedger.isNowInBlock(now, it.startTime, it.endTime) }
    val next = blocks.filter { startMinute(it) > nowMinute }.minByOrNull { startMinute(it) }
    PaperCard("Now / Next", PillTone.SKY) {
        if (blocks.isEmpty()) {
            EmptyState(
                title = "No schedule for today",
                body = "Load a template or add a block to see the current and next activity.",
                icon = LucideIcons.Timer,
                actions = { SmallAction("Open Today", onOpenToday, tone = PillTone.SKY) },
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NowNextCell("Now", current?.title ?: "Open time", current?.let { TimeLedger.formatRange(it.startTime, it.endTime) } ?: "No active block", Modifier.weight(1f))
                NowNextCell("Next", next?.title ?: "Nothing later", next?.let { TimeLedger.formatRange(it.startTime, it.endTime) } ?: "Plan the next block", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NowNextCell(label: String, title: String, time: String, modifier: Modifier = Modifier) {
    val tokens = LocalExecutingTokens.current
    Column(
        modifier
            .l1Glass(RoundedCornerShape(tokens.radii.medium))
            .padding(12.dp),
    ) {
        Text(label.uppercase(Locale.ENGLISH), style = MaterialTheme.typography.labelSmall, color = tokens.accentText)
        Spacer(Modifier.height(5.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = tokens.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            time,
            fontFamily = NumericFont,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickLogsWidget(
    settings: Settings,
    note: DailyNoteEntity?,
    onMood: (Int?) -> Unit,
    onSleep: (Double?) -> Unit,
    onWater: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val labels = MoodLabels.decode(settings.moodLabelsJson)
    val levels = MoodScale.levels(settings.moodScale, labels)
    PaperCard("Quick logs", PillTone.CYAN) {
        Text("Mood", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            levels.forEach { level ->
                val selected = note?.moodScore == level.score
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(tokens.radii.small))
                        .background(if (selected) tokens.accent.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable { onMood(if (selected) null else level.score) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(level.emoji, style = MaterialTheme.typography.titleMedium)
                    Text(
                        level.score.toString(),
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) tokens.accentText else tokens.textMuted,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sleep ${formatHomeHours(note?.sleepHours)}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                Text("Target ${formatHomeHours(settings.sleepTarget)}", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            }
            SmallAction("-0.5h", {
                onSleep(((note?.sleepHours ?: 0.0) - 0.5).coerceIn(0.0, 14.0))
            }, tone = PillTone.MINT)
            Spacer(Modifier.width(6.dp))
            SmallAction("+0.5h", {
                onSleep(((note?.sleepHours ?: 0.0) + 0.5).coerceIn(0.0, 14.0))
            }, tone = PillTone.MINT)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Water ${note?.waterGlasses ?: 0} / ${settings.waterGoal}", style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                Text("glasses today", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            }
            Button(onClick = onWater) { Text("+1 glass") }
        }
    }
}

@Composable
private fun StreakWidget(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    today: LocalDate,
) {
    val tokens = LocalExecutingTokens.current
    val streak = HabitStats.currentDailyStreak(habits, logs, today.toEpochDay())
    val start = today.minusDays(83)
    val best = HabitStats.longestStreakInRange(habits, logs, start.toEpochDay(), today.toEpochDay())
    PaperCard("Streak", PillTone.PEACH) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .l1Glass(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(LucideIcons.Flame, contentDescription = null, tint = tokens.warning, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "$streak day${if (streak == 1) "" else "s"}",
                    fontFamily = NumericFont,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                )
                Text(
                    "Current all-habit streak",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$best", fontFamily = NumericFont, style = MaterialTheme.typography.titleLarge, color = tokens.accentText)
                Text("best · 12w", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            }
        }
        if (habits.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Add habits to start a streak.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textMuted,
            )
        }
    }
}

@Composable
private fun HeatmapWidget(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    today: LocalDate,
) {
    val tokens = LocalExecutingTokens.current
    val start = remember(today) { HomeMetrics.weekStart(today).minusWeeks(11) }
    var selected by remember(today) { mutableStateOf(today) }
    val selectedCompletion = HomeMetrics.completionForDay(habits, logs, selected.toEpochDay())
    PaperCard("12-week heatmap", PillTone.MINT) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(12) { week ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(7) { dayIndex ->
                        val date = start.plusWeeks(week.toLong()).plusDays(dayIndex.toLong())
                        val future = date.isAfter(today)
                        val progress = if (future) 0f else HomeMetrics.completionForDay(habits, logs, date.toEpochDay())
                        val cellColor = when {
                            future -> tokens.hairline.copy(alpha = 0.25f)
                            progress <= 0f -> tokens.hairline.copy(alpha = 0.45f)
                            else -> tokens.accent.copy(alpha = 0.18f + 0.82f * progress)
                        }
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(cellColor)
                                .clickable { selected = date }
                                .semantics {
                                    contentDescription = "${DateLedger.formatDate(date)}, ${(progress * 100).roundToInt()} percent"
                                },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "${DateLedger.formatDate(selected)} · ${(selectedCompletion * 100).roundToInt()}% complete",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
            Spacer(Modifier.width(6.dp))
            listOf(0.15f, 0.4f, 0.7f, 1f).forEach { value ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(tokens.accent.copy(alpha = 0.18f + 0.82f * value)),
                )
                Spacer(Modifier.width(3.dp))
            }
            Text("More", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
        }
    }
}

@Composable
private fun WeekRingsWidget(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    today: LocalDate,
) {
    val tokens = LocalExecutingTokens.current
    val start = HomeMetrics.weekStart(today)
    PaperCard("Seven day rings", PillTone.SKY) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (0L..6L).forEach { offset ->
                val date = start.plusDays(offset)
                val progress = HomeMetrics.completionForDay(habits, logs, date.toEpochDay())
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CompletionRing(progress = progress, diameter = 34.dp, strokeWidth = 2.5.dp) {
                        Text(
                            date.dayOfMonth.toString(),
                            fontFamily = NumericFont,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (date == today) tokens.accentText else tokens.textPrimary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsWidget(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    notes: List<DailyNoteEntity>,
    today: LocalDate,
    waterGoal: Int,
) {
    val tokens = LocalExecutingTokens.current
    val count = HomeMetrics.dataDayCount(logs, notes)
    val observations = remember(habits, logs, notes, today, waterGoal) {
        HomeMetrics.observations(habits, logs, notes, today, waterGoal)
    }
    PaperCard("Local observations", PillTone.LAVENDER) {
        if (observations.isEmpty()) {
            EmptyState(
                title = "Observations unlock at 14 recorded days",
                body = "$count of 14 days recorded. They describe patterns only; they never prescribe actions.",
                icon = LucideIcons.Sparkles,
            )
        } else {
            observations.forEach { observation ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Box(
                        Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(tokens.accent),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        observation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreExplanationDialog(
    execution: com.executing.app.core.DailyExecution,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Execution Score explained") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("The daily score is a transparent local calculation, not a judgement.")
                Text("50% habits: ${execution.doneHabits} of ${execution.activeHabits} active habits done (${execution.habitPercent}%).")
                Text("30% Top 3: ${execution.topThreeDone} of 3 priority tasks complete (${execution.topThreePercent}%).")
                Text("20% logs: ${execution.logsDone} of 3 check-ins present — mood, sleep and water (${execution.logsPercent}%).")
                Text("Today: ${execution.score}/100 · grade ${HomeMetrics.gradeFor(execution.score)}. Empty habits or priorities contribute zero until you set them.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } },
    )
}

@Composable
private fun HomeLayoutSheet(
    uiSettings: UiSettings,
    onDismiss: () -> Unit,
    onUpdate: ((UiSettings) -> UiSettings) -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    val order = remember(uiSettings.homeWidgetOrder) { HomeWidgets.decodeOrder(uiSettings.homeWidgetOrder) }
    val hidden = remember(uiSettings.homeHiddenWidgets) { HomeWidgets.decodeHidden(uiSettings.homeHiddenWidgets) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .l3Glass(RoundedCornerShape(topStart = tokens.radii.large, topEnd = tokens.radii.large))
                .padding(horizontal = 16.dp, vertical = 18.dp),
        ) {
            Text("Home layout", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "Reorder or hide widgets. Your habit data is never changed.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            order.forEachIndexed { index, id ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(HomeWidgets.label(id), style = MaterialTheme.typography.bodyMedium, color = tokens.textPrimary)
                        Text(
                            if (id in hidden) "Hidden" else "Visible",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted,
                        )
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = {
                            onUpdate { current ->
                                val currentOrder = HomeWidgets.decodeOrder(current.homeWidgetOrder).toMutableList()
                                val from = currentOrder.indexOf(id)
                                if (from > 0) {
                                    currentOrder.removeAt(from)
                                    currentOrder.add(from - 1, id)
                                }
                                current.copy(homeWidgetOrder = HomeWidgets.encodeOrder(currentOrder))
                            }
                        },
                    ) {
                        Icon(LucideIcons.ChevronLeft, contentDescription = "Move ${HomeWidgets.label(id)} up", tint = tokens.textPrimary)
                    }
                    IconButton(
                        enabled = index < order.lastIndex,
                        onClick = {
                            onUpdate { current ->
                                val currentOrder = HomeWidgets.decodeOrder(current.homeWidgetOrder).toMutableList()
                                val from = currentOrder.indexOf(id)
                                if (from >= 0 && from < currentOrder.lastIndex) {
                                    currentOrder.removeAt(from)
                                    currentOrder.add(from + 1, id)
                                }
                                current.copy(homeWidgetOrder = HomeWidgets.encodeOrder(currentOrder))
                            }
                        },
                    ) {
                        Icon(LucideIcons.ChevronRight, contentDescription = "Move ${HomeWidgets.label(id)} down", tint = tokens.textPrimary)
                    }
                    Switch(
                        checked = id !in hidden,
                        onCheckedChange = { visible ->
                            onUpdate { current ->
                                val currentHidden = HomeWidgets.decodeHidden(current.homeHiddenWidgets).toMutableSet()
                                if (visible) currentHidden.remove(id) else currentHidden.add(id)
                                current.copy(homeHiddenWidgets = HomeWidgets.encodeHidden(currentHidden))
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SmallAction("Done", onDismiss, tone = PillTone.MINT, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun formatHomeHours(hours: Double?): String {
    if (hours == null) return "–"
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else "${rounded}h"
}

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.executing.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.executing.app.core.DateLedger
import com.executing.app.core.GoalScope
import com.executing.app.core.HomeMetrics
import com.executing.app.core.MoodLabels
import com.executing.app.core.MoodScale
import com.executing.app.core.WeeklyCounter
import com.executing.app.core.WeeklyMetrics
import com.executing.app.core.WeeklyReviewField
import com.executing.app.core.WeeklyStats
import com.executing.app.data.AppContainer
import com.executing.app.data.GoalEntity
import com.executing.app.data.Settings
import com.executing.app.data.WeeklyReviewEntity
import com.executing.app.ui.components.BlankLoadingCard
import com.executing.app.ui.components.CompletionRing
import com.executing.app.ui.components.DebouncedTextField
import com.executing.app.ui.components.EmptyState
import com.executing.app.ui.components.EmptyHint
import com.executing.app.ui.components.MantraCard
import com.executing.app.ui.components.MonthSwitcher
import com.executing.app.ui.components.PaperCard
import com.executing.app.ui.components.PillTone
import com.executing.app.ui.components.SmallAction
import com.executing.app.ui.components.StatBadge
import com.executing.app.ui.components.collectAsLoadState
import com.executing.app.ui.components.readyState
import com.executing.app.ui.components.ledgerContainer
import com.executing.app.ui.glass.l1Glass
import com.executing.app.ui.glass.rememberReducedMotion
import com.executing.app.ui.icons.LucideIcons
import com.executing.app.ui.theme.LocalExecutingTokens
import com.executing.app.ui.theme.LocalLedgerPalette
import com.executing.app.ui.theme.NumericFont
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

private val IndianNumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))

@Composable
fun ReviewScreen(
    isoYear: Int,
    isoWeek: Int,
    onWeekChange: (Int, Int) -> Unit,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    settings: Settings,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit = {},
) {
    val dao = container.database.dao()
    val scope = rememberCoroutineScope()
    val weekStart = DateLedger.startOfIsoWeek(isoYear, isoWeek)
    val weekEnd = weekStart.plusDays(6)
    val startDay = weekStart.toEpochDay()
    val endDay = weekEnd.toEpochDay()
    val historyStartDay = weekStart.minusWeeks(7).toEpochDay()
    val reviewState = remember(isoYear, isoWeek) { dao.observeWeeklyReview(isoYear, isoWeek) }
        .collectAsLoadState()
    val habitsState = dao.observeHabits().collectAsLoadState()
    val logsState = remember(startDay, endDay) {
        dao.observeHabitLogs(historyStartDay, endDay)
    }.collectAsLoadState()
    val tasksState = remember(startDay, endDay) {
        dao.observeTasksInRange(historyStartDay, endDay)
    }.collectAsLoadState()
    val notesState = remember(startDay, endDay) {
        dao.observeNotesInRange(historyStartDay, endDay)
    }.collectAsLoadState()
    val goalsState = dao.observeGoals().collectAsLoadState()
    val reviewReady = reviewState.readyState()
    val habitsReady = habitsState.readyState()
    val logsReady = logsState.readyState()
    val tasksReady = tasksState.readyState()
    val notesReady = notesState.readyState()
    val goalsReady = goalsState.readyState()
    if (
        reviewReady == null || habitsReady == null || logsReady == null ||
        tasksReady == null || notesReady == null || goalsReady == null
    ) {
        Column(modifier = modifier.fillMaxWidth().padding(12.dp)) {
            BlankLoadingCard()
        }
        return
    }
    val review = reviewReady.value
    val habits = habitsReady.value
    val historyLogs = logsReady.value
    val historyTasks = tasksReady.value
    val historyNotes = notesReady.value
    val goals = goalsReady.value
    val logs = historyLogs.filter { it.epochDay in startDay..endDay }
    val tasks = historyTasks.filter { it.epochDay in startDay..endDay }
    val notes = historyNotes.filter { it.epochDay in startDay..endDay }
    val scorecard = WeeklyStats.compute(habits, logs, tasks, notes, startDay, endDay)
    val weekScore = HomeMetrics.weekScore(habits, historyLogs, historyTasks, historyNotes, settings.waterGoal, weekStart)
    val previousWeekScore = HomeMetrics.weekScore(
        habits,
        historyLogs,
        historyTasks,
        historyNotes,
        settings.waterGoal,
        weekStart.minusWeeks(1),
    )
    val trend = weekScore - previousWeekScore
    val weekScores = (0..7).map { index ->
        val start = weekStart.minusWeeks((7 - index).toLong())
        start to HomeMetrics.weekScore(
            habits,
            historyLogs,
            historyTasks,
            historyNotes,
            settings.waterGoal,
            start,
        )
    }
    val effectiveReview = review ?: WeeklyReviewEntity(
        isoYear = isoYear,
        isoWeek = isoWeek,
        customMetricsJson = settings.defaultWeeklyCountersJson,
    )
    val counters = WeeklyMetrics.decode(effectiveReview.customMetricsJson)
    val moodLabels = MoodLabels.decode(settings.moodLabelsJson)
    val averageMoodLevel = if (scorecard.avgMood == 0.0) null else {
        MoodScale.levelForAverage(settings.moodScale, scorecard.avgMood, moodLabels)
    }
    val averageMoodText = if (averageMoodLevel == null) "–" else {
        "${averageMoodLevel.emoji} ${formatDecimal(scorecard.avgMood)}"
    }
    var goalFilter by rememberSaveable { mutableStateOf(GoalScope.MONTHLY) }
    var showSettings by rememberSaveable { mutableStateOf(true) }
    var goalEditor by remember { mutableStateOf<GoalEntity?>(null) }
    var showAddGoal by remember { mutableStateOf(false) }

    LaunchedEffect(isoYear, isoWeek) {
        container.repository.ensureWeeklyReview(isoYear, isoWeek)
    }

    fun saveCounters(updated: List<WeeklyCounter>) {
        scope.launch { container.repository.updateWeeklyCounters(isoYear, isoWeek, updated) }
    }

    val filteredGoals = goals.filter { goal ->
        goal.scope == goalFilter && when (goalFilter) {
            GoalScope.MONTHLY -> goal.yearMonth == month.toString()
            GoalScope.YEARLY -> goal.yearMonth == month.year.toString()
            else -> true
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                val (year, week) = DateLedger.shiftIsoWeek(isoYear, isoWeek, -1)
                onWeekChange(year, week)
            }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous week") }
            Text(
                DateLedger.weekLabel(isoYear, isoWeek),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = {
                val (year, week) = DateLedger.shiftIsoWeek(isoYear, isoWeek, 1)
                onWeekChange(year, week)
            }) { Icon(Icons.Default.ChevronRight, contentDescription = "Next week") }
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            WeekHeroCard(
                score = weekScore,
                trend = trend,
                grade = HomeMetrics.gradeFor(weekScore),
                habitCount = habits.size,
            )
            Spacer(Modifier.height(12.dp))
            PaperCard("Eight-week execution trend", PillTone.SKY) {
                WeekSparkline(scores = weekScores)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Weekly Execution Score averages the seven daily scores (50% habits, 30% Top 3, 20% logs).",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalLedgerPalette.current.muted,
                )
            }
            Spacer(Modifier.height(12.dp))
            PaperCard("Auto-computed week scorecard", PillTone.PEACH) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val gap = 7.dp
                    val tileWidth = (maxWidth - gap * 2) / 3
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalArrangement = Arrangement.spacedBy(gap),
                        maxItemsInEachRow = 3,
                    ) {
                        StatBadge("habit execution", "${scorecard.habitExecutionPercent}%", PillTone.MINT, Modifier.width(tileWidth))
                        StatBadge("top streak", "${scorecard.topStreak} d", PillTone.SKY, Modifier.width(tileWidth))
                        StatBadge("avg sleep", if (scorecard.avgSleep == 0.0) "–" else formatDecimal(scorecard.avgSleep) + "h", PillTone.LAVENDER, Modifier.width(tileWidth))
                        StatBadge("avg mood", averageMoodText, PillTone.PINK, Modifier.width(tileWidth))
                        StatBadge("top 3 tasks", "${scorecard.topThreeCompleted}/${scorecard.topThreePossible}", PillTone.CYAN, Modifier.width(tileWidth))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            PaperCard("Weekly output counters", PillTone.PEACH) {
                counters.forEachIndexed { index, counter ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = counter.label,
                            onValueChange = { value ->
                                saveCounters(counters.map { if (it.id == counter.id) it.copy(label = value) else it })
                            },
                            label = { Text("Counter") },
                            singleLine = false,
                            minLines = 1,
                            maxLines = 2,
                            modifier = Modifier.weight(1.5f),
                        )
                        Spacer(Modifier.width(6.dp))
                        OutlinedTextField(
                            value = counter.value,
                            onValueChange = { value ->
                                saveCounters(counters.map { if (it.id == counter.id) it.copy(value = value) else it })
                            },
                            label = { Text("Value") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f),
                        )
                        IconButton(onClick = { saveCounters(counters.filter { it.id != counter.id }) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete counter")
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    SmallAction("+ Add counter", {
                        saveCounters(counters + WeeklyCounter(UUID.randomUUID().toString(), "", ""))
                    }, tone = PillTone.MINT, modifier = Modifier.weight(1f))
                    SmallAction("Use as default", {
                        scope.launch { container.repository.saveCountersAsDefault(counters) }
                    }, tone = PillTone.SKY, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))

            PaperCard("Weekly review (Sun)", PillTone.PEACH) {
                DebouncedTextField(
                    value = effectiveReview.workedWell,
                    onDebouncedChange = { scope.launch { container.repository.updateWeeklyReviewText(isoYear, isoWeek, WeeklyReviewField.WORKED_WELL, it) } },
                    label = "What worked well:",
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                DebouncedTextField(
                    value = effectiveReview.challenges,
                    onDebouncedChange = { scope.launch { container.repository.updateWeeklyReviewText(isoYear, isoWeek, WeeklyReviewField.CHALLENGES, it) } },
                    label = "Challenges:",
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                DebouncedTextField(
                    value = effectiveReview.nextWeekFocus,
                    onDebouncedChange = { scope.launch { container.repository.updateWeeklyReviewText(isoYear, isoWeek, WeeklyReviewField.NEXT_WEEK_FOCUS, it) } },
                    label = "Next week focus:",
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(12.dp))

            PaperCard("Goals tracker", PillTone.SKY) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(GoalScope.MONTHLY to "Monthly", GoalScope.YEARLY to "Yearly", GoalScope.LIFE to "Life").forEach { (scopeValue, label) ->
                        FilterChip(
                            selected = goalFilter == scopeValue,
                            onClick = { goalFilter = scopeValue },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                MonthSwitcher(month, onMonthChange, onOpenCalendar = onOpenCalendar)
                Spacer(Modifier.height(6.dp))
                SmallAction("+ Add goal", { showAddGoal = true }, tone = PillTone.SKY, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                if (filteredGoals.isEmpty()) {
                    EmptyHint("No ${goalFilter.lowercase()} goals for this period. Add a goal with an optional ₹ or custom-unit target.")
                } else {
                    filteredGoals.forEach { goal ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .border(1.dp, LocalLedgerPalette.current.grid, RoundedCornerShape(9.dp))
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = goal.isCompleted,
                                onCheckedChange = { scope.launch { container.repository.toggleGoal(goal) } },
                                modifier = Modifier.size(38.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text(goal.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatGoalValue(goal), fontFamily = NumericFont, style = MaterialTheme.typography.labelSmall, color = LocalLedgerPalette.current.muted)
                            }
                            IconButton(onClick = { scope.launch { container.repository.reorderGoal(goal, -1) } }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move goal up")
                            }
                            IconButton(onClick = { scope.launch { container.repository.reorderGoal(goal, 1) } }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move goal down")
                            }
                            IconButton(onClick = { goalEditor = goal }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit goal")
                            }
                            IconButton(onClick = { scope.launch { container.repository.deleteGoal(goal) } }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete goal")
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            MantraCard(container)
            Spacer(Modifier.height(12.dp))
            SmallAction(
                if (showSettings) "Hide settings" else "Show settings",
                { showSettings = !showSettings },
                tone = PillTone.LAVENDER,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            if (showSettings) {
                SettingsPanel(
                    settings = settings,
                    container = container,
                    onExport = onExport,
                    onImport = onImport,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showAddGoal || goalEditor != null) {
        GoalEditorDialog(
            initial = goalEditor,
            month = month,
            onDismiss = {
                showAddGoal = false
                goalEditor = null
            },
            onSave = { goal ->
                scope.launch {
                    if (goal.id == 0L) container.repository.addGoal(goal) else container.repository.saveGoal(goal)
                }
                showAddGoal = false
                goalEditor = null
            },
            onDelete = { goal ->
                scope.launch { container.repository.deleteGoal(goal) }
                showAddGoal = false
                goalEditor = null
            },
        )
    }
}

@Composable
private fun WeekHeroCard(
    score: Int,
    trend: Int,
    grade: String,
    habitCount: Int,
) {
    val tokens = LocalExecutingTokens.current
    PaperCard("Week at a glance", PillTone.MINT) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CompletionRing(
                progress = score / 100f,
                diameter = 112.dp,
                strokeWidth = 8.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        score.toString(),
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary,
                    )
                    Text(
                        grade,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accentText,
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Execution Score",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        trend > 0 -> "+$trend points vs last week"
                        trend < 0 -> "$trend points vs last week"
                        else -> "No change vs last week"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (trend >= 0) tokens.success else tokens.warning,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (habitCount == 0) "Add habits to build a complete score."
                    else "$habitCount habit${if (habitCount == 1) "" else "s"} contribute to this week.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                WeekSeal(score = score)
            }
        }
    }
}

@Composable
private fun WeekSeal(score: Int) {
    val tokens = LocalExecutingTokens.current
    val reduced = rememberReducedMotion()
    val earned = score >= 80
    val scale = remember { Animatable(if (earned && !reduced) 0.55f else 1f) }
    LaunchedEffect(score, earned, reduced) {
        if (earned && !reduced) {
            scale.snapTo(0.55f)
            scale.animateTo(1f, animationSpec = spring(dampingRatio = 0.48f, stiffness = 260f))
        } else {
            scale.snapTo(1f)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(40.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .l1Glass(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (earned) {
                Icon(LucideIcons.Check, contentDescription = "Week sealed", tint = tokens.accentText)
            } else {
                Text("80", fontFamily = NumericFont, color = tokens.textMuted, style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (earned) "Week sealed"
            else "Seal at 80",
            style = MaterialTheme.typography.labelMedium,
            color = if (earned) tokens.accentText else tokens.textMuted,
        )
    }
}

@Composable
private fun WeekSparkline(scores: List<Pair<java.time.LocalDate, Int>>) {
    val tokens = LocalExecutingTokens.current
    if (scores.isEmpty()) {
        EmptyState(
            title = "No trend yet",
            body = "Complete a week of check-ins to draw the eight-week trend.",
            icon = LucideIcons.ChartSpline,
        )
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            val stepX = if (scores.size <= 1) size.width else size.width / (scores.size - 1)
            val points = scores.mapIndexed { index, (_, score) ->
                Offset(
                    x = stepX * index,
                    y = size.height - (score.coerceIn(0, 100) / 100f) * size.height,
                )
            }
            listOf(0f, 0.5f, 1f).forEach { fraction ->
                val y = size.height * fraction
                drawLine(
                    color = tokens.hairline,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                brush = Brush.linearGradient(listOf(tokens.info, tokens.accentText)),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            points.forEachIndexed { index, point ->
                drawCircle(
                    color = if (index == points.lastIndex) tokens.accentText else tokens.info,
                    radius = if (index == points.lastIndex) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = point,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            scores.forEach { (weekStart, score) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        score.toString(),
                        fontFamily = NumericFont,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                    )
                    Text(
                        "${weekStart.dayOfMonth}/${weekStart.monthValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun formatDecimal(value: Double): String = if (value == 0.0) "–" else "%.1f".format(value)

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) IndianNumberFormat.format(value.toLong()) else IndianNumberFormat.format(value)

private fun formatGoalValue(goal: GoalEntity): String {
    val current = goal.currentValue?.let(::formatNumber) ?: "____"
    val target = goal.targetValue?.let(::formatNumber) ?: "____"
    return when {
        goal.unit == "₹" -> "₹$current / ₹$target"
        goal.unit.isBlank() && goal.currentValue == null && goal.targetValue == null -> "Target: ____"
        goal.unit.isBlank() -> "$current / $target"
        else -> "$current / $target ${goal.unit}"
    }
}

@Composable
private fun GoalEditorDialog(
    initial: GoalEntity?,
    month: YearMonth,
    onDismiss: () -> Unit,
    onSave: (GoalEntity) -> Unit,
    onDelete: (GoalEntity) -> Unit,
) {
    var title by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.title ?: "") }
    var scopeValue by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.scope ?: GoalScope.MONTHLY) }
    var unit by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.unit ?: "") }
    var target by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.targetValue?.toString() ?: "") }
    var current by rememberSaveable(initial?.id ?: -1L) { mutableStateOf(initial?.currentValue?.toString() ?: "") }
    var error by remember { mutableStateOf("") }
    val derivedYearMonth = when (scopeValue) {
        GoalScope.MONTHLY -> month.toString()
        GoalScope.YEARLY -> month.year.toString()
        else -> ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add goal" else "Edit goal") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(GoalScope.MONTHLY to "Month", GoalScope.YEARLY to "Year", GoalScope.LIFE to "Life").forEach { (value, label) ->
                        FilterChip(selected = scopeValue == value, onClick = { scopeValue = value }, label = { Text(label) }, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (₹, subscribers, blank…)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it },
                        label = { Text("Current") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (error.isNotBlank()) Text(error, color = LocalLedgerPalette.current.missed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    error = "Give the goal a label."
                    return@Button
                }
                val updated = initial?.copy(
                    title = title.trim(),
                    scope = scopeValue,
                    yearMonth = derivedYearMonth,
                    targetValue = target.toDoubleOrNull(),
                    currentValue = current.toDoubleOrNull(),
                    unit = unit.trim(),
                ) ?: GoalEntity(
                    scope = scopeValue,
                    yearMonth = derivedYearMonth,
                    title = title.trim(),
                    targetValue = target.toDoubleOrNull(),
                    currentValue = current.toDoubleOrNull(),
                    unit = unit.trim(),
                )
                onSave(updated)
            }) { Text("Save goal") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = { onDelete(initial) }) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

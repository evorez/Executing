@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package Com.Evorez.executing.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import Com.Evorez.executing.ui.components.EvoSheetBody
import Com.Evorez.executing.ui.components.EvoSheetDialog
import Com.Evorez.executing.ui.components.EvoSheetTitle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import Com.Evorez.executing.core.DateLedger
import Com.Evorez.executing.core.Discipline
import Com.Evorez.executing.core.ReportBuilder
import Com.Evorez.executing.core.GoalScope
import Com.Evorez.executing.core.HabitStats
import Com.Evorez.executing.data.HabitEntity
import Com.Evorez.executing.core.WeekBreakdown
import Com.Evorez.executing.core.HabitStatus
import Com.Evorez.executing.core.HomeMetrics
import Com.Evorez.executing.core.MoodLabels
import Com.Evorez.executing.core.MoodScale
import Com.Evorez.executing.core.WeeklyCounter
import Com.Evorez.executing.core.WeeklyMetrics
import Com.Evorez.executing.core.WeeklyReviewField
import Com.Evorez.executing.core.WeeklyStats
import Com.Evorez.executing.data.AppContainer
import Com.Evorez.executing.data.GoalEntity
import Com.Evorez.executing.data.HabitLogEntity
import Com.Evorez.executing.data.Settings
import Com.Evorez.executing.data.WeeklyReviewEntity
import Com.Evorez.executing.ui.components.BlankLoadingCard
import Com.Evorez.executing.ui.components.DebouncedTextField
import Com.Evorez.executing.ui.components.DeltaPill
import Com.Evorez.executing.ui.components.EmptyState
import Com.Evorez.executing.ui.components.EvoButton
import Com.Evorez.executing.ui.components.EvoCard
import Com.Evorez.executing.ui.components.EvoEmptyTrend
import Com.Evorez.executing.ui.components.evoGeometry
import Com.Evorez.executing.ui.components.EvoCheckbox
import Com.Evorez.executing.ui.components.EvoMonthNavigator
import Com.Evorez.executing.ui.components.EvoSectionCard
import Com.Evorez.executing.ui.components.EvoSegmentedControl
import Com.Evorez.executing.ui.components.EvoWeekNavigator
import Com.Evorez.executing.ui.components.ProgressRing
import Com.Evorez.executing.ui.components.StatTile
import Com.Evorez.executing.ui.components.collectAsLoadState
import Com.Evorez.executing.ui.components.readyState
import Com.Evorez.executing.ui.components.ledgerContainer
import Com.Evorez.executing.ui.motion.rememberReducedMotion
import Com.Evorez.executing.ui.icons.LucideIcons
import Com.Evorez.executing.ui.theme.EvoTokens
import Com.Evorez.executing.ui.theme.LocalExecutingTokens
import Com.Evorez.executing.ui.theme.LocalNumericFontFamily
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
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
    container: AppContainer = ledgerContainer(),
    modifier: Modifier = Modifier,
    onOpenCalendar: () -> Unit = {},
    /** -1 = all sections; 0 Overview, 4 Goals, 5 Review. */
    statsPage: Int = -1,
    initialGoalScope: String = GoalScope.MONTHLY,
    /**
     * True when this screen is a section inside the Insights scroll view: the caller owns the
     * navigator, the padding and the scrolling, so only the content is emitted here.
     */
    embedded: Boolean = false,
) {
    val dao = container.database.dao()
    val scope = rememberCoroutineScope()
    val tokens = LocalExecutingTokens.current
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
    // A week with nothing ticked must not pretend a score: the ring says so instead.
    val hasCompletion = logs.any { it.status == HabitStatus.DONE }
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
    var goalFilter by rememberSaveable(initialGoalScope) { mutableStateOf(initialGoalScope) }
    var showScoreInfo by rememberSaveable { mutableStateOf(false) }
    var goalEditor by remember { mutableStateOf<GoalEntity?>(null) }
    var showAddGoal by remember { mutableStateOf(false) }

    LaunchedEffect(isoYear, isoWeek) {
        container.repository.ensureWeeklyReview(isoYear, isoWeek)
    }

    fun saveCounters(updated: List<WeeklyCounter>) {
        scope.launch { container.repository.updateWeeklyCounters(isoYear, isoWeek, updated) }
    }

    fun changeWeek(target: java.time.LocalDate) {
        val iso = DateLedger.isoWeek(target)
        onWeekChange(iso.first, iso.second)
    }

    val filteredGoals = goals.filter { goal ->
        goal.scope == goalFilter && when (goalFilter) {
            GoalScope.MONTHLY -> goal.yearMonth == month.toString()
            GoalScope.YEARLY -> goal.yearMonth == month.year.toString()
            else -> true
        }
    }

    Column(
        modifier = if (embedded) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxSize()
                .padding(horizontal = EvoTokens.ScreenPadding, vertical = EvoTokens.Space8)
        },
    ) {
        if (!embedded) {
            EvoWeekNavigator(
                weekStart = weekStart,
                onWeekStartChange = ::changeWeek,
                today = java.time.LocalDate.now(),
            )
            Spacer(Modifier.height(EvoTokens.Space8))
        }
        val sectionsModifier = if (embedded) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        }
        Column(modifier = sectionsModifier) {
            if (statsPage == -1 || statsPage == 0) {
            WeekHeroCard(
                score = weekScore,
                trend = trend,
                grade = HomeMetrics.gradeFor(weekScore),
                habitCount = habits.size,
                hasData = hasCompletion,
                onInfo = { showScoreInfo = true },
            )
            Spacer(Modifier.height(12.dp))
            // STATS-01: the same numbers the score is built from, in the open.
            ScoreBreakdownCard(
                breakdown = HomeMetrics.weekBreakdown(
                    habits = habits,
                    logs = historyLogs,
                    tasks = historyTasks,
                    notes = historyNotes,
                    waterGoal = settings.waterGoal,
                    weekStart = weekStart,
                ),
            )
            Spacer(Modifier.height(12.dp))
            StatsHeatmapCard(
                habits = habits,
                logs = historyLogs,
                today = LocalDate.now(),
            )
            Spacer(Modifier.height(12.dp))
            EvoSectionCard(
                title = "Eight-week execution trend",
                subtitle = "Weekly Execution Score averages seven daily scores (50% habits, 30% Top 3, 20% logs).",
            ) {
                WeekSparkline(
                    scores = weekScores,
                    hasData = historyLogs.isNotEmpty() || historyTasks.isNotEmpty() ||
                        historyNotes.any { it.moodScore != null || it.sleepHours != null || it.waterGlasses > 0 || it.notesText.isNotBlank() },
                )
            }
            Spacer(Modifier.height(12.dp))
            EvoSectionCard(
                title = "Week scorecard",
                subtitle = "Computed from this week's real check-ins, tasks and notes.",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                        StatTile(
                            value = "${scorecard.habitExecutionPercent}%",
                            caption = "habit execution",
                            modifier = Modifier.weight(1f).evoGeometry("stats-score-0", clipBounds = false),
                        )
                        StatTile(
                            value = "${scorecard.topStreak} d",
                            caption = "top streak",
                            modifier = Modifier.weight(1f).evoGeometry("stats-score-1", clipBounds = false),
                        )
                        StatTile(
                            value = if (scorecard.avgSleep == 0.0) "–" else formatDecimal(scorecard.avgSleep) + "h",
                            caption = "avg sleep",
                            modifier = Modifier.weight(1f).evoGeometry("stats-score-2", clipBounds = false),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
                        StatTile(
                            value = averageMoodText,
                            caption = "avg mood",
                            modifier = Modifier.weight(1f).evoGeometry("stats-score-3", clipBounds = false),
                        )
                        StatTile(
                            value = "${scorecard.topThreeCompleted}/${scorecard.topThreePossible}",
                            caption = "top 3 tasks",
                            modifier = Modifier.weight(1f).evoGeometry("stats-score-4", clipBounds = false),
                        )
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            DisciplineCard(
                current = Discipline.currentStreak(habits, historyLogs, LocalDate.now().toEpochDay()),
                monthDays = Discipline.qualifyingDays(
                    habits,
                    historyLogs,
                    LocalDate.now().withDayOfMonth(1).toEpochDay(),
                    LocalDate.now().toEpochDay(),
                ),
            )
            Spacer(Modifier.height(12.dp))
            StreakCard(
                current = HabitStats.currentDailyStreak(habits, historyLogs, LocalDate.now().toEpochDay()),
                best = HabitStats.longestStreakInRange(
                    habits,
                    historyLogs,
                    LocalDate.now().minusDays(364).toEpochDay(),
                    LocalDate.now().toEpochDay(),
                ),
            )
            Spacer(Modifier.height(12.dp))
            EvoSectionCard(
                title = "Weekly output counters",
                subtitle = "Track the numbers that matter this week, then reuse them as defaults.",
            ) {
                counters.forEach { counter ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                        IconButton(
                            onClick = { saveCounters(counters.filter { it.id != counter.id }) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete counter",
                                tint = tokens.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvoButton(
                        "+ Add counter",
                        {
                            saveCounters(counters + WeeklyCounter(UUID.randomUUID().toString(), "", ""))
                        },
                        modifier = Modifier.weight(1f),
                    )
                    EvoButton(
                        "Use as default",
                        {
                            scope.launch { container.repository.saveCountersAsDefault(counters) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ShareReportCard(
                report = ReportBuilder.weekReport(
                    weekStart = weekStart,
                    score = weekScore,
                    breakdown = HomeMetrics.weekBreakdown(
                        habits = habits,
                        logs = historyLogs,
                        tasks = historyTasks,
                        notes = historyNotes,
                        waterGoal = settings.waterGoal,
                        weekStart = weekStart,
                    ),
                    habitDone = scorecard.habitExecutionPercent * habits.size / 100,
                    habitActive = habits.size,
                    topThreeDone = scorecard.topThreeCompleted,
                    topThreePossible = scorecard.topThreePossible,
                    avgSleep = scorecard.avgSleep,
                    avgMood = scorecard.avgMood,
                    currentStreak = HabitStats.currentDailyStreak(
                        habits,
                        historyLogs,
                        LocalDate.now().toEpochDay(),
                    ),
                    bestStreak = HabitStats.longestStreakInRange(
                        habits,
                        historyLogs,
                        LocalDate.now().minusDays(364).toEpochDay(),
                        LocalDate.now().toEpochDay(),
                    ),
                    disciplineDays = Discipline.qualifyingDays(
                        habits,
                        historyLogs,
                        LocalDate.now().withDayOfMonth(1).toEpochDay(),
                        LocalDate.now().toEpochDay(),
                    ),
                ),
            )
            }
            if (statsPage == -1 || statsPage == 5) {
            Spacer(Modifier.height(12.dp))

            EvoSectionCard(
                title = "Weekly review",
                subtitle = "A short Sunday reflection. Entries save automatically.",
            ) {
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
            }
            if (statsPage == -1 || statsPage == 4) {
            Spacer(Modifier.height(12.dp))

            EvoSectionCard(
                title = "Goals",
                subtitle = "Monthly, yearly and life targets stay linked to real progress.",
            ) {
                EvoSegmentedControl(
                    options = listOf("Monthly", "Yearly", "Life"),
                    selectedIndex = when (goalFilter) {
                        GoalScope.MONTHLY -> 0
                        GoalScope.YEARLY -> 1
                        else -> 2
                    },
                    onSelect = {
                        goalFilter = when (it) {
                            0 -> GoalScope.MONTHLY
                            1 -> GoalScope.YEARLY
                            else -> GoalScope.LIFE
                        }
                    },
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                EvoMonthNavigator(
                    month = month,
                    onMonthChange = onMonthChange,
                    onOpenCalendar = onOpenCalendar,
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                EvoButton(
                    "+ Add goal",
                    { showAddGoal = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(EvoTokens.Space8))
                if (filteredGoals.isEmpty()) {
                    EvoCard(contentPadding = 12.dp) {
                        Text(
                            "No ${goalFilter.lowercase()} goals for this period. Add a goal with an optional ₹ or custom-unit target.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary,
                        )
                    }
                } else {
                    filteredGoals.forEach { goal ->
                        GoalRow(
                            goal = goal,
                            onToggle = { scope.launch { container.repository.toggleGoal(goal) } },
                            onMoveUp = { scope.launch { container.repository.reorderGoal(goal, -1) } },
                            onMoveDown = { scope.launch { container.repository.reorderGoal(goal, 1) } },
                            onEdit = { goalEditor = goal },
                            onDelete = { scope.launch { container.repository.deleteGoal(goal) } },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            }
            if (statsPage == -1 || statsPage == 5) {
            Spacer(Modifier.height(EvoTokens.Space8))
            }
            if (!embedded) {
                Spacer(Modifier.height(EvoTokens.ScrollEndClearance).evoGeometry("stats-end"))
            }
        }
    }

    if (showScoreInfo) {
        ScoreInfoSheet(onDismiss = { showScoreInfo = false })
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
    hasData: Boolean,
    onInfo: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                progress = if (hasData) score / 100f else 0f,
                diameter = 108.dp,
                strokeWidth = 8.dp,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (hasData) {
                        Text(
                            score.toString(),
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary,
                        )
                        Text(
                            grade,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentText,
                        )
                    } else {
                        Text(
                            "No data yet",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Execution Score",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        LucideIcons.Info,
                        contentDescription = "How the score works",
                        tint = tokens.textMuted,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onInfo)
                            .padding(6.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (hasData) {
                    DeltaPill(delta = trend, label = "vs last week")
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    if (habitCount == 0) {
                        "Add habits to build a complete score."
                    } else if (!hasData) {
                        "Tick a habit today and the score for this week starts here."
                    } else {
                        "$habitCount habit${if (habitCount == 1) "" else "s"} ${if (habitCount == 1) "contributes" else "contribute"} to this week."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                )
                if (hasData) {
                    Spacer(Modifier.height(EvoTokens.Space8))
                    WeekSeal(score = score)
                }
            }
        }
    }
}

/** One sentence, one sheet: the score is habits, top tasks and daily logs, weighted. */
@Composable
private fun ScoreInfoSheet(onDismiss: () -> Unit) {
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        title = { EvoSheetTitle("How the score works") },
        text = {
            EvoSheetBody(
                "Each day scores your habits at 50%, your top three tasks at 30% and your mood, " +
                    "sleep and water at 20%; the week is the average of its seven days.",
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Got it", color = LocalExecutingTokens.current.accentText)
            }
        },
    )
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
                .background(tokens.cardElevated, CircleShape)
                .border(1.dp, tokens.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (earned) {
                Icon(LucideIcons.Check, contentDescription = "Week sealed", tint = tokens.accentText)
            } else {
                Text(
                    "80",
                    fontFamily = LocalNumericFontFamily.current,
                    color = tokens.textMuted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (earned) "Week sealed" else "Complete 80% to seal the week",
            style = MaterialTheme.typography.labelMedium,
            color = if (earned) tokens.accentText else tokens.textMuted,
        )
    }
}

@Composable
private fun WeekSparkline(
    scores: List<Pair<java.time.LocalDate, Int>>,
    hasData: Boolean,
) {
    val tokens = LocalExecutingTokens.current
    if (scores.isEmpty() || !hasData) {
        EvoEmptyTrend(geometryId = "stats-trend-empty")
        return
    }
    val summary = scores.joinToString(", ") { (weekStart, score) ->
        "${DateLedger.formatShort(weekStart)} $score"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .evoGeometry("stats-trend")
            .clearAndSetSemantics {
                contentDescription = "Eight-week execution scores: $summary"
            },
    ) {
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
            val area = Path().apply {
                addPath(path)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    listOf(tokens.accent.copy(alpha = 0.30f), tokens.accent.copy(alpha = 0.02f)),
                ),
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(listOf(tokens.accent, tokens.accentText)),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
            points.forEachIndexed { index, point ->
                drawCircle(
                    color = if (index == points.lastIndex) tokens.accentText else tokens.accent,
                    radius = if (index == points.lastIndex) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = point,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            scores.forEachIndexed { index, (weekStart, score) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (index == scores.lastIndex) {
                        Text(
                            score.toString(),
                            fontFamily = LocalNumericFontFamily.current,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentText,
                            maxLines = 1,
                        )
                    }
                    Text(
                        weekStart.dayOfMonth.toString(),
                        fontFamily = LocalNumericFontFamily.current,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Day of month shown below each weekly score.",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textMuted,
        )
    }
}

@Composable
private fun GoalRow(
    goal: GoalEntity,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val tokens = LocalExecutingTokens.current
    EvoCard(elevated = true, contentPadding = 8.dp) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                EvoCheckbox(
                    checked = goal.isCompleted,
                    onCheckedChange = { onToggle() },
                    label = "Mark ${goal.title} ${if (goal.isCompleted) "not completed" else "completed"}",
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        goal.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatGoalValue(goal),
                        fontFamily = LocalNumericFontFamily.current,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit goal ${goal.title}",
                        tint = tokens.textSecondary,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete goal ${goal.title}",
                        tint = tokens.danger,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onMoveUp, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Move up", color = tokens.textSecondary, maxLines = 1)
                }
                TextButton(onClick = onMoveDown, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Move down", color = tokens.textSecondary, maxLines = 1)
                }
            }
        }
    }
}

internal fun reviewTrendLabel(trend: Int): String = when {
    trend > 0 -> "+$trend points vs last week"
    trend < 0 -> "$trend points vs last week"
    else -> "No change vs last week"
}

internal fun reviewAverageMoodText(emoji: String?, average: Double): String =
    if (emoji == null) "–" else "$emoji ${formatDecimal(average)}"

internal fun formatDecimal(value: Double): String = if (value == 0.0) "–" else "%.1f".format(value)

internal fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) IndianNumberFormat.format(value.toLong()) else IndianNumberFormat.format(value)

internal fun formatGoalValue(goal: GoalEntity): String {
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
    EvoSheetDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add goal" else "Edit goal") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                EvoSegmentedControl(
                    options = listOf("Month", "Year", "Life"),
                    selectedIndex = when (scopeValue) {
                        GoalScope.MONTHLY -> 0
                        GoalScope.YEARLY -> 1
                        else -> 2
                    },
                    onSelect = {
                        scopeValue = when (it) {
                            0 -> GoalScope.MONTHLY
                            1 -> GoalScope.YEARLY
                            else -> GoalScope.LIFE
                        }
                    },
                )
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
                if (error.isNotBlank()) {
                    Text(
                        error,
                        color = LocalExecutingTokens.current.danger,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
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

/** STATS-01: habits 50%, Top 3 30%, mood/sleep/water 20% - shown, not just claimed. */
@Composable
private fun ScoreBreakdownCard(breakdown: WeekBreakdown) {
    val tokens = LocalExecutingTokens.current
    EvoSectionCard(
        title = "Score breakdown",
        subtitle = "Habits 50% · Top 3 30% · Mood, sleep and water 20%",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(EvoTokens.Space8)) {
            BreakdownRow("Habits", breakdown.habitPercent, breakdown.habitContribution, 50)
            BreakdownRow("Top 3", breakdown.topThreePercent, breakdown.topThreeContribution, 30)
            BreakdownRow("Logs", breakdown.logsPercent, breakdown.logsContribution, 20)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.hairline),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Week total",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${breakdown.total}",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.accentText,
                )
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    percent: Int,
    contribution: Int,
    weight: Int,
) {
    val tokens = LocalExecutingTokens.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$label · $weight%",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$percent% → $contribution pts",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textPrimary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tokens.hairline),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(percent.coerceIn(0, 100) / 100f)
                    .fillMaxHeight()
                    .background(tokens.accent.copy(alpha = 0.65f)),
            )
        }
    }
}

/** STATS-01: twelve weeks of days, one cell per day, so streaks and gaps are visible. */
@Composable
private fun StatsHeatmapCard(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    today: LocalDate,
) {
    val tokens = LocalExecutingTokens.current
    val weeks = 12
    val daysPerWeek = 7
    val start = remember(today) { today.minusDays((weeks * daysPerWeek - 1).toLong()) }
    val values = remember(habits, logs, start) {
        (0 until weeks * daysPerWeek).map { offset ->
            HomeMetrics.completionForDay(habits, logs, start.plusDays(offset.toLong()).toEpochDay())
        }
    }
    EvoSectionCard(
        title = "12-week heatmap",
        subtitle = "Each cell is a day; brighter means more of the active habits were done.",
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .semantics {
                    contentDescription = "Twelve week heatmap of daily habit completion"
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
                drawRoundRect(
                    color = if (value <= 0.001f) tokens.hairline else tokens.accent.copy(alpha = 0.25f + 0.75f * value),
                    topLeft = Offset(left + week * (cell + gap), day * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(cell * 0.28f, cell * 0.28f),
                )
            }
        }
    }
}

@Composable
private fun StreakCard(current: Int, best: Int) {
    val tokens = LocalExecutingTokens.current
    EvoSectionCard(
        title = "Streaks",
        subtitle = "A skipped day is neutral: it never breaks a streak.",
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
            Column(Modifier.weight(1f)) {
                Text(
                    "$current",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                )
                Text("current days", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "$best",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                )
                Text("best in 365 days", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }
    }
}

/** DISCIPLINE-01: days with at least 80% of the active (non-skipped) habits done. */
@Composable
private fun DisciplineCard(current: Int, monthDays: Int) {
    val tokens = LocalExecutingTokens.current
    EvoSectionCard(
        title = "Discipline",
        subtitle = "A discipline day completes at least 80% of the day's active habits.",
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EvoTokens.CardGap)) {
            Column(Modifier.weight(1f)) {
                Text(
                    "$current",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.accentText,
                )
                Text("day run", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "$monthDays",
                    fontFamily = LocalNumericFontFamily.current,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.textPrimary,
                )
                Text("this month", style = MaterialTheme.typography.labelSmall, color = tokens.textSecondary)
            }
        }
    }
}

/** REPORT-01: the report is plain text the user can read before the share sheet opens. */
@Composable
private fun ShareReportCard(report: String) {
    val context = LocalContext.current
    val tokens = LocalExecutingTokens.current
    EvoSectionCard(
        title = "Share week report",
        subtitle = "A plain-text summary of this week. Nothing is uploaded by the app.",
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                report,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            EvoButton(
                text = "Share report",
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "EXECUTING week report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(send, "Share week report"))
                    }.onFailure {
                        Toast.makeText(context, "No app available to share this report.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

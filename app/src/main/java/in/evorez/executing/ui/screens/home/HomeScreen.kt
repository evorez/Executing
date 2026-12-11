package `in`.evorez.executing.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.HomeSectionKey
import `in`.evorez.executing.data.preferences.QuickActionKey
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.SectionHeader
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.MountainSunriseArt
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitCreator: () -> Unit,
    onOpenHabitNumericLog: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenQuickTaskCreator: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenTrackers: () -> Unit,
    onQuickWater: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenGoalDetail: (Long) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDisciplineMode: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val dateHeader = remember {
        today.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
    }

    val logsByHabitToday = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val logsByHabit = remember(allLogs) {
        allLogs.groupBy { it.habitId }
    }

    val scheduledToday = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedTodayCount = remember(scheduledToday, logsByHabitToday) {
        scheduledToday.count { logsByHabitToday[it.id]?.state == HabitDayState.COMPLETED }
    }
    val remainingCount = (scheduledToday.size - completedTodayCount).coerceAtLeast(0)
    val dailyFraction = if (scheduledToday.isEmpty()) 0f else completedTodayCount.toFloat() / scheduledToday.size

    val topStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }

    val monthlyConsistency = remember(activeHabits, allLogs, today) {
        AnalyticsCalculator.completionRateForRange(
            habits = activeHabits,
            logs = allLogs,
            startDate = today.withDayOfMonth(1),
            endDate = today,
            today = today
        )
    }

    val todayTop3 = remember(allTasks, todayIso) {
        allTasks.filter { it.dateIso == todayIso && it.isTopThree }.take(3)
    }

    val nowMinutes = LocalTime.now().let { it.hour * 60 + it.minute }
    val nextBlock = remember(allBlocks, todayIso, nowMinutes) {
        allBlocks
            .filter { it.dateIso == todayIso && !it.isCompleted && it.endMinutes >= nowMinutes }
            .minByOrNull { it.startMinutes }
    }
    val nextPendingHabit = remember(scheduledToday, logsByHabitToday) {
        scheduledToday.firstOrNull { logsByHabitToday[it.id]?.state != HabitDayState.COMPLETED }
    }

    val comebackSuggestion = remember(activeHabits, allLogs, today) {
        ComebackEngine.evaluate(activeHabits, allLogs, today)
    }
    var comebackDismissed by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Execute the day."
            hour < 17 -> "Progress over perfection."
            else -> "A fresh page. Finish strong."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ExecutingTopBar(
            title = if (settings.disciplineModeEnabled) "Discipline Mode" else "EXECUTING",
            subtitle = dateHeader,
            actions = {
                IconButton(
                    onClick = { onToggleDisciplineMode(!settings.disciplineModeEnabled) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = if (settings.disciplineModeEnabled) "Exit Discipline Mode" else "Enter Discipline Mode",
                        tint = if (settings.disciplineModeEnabled) colors.accent else colors.textSecondary
                    )
                }
                if (!settings.disciplineModeEnabled) {
                    IconButton(
                        onClick = { showCustomizeSheet = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Customize Home",
                            tint = colors.textSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = colors.textSecondary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = ExecutingSpacing.navClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (settings.disciplineModeEnabled) {
                // Section 20: Distraction-free Discipline Mode
                item(key = "discipline_banner") {
                    ExecutingCard(elevated = true, accentBorder = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Essential Execution View",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "$completedTodayCount of ${scheduledToday.size} habits · ${todayTop3.count { it.isCompleted }}/${todayTop3.size} priorities",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Button(
                                onClick = onOpenFocus,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Focus")
                            }
                        }
                    }
                }

                item(key = "disc_next") {
                    NextUpCard(
                        nextBlock = nextBlock,
                        nextHabit = nextPendingHabit,
                        onOpenFocus = onOpenFocus,
                        onToggleHabit = onToggleHabit
                    )
                }

                item(key = "disc_top3") {
                    TopPrioritiesHomeCard(
                        priorities = todayTop3,
                        onToggleTask = onToggleTask,
                        onAddTask = onOpenQuickTaskCreator
                    )
                }

                item(key = "disc_habits") {
                    TodayHabitsCard(
                        habits = scheduledToday,
                        logsToday = logsByHabitToday,
                        onToggle = onToggleHabit,
                        onOpenNumeric = onOpenHabitNumericLog,
                        onOpenDetail = onOpenHabitDetail,
                        onAddHabit = onOpenHabitCreator,
                        onOpenTemplates = onOpenTemplates
                    )
                }
            } else {
                // Full Home Execution Dashboard
                if (settings.backgroundIllustrationEnabled) {
                    item(key = "hero_art") {
                        Column {
                            MountainSunriseArt(height = 72.dp)
                            if (settings.showGreetings) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                } else if (settings.showGreetings) {
                    item(key = "greeting_only") {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                    }
                }

                if (comebackSuggestion != null && !comebackDismissed) {
                    item(key = "comeback_card") {
                        ExecutingCard(elevated = true, accentBorder = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "COMEBACK MODE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent
                                )
                                IconButton(
                                    onClick = { comebackDismissed = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = comebackSuggestion.headline,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = comebackSuggestion.rationale,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        comebackDismissed = true
                                        onToggleDisciplineMode(true)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Focus on Top 2")
                                }
                                OutlinedButton(
                                    onClick = { comebackDismissed = true },
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Text("Keep Full Plan", color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }

                settings.homeSectionOrder.forEach { section ->
                    if (section !in settings.hiddenHomeSections) {
                        when (section) {
                            HomeSectionKey.PROGRESS_SUMMARY -> item(key = section.name) {
                                ExecutingCard(elevated = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        ExecutingProgressRing(
                                            progress = dailyFraction,
                                            centerLabel = "${(dailyFraction * 100).roundToInt()}%",
                                            centerSubLabel = "Today"
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (scheduledToday.isEmpty()) "No habits scheduled today"
                                                else if (remainingCount == 0) "All today's habits complete"
                                                else "$remainingCount remaining today",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                MetricPill("Streak", "${topStreak}d")
                                                MetricPill("Month", monthlyConsistency?.let { "$it%" } ?: "—")
                                                MetricPill("Done", "$completedTodayCount/${scheduledToday.size}")
                                            }
                                        }
                                    }
                                }
                            }

                            HomeSectionKey.QUICK_ACTIONS -> item(key = section.name) {
                                Column {
                                    SectionHeader("Quick Actions")
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        settings.enabledQuickActions.forEach { qa ->
                                            val icon = when (qa) {
                                                QuickActionKey.ADD_HABIT -> Icons.Outlined.Add
                                                QuickActionKey.COMPLETE_HABIT -> Icons.Outlined.CheckCircle
                                                QuickActionKey.ADD_TASK -> Icons.Outlined.Add
                                                QuickActionKey.START_FOCUS -> Icons.Outlined.Bolt
                                                QuickActionKey.WRITE_JOURNAL -> Icons.Outlined.EditNote
                                                QuickActionKey.LOG_MOOD -> Icons.Outlined.Mood
                                                QuickActionKey.LOG_WATER -> Icons.Outlined.WaterDrop
                                                QuickActionKey.REVIEW_PROGRESS -> Icons.Outlined.Schedule
                                            }
                                            QuickActionPill(
                                                label = qa.label,
                                                icon = icon,
                                                onClick = {
                                                    when (qa) {
                                                        QuickActionKey.ADD_HABIT -> onOpenHabitCreator()
                                                        QuickActionKey.COMPLETE_HABIT -> nextPendingHabit?.let(onToggleHabit)
                                                        QuickActionKey.ADD_TASK -> onOpenQuickTaskCreator()
                                                        QuickActionKey.START_FOCUS -> onOpenFocus()
                                                        QuickActionKey.WRITE_JOURNAL -> onOpenJournal()
                                                        QuickActionKey.LOG_MOOD -> onOpenTrackers()
                                                        QuickActionKey.LOG_WATER -> onQuickWater()
                                                        QuickActionKey.REVIEW_PROGRESS -> onOpenStats()
                                                    }
                                                }
                                            )
                                        }
                                        QuickActionPill(
                                            label = "Debrief",
                                            icon = Icons.Outlined.NightsStay,
                                            onClick = onOpenDebrief
                                        )
                                    }
                                }
                            }

                            HomeSectionKey.NEXT_UP -> item(key = section.name) {
                                NextUpCard(
                                    nextBlock = nextBlock,
                                    nextHabit = nextPendingHabit,
                                    onOpenFocus = onOpenFocus,
                                    onToggleHabit = onToggleHabit
                                )
                            }

                            HomeSectionKey.TOP_PRIORITIES -> item(key = section.name) {
                                TopPrioritiesHomeCard(
                                    priorities = todayTop3,
                                    onToggleTask = onToggleTask,
                                    onAddTask = onOpenQuickTaskCreator
                                )
                            }

                            HomeSectionKey.TODAY_HABITS -> item(key = section.name) {
                                TodayHabitsCard(
                                    habits = scheduledToday,
                                    logsToday = logsByHabitToday,
                                    onToggle = onToggleHabit,
                                    onOpenNumeric = onOpenHabitNumericLog,
                                    onOpenDetail = onOpenHabitDetail,
                                    onAddHabit = onOpenHabitCreator,
                                    onOpenTemplates = onOpenTemplates
                                )
                            }

                            HomeSectionKey.ACTIVE_GOALS -> item(key = section.name) {
                                Column {
                                    SectionHeader("Active Goals", actionLabel = "View All", onAction = onOpenGoals)
                                    if (goals.isEmpty()) {
                                        ExecutingCard {
                                            Text(
                                                text = "No active goals yet. Link daily habits to a measurable target in Goals.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    } else {
                                        ExecutingCard {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                goals.take(3).forEach { gwm ->
                                                    val linkedTasks = allTasks.filter { it.linkedGoalId == gwm.goal.id }
                                                    val linkedHabits = activeHabits.filter { it.linkedGoalId == gwm.goal.id }
                                                    val pct = AnalyticsCalculator.computeGoalProgress(
                                                        gwm,
                                                        linkedTasks,
                                                        linkedHabits,
                                                        allLogs
                                                    )
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { onOpenGoalDetail(gwm.goal.id) }
                                                            .padding(vertical = 4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = gwm.goal.title,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = colors.textPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Text(
                                                                text = pct?.let { "${(it * 100).roundToInt()}%" } ?: "Active",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = colors.accent
                                                            )
                                                        }
                                                        if (pct != null) {
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            LinearProgressIndicator(
                                                                progress = { pct },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(5.dp)
                                                                    .clip(RoundedCornerShape(99.dp)),
                                                                color = colors.accent,
                                                                trackColor = colors.surfaceMuted
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HomeSectionKey.DAILY_SUMMARY_STATS -> item(key = section.name) {
                                ExecutingCard(onClick = onOpenStats) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Monthly Consistency",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textSecondary
                                            )
                                            Text(
                                                text = monthlyConsistency?.let { "$it%" } ?: "Not enough data yet",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = colors.textPrimary
                                            )
                                        }
                                        Text(
                                            text = "Insights →",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            containerColor = colors.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Customize Dashboard", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    TextButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    showGreetings = true,
                                    backgroundIllustrationEnabled = true,
                                    cardDensity = CardDensity.COMFORTABLE,
                                    homeSectionOrder = HomeSectionKey.entries,
                                    hiddenHomeSections = emptySet()
                                )
                            }
                        }
                    ) {
                        Text("Restore Defaults", color = colors.accent)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Contextual Greeting", color = colors.textPrimary)
                    Switch(
                        checked = settings.showGreetings,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(showGreetings = checked) } }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Horizon Illustration", color = colors.textPrimary)
                    Switch(
                        checked = settings.backgroundIllustrationEnabled,
                        onCheckedChange = { checked -> onUpdateSettings { it.copy(backgroundIllustrationEnabled = checked) } }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardDensity.entries.forEach { d ->
                        ExecutingPillChip(
                            label = "${d.label} Density",
                            selected = settings.cardDensity == d,
                            onClick = { onUpdateSettings { it.copy(cardDensity = d) } }
                        )
                    }
                }

                Text("Sections (Order & Visibility)", style = MaterialTheme.typography.titleSmall, color = colors.textSecondary)
                settings.homeSectionOrder.forEachIndexed { idx, key ->
                    val hidden = key in settings.hiddenHomeSections
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = key.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hidden) colors.textTertiary else colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val mutable = settings.homeSectionOrder.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx - 1, item)
                                    onUpdateSettings { it.copy(homeSectionOrder = mutable) }
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.textSecondary)
                        }
                        IconButton(
                            onClick = {
                                if (idx < settings.homeSectionOrder.lastIndex) {
                                    val mutable = settings.homeSectionOrder.toMutableList()
                                    val item = mutable.removeAt(idx)
                                    mutable.add(idx + 1, item)
                                    onUpdateSettings { it.copy(homeSectionOrder = mutable) }
                                }
                            },
                            enabled = idx < settings.homeSectionOrder.lastIndex
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = colors.textSecondary)
                        }
                        IconButton(
                            onClick = {
                                onUpdateSettings { s ->
                                    val nextHidden = if (hidden) s.hiddenHomeSections - key else s.hiddenHomeSections + key
                                    s.copy(hiddenHomeSections = nextHidden)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (hidden) "Show section" else "Hide section",
                                tint = if (hidden) colors.textTertiary else colors.accent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    val colors = ExecutingTheme.colors
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(ExecutingRadii.pill))
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
    }
}

@Composable
private fun NextUpCard(
    nextBlock: PlannerBlockEntity?,
    nextHabit: HabitEntity?,
    onOpenFocus: () -> Unit,
    onToggleHabit: (HabitEntity) -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("NEXT EXECUTION", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                Spacer(modifier = Modifier.height(4.dp))
                when {
                    nextBlock != null -> {
                        val sh = nextBlock.startMinutes / 60
                        val sm = nextBlock.startMinutes % 60
                        Text(
                            text = nextBlock.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "%02d:%02d · %s".format(sh, sm, nextBlock.category),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    nextHabit != null -> {
                        Text(
                            text = nextHabit.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (nextHabit.description.isNotBlank()) nextHabit.description else nextHabit.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    else -> {
                        Text(
                            text = "All scheduled actions complete",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Start a focus block or capture a reflection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (nextBlock == null && nextHabit != null && nextHabit.type == HabitType.BOOLEAN) {
                OutlinedButton(
                    onClick = { onToggleHabit(nextHabit) },
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Done", color = colors.accent)
                }
            } else {
                OutlinedButton(
                    onClick = onOpenFocus,
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text("Focus", color = colors.accent)
                }
            }
        }
    }
}

@Composable
private fun TopPrioritiesHomeCard(
    priorities: List<TaskEntity>,
    onToggleTask: (TaskEntity) -> Unit,
    onAddTask: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column {
        SectionHeader("Top 3 Priorities", actionLabel = "Add", onAction = onAddTask)
        ExecutingCard {
            if (priorities.isEmpty()) {
                Text(
                    text = "Define your 3 most important outcomes for today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    priorities.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleTask(task) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (task.isCompleted) "Completed" else "Pending",
                                tint = if (task.isCompleted) colors.success else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (task.isCompleted) colors.textTertiary else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHabitsCard(
    habits: List<HabitEntity>,
    logsToday: Map<Long, HabitLogEntity>,
    onToggle: (HabitEntity) -> Unit,
    onOpenNumeric: (HabitEntity) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onAddHabit: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val colors = ExecutingTheme.colors
    Column {
        SectionHeader("Today's Habits", actionLabel = "+ New", onAction = onAddHabit)
        if (habits.isEmpty()) {
            ExecutingEmptyState(
                icon = Icons.Outlined.CheckCircle,
                title = "No habits scheduled today",
                message = "Create your first habit or load a starter discipline template.",
                actionLabel = "Browse Templates",
                onAction = onOpenTemplates
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                habits.forEach { habit ->
                    val log = logsToday[habit.id]
                    val state = HabitScheduleEngine.resolveDayState(habit, LocalDate.now(), log)
                    val isDone = state == HabitDayState.COMPLETED
                    val fraction = HabitScheduleEngine.progressFraction(habit, log)

                    ExecutingCard(onClick = { onOpenDetail(habit.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) colors.successSoft else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isDone) colors.success else colors.border,
                                        CircleShape
                                    )
                                    .clickable {
                                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                            onOpenNumeric(habit)
                                        } else {
                                            onToggle(habit)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Completed",
                                        tint = colors.success,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (habit.type == HabitType.AVOIDANCE) "⊘" else "",
                                        color = colors.textTertiary,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isDone) colors.textSecondary else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = when (habit.type) {
                                    HabitType.NUMERICAL, HabitType.DURATION -> {
                                        val cur = log?.recordedValue ?: 0.0
                                        "${cur.toInt()} / ${habit.targetValue.toInt()} ${habit.unit}"
                                    }
                                    HabitType.AVOIDANCE -> "Avoidance · ${habit.category}"
                                    HabitType.BOOLEAN -> habit.category
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                AnimatedVisibility(visible = fraction > 0f && !isDone) {
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(99.dp)),
                                        color = colors.accent,
                                        trackColor = colors.surfaceMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

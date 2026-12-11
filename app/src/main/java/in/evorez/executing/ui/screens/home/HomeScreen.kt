package `in`.evorez.executing.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.AnalyticsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingBorders
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.MountainSunriseArt
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

@Composable
fun HomeScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    reviews: List<ReviewRecordEntity>,
    onToggleHabit: (HabitEntity) -> Unit,
    onLogHabitDelta: (HabitEntity, Double) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitCreator: () -> Unit,
    onOpenHabitNumericLog: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenQuickTaskCreator: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogMood: (Int) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val todayLogsMap = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }

    val scheduledToday = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedToday = scheduledToday.count { habit ->
        HabitScheduleEngine.resolveDayState(habit, today, todayLogsMap[habit.id], today) == HabitDayState.COMPLETED
    }
    val completionFraction = if (scheduledToday.isEmpty()) 0f else completedToday.toFloat() / scheduledToday.size

    val topThreeTasks = remember(allTasks, todayIso) {
        allTasks.filter { it.dateIso == todayIso && it.isTopThree }.take(3)
    }

    val nextBlock = remember(allBlocks, todayIso, nowMinutes) {
        allBlocks.filter { it.dateIso == todayIso && it.endMinutes >= nowMinutes }
            .minByOrNull { it.startMinutes }
    }

    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }

    val monthRate = remember(activeHabits, allLogs, today) {
        AnalyticsCalculator.completionRateForRange(activeHabits, allLogs, today.withDayOfMonth(1), today, today) ?: 0
    }

    val weekKey = "${today.year}-W${today.get(WeekFields.ISO.weekOfWeekBasedYear())}"
    val weeklyFocusText = remember(reviews, weekKey) {
        reviews.firstOrNull { it.periodKey == weekKey }?.nextPrioritiesText?.takeIf { it.isNotBlank() }
    }

    val heatmap12Weeks = remember(activeHabits, allLogs, today) {
        AnalyticsCalculator.buildAnnualHeatmap(activeHabits, allLogs, today, daysBack = 83)
    }

    val sevenDays = remember(today, activeHabits, allLogs) {
        val sunday = today.minusDays((today.dayOfWeek.value % 7).toLong())
        (0..6).map { offset ->
            val day = sunday.plusDays(offset.toLong())
            val dIso = day.toString()
            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, day) }
            val done = sched.count { h ->
                val l = logsByHabit[h.id]?.firstOrNull { it.dateIso == dIso }
                HabitScheduleEngine.resolveDayState(h, day, l, today) == HabitDayState.COMPLETED
            }
            val pct = if (sched.isEmpty()) 0f else done.toFloat() / sched.size
            Triple(day, done, pct)
        }
    }

    val recordedDaysCount = remember(allLogs) { allLogs.map { it.dateIso }.distinct().size }
    val moodTracker = remember(trackers) { trackers.firstOrNull { it.key == "mood" } }
    val todayMood = remember(trackerLogs, moodTracker, todayIso) {
        moodTracker?.let { mt -> trackerLogs.firstOrNull { it.trackerId == mt.id && it.dateIso == todayIso }?.value?.toInt() }
    }

    val todayIntention = if (settings.todayIntentionDateIso == todayIso) settings.todayIntention else ""

    var showMantraDialog by remember { mutableStateOf(false) }
    var showIntentionDialog by remember { mutableStateOf(false) }

    val (greetingTitle, greetingSub) = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning." to "Start sharp. Execute the first block."
            hour < 17 -> "Good afternoon." to "Stay steady. Protect your focus."
            hour < 21 -> "Good evening." to "Close open loops with intention."
            else -> "Good night." to "Rest well. Tomorrow is another page."
        }
    }
    val dateLabel = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Brand Header Bar with custom Metallic/Crimson E Logo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(androidx.compose.ui.graphics.Color(0xFF000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.executing_logo),
                        contentDescription = "EXECUTING logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "EXECUTING",
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(ExecutingBorders.hairline, colors.borderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Settings",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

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
            // 1. Greeting
            if (settings.showGreetings) {
                item(key = "greeting") {
                    Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)) {
                        Text(
                            text = greetingTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$greetingSub · $dateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 2. Mountain Sunrise Art Card
            if (settings.backgroundIllustrationEnabled) {
                item(key = "horizon_art") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                            .clip(RoundedCornerShape(ExecutingRadii.md))
                            .background(colors.surface)
                            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.md))
                    ) {
                        MountainSunriseArt(modifier = Modifier.fillMaxSize())
                        Text(
                            text = "EXECUTE THE DAY",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = colors.textPrimary.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        )
                    }
                }
            }

            // 3. Daily Progress Ring Card
            item(key = "progress_ring") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = completionFraction,
                            centerLabel = "${(completionFraction * 100).toInt()}%",
                            size = 86.dp,
                            strokeWidth = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$completedToday / ${scheduledToday.size}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "tasks completed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // 4. Weekly Focus Card
            item(key = "weekly_focus") {
                ExecutingCard(onClick = onOpenWeeklyReview) {
                    Text("WEEKLY FOCUS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = weeklyFocusText ?: "Set one line to steer the week.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Open weekly review",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent
                    )
                }
            }

            // 5. Top 3 Card
            item(key = "top_3") {
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.accent)
                            )
                            Text("Top 3", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        Text(
                            text = "Plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                .clickable(onClick = onOpenPlanner)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (topThreeTasks.isEmpty()) {
                        Text(
                            text = "Name the three tasks that would make today count.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.clickable(onClick = onOpenQuickTaskCreator)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            topThreeTasks.forEachIndexed { idx, task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleTask(task) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "0${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (task.isCompleted) colors.textTertiary else colors.accent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                                        ),
                                        color = if (task.isCompleted) colors.textTertiary else colors.textPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Next Up Card
            item(key = "next_up") {
                ExecutingCard(onClick = onOpenPlanner) {
                    Text("NEXT UP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (nextBlock != null) {
                        Text(
                            text = "${nextBlock.title} · %02d:%02d – %02d:%02d".format(
                                nextBlock.startMinutes / 60, nextBlock.startMinutes % 60,
                                nextBlock.endMinutes / 60, nextBlock.endMinutes % 60
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                    } else {
                        Text(
                            text = "No time blocks left today. Open Plan to schedule focus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // 7. Today's Tasks List
            item(key = "today_tasks_list") {
                if (scheduledToday.isEmpty()) {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.EventAvailable,
                        title = "No tasks scheduled for today",
                        message = "Create a daily task to start building your execution ledger.",
                        actionLabel = "Create First Task",
                        onAction = onOpenHabitCreator
                    )
                } else {
                    ExecutingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TODAY'S TASKS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            Text(
                                text = "$completedToday/${scheduledToday.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            scheduledToday.forEach { habit ->
                                val log = todayLogsMap[habit.id]
                                val state = HabitScheduleEngine.resolveDayState(habit, today, log, today)
                                val done = state == HabitDayState.COMPLETED
                                val partial = state == HabitDayState.PARTIALLY_COMPLETED

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.6f))
                                        .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .clickable { onOpenHabitDetail(habit.id) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surfaceMuted),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = taskBadgeEmoji(habit.iconKey, habit.category),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (done) TextDecoration.LineThrough else null
                                            ),
                                            color = if (done) colors.textTertiary else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = when {
                                            habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> {
                                                val v = log?.recordedValue ?: 0.0
                                                if (v > 0) "${v.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim()
                                                else "${habit.targetValue.toInt()} ${habit.unit}".trim()
                                            }
                                            habit.description.isNotBlank() -> habit.description
                                            else -> habit.category
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surface)
                                                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val step = if (habit.type == HabitType.DURATION) 15.0 else 1.0
                                                    onLogHabitDelta(habit, step)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = if (habit.type == HabitType.DURATION) "+15m" else "+1",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = colors.accent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    done -> colors.accent
                                                    partial -> colors.accentSoft
                                                    else -> colors.surfaceMuted
                                                }
                                            )
                                            .border(
                                                ExecutingBorders.hairline,
                                                if (done) colors.accent else colors.border,
                                                CircleShape
                                            )
                                            .clickable {
                                                if (habit.type == HabitType.NUMERICAL && !done) {
                                                    onOpenHabitNumericLog(habit)
                                                } else {
                                                    onToggleHabit(habit)
                                                }
                                            }
                                            .semantics { contentDescription = "Complete ${habit.name}" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (done) colors.onAccent else colors.textTertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Mood Today (5 Emoji Pills matching Image 2)
            item(key = "mood_today") {
                ExecutingCard {
                    Text("Mood today", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Tap one to log today's mood.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    val moods = listOf(5 to "😄", 4 to "🙂", 3 to "😐", 2 to "🙁", 1 to "😞")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        moods.forEach { (level, emoji) ->
                            val selected = todayMood == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accentSoft else colors.surfaceElevated)
                                    .border(
                                        width = if (selected) ExecutingBorders.focused else ExecutingBorders.hairline,
                                        color = if (selected) colors.accent else colors.borderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onLogMood(level) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            // 9. Personal Mantra Card
            item(key = "mantra") {
                ExecutingCard(onClick = { showMantraDialog = true }) {
                    Text("MANTRA", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(6.dp))
                    val lines = settings.userMantra.trim().lines()
                    val firstPart = lines.dropLast(1).joinToString(" ")
                    val lastLine = lines.lastOrNull().orEmpty()
                    if (firstPart.isNotBlank()) {
                        Text(
                            text = firstPart,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = buildAnnotatedString {
                            val words = lastLine.split(" ")
                            if (words.size >= 2) {
                                append(words.dropLast(2).joinToString(" "))
                                if (words.size > 2) append(" ")
                                withStyle(SpanStyle(color = colors.accent)) {
                                    append(words.takeLast(2).joinToString(" "))
                                }
                            } else {
                                withStyle(SpanStyle(color = colors.accent)) { append(lastLine) }
                            }
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap to edit your personal rules / mantra",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textTertiary
                    )
                }
            }

            // 10. Quick Actions Row
            item(key = "quick_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.accent)
                        )
                        Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionSquare("Add task", Icons.Outlined.Add, onOpenHabitCreator, Modifier.weight(1f))
                        QuickActionSquare("Insights", Icons.Outlined.Analytics, onOpenStats, Modifier.weight(1f))
                        QuickActionSquare("Plan day", Icons.Outlined.CalendarMonth, onOpenPlanner, Modifier.weight(1f))
                        QuickActionSquare("Debrief", Icons.Outlined.DarkMode, onOpenDebrief, Modifier.weight(1f))
                    }
                }
            }

            // 11. 3-Stat Row (Streak, This Month %, Goals)
            item(key = "three_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatTile(Icons.Outlined.LocalFireDepartment, "$bestStreak", "Day Streak", onOpenStats, Modifier.weight(1f))
                    MiniStatTile(Icons.Outlined.EventAvailable, "$monthRate%", "This Month %", onOpenStats, Modifier.weight(1f))
                    MiniStatTile(Icons.Outlined.TrackChanges, "${goals.size}", "Goals", onOpenGoals, Modifier.weight(1f))
                }
            }

            // 12. 12-Week Heatmap Card
            item(key = "heatmap_12w") {
                ExecutingCard(onClick = onOpenStats) {
                    Text("12-WEEK HEATMAP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    val cols = (heatmap12Weeks.size + 6) / 7
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                    ) {
                        val cell = 9.dp.toPx()
                        val gap = 3.dp.toPx()
                        val totalW = cols * (cell + gap) - gap
                        val startX = ((size.width - totalW) / 2f).coerceAtLeast(0f)
                        heatmap12Weeks.forEachIndexed { idx, c ->
                            val col = idx / 7
                            val row = idx % 7
                            val fill = when {
                                c.scheduledCount == 0 || c.intensity <= 0f -> colors.surfaceMuted
                                c.intensity < 0.4f -> colors.accent.copy(alpha = 0.34f)
                                c.intensity < 0.75f -> colors.accent.copy(alpha = 0.68f)
                                else -> colors.accent
                            }
                            drawRoundRect(
                                color = fill,
                                topLeft = Offset(startX + col * (cell + gap), row * (cell + gap)),
                                size = Size(cell, cell),
                                cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val fmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy") }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(today.minusDays(83).format(fmt), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text(today.format(fmt), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    }
                }
            }

            // 13. Seven Days Row
            item(key = "seven_days") {
                ExecutingCard {
                    Text("SEVEN DAYS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        sevenDays.forEach { (date, done, pct) ->
                            val letter = date.dayOfWeek.name.first().toString()
                            val isToday = date == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(
                                            color = colors.surfaceMuted,
                                            style = Stroke(width = 3.dp.toPx())
                                        )
                                        if (pct > 0f) {
                                            drawArc(
                                                color = colors.accent,
                                                startAngle = -90f,
                                                sweepAngle = 360f * pct,
                                                useCenter = false,
                                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$done",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isToday) colors.accent else colors.textPrimary
                                    )
                                }
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) colors.textPrimary else colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }

            // 14. Observations Card
            item(key = "observations") {
                ExecutingCard {
                    Text("OBSERVATIONS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (recordedDaysCount >= 14) {
                            "$recordedDaysCount active days logged locally. Your current monthly consistency is $monthRate%."
                        } else {
                            "Fourteen recorded days unlock local observations. Nothing leaves this device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            // 15. Today's Intention Card
            item(key = "today_intention") {
                ExecutingCard(onClick = { showIntentionDialog = true }) {
                    Text("TODAY'S INTENTION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = todayIntention.ifBlank { "One line about the day you intend to have." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (todayIntention.isBlank()) colors.textSecondary else colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (todayIntention.isBlank()) "Set intention" else "Edit intention",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accent
                    )
                }
            }
        }
    }

    if (showMantraDialog) {
        var draft by remember(settings.userMantra) { mutableStateOf(settings.userMantra) }
        AlertDialog(
            onDismissRequest = { showMantraDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Personal Mantra", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Your rules / mantra") },
                    minLines = 3,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onUpdateSettings { it.copy(userMantra = draft.trim()) }
                        }
                        showMantraDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showMantraDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showIntentionDialog) {
        var draft by remember(todayIntention) { mutableStateOf(todayIntention) }
        AlertDialog(
            onDismissRequest = { showIntentionDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Today's Intention", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("One line for today") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                todayIntention = draft.trim(),
                                todayIntentionDateIso = todayIso
                            )
                        }
                        showIntentionDialog = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showIntentionDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun QuickActionSquare(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .background(colors.surface)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.md))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun MiniStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ExecutingRadii.md))
            .background(colors.surface)
            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(ExecutingRadii.md))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.textPrimary
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary, maxLines = 1)
    }
}

fun taskBadgeEmoji(iconKey: String, category: String): String = when (iconKey.lowercase()) {
    "sun" -> "☀️"
    "bolt" -> "🧠"
    "book" -> "📖"
    "edit" -> "✍️"
    "moon" -> "🌙"
    "water" -> "💧"
    "run" -> "🏃"
    "dumbbell" -> "💪"
    "lotus" -> "🧘"
    "code" -> "💻"
    "shield" -> "🛡️"
    "target" -> "🎯"
    else -> when (category.lowercase()) {
        "health" -> "💧"
        "study" -> "📚"
        "fitness" -> "🏃"
        "mindfulness" -> "🧘"
        "focus", "deep work" -> "🧠"
        "planning" -> "🗓️"
        else -> "✅"
    }
}

private val Int.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)
private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

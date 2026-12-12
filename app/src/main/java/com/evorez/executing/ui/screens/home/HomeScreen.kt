package com.evorez.executing.ui.screens.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.R
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.ReviewRecordEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.db.TrackerLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.engine.formatTimeRange12Hour
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.TaskIconTile
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.pressableClick
import com.evorez.executing.ui.components.sharedTaskBounds
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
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
    onToggleTopThree: (HabitEntity) -> Unit,
    onLogHabitDelta: (HabitEntity, Double) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenHabitCreator: () -> Unit,
    onOpenHabitNumericLog: (HabitEntity) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogMood: (Int) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val reducedMotion = ExecutingTheme.reduceMotion
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val nowMinutes = remember { LocalTime.now().hour * 60 + LocalTime.now().minute }

    val todayLogsMap = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }

    // Starred tasks auto-sort to the top of today's task list
    val scheduledToday = remember(activeHabits, today) {
        activeHabits
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }

    val todayUnifiedStats = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.computeStats(activeHabits, allLogs, today, today, today = today)
    }
    val todaySummary = todayUnifiedStats.completionSummary
    val completedToday = todaySummary.completedCount
    val effectiveScheduledToday = todaySummary.scheduledCount
    val completionFraction = todaySummary.fraction
    val todayRatePercent = todaySummary.ratePercent
    val topCurrentStreak = remember(todayUnifiedStats) {
        todayUnifiedStats.habitStats.values.maxOfOrNull { it.currentStreak } ?: 0
    }

    // Streak pop animation + live streak feedback whenever any task is ticked
    var tickPulseCounter by remember { mutableIntStateOf(0) }
    var streakBannerTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val streakScale = remember { Animatable(1f) }
    LaunchedEffect(tickPulseCounter, topCurrentStreak) {
        if (tickPulseCounter > 0) {
            streakScale.snapTo(1f)
            streakScale.animateTo(1.26f, tween(durationMillis = if (reducedMotion) 1 else 130))
            streakScale.animateTo(1f, ExecutingMotion.iosSpring(reducedMotion))
        }
    }
    LaunchedEffect(streakBannerTarget, tickPulseCounter) {
        if (streakBannerTarget != null) {
            delay(2500L)
            streakBannerTarget = null
        }
    }

    val nextTimedTask = remember(scheduledToday, nowMinutes) {
        scheduledToday
            .filter {
                val start = it.startTimeMinutes ?: return@filter false
                (start + it.durationMinutes) >= nowMinutes
            }
            .sortedWith(compareByDescending<HabitEntity> { it.isTopThree }.thenBy { it.startTimeMinutes ?: Int.MAX_VALUE })
            .firstOrNull()
    }

    val weekDays = remember(today) {
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val (greetingBase, greetingSub) = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning" to "Start sharp. Execute the first task."
            hour < 17 -> "Good afternoon" to "Stay steady. Protect your focus."
            hour < 21 -> "Good evening" to "Close open loops with intention."
            else -> "Good night" to "Rest well. Tomorrow is another page."
        }
    }
    val greetingTitle = remember(greetingBase, settings.userName) {
        val cleanName = settings.userName.trim()
        if (cleanName.isNotEmpty()) "$greetingBase, $cleanName" else "$greetingBase."
    }
    val dateLabel = remember(today) { formatFriendlyDateWithDay(today, today) }
    val bottomClearance = LocalExecutingBottomClearance.current

    // Locally-stored Profile Photo
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(settings.profilePhotoPath)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }.getOrNull()
            }
        } else {
            null
        }
    }

    var showProfileSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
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
                    text = executingWordmark("EXECUTING"),
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = colors.textPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Profile Avatar Button -> opens Profile Bottom Sheet
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft)
                        .border(ExecutingBorders.hairline, colors.accentBorder, CircleShape)
                        .clickable {
                            haptics.buttonPress()
                            showProfileSheet = true
                        }
                        .semantics { contentDescription = "Open Profile" },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = avatarBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (settings.userName.trim().isNotEmpty()) {
                        Text(
                            text = settings.userName.trim().first().uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onOpenSettings()
                    },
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
        }

        AnimatedVisibility(
            visible = streakBannerTarget != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 }
        ) {
            streakBannerTarget?.let { (hId, hName) ->
                val liveStreak = (todayUnifiedStats.habitStats[hId]?.currentStreak ?: 0).coerceAtLeast(1)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                        .background(colors.accentSoft)
                        .border(ExecutingBorders.hairline, colors.accentBorder, RoundedCornerShape(ExecutingRadii.pill))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$liveStreak day streak · $hName",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            // Mon–Sun Week Strip above Home's progress ring built from real completion logs
            item(key = "week_strip") {
                ExecutingCard(customPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { d ->
                            val isFuture = d.isAfter(today)
                            val isToday = d == today
                            val daySummary = remember(activeHabits, allLogs, d, today, isFuture) {
                                if (isFuture) null
                                else AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, d, d, today)
                            }
                            val isFull = daySummary != null && daySummary.scheduledCount > 0 &&
                                daySummary.completedCount == daySummary.scheduledCount
                            val isPartial = daySummary != null && daySummary.completedCount > 0 && !isFull

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isFuture) 0.45f else 1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) colors.accent else colors.textTertiary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isFuture -> colors.surfaceRecessed
                                                isFull -> colors.accent
                                                isPartial -> colors.accentSoft
                                                else -> colors.surface
                                            }
                                        )
                                        .border(
                                            width = if (isToday) ExecutingBorders.standard else ExecutingBorders.hairline,
                                            color = when {
                                                isFull -> colors.accent
                                                isToday -> colors.accentBorder
                                                else -> colors.border
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isFuture -> Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Future day",
                                            tint = colors.textTertiary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        isFull -> Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Completed",
                                            tint = colors.onAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        isPartial -> Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Daily Progress Ring Card + Animated Streak Pill
            item(key = "progress_ring") {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ExecutingProgressRing(
                            progress = completionFraction,
                            centerLabel = todayRatePercent?.let { "$it%" } ?: "—",
                            centerSubLabel = if (todayRatePercent == null) "No data" else null,
                            size = 86.dp,
                            strokeWidth = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (effectiveScheduledToday == 0) "No tasks" else "$completedToday / $effectiveScheduledToday",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textPrimary
                                )
                                // Animated Streak Pill (scale pop + haptic when task is ticked)
                                Row(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = streakScale.value
                                            scaleY = streakScale.value
                                        }
                                        .clip(RoundedCornerShape(ExecutingRadii.pill))
                                        .background(if (topCurrentStreak > 0) colors.accentSoft else colors.surfaceMuted)
                                        .border(
                                            ExecutingBorders.hairline,
                                            if (topCurrentStreak > 0) colors.accentBorder else colors.borderSubtle,
                                            RoundedCornerShape(ExecutingRadii.pill)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = if (topCurrentStreak > 0) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${topCurrentStreak}d",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (topCurrentStreak > 0) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                            Text(
                                text = if (effectiveScheduledToday == 0) "no tasks scheduled today" else "tasks completed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            // 2. Next Up (12-hour AM/PM)
            item(key = "next_up") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ExecutingRadii.sm))
                        .clickable(onClick = onOpenTasks)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NEXT UP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        Text("Tasks →", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    if (nextTimedTask != null && nextTimedTask.startTimeMinutes != null) {
                        val startMin = nextTimedTask.startTimeMinutes
                        val endMin = (startMin + nextTimedTask.durationMinutes).coerceAtMost(1440)
                        Text(
                            text = "${nextTimedTask.name} · ${formatTimeRange12Hour(startMin, endMin)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "No timed tasks left today. Open Tasks to schedule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    ExecutingHairlineDivider(modifier = Modifier.padding(top = 10.dp))
                }
            }

            // 3. Today's Tasks List (starred auto-sorted to top, star toggle on each row)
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
                                text = "$completedToday/$effectiveScheduledToday",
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
                                val taskStreak = todayUnifiedStats.habitStats[habit.id]?.currentStreak ?: 0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedTaskBounds("task_card_${habit.id}")
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.surfaceElevated.copy(alpha = 0.6f))
                                        .border(
                                            ExecutingBorders.hairline,
                                            if (habit.isTopThree && !done) colors.accentBorder else colors.borderSubtle,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .pressableClick { onOpenHabitDetail(habit.id) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TaskIconTile(
                                        iconKey = habit.iconKey,
                                        category = habit.category,
                                        isCompleted = done,
                                        size = 34.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (done) TextDecoration.LineThrough else null
                                            ),
                                            color = if (done) colors.textTertiary else colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.sharedTaskBounds("task_title_${habit.id}")
                                        )
                                        val sub = buildList {
                                            habit.startTimeMinutes?.let { add(formatTime12Hour(it)) }
                                            when {
                                                habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION -> {
                                                    val v = log?.recordedValue ?: 0.0
                                                    if (v > 0) add("${v.toInt()}/${habit.targetValue.toInt()} ${habit.unit}".trim())
                                                    else add("${habit.targetValue.toInt()} ${habit.unit}".trim())
                                                }
                                                habit.description.isNotBlank() -> add(habit.description)
                                                else -> add(habit.category)
                                            }
                                        }.joinToString(" · ")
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

                                    if (taskStreak > 0) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                                .background(if (done) colors.accentSoft else colors.surfaceMuted)
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "${taskStreak}d",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (done) colors.accent else colors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.buttonPress()
                                            onToggleTopThree(habit)
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (habit.isTopThree) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "Star task",
                                            tint = if (habit.isTopThree) colors.accent else colors.textTertiary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surface)
                                                .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val step = if (habit.type == HabitType.DURATION) 15.0 else 1.0
                                                    tickPulseCounter++
                                                    if (((log?.recordedValue ?: 0.0) + step) >= habit.targetValue) {
                                                        streakBannerTarget = habit.id to habit.name
                                                    }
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
                                                    haptics.buttonPress()
                                                    onOpenHabitNumericLog(habit)
                                                } else {
                                                    val willComplete = !done
                                                    haptics.habitCheck(willComplete)
                                                    if (willComplete) {
                                                        tickPulseCounter++
                                                        streakBannerTarget = habit.id to habit.name
                                                    }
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
        }
    }

    if (showProfileSheet) {
        var draftName by remember(settings.userName) { mutableStateOf(settings.userName) }
        var draftPhotoPath by remember(settings.profilePhotoPath) { mutableStateOf(settings.profilePhotoPath) }
        var sheetBitmap by remember { mutableStateOf(avatarBitmap) }

        val pickPhotoLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        runCatching {
                            val dest = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                            context.filesDir.listFiles()?.filter {
                                it.name.startsWith("profile_avatar_") && it.absolutePath != dest.absolutePath
                            }?.forEach { it.delete() }
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                dest.outputStream().use { output -> input.copyTo(output) }
                            }
                            dest.absolutePath
                        }.getOrNull()
                    }
                    if (!savedPath.isNullOrBlank()) {
                        draftPhotoPath = savedPath
                        sheetBitmap = withContext(Dispatchers.IO) {
                            runCatching { BitmapFactory.decodeFile(savedPath) }.getOrNull()
                        }
                    }
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            containerColor = colors.surfaceElevated,
            shape = RoundedCornerShape(topStart = ExecutingRadii.lg, topEnd = ExecutingRadii.lg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.Start)
                )

                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(colors.accentSoft)
                        .border(ExecutingBorders.standard, colors.accentBorder, CircleShape)
                        .clickable { pickPhotoLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = sheetBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "Choose photo",
                            tint = colors.accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { pickPhotoLauncher.launch("image/*") }) {
                        Text(
                            text = if (sheetBitmap != null) "Change photo" else "Add local photo",
                            color = colors.accent
                        )
                    }
                    if (draftPhotoPath.isNotBlank()) {
                        TextButton(onClick = {
                            draftPhotoPath = ""
                            sheetBitmap = null
                        }) {
                            Text("Remove", color = colors.textSecondary)
                        }
                    }
                }

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Your name") },
                    placeholder = { Text("Used in your Home greeting") },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        haptics.saveSuccess()
                        val clean = draftName.trim()
                        onUpdateSettings {
                            it.copy(
                                userName = clean,
                                profilePhotoPath = draftPhotoPath
                            )
                        }
                        showProfileSheet = false
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Profile")
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

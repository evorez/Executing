package com.evorez.executing.ui.screens.home

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.engine.formatTimeRange12Hour
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingProgressRing
import com.evorez.executing.ui.components.HabitRhythmPulsePill
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.TaskIconTile
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.executingWordmark
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import com.evorez.executing.ui.widgets.HomeNativeSection
import com.evorez.executing.ui.widgets.UniversalHomeFeedLazyColumn
import com.evorez.executing.ui.components.resolveSemanticCategoryColor
import com.evorez.executing.ui.theme.ExecutingBorders
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    onOpenFocus: () -> Unit = {},
    onOpenWeeklyReview: () -> Unit,
    onOpenDebrief: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogMood: (Int) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAppearanceStudio: () -> Unit = {}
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

    val scheduledToday = remember(activeHabits, today) {
        activeHabits
            .filter { HabitScheduleEngine.isScheduledOn(it, today) }
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }

    val topThreeTasks = remember(scheduledToday) {
        scheduledToday.filter { it.isTopThree }.take(3)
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

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else {
            null
        }
    }

    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    var photoErrorNote by rememberSaveable { mutableStateOf<String?>(null) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showCompletedExecution by rememberSaveable { mutableStateOf(false) }
    val profilePhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { updatedPath ->
            photoErrorNote = null
            onUpdateSettings { it.copy(profilePhotoPath = updatedPath) }
        },
        onError = { msg -> photoErrorNote = msg }
    )

    // Curated semantic hues for refined multi-color polish (non-monotonous, non-rainbow)
    val flameAmber = Color(0xFFFF9F43)
    val emeraldTint = if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669)
    val skyTint = if (colors.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val lavenderTint = if (colors.isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val indigoTint = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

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
                        .background(Color(0xFF000000)),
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(ExecutingBorders.hairline, colors.borderSubtle, CircleShape)
                        .combinedClickable(
                            onClick = {
                                haptics.segmentSwitch()
                                onUpdateSettings { it.withUnifiedDarkMode(!colors.isDark) }
                            },
                            onLongClick = {
                                haptics.segmentSwitch()
                                onOpenAppearanceStudio()
                            }
                        )
                        .semantics {
                            contentDescription = if (colors.isDark) {
                                "Switch to Light mode. Long press to open Appearance Studio"
                            } else {
                                "Switch to Dark mode. Long press to open Appearance Studio"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = null,
                        tint = if (colors.isDark) flameAmber else colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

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
                        .background(flameAmber.copy(alpha = 0.16f))
                        .border(ExecutingBorders.hairline, flameAmber.copy(alpha = 0.45f), RoundedCornerShape(ExecutingRadii.pill))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = flameAmber,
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

        val homeSections = buildList {
            if (settings.showGreetings) {
                add(
                    HomeNativeSection(id = "greeting", label = "Greeting") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                            Spacer(modifier = Modifier.width(10.dp))
                            HabitRhythmPulsePill(
                                completed = completedToday,
                                total = effectiveScheduledToday,
                                accent = colors.accent,
                                surfaceColor = colors.surfaceElevated,
                                borderColor = colors.borderSubtle,
                                textColor = colors.textPrimary
                            )
                        }
                    }
                )
            }

            add(
                HomeNativeSection(id = "week_strip", label = "Weekly Strip") {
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
                                                    isFull -> emeraldTint
                                                    isPartial -> colors.accentSoft
                                                    else -> colors.surface
                                                }
                                            )
                                            .border(
                                                width = if (isToday) ExecutingBorders.standard else ExecutingBorders.hairline,
                                                color = when {
                                                    isFull -> emeraldTint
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
                                                tint = Color.White,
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
            )

            add(
                HomeNativeSection(id = "progress_ring", label = "Daily Progress") {
                    Surface(
                        shape = RoundedCornerShape(ExecutingRadii.md),
                        color = colors.surfaceElevated,
                        border = BorderStroke(
                            ExecutingBorders.hairline,
                            Brush.horizontalGradient(
                                listOf(
                                    colors.accentBorder,
                                    lavenderTint.copy(alpha = 0.30f),
                                    colors.borderSubtle
                                )
                            )
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            colors.accent.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                                            lavenderTint.copy(alpha = if (colors.isDark) 0.06f else 0.04f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                ExecutingProgressRing(
                                    progress = completionFraction,
                                    centerLabel = todayRatePercent?.let { "$it%" } ?: "",
                                    centerSubLabel = if (todayRatePercent == null) "No Data" else null,
                                    size = 86.dp,
                                    strokeWidth = 6.dp,
                                    progressColor = if (completionFraction >= 1f) emeraldTint else colors.accent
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
                                        Row(
                                            modifier = Modifier
                                                .graphicsLayer {
                                                    scaleX = streakScale.value
                                                    scaleY = streakScale.value
                                                }
                                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                                .background(if (topCurrentStreak > 0) flameAmber.copy(alpha = 0.16f) else colors.surfaceMuted)
                                                .border(
                                                    ExecutingBorders.hairline,
                                                    if (topCurrentStreak > 0) flameAmber.copy(alpha = 0.45f) else colors.borderSubtle,
                                                    RoundedCornerShape(ExecutingRadii.pill)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocalFireDepartment,
                                                contentDescription = "Streak",
                                                tint = if (topCurrentStreak > 0) flameAmber else colors.textTertiary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${topCurrentStreak}d",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (topCurrentStreak > 0) flameAmber else colors.textSecondary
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
                }
            )

            add(
                HomeNativeSection(id = "top_3_section", label = "Top 3 Priorities") {
                    ExecutingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Brush.verticalGradient(listOf(colors.accent, lavenderTint)))
                                )
                                Text("Top 3 Priorities", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                            Text(
                                text = "All Tasks →",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                    .clickable(onClick = onOpenTasks)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        if (topThreeTasks.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                                    .background(colors.surfaceRecessed)
                                    .clickable(onClick = onOpenTasks)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Star up to 3 tasks in Tasks to lock today's focus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open →", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                topThreeTasks.forEachIndexed { idx, task ->
                                    val log = todayLogsMap[task.id]
                                    val isDone = HabitScheduleEngine.resolveDayState(task, today, log, today) == HabitDayState.COMPLETED
                                    val tStreak = todayUnifiedStats.habitStats[task.id]?.currentStreak ?: 0
                                    val catTint = resolveSemanticCategoryColor(task.iconKey, task.category, colors.isDark, colors.accent)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surfaceElevated.copy(alpha = 0.55f))
                                            .border(ExecutingBorders.hairline, colors.borderSubtle, RoundedCornerShape(12.dp))
                                            .combinedClickable(
                                                onClick = { onOpenHabitDetail(task.id) },
                                                onLongClick = {
                                                    haptics.buttonPress()
                                                    editingHabit = task
                                                }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "0${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isDone) colors.textTertiary else catTint
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        TaskIconTile(
                                            iconKey = task.iconKey,
                                            category = task.category,
                                            isCompleted = isDone,
                                            size = 30.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.name,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else null
                                                ),
                                                color = if (isDone) colors.textTertiary else colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            task.startTimeMinutes?.let {
                                                Text(
                                                    text = formatTime12Hour(it),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textTertiary
                                                )
                                            }
                                        }
                                        if (tStreak > 0) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(ExecutingRadii.pill))
                                                    .background(flameAmber.copy(alpha = 0.14f))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = flameAmber, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = "${tStreak}d",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                                    color = flameAmber
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (isDone) emeraldTint else colors.surfaceMuted)
                                                .border(ExecutingBorders.hairline, if (isDone) emeraldTint else colors.border, CircleShape)
                                                .clickable {
                                                    if (task.type == HabitType.NUMERICAL && !isDone) {
                                                        haptics.buttonPress()
                                                        onOpenHabitNumericLog(task)
                                                    } else {
                                                        val willComplete = !isDone
                                                        haptics.habitCheck(willComplete)
                                                        if (willComplete) {
                                                            tickPulseCounter++
                                                            streakBannerTarget = task.id to task.name
                                                        }
                                                        onToggleHabit(task)
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = "Complete ${task.name}",
                                                tint = if (isDone) Color.White else colors.textTertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ExecutingHairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ExecutingRadii.sm))
                                .clickable(onClick = onOpenTasks)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(skyTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = skyTint, modifier = Modifier.size(17.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("NEXT UP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                if (nextTimedTask != null && nextTimedTask.startTimeMinutes != null) {
                                    val startMin = nextTimedTask.startTimeMinutes
                                    val endMin = (startMin + nextTimedTask.durationMinutes).coerceAtMost(1440)
                                    Text(
                                        text = "${nextTimedTask.name} · ${formatTimeRange12Hour(startMin, endMin)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "Nothing scheduled next · Open Tasks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            )

            // Vertex-style Today's Execution section: unified Remaining card + collapsible Completed card
            if (scheduledToday.isNotEmpty()) {
                val remainingToday = scheduledToday.filter { t ->
                    HabitScheduleEngine.resolveDayState(t, today, todayLogsMap[t.id], today) != HabitDayState.COMPLETED
                }
                val doneListToday = scheduledToday.filter { t ->
                    HabitScheduleEngine.resolveDayState(t, today, todayLogsMap[t.id], today) == HabitDayState.COMPLETED
                }
                add(
                    HomeNativeSection(id = "todays_execution", label = "Today's Execution") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("TODAY'S EXECUTION", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                                Text(
                                    text = "${doneListToday.size}/${scheduledToday.size} done",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (remainingToday.isEmpty()) emeraldTint else colors.textSecondary
                                )
                            }

                            if (remainingToday.isNotEmpty()) {
                                ExecutingCard(customPadding = PaddingValues(0.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        remainingToday.forEachIndexed { idx, task ->
                                            val log = todayLogsMap[task.id]
                                            val tStreak = todayUnifiedStats.habitStats[task.id]?.currentStreak ?: 0
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = { onOpenHabitDetail(task.id) },
                                                        onLongClick = {
                                                            haptics.buttonPress()
                                                            editingHabit = task
                                                        }
                                                    )
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TaskIconTile(
                                                    iconKey = task.iconKey,
                                                    category = task.category,
                                                    isCompleted = false,
                                                    size = 30.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = task.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = buildList {
                                                        add(task.category)
                                                        task.startTimeMinutes?.let { add(formatTime12Hour(it)) }
                                                        if (task.type == HabitType.NUMERICAL || task.type == HabitType.DURATION) {
                                                            add("${(log?.recordedValue ?: 0.0).toInt()}/${task.targetValue.toInt()} ${task.unit}".trim())
                                                        }
                                                    }
                                                    Text(
                                                        text = meta.joinToString(" · "),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                        color = colors.textTertiary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (tStreak > 0) {
                                                    Text(
                                                        text = "${tStreak}d",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
                                                        color = flameAmber,
                                                        modifier = Modifier.padding(end = 8.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.surfaceMuted)
                                                        .border(ExecutingBorders.hairline, colors.border, CircleShape)
                                                        .clickable {
                                                            if (task.type == HabitType.NUMERICAL) {
                                                                haptics.buttonPress()
                                                                onOpenHabitNumericLog(task)
                                                            } else {
                                                                haptics.habitCheck(true)
                                                                tickPulseCounter++
                                                                streakBannerTarget = task.id to task.name
                                                                onToggleHabit(task)
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Complete ${task.name}",
                                                        tint = colors.textTertiary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            if (idx < remainingToday.lastIndex) {
                                                ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            if (doneListToday.isNotEmpty()) {
                                ExecutingCard(customPadding = PaddingValues(0.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.buttonPress()
                                                showCompletedExecution = !showCompletedExecution
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Completed (${doneListToday.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = emeraldTint
                                        )
                                        Icon(
                                            imageVector = if (showCompletedExecution) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                            contentDescription = if (showCompletedExecution) "Collapse completed" else "Expand completed",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = showCompletedExecution) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            doneListToday.forEach { task ->
                                                val doneStreak = todayUnifiedStats.habitStats[task.id]?.currentStreak ?: 0
                                                ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .combinedClickable(
                                                            onClick = { onOpenHabitDetail(task.id) },
                                                            onLongClick = {
                                                                haptics.buttonPress()
                                                                editingHabit = task
                                                            }
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    TaskIconTile(
                                                        iconKey = task.iconKey,
                                                        category = task.category,
                                                        isCompleted = true,
                                                        size = 28.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = task.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                                        color = colors.textTertiary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (doneStreak > 0) {
                                                        Row(
                                                            modifier = Modifier
                                                                .padding(end = 8.dp)
                                                                .clip(RoundedCornerShape(ExecutingRadii.pill))
                                                                .background(flameAmber.copy(alpha = 0.16f))
                                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.LocalFireDepartment,
                                                                contentDescription = null,
                                                                tint = flameAmber,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Text(
                                                                text = "${doneStreak}d",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFeatureSettings = "tnum",
                                                                    fontWeight = FontWeight.SemiBold
                                                                ),
                                                                color = flameAmber
                                                            )
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(emeraldTint)
                                                            .clickable {
                                                                haptics.habitCheck(false)
                                                                onToggleHabit(task)
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = "Undo ${task.name}",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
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
                )
            }

            add(
                HomeNativeSection(id = "quick_workspace_hub", label = "Workspace Hub") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "WORKSPACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeHubTile(
                                title = "Focus Timer",
                                subtitle = "Deep work & Pomodoro",
                                icon = Icons.Outlined.Timer,
                                tint = indigoTint,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenFocus()
                                }
                            )
                            HomeHubTile(
                                title = "Daily Debrief",
                                subtitle = "Evening check-in",
                                icon = Icons.Outlined.EditNote,
                                tint = flameAmber,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenDebrief()
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeHubTile(
                                title = "Weekly Review",
                                subtitle = "Wins & adjustments",
                                icon = Icons.Outlined.Assessment,
                                tint = emeraldTint,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenWeeklyReview()
                                }
                            )
                            HomeHubTile(
                                title = "Goals",
                                subtitle = "${goals.size} active goals",
                                icon = Icons.Outlined.Flag,
                                tint = lavenderTint,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.buttonPress()
                                    onOpenGoals()
                                }
                            )
                        }
                    }
                }
            )
        }

        UniversalHomeFeedLazyColumn(
            nativeSections = homeSections,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomClearance
            ),
            verticalSpacing = 12.dp,
            sectionTitle = "Custom Ui/Widgets"
        )
    }

    if (showProfileSheet) {
        var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }
        var draftPhotoPath by rememberSaveable(settings.profilePhotoPath) { mutableStateOf(settings.profilePhotoPath) }
        var sheetBitmap by remember { mutableStateOf(avatarBitmap) }

        LaunchedEffect(settings.profilePhotoPath) {
            draftPhotoPath = settings.profilePhotoPath
        }

        LaunchedEffect(draftPhotoPath) {
            sheetBitmap = if (draftPhotoPath.isNotBlank()) {
                withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(draftPhotoPath) }
            } else null
        }

        val launchSafePhotoPicker = {
            if (sheetBitmap != null) {
                profilePhotoController.openActionMenu()
            } else {
                profilePhotoController.launchPicker()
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
                        .clickable { launchSafePhotoPicker() },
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
                    TextButton(onClick = { launchSafePhotoPicker() }) {
                        Text(
                            text = if (sheetBitmap != null) "Photo options" else "Choose from Gallery",
                            color = colors.accent
                        )
                    }
                    if (sheetBitmap == null) {
                        TextButton(onClick = { profilePhotoController.launchFilePicker() }) {
                            Text("Browse files", color = colors.textSecondary)
                        }
                    } else if (draftPhotoPath.isNotBlank()) {
                        TextButton(onClick = {
                            draftPhotoPath = ""
                            sheetBitmap = null
                        }) {
                            Text("Remove", color = colors.textSecondary)
                        }
                    }
                }

                photoErrorNote?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning
                    )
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

    editingHabit?.let { target ->
        TaskEditorSheet(
            initial = target,
            goals = goals,
            defaultDateIso = todayIso,
            defaultScheduleType = ScheduleType.DAILY,
            defaultStartMinutes = target.startTimeMinutes,
            defaultTopThree = target.isTopThree,
            onDismiss = { editingHabit = null },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                haptics.saveSuccess()
                onSaveHabit(saved)
                editingHabit = null
            }
        )
    }
}

@Composable
private fun HomeHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = ExecutingTheme.colors
    ExecutingCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val Double.sp get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

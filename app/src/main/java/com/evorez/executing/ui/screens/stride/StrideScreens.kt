package com.evorez.executing.ui.screens.stride

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.AnalyticsCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.HabitStatsSummary
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.formatFriendlyDate
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrideEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    var currentTab by rememberSaveable { mutableStateOf(StrideTab.HOME) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var creatorDefaultDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var creatorDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var futureActionDate by remember { mutableStateOf<LocalDate?>(null) }

    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }

    var streakPulseCounter by remember { mutableIntStateOf(0) }
    var streakBannerTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    LaunchedEffect(streakBannerTarget, streakPulseCounter) {
        if (streakBannerTarget != null) {
            delay(2500L)
            streakBannerTarget = null
        }
    }

    var unifiedTodayStats by remember {
        mutableStateOf(ExecutionStatsCalculator.computeStats(activeHabits, allLogs, today, today, today = today))
    }
    LaunchedEffect(activeHabits, allLogs, today) {
        unifiedTodayStats = withContext(Dispatchers.Default) {
            ExecutionStatsCalculator.computeStats(activeHabits, allLogs, today, today, today = today)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StridePalette.CanvasBg)
    ) {
        StrideSunriseBackdrop(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            StrideTopBrandBar(
                hasNotificationAlert = !settings.notificationsEnabled,
                onNotificationsClick = {
                    haptics.buttonPress()
                    onOpenNotifications()
                },
                onSettingsClick = {
                    haptics.buttonPress()
                    onOpenSettings()
                }
            )

            AnimatedVisibility(
                visible = streakBannerTarget != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                streakBannerTarget?.let { (hId, hName) ->
                    val s = (unifiedTodayStats.habitStats[hId]?.currentStreak ?: 0).coerceAtLeast(1)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(99.dp),
                        color = StridePalette.FlameSoft,
                        border = BorderStroke(1.dp, StridePalette.FlameOrange.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = StridePalette.FlameOrange, modifier = Modifier.size(18.dp))
                            Text(
                                text = "$s-day streak · $hName",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = StridePalette.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    StrideTab.HOME -> StrideHomeTab(
                        settings = settings,
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        habitStats = unifiedTodayStats.habitStats,
                        selectedDate = selectedDate,
                        today = today,
                        onSelectDate = { d ->
                            selectedDate = d
                            if (d.isAfter(today)) {
                                futureActionDate = d
                            }
                        },
                        onToggleHabitOnDate = { habit, iso, willComplete ->
                            if (willComplete) {
                                streakPulseCounter++
                                streakBannerTarget = habit.id to habit.name
                            }
                            onToggleHabitOnDate(habit, iso)
                        },
                        onOpenNumericLog = onOpenNumericLog,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onOpenCreator = {
                            editingHabit = null
                            creatorDefaultDate = selectedDate.toString()
                            creatorDefaultSchedule = if (selectedDate.isAfter(today)) ScheduleType.ONCE else ScheduleType.DAILY
                            showCreatorSheet = true
                        }
                    )

                    StrideTab.CALENDAR -> StrideCalendarTab(
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        habitStats = unifiedTodayStats.habitStats,
                        today = today,
                        onFutureDateTap = { d ->
                            selectedDate = d
                            futureActionDate = d
                        },
                        onOpenHabitDetail = onOpenHabitDetail
                    )

                    StrideTab.STATS -> StrideStatsTab(
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        habitStats = unifiedTodayStats.habitStats,
                        today = today,
                        onOpenHabitDetail = onOpenHabitDetail
                    )

                    StrideTab.PROFILE -> StrideProfileTab(
                        settings = settings,
                        activeHabitsCount = activeHabits.size,
                        goalsCount = goals.size,
                        onOpenJournal = onOpenJournal,
                        onOpenTemplates = onOpenTemplates,
                        onOpenGoals = onOpenGoals,
                        onOpenAppearanceStudio = onOpenAppearanceStudio,
                        onOpenNotifications = onOpenNotifications,
                        onOpenBackup = onOpenBackup,
                        onOpenSettings = onOpenSettings,
                        onUpdateSettings = onUpdateSettings
                    )
                }
            }
        }

        if (currentTab == StrideTab.HOME) {
            FloatingActionButton(
                onClick = {
                    haptics.buttonPress()
                    editingHabit = null
                    creatorDefaultDate = selectedDate.toString()
                    creatorDefaultSchedule = if (selectedDate.isAfter(today)) ScheduleType.ONCE else ScheduleType.DAILY
                    showCreatorSheet = true
                },
                shape = CircleShape,
                containerColor = StridePalette.PurplePrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 92.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Habit")
            }
        }

        StrideBottomNavBar(
            selectedTab = currentTab,
            onSelectTab = {
                haptics.segmentSwitch()
                currentTab = it
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    futureActionDate?.let { fDate ->
        ModalBottomSheet(
            onDismissRequest = { futureActionDate = null },
            containerColor = StridePalette.CardWhite,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formatFriendlyDateWithDay(fDate, today),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Text(
                    text = "Schedule a habit or task for ${formatFriendlyDate(fDate, today)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StridePalette.InkSecondary
                )
                StrideCard(
                    onClick = {
                        futureActionDate = null
                        editingHabit = null
                        creatorDefaultDate = fDate.toString()
                        creatorDefaultSchedule = ScheduleType.ONCE
                        showCreatorSheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(StridePalette.PurpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = StridePalette.PurplePrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add Task for ${formatFriendlyDate(fDate, today)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = StridePalette.InkPrimary)
                            Text("Includes time, frequency & reminder options", style = MaterialTheme.typography.bodySmall, color = StridePalette.InkSecondary)
                        }
                        Text("→", color = StridePalette.PurplePrimary, style = MaterialTheme.typography.titleMedium)
                    }
                }
                StrideCard(
                    onClick = {
                        futureActionDate = null
                        onOpenJournal()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFFF1EAFE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.EditNote, contentDescription = null, tint = Color(0xFF7C3AED))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Open Journal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = StridePalette.InkPrimary)
                            Text("Capture notes or plans for this day", style = MaterialTheme.typography.bodySmall, color = StridePalette.InkSecondary)
                        }
                        Text("→", color = StridePalette.PurplePrimary, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showCreatorSheet) {
        StrideTaskCreatorSheet(
            initial = editingHabit,
            defaultDateIso = creatorDefaultDate,
            defaultScheduleType = creatorDefaultSchedule,
            onDismiss = {
                showCreatorSheet = false
                editingHabit = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveHabit(saved)
                showCreatorSheet = false
                editingHabit = null
            }
        )
    }
}

@Composable
private fun StrideHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    habitStats: Map<Long, HabitStatsSummary>,
    selectedDate: LocalDate,
    today: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String, Boolean) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenCreator: () -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    val selectedIso = selectedDate.toString()
    val isFuture = selectedDate.isAfter(today)

    val greetingBase = remember {
        val h = LocalTime.now().hour
        when {
            h < 12 -> "Good morning"
            h < 17 -> "Good afternoon"
            h < 21 -> "Good evening"
            else -> "Good night"
        }
    }
    val greetingText = remember(greetingBase, settings.userName) {
        val clean = settings.userName.trim()
        if (clean.isNotEmpty()) "$greetingBase, $clean" else "$greetingBase,"
    }

    val logsMap = remember(allLogs, selectedIso) {
        allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
    }
    val dayHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
            .sortedWith(compareByDescending<HabitEntity> { it.isTopThree }.thenBy { it.sortOrder }.thenBy { it.id })
    }
    val summary = remember(activeHabits, allLogs, selectedDate, today) {
        AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, selectedDate, selectedDate, today)
    }
    val completedCount = summary.completedCount
    val scheduledCount = summary.scheduledCount
    val percent = summary.ratePercent ?: 0
    val topStreak = remember(habitStats) { habitStats.values.maxOfOrNull { it.currentStreak } ?: 0 }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stride_greeting") {
            Column {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Keep going. Small actions today build a better you. ✨",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StridePalette.InkSecondary
                )
            }
        }

        // Deep purple gradient Hero Progress Card (1120.png)
        item(key = "stride_hero_card") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(StridePalette.HeroTop, StridePalette.HeroBottom)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    StrideHeroRing(
                        progress = if (scheduledCount == 0) 0f else completedCount.toFloat() / scheduledCount.toFloat(),
                        centerLabel = if (scheduledCount == 0) "—" else "$percent%",
                        subLabel = "$completedCount of $scheduledCount",
                        size = 96.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (selectedDate == today) "Today's Progress" else formatFriendlyDate(selectedDate, today),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = if (scheduledCount == 0) "No habits scheduled"
                            else "$completedCount of $scheduledCount habits completed",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text("🔥", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "$topStreak-day streak",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFFFD8A8)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Date switcher strip
        item(key = "stride_date_nav") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StridePalette.CardWhite)
                        .border(1.dp, StridePalette.CardBorder, CircleShape)
                        .clickable {
                            haptics.calendarSelect()
                            onSelectDate(selectedDate.minusDays(1))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day", tint = StridePalette.InkPrimary)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onSelectDate(today) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = StridePalette.InkSecondary, modifier = Modifier.size(17.dp))
                    Text(
                        text = selectedDate.format(dateFmt),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = StridePalette.InkPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(StridePalette.CardWhite)
                        .border(1.dp, StridePalette.CardBorder, CircleShape)
                        .clickable {
                            haptics.calendarSelect()
                            onSelectDate(selectedDate.plusDays(1))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day", tint = StridePalette.InkPrimary)
                }
            }
        }

        item(key = "stride_habits_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedDate == today) "Today's Habits" else "Habits · ${formatFriendlyDate(selectedDate, today)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = StridePalette.PurpleSoft
                ) {
                    Text(
                        text = "$completedCount of $scheduledCount done",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = StridePalette.PurplePrimary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (dayHabits.isEmpty()) {
            item(key = "stride_empty_habits") {
                StrideCard(onClick = onOpenCreator) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No habits scheduled for this day",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StridePalette.InkPrimary
                        )
                        Text(
                            text = "Tap + to create a daily habit or one-time task.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StridePalette.InkSecondary
                        )
                    }
                }
            }
        } else {
            items(dayHabits, key = { "stride_habit_${it.id}" }) { habit ->
                val log = logsMap[habit.id]
                val state = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                val done = state == HabitDayState.COMPLETED
                val hStreak = habitStats[habit.id]?.currentStreak ?: 0
                val curVal = log?.recordedValue ?: 0.0
                val progressFrac = when {
                    done -> 1f
                    habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION ->
                        (curVal / habit.targetValue.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    else -> 0f
                }
                val rightLabel = when {
                    habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION ->
                        "${curVal.toInt()} / ${habit.targetValue.toInt()} ${habit.unit}".trim()
                    habit.startTimeMinutes != null -> formatTime12Hour(habit.startTimeMinutes)
                    done -> "Completed"
                    else -> "Pending"
                }

                StrideCard(onClick = { onOpenHabitDetail(habit.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StrideCategoryTile(iconKey = habit.iconKey, category = habit.category, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = StridePalette.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "🔥 $hStreak-day streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = StridePalette.InkSecondary
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.width(90.dp)
                        ) {
                            Text(
                                text = rightLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = StridePalette.InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progressFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = StridePalette.PurplePrimary,
                                trackColor = StridePalette.PurpleSoft
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (done) StridePalette.PurplePrimary else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (done) StridePalette.PurplePrimary else Color(0xFFD0C9E2),
                                    shape = CircleShape
                                )
                                .alpha(if (isFuture) 0.45f else 1f)
                                .clickable(enabled = !isFuture) {
                                    if (habit.type == HabitType.NUMERICAL && !done) {
                                        haptics.buttonPress()
                                        onOpenNumericLog(habit)
                                    } else {
                                        val willComplete = !done
                                        haptics.habitCheck(willComplete)
                                        onToggleHabitOnDate(habit, selectedIso, willComplete)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StrideCalendarTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    habitStats: Map<Long, HabitStatsSummary>,
    today: LocalDate,
    onFutureDateTap: (LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var showAllTimeBest by remember { mutableStateOf(false) }

    val monthStart = currentMonth.atDay(1)
    val monthEnd = currentMonth.atEndOfMonth()
    val leadingBlanks = (monthStart.dayOfWeek.value % 7) // SUN = 0 .. SAT = 6

    var monthCells by remember { mutableStateOf<Map<LocalDate, Boolean>>(emptyMap()) }
    var monthCompletedDays by remember { mutableIntStateOf(0) }
    var monthActiveDays by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeHabits, allLogs, currentMonth, today) {
        withContext(Dispatchers.Default) {
            val map = mutableMapOf<LocalDate, Boolean>()
            var compDays = 0
            var activeDays = 0
            var d = monthStart
            while (!d.isAfter(monthEnd)) {
                if (!d.isAfter(today)) {
                    val sum = AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, d, d, today)
                    if (sum.scheduledCount > 0) {
                        activeDays++
                        val completedDay = sum.completedCount == sum.scheduledCount || (sum.ratePercent ?: 0) >= 75
                        map[d] = completedDay
                        if (completedDay) compDays++
                    }
                }
                d = d.plusDays(1)
            }
            monthCells = map
            monthCompletedDays = compDays
            monthActiveDays = activeDays
        }
    }

    val topStreak = remember(habitStats) { habitStats.values.maxOfOrNull { it.currentStreak } ?: 0 }
    val consistencyPct = if (monthActiveDays == 0) 0 else ((monthCompletedDays * 100f) / monthActiveDays).roundToInt()

    val sortedStreaks = remember(activeHabits, habitStats, showAllTimeBest) {
        activeHabits.sortedByDescending { h ->
            val st = habitStats[h.id]
            if (showAllTimeBest) st?.longestStreak ?: 0 else st?.currentStreak ?: 0
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stride_cal_header") {
            Column {
                Text(
                    text = "Calendar & Streaks",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Track your consistency, build momentum, and keep your streaks alive. ✨",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StridePalette.InkSecondary
                )
            }
        }

        // Calendar Card with Purple Header (1119.png)
        item(key = "stride_cal_card") {
            StrideCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF8368CF), StridePalette.HeroTop))
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .clickable { currentMonth = currentMonth.minusMonths(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Prev month", tint = Color.White)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .clickable { currentMonth = currentMonth.plusMonths(1) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = Color.White)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { dow ->
                                    Text(
                                        text = dow,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White.copy(alpha = 0.84f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Month grid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val totalDays = monthEnd.dayOfMonth
                        val totalSlots = ((leadingBlanks + totalDays + 6) / 7) * 7
                        for (rowStart in 0 until totalSlots step 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val dayNum = rowStart + col - leadingBlanks + 1
                                    if (dayNum < 1 || dayNum > totalDays) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val d = currentMonth.atDay(dayNum)
                                        val isFuture = d.isAfter(today)
                                        val isToday = d == today
                                        val completed = monthCells[d] == true

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        completed -> StridePalette.PurpleMid
                                                        else -> StridePalette.CardSoftLavender.copy(alpha = 0.7f)
                                                    }
                                                )
                                                .then(
                                                    if (isToday && !completed) {
                                                        Modifier.border(1.8.dp, StridePalette.PurplePrimary, RoundedCornerShape(10.dp))
                                                    } else Modifier
                                                )
                                                .clickable {
                                                    haptics.calendarSelect()
                                                    if (isFuture) onFutureDateTap(d)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (completed) "$dayNum ✓" else "$dayNum",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum",
                                                    fontWeight = if (completed || isToday) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    completed -> Color.White
                                                    isToday -> StridePalette.PurplePrimary
                                                    isFuture -> StridePalette.InkMuted
                                                    else -> StridePalette.InkPrimary
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Summary footer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = StridePalette.PurpleSoft
                            ) {
                                Text(
                                    text = "🔥 $topStreak-day streak",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = StridePalette.PurplePrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "$monthCompletedDays of $monthActiveDays days",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = StridePalette.InkPrimary
                                )
                                Text(
                                    text = "$consistencyPct% consistency",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StridePalette.InkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(7) { idx ->
                                    val filled = idx < ((consistencyPct / 15).coerceIn(0, 7))
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (filled) StridePalette.PurplePrimary else StridePalette.PurpleSoft)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Current Streaks + All-Time Bests toggle
        item(key = "stride_streaks_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showAllTimeBest) "All-Time Best Streaks" else "Current Streaks",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = StridePalette.CardWhite,
                    border = BorderStroke(1.dp, StridePalette.CardBorder),
                    modifier = Modifier.clickable {
                        haptics.segmentSwitch()
                        showAllTimeBest = !showAllTimeBest
                    }
                ) {
                    Text(
                        text = if (showAllTimeBest) "🔥 Current >" else "🔥 All-Time Bests >",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = StridePalette.InkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        items(sortedStreaks, key = { "stride_streak_${it.id}" }) { habit ->
            val st = habitStats[habit.id]
            val days = if (showAllTimeBest) st?.longestStreak ?: 0 else st?.currentStreak ?: 0
            val activeSegments = days.coerceIn(0, 10)

            StrideCard(onClick = { onOpenHabitDetail(habit.id) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StrideCategoryTile(iconKey = habit.iconKey, category = habit.category, size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = StridePalette.InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "🔥 $days-day streak",
                            style = MaterialTheme.typography.labelSmall,
                            color = StridePalette.InkSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 0 until 10) {
                            val lit = i >= (10 - activeSegments)
                            Box(
                                modifier = Modifier
                                    .width(7.dp)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (lit) StridePalette.PurpleMid else StridePalette.PurpleSoft)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    StrideLaurelCrestBadge(days = days)
                }
            }
        }
    }
}

@Composable
private fun StrideStatsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    habitStats: Map<Long, HabitStatsSummary>,
    today: LocalDate,
    onOpenHabitDetail: (Long) -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    var isMonthly by remember { mutableStateOf(false) }
    var periodOffset by remember { mutableIntStateOf(0) }

    val (start, end, label) = remember(isMonthly, periodOffset, today) {
        if (!isMonthly) {
            val mon = today.plusWeeks(periodOffset.toLong()).with(DayOfWeek.MONDAY)
            val sun = mon.plusDays(6)
            val f1 = DateTimeFormatter.ofPattern("MMM d")
            val f2 = DateTimeFormatter.ofPattern("MMM d, yyyy")
            Triple(mon, sun, "${mon.format(f1)} – ${sun.format(f2)}")
        } else {
            val m = YearMonth.from(today).plusMonths(periodOffset.toLong())
            Triple(m.atDay(1), m.atEndOfMonth(), m.format(DateTimeFormatter.ofPattern("MMMM yyyy")))
        }
    }

    var periodPct by remember { mutableIntStateOf(0) }
    var prevPct by remember { mutableIntStateOf(0) }
    var dailyRates by remember { mutableStateOf<List<Pair<String, Float>>>(emptyList()) }
    var bestTimeLabel by remember { mutableStateOf("Mornings (7 AM – 11 AM)") }
    var bestTimeRate by remember { mutableIntStateOf(0) }
    var totalCompletedCount by remember { mutableIntStateOf(0) }
    var sufficientData by remember { mutableStateOf(false) }

    LaunchedEffect(activeHabits, allLogs, start, end, isMonthly, today) {
        withContext(Dispatchers.Default) {
            val curSum = AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, start, end, today)
            val prevRange = if (!isMonthly) start.minusWeeks(1) to end.minusWeeks(1)
            else start.minusMonths(1).withDayOfMonth(1) to YearMonth.from(start.minusMonths(1)).atEndOfMonth()
            val prevSum = AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, prevRange.first, prevRange.second, today)

            val pts = mutableListOf<Pair<String, Float>>()
            if (!isMonthly) {
                var d = start
                val dowFmt = DateTimeFormatter.ofPattern("EEE")
                while (!d.isAfter(end)) {
                    val s = if (d.isAfter(today)) 0f
                    else (AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, d, d, today).ratePercent ?: 0).toFloat()
                    pts.add(d.format(dowFmt) to s)
                    d = d.plusDays(1)
                }
            } else {
                for (w in 0 until 4) {
                    val wStart = start.plusDays((w * 7).toLong())
                    val wEnd = minOf(end, wStart.plusDays(6))
                    val s = (AnalyticsCalculator.completionSummaryForRange(activeHabits, allLogs, wStart, wEnd, today).ratePercent ?: 0).toFloat()
                    pts.add("W${w + 1}" to s)
                }
            }

            // Compute best time of day from scheduled tasks & completions
            val buckets = mutableMapOf("Morning" to (0 to 0), "Afternoon" to (0 to 0), "Evening" to (0 to 0))
            val completedSet = allLogs.filter { it.state == HabitDayState.COMPLETED }.groupBy { it.habitId }
            activeHabits.forEach { h ->
                val min = h.startTimeMinutes ?: return@forEach
                val key = when {
                    min < 12 * 60 -> "Morning"
                    min < 17 * 60 -> "Afternoon"
                    else -> "Evening"
                }
                val comp = completedSet[h.id]?.size ?: 0
                val prev = buckets[key] ?: (0 to 0)
                buckets[key] = (prev.first + comp) to (prev.second + comp + 1)
            }
            val bestEntry = buckets.maxByOrNull { (_, pair) -> if (pair.second == 0) 0 else (pair.first * 100) / pair.second }
            val (bLabel, bRate) = when (bestEntry?.key) {
                "Afternoon" -> "Afternoons (12 PM – 5 PM)" to ((bestEntry.value.first * 100) / bestEntry.value.second.coerceAtLeast(1))
                "Evening" -> "Evenings (5 PM – 10 PM)" to ((bestEntry.value.first * 100) / bestEntry.value.second.coerceAtLeast(1))
                else -> "Mornings (7 AM – 11 AM)" to (bestEntry?.let { (it.value.first * 100) / it.value.second.coerceAtLeast(1) } ?: 0)
            }

            val totalLogsCompleted = allLogs.count { it.state == HabitDayState.COMPLETED }
            val distinctLogDays = allLogs.map { it.dateIso }.distinct().size
            val earliest = activeHabits.mapNotNull { runCatching { LocalDate.parse(it.startDateIso) }.getOrNull() }.minOrNull()
            val appSpan = earliest?.let { java.time.temporal.ChronoUnit.DAYS.between(it, today).toInt() + 1 } ?: 0

            periodPct = curSum.ratePercent ?: 0
            prevPct = prevSum.ratePercent ?: 0
            dailyRates = pts
            bestTimeLabel = bLabel
            bestTimeRate = bRate
            totalCompletedCount = totalLogsCompleted
            sufficientData = distinctLogDays >= 4 || appSpan >= 4
        }
    }

    val bestStreak = remember(habitStats) { habitStats.values.maxOfOrNull { it.longestStreak } ?: 0 }
    val mostConsistent = remember(activeHabits, habitStats) {
        activeHabits.maxByOrNull { habitStats[it.id]?.completionRatePercent ?: 0 }
    }
    val deltaPct = periodPct - prevPct

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stride_stats_header") {
            Column {
                Text(
                    text = "Stats & Insights",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Your habit journey at a glance. See your progress, patterns, and wins. ✨",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StridePalette.InkSecondary
                )
            }
        }

        // [Weekly | Monthly] toggle
        item(key = "stride_period_toggle") {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = StridePalette.CardWhite,
                border = BorderStroke(1.dp, StridePalette.CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    listOf(false to "Weekly", true to "Monthly").forEach { (monthlyFlag, lbl) ->
                        val sel = isMonthly == monthlyFlag
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (sel) StridePalette.PurpleSoft else Color.Transparent)
                                .clickable {
                                    haptics.segmentSwitch()
                                    isMonthly = monthlyFlag
                                    periodOffset = 0
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) StridePalette.PurplePrimary else StridePalette.InkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Period stepper
        item(key = "stride_period_stepper") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(StridePalette.CardWhite)
                        .border(1.dp, StridePalette.CardBorder, CircleShape)
                        .clickable { periodOffset-- },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = StridePalette.InkPrimary)
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = StridePalette.InkPrimary
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(StridePalette.CardWhite)
                        .border(1.dp, StridePalette.CardBorder, CircleShape)
                        .clickable { if (periodOffset < 0) periodOffset++ },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", tint = StridePalette.InkPrimary)
                }
            }
        }

        // 3 Purple KPI cards (1117.png)
        item(key = "stride_kpi_trio") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(StridePalette.HeroTop, StridePalette.HeroBottom)))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    StrideHeroRing(
                        progress = periodPct / 100f,
                        centerLabel = if (sufficientData) "$periodPct%" else "—",
                        subLabel = if (isMonthly) "Monthly" else "Weekly",
                        size = 86.dp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(StridePalette.HeroTop, StridePalette.HeroBottom)))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                        Text("🔥", fontSize = 20.sp)
                        Column {
                            Text("Best streak", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = "$bestStreak days",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(StridePalette.HeroTop, StridePalette.HeroBottom)))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                        Column {
                            Text("Total completed", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                            Text(
                                text = "$totalCompletedCount",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Smooth Area Line Trend Card
        item(key = "stride_trend_chart") {
            StrideCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Habit Completion Trend", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StridePalette.InkPrimary)
                            Text(
                                text = if (!sufficientData) "Not enough data yet (needs 4+ active days)"
                                else if (isMonthly) "Weekly completion rate this month"
                                else "Daily completion rate this week",
                                style = MaterialTheme.typography.labelSmall,
                                color = StridePalette.InkSecondary
                            )
                        }
                        if (sufficientData) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (deltaPct >= 0) StridePalette.SuccessSoft else StridePalette.FlameSoft
                            ) {
                                Text(
                                    text = "${if (deltaPct >= 0) "+" else ""}$deltaPct% vs prev",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (deltaPct >= 0) StridePalette.SuccessGreen else StridePalette.FlameOrange,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (sufficientData && dailyRates.size >= 2) {
                        val peakIdx = dailyRates.indices.maxByOrNull { dailyRates[it].second } ?: 0
                        val peakVal = dailyRates[peakIdx].second.roundToInt()

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 22.dp, start = 8.dp, end = 8.dp)) {
                                val w = size.width
                                val h = size.height
                                val n = dailyRates.size
                                val stepX = if (n > 1) w / (n - 1) else w
                                val points = dailyRates.mapIndexed { idx, (_, v) ->
                                    Offset(idx * stepX, h - (v.coerceIn(0f, 100f) / 100f) * h)
                                }

                                val linePath = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until points.lastIndex) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val midX = (p0.x + p1.x) / 2f
                                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                    }
                                }
                                val fillPath = Path().apply {
                                    addPath(linePath)
                                    lineTo(points.last().x, h)
                                    lineTo(points.first().x, h)
                                    close()
                                }
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        listOf(StridePalette.PurplePrimary.copy(alpha = 0.34f), Color.Transparent)
                                    )
                                )
                                drawPath(
                                    path = linePath,
                                    color = StridePalette.PurplePrimary,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                                points.forEachIndexed { idx, pt ->
                                    drawCircle(color = StridePalette.PurplePrimary, radius = if (idx == peakIdx) 6.dp.toPx() else 4.dp.toPx(), center = pt)
                                    drawCircle(color = Color.White, radius = if (idx == peakIdx) 3.dp.toPx() else 2.dp.toPx(), center = pt)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = StridePalette.PurplePrimary,
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Text(
                                    text = "Peak $peakVal%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                dailyRates.forEach { (lbl, _) ->
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = StridePalette.InkSecondary)
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StridePalette.CardSoftLavender)
                                .padding(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Not enough data yet — complete tasks across 4+ days to unlock your trend curve.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StridePalette.InkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Your Insights section (1117.png)
        item(key = "stride_insights_title") {
            Text(
                text = "Your Insights",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = StridePalette.InkPrimary
            )
        }

        item(key = "stride_insight_consistent") {
            val top = mostConsistent
            val topStat = top?.let { habitStats[it.id] }
            StrideCard(onClick = { if (top != null) onOpenHabitDetail(top.id) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (top != null) {
                        StrideCategoryTile(iconKey = top.iconKey, category = top.category, size = 44.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Most consistent habit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StridePalette.InkPrimary)
                        Text(
                            text = if (!sufficientData || top == null || topStat == null) {
                                "Not enough data yet — keep logging daily."
                            } else {
                                "${top.name} — ${topStat.completionRatePercent}% completion rate."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StridePalette.InkSecondary
                        )
                        if (sufficientData && topStat != null) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color(0xFFFFF5DC)
                            ) {
                                Text(
                                    text = "🔥 ${topStat.currentStreak}-day current streak",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFB45309),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "stride_insight_best_time") {
            StrideCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFFFFF5DC)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Best time of day", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StridePalette.InkPrimary)
                        Text(
                            text = if (!sufficientData) "Needs 4+ active days to analyze peak window."
                            else "$bestTimeLabel — $bestTimeRate% completion rate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StridePalette.InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StrideProfileTab(
    settings: AppSettings,
    activeHabitsCount: Int,
    goalsCount: Int,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val scope = rememberCoroutineScope()

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }

    var draftName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoError = null
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    AvatarImageHelper.saveDownsampledAvatar(context, uri)
                }
                if (!savedPath.isNullOrBlank()) {
                    onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
                } else {
                    photoError = "Could not load that image. Please try another."
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "stride_profile_header") {
            StrideCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(StridePalette.PurpleSoft)
                            .border(2.dp, StridePalette.PurplePrimary.copy(alpha = 0.45f), CircleShape)
                            .clickable {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                runCatching {
                                    pickPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }.onFailure {
                                    photoError = "Unable to open photo picker."
                                }
                            },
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
                        } else {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = "Upload photo", tint = StridePalette.PurplePrimary, modifier = Modifier.size(28.dp))
                        }
                    }

                    photoError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFDC2626))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            label = { Text("Your Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StridePalette.PurplePrimary,
                                unfocusedBorderColor = StridePalette.CardBorder,
                                focusedTextColor = StridePalette.InkPrimary,
                                unfocusedTextColor = StridePalette.InkPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                haptics.saveSuccess()
                                onUpdateSettings { it.copy(userName = draftName.trim()) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StridePalette.PurplePrimary, contentColor = Color.White)
                        ) {
                            Text("Save")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$activeHabitsCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = StridePalette.InkPrimary)
                            Text("Active Habits", style = MaterialTheme.typography.labelSmall, color = StridePalette.InkSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$goalsCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = StridePalette.InkPrimary)
                            Text("Goals", style = MaterialTheme.typography.labelSmall, color = StridePalette.InkSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Stride", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = StridePalette.PurplePrimary)
                            Text("Special Edition", style = MaterialTheme.typography.labelSmall, color = StridePalette.InkSecondary)
                        }
                    }
                }
            }
        }

        item(key = "stride_profile_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StrideProfileRow("Journal", "Private local notebook & reflections", Icons.Outlined.EditNote, Color(0xFF7C3AED), onOpenJournal)
                StrideProfileRow("Templates", "Apply or manage day blueprints", Icons.Outlined.Style, Color(0xFF0EA5E9), onOpenTemplates)
                StrideProfileRow("Goals & Milestones", "Manage long-term objectives", Icons.Outlined.Flag, Color(0xFF10B981), onOpenGoals)
                StrideProfileRow("Appearance & Special Editions", "Switch editions, colors & surfaces", Icons.Outlined.Palette, StridePalette.PurplePrimary, onOpenAppearanceStudio)
                StrideProfileRow("Notifications", "Simple reminder permissions & quiet hours", Icons.Outlined.Notifications, Color(0xFFD97706), onOpenNotifications)
                StrideProfileRow("Backup & Restore", "Local JSON & CSV export", Icons.Outlined.Backup, Color(0xFF4F46E5), onOpenBackup)
                StrideProfileRow("All Settings", "Security, Focus defaults & About", Icons.Outlined.Settings, StridePalette.InkSecondary, onOpenSettings)
                StrideProfileRow(
                    title = "Switch Back to EXECUTING Classic",
                    subtitle = "Use default 3-tab EXECUTING dark/light UI",
                    icon = Icons.Outlined.Palette,
                    tint = Color(0xFFEF4444),
                    onClick = {
                        haptics.segmentSwitch()
                        onUpdateSettings { it.copy(appEdition = AppEdition.CLASSIC) }
                    }
                )
            }
        }
    }
}

@Composable
private fun StrideProfileRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    StrideCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = StridePalette.InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StridePalette.InkSecondary)
            }
            Text("→", color = StridePalette.PurplePrimary, style = MaterialTheme.typography.titleMedium)
        }
    }
}

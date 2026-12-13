package com.evorez.executing.ui.screens.aurora

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.theme.ExecutingTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AuroraEditionRoot(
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
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark) {
        auroraColorsFor(resolved.isDark)
    }

    var selectedTab by rememberSaveable { mutableStateOf(AuroraTab.HOME) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var creatorDefaultDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var creatorDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showNotificationPrompt by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onEnsureRemindersEnabled()
        } else {
            onUpdateSettings { it.copy(notificationsEnabled = false) }
        }
    }

    val notificationsGranted = remember(settings.notificationsEnabled) {
        NotificationChannels.hasPostNotificationsPermission(context)
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsByDate = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val today = remember { LocalDate.now() }
    val statsByHabit = remember(activeHabits, logsByHabit, today) {
        activeHabits.associate { h ->
            h.id to StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today)
        }
    }

    CompositionLocalProvider(LocalAuroraColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = true,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.42f else 0.50f),
            resetKey = selectedTab,
            floatingActionContent = if (selectedTab == AuroraTab.HOME || selectedTab == AuroraTab.CALENDAR) {
                {
                    FloatingActionButton(
                        onClick = {
                            haptics.buttonPress()
                            editingHabit = null
                            creatorDefaultDateIso = LocalDate.now().toString()
                            creatorDefaultSchedule = ScheduleType.DAILY
                            showCreatorSheet = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = palette.purplePrimary,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = if (resolved.shadowsEnabled) 6.dp else 0.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New Habit or Task",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            } else null,
            navBarContent = { onInteractionChanged ->
                AuroraBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        haptics.tabSelect()
                        selectedTab = tab
                    },
                    hostedInExternalPill = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.canvasBg)
            ) {
                AuroraSunriseBackdrop(modifier = Modifier.fillMaxSize())

                Column(modifier = Modifier.fillMaxSize()) {
                    AuroraTopBrandBar(
                        isDark = palette.isDark,
                        hasNotificationAlert = !notificationsGranted,
                        onToggleDarkMode = {
                            haptics.segmentSwitch()
                            onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                        },
                        onLongPressThemeToggle = onOpenAppearanceStudio,
                        onNotificationsClick = {
                            haptics.buttonPress()
                            if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                showNotificationPrompt = true
                            } else {
                                onOpenNotifications()
                            }
                        },
                        onSettingsClick = {
                            haptics.buttonPress()
                            onOpenAppearanceStudio()
                        }
                    )

                    when (selectedTab) {
                        AuroraTab.HOME -> AuroraHomeTab(
                            activeHabits = activeHabits,
                            logsByDate = logsByDate,
                            statsByHabit = statsByHabit,
                            today = today,
                            bottomClearance = bottomClearance,
                            onCheckHabit = { habit, dateIso, isCurrentlyDone ->
                                if (habit.type == HabitType.BOOLEAN || habit.type == HabitType.AVOIDANCE) {
                                    haptics.habitCheck(!isCurrentlyDone)
                                    onToggleHabitOnDate(habit, dateIso)
                                } else {
                                    haptics.buttonPress()
                                    onOpenNumericLog(habit)
                                }
                            },
                            onOpenHabitDetail = onOpenHabitDetail,
                            onEditHabit = { habit ->
                                editingHabit = habit
                                showCreatorSheet = true
                            },
                            onCreateNew = { scheduleType ->
                                editingHabit = null
                                creatorDefaultDateIso = today.toString()
                                creatorDefaultSchedule = scheduleType
                                showCreatorSheet = true
                            }
                        )

                        AuroraTab.CALENDAR -> AuroraCalendarTab(
                            activeHabits = activeHabits,
                            allLogs = allLogs,
                            logsByDate = logsByDate,
                            statsByHabit = statsByHabit,
                            today = today,
                            bottomClearance = bottomClearance,
                            onCheckHabit = { habit, dateIso, isCurrentlyDone ->
                                if (habit.type == HabitType.BOOLEAN || habit.type == HabitType.AVOIDANCE) {
                                    haptics.habitCheck(!isCurrentlyDone)
                                    onToggleHabitOnDate(habit, dateIso)
                                } else {
                                    haptics.buttonPress()
                                    onOpenNumericLog(habit)
                                }
                            },
                            onOpenHabitDetail = onOpenHabitDetail,
                            onAddForDate = { date ->
                                editingHabit = null
                                creatorDefaultDateIso = date.toString()
                                creatorDefaultSchedule = ScheduleType.ONCE
                                showCreatorSheet = true
                            }
                        )

                        AuroraTab.STATS -> AuroraStatsTab(
                            activeHabits = activeHabits,
                            allLogs = allLogs,
                            logsByDate = logsByDate,
                            statsByHabit = statsByHabit,
                            today = today,
                            bottomClearance = bottomClearance,
                            onOpenHabitDetail = onOpenHabitDetail
                        )

                        AuroraTab.PROFILE -> AuroraProfileTab(
                            settings = settings,
                            activeHabits = activeHabits,
                            allLogs = allLogs,
                            goals = goals,
                            statsByHabit = statsByHabit,
                            bottomClearance = bottomClearance,
                            onUpdateSettings = onUpdateSettings,
                            onOpenJournal = onOpenJournal,
                            onOpenTemplates = onOpenTemplates,
                            onOpenGoals = onOpenGoals,
                            onOpenAppearanceStudio = onOpenAppearanceStudio,
                            onOpenNotifications = onOpenNotifications,
                            onOpenBackup = onOpenBackup,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }
            }
        }

        if (showCreatorSheet) {
            AuroraTaskCreatorSheet(
                initial = editingHabit,
                defaultDateIso = creatorDefaultDateIso,
                defaultScheduleType = creatorDefaultSchedule,
                onDismiss = {
                    showCreatorSheet = false
                    editingHabit = null
                },
                onSave = { entity ->
                    onSaveHabit(entity)
                    if (entity.reminderEnabled) {
                        onEnsureRemindersEnabled()
                    }
                    showCreatorSheet = false
                    editingHabit = null
                }
            )
        }

        if (showNotificationPrompt) {
            AlertDialog(
                onDismissRequest = { showNotificationPrompt = false },
                containerColor = palette.cardBg,
                titleContentColor = palette.inkPrimary,
                textContentColor = palette.inkSecondary,
                icon = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.purpleSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = palette.purplePrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "Allow Executing to send you notifications?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                text = {
                    Text(
                        text = "Standard notifications remind you when habits or tasks are due.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showNotificationPrompt = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.purplePrimary)
                    ) {
                        Text("Allow")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNotificationPrompt = false }) {
                        Text("Don't allow", color = palette.inkSecondary)
                    }
                }
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/*                                1. HOME TAB                                 */
/* -------------------------------------------------------------------------- */

@Composable
private fun AuroraHomeTab(
    activeHabits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, com.evorez.executing.domain.engine.HabitStatsSummary>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: (ScheduleType) -> Unit
) {
    val palette = LocalAuroraColors.current
    val haptics = LocalExecutingHaptics.current
    val todayIso = remember(today) { today.toString() }
    val todayLogs = logsByDate[todayIso].orEmpty()

    var completedExpanded by rememberSaveable { mutableStateOf(true) }

    val todayItems = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completedItems = remember(todayItems, todayLogs) {
        todayItems.filter { todayLogs[it.id]?.state == HabitDayState.COMPLETED }
    }
    val remainingItems = remember(todayItems, todayLogs) {
        todayItems.filter { todayLogs[it.id]?.state != HabitDayState.COMPLETED }
    }

    val totalCount = todayItems.size
    val doneCount = completedItems.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "auroraHomeProgress")
    val pct = (progress * 100).toInt()
    val topStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0

    val motivationalHeadline = when {
        totalCount == 0 -> "Plan your first focus"
        doneCount == totalCount -> "All done for today!"
        doneCount == 0 -> "Ready for a strong start?"
        else -> "Keep the momentum going!"
    }
    val motivationalSub = when {
        totalCount == 0 -> "Tap + to create a habit or task."
        doneCount == totalCount -> "Every habit & task completed."
        else -> "${totalCount - doneCount} remaining for today."
    }

    val weekDays = remember(today) {
        val monday = today.with(DayOfWeek.MONDAY)
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        // Purple Hero Progress Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.heroTop, palette.heroBottom)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AuroraHeroRing(
                        progress = animatedProgress,
                        centerLabel = "$doneCount/$totalCount",
                        subLabel = "$pct% done",
                        size = 96.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = motivationalHeadline,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = motivationalSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFFA952),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "$topStreak day streak",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weekly Check-ins Strip
        item {
            AuroraCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Weekly Check-ins",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { d ->
                            val isToday = d == today
                            val dIso = d.toString()
                            val dLogs = logsByDate[dIso].orEmpty()
                            val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                            val completed = scheduled.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
                            val allDone = scheduled.isNotEmpty() && completed == scheduled.size
                            val partial = completed > 0 && !allDone

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isToday) palette.purplePrimary else palette.inkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                allDone -> palette.purplePrimary
                                                partial -> palette.purpleSoft
                                                isToday -> palette.purpleSoft.copy(alpha = 0.7f)
                                                else -> palette.cardSoft
                                            }
                                        )
                                        .then(
                                            if (isToday && !allDone) {
                                                Modifier.border(1.5.dp, palette.purplePrimary, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        allDone -> Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Completed",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        partial -> Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(palette.purplePrimary)
                                        )
                                        else -> Text(
                                            text = "${d.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (isToday) palette.purplePrimary else palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (todayItems.isEmpty()) {
            item {
                AuroraCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Nothing scheduled for today",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Start with a recurring habit or a single focused task.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onCreateNew(ScheduleType.DAILY) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.purplePrimary),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Add Habit")
                            }
                            OutlinedButton(
                                onClick = { onCreateNew(ScheduleType.ONCE) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) {
                                Text("Add Task", color = palette.purplePrimary)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Habits & Tasks",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "${remainingItems.size} remaining",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary
                    )
                }
            }

            if (remainingItems.isNotEmpty()) {
                item {
                    AuroraCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingItems.forEachIndexed { idx, habit ->
                                val log = todayLogs[habit.id]
                                val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                AuroraHabitCheckRow(
                                    habit = habit,
                                    log = log,
                                    streak = streak,
                                    isCompleted = false,
                                    onCheck = { onCheckHabit(habit, todayIso, false) },
                                    onClick = { onOpenHabitDetail(habit.id) },
                                    onEdit = { onEditHabit(habit) }
                                )
                                if (idx < remainingItems.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (completedItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.buttonPress()
                                completedExpanded = !completedExpanded
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Completed (${completedItems.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkSecondary
                        )
                        Icon(
                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                item {
                    AnimatedVisibility(visible = completedExpanded) {
                        AuroraCard {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                completedItems.forEachIndexed { idx, habit ->
                                    val log = todayLogs[habit.id]
                                    val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                    AuroraHabitCheckRow(
                                        habit = habit,
                                        log = log,
                                        streak = streak,
                                        isCompleted = true,
                                        onCheck = { onCheckHabit(habit, todayIso, true) },
                                        onClick = { onOpenHabitDetail(habit.id) },
                                        onEdit = { onEditHabit(habit) }
                                    )
                                    if (idx < completedItems.lastIndex) {
                                        HorizontalDivider(
                                            color = palette.cardBorder.copy(alpha = 0.65f),
                                            modifier = Modifier.padding(horizontal = 16.dp)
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
}

@Composable
private fun AuroraHabitCheckRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    streak: Int,
    isCompleted: Boolean,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val palette = LocalAuroraColors.current
    val recorded = (log?.recordedValue ?: 0.0).toInt()
    val target = habit.targetValue.toInt().coerceAtLeast(1)
    val subLabel = buildString {
        if (habit.type == HabitType.BOOLEAN || habit.type == HabitType.AVOIDANCE) {
            append(auroraScheduleShortLabel(habit))
        } else {
            val unitText = habit.unit.ifBlank {
                if (habit.type == HabitType.DURATION) "min" else "times"
            }
            append("$recorded/$target $unitText · ${auroraScheduleShortLabel(habit)}")
        }
        (habit.reminderTimeMinutes ?: habit.startTimeMinutes)?.let { mins ->
            append(" · ${formatTime12Hour(mins)}")
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AuroraCategoryTile(
            iconKey = habit.iconKey,
            category = habit.category,
            size = 42.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isCompleted) palette.inkMuted else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (streak > 0) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = palette.flameSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.flameOrange,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${streak}d",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.flameOrange
                    )
                }
            }
        }

        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit",
                tint = palette.inkMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isCompleted) palette.purplePrimary else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (isCompleted) palette.purplePrimary else palette.inkMuted.copy(alpha = 0.55f),
                    shape = CircleShape
                )
                .clickable(onClick = onCheck),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Completed",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun auroraScheduleShortLabel(habit: HabitEntity): String = when (habit.scheduleType) {
    ScheduleType.HOURLY -> "Every ${habit.intervalDays.coerceIn(1, 12)}h"
    ScheduleType.ONCE -> "Today"
    ScheduleType.DAILY -> "Daily"
    ScheduleType.WEEKLY_FREQUENCY -> "${habit.frequencyTarget}x/wk"
    ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
    ScheduleType.MONTHLY_FREQUENCY -> "${habit.frequencyTarget}x/mo"
    ScheduleType.YEARLY -> "Yearly"
    ScheduleType.EVERY_N_DAYS -> "Every ${habit.intervalDays}d"
    ScheduleType.CUSTOM -> "Custom"
}

/* -------------------------------------------------------------------------- */
/*                             2. CALENDAR TAB                                */
/* -------------------------------------------------------------------------- */

@Composable
private fun AuroraCalendarTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, com.evorez.executing.domain.engine.HabitStatsSummary>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onAddForDate: (LocalDate) -> Unit
) {
    val palette = LocalAuroraColors.current
    val haptics = LocalExecutingHaptics.current

    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val monthStart = currentMonth.atDay(1)
    val daysInMonth = currentMonth.lengthOfMonth()
    val leadingBlanks = (monthStart.dayOfWeek.value - 1).coerceAtLeast(0)
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val selectedDayLogs = logsByDate[selectedIso].orEmpty()
    val selectedScheduled = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }
    val selectedDoneCount = remember(selectedScheduled, selectedDayLogs) {
        selectedScheduled.count { selectedDayLogs[it.id]?.state == HabitDayState.COMPLETED }
    }

    val currentOverallStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0
    val longestStreak = statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0
    val activeStreaks = remember(activeHabits, statsByHabit) {
        activeHabits
            .map { it to (statsByHabit[it.id]?.currentStreak ?: 0) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Calendar & Streaks",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        // Streak summary pair
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuroraCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.flameSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = palette.flameOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "CURRENT STREAK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.inkMuted
                            )
                        }
                        Text(
                            text = "$currentOverallStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.inkPrimary
                        )
                    }
                }

                AuroraCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.purpleSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = null,
                                    tint = palette.purplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "LONGEST STREAK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.inkMuted
                            )
                        }
                        Text(
                            text = "$longestStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.inkPrimary
                        )
                    }
                }
            }
        }

        // Month Heatmap Grid Card
        item {
            AuroraCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = {
                                    haptics.calendarSelect()
                                    currentMonth = currentMonth.minusMonths(1)
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardSoft)
                            ) {
                                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Prev", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.calendarSelect()
                                    currentMonth = currentMonth.plusMonths(1)
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardSoft)
                            ) {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = "Next", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = wd,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkMuted
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (rowStart in 0 until totalCells step 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIdx = rowStart + col
                                    val dayNum = cellIdx - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val d = currentMonth.atDay(dayNum)
                                        val dIso = d.toString()
                                        val isToday = d == today
                                        val isSelected = d == selectedDate
                                        val dLogs = logsByDate[dIso].orEmpty()
                                        val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                                        val done = scheduled.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
                                        val ratio = if (scheduled.isEmpty()) 0f else done.toFloat() / scheduled.size.toFloat()

                                        val cellBg = when {
                                            d.isAfter(today) && scheduled.isNotEmpty() -> palette.purpleSoft.copy(alpha = 0.45f)
                                            d.isAfter(today) -> palette.cardSoft.copy(alpha = 0.55f)
                                            ratio >= 0.99f && scheduled.isNotEmpty() -> palette.purplePrimary
                                            ratio >= 0.5f -> palette.purpleMid.copy(alpha = 0.65f)
                                            ratio > 0f -> palette.purpleSoft
                                            else -> palette.cardSoft
                                        }
                                        val cellText = when {
                                            !d.isAfter(today) && ratio >= 0.5f -> Color.White
                                            else -> palette.inkPrimary
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(cellBg)
                                                .then(
                                                    when {
                                                        isSelected -> Modifier.border(2.dp, palette.inkPrimary, RoundedCornerShape(10.dp))
                                                        isToday -> Modifier.border(1.5.dp, palette.purplePrimary, RoundedCornerShape(10.dp))
                                                        else -> Modifier
                                                    }
                                                )
                                                .clickable {
                                                    haptics.calendarSelect()
                                                    selectedDate = d
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "$dayNum",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = cellText
                                                )
                                                if (scheduled.isNotEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (!d.isAfter(today) && ratio >= 0.5f) {
                                                                    Color.White
                                                                } else {
                                                                    palette.purplePrimary
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f).height(38.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Less", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Spacer(Modifier.width(6.dp))
                        listOf(
                            palette.cardSoft,
                            palette.purpleSoft,
                            palette.purpleMid.copy(alpha = 0.65f),
                            palette.purplePrimary
                        ).forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(swatch)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("More", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                }
            }
        }

        // Selected Date Full Details (all scheduled habits/tasks for tapped date)
        item {
            AuroraCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate, today),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = when {
                                    selectedScheduled.isEmpty() -> "No habits or tasks scheduled"
                                    selectedDate.isAfter(today) -> "${selectedScheduled.size} scheduled"
                                    else -> "$selectedDoneCount of ${selectedScheduled.size} completed"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                onAddForDate(selectedDate)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.purpleSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = palette.purplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.purplePrimary
                                )
                            }
                        }
                    }

                    if (selectedScheduled.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardSoft
                        ) {
                            Text(
                                text = "Tap + Add to schedule a task or habit for this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedScheduled.forEach { habit ->
                                val log = selectedDayLogs[habit.id]
                                val isDone = log?.state == HabitDayState.COMPLETED
                                val canCheck = !selectedDate.isAfter(today)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenHabitDetail(habit.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.cardSoft,
                                    border = BorderStroke(1.dp, palette.cardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AuroraCategoryTile(
                                            iconKey = habit.iconKey,
                                            category = habit.category,
                                            size = 38.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = habit.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (isDone) palette.inkMuted else palette.inkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val meta = buildString {
                                                append(if (habit.scheduleType == ScheduleType.ONCE) "Task" else "Habit")
                                                append(" · ${auroraScheduleShortLabel(habit)}")
                                                (habit.reminderTimeMinutes ?: habit.startTimeMinutes)?.let { mins ->
                                                    append(" · ${formatTime12Hour(mins)}")
                                                }
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (canCheck) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDone) palette.purplePrimary else Color.Transparent)
                                                    .border(
                                                        width = 1.8.dp,
                                                        color = if (isDone) palette.purplePrimary else palette.inkMuted,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { onCheckHabit(habit, selectedIso, isDone) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isDone) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Done",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = palette.purpleSoft
                                            ) {
                                                Text(
                                                    text = "Planned",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.purplePrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
        }

        // Active Streaks List
        item {
            Text(
                text = "Active Streaks",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
        }

        if (activeStreaks.isEmpty()) {
            item {
                AuroraCard {
                    Text(
                        text = "Complete habits consistently to build active streaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(activeStreaks, key = { it.first.id }) { (habit, streak) ->
                val best = statsByHabit[habit.id]?.longestStreak ?: streak
                AuroraCard(onClick = { onOpenHabitDetail(habit.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuroraCategoryTile(
                            iconKey = habit.iconKey,
                            category = habit.category,
                            size = 40.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Best: $best days",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.flameSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = palette.flameOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${streak}d",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.flameOrange
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/*                               3. STATS TAB                                 */
/* -------------------------------------------------------------------------- */

private enum class AuroraStatsPeriod(val label: String, val days: Int) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    ALL("All Time", 90)
}

@Composable
private fun AuroraStatsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, com.evorez.executing.domain.engine.HabitStatsSummary>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalAuroraColors.current
    val haptics = LocalExecutingHaptics.current
    var period by rememberSaveable { mutableStateOf(AuroraStatsPeriod.WEEK) }

    val rangeDates = remember(today, period) {
        ((period.days - 1) downTo 0).map { today.minusDays(it.toLong()) }
    }

    val periodStats = remember(activeHabits, logsByDate, rangeDates) {
        var scheduled = 0
        var completed = 0
        val dailyRatios = rangeDates.map { d ->
            val dLogs = logsByDate[d.toString()].orEmpty()
            val daySched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            val dayDone = daySched.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
            scheduled += daySched.size
            completed += dayDone
            if (daySched.isEmpty()) 0f else dayDone.toFloat() / daySched.size.toFloat()
        }
        val pct = if (scheduled == 0) 0 else ((completed.toFloat() / scheduled.toFloat()) * 100).toInt()
        Triple(completed, pct, dailyRatios)
    }

    val completedCount = periodStats.first
    val completionPct = periodStats.second
    val chartRatios = periodStats.third
    val currentOverallStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0
    val bestOverallStreak = statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0

    val weeklyTrend = remember(activeHabits, logsByDate, today) {
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val dLogs = logsByDate[d.toString()].orEmpty()
            val s = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            val c = s.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
            d to if (s.isEmpty()) 0f else c.toFloat() / s.size.toFloat()
        }
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuroraStatsPeriod.entries.forEach { p ->
                        val selected = p == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.purpleSoft else Color.Transparent)
                                .clickable {
                                    haptics.segmentSwitch()
                                    period = p
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.purplePrimary else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            AuroraCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AuroraLaurelCrestBadge(days = currentOverallStreak)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Best Momentum",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "$currentOverallStreak days strong · Best ${bestOverallStreak}d",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuroraCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$completionPct%",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.purplePrimary
                        )
                        Text(
                            text = "Completion Rate",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }

                AuroraCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$completedCount",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        item {
            AuroraCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Overall Progress",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.successSoft
                        ) {
                            Text(
                                text = "$completionPct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.successGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val lineColor = palette.purplePrimary
                    val gridColor = palette.cardBorder
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val pts = if (chartRatios.size <= 1) listOf(0f, chartRatios.firstOrNull() ?: 0f) else chartRatios
                        val padY = 12.dp.toPx()
                        val usableH = size.height - padY * 2

                        for (g in 0..2) {
                            val gy = padY + usableH * (g / 2f)
                            drawLine(
                                color = gridColor.copy(alpha = 0.65f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        pts.forEachIndexed { i, r ->
                            val x = (i.toFloat() / (pts.size - 1).coerceAtLeast(1)) * size.width
                            val y = padY + usableH * (1f - r.coerceIn(0f, 1f))
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, size.height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }
                        fillPath.lineTo(size.width, size.height)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        item {
            AuroraCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Weekly Completion Trend",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )

                    val barColor = palette.purplePrimary
                    val trackColor = palette.cardSoft
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val count = weeklyTrend.size
                        val slotW = size.width / count
                        val barW = minOf(slotW * 0.48f, 22.dp.toPx())
                        weeklyTrend.forEachIndexed { idx, (_, ratio) ->
                            val cx = idx * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(cx, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                            val h = size.height * ratio.coerceIn(0.05f, 1f)
                            drawRoundRect(
                                color = if (ratio > 0f) barColor else trackColor,
                                topLeft = Offset(cx, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weeklyTrend.forEach { (d, _) ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeHabits.isNotEmpty()) {
            item {
                Text(
                    text = "Habit Breakdown",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
            }
            items(activeHabits, key = { it.id }) { habit ->
                val summary = statsByHabit[habit.id]
                val hasEnoughDays = ExecutionStatsCalculator.hasSufficientHistory(
                    habit = habit,
                    logs = logsByHabit[habit.id].orEmpty(),
                    today = today
                )
                val pct = summary?.completionRatePercent ?: 0
                val rateLabel = if (hasEnoughDays) "$pct%" else "New"
                AuroraCard(onClick = { onOpenHabitDetail(habit.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuroraCategoryTile(
                            iconKey = habit.iconKey,
                            category = habit.category,
                            size = 40.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = rateLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.purplePrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.purpleSoft)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.purplePrimary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/*                               4. PROFILE TAB                               */
/* -------------------------------------------------------------------------- */

@Composable
private fun AuroraProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    statsByHabit: Map<Long, com.evorez.executing.domain.engine.HabitStatsSummary>,
    bottomClearance: Dp = 104.dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalAuroraColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalExecutingHaptics.current

    var showProfileDialog by remember { mutableStateOf(false) }

    var avatarBitmap by remember(settings.profilePhotoPath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val totalCheckIns = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val bestStreak = statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0
    val displayName = settings.userName.ifBlank { "Builder" }
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "EX" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AuroraCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(palette.purplePrimary)
                                .clickable { showProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = avatarBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Profile avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Aurora Edition · ${goals.size} active goals",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }

                        Surface(
                            modifier = Modifier.clickable {
                                haptics.buttonPress()
                                showProfileDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.purpleSoft
                        ) {
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.purplePrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = palette.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        AuroraProfileStat("${activeHabits.size}", "Active")
                        AuroraProfileStat("$totalCheckIns", "Check-ins")
                        AuroraProfileStat("$bestStreak", "Best Streak")
                    }
                }
            }
        }

        // Quick Workspace Links
        item {
            AuroraCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AuroraSettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance & Editions",
                        subtitle = "Aurora (${if (palette.isDark) "Dark" else "Light"}) · Switch edition",
                        onClick = onOpenAppearanceStudio
                    )
                    HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    AuroraSettingRow(
                        icon = Icons.Outlined.Book,
                        title = "Journal & Reflections",
                        subtitle = "Capture daily thoughts and reviews",
                        onClick = onOpenJournal
                    )
                    HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    AuroraSettingRow(
                        icon = Icons.Outlined.Flag,
                        title = "Goals & Milestones",
                        subtitle = "${goals.size} active goals",
                        onClick = onOpenGoals
                    )
                    HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    AuroraSettingRow(
                        icon = Icons.Outlined.Style,
                        title = "Templates Library",
                        subtitle = "Quick-start routines and habits",
                        onClick = onOpenTemplates
                    )
                }
            }
        }

        // System Settings
        item {
            AuroraCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AuroraSettingRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Reminders & Notifications",
                        subtitle = "Standard notifications",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                        },
                        onClick = onOpenNotifications
                    )
                    HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    AuroraSettingRow(
                        icon = Icons.Outlined.Shield,
                        title = "Backup & Data",
                        subtitle = "Export or restore local data",
                        onClick = onOpenBackup
                    )
                    HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    AuroraSettingRow(
                        icon = Icons.Outlined.Settings,
                        title = "All Settings",
                        subtitle = "Fonts, haptics, security & about",
                        onClick = onOpenSettings
                    )
                }
            }
        }
    }

    if (showProfileDialog) {
        var nameInput by remember { mutableStateOf(settings.userName) }
        var photoInput by remember { mutableStateOf(settings.profilePhotoPath) }

        val pickMediaLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        AvatarImageHelper.saveDownsampledAvatar(context, uri)
                    }
                    if (savedPath != null) photoInput = savedPath
                }
            }
        }
        val legacyPickLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                scope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        AvatarImageHelper.saveDownsampledAvatar(context, uri)
                    }
                    if (savedPath != null) photoInput = savedPath
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = palette.cardBg,
            titleContentColor = palette.inkPrimary,
            title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pickMediaLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                } else {
                                    legacyPickLauncher.launch(arrayOf("image/*"))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.purplePrimary)
                        ) {
                            Text("Choose Photo")
                        }
                        if (photoInput.isNotBlank()) {
                            TextButton(onClick = { photoInput = "" }) {
                                Text("Remove", color = palette.inkSecondary)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Your name") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.saveSuccess()
                        onUpdateSettings {
                            it.copy(
                                userName = nameInput.trim(),
                                profilePhotoPath = photoInput
                            )
                        }
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.purplePrimary)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun AuroraProfileStat(value: String, label: String) {
    val palette = LocalAuroraColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.inkSecondary
        )
    }
}

@Composable
private fun AuroraSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean? = null,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalAuroraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.purpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.purplePrimary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.inkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary
            )
        }
        if (checked != null && onCheckedChange != null) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.purplePrimary
                )
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

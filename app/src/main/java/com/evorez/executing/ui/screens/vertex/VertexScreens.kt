package com.evorez.executing.ui.screens.vertex

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.evorez.executing.data.preferences.withBaseAppearanceMode
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.HabitStatsSummary
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.widget.DailyProgressWidgetReceiver
import com.evorez.executing.widget.HabitChecklistWidgetReceiver
import com.evorez.executing.widget.QuickFocusWidgetReceiver
import com.evorez.executing.widget.TopPrioritiesWidgetReceiver
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class VertexSettingsSubScreen {
    NONE,
    APPEARANCE,
    DESIGN_EDITION,
    NOTIFICATIONS,
    PRIVACY_SECURITY,
    DATA_BACKUP,
    WIDGETS,
    ABOUT
}

@Composable
fun VertexEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLicenses: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAppearanceStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark, settings.vertexAccentHex, resolved.effectiveGlassIntensity) {
        vertexColorsFor(
            isDark = resolved.isDark,
            accentHex = settings.vertexAccentHex,
            glassIntensity = resolved.effectiveGlassIntensity
        )
    }

    var selectedTab by rememberSaveable { mutableStateOf(VertexTab.HOME) }
    var activeSubScreen by rememberSaveable { mutableStateOf(VertexSettingsSubScreen.NONE) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var creatorDefaultDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var creatorDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showNotificationPrompt by remember { mutableStateOf(false) }

    BackHandler(enabled = activeSubScreen != VertexSettingsSubScreen.NONE) {
        activeSubScreen = if (activeSubScreen == VertexSettingsSubScreen.DESIGN_EDITION) {
            VertexSettingsSubScreen.APPEARANCE
        } else {
            VertexSettingsSubScreen.NONE
        }
    }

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

    val executionSummary = remember(activeHabits, logsByDate, today) {
        var scheduled = 0
        var completed = 0
        val dailyBars = (4 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val dLogs = logsByDate[d.toString()].orEmpty()
            val s = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            val c = s.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
            scheduled += s.size
            completed += c
            if (s.isEmpty()) 0.25f else (c.toFloat() / s.size.toFloat()).coerceAtLeast(0.15f)
        }
        val pct = if (scheduled == 0) 0 else ((completed.toFloat() / scheduled.toFloat()) * 100).toInt()
        val todaySched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
        val todayLogs = logsByDate[today.toString()].orEmpty()
        val todayDone = todaySched.count { todayLogs[it.id]?.state == HabitDayState.COMPLETED }
        val todayPct = if (todaySched.isEmpty()) 0 else ((todayDone.toFloat() / todaySched.size.toFloat()) * 100).toInt()
        val delta = todayPct - pct
        val deltaStr = if (delta >= 0) "▲ +${delta}%" else "▼ ${delta}%"
        Triple(pct, deltaStr, dailyBars)
    }

    CompositionLocalProvider(LocalVertexColors provides palette) {
        val showNavBar = activeSubScreen == VertexSettingsSubScreen.NONE
        val showFab = showNavBar &&
            (selectedTab == VertexTab.HOME || selectedTab == VertexTab.TASKS || selectedTab == VertexTab.CALENDAR)

        EditionFloatingPillShell(
            showNavBar = showNavBar,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.44f else 0.52f),
            resetKey = selectedTab to activeSubScreen,
            floatingActionContent = if (showFab) {
                {
                    FloatingActionButton(
                        onClick = {
                            haptics.buttonPress()
                            editingHabit = null
                            creatorDefaultDateIso = today.toString()
                            creatorDefaultSchedule = if (selectedTab == VertexTab.TASKS) ScheduleType.ONCE else ScheduleType.DAILY
                            showCreatorSheet = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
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
                VertexBottomNavBar(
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
                VertexBackdropCanvas(modifier = Modifier.fillMaxSize())

                if (activeSubScreen != VertexSettingsSubScreen.NONE) {
                    VertexSettingsSubScreenHost(
                        subScreen = activeSubScreen,
                        settings = settings,
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        notificationsGranted = notificationsGranted,
                        onBack = {
                            activeSubScreen = if (activeSubScreen == VertexSettingsSubScreen.DESIGN_EDITION) {
                                VertexSettingsSubScreen.APPEARANCE
                            } else {
                                VertexSettingsSubScreen.NONE
                            }
                        },
                        onNavigateSubScreen = { activeSubScreen = it },
                        onRequestNotifPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                showNotificationPrompt = true
                            }
                        },
                        onOpenFontStudio = onOpenFontStudio,
                        onOpenBackup = onOpenBackup,
                        onOpenLicenses = onOpenLicenses,
                        onUpdateSettings = onUpdateSettings
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        VertexTopBrandBar(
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
                                    selectedTab = VertexTab.SETTINGS
                                    activeSubScreen = VertexSettingsSubScreen.NOTIFICATIONS
                                }
                            },
                            onSettingsClick = {
                                haptics.buttonPress()
                                selectedTab = VertexTab.SETTINGS
                                activeSubScreen = VertexSettingsSubScreen.DESIGN_EDITION
                            }
                        )

                        when (selectedTab) {
                            VertexTab.HOME -> VertexHomeTab(
                                settings = settings,
                                activeHabits = activeHabits,
                                logsByDate = logsByDate,
                                statsByHabit = statsByHabit,
                                executionSummary = executionSummary,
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
                                },
                                onOpenScoreStats = { selectedTab = VertexTab.STATS }
                            )

                            VertexTab.TASKS -> VertexTasksTab(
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
                                onDeleteHabit = onDeleteHabit,
                                onCreateNew = { scheduleType ->
                                    editingHabit = null
                                    creatorDefaultDateIso = today.toString()
                                    creatorDefaultSchedule = scheduleType
                                    showCreatorSheet = true
                                }
                            )

                            VertexTab.CALENDAR -> VertexCalendarTab(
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
                                onAddForDate = { date ->
                                    editingHabit = null
                                    creatorDefaultDateIso = date.toString()
                                    creatorDefaultSchedule = ScheduleType.ONCE
                                    showCreatorSheet = true
                                }
                            )

                            VertexTab.STATS -> VertexStatsTab(
                                activeHabits = activeHabits,
                                allLogs = allLogs,
                                logsByDate = logsByDate,
                                statsByHabit = statsByHabit,
                                executionSummary = executionSummary,
                                today = today,
                                bottomClearance = bottomClearance,
                                onOpenHabitDetail = onOpenHabitDetail
                            )

                            VertexTab.SETTINGS -> VertexMainSettingsTab(
                                settings = settings,
                                goalsCount = goals.size,
                                executionSummary = executionSummary,
                                bottomClearance = bottomClearance,
                                onUpdateSettings = onUpdateSettings,
                                onOpenSubScreen = { activeSubScreen = it },
                                onOpenJournal = onOpenJournal,
                                onOpenGoals = onOpenGoals,
                                onOpenTemplates = onOpenTemplates
                            )
                        }
                    }
                }
            }
        }

        if (showCreatorSheet) {
            VertexTaskCreatorSheet(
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
                containerColor = palette.cardBg.copy(alpha = 0.98f),
                titleContentColor = palette.inkPrimary,
                textContentColor = palette.inkSecondary,
                icon = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = palette.accent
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        )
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
private fun VertexHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int, String, List<Float>>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: (ScheduleType) -> Unit,
    onOpenScoreStats: () -> Unit
) {
    val palette = LocalVertexColors.current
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
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "vertexHomeProgress")
    val pct = (progress * 100).toInt()
    val topStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val greetingName = settings.userName.ifBlank { "Builder" }
                Text(
                    text = "Welcome back, $greetingName",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
                Text(
                    text = today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.inkPrimary
                )
            }
        }

        // Execution Score Card (signature 1172.png widget)
        item {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third,
                onClick = onOpenScoreStats
            )
        }

        // Today Progress Ring Card
        item {
            VertexGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    VertexHeroRing(
                        progress = animatedProgress,
                        centerLabel = "$doneCount/$totalCount",
                        subLabel = "$pct%",
                        size = 86.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when {
                                totalCount == 0 -> "Ready to build?"
                                doneCount == totalCount -> "Target Locked & Complete"
                                else -> "Today's Execution"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                totalCount == 0 -> "Tap + to add a task or habit."
                                doneCount == totalCount -> "All $totalCount scheduled items finished."
                                else -> "${totalCount - doneCount} remaining for today."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = palette.flameSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                    text = "$topStreak day streak",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.flameOrange
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weekly Check-ins Strip
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Weekly Pulse",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { d ->
                            val isToday = d == today
                            val dLogs = logsByDate[d.toString()].orEmpty()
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
                                    color = if (isToday) palette.accent else palette.inkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                allDone -> palette.accent
                                                partial -> palette.accentSoft
                                                isToday -> palette.accentSoft
                                                else -> palette.cardSoft
                                            }
                                        )
                                        .then(
                                            if (isToday && !allDone) {
                                                Modifier.border(1.5.dp, palette.accent, CircleShape)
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
                                            tint = palette.onAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        partial -> Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent)
                                        )
                                        else -> Text(
                                            text = "${d.dayOfMonth}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = if (isToday) palette.accent else palette.inkMuted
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
                VertexGlassCard {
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
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onCreateNew(ScheduleType.DAILY) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Add Habit", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onCreateNew(ScheduleType.ONCE) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) {
                                Text("Add Task", color = palette.accent)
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
                        text = "Today's Execution",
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
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingItems.forEachIndexed { idx, habit ->
                                VertexHabitRow(
                                    habit = habit,
                                    log = todayLogs[habit.id],
                                    streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                    isCompleted = false,
                                    onCheck = { onCheckHabit(habit, todayIso, false) },
                                    onClick = { onOpenHabitDetail(habit.id) },
                                    onEdit = { onEditHabit(habit) }
                                )
                                if (idx < remainingItems.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.55f),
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
                        VertexGlassCard {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                completedItems.forEachIndexed { idx, habit ->
                                    VertexHabitRow(
                                        habit = habit,
                                        log = todayLogs[habit.id],
                                        streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                        isCompleted = true,
                                        onCheck = { onCheckHabit(habit, todayIso, true) },
                                        onClick = { onOpenHabitDetail(habit.id) },
                                        onEdit = { onEditHabit(habit) }
                                    )
                                    if (idx < completedItems.lastIndex) {
                                        HorizontalDivider(
                                            color = palette.cardBorder.copy(alpha = 0.55f),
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

/* -------------------------------------------------------------------------- */
/*                               2. TASKS TAB                                 */
/* -------------------------------------------------------------------------- */

private enum class VertexTaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    RECURRING("Recurring")
}

@Composable
private fun VertexTasksTab(
    activeHabits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onCreateNew: (ScheduleType) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val todayIso = remember(today) { today.toString() }
    val todayLogs = logsByDate[todayIso].orEmpty()
    var filter by rememberSaveable { mutableStateOf(VertexTaskFilter.ALL) }

    val filtered = remember(activeHabits, filter, today) {
        when (filter) {
            VertexTaskFilter.ALL -> activeHabits
            VertexTaskFilter.TODAY -> activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
            VertexTaskFilter.RECURRING -> activeHabits.filter { it.scheduleType != ScheduleType.ONCE }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tasks & Habits",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.inkPrimary
                )
                Surface(
                    modifier = Modifier.clickable {
                        haptics.buttonPress()
                        onCreateNew(ScheduleType.ONCE)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text("New", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                    }
                }
            }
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
                    VertexTaskFilter.entries.forEach { f ->
                        val selected = f == filter
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable {
                                    haptics.segmentSwitch()
                                    filter = f
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                VertexGlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No items in this view",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Create a task or habit with Hourly, Today, Daily, Weekly, Monthly, or Yearly schedules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { habit ->
                val log = todayLogs[habit.id]
                val isDone = log?.state == HabitDayState.COMPLETED
                val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                VertexGlassCard {
                    VertexHabitRow(
                        habit = habit,
                        log = log,
                        streak = streak,
                        isCompleted = isDone,
                        onCheck = { onCheckHabit(habit, todayIso, isDone) },
                        onClick = { onOpenHabitDetail(habit.id) },
                        onEdit = { onEditHabit(habit) },
                        onDelete = { onDeleteHabit(habit.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VertexHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    streak: Int,
    isCompleted: Boolean,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val palette = LocalVertexColors.current
    val recorded = (log?.recordedValue ?: 0.0).toInt()
    val target = habit.targetValue.toInt().coerceAtLeast(1)
    val subLabel = buildString {
        if (habit.type == HabitType.BOOLEAN || habit.type == HabitType.AVOIDANCE) {
            append(vertexScheduleShortLabel(habit))
        } else {
            val unitText = habit.unit.ifBlank {
                if (habit.type == HabitType.DURATION) "min" else "times"
            }
            append("$recorded/$target $unitText · ${vertexScheduleShortLabel(habit)}")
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
        VertexCategoryTile(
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
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.flameOrange,
                        modifier = Modifier.size(12.dp)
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

        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isCompleted) palette.accent else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (isCompleted) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                    shape = CircleShape
                )
                .clickable(onClick = onCheck),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Completed",
                    tint = palette.onAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun vertexScheduleShortLabel(habit: HabitEntity): String = when (habit.scheduleType) {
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
/*                           3. PLAN / CALENDAR TAB                           */
/* -------------------------------------------------------------------------- */

@Composable
private fun VertexCalendarTab(
    activeHabits: List<HabitEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onAddForDate: (LocalDate) -> Unit
) {
    val palette = LocalVertexColors.current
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Plan & Calendar",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("CURRENT STREAK", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(
                            text = "$currentOverallStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.flameOrange
                        )
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("LONGEST STREAK", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(
                            text = "$longestStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }
            }
        }

        // Monthly Calendar Heatmap
        item {
            VertexGlassCard {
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
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(wd, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkMuted)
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
                                    val dayNum = rowStart + col - leadingBlanks + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val d = currentMonth.atDay(dayNum)
                                        val isToday = d == today
                                        val isSelected = d == selectedDate
                                        val dLogs = logsByDate[d.toString()].orEmpty()
                                        val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                                        val done = scheduled.count { dLogs[it.id]?.state == HabitDayState.COMPLETED }
                                        val ratio = if (scheduled.isEmpty()) 0f else done.toFloat() / scheduled.size.toFloat()

                                        val cellBg = when {
                                            d.isAfter(today) && scheduled.isNotEmpty() -> palette.accentSoft
                                            d.isAfter(today) -> palette.cardSoft.copy(alpha = 0.5f)
                                            ratio >= 0.99f && scheduled.isNotEmpty() -> palette.accent
                                            ratio >= 0.5f -> palette.accent.copy(alpha = 0.45f)
                                            ratio > 0f -> palette.accentSoft
                                            else -> palette.cardSoft
                                        }
                                        val cellText = when {
                                            !d.isAfter(today) && ratio >= 0.99f && scheduled.isNotEmpty() -> palette.onAccent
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
                                                        isToday -> Modifier.border(1.5.dp, palette.accent, RoundedCornerShape(10.dp))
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
                                                                if (!d.isAfter(today) && ratio >= 0.99f) palette.onAccent else palette.accent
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
                }
            }
        }

        // Selected Date Full Details (all scheduled tasks & habits)
        item {
            VertexGlassCard(highlighted = true) {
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
                                    selectedScheduled.isEmpty() -> "No tasks or habits scheduled"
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
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Text("Add", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent)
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
                                        VertexCategoryTile(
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
                                                append(" · ${vertexScheduleShortLabel(habit)}")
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
                                                    .background(if (isDone) palette.accent else Color.Transparent)
                                                    .border(
                                                        width = 1.8.dp,
                                                        color = if (isDone) palette.accent else palette.inkMuted,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { onCheckHabit(habit, selectedIso, isDone) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isDone) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Done",
                                                        tint = palette.onAccent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = palette.accentSoft
                                            ) {
                                                Text(
                                                    text = "Planned",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.accent,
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
    }
}

/* -------------------------------------------------------------------------- */
/*                           4. INSIGHTS / STATS TAB                          */
/* -------------------------------------------------------------------------- */

private enum class VertexStatsPeriod(val label: String, val days: Int) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    ALL("All Time", 90)
}

@Composable
private fun VertexStatsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int, String, List<Float>>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var period by rememberSaveable { mutableStateOf(VertexStatsPeriod.WEEK) }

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

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        item {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third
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
                    VertexStatsPeriod.entries.forEach { p ->
                        val selected = p == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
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
                                color = if (selected) palette.accent else palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${periodStats.second}%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Text("Completion Rate", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${periodStats.first}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text("Completed", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        // Neon Lime Area Chart
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Performance Curve",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.inkPrimary
                    )
                    val lineColor = palette.accent
                    val gridColor = palette.cardBorder
                    val ratios = periodStats.third
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val pts = if (ratios.size <= 1) listOf(0f, ratios.firstOrNull() ?: 0f) else ratios
                        val padY = 12.dp.toPx()
                        val usableH = size.height - padY * 2

                        for (g in 0..2) {
                            val gy = padY + usableH * (g / 2f)
                            drawLine(
                                color = gridColor.copy(alpha = 0.55f),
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
                VertexGlassCard(onClick = { onOpenHabitDetail(habit.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VertexCategoryTile(iconKey = habit.iconKey, category = habit.category, size = 40.dp)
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
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.accentSoft)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(palette.accent)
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
/*                       5. VERTEX MAIN SETTINGS (1172.png)                   */
/* -------------------------------------------------------------------------- */

@Composable
private fun VertexMainSettingsTab(
    settings: AppSettings,
    goalsCount: Int,
    executionSummary: Triple<Int, String, List<Float>>,
    bottomClearance: Dp = 104.dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSubScreen: (VertexSettingsSubScreen) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalExecutingHaptics.current

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }

    var avatarBitmap by remember(settings.profilePhotoPath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val displayName = settings.userName.ifBlank { "Builder" }
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "EX" }

    val settingsItems = remember(settings.appEdition, goalsCount) {
        listOf(
            VertexSettingsNavItem("Appearance", "Dark/Light, Accent, Transparency & Blur", Icons.Outlined.Palette, Color(0xFF7CFF1B), null) {
                onOpenSubScreen(VertexSettingsSubScreen.APPEARANCE)
            },
            VertexSettingsNavItem("Design Edition", "Vertex", Icons.Outlined.Style, Color(0xFF10B981), "New") {
                onOpenSubScreen(VertexSettingsSubScreen.DESIGN_EDITION)
            },
            VertexSettingsNavItem("Notifications", "Reminders & quiet hours", Icons.Outlined.NotificationsActive, Color(0xFFF59E0B), null) {
                onOpenSubScreen(VertexSettingsSubScreen.NOTIFICATIONS)
            },
            VertexSettingsNavItem("Privacy & Security", "App lock, widget & notification privacy", Icons.Outlined.Security, Color(0xFF84CC16), null) {
                onOpenSubScreen(VertexSettingsSubScreen.PRIVACY_SECURITY)
            },
            VertexSettingsNavItem("Data & Backup", "Export or restore local data", Icons.Outlined.Backup, Color(0xFF06B6D4), null) {
                onOpenSubScreen(VertexSettingsSubScreen.DATA_BACKUP)
            },
            VertexSettingsNavItem("Widgets", "Home screen widgets & style", Icons.Outlined.Widgets, Color(0xFFA855F7), null) {
                onOpenSubScreen(VertexSettingsSubScreen.WIDGETS)
            },
            VertexSettingsNavItem("About Executing", "Version 1.6.0 · EVOREZ LABS", Icons.Outlined.Info, Color(0xFF3B82F6), null) {
                onOpenSubScreen(VertexSettingsSubScreen.ABOUT)
            },
            VertexSettingsNavItem("Journal", "Daily notes & reflections", Icons.Outlined.Book, Color(0xFFEC4899), null, onOpenJournal),
            VertexSettingsNavItem("Goals & Milestones", "$goalsCount active goals", Icons.Outlined.Flag, Color(0xFFF97316), null, onOpenGoals),
            VertexSettingsNavItem("Templates Library", "Quick-start habits & routines", Icons.Outlined.GridView, Color(0xFF22C55E), null, onOpenTemplates)
        )
    }

    val filteredItems = remember(settingsItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) settingsItems else settingsItems.filter {
            q in it.title.lowercase() || q in it.subtitle.lowercase()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = palette.inkPrimary
                )
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        showSearch = !showSearch
                        if (!showSearch) searchQuery = ""
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search settings",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (showSearch) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Profile Card (1172.png Screen 1)
        item {
            VertexGlassCard(highlighted = true, onClick = { showProfileDialog = true }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.cardBg, palette.accentSoft.copy(alpha = 0.55f))
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(palette.cardSoft)
                            .border(1.5.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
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
                                color = palette.accent
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Vertex Edition",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }

                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit profile",
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Execution Score Card (1172.png Screen 1)
        item {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third
            )
        }

        // Settings List Card (1172.png Screen 1)
        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    filteredItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.buttonPress()
                                    item.onClick()
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(item.tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.tint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (item.badge != null) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.accent
                                ) {
                                    Text(
                                        text = item.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = palette.onAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (idx < filteredItems.lastIndex) {
                            HorizontalDivider(
                                color = palette.cardBorder.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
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
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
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
            containerColor = palette.cardBg.copy(alpha = 0.98f),
            titleContentColor = palette.inkPrimary,
            title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pickMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                } else {
                                    legacyPickLauncher.launch(arrayOf("image/*"))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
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
                            it.copy(userName = nameInput.trim(), profilePhotoPath = photoInput)
                        }
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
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

private data class VertexSettingsNavItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val badge: String?,
    val onClick: () -> Unit
)

/* -------------------------------------------------------------------------- */
/*                 6. VERTEX SUB-SCREENS (1172.png Screens 2..8)              */
/* -------------------------------------------------------------------------- */

@Composable
private fun VertexSettingsSubScreenHost(
    subScreen: VertexSettingsSubScreen,
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    notificationsGranted: Boolean,
    onBack: () -> Unit,
    onNavigateSubScreen: (VertexSettingsSubScreen) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLicenses: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current

    val title = when (subScreen) {
        VertexSettingsSubScreen.APPEARANCE -> "Appearance"
        VertexSettingsSubScreen.DESIGN_EDITION -> "Design Edition"
        VertexSettingsSubScreen.NOTIFICATIONS -> "Notifications"
        VertexSettingsSubScreen.PRIVACY_SECURITY -> "Privacy & Security"
        VertexSettingsSubScreen.DATA_BACKUP -> "Data & Backup"
        VertexSettingsSubScreen.WIDGETS -> "Widgets"
        VertexSettingsSubScreen.ABOUT -> "About Executing"
        VertexSettingsSubScreen.NONE -> ""
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Safe subscreen header with Dark/Light quick toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onBack()
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .border(1.dp, palette.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.inkPrimary
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
            }

            IconButton(
                onClick = {
                    haptics.segmentSwitch()
                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.cardBg)
                    .border(1.dp, palette.cardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle Dark/Light mode",
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        when (subScreen) {
            VertexSettingsSubScreen.APPEARANCE -> VertexAppearanceScreen(
                settings = settings,
                onOpenDesignEdition = { onNavigateSubScreen(VertexSettingsSubScreen.DESIGN_EDITION) },
                onOpenFontStudio = onOpenFontStudio,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DESIGN_EDITION -> VertexDesignEditionScreen(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.NOTIFICATIONS -> VertexNotificationsScreen(
                settings = settings,
                notificationsGranted = notificationsGranted,
                onRequestNotifPermission = onRequestNotifPermission,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.PRIVACY_SECURITY -> VertexPrivacySecurityScreen(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DATA_BACKUP -> VertexDataBackupScreen(
                habitsCount = activeHabits.size,
                logsCount = allLogs.size,
                onOpenBackup = onOpenBackup
            )

            VertexSettingsSubScreen.WIDGETS -> VertexWidgetsScreen(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.ABOUT -> VertexAboutScreen(
                onOpenLicenses = onOpenLicenses
            )

            VertexSettingsSubScreen.NONE -> Unit
        }
    }
}

/* --- 6a. Vertex Appearance (1172.png Screen 2) --- */
@Composable
private fun VertexAppearanceScreen(
    settings: AppSettings,
    onOpenDesignEdition: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var transparencyDraft by remember(settings.glassIntensity) { mutableFloatStateOf(settings.glassIntensity) }
    var blurDraft by remember(settings.animationIntensity) { mutableFloatStateOf(settings.animationIntensity) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Theme Mode (Light / Dark / System)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val options = listOf(
                        Triple("Light", settings.baseAppearance == BaseAppearance.WHITE) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.WHITE) }
                        },
                        Triple("Dark", settings.baseAppearance == BaseAppearance.AMOLED) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.AMOLED) }
                        },
                        Triple("System", settings.baseAppearance == BaseAppearance.SYSTEM) {
                            onUpdateSettings { it.withBaseAppearanceMode(BaseAppearance.SYSTEM) }
                        }
                    )
                    options.forEach { (label, selected, onClick) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) palette.accentSoft else palette.cardBg)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    onClick()
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.accent else palette.inkPrimary
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(11.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accent Color swatches (1172.png Screen 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    VertexAccentSwatches.forEach { hex ->
                        val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(palette.accent)
                        val selected = settings.vertexAccentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selected) Modifier.border(3.dp, palette.inkPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    haptics.buttonPress()
                                    onUpdateSettings { it.copy(vertexAccentHex = hex) }
                                }
                        )
                    }
                }
            }
        }

        // Design Edition banner card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Design Edition", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                VertexGlassCard(highlighted = true, onClick = onOpenDesignEdition) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        VertexMountainHeroArt(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Vertex", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                Text("Performance & Discipline", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5E8CF))
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }

        // Transparency & Blur Intensity sliders (1172.png Screen 2)
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Transparency", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = transparencyDraft,
                        onValueChange = { transparencyDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(glassIntensity = transparencyDraft) }
                        },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subtle", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text("Strong", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))

                    Text("Blur Intensity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = blurDraft,
                        onValueChange = { blurDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(animationIntensity = blurDraft) }
                        },
                        valueRange = 0.2f..1.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Low", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text("High", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                }
            }
        }

        // Font Style card (1172.png Screen 2)
        item {
            VertexGlassCard(onClick = onOpenFontStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Font Style", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(settings.fontChoice.tagline, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    Text("Aa", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                }
            }
        }
    }
}

/* --- 6b. Vertex Design Edition (1172.png Screen 3) --- */
@Composable
private fun VertexDesignEditionScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var previewEdition by remember(settings.appEdition) { mutableStateOf(settings.appEdition) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Mountain Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            ) {
                if (previewEdition == AppEdition.AURORA) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF5D42A6), Color(0xFF311E5E))))
                    )
                } else {
                    VertexMountainHeroArt(
                        modifier = Modifier.fillMaxSize(),
                        accentOverride = when (previewEdition) {
                            AppEdition.CLASSIC -> Color(0xFF64748B)
                            AppEdition.OBSIDIAN -> Color(0xFF9333EA)
                            AppEdition.NEON -> Color(0xFF00F0FF)
                            AppEdition.LUMINA -> Color(0xFF7C3AED)
                            AppEdition.HALO -> Color(0xFF704BF2)
                            AppEdition.NOVA -> Color(0xFFFF773D)
                            AppEdition.GLACIER -> Color(0xFF1B5CFF)
                            else -> palette.accent
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Vertex Edition"
                            AppEdition.AURORA -> "Aurora Edition"
                            AppEdition.OBSIDIAN -> "Obsidian Edition"
                            AppEdition.NEON -> "Neon Edition"
                            AppEdition.LUMINA -> "Lumina Edition"
                            AppEdition.HALO -> "Halo Edition"
                            AppEdition.NOVA -> "Nova Edition"
                            AppEdition.GLACIER -> "Glacier Edition"
                            AppEdition.CLASSIC -> "EXECUTING Classic"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Performance & Discipline"
                            AppEdition.AURORA -> "Sunrise Horizon & Momentum"
                            AppEdition.OBSIDIAN -> "Dark · Cinematic · Focused"
                            AppEdition.NEON -> "Futuristic & Electric"
                            AppEdition.LUMINA -> "Pastel Sunrise & Clarity"
                            AppEdition.HALO -> "Pearl-Lavender & Rings"
                            AppEdition.NOVA -> "Violet-Coral Glass Bento"
                            AppEdition.GLACIER -> "Ice-Blue Structured Frost"
                            AppEdition.CLASSIC -> "Clean Minimalist Workspace"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    if (previewEdition == settings.appEdition) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(11.dp))
                            }
                            Text("Active", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }
        }

        // Edition Preview strip (strictly Classic, Aurora, Vertex)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Edition Preview", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cards = listOf(
                        Triple(AppEdition.CLASSIC, "Classic", listOf(Color(0xFF1F242D), Color(0xFF0A0C10))),
                        Triple(AppEdition.AURORA, "Aurora", listOf(Color(0xFF7B5AC8), Color(0xFF3E2975))),
                        Triple(AppEdition.VERTEX, "Vertex", listOf(Color(0xFF2B6018), Color(0xFF070C07))),
                        Triple(AppEdition.OBSIDIAN, "Obsidian", listOf(Color(0xFF6B21A8), Color(0xFF07040C))),
                        Triple(AppEdition.NEON, "Neon", listOf(Color(0xFF00B8D9), Color(0xFF2D1658))),
                        Triple(AppEdition.LUMINA, "Lumina", listOf(Color(0xFF8B5CF6), Color(0xFFFFD8C2))),
                        Triple(AppEdition.HALO, "Halo", listOf(Color(0xFF704BF2), Color(0xFFDCD3FF))),
                        Triple(AppEdition.NOVA, "Nova", listOf(Color(0xFF805AF2), Color(0xFFFF773D))),
                        Triple(AppEdition.GLACIER, "Glacier", listOf(Color(0xFF1B5CFF), Color(0xFFDCE7FF)))
                    )
                    cards.forEach { (edition, label, grad) ->
                        val selected = previewEdition == edition
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.cardBg)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.accent else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    previewEdition = edition
                                }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.verticalGradient(grad))
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) palette.accent else palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Edition Features checklist (1172.png Screen 3)
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Edition Features", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    val features = when (previewEdition) {
                        AppEdition.VERTEX -> listOf(
                            "Obsidian-Emerald Glass UI",
                            "Customizable Neon Accent",
                            "Live Execution Score Card",
                            "Dedicated Settings & Widgets Suite",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.AURORA -> listOf(
                            "Sunrise Horizon Aesthetic",
                            "Hero Ring & Streak Crests",
                            "Light & Dark Mode Toggle",
                            "Calendar Date Detail View",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.OBSIDIAN -> listOf(
                            "Pure Black AMOLED Experience",
                            "Royal Purple Accent System",
                            "Cinematic Moonlit Mountain Visuals",
                            "Dedicated Focus Timer & Insights Suite",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.NEON -> listOf(
                            "Electric Cyan & Violet Glass",
                            "Summit Flag Mountain Visuals",
                            "Calendar Streaks & Completion Trend",
                            "Dedicated Inline Create Habit Flow",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.LUMINA -> listOf(
                            "Pastel Sunrise Frosted Glass UI",
                            "Completion Trend & Consistency Grid",
                            "Calendar Streaks & Champion Badges",
                            "Built-in Focus Timer & Smart Insights",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.HALO -> listOf(
                            "Pearl-White & Lavender Skyline Art",
                            "Compact Ring, Streak Crest & Weekly Bars",
                            "Structured Insights & Goals Tabs",
                            "Elevated Center Create Habit CTA",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.NOVA -> listOf(
                            "Purple-Coral Warm Aura Glass Bento",
                            "Flame Streak Card & Emerald Progress Ring",
                            "Color-Coded Habit Accent Rows",
                            "Floating Pill Liquid Glass Navigation",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.GLACIER -> listOf(
                            "Ice-Blue & Periwinkle Frost Cards",
                            "Weekly Progress Bar & Area Curve Chart",
                            "Pastel Category Quick Add Grid",
                            "Clean Calendar & Reminders Hub",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.CLASSIC -> listOf(
                            "Distraction-Free Minimalism",
                            "AMOLED, White & System Themes",
                            "Quick Home Dashboard",
                            "Focused Tasks & Calendar",
                            "All 6 Schedule Frequencies"
                        )
                    }
                    features.forEach { feat ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(13.dp))
                            }
                            Text(feat, style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                        }
                    }
                }
            }
        }

        // Apply Theme button (1172.png Screen 3)
        item {
            OutlinedButton(
                onClick = {
                    haptics.saveSuccess()
                    onUpdateSettings { it.copy(appEdition = previewEdition) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, palette.accent),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.accentSoft,
                    contentColor = palette.inkPrimary
                )
            ) {
                Text(
                    text = if (previewEdition == settings.appEdition) "Theme Active" else "Apply Theme",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/* --- 6c. Vertex Notifications (1172.png Screen 4) --- */
@Composable
private fun VertexNotificationsScreen(
    settings: AppSettings,
    notificationsGranted: Boolean,
    onRequestNotifPermission: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard(highlighted = true) {
                VertexSwitchRow(
                    icon = Icons.Outlined.NotificationsActive,
                    tint = palette.accent,
                    title = "Enable Notifications",
                    subtitle = if (notificationsGranted) "Get timely reminders and updates" else "Tap to allow standard notifications",
                    checked = settings.notificationsEnabled && notificationsGranted,
                    onCheckedChange = { enabled ->
                        if (enabled && !notificationsGranted) {
                            onRequestNotifPermission()
                        } else {
                            onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                        }
                    }
                )
            }
        }

        item {
            Text("Notification Types", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        tint = Color(0xFF7CFF1B),
                        title = "Habit Reminders",
                        subtitle = "Build daily consistency",
                        checked = settings.habitRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(habitRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Schedule,
                        tint = Color(0xFFA855F7),
                        title = "Planner Reminders",
                        subtitle = "Stay on schedule",
                        checked = settings.plannerRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(plannerRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Insights,
                        tint = Color(0xFF3B82F6),
                        title = "Focus Completion Alerts",
                        subtitle = "When deep-work blocks finish",
                        checked = settings.focusCompletionAlertEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusCompletionAlertEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.StarOutline,
                        tint = Color(0xFFF59E0B),
                        title = "Daily Debrief Reminder",
                        subtitle = "Evening reflection prompt",
                        checked = settings.dailyDebriefReminderEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dailyDebriefReminderEnabled = v) } }
                    )
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        onUpdateSettings { it.copy(dailyDebriefTimeMinutes = h * 60 + m) }
                                    },
                                    settings.dailyDebriefTimeMinutes / 60,
                                    settings.dailyDebriefTimeMinutes % 60,
                                    false
                                ).show()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Notification Time", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text("Daily debrief time", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Text(
                            text = "${formatTime12Hour(settings.dailyDebriefTimeMinutes)} >",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.Nightlight,
                        tint = Color(0xFF84CC16),
                        title = "Quiet Hours",
                        subtitle = "${formatTime12Hour(settings.quietHoursStartMinutes)} – ${formatTime12Hour(settings.quietHoursEndMinutes)}",
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } }
                    )
                }
            }
        }
    }
}

/* --- 6d. Vertex Privacy & Security (1172.png Screen 5) --- */
@Composable
private fun VertexPrivacySecurityScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.Lock,
                        tint = palette.accent,
                        title = "App Lock",
                        subtitle = "Protect your Executing data",
                        checked = settings.appLockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(appLockEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.VisibilityOff,
                        tint = Color(0xFF06B6D4),
                        title = "Hide Sensitive Widgets",
                        subtitle = "Mask habit names on lock screen",
                        checked = settings.hideSensitiveWidgets,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideSensitiveWidgets = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Shield,
                        tint = Color(0xFF10B981),
                        title = "Hide Notification Content",
                        subtitle = "Private reminder banners",
                        checked = settings.hideNotificationContent,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hideNotificationContent = v) } }
                    )
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.Policy,
                        tint = Color(0xFF84CC16),
                        title = "100% Local-First Storage",
                        subtitle = "No cloud tracking or external telemetry"
                    ) {
                        Toast.makeText(context, "All data stays stored locally on your device.", Toast.LENGTH_SHORT).show()
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Fingerprint,
                        tint = Color(0xFF3B82F6),
                        title = "Biometric & Device Lock",
                        subtitle = if (settings.appLockEnabled) "Enabled via App Lock" else "Enable App Lock above"
                    ) {
                        onUpdateSettings { it.copy(appLockEnabled = !it.appLockEnabled) }
                    }
                }
            }
        }
    }
}

/* --- 6e. Vertex Data & Backup (1172.png Screen 6) --- */
@Composable
private fun VertexDataBackupScreen(
    habitsCount: Int,
    logsCount: Int,
    onOpenBackup: () -> Unit
) {
    val palette = LocalVertexColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            VertexGlassCard(highlighted = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Local Vault", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("$habitsCount active items · $logsCount check-in logs", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenBackup,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, palette.accent),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.accentSoft, contentColor = palette.inkPrimary)
                    ) {
                        Text("Backup Now", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenBackup,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Text("Restore from Backup", color = palette.inkPrimary)
                    }
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.CloudUpload,
                        tint = palette.accent,
                        title = "Export Data",
                        subtitle = "Save JSON or CSV backup file",
                        onClick = onOpenBackup
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Download,
                        tint = Color(0xFF06B6D4),
                        title = "Import Data",
                        subtitle = "Restore from a saved backup file",
                        onClick = onOpenBackup
                    )
                }
            }
        }
    }
}

/* --- 6f. Vertex Widgets (1172.png Screen 7) --- */
@Composable
private fun VertexWidgetsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current

    fun pinWidget(receiverClass: Class<*>, label: String) {
        val mgr = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
            val provider = ComponentName(context, receiverClass)
            mgr.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(context, "Long-press your home screen to add $label", Toast.LENGTH_SHORT).show()
        }
    }

    val widgetCards = listOf(
        Triple("Progress Overview", "Your daily completion ring", Color(0xFF7CFF1B)) to DailyProgressWidgetReceiver::class.java,
        Triple("Habit Tracker", "Interactive check-off list", Color(0xFFA855F7)) to HabitChecklistWidgetReceiver::class.java,
        Triple("Top Priorities", "Focus on your top 3 tasks", Color(0xFFF59E0B)) to TopPrioritiesWidgetReceiver::class.java,
        Triple("Quick Focus", "Launch Pomodoro timer", Color(0xFFEC4899)) to QuickFocusWidgetReceiver::class.java
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Available Widgets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    widgetCards.forEachIndexed { idx, (meta, receiver) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.buttonPress()
                                    pinWidget(receiver, meta.first)
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(meta.third.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Widgets, contentDescription = null, tint = meta.third, modifier = Modifier.size(19.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(meta.first, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(meta.second, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Pin widget", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < widgetCards.lastIndex) {
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }

        item {
            Text("Widget Style", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("MODERN" to "Modern", "COMPACT" to "Compact", "MINIMAL" to "Minimal").forEach { (key, label) ->
                    val selected = settings.vertexWidgetStyle == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) palette.accentSoft else palette.cardBg)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.accent else palette.cardBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                haptics.segmentSwitch()
                                onUpdateSettings { it.copy(vertexWidgetStyle = key) }
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) palette.accent else palette.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

/* --- 6g. Vertex About Executing (1172.png Screen 8) --- */
@Composable
private fun VertexAboutScreen(
    onOpenLicenses: () -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VertexSlantedBarsLogo(barWidth = 11.dp, barHeight = 32.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "EXECUTING",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Version 1.6.0 (Vertex Edition)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
                Text(
                    text = "Minimal. Powerful. Yours.",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.accent
                )
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.EmojiEvents,
                        tint = palette.accent,
                        title = "Developer",
                        subtitle = "EVOREZ LABS"
                    ) {}
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Code,
                        tint = Color(0xFF3B82F6),
                        title = "GitHub",
                        subtitle = "evorez/Executing"
                    ) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/evorez/Executing")))
                        }
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Gavel,
                        tint = Color(0xFF06B6D4),
                        title = "Open Source Licenses",
                        subtitle = "Fonts & AndroidX libraries",
                        onClick = onOpenLicenses
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.History,
                        tint = Color(0xFFF59E0B),
                        title = "Changelog",
                        subtitle = "v1.6.0 · Aurora & Vertex Special Editions"
                    ) {}
                }
            }
        }

        item {
            VertexGlassCard(highlighted = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Thank you for being part of EXECUTING.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.inkPrimary
                    )
                }
            }
        }
    }
}

/* --- Shared Switch & Action Rows --- */
@Composable
private fun VertexSwitchRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.inkMuted,
                uncheckedTrackColor = palette.cardSoft
            )
        )
    }
}

@Composable
private fun VertexActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}

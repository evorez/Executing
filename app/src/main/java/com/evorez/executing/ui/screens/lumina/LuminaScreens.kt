package com.evorez.executing.ui.screens.lumina

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.domain.engine.ExecutionScoreCalculator
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.FocusTimerEngine
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.FocusModeType
import com.evorez.executing.domain.model.FocusSessionPhase
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.CalendarCompletionStatus
import com.evorez.executing.ui.components.CalendarDayCellVisual
import com.evorez.executing.ui.components.HabitRhythmPulsePill
import com.evorez.executing.ui.components.UniversalCalendarStyle
import com.evorez.executing.ui.components.UniversalExpandableCalendar
import com.evorez.executing.ui.components.formatFriendlyDateWithDay
import com.evorez.executing.ui.components.rememberUniversalCalendarController
import com.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.widgets.HomeNativeSection
import com.evorez.executing.ui.widgets.UniversalHomeFeedLazyColumn
import com.evorez.executing.ui.widgets.UniversalWidgetSectionSlot
import com.evorez.executing.widget.DailyProgressWidgetReceiver
import com.evorez.executing.widget.HabitChecklistWidgetReceiver
import com.evorez.executing.widget.QuickFocusWidgetReceiver
import com.evorez.executing.widget.TopPrioritiesWidgetReceiver
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@Composable
fun LuminaEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit,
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
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark) { buildLuminaPalette(resolved.isDark) }
    var currentTab by rememberSaveable { mutableStateOf(LuminaTab.TODAY) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingHabit = remember(editingHabitId, activeHabits) {
        editingHabitId?.let { id -> activeHabits.firstOrNull { it.id == id } }
    }

    val hasPendingReminders = remember(activeHabits, allLogs) {
        val today = LocalDate.now()
        val todayIso = today.toString()
        val logMap = allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
        activeHabits.any { h ->
            HabitScheduleEngine.isScheduledOn(h, today) &&
                HabitScheduleEngine.resolveDayState(h, today, logMap[h.id], today) != HabitDayState.COMPLETED
        }
    }

    val showBottomNav = !showCreateHabit

    BackHandler(enabled = !showCreateHabit && currentTab != LuminaTab.TODAY) {
        currentTab = LuminaTab.TODAY
    }

    CompositionLocalProvider(LocalLuminaColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = showBottomNav,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.40f else 0.34f),
            resetKey = currentTab to showCreateHabit,
            navBarContent = { onInteractionChanged ->
                LuminaBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            CompositionLocalProvider(LocalLuminaBottomClearance provides bottomClearance) {
                LuminaSunriseBackdrop {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LuminaTopHeader(
                            profilePhotoPath = settings.profilePhotoPath,
                            hasPendingReminders = hasPendingReminders,
                            onToggleTheme = {
                                onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                            },
                            onLongPressThemeToggle = onOpenAppearanceStudio,
                            onBellClick = onOpenNotifications,
                            onAvatarClick = {
                                showCreateHabit = false
                                currentTab = LuminaTab.PROFILE
                            }
                        )

                        if (showCreateHabit) {
                            LuminaCreateHabitScreen(
                                initial = editingHabit,
                                defaultDateIso = selectedDateIso,
                                onBack = {
                                    showCreateHabit = false
                                    editingHabitId = null
                                },
                                onSave = { entity ->
                                    onSaveHabit(entity)
                                    showCreateHabit = false
                                    editingHabitId = null
                                }
                            )
                        } else {
                            when (currentTab) {
                                LuminaTab.TODAY -> LuminaTodayTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    focusSessions = focusSessions,
                                    selectedDateIso = selectedDateIso,
                                    onSelectDate = { selectedDateIso = it },
                                    onToggleHabit = onToggleHabitOnDate,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { h ->
                                        editingHabitId = h.id
                                        showCreateHabit = true
                                    },
                                    onDeleteHabit = onDeleteHabit,
                                    onOpenCreateHabit = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenInsights = { currentTab = LuminaTab.INSIGHTS }
                                )

                                LuminaTab.CALENDAR -> LuminaCalendarTab(
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    selectedDateIso = selectedDateIso,
                                    onSelectDate = { selectedDateIso = it },
                                    onToggleHabit = onToggleHabitOnDate,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { h ->
                                        editingHabitId = h.id
                                        showCreateHabit = true
                                    },
                                    onAddHabitForDate = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    }
                                )

                                LuminaTab.INSIGHTS -> LuminaInsightsTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    focusSessions = focusSessions,
                                    onJumpToCalendar = { currentTab = LuminaTab.CALENDAR },
                                    onOpenHabitDetail = onOpenHabitDetail
                                )

                                LuminaTab.FOCUS -> LuminaFocusTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    focusSessions = focusSessions,
                                    onStartOrResumeFocus = onStartOrResumeFocus,
                                    onPauseFocus = onPauseFocus,
                                    onFinishFocus = onFinishFocus,
                                    onCancelFocus = onCancelFocus
                                )

                                LuminaTab.PROFILE -> LuminaProfileTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    goals = goals,
                                    focusSessions = focusSessions,
                                    onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                    onOpenGoals = onOpenGoals,
                                    onOpenJournal = onOpenJournal,
                                    onOpenTemplates = onOpenTemplates,
                                    onOpenNotifications = onOpenNotifications,
                                    onOpenAppearanceStudio = onOpenAppearanceStudio,
                                    onOpenBackup = onOpenBackup,
                                    onOpenSettings = onOpenSettings,
                                    onUpdateSettings = onUpdateSettings
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaTodayTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenCreateHabit: () -> Unit,
    onOpenInsights: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val weekDays = remember(selectedDate) {
        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val selectedLogsMap = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }

    val scheduledHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }
    val completedCount = remember(scheduledHabits, selectedLogsMap, selectedDate, today) {
        scheduledHabits.count { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, selectedLogsMap[h.id], today) == HabitDayState.COMPLETED
        }
    }
    val completionFraction = if (scheduledHabits.isEmpty()) 0f else completedCount.toFloat() / scheduledHabits.size.toFloat()
    val completionPercent = (completionFraction * 100).toInt()

    val bestStreak = remember(activeHabits, allLogs, today) {
        val byHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, byHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }

    val energyScore = remember(activeHabits, selectedLogsMap, selectedDate, today, settings.scoreWeights, completionPercent) {
        val score = ExecutionScoreCalculator.calculateForDate(
            date = selectedDate,
            habits = activeHabits,
            logsForDate = selectedLogsMap.values.toList(),
            tasksForDate = emptyList(),
            journalEntriesForDate = emptyList(),
            trackerLogsForDate = emptyList(),
            weights = settings.scoreWeights,
            today = today
        ).totalScore
        score ?: completionPercent
    }

    val weekCurve = remember(activeHabits, allLogs, weekDays, today) {
        weekDays.map { day ->
            val iso = day.toString()
            val dLogs = allLogs.filter { it.dateIso == iso }.associateBy { it.habitId }
            val dSched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, day) }
            if (dSched.isEmpty()) 0f
            else dSched.count { h ->
                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / dSched.size.toFloat()
        }
    }
    val thisWeekSummary = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(6), today, today)
    }
    val prevWeekSummary = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(13), today.minusDays(7), today)
    }
    val weekDelta = (thisWeekSummary.ratePercent ?: 0) - (prevWeekSummary.ratePercent ?: 0)

    val greetingPrefix = remember {
        val hr = LocalTime.now().hour
        when {
            hr < 12 -> "Good morning,"
            hr < 17 -> "Good afternoon,"
            else -> "Good evening,"
        }
    }
    val displayName = settings.userName.trim().ifEmpty { "Builder" }

    val bestTimeLabel = remember(activeHabits) {
        val mins = activeHabits.mapNotNull { it.reminderTimeMinutes ?: it.startTimeMinutes }
        if (mins.isEmpty()) "Mornings"
        else {
            val avg = mins.average()
            when {
                avg < 12 * 60 -> "Mornings"
                avg < 17 * 60 -> "Afternoons"
                else -> "Evenings"
            }
        }
    }

    var pendingDeleteHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var actionHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val luminaHomeSections = buildList<HomeNativeSection> {
        add(
            HomeNativeSection(id = "lumina_greeting", label = "Greeting") {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = greetingPrefix,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.inkSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 30.sp
                                ),
                                color = palette.inkPrimary
                            )
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = palette.orange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        HabitRhythmPulsePill(
                            completed = completedCount,
                            total = scheduledHabits.size,
                            accent = palette.violet,
                            surfaceColor = palette.cardBg,
                            borderColor = palette.cardBorder,
                            textColor = palette.inkPrimary
                        )
                    }
                    Text(
                        text = "A new day to build a better you. Let's keep the momentum!",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
            }
        )

        add(
            HomeNativeSection(id = "lumina_week_strip", label = "Weekly Strip") {
                LuminaGlassCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val iso = day.toString()
                            val isSelected = iso == selectedDateIso
                            val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                            val dSched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, day) }
                            val allDone = dSched.isNotEmpty() && dSched.all { h ->
                                HabitScheduleEngine.resolveDayState(h, day, dLogs[h.id], today) == HabitDayState.COMPLETED
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFF6366F1)))
                                        else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDate(iso)
                                    }
                                    .padding(vertical = 7.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else palette.inkSecondary
                                )
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else palette.inkPrimary
                                )
                                if (allDone) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else palette.emerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (isSelected) palette.violet else Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 7.dp else 14.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 0.dp else 1.5.dp,
                                                color = if (isSelected) Color.Transparent else palette.inkMuted.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )

        add(
            HomeNativeSection(id = "lumina_hero_bento", label = "Progress & Trend") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(0.95f).height(168.dp),
                        cornerRadius = 22.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            LuminaProgressRing(
                                progress = completionFraction,
                                percentText = if (scheduledHabits.isEmpty()) "No Data" else "$completionPercent%",
                                subtitleText = if (scheduledHabits.isEmpty()) "No tasks" else "Complete",
                                ringSize = 122.dp,
                                strokeWidth = 12.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.25f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LuminaGlassCard(modifier = Modifier.weight(1f).height(76.dp), cornerRadius = 18.dp) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(palette.peachSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "$bestStreak days",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Current Streak",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            LuminaGlassCard(modifier = Modifier.weight(1f).height(76.dp), cornerRadius = 18.dp) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE0F2FE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.sky, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "$energyScore/100",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Energy & Focus",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        LuminaGlassCard(
                            modifier = Modifier.fillMaxWidth().height(82.dp),
                            cornerRadius = 18.dp,
                            onClick = onOpenInsights
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Weekly Trend",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = if (weekDelta >= 0) "↑ +$weekDelta%" else "↓ $weekDelta%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (weekDelta >= 0) palette.emerald else palette.orange
                                    )
                                }
                                LuminaMiniSparkline(
                                    points = weekCurve,
                                    lineColor = palette.violet,
                                    modifier = Modifier.fillMaxWidth().height(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        )

        add(
            HomeNativeSection(id = "lumina_today_habits", label = "Today's Habits") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (selectedDate == today) "Today" else formatFriendlyDateWithDay(selectedDate),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "$completedCount of ${scheduledHabits.size} completed",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violet,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onOpenCreateHabit()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("New", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                        }
                    }

                    if (scheduledHabits.isEmpty()) {
                        LuminaGlassCard(cornerRadius = 20.dp, onClick = onOpenCreateHabit) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(28.dp))
                                Text("No habits scheduled for this day", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Tap + New to create a habit", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            }
                        }
                        } else {
                            val remainingHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                            }
                            val completedHabits = scheduledHabits.filter { habit ->
                                val log = selectedLogsMap[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            var completedExpanded by rememberSaveable { mutableStateOf(false) }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingHabits.isNotEmpty()) {
                                    LuminaGlassCard(cornerRadius = 18.dp) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            remainingHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, allLogs, today) {
                                                    StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                }
                                                LuminaTodayHabitRow(
                                                    habit = habit,
                                                    log = selectedLogsMap[habit.id],
                                                    isDone = false,
                                                    streakDays = hStreak,
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        actionHabit = habit
                                                    },
                                                    onCheck = {
                                                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                            haptics.buttonPress()
                                                            onOpenNumericLog(habit)
                                                        } else {
                                                            haptics.habitCheck(true)
                                                            onToggleHabit(habit, selectedDateIso)
                                                        }
                                                    }
                                                )
                                                if (idx < remainingHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (completedHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedHabits.size})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    AnimatedVisibility(visible = completedExpanded) {
                                        LuminaGlassCard(cornerRadius = 18.dp) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                completedHabits.forEachIndexed { idx, habit ->
                                                    val hStreak = remember(habit, allLogs, today) {
                                                        StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                    }
                                                    LuminaTodayHabitRow(
                                                        habit = habit,
                                                        log = selectedLogsMap[habit.id],
                                                        isDone = true,
                                                        streakDays = hStreak,
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onLongClick = {
                                                            haptics.buttonPress()
                                                            actionHabit = habit
                                                        },
                                                        onCheck = {
                                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                                haptics.buttonPress()
                                                                onOpenNumericLog(habit)
                                                            } else {
                                                                haptics.habitCheck(false)
                                                                onToggleHabit(habit, selectedDateIso)
                                                            }
                                                        }
                                                    )
                                                    if (idx < completedHabits.lastIndex) {
                                                        HorizontalDivider(
                                                            color = palette.divider,
                                                            modifier = Modifier.padding(horizontal = 12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                LuminaGlassCard(cornerRadius = 16.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tap any task for details · Long-press to edit or delete",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.violet, modifier = Modifier.size(15.dp))
                                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(15.dp))
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                        }
                }
            }
        )

        add(
            HomeNativeSection(id = "lumina_insights", label = "Daily Insights") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        onClick = onOpenInsights
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Color(0xFFEAB308), modifier = Modifier.size(17.dp))
                                Text(
                                    text = "Best time: ${bestTimeLabel.lowercase()}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Focus consistency peaks when you follow your ${bestTimeLabel.lowercase()} rhythm.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        tint = palette.emeraldSoft,
                        borderColor = palette.emerald.copy(alpha = 0.28f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(17.dp))
                                Text(
                                    text = if (completionPercent >= 70) "On track!" else "Keep going!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = "You've completed $completionPercent% of today's habits.",
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                                color = palette.inkSecondary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.emerald.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(completionFraction.coerceAtLeast(0.04f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.emerald)
                                    )
                                }
                                Text(
                                    text = "$completionPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    UniversalHomeFeedLazyColumn(
        nativeSections = luminaHomeSections,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalSpacing = 12.dp,
        sectionTitle = "Custom Ui/Widgets"
    )

    // Quick Habit Action Dialog
    if (actionHabit != null) {
        val h = actionHabit!!
        val log = selectedLogsMap[h.id]
        val isDone = HabitScheduleEngine.resolveDayState(h, selectedDate, log, today) == HabitDayState.COMPLETED
        AlertDialog(
            onDismissRequest = { actionHabit = null },
            containerColor = palette.cardBg,
            title = { Text(h.name, color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (h.description.isNotBlank()) h.description else "${h.category} · ${h.scheduleType.name.lowercase().replace('_', ' ')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            actionHabit = null
                            if (h.type == HabitType.NUMERICAL || h.type == HabitType.DURATION) {
                                onOpenNumericLog(h)
                            } else {
                                haptics.habitCheck(!isDone)
                                onToggleHabit(h, selectedDateIso)
                            }
                        }) {
                            Text(if (isDone) "Mark Pending" else "Complete", color = palette.emerald, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = {
                            actionHabit = null
                            onEditHabit(h)
                        }) {
                            Text("Edit", color = palette.violet, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = {
                            actionHabit = null
                            onOpenHabitDetail(h.id)
                        }) {
                            Text("Details", color = palette.inkPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteHabit = h
                    actionHabit = null
                }) {
                    Text("Delete", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { actionHabit = null }) {
                    Text("Close", color = palette.inkSecondary)
                }
            }
        )
    }

    if (pendingDeleteHabit != null) {
        val target = pendingDeleteHabit!!
        AlertDialog(
            onDismissRequest = { pendingDeleteHabit = null },
            containerColor = palette.cardBg,
            title = { Text("Delete habit?", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${target.name}\" and its logs?", color = palette.inkSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(target.id)
                    pendingDeleteHabit = null
                }) {
                    Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteHabit = null }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaTodayHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    isDone: Boolean,
    streakDays: Int = 0,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCheck: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val progress = HabitScheduleEngine.progressFraction(habit, log)
    val visual = luminaHabitVisual(habit.iconKey, habit.colorKey)

    val subtitle = when (habit.type) {
        HabitType.NUMERICAL -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = habit.targetValue.toInt().coerceAtLeast(1)
            val unitLabel = habit.unit.ifBlank { "times" }
            "$cur of $tgt $unitLabel"
        }
        HabitType.DURATION -> {
            val cur = (log?.recordedValue ?: 0.0).toInt()
            val tgt = habit.durationMinutes.coerceAtLeast(1)
            if (cur > 0) "$cur of $tgt min" else "$tgt min · Anytime today"
        }
        else -> {
            val rem = habit.reminderTimeMinutes ?: habit.startTimeMinutes
            if (rem != null) "Target: ${formatTime12Hour(rem)}" else habit.category
        }
    }

    val chipText = when {
        habit.type == HabitType.DURATION -> "${habit.durationMinutes} min"
        (habit.reminderTimeMinutes ?: habit.startTimeMinutes) != null ->
            formatTime12Hour((habit.reminderTimeMinutes ?: habit.startTimeMinutes)!!)
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(visual.badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(21.dp))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isDone) palette.inkSecondary else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (habit.type != HabitType.BOOLEAN) {
            LuminaSegmentedProgressDots(
                fraction = progress,
                accentColor = visual.tint,
                segments = if (habit.type == HabitType.NUMERICAL) 6 else 4
            )
        }

        if (chipText != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.cardSoft
            ) {
                Text(
                    text = chipText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (streakDays > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.peachSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(11.dp))
                    Text("${streakDays}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.orange)
                }
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isDone) palette.emerald else Color.Transparent)
                .border(
                    width = if (isDone) 0.dp else 1.8.dp,
                    color = if (isDone) Color.Transparent else palette.inkMuted.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .clickable(onClick = onCheck),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LuminaCalendarTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    onSelectDate: (String) -> Unit,
    onToggleHabit: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onAddHabitForDate: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val luminaCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    LaunchedEffect(selectedDate) {
        if (luminaCalController.selectedDate != selectedDate) {
            luminaCalController.selectDate(selectedDate)
        }
    }
    val visibleMonth = luminaCalController.visibleMonth
    var dayDetailsExpanded by remember(selectedDateIso) { mutableStateOf(true) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    val selectedDayLogs = remember(logsByDate, selectedDateIso) {
        (logsByDate[selectedDateIso] ?: emptyList()).associateBy { it.habitId }
    }
    val selectedDayHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }

    val currentStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).longestStreak } ?: 0
    }
    val monthRate = remember(activeHabits, allLogs, visibleMonth, today) {
        ExecutionStatsCalculator.summarizeRange(
            activeHabits,
            allLogs,
            visibleMonth.atDay(1),
            visibleMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it },
            today
        ).ratePercent ?: 0
    }
    val totalActiveDays = remember(allLogs) {
        allLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.dateIso }.distinct().size
    }

    val milestoneTarget = when {
        bestStreak >= 30 -> 30
        bestStreak >= 14 -> 14
        else -> 7
    }
    val milestoneUnlocked = bestStreak >= milestoneTarget

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Build consistency and grow your streaks over time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Compact weekly calendar by default; expands smoothly into Lumina Monthly Calendar
        item {
            val luminaCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerCornerRadius = 22.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardBg,
                navButtonIcon = palette.inkPrimary,
                accent = palette.violet,
                onAccent = Color.White,
                selectedBg = palette.violet,
                selectedBorder = palette.violet,
                selectedText = Color.White,
                todayBorder = palette.violet.copy(alpha = 0.65f),
                todayText = palette.violet,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkPrimary,
                futureMutedText = palette.inkSecondary,
                allDoneBg = palette.emerald.copy(alpha = 0.14f),
                allDoneText = palette.inkPrimary,
                partialBg = palette.violet.copy(alpha = 0.12f),
                missedBg = Color.Transparent,
                plannedBg = palette.cardBg.copy(alpha = 0.65f),
                primaryDotColor = palette.emerald,
                secondaryDotColor = palette.violet,
                tertiaryDotColor = palette.inkMuted,
                cellCornerRadius = 12.dp,
                cellAspectSquare = false,
                cellHeight = 40.dp,
                useShortWeekdayLabels = true
            )
            UniversalExpandableCalendar(
                controller = luminaCalController,
                style = luminaCalStyle,
                today = today,
                visualCacheKey = activeHabits to logsByDate,
                onDateSelected = { d -> onSelectDate(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { date ->
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, date) }
                    val doneCount = dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        dSched.isNotEmpty() && doneCount == dSched.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        dSched.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = dSched.isNotEmpty(),
                        showCheckmarkOnAllDone = true
                    )
                }
            )
        }

        // Inline Selected Date Details (collapsible + unified divider list)
        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.buttonPress()
                                dayDetailsExpanded = !dayDetailsExpanded
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} scheduled",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violetSoft,
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onAddHabitForDate()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet, modifier = Modifier.size(14.dp))
                                    Text("Add Habit", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.violet)
                                }
                            }
                            Icon(
                                imageVector = if (dayDetailsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = dayDetailsExpanded) {
                        if (selectedDayHabits.isEmpty()) {
                            Text(
                                text = "No habits scheduled on this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        } else {
                            val remainingDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                            }
                            val completedDayHabits = selectedDayHabits.filter { habit ->
                                val log = selectedDayLogs[habit.id]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (remainingDayHabits.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.cardSoft.copy(alpha = 0.7f))
                                    ) {
                                        remainingDayHabits.forEachIndexed { idx, habit ->
                                            val vis = luminaHabitVisual(habit.iconKey, habit.colorKey)
                                            val hStreak = remember(habit, logsByHabit, today) {
                                                StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = { onOpenHabitDetail(habit.id) },
                                                        onLongClick = {
                                                            haptics.buttonPress()
                                                            onEditHabit(habit)
                                                        }
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(17.dp))
                                                Text(
                                                    text = habit.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.inkPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (hStreak > 0) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = palette.peachSoft
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(11.dp))
                                                            Text("${hStreak}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.orange)
                                                        }
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .border(1.5.dp, palette.inkMuted, CircleShape)
                                                        .clickable {
                                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                                haptics.buttonPress()
                                                                onOpenNumericLog(habit)
                                                            } else {
                                                                haptics.habitCheck(true)
                                                                onToggleHabit(habit, selectedDateIso)
                                                            }
                                                        }
                                                )
                                            }
                                            if (idx < remainingDayHabits.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.divider,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (completedDayHabits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                completedExpanded = !completedExpanded
                                            }
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Completed (${completedDayHabits.size})",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkSecondary
                                        )
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft.copy(alpha = 0.7f))
                                        ) {
                                            completedDayHabits.forEachIndexed { idx, habit ->
                                                val vis = luminaHabitVisual(habit.iconKey, habit.colorKey)
                                                val hStreak = remember(habit, logsByHabit, today) {
                                                    StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .combinedClickable(
                                                            onClick = { onOpenHabitDetail(habit.id) },
                                                            onLongClick = {
                                                                haptics.buttonPress()
                                                                onEditHabit(habit)
                                                            }
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(17.dp))
                                                    Text(
                                                        text = habit.name,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            textDecoration = TextDecoration.LineThrough
                                                        ),
                                                        color = palette.inkSecondary,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (hStreak > 0) {
                                                        Surface(
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = palette.peachSoft
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = palette.orange, modifier = Modifier.size(11.dp))
                                                                Text("${hStreak}d", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = palette.orange)
                                                            }
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.emerald)
                                                            .clickable {
                                                                if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                                    haptics.buttonPress()
                                                                    onOpenNumericLog(habit)
                                                                } else {
                                                                    haptics.habitCheck(false)
                                                                    onToggleHabit(habit, selectedDateIso)
                                                                }
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                                if (idx < completedDayHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.divider,
                                                        modifier = Modifier.padding(horizontal = 10.dp)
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

        // 4-Stat Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = palette.orange,
                    value = "$currentStreak days",
                    label = "Current Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.EmojiEvents,
                    iconTint = Color(0xFFEAB308),
                    value = "$bestStreak days",
                    label = "Best Streak"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.violet,
                    value = "$monthRate%",
                    label = "Completion Rate"
                )
                LuminaCalendarStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.CalendarToday,
                    iconTint = palette.indigo,
                    value = "$totalActiveDays days",
                    label = "Total Days Active"
                )
            }
        }

        // Consistency Champion Milestone Banner
        item {
            LuminaGlassCard(
                cornerRadius = 22.dp,
                borderColor = palette.violet.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$milestoneTarget",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "DAYS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Consistency Champion",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (milestoneUnlocked) {
                                "You've reached a $milestoneTarget+ day streak! Keep the momentum going."
                            } else {
                                "Reach a $milestoneTarget-day streak ($bestStreak/$milestoneTarget days so far)."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 15.sp),
                            color = palette.inkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (milestoneUnlocked) palette.emeraldSoft else palette.violetSoft
                    ) {
                        Text(
                            text = if (milestoneUnlocked) "✓ Unlocked" else "$bestStreak/$milestoneTarget",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (milestoneUnlocked) palette.emerald else palette.violet,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        item(key = "lumina_widgets_plan") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.PLAN,
                sectionTitle = "Custom Ui/Widgets"
            )
        }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = formatFriendlyDateWithDay(targetDate),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Quick actions for this date",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    LuminaGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            haptics.buttonPress()
                            onSelectDate(targetDate.toString())
                            onAddHabitForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.violet)
                            Text("Create Task / Habit for this date", color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        LuminaGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                haptics.buttonPress()
                                onSelectDate(today.toString())
                                longPressedDate = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.inkSecondary)
                                Text("Jump to Today", color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text("Close", color = palette.violet)
                }
            }
        )
    }
}

@Composable
private fun LuminaInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    onJumpToCalendar: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    var weeklyScope by rememberSaveable { mutableStateOf(true) }

    val periodDays = if (weeklyScope) 7 else 30
    val periodStart = remember(today, periodDays) { today.minusDays(periodDays.toLong() - 1) }
    val prevStart = remember(periodStart, periodDays) { periodStart.minusDays(periodDays.toLong()) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val currentSummary = remember(activeHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, periodStart, today, today)
    }
    val previousSummary = remember(activeHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate = currentSummary.ratePercent ?: 0
    val rateDelta = currentRate - (previousSummary.ratePercent ?: 0)

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val bestStreak = remember(activeHabits, logsByHabit, today) {
        activeHabits.maxOfOrNull { h -> StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak } ?: 0
    }
    val periodFocusMinutes = remember(focusSessions, periodStart, today) {
        val startIso = periodStart.toString()
        val endIso = today.toString()
        focusSessions
            .filter { it.dateIso in startIso..endIso }
            .sumOf { (it.elapsedSeconds / 60).coerceAtLeast(if (it.completed) 1 else 0) }
    }
    val energyScore = remember(activeHabits, allLogs, periodStart, today, settings.scoreWeights, currentSummary) {
        ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = activeHabits,
            logs = allLogs,
            tasks = emptyList(),
            journalEntries = emptyList(),
            trackerLogs = emptyList(),
            weights = settings.scoreWeights,
            today = today
        ).totalScore ?: currentRate
    }

    val trendPoints = remember(activeHabits, allLogs, weeklyScope, today) {
        if (weeklyScope) {
            (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val rate = ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, d, d, today).ratePercent ?: 0
                d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() } to rate
            }
        } else {
            (3 downTo 0).map { w ->
                val end = today.minusDays((w * 7).toLong())
                val start = end.minusDays(6)
                val rate = ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, start, end, today).ratePercent ?: 0
                "W${4 - w}" to rate
            }
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "General" } }.map { (cat, list) ->
            val rate = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent ?: 0
            Triple(cat, list.first(), rate)
        }.sortedByDescending { it.third }.take(4)
    }

    val habitPerformances = remember(activeHabits, logsByHabit, today) {
        activeHabits.map { h ->
            h to StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today)
        }.sortedByDescending { it.second.completionRatePercent }
    }
    val mostConsistent = habitPerformances.firstOrNull()
    val needsAttention = habitPerformances.lastOrNull()?.takeIf { habitPerformances.size > 1 && it.second.completionRatePercent < 80 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Discover your patterns, track your progress, and fuel your growth.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Weekly | Monthly Segmented Bar + Calendar shortcut (matches 1165.png)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(modifier = Modifier.weight(1f), cornerRadius = 999.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(true to "Weekly", false to "Monthly").forEach { (isWeekly, label) ->
                            val sel = weeklyScope == isWeekly
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) palette.violet else Color.Transparent)
                                    .clickable {
                                        haptics.segmentSwitch()
                                        weeklyScope = isWeekly
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (sel) Color.White else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
                LuminaCircleIconBtn(Icons.Outlined.CalendarToday, onClick = onJumpToCalendar)
            }
        }

        // Top Bento Stats (Ring + 2x2 Grid)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(
                    modifier = Modifier.weight(0.92f).height(166.dp),
                    cornerRadius = 22.dp
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val hasPeriodData = currentSummary.scheduledCount > 0
                        LuminaProgressRing(
                            progress = if (hasPeriodData) currentRate / 100f else 0f,
                            percentText = if (hasPeriodData) "$currentRate%" else "No Data",
                            subtitleText = if (hasPeriodData) "Completion" else "No tasks",
                            deltaText = if (hasPeriodData) {
                                if (rateDelta >= 0) "↑ +$rateDelta%" else "↓ $rateDelta%"
                            } else null,
                            ringSize = 124.dp,
                            strokeWidth = 11.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1.28f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.LocalFireDepartment,
                            tint = palette.orange,
                            bg = palette.peachSoft,
                            value = "$bestStreak days",
                            label = "Current Streak"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Bolt,
                            tint = palette.sky,
                            bg = Color(0xFFE0F2FE),
                            value = "$periodFocusMinutes min",
                            label = "Focus Minutes"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Check,
                            tint = palette.violet,
                            bg = palette.violetSoft,
                            value = "${currentSummary.completedCount}",
                            label = "Total Completed"
                        )
                        LuminaInsightsMiniStat(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Spa,
                            tint = palette.emerald,
                            bg = palette.emeraldSoft,
                            value = "$energyScore/100",
                            label = "Energy Score"
                        )
                    }
                }
            }
        }

        // Completion Trend Line Chart (matches 1165.png)
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Completion Trend",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (weeklyScope) "This Week" else "Last 4 Weeks",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.emeraldSoft
                        ) {
                            Text(
                                text = if (rateDelta >= 0) "↑ +$rateDelta% vs. prev" else "↓ $rateDelta% vs. prev",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (rateDelta >= 0) palette.emerald else palette.orange,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LuminaCompletionTrendChart(
                        points = trendPoints,
                        modifier = Modifier.fillMaxWidth().height(148.dp)
                    )
                }
            }
        }

        // Habit Categories + Consistency Heatmap Row (equal height)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminaGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    cornerRadius = 20.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Habit Categories",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Completion Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                        if (categoryRates.isEmpty()) {
                            Text("Add habits to see category rates.", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        } else {
                            categoryRates.forEach { (cat, sampleHabit, rate) ->
                                val vis = luminaHabitVisual(sampleHabit.iconKey, sampleHabit.colorKey)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(vis.icon, contentDescription = null, tint = vis.tint, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = cat.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.width(56.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.violetSoft)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((rate / 100f).coerceAtLeast(0.06f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(palette.violet)
                                        )
                                    }
                                    Text(
                                        text = "$rate%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                        color = palette.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                LuminaGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    cornerRadius = 20.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Consistency",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Your habit activity by day",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                        LuminaConsistencyHeatmap(
                            activeHabits = activeHabits,
                            allLogs = allLogs,
                            today = today
                        )
                    }
                }
            }
        }

        // Smart Insights Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Smart Insights",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LuminaGlassCard(
                        modifier = Modifier.width(172.dp),
                        cornerRadius = 18.dp,
                        tint = palette.emeraldSoft,
                        borderColor = palette.emerald.copy(alpha = 0.25f),
                        onClick = { mostConsistent?.first?.let { onOpenHabitDetail(it.id) } }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Most consistent", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(
                                text = mostConsistent?.first?.name ?: "Build your first habit",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.emerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mostConsistent?.let { "${it.second.completionRatePercent}% completion rate" } ?: "Start tracking today",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.width(172.dp),
                        cornerRadius = 18.dp,
                        tint = palette.violetSoft.copy(alpha = 0.7f),
                        borderColor = palette.violet.copy(alpha = 0.22f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Focus momentum", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(
                                text = "$periodFocusMinutes minutes",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.violet
                            )
                            Text(
                                text = "${focusSessions.size} total deep sessions logged",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    LuminaGlassCard(
                        modifier = Modifier.width(172.dp),
                        cornerRadius = 18.dp,
                        tint = palette.peachSoft,
                        borderColor = palette.orange.copy(alpha = 0.25f),
                        onClick = { needsAttention?.first?.let { onOpenHabitDetail(it.id) } }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Needs attention", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(
                                text = needsAttention?.first?.name ?: "All steady!",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.orange,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = needsAttention?.let { "At ${it.second.completionRatePercent}% — try an easier target" } ?: "No lagging habits right now",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
        }

        // Insights Summary Card with Mountain Summit Flag Art (matches 1165.png)
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    LuminaMiniMountainFlagArt(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .width(120.dp)
                            .height(74.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Insights Summary",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = if (currentRate >= 70) "You're building strong, consistent habits!" else "Small daily steps build lasting momentum.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.violet
                        )
                        Text(
                            text = "Completion rate is $currentRate% (${if (rateDelta >= 0) "+$rateDelta%" else "$rateDelta%"} vs previous period) with $periodFocusMinutes focus minutes.",
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        item(key = "lumina_widgets_insights") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.INSIGHTS,
                sectionTitle = "Custom Ui/Widgets"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LuminaFocusTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    focusSessions: List<FocusSessionEntity>,
    onStartOrResumeFocus: (FocusModeType, FocusSessionPhase, Int, Long?, String) -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocus: (Boolean, Boolean) -> Unit,
    onCancelFocus: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    var selectedPresetMin by rememberSaveable { mutableIntStateOf(25) }
    var linkedHabitId by rememberSaveable { mutableStateOf<Long?>(null) }
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(settings.activeFocusRunning) {
        while (settings.activeFocusRunning) {
            tickMs = System.currentTimeMillis()
            delay(500L)
        }
    }

    val isRunning = settings.activeFocusRunning
    val plannedSeconds = if (isRunning || settings.activeFocusAccumulatedMs > 0L) {
        settings.activeFocusPlannedSeconds.coerceAtLeast(60)
    } else {
        selectedPresetMin * 60
    }
    val elapsedMs = FocusTimerEngine.computeElapsedMillis(
        isRunning = isRunning,
        startEpochMs = settings.activeFocusStartEpochMs,
        accumulatedMs = settings.activeFocusAccumulatedMs,
        nowEpochMs = tickMs
    )
    val remainingSec = FocusTimerEngine.computeRemainingSeconds(
        mode = FocusModeType.POMODORO,
        plannedSeconds = plannedSeconds,
        elapsedMillis = elapsedMs
    )
    val progress = ((plannedSeconds - remainingSec).toFloat() / plannedSeconds.toFloat()).coerceIn(0f, 1f)
    val todayIso = remember { LocalDate.now().toString() }
    val todayFocusMin = remember(focusSessions, todayIso) {
        focusSessions.filter { it.dateIso == todayIso }.sumOf { (it.elapsedSeconds / 60).coerceAtLeast(if (it.completed) 1 else 0) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Focus",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Block distractions and build deep daily momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Preset Pills
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15 to "Sprint 15m", 25 to "Pomodoro 25m", 50 to "Deep 50m").forEach { (mins, label) ->
                    val sel = selectedPresetMin == mins && !isRunning && settings.activeFocusAccumulatedMs == 0L
                    Surface(
                        modifier = Modifier.weight(1f).clickable(enabled = !isRunning) {
                            haptics.segmentSwitch()
                            selectedPresetMin = mins
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) palette.violet else palette.cardBg,
                        border = BorderStroke(1.dp, if (sel) palette.violet else palette.cardBorder)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) Color.White else palette.inkPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Central Focus Ring
        item {
            LuminaGlassCard(cornerRadius = 26.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LuminaProgressRing(
                        progress = if (isRunning || settings.activeFocusAccumulatedMs > 0L) progress else 0.85f,
                        percentText = FocusTimerEngine.formatMmSs(remainingSec),
                        subtitleText = if (isRunning) "Focusing now" else "Ready",
                        ringSize = 186.dp,
                        strokeWidth = 14.dp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF5B5CE6))))
                                .clickable {
                                    haptics.buttonPress()
                                    if (isRunning) {
                                        onPauseFocus()
                                    } else {
                                        val linkedName = activeHabits.firstOrNull { it.id == linkedHabitId }?.name ?: "Focus"
                                        onStartOrResumeFocus(
                                            FocusModeType.POMODORO,
                                            FocusSessionPhase.WORK,
                                            plannedSeconds,
                                            linkedHabitId,
                                            linkedName
                                        )
                                    }
                                }
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isRunning) "Pause" else if (settings.activeFocusAccumulatedMs > 0L) "Resume" else "Start Focus",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        if (isRunning || settings.activeFocusAccumulatedMs > 0L) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.emeraldSoft,
                                border = BorderStroke(1.dp, palette.emerald.copy(alpha = 0.35f)),
                                modifier = Modifier.clickable {
                                    haptics.saveSuccess()
                                    onFinishFocus(true, true)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.emerald, modifier = Modifier.size(18.dp))
                                    Text("Finish", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.emerald)
                                }
                            }

                            LuminaCircleIconBtn(Icons.Outlined.Refresh) {
                                haptics.buttonPress()
                                onCancelFocus()
                            }
                        }
                    }
                }
            }
        }

        // Optional Habit Link
        if (activeHabits.isNotEmpty()) {
            item {
                LuminaGlassCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Link to a Habit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeHabits.take(6).forEach { h ->
                                val sel = linkedHabitId == h.id
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (sel) palette.violet else palette.cardSoft,
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        linkedHabitId = if (sel) null else h.id
                                    }
                                ) {
                                    Text(
                                        text = h.name,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) Color.White else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LuminaGlassCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(palette.violetSoft), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.violet, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text("Focused Today", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${focusSessions.size} lifetime sessions", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    Text(
                        text = "$todayFocusMin min",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.violet
                    )
                }
            }
        }

        item(key = "lumina_widgets_tasks") {
            UniversalWidgetSectionSlot(
                screenScope = WidgetScreenScope.TASKS,
                sectionTitle = "Custom Ui/Widgets"
            )
        }
    }
}

@Composable
private fun LuminaProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    goals: List<GoalWithMilestones>,
    focusSessions: List<FocusSessionEntity>,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current

    var showNameDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }
    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) { AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath) }
        } else null
    }

    val luminaPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onEnsureRemindersEnabled()
        } else {
            Toast.makeText(context, "Notification permission is off", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = LocalLuminaBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LuminaGlassCard(cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(palette.violetSoft)
                            .border(2.dp, palette.violet.copy(alpha = 0.45f), CircleShape)
                            .clickable { luminaPhotoController.openActionMenu() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap!!.asImageBitmap(),
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.violet, modifier = Modifier.size(38.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = settings.userName.ifBlank { "Tap to set your name" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "${activeHabits.size} habits · ${goals.size} goals · ${focusSessions.size} focus sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }

                    LuminaCircleIconBtn(Icons.Outlined.Edit) { showNameDialog = true }
                }
            }
        }

        // Lumina Theme & Notifications Toggles
        item {
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = palette.violet
                            )
                            Column {
                                Text("Lumina Theme", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text(if (palette.isDark) "Twilight Dark" else "Pastel Sunrise Light", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = {
                                haptics.segmentSwitch()
                                onUpdateSettings { s -> s.withUnifiedDarkMode(it) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Habit Reminders", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Daily notification nudges", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.segmentSwitch()
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationChannels.hasPostNotificationsPermission(context)
                                    ) {
                                        AppLockManager.suppressNextRelockForSystemActivity()
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onEnsureRemindersEnabled()
                                    }
                                } else {
                                    onUpdateSettings { s -> s.copy(notificationsEnabled = false) }
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Sound Effects", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("UI clicks, check-offs & celebration cues", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Widgets, contentDescription = null, tint = palette.violet)
                            Column {
                                Text("Custom Ui/Widgets", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                Text("Customizable in-app widgets on every tab", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.universalWidgetsEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { s -> s.copy(universalWidgetsEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                }
            }
        }

        // Launcher Home Screen Widgets
        item {
            val launcherThemeChoices = remember {
                listOf(
                    "FOLLOW_APP" to "Follow App",
                    "CLASSIC" to "Classic",
                    "VERTEX" to "Vertex",
                    "OBSIDIAN" to "Obsidian",
                    "NEON" to "Neon",
                    "LUMINA" to "Lumina"
                )
            }
            val launcherWidgets = remember {
                listOf(
                    "Habit Checklist" to HabitChecklistWidgetReceiver::class.java,
                    "Daily Progress" to DailyProgressWidgetReceiver::class.java,
                    "Top Priorities" to TopPrioritiesWidgetReceiver::class.java,
                    "Quick Focus" to QuickFocusWidgetReceiver::class.java
                )
            }
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Launcher Home Screen Widgets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        launcherThemeChoices.forEach { (key, label) ->
                            val selected = settings.launcherWidgetTheme.equals(key, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) palette.violet else palette.cardSoft,
                                border = BorderStroke(1.dp, if (selected) palette.violet else palette.cardBorder),
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.copy(launcherWidgetTheme = key) }
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) Color.White else palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    launcherWidgets.forEach { (title, receiverCls) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(title, style = MaterialTheme.typography.bodySmall, color = palette.inkPrimary)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.violetSoft,
                                border = BorderStroke(1.dp, palette.violet.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    val mgr = AppWidgetManager.getInstance(context)
                                    val pinned = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr.isRequestPinAppWidgetSupported) {
                                        mgr.requestPinAppWidget(ComponentName(context, receiverCls), null, null)
                                    } else false
                                    if (!pinned) {
                                        Toast.makeText(context, "Long-press home screen -> Widgets -> Executing", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.violet, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // Hub Links
        item {
            LuminaGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    LuminaNavListRow(Icons.Outlined.TrackChanges, "Goals & Milestones", "${goals.size} active", onOpenGoals)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Book, "Journal & Reflections", "Daily entries", onOpenJournal)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.AutoAwesome, "Habit Templates", "Starter routines", onOpenTemplates)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.NotificationsActive, "Notification Preferences", "Quiet hours & timing", onOpenNotifications)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Palette, "Appearance & Special Editions", "Switch editions", onOpenAppearanceStudio)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Backup, "Backup & Restore", "Export or import data", onOpenBackup)
                    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 14.dp))
                    LuminaNavListRow(Icons.Outlined.Settings, "All Settings", "System & typography", onOpenSettings)
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = palette.cardBg,
            title = { Text("Your Display Name", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings { it.copy(userName = draftName.trim()) }
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.violet)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun LuminaCircleIconBtn(icon: ImageVector, onClick: () -> Unit) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(palette.cardSoft)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable {
                haptics.buttonPress()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LuminaSegmentedProgressDots(
    fraction: Float,
    accentColor: Color,
    segments: Int
) {
    val palette = LocalLuminaColors.current
    val filled = (fraction.coerceIn(0f, 1f) * segments).toInt()
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(segments) { idx ->
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (idx < filled) accentColor else palette.violetSoft)
            )
        }
    }
}

@Composable
private fun LuminaCalendarStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier, cornerRadius = 16.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp),
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                color = palette.inkSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun LuminaInsightsMiniStat(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    value: String,
    label: String
) {
    val palette = LocalLuminaColors.current
    LuminaGlassCard(modifier = modifier.height(79.dp), cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LuminaMiniSparkline(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val pad = 4.dp.toPx()
        val coords = points.mapIndexed { idx, p ->
            val x = pad + (w - pad * 2) * (idx.toFloat() / (points.size - 1).toFloat())
            val y = h - pad - (h - pad * 2) * p.coerceIn(0f, 1f)
            Offset(x, y)
        }
        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val midX = (prev.x + cur.x) / 2f
                cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, h)
            lineTo(coords.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = coords.last())
        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = coords.last())
    }
}

@Composable
private fun LuminaCompletionTrendChart(
    points: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val palette = LocalLuminaColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 6.dp, start = 12.dp, end = 12.dp)) {
                if (points.size < 2) return@Canvas
                val w = size.width
                val h = size.height

                // Horizontal faint guide lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = h * frac
                    drawLine(
                        color = palette.divider,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, (_, pct) ->
                    val x = w * (idx.toFloat() / (points.size - 1).toFloat())
                    val y = h - h * (pct.coerceIn(0, 100) / 100f)
                    Offset(x, y)
                }
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val cur = coords[i]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }
                val area = Path().apply {
                    addPath(path)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(listOf(palette.violet.copy(alpha = 0.25f), Color.Transparent))
                )
                drawPath(
                    path = path,
                    color = palette.violet,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                coords.forEach { c ->
                    drawCircle(color = palette.violet, radius = 4.dp.toPx(), center = c)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = c)
                }
            }

            // Percentage labels across top
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val maxPct = points.maxOfOrNull { it.second } ?: 0
                points.forEach { (_, pct) ->
                    val isPeak = pct == maxPct && maxPct > 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPeak) palette.violet else Color.Transparent
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = if (isPeak) Color.White else palette.inkSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, (label, _) ->
                val isLast = idx == points.lastIndex
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLast) palette.violet else Color.Transparent
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.5.sp
                        ),
                        color = if (isLast) Color.White else palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LuminaConsistencyHeatmap(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    today: LocalDate
) {
    val palette = LocalLuminaColors.current
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 5) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0 until 7) {
                    val offset = (4 - row) * 7 + (6 - col)
                    val date = today.minusDays(offset.toLong())
                    val iso = date.toString()
                    val dLogs = (logsByDate[iso] ?: emptyList()).associateBy { it.habitId }
                    val dSched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, date) }
                    val rate = if (dSched.isEmpty()) 0f
                    else dSched.count { h ->
                        HabitScheduleEngine.resolveDayState(h, date, dLogs[h.id], today) == HabitDayState.COMPLETED
                    }.toFloat() / dSched.size.toFloat()

                    val cellColor = when {
                        rate >= 0.8f -> palette.violet
                        rate >= 0.5f -> palette.violet.copy(alpha = 0.55f)
                        rate > 0f -> palette.violet.copy(alpha = 0.26f)
                        else -> palette.violetSoft
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Low", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(palette.violetSoft, palette.violet.copy(alpha = 0.28f), palette.violet.copy(alpha = 0.58f), palette.violet).forEach { c ->
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
                }
            }
            Text("High", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.inkMuted)
        }
    }
}

@Composable
private fun LuminaNavListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalLuminaColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(palette.violetSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.violet, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
            }
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
    }
}

package com.evorez.executing.ui.screens.obsidian

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.CheckboxColors
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.evorez.executing.data.preferences.withUnifiedDarkMode
import com.evorez.executing.ui.navigation.EditionFloatingPillShell
import com.evorez.executing.ui.theme.ExecutingTheme
import com.evorez.executing.ui.theme.LocalAppSettings
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.domain.engine.ExecutionStatsCalculator
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.engine.StreakCalculator
import com.evorez.executing.domain.engine.formatTime12Hour
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.FontChoice
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.HabitType
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.platform.haptics.LocalExecutingHaptics
import com.evorez.executing.platform.notifications.NotificationChannels
import com.evorez.executing.platform.security.AppLockManager
import com.evorez.executing.ui.components.AvatarImageHelper
import com.evorez.executing.ui.components.CalendarCompletionStatus
import com.evorez.executing.ui.components.CalendarDayCellVisual
import com.evorez.executing.ui.components.HabitRhythmPulsePill
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.domain.model.WidgetScreenScope
import com.evorez.executing.ui.components.UniversalCalendarStyle
import com.evorez.executing.ui.components.UniversalExpandableCalendar
import com.evorez.executing.ui.components.executingTopSafePadding
import com.evorez.executing.ui.components.rememberUniversalCalendarController
import com.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import com.evorez.executing.ui.widgets.HomeNativeSection
import com.evorez.executing.ui.widgets.UniversalHomeFeedLazyColumn
import com.evorez.executing.ui.widgets.UniversalWidgetSectionSlot
import com.evorez.executing.widget.DailyProgressWidgetReceiver
import com.evorez.executing.widget.HabitChecklistWidgetReceiver
import com.evorez.executing.widget.QuickFocusWidgetReceiver
import com.evorez.executing.widget.TopPrioritiesWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private enum class ObsidianSettingsPage {
    MAIN,
    APPEARANCE,
    ACCENT_COLOR,
    TYPOGRAPHY,
    DESIGN_EDITION,
    NOTIFICATIONS,
    REMINDERS,
    WIDGETS,
    DATA_BACKUP,
    PRIVACY_SECURITY,
    APP_PREFERENCES
}

private enum class ObsidianHabitFilter(val label: String) {
    TODAY("Today"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ALL("All")
}

private enum class ObsidianInsightTab(val label: String) {
    OVERVIEW("Overview"),
    TRENDS("Trends"),
    PATTERNS("Patterns")
}

private enum class ObsidianFocusMode(val label: String, val subtitle: String) {
    FOCUS("Focus", "Deep Focus"),
    SHORT_BREAK("Short Break", "Short Break"),
    LONG_BREAK("Long Break", "Long Break")
}

@Composable
fun ObsidianEditionRoot(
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
    onOpenBackup: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenAppearanceStudio: () -> Unit = {}
) {
    val resolved = ExecutingTheme.resolved
    val palette = remember(
        resolved.isDark,
        settings.obsidianAmoledBlack,
        settings.baseAppearance,
        settings.obsidianAccentHex,
        resolved.accentIntensity,
        resolved.effectiveGlassIntensity
    ) {
        obsidianColorsFor(
            isDark = resolved.isDark,
            amoledBlack = settings.obsidianAmoledBlack || settings.baseAppearance == BaseAppearance.AMOLED,
            accentHex = settings.obsidianAccentHex,
            accentIntensity = resolved.accentIntensity,
            glassIntensity = resolved.effectiveGlassIntensity
        )
    }

    var selectedTab by rememberSaveable { mutableStateOf(ObsidianTab.HOME) }
    var settingsPage by rememberSaveable { mutableStateOf(ObsidianSettingsPage.MAIN) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    // Focus timer state preserved across tab switches
    var focusMode by rememberSaveable { mutableStateOf(ObsidianFocusMode.FOCUS) }
    var focusRunning by rememberSaveable { mutableStateOf(false) }
    var remainingSeconds by rememberSaveable {
        mutableIntStateOf(settings.defaultPomodoroWorkMin * 60)
    }
    var sessionsCompletedToday by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(focusRunning, focusMode) {
        while (focusRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds <= 0) {
                focusRunning = false
                if (focusMode == ObsidianFocusMode.FOCUS) {
                    sessionsCompletedToday++
                }
            }
        }
    }

    BackHandler(enabled = selectedTab == ObsidianTab.SETTINGS && settingsPage != ObsidianSettingsPage.MAIN) {
        settingsPage = ObsidianSettingsPage.MAIN
    }

    BackHandler(
        enabled = selectedTab != ObsidianTab.HOME &&
            !(selectedTab == ObsidianTab.SETTINGS && settingsPage != ObsidianSettingsPage.MAIN)
    ) {
        selectedTab = ObsidianTab.HOME
    }

    val currentSettings = ExecutingTheme.settings
    val effectiveObsidianSettings = remember(currentSettings, selectedTab) {
        if (selectedTab == ObsidianTab.SETTINGS) {
            currentSettings.copy(autoHideNavOnScroll = false)
        } else {
            currentSettings
        }
    }

    CompositionLocalProvider(
        LocalObsidianColors provides palette,
        LocalAppSettings provides effectiveObsidianSettings
    ) {
        EditionFloatingPillShell(
            showNavBar = true,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.44f else 0.52f),
            resetKey = selectedTab to settingsPage,
            navBarContent = { onInteractionChanged ->
                ObsidianBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        if (tab == ObsidianTab.SETTINGS) {
                            settingsPage = ObsidianSettingsPage.MAIN
                        }
                    },
                    hostedInExternalPill = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            CompositionLocalProvider(LocalExecutingBottomClearance provides bottomClearance) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.canvasBg)
            ) {
                ObsidianBackdropCanvas(backdropStyle = settings.obsidianBackdropStyle)

                when (selectedTab) {
                    ObsidianTab.HOME -> ObsidianHomeTab(
                        settings = settings,
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        selectedDateIso = selectedDateIso,
                        bottomClearance = bottomClearance,
                        onSelectDateIso = { selectedDateIso = it },
                        onToggleHabitOnDate = onToggleHabitOnDate,
                        onOpenNumericLog = onOpenNumericLog,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onEditHabit = {
                            editingHabit = it
                            showCreatorSheet = true
                        },
                        onQuickAdd = {
                            editingHabit = null
                            showCreatorSheet = true
                        },
                        onToggleTheme = {
                            onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                        },
                        onLongPressThemeToggle = onOpenAppearanceStudio,
                        onOpenNotifications = {
                            selectedTab = ObsidianTab.SETTINGS
                            settingsPage = ObsidianSettingsPage.NOTIFICATIONS
                        },
                        onOpenSettings = {
                            selectedTab = ObsidianTab.SETTINGS
                            settingsPage = ObsidianSettingsPage.MAIN
                        }
                    )

                    ObsidianTab.HABITS -> ObsidianHabitsTab(
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        selectedDateIso = selectedDateIso,
                        bottomClearance = bottomClearance,
                        onToggleHabitOnDate = onToggleHabitOnDate,
                        onOpenNumericLog = onOpenNumericLog,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onEditHabit = {
                            editingHabit = it
                            showCreatorSheet = true
                        },
                        onDeleteHabit = onDeleteHabit,
                        onQuickAdd = {
                            editingHabit = null
                            showCreatorSheet = true
                        }
                    )

                    ObsidianTab.INSIGHTS -> ObsidianInsightsTab(
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        bottomClearance = bottomClearance
                    )

                    ObsidianTab.FOCUS -> ObsidianFocusTab(
                        settings = settings,
                        mode = focusMode,
                        isRunning = focusRunning,
                        remainingSeconds = remainingSeconds,
                        sessionsToday = sessionsCompletedToday,
                        bottomClearance = bottomClearance,
                        onSelectMode = { next ->
                            focusMode = next
                            focusRunning = false
                            remainingSeconds = when (next) {
                                ObsidianFocusMode.FOCUS -> settings.defaultPomodoroWorkMin * 60
                                ObsidianFocusMode.SHORT_BREAK -> settings.defaultShortBreakMin * 60
                                ObsidianFocusMode.LONG_BREAK -> settings.defaultLongBreakMin * 60
                            }
                        },
                        onToggleRun = { focusRunning = !focusRunning },
                        onReset = {
                            focusRunning = false
                            remainingSeconds = when (focusMode) {
                                ObsidianFocusMode.FOCUS -> settings.defaultPomodoroWorkMin * 60
                                ObsidianFocusMode.SHORT_BREAK -> settings.defaultShortBreakMin * 60
                                ObsidianFocusMode.LONG_BREAK -> settings.defaultLongBreakMin * 60
                            }
                        },
                        onOpenSettings = {
                            selectedTab = ObsidianTab.SETTINGS
                            settingsPage = ObsidianSettingsPage.MAIN
                        }
                    )

                    ObsidianTab.SETTINGS -> ObsidianSettingsSuite(
                        settings = settings,
                        activeHabits = activeHabits,
                        allLogs = allLogs,
                        page = settingsPage,
                        bottomClearance = bottomClearance,
                        onNavigatePage = { settingsPage = it },
                        onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                        onOpenBackup = onOpenBackup,
                        onUpdateSettings = onUpdateSettings
                    )
                }

                if (showCreatorSheet) {
                    ObsidianTaskCreatorSheet(
                        initial = editingHabit,
                        defaultDateIso = selectedDateIso,
                        onDismiss = {
                            showCreatorSheet = false
                            editingHabit = null
                        },
                        onSave = { habit ->
                            onSaveHabit(habit)
                            if (habit.reminderEnabled) onEnsureRemindersEnabled()
                            showCreatorSheet = false
                            editingHabit = null
                        }
                    )
                }
            }
            }
        }
    }
}

// =============================================================================
// TAB 1: HOME (Command Center, Week Strip, Glowing Ring, 3 Metrics, Next Up)
// =============================================================================

@Composable
private fun ObsidianHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit = {},
    onQuickAdd: () -> Unit,
    onToggleTheme: () -> Unit,
    onLongPressThemeToggle: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val logByHabitAndDate = remember(allLogs) {
        allLogs.associateBy { it.habitId to it.dateIso }
    }

    val scheduledForDate = remember(activeHabits, selectedDate) {
        activeHabits.filter { habit ->
            HabitScheduleEngine.isScheduledOn(habit, selectedDate)
        }
    }

    val completedForDate = remember(scheduledForDate, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        scheduledForDate.count { habit ->
            val log = logByHabitAndDate[habit.id to selectedDateIso]
            HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
        }
    }

    val bestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { habit ->
            StreakCalculator.calculate(habit, allLogs, today).currentStreak
        } ?: 0
    }

    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }

    val completionPct = remember(activeHabits, allLogs, today, hasHistory) {
        if (!hasHistory) null
        else {
            val summary = ExecutionStatsCalculator.summarizeRange(
                habits = activeHabits,
                logs = allLogs,
                startDate = today.minusDays(6),
                endDate = today,
                today = today
            )
            summary.ratePercent
        }
    }

    val totalCompletions = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }

    val nextUpHabit = remember(scheduledForDate, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        scheduledForDate.firstOrNull { habit ->
            HabitScheduleEngine.resolveDayState(
                habit,
                selectedDate,
                logByHabitAndDate[habit.id to selectedDateIso],
                today
            ) != HabitDayState.COMPLETED
        } ?: scheduledForDate.firstOrNull()
    }

    val greetingText = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ObsidianTopBrandBar(
            isDark = palette.isDark,
            onToggleTheme = {
                haptics.buttonPress()
                onToggleTheme()
            },
            onLongPressThemeToggle = onLongPressThemeToggle,
            onOpenNotifications = {
                haptics.buttonPress()
                onOpenNotifications()
            },
            onQuickAdd = {
                haptics.buttonPress()
                onQuickAdd()
            },
            onOpenSettings = onOpenSettings
        )

        val obsCalendarController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
        LaunchedEffect(selectedDate) {
            if (obsCalendarController.selectedDate != selectedDate) {
                obsCalendarController.selectDate(selectedDate)
            }
        }

        val obsidianHomeSections = buildList<HomeNativeSection> {
            add(
                HomeNativeSection(id = "obsidian_greeting", label = "Greeting") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val nameSuffix = settings.userName.trim().takeIf { it.isNotEmpty() }?.let { ", $it" }.orEmpty()
                            Text(
                                text = "$greetingText$nameSuffix",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Small steps. Bigger change.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        HabitRhythmPulsePill(
                            completed = completedForDate,
                            total = scheduledForDate.size,
                            accent = palette.accentBright,
                            surfaceColor = palette.cardBg,
                            borderColor = palette.cardBorder,
                            textColor = palette.inkPrimary
                        )
                    }
                }
            )

            add(
                HomeNativeSection(id = "obsidian_calendar", label = "Calendar") {
                    val obsidianCalStyle = UniversalCalendarStyle(
                        containerBg = palette.cardBg,
                        containerBorder = palette.cardBorder,
                        containerCornerRadius = 18.dp,
                        titleColor = palette.inkPrimary,
                        weekdayColor = palette.inkSecondary,
                        navButtonBg = palette.cardSoft,
                        navButtonIcon = palette.inkPrimary,
                        accent = palette.accentBright,
                        onAccent = Color.White,
                        selectedBg = palette.accentSoft,
                        selectedBorder = palette.accentBright,
                        selectedText = palette.inkPrimary,
                        todayBorder = palette.accentBright.copy(alpha = 0.65f),
                        todayText = palette.accentBright,
                        defaultCellBg = Color.Transparent,
                        defaultCellBorder = Color.Transparent,
                        defaultCellText = palette.inkSecondary,
                        futureMutedText = palette.inkMuted,
                        allDoneBg = palette.accent.copy(alpha = 0.24f),
                        allDoneText = palette.inkPrimary,
                        partialBg = palette.accent.copy(alpha = 0.12f),
                        missedBg = Color.Transparent,
                        plannedBg = palette.cardSoft,
                        primaryDotColor = palette.accentBright,
                        secondaryDotColor = palette.accent,
                        tertiaryDotColor = palette.inkPrimary,
                        cellCornerRadius = 12.dp,
                        cellAspectSquare = false,
                        cellHeight = 38.dp,
                        useShortWeekdayLabels = true
                    )
                    UniversalExpandableCalendar(
                        controller = obsCalendarController,
                        style = obsidianCalStyle,
                        today = today,
                        visualCacheKey = activeHabits to logByHabitAndDate,
                        onDateSelected = { d -> onSelectDateIso(d.toString()) },
                        onDateLongClick = { d ->
                            haptics.buttonPress()
                            longPressedDate = d
                        },
                        dayVisualFor = { d ->
                            val iso = d.toString()
                            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                            val done = sched.count {
                                HabitScheduleEngine.resolveDayState(it, d, logByHabitAndDate[it.id to iso], today) == HabitDayState.COMPLETED
                            }
                            val status = when {
                                sched.isNotEmpty() && done == sched.size -> CalendarCompletionStatus.ALL_DONE
                                done > 0 -> CalendarCompletionStatus.PARTIAL
                                sched.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                                else -> CalendarCompletionStatus.NONE
                            }
                            CalendarDayCellVisual(status = status, hasPrimaryDot = done > 0 || sched.isNotEmpty())
                        }
                    )
                }
            )

            add(
                HomeNativeSection(id = "obsidian_ring", label = "Progress Ring") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ObsidianProgressRing(
                            completed = completedForDate,
                            total = scheduledForDate.size,
                            size = 166.dp
                        )
                    }
                }
            )

            add(
                HomeNativeSection(id = "obsidian_metrics", label = "Metrics") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ObsidianMetricCard(
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconTint = palette.flameOrange,
                            value = bestStreak.toString(),
                            label = "Day Streak",
                            modifier = Modifier.weight(1f)
                        )
                        ObsidianMetricCard(
                            icon = Icons.Outlined.TrackChanges,
                            iconTint = palette.accentBright,
                            value = completionPct?.let { "$it%" } ?: "—",
                            label = "Completion",
                            modifier = Modifier.weight(1f)
                        )
                        ObsidianMetricCard(
                            icon = Icons.Outlined.BarChart,
                            iconTint = palette.accent,
                            value = totalCompletions.toString(),
                            label = "Total",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            )

            if (nextUpHabit != null) {
                add(
                    HomeNativeSection(id = "obsidian_next_up", label = "Next Up") {
                        val isDone = HabitScheduleEngine.resolveDayState(
                            nextUpHabit,
                            selectedDate,
                            logByHabitAndDate[nextUpHabit.id to selectedDateIso],
                            today
                        ) == HabitDayState.COMPLETED
                        ObsidianGlassCard(
                            cornerRadius = 18.dp,
                            onClick = {
                                haptics.habitCheck(!isDone)
                                if (nextUpHabit.type == HabitType.NUMERICAL && selectedDateIso == today.toString()) {
                                    onOpenNumericLog(nextUpHabit)
                                } else {
                                    onToggleHabitOnDate(nextUpHabit, selectedDateIso)
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Next Up",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = palette.inkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.cardSoft)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = obsidianCategoryIcon(nextUpHabit.category),
                                        contentDescription = null,
                                        tint = palette.accentBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = nextUpHabit.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (isDone) palette.inkMuted else palette.inkPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val badge = when {
                                        nextUpHabit.type == HabitType.DURATION -> "${nextUpHabit.targetValue.toInt()} min"
                                        nextUpHabit.reminderTimeMinutes != null -> formatTime12Hour(nextUpHabit.reminderTimeMinutes)
                                        else -> nextUpHabit.scheduleType.name.lowercase().replaceFirstChar { it.uppercase() }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.accentSoft
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.accentBright,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                )
            }

            add(
                HomeNativeSection(id = "obsidian_checklist", label = "Today's Habits") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val dateTitle = if (selectedDate == today) "Today's Habits"
                            else selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                            Text(
                                text = dateTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "$completedForDate / ${scheduledForDate.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright
                            )
                        }

                        if (scheduledForDate.isEmpty()) {
                            ObsidianGlassCard(cornerRadius = 18.dp, onClick = onQuickAdd) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No habits scheduled for this day",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = "Tap + to create a habit or task",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkSecondary
                                    )
                                }
                            }
                        } else {
                            val remainingHabits = scheduledForDate.filter { habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                            }
                            val completedHabits = scheduledForDate.filter { habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                            }

                            if (remainingHabits.isNotEmpty()) {
                                ObsidianGlassCard(cornerRadius = 18.dp) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        remainingHabits.forEachIndexed { idx, habit ->
                                            val hStreak = remember(habit, allLogs, today) {
                                                StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                            }
                                            ObsidianHabitCheckRow(
                                                habit = habit,
                                                done = false,
                                                streakDays = hStreak,
                                                showCard = false,
                                                onToggle = {
                                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                        haptics.buttonPress()
                                                        onOpenNumericLog(habit)
                                                    } else {
                                                        haptics.habitCheck(true)
                                                        onToggleHabitOnDate(habit, selectedDateIso)
                                                    }
                                                },
                                                onOpenDetail = {
                                                    haptics.buttonPress()
                                                    onOpenHabitDetail(habit.id)
                                                },
                                                onEdit = { onEditHabit(habit) }
                                            )
                                            if (idx < remainingHabits.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.cardBorder.copy(alpha = 0.5f),
                                                    modifier = Modifier.padding(horizontal = 14.dp)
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

                                AnimatedVisibility(visible = completedExpanded) {
                                    ObsidianGlassCard(cornerRadius = 18.dp) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            completedHabits.forEachIndexed { idx, habit ->
                                                val hStreak = remember(habit, allLogs, today) {
                                                    StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                                }
                                                ObsidianHabitCheckRow(
                                                    habit = habit,
                                                    done = true,
                                                    streakDays = hStreak,
                                                    showCard = false,
                                                    onToggle = {
                                                        if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                            haptics.buttonPress()
                                                            onOpenNumericLog(habit)
                                                        } else {
                                                            haptics.habitCheck(false)
                                                            onToggleHabitOnDate(habit, selectedDateIso)
                                                        }
                                                    },
                                                    onOpenDetail = {
                                                        haptics.buttonPress()
                                                        onOpenHabitDetail(habit.id)
                                                    },
                                                    onEdit = { onEditHabit(habit) }
                                                )
                                                if (idx < completedHabits.lastIndex) {
                                                    HorizontalDivider(
                                                        color = palette.cardBorder.copy(alpha = 0.5f),
                                                        modifier = Modifier.padding(horizontal = 14.dp)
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

        UniversalHomeFeedLazyColumn(
            nativeSections = obsidianHomeSections,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomClearance),
            verticalSpacing = 16.dp,
            sectionTitle = "Custom Ui/Widgets"
        )
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = targetDate.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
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
                    ObsidianGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            haptics.buttonPress()
                            onSelectDateIso(targetDate.toString())
                            onQuickAdd()
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accentBright)
                            Text("Create Task / Habit for this date", color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        ObsidianGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                haptics.buttonPress()
                                onSelectDateIso(today.toString())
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
                    Text("Close", color = palette.accentBright)
                }
            }
        )
    }
}

@Composable
private fun ObsidianMetricCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalObsidianColors.current
    ObsidianGlassCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ObsidianHabitCheckRow(
    habit: HabitEntity,
    done: Boolean,
    streakDays: Int = 0,
    showCard: Boolean = true,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit = {}
) {
    if (showCard) {
        ObsidianGlassCard(cornerRadius = 16.dp, highlighted = done) {
            ObsidianHabitCheckRowContent(
                habit = habit,
                done = done,
                streakDays = streakDays,
                onToggle = onToggle,
                onOpenDetail = onOpenDetail,
                onEdit = onEdit
            )
        }
    } else {
        ObsidianHabitCheckRowContent(
            habit = habit,
            done = done,
            streakDays = streakDays,
            onToggle = onToggle,
            onOpenDetail = onOpenDetail,
            onEdit = onEdit
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ObsidianHabitCheckRowContent(
    habit: HabitEntity,
    done: Boolean,
    streakDays: Int = 0,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit = {}
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = {
                    haptics.buttonPress()
                    onEdit()
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.cardSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = obsidianCategoryIcon(habit.category),
                contentDescription = null,
                tint = if (done) palette.accentBright else palette.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (done) palette.inkMuted else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                if (habit.type == HabitType.DURATION) append("${habit.targetValue.toInt()} min")
                else if (habit.type == HabitType.NUMERICAL) append("Goal ${habit.targetValue.toInt()} ${habit.unit}".trim())
                else append(habit.category)
                if (habit.scheduleType == ScheduleType.HOURLY) append(" · Every ${habit.intervalDays}h")
                else if (habit.reminderTimeMinutes != null) append(" · ${formatTime12Hour(habit.reminderTimeMinutes)}")
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

            if (streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.flameOrange.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = palette.flameOrange,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${streakDays}d",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = palette.inkPrimary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                .clip(CircleShape)
                .background(if (done) palette.accent else Color.Transparent)
                .border(
                    width = 1.6.dp,
                    color = if (done) palette.accentBright else palette.inkMuted,
                    shape = CircleShape
                )
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Completed",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

// =============================================================================
// TAB 2: HABITS (Filters, Search, Checklist, Weekly Consistency Grid)
// =============================================================================

@Composable
private fun ObsidianHabitsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onQuickAdd: () -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }
    val selectedDate = remember(selectedDateIso) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    var selectedFilter by rememberSaveable { mutableStateOf(ObsidianHabitFilter.TODAY) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showLastWeek by rememberSaveable { mutableStateOf(false) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }

    val logByHabitAndDate = remember(allLogs) {
        allLogs.associateBy { it.habitId to it.dateIso }
    }

    val filteredHabits = remember(activeHabits, selectedFilter, searchQuery, selectedDate) {
        activeHabits.filter { habit ->
            val matchesFilter = when (selectedFilter) {
                ObsidianHabitFilter.TODAY -> HabitScheduleEngine.isScheduledOn(habit, selectedDate)
                ObsidianHabitFilter.WEEKLY -> habit.scheduleType == ScheduleType.WEEKLY_FREQUENCY ||
                    habit.scheduleType == ScheduleType.SELECTED_WEEKDAYS
                ObsidianHabitFilter.MONTHLY -> habit.scheduleType == ScheduleType.MONTHLY_FREQUENCY ||
                    habit.scheduleType == ScheduleType.YEARLY
                ObsidianHabitFilter.ALL -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                habit.name.contains(searchQuery, ignoreCase = true) ||
                habit.category.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val doneCount = remember(filteredHabits, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        filteredHabits.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }

    val consistencyWeekDays = remember(today, showLastWeek) {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks(if (showLastWeek) 1L else 0L)
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Tasks",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ObsidianCircleIconButton(
                    icon = if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = "Search Tasks",
                    onClick = {
                        haptics.buttonPress()
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    }
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable {
                            haptics.buttonPress()
                            onQuickAdd()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add Task", tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
        }

        AnimatedVisibility(visible = searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search tasks or categories...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filter pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObsidianHabitFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder),
                            modifier = Modifier.clickable {
                                haptics.segmentSwitch()
                                selectedFilter = filter
                            }
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color.White else palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (selectedFilter == ObsidianHabitFilter.TODAY) "Today's Tasks" else "${selectedFilter.label} Tasks",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "$doneCount / ${filteredHabits.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentBright
                    )
                }
            }

            if (filteredHabits.isEmpty()) {
                item {
                    ObsidianGlassCard(cornerRadius = 18.dp, onClick = onQuickAdd) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Nothing here yet", style = MaterialTheme.typography.titleSmall, color = palette.inkPrimary)
                            Text("Tap + to build your first Obsidian habit", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        }
                    }
                }
            } else {
                val remainingFiltered = filteredHabits.filter { habit ->
                    val log = logByHabitAndDate[habit.id to selectedDateIso]
                    HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) != HabitDayState.COMPLETED
                }
                val completedFiltered = filteredHabits.filter { habit ->
                    val log = logByHabitAndDate[habit.id to selectedDateIso]
                    HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                }
                if (remainingFiltered.isNotEmpty()) {
                    item {
                        ObsidianGlassCard(cornerRadius = 18.dp) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                remainingFiltered.forEachIndexed { idx, habit ->
                                    val hStreak = remember(habit, allLogs, today) {
                                        StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                    }
                                    ObsidianHabitCheckRow(
                                        habit = habit,
                                        done = false,
                                        streakDays = hStreak,
                                        showCard = false,
                                        onToggle = {
                                            if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                haptics.buttonPress()
                                                onOpenNumericLog(habit)
                                            } else {
                                                haptics.habitCheck(true)
                                                onToggleHabitOnDate(habit, selectedDateIso)
                                            }
                                        },
                                        onOpenDetail = {
                                            haptics.buttonPress()
                                            onOpenHabitDetail(habit.id)
                                        },
                                        onEdit = { onEditHabit(habit) }
                                    )
                                    if (idx < remainingFiltered.lastIndex) {
                                        HorizontalDivider(
                                            color = palette.cardBorder.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (completedFiltered.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    text = "Completed (${completedFiltered.size})",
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
                            AnimatedVisibility(visible = completedExpanded) {
                                ObsidianGlassCard(cornerRadius = 18.dp) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        completedFiltered.forEachIndexed { idx, habit ->
                                            val hStreak = remember(habit, allLogs, today) {
                                                StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                            }
                                            ObsidianHabitCheckRow(
                                                habit = habit,
                                                done = true,
                                                streakDays = hStreak,
                                                showCard = false,
                                                onToggle = {
                                                    if (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION) {
                                                        haptics.buttonPress()
                                                        onOpenNumericLog(habit)
                                                    } else {
                                                        haptics.habitCheck(false)
                                                        onToggleHabitOnDate(habit, selectedDateIso)
                                                    }
                                                },
                                                onOpenDetail = {
                                                    haptics.buttonPress()
                                                    onOpenHabitDetail(habit.id)
                                                },
                                                onEdit = { onEditHabit(habit) }
                                            )
                                            if (idx < completedFiltered.lastIndex) {
                                                HorizontalDivider(
                                                    color = palette.cardBorder.copy(alpha = 0.5f),
                                                    modifier = Modifier.padding(horizontal = 14.dp)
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

            // Bottom Consistency Card
            item {
                ObsidianGlassCard(cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Consistency",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.cardSoft,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.clickable {
                                    haptics.segmentSwitch()
                                    showLastWeek = !showLastWeek
                                }
                            ) {
                                Text(
                                    text = if (showLastWeek) "Last Week" else "This Week",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        val dayFmt = DateTimeFormatter.ofPattern("EEE")
                        val displayHabits = activeHabits.take(3)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (displayHabits.isEmpty()) {
                                Text(
                                    text = "Add habits to visualize weekly consistency.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            } else {
                                displayHabits.forEach { habit ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        consistencyWeekDays.forEach { d ->
                                            val iso = d.toString()
                                            val done = HabitScheduleEngine.resolveDayState(
                                                habit,
                                                d,
                                                logByHabitAndDate[habit.id to iso],
                                                today
                                            ) == HabitDayState.COMPLETED
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(16.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(
                                                        if (done) palette.accentBright else palette.cardSoft
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                consistencyWeekDays.forEach { d ->
                                    Text(
                                        text = d.format(dayFmt),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (d == today) palette.accentBright else palette.inkMuted,
                                        modifier = Modifier.weight(1f),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "obsidian_widgets_tasks") {
                UniversalWidgetSectionSlot(
                    screenScope = WidgetScreenScope.TASKS,
                    sectionTitle = "Tasks Widgets"
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

// =============================================================================
// TAB 3: INSIGHTS (Overview, Trends, Patterns + Bar Chart + Consistency Matrix)
// =============================================================================

@Composable
private fun ObsidianInsightsTab(
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    bottomClearance: Dp = 104.dp
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val today = remember { LocalDate.now() }

    var activeTab by rememberSaveable { mutableStateOf(ObsidianInsightTab.OVERVIEW) }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }

    val weekDays = remember(today, weekOffset) {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusWeeks(weekOffset.toLong())
        (0..6).map { monday.plusDays(it.toLong()) }
    }
    val weekStart = weekDays.first()
    val weekEnd = weekDays.last()

    val logByHabitAndDate = remember(allLogs) {
        allLogs.associateBy { it.habitId to it.dateIso }
    }

    val dailyRates = remember(activeHabits, allLogs, weekDays, today) {
        weekDays.map { d ->
            if (d.isAfter(today)) 0f
            else {
                val scheduled = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                if (scheduled.isEmpty()) 0f
                else {
                    val done = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, logByHabitAndDate[it.id to d.toString()], today) == HabitDayState.COMPLETED
                    }
                    (done.toFloat() / scheduled.size.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }

    val bestStreak = remember(activeHabits, allLogs, today) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today).currentStreak } ?: 0
    }

    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }

    val weekSummary = remember(activeHabits, allLogs, weekStart, weekEnd, today) {
        ExecutionStatsCalculator.summarizeRange(
            habits = activeHabits,
            logs = allLogs,
            startDate = weekStart,
            endDate = minOf(weekEnd, today),
            today = today
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Segmented Tabs: Overview | Trends | Patterns
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObsidianInsightTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    haptics.segmentSwitch()
                                    activeTab = tab
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color.White else palette.inkSecondary,
                                modifier = Modifier.padding(vertical = 9.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Week navigator + Bar Chart
            item {
                val rangeFmt = DateTimeFormatter.ofPattern("MMM d")
                ObsidianGlassCard(cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (weekOffset == 0) "This Week" else "Week View",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "${weekStart.format(rangeFmt)} - ${weekEnd.format(rangeFmt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ObsidianCircleIconButton(
                                    icon = Icons.Outlined.ChevronLeft,
                                    contentDescription = "Previous Week",
                                    onClick = {
                                        haptics.buttonPress()
                                        weekOffset--
                                    },
                                    size = 30.dp
                                )
                                ObsidianCircleIconButton(
                                    icon = Icons.Outlined.ChevronRight,
                                    contentDescription = "Next Week",
                                    onClick = {
                                        haptics.buttonPress()
                                        if (weekOffset < 0) weekOffset++
                                    },
                                    size = 30.dp
                                )
                            }
                        }

                        // Vertical Bar Chart (0%, 25%, 50%, 75%, 100%)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("100%", "75%", "50%", "25%", "0%").forEach { lbl ->
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.inkMuted
                                    )
                                }
                            }
                            val dayFmt = DateTimeFormatter.ofPattern("EEE")
                            weekDays.forEachIndexed { idx, d ->
                                val rate = dailyRates[idx]
                                val isHighlight = d == today
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        val barFraction = rate.coerceAtLeast(0.08f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(barFraction)
                                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                                .background(
                                                    if (isHighlight) {
                                                        Brush.verticalGradient(listOf(palette.accentBright, palette.accent))
                                                    } else if (rate > 0f) {
                                                        Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.65f), palette.accentDeep))
                                                    } else {
                                                        Brush.verticalGradient(listOf(palette.cardSoft, palette.cardSoft))
                                                    }
                                                )
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = d.format(dayFmt),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isHighlight) palette.accentBright else palette.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3 Metric Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ObsidianMetricCard(
                        icon = Icons.Outlined.LocalFireDepartment,
                        iconTint = palette.flameOrange,
                        value = bestStreak.toString(),
                        label = "Day Streak",
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianMetricCard(
                        icon = Icons.Outlined.TrackChanges,
                        iconTint = palette.accentBright,
                        value = if (hasHistory && weekSummary.ratePercent != null) "${weekSummary.ratePercent}%" else "—",
                        label = "Completion",
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianMetricCard(
                        icon = Icons.Outlined.BarChart,
                        iconTint = palette.accent,
                        value = weekSummary.completedCount.toString(),
                        label = "Completions",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeTab) {
                ObsidianInsightTab.OVERVIEW -> {
                    item {
                        ObsidianGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Habit Consistency",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                if (activeHabits.isEmpty()) {
                                    Text(
                                        text = "Add habits to track daily consistency matrix.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkSecondary
                                    )
                                } else {
                                    activeHabits.take(6).forEach { habit ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = obsidianGoalTitle(habit.name, 12),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.inkSecondary,
                                                modifier = Modifier.width(86.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                weekDays.forEach { d ->
                                                    val done = HabitScheduleEngine.resolveDayState(
                                                        habit,
                                                        d,
                                                        logByHabitAndDate[habit.id to d.toString()],
                                                        today
                                                    ) == HabitDayState.COMPLETED
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(18.dp)
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(
                                                                if (done) palette.accentBright else palette.cardSoft
                                                            )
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

                ObsidianInsightTab.TRENDS -> {
                    item {
                        ObsidianGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Habit Momentum",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                activeHabits.forEach { habit ->
                                    val streak = StreakCalculator.calculate(habit, allLogs, today).currentStreak
                                    val hSummary = ExecutionStatsCalculator.summarizeRange(
                                        habits = listOf(habit),
                                        logs = allLogs,
                                        startDate = today.minusDays(29),
                                        endDate = today,
                                        today = today
                                    )
                                    val sufficient = ExecutionStatsCalculator.hasSufficientHistory(habit, allLogs, today)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(habit.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                            Text("${streak}d streak · 30d window", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                                        }
                                        Text(
                                            text = if (sufficient && hSummary.ratePercent != null) "${hSummary.ratePercent}%" else "< 4 days",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (sufficient && hSummary.ratePercent != null) palette.accentBright else palette.inkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ObsidianInsightTab.PATTERNS -> {
                    item {
                        val bestDayIdx = dailyRates.indices.maxByOrNull { dailyRates[it] } ?: 0
                        val bestDayLabel = weekDays[bestDayIdx].format(DateTimeFormatter.ofPattern("EEEE"))
                        val byCategory = activeHabits.groupBy { it.category }
                        ObsidianGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Execution Patterns",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.inkPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Strongest Day", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
                                    Text(bestDayLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
                                }
                                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                                byCategory.forEach { (cat, list) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat, style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                                        Text("${list.size} habit${if (list.size == 1) "" else "s"}", style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "obsidian_widgets_insights") {
                UniversalWidgetSectionSlot(
                    screenScope = WidgetScreenScope.INSIGHTS,
                    sectionTitle = "Insights Widgets"
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

// =============================================================================
// TAB 4: FOCUS (Pomodoro Ring, Focus/Short/Long Break, Today's Focus Sessions)
// =============================================================================

@Composable
private fun ObsidianFocusTab(
    settings: AppSettings,
    mode: ObsidianFocusMode,
    isRunning: Boolean,
    remainingSeconds: Int,
    sessionsToday: Int,
    bottomClearance: Dp = 104.dp,
    onSelectMode: (ObsidianFocusMode) -> Unit,
    onToggleRun: () -> Unit,
    onReset: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current

    val totalSeconds = when (mode) {
        ObsidianFocusMode.FOCUS -> settings.defaultPomodoroWorkMin * 60
        ObsidianFocusMode.SHORT_BREAK -> settings.defaultShortBreakMin * 60
        ObsidianFocusMode.LONG_BREAK -> settings.defaultLongBreakMin * 60
    }.coerceAtLeast(60)
    val progress = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .executingTopSafePadding()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Focus",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
            ObsidianCircleIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Settings",
                onClick = {
                    haptics.buttonPress()
                    onOpenSettings()
                }
            )
        }

        Spacer(Modifier.weight(0.6f))

        // Glowing Circular Timer Ring
        Box(
            modifier = Modifier.size(230.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 12.dp.toPx()
                val pad = stroke / 2f + 6.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
                drawArc(
                    color = palette.cardSoft,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (progress > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(palette.accentDeep, palette.accent, palette.accentBright, palette.accent)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkSecondary
                )
                Text(
                    text = "%02d : %02d".format(mins, secs),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = palette.inkPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .clickable {
                                haptics.buttonPress()
                                onToggleRun()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isRunning) "Pause" else "Start",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    ObsidianCircleIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Reset Timer",
                        onClick = {
                            haptics.buttonPress()
                            onReset()
                        },
                        size = 44.dp
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // Focus / Short Break / Long Break pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ObsidianFocusMode.entries.forEach { m ->
                val selected = m == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptics.segmentSwitch()
                            onSelectMode(m)
                        },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) palette.accent else palette.cardSoft,
                    border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder)
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Color.White else palette.inkSecondary,
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Today's Focus card
        ObsidianGlassCard(cornerRadius = 18.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TrackChanges,
                            contentDescription = null,
                            tint = palette.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Today's Focus",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "$sessionsToday / 4 sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                }
                val sessionRatio = (sessionsToday / 4f).coerceIn(0.06f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.cardSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(sessionRatio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(palette.accent, palette.accentBright)))
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        UniversalWidgetSectionSlot(
            screenScope = WidgetScreenScope.PLAN,
            sectionTitle = "Custom Ui/Widgets"
        )
        Spacer(Modifier.height(bottomClearance))
    }
}

// =============================================================================
// TAB 5: OBSIDIAN SETTINGS SUITE (All 11 screens from 1174.png & 1175.png)
// =============================================================================

@Composable
private fun ObsidianSettingsSuite(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    page: ObsidianSettingsPage,
    bottomClearance: Dp = 104.dp,
    onNavigatePage: (ObsidianSettingsPage) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenBackup: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val haptics = LocalExecutingHaptics.current
    val title = when (page) {
        ObsidianSettingsPage.MAIN -> "Settings"
        ObsidianSettingsPage.APPEARANCE -> "Appearance"
        ObsidianSettingsPage.ACCENT_COLOR -> "Accent Color"
        ObsidianSettingsPage.TYPOGRAPHY -> "Typography"
        ObsidianSettingsPage.DESIGN_EDITION -> "Design Edition"
        ObsidianSettingsPage.NOTIFICATIONS -> "Notifications"
        ObsidianSettingsPage.REMINDERS -> "Reminders"
        ObsidianSettingsPage.WIDGETS -> "Widgets"
        ObsidianSettingsPage.DATA_BACKUP -> "Data & Backup"
        ObsidianSettingsPage.PRIVACY_SECURITY -> "Privacy & Security"
        ObsidianSettingsPage.APP_PREFERENCES -> "App Preferences"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (page != ObsidianSettingsPage.MAIN) {
            ObsidianSubScreenTopBar(
                title = title,
                onBack = {
                    haptics.buttonPress()
                    onNavigatePage(ObsidianSettingsPage.MAIN)
                }
            )
        }
        when (page) {
            ObsidianSettingsPage.MAIN -> ObsidianMainSettingsScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onNavigatePage = onNavigatePage,
                onUpdateSettings = onUpdateSettings
            )
            ObsidianSettingsPage.APPEARANCE -> ObsidianAppearanceScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.ACCENT_COLOR -> ObsidianAccentColorScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.TYPOGRAPHY -> ObsidianTypographyScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.DESIGN_EDITION -> ObsidianDesignEditionScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.NOTIFICATIONS -> ObsidianNotificationsScreen(settings, onEnsureRemindersEnabled, onUpdateSettings)
            ObsidianSettingsPage.REMINDERS -> ObsidianRemindersScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.WIDGETS -> ObsidianWidgetsScreen(
                settings = settings,
                activeHabits = activeHabits,
                allLogs = allLogs,
                onUpdateSettings = onUpdateSettings
            )
            ObsidianSettingsPage.DATA_BACKUP -> ObsidianDataBackupScreen(onOpenBackup)
            ObsidianSettingsPage.PRIVACY_SECURITY -> ObsidianPrivacySecurityScreen(settings, onUpdateSettings)
            ObsidianSettingsPage.APP_PREFERENCES -> ObsidianAppPreferencesScreen(settings, onUpdateSettings)
        }
    }
}

@Composable
private fun ObsidianSubScreenTopBar(title: String, onBack: () -> Unit) {
    val palette = LocalObsidianColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .executingTopSafePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.inkPrimary)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.inkPrimary
        )
    }
}

@Composable
private fun ObsidianMainSettingsScreen(
    settings: AppSettings,
    bottomClearance: Dp = 104.dp,
    onNavigatePage: (ObsidianSettingsPage) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val obsidianPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { saved ->
            onUpdateSettings { it.copy(profilePhotoPath = saved) }
        }
    )

    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

    val itemsList = remember {
        listOf(
            Triple(ObsidianSettingsPage.APPEARANCE, Icons.Outlined.Palette, "Appearance" to "Theme, display & visuals"),
            Triple(ObsidianSettingsPage.ACCENT_COLOR, Icons.Outlined.AutoAwesome, "Accent Color" to "App highlight & brand color"),
            Triple(ObsidianSettingsPage.TYPOGRAPHY, Icons.Outlined.FormatSize, "Typography" to "Fonts, size & text style"),
            Triple(ObsidianSettingsPage.DESIGN_EDITION, Icons.Outlined.Style, "Design Edition" to "UI style & edition"),
            Triple(ObsidianSettingsPage.NOTIFICATIONS, Icons.Outlined.NotificationsActive, "Notifications" to "Alerts, reminders & updates"),
            Triple(ObsidianSettingsPage.REMINDERS, Icons.Outlined.Alarm, "Reminders" to "Habit & task reminders"),
            Triple(ObsidianSettingsPage.WIDGETS, Icons.Outlined.Widgets, "Custom Ui/Widgets & Launcher" to "UI widgets & home screen launcher style"),
            Triple(ObsidianSettingsPage.DATA_BACKUP, Icons.Outlined.Backup, "Data & Backup" to "Keep your data safe and in sync"),
            Triple(ObsidianSettingsPage.PRIVACY_SECURITY, Icons.Outlined.Security, "Privacy & Security" to "Control your data and app access"),
            Triple(ObsidianSettingsPage.APP_PREFERENCES, Icons.Outlined.Tune, "App Preferences" to "General app behavior and experience")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .executingTopSafePadding()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.inkPrimary
                )
                Text(
                    text = "Customize your EXECUTING experience.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary
                )
            }
        }

        // Profile Card
        item {
            ObsidianGlassCard(cornerRadius = 20.dp, onClick = { showEditNameDialog = true }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .border(1.5.dp, palette.accentBright, CircleShape)
                            .clickable { obsidianPhotoController.openActionMenu() },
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
                            val initials = settings.userName.trim().takeIf { it.isNotEmpty() }?.take(1)?.uppercase() ?: "E"
                            Text(initials, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.userName.ifBlank { "EXECUTING Member" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Tap to edit name · Tap avatar for photo",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                }
            }
        }

        // Sound Effects quick card
        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    ObsidianToggleRow(
                        title = "Sound Effects",
                        subtitle = "Crisp UI clicks, check-offs & completion cues",
                        checked = settings.focusSoundEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusSoundEnabled = v) } }
                    )
                }
            }
        }

        // Settings Menu Card
        item {
            ObsidianGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    itemsList.forEachIndexed { idx, (target, icon, labels) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.buttonPress()
                                    onNavigatePage(target)
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(labels.first, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(labels.second, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                        }
                        if (idx < itemsList.lastIndex) {
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEditNameDialog) {
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text("Profile Name") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = draftName.trim()) }
                    showEditNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ObsidianAppearanceScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    var blurIntensity by remember(settings.glassIntensity) { mutableFloatStateOf(settings.glassIntensity) }
    var surfaceElevation by remember { mutableFloatStateOf(0.70f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ObsidianGlassCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ObsidianMountainHeroArt(
                        backdropStyle = settings.obsidianBackdropStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Display & Visuals", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text("Choose how EXECUTING looks and feels.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        item {
            Text("Theme Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Dark" to true, "Light" to false).forEach { (label, darkFlag) ->
                    val selected = ExecutingTheme.resolved.isDark == darkFlag
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.segmentSwitch()
                                onUpdateSettings { it.withUnifiedDarkMode(darkFlag) }
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) palette.accent else palette.cardSoft,
                        border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) Color.White else palette.inkSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        item {
            Text("Background", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "VIOLET_MOUNTAINS" to "Moon Peaks",
                    "DEEP_BLUE" to "Blue Peaks",
                    "VIOLET_NEBULA" to "Nebula"
                ).forEach { (key, label) ->
                    val selected = settings.obsidianBackdropStyle == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(82.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (selected) 2.dp else 1.dp, if (selected) palette.accentBright else palette.cardBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(obsidianBackdropStyle = key) }
                            }
                    ) {
                        ObsidianMountainHeroArt(backdropStyle = key, modifier = Modifier.fillMaxSize())
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ObsidianToggleRow(
                        title = "True Black (AMOLED)",
                        subtitle = "Pure black background for OLED screens",
                        checked = settings.obsidianAmoledBlack,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(obsidianAmoledBlack = it) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Glass Surfaces",
                        subtitle = "Subtle blur and depth effects",
                        checked = settings.glassEffectsEnabled,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(glassEffectsEnabled = it) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Custom Ui/Widgets",
                        subtitle = "Show UI widgets at the bottom of tabs & unlock customization",
                        checked = settings.universalWidgetsEnabled,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(universalWidgetsEnabled = it) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Blur Intensity", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                            Text("${(blurIntensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.accentBright)
                        }
                        Slider(
                            value = blurIntensity,
                            onValueChange = { blurIntensity = it },
                            onValueChangeFinished = {
                                onUpdateSettings { it.copy(glassIntensity = blurIntensity, blurIntensity = blurIntensity) }
                            },
                            colors = SliderDefaults.colors(thumbColor = palette.accentBright, activeTrackColor = palette.accent)
                        )
                    }
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Surface Elevation", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                            Text("${(surfaceElevation * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.accentBright)
                        }
                        Slider(
                            value = surfaceElevation,
                            onValueChange = { surfaceElevation = it },
                            colors = SliderDefaults.colors(thumbColor = palette.accentBright, activeTrackColor = palette.accent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianAccentColorScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    var intensity by remember(settings.accentIntensity) { mutableFloatStateOf(settings.accentIntensity) }
    var applyNav by remember { mutableStateOf(true) }
    var applyButtons by remember { mutableStateOf(true) }
    var applyCharts by remember { mutableStateOf(true) }
    var applyHighlights by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Choose your signature accent.", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
            ) {
                ObsidianMountainHeroArt(backdropStyle = settings.obsidianBackdropStyle, modifier = Modifier.fillMaxSize())
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsidianAccentSwatches.chunked(5).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { hex ->
                            val swatchColor = Color(android.graphics.Color.parseColor(hex))
                            val selected = settings.obsidianAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (selected) Modifier.border(3.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable {
                                        haptics.buttonPress()
                                        onUpdateSettings { it.copy(obsidianAccentHex = hex) }
                                    }
                            )
                        }
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Accent Intensity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text("${(intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
                    }
                    Slider(
                        value = intensity,
                        valueRange = 0.4f..1f,
                        onValueChange = { intensity = it },
                        onValueChangeFinished = { onUpdateSettings { it.copy(accentIntensity = intensity) } },
                        colors = SliderDefaults.colors(thumbColor = palette.accentBright, activeTrackColor = palette.accent)
                    )
                }
            }
        }

        item {
            Text("Apply To", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Spacer(Modifier.height(8.dp))
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp)) {
                    listOf(
                        Triple("Navigation & Tabs", applyNav) { v: Boolean -> applyNav = v },
                        Triple("Buttons & Primary Actions", applyButtons) { v: Boolean -> applyButtons = v },
                        Triple("Progress & Charts", applyCharts) { v: Boolean -> applyCharts = v },
                        Triple("Highlights & Selections", applyHighlights) { v: Boolean -> applyHighlights = v }
                    ).forEach { (lbl, checked, setter) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { setter(!checked) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lbl, style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                            Checkbox(
                                checked = checked,
                                onCheckedChange = setter,
                                colors = CheckboxDefaults.colors(checkedColor = palette.accent, checkmarkColor = Color.White)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianTypographyScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val fonts = listOf(
        Triple("Inter", "Clean, modern and highly readable.", FontChoice.DEFAULT),
        Triple("Manrope", "Geometric and elegant.", FontChoice.NEO),
        Triple("Poppins", "Friendly and modern.", FontChoice.NOTEBOOK),
        Triple("Outfit", "Minimal and premium.", FontChoice.EDITORIAL),
        Triple("Sora", "Modern with a bold presence.", FontChoice.TERMINAL)
    )
    var scale by remember(settings.fontScaleMultiplier) { mutableFloatStateOf(settings.fontScaleMultiplier) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Choose a typeface and reading style.", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
        }

        items(fonts) { (name, desc, choice) ->
            val selected = settings.fontChoice == choice
            ObsidianGlassCard(
                cornerRadius = 16.dp,
                highlighted = selected,
                onClick = {
                    haptics.segmentSwitch()
                    onUpdateSettings { it.copy(fontChoice = choice) }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Aa", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Text Size", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text("${(16 * scale).roundToInt()}sp", style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
                    }
                    Slider(
                        value = scale,
                        valueRange = 0.85f..1.25f,
                        onValueChange = { scale = it },
                        onValueChangeFinished = { onUpdateSettings { it.copy(fontScaleMultiplier = scale) } },
                        colors = SliderDefaults.colors(thumbColor = palette.accentBright, activeTrackColor = palette.accent)
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianDesignEditionScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    var previewEdition by remember(settings.appEdition) { mutableStateOf(settings.appEdition) }

    val editionOptions = listOf(
        Triple(AppEdition.CLASSIC, "Basic", "Original EXECUTING style"),
        Triple(AppEdition.VERTEX, "Vertex", "Performance and discipline"),
        Triple(AppEdition.OBSIDIAN, "Obsidian", "Dark, cinematic and focused"),
        Triple(AppEdition.NEON, "Neon", "Futuristic and electric"),
        Triple(AppEdition.LUMINA, "Lumina", "Pastel sunrise, calm & bright")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ObsidianGlassCard(cornerRadius = 22.dp, highlighted = true) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ObsidianMountainHeroArt(
                        backdropStyle = settings.obsidianBackdropStyle,
                        accentOverride = when (previewEdition) {
                            AppEdition.VERTEX -> Color(0xFF7CFF1B)
                            AppEdition.NEON -> Color(0xFF00F0FF)
                            AppEdition.LUMINA -> Color(0xFF7C3AED)
                            AppEdition.CLASSIC -> Color(0xFF64748B)
                            AppEdition.OBSIDIAN -> palette.accent
                        },
                        modifier = Modifier.fillMaxWidth().height(126.dp)
                    )
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${previewEdition.label.uppercase()} Edition",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when (previewEdition) {
                                AppEdition.OBSIDIAN -> "Dark · Cinematic · Focused"
                                AppEdition.NEON -> "Futuristic · Electric · Momentum"
                                AppEdition.LUMINA -> "Pastel Sunrise · Calm · Insights"
                                AppEdition.VERTEX -> "Performance & Discipline"
                                AppEdition.CLASSIC -> "Clean Minimalist Workspace"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        item {
            val basicOpt = editionOptions.first { it.first == AppEdition.CLASSIC }
            val isBasicSelected = previewEdition == AppEdition.CLASSIC
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Basic Appearance", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                ObsidianGlassCard(
                    cornerRadius = 16.dp,
                    highlighted = isBasicSelected,
                    onClick = {
                        haptics.segmentSwitch()
                        previewEdition = basicOpt.first
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(basicOpt.second, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(basicOpt.third, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        if (isBasicSelected) {
                            Box(
                                modifier = Modifier.size(22.dp).clip(CircleShape).background(palette.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                Text("Special Editions", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                ObsidianGlassCard(cornerRadius = 18.dp) {
                    val specials = editionOptions.filter { it.first != AppEdition.CLASSIC }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        specials.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { (edition, name, desc) ->
                                    val selected = previewEdition == edition
                                    val dotColor = when (edition) {
                                        AppEdition.VERTEX -> Color(0xFF7CFF1B)
                                        AppEdition.OBSIDIAN -> palette.accentBright
                                        AppEdition.NEON -> Color(0xFF00F0FF)
                                        AppEdition.LUMINA -> Color(0xFF7C3AED)
                                        AppEdition.CLASSIC -> palette.inkMuted
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(if (selected) palette.accentSoft else palette.cardSoft)
                                            .border(
                                                width = if (selected) 1.5.dp else 0.8.dp,
                                                color = if (selected) dotColor else palette.cardBorder,
                                                shape = RoundedCornerShape(13.dp)
                                            )
                                            .clickable {
                                                haptics.segmentSwitch()
                                                previewEdition = edition
                                            }
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            if (selected) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, tint = dotColor, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                                        Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val features = when (previewEdition) {
                AppEdition.OBSIDIAN -> listOf(
                    "Pure black AMOLED experience",
                    "Royal purple accent system",
                    "Cinematic mountain visuals",
                    "Minimal and focused layout"
                )
                AppEdition.NEON -> listOf(
                    "Electric cyan & violet glass",
                    "Summit flag peak visuals",
                    "Calendar & Streaks tracker",
                    "Inline Create Habit flow"
                )
                AppEdition.LUMINA -> listOf(
                    "Pastel sunrise frosted glass",
                    "Weekly & Monthly insights curve",
                    "Calendar streaks & champion badges",
                    "Integrated Focus timer tab"
                )
                AppEdition.VERTEX -> listOf(
                    "Obsidian-emerald glass cards",
                    "Execution Score telemetry",
                    "Dedicated discipline settings"
                )
                AppEdition.CLASSIC -> listOf(
                    "Original floating navigation bar",
                    "Basic AMOLED, White & System themes",
                    "Full multi-hub workspace"
                )
            }
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    features.forEach { feat ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                            Text(feat, style = MaterialTheme.typography.bodySmall, color = palette.inkPrimary)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    haptics.saveSuccess()
                    onUpdateSettings { it.copy(appEdition = previewEdition) }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White)
            ) {
                Text(
                    text = if (settings.appEdition == previewEdition) "Current Edition (${previewEdition.label})" else "Apply ${previewEdition.label}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun ObsidianNotificationsScreen(
    settings: AppSettings,
    onEnsureRemindersEnabled: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSettings { it.copy(notificationsEnabled = true) }
            onEnsureRemindersEnabled()
        } else {
            Toast.makeText(context, "Notification permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            ) {
                ObsidianMountainHeroArt(backdropStyle = settings.obsidianBackdropStyle, modifier = Modifier.fillMaxSize())
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ObsidianToggleRow(
                        title = "Enable Notifications",
                        subtitle = "Receive important updates and reminders",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationChannels.hasPostNotificationsPermission(context)
                            ) {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                                if (enabled) onEnsureRemindersEnabled()
                            }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Habit Reminders",
                        subtitle = "Reminders for your daily habits",
                        checked = settings.habitRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(habitRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Task Reminders",
                        subtitle = "Due date and schedule alerts",
                        checked = settings.plannerRemindersEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(plannerRemindersEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Focus Alerts",
                        subtitle = "Session start, end and break alerts",
                        checked = settings.focusCompletionAlertEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusCompletionAlertEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Weekly Summary",
                        subtitle = "A quick recap of your week",
                        checked = settings.weeklyReviewReminderEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(weeklyReviewReminderEnabled = v) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianRemindersScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    var reminderStyle by rememberSaveable { mutableStateOf("Standard") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onUpdateSettings { it.copy(dailyDebriefTimeMinutes = h * 60 + m) } },
                                    settings.dailyDebriefTimeMinutes / 60,
                                    settings.dailyDebriefTimeMinutes % 60,
                                    false
                                ).show()
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Default Reminder Time", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text("Daily recap & default alert", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Text(formatTime12Hour(settings.dailyDebriefTimeMinutes), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Smart Reminders",
                        subtitle = "Adjusts based on your activity",
                        checked = settings.morningPlanningReminderEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(morningPlanningReminderEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Quiet Hours",
                        subtitle = "Pause non-urgent reminders",
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } }
                    )
                    if (settings.quietHoursEnabled) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> onUpdateSettings { it.copy(quietHoursStartMinutes = h * 60 + m) } },
                                            settings.quietHoursStartMinutes / 60,
                                            settings.quietHoursStartMinutes % 60,
                                            false
                                        ).show()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSoft
                            ) {
                                Text(
                                    text = "From ${formatTime12Hour(settings.quietHoursStartMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> onUpdateSettings { it.copy(quietHoursEndMinutes = h * 60 + m) } },
                                            settings.quietHoursEndMinutes / 60,
                                            settings.quietHoursEndMinutes % 60,
                                            false
                                        ).show()
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSoft
                            ) {
                                Text(
                                    text = "To ${formatTime12Hour(settings.quietHoursEndMinutes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Reminder Style", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Standard", "Rich").forEach { st ->
                    val selected = reminderStyle == st
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.segmentSwitch()
                                reminderStyle = st
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) palette.accent else palette.cardSoft,
                        border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder)
                    ) {
                        Text(
                            text = st,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) Color.White else palette.inkSecondary,
                            modifier = Modifier.padding(vertical = 10.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianWidgetsScreen(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val logMap = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val scheduled = remember(activeHabits) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val completed = remember(scheduled, logMap, todayIso) {
        scheduled.count {
            HabitScheduleEngine.resolveDayState(it, today, logMap[it.id to todayIso], today) == HabitDayState.COMPLETED
        }
    }

    fun pinWidget(receiver: Class<*>, title: String) {
        val manager = AppWidgetManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val ok = manager.requestPinAppWidget(ComponentName(context, receiver), null, null)
            if (!ok) {
                Toast.makeText(context, "Long-press your home screen to add $title.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Long-press your home screen to add $title.", Toast.LENGTH_SHORT).show()
        }
    }

    val widgetCards = listOf(
        Triple("Today's Habits", "Quick habit tracking from home screen", HabitChecklistWidgetReceiver::class.java),
        Triple("Progress Ring", "Daily completion at a glance", DailyProgressWidgetReceiver::class.java),
        Triple("Top Priorities", "Keep your top priorities in view", TopPrioritiesWidgetReceiver::class.java),
        Triple("Focus Timer", "Start a focus session instantly", QuickFocusWidgetReceiver::class.java)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Add EXECUTING to your home screen.", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
        }

        item {
            val themeChoices = listOf(
                "FOLLOW_APP" to "Follow App",
                "CLASSIC" to "Classic",
                "VERTEX" to "Vertex",
                "OBSIDIAN" to "Obsidian",
                "NEON" to "Neon",
                "LUMINA" to "Lumina"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Launcher Widget Theme", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themeChoices.forEach { (key, label) ->
                        val selected = settings.launcherWidgetTheme.equals(key, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) palette.accent else palette.cardSoft,
                            border = BorderStroke(1.dp, if (selected) palette.accentBright else palette.cardBorder),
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
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ObsidianProgressRing(completed = completed, total = scheduled.size, size = 104.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val preview = scheduled.take(3)
                        if (preview.isEmpty()) {
                            Text("No habits yet", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                        } else {
                            preview.forEach { h ->
                                val done = HabitScheduleEngine.resolveDayState(h, today, logMap[h.id to todayIso], today) == HabitDayState.COMPLETED
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(h.name, style = MaterialTheme.typography.bodySmall, color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = if (done) palette.accentBright else palette.inkMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    widgetCards.forEachIndexed { idx, (title, sub, receiver) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.buttonPress()
                                    pinWidget(receiver, title)
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                            Box(
                                modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Pin Widget", tint = palette.accentBright, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (idx < widgetCards.lastIndex) {
                            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianDataBackupScreen(
    onOpenBackup: () -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    var autoBackup by rememberSaveable { mutableStateOf(true) }
    var cloudSync by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft)
                        .border(1.5.dp, palette.accentBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(30.dp))
                }
                Text("Keep your data safe", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                Text("Backup, restore and export your local vault", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        haptics.buttonPress()
                        onOpenBackup()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color.White)
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Backup Now", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenBackup() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Restore Backup", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text("Recover from a previous backup", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Auto Backup",
                        subtitle = "Backup automatically on a schedule",
                        checked = autoBackup,
                        onCheckedChange = { autoBackup = it }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Local Snapshot Sync",
                        subtitle = "Keep local backup metadata up to date",
                        checked = cloudSync,
                        onCheckedChange = { cloudSync = it }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenBackup() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Export Data", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text("Save a copy (JSON)", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ObsidianPrivacySecurityScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current
    var crashReports by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Control your data and app access.", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
        }
        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ObsidianToggleRow(
                        title = "App Lock",
                        subtitle = "Require device unlock on launch",
                        checked = settings.appLockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(appLockEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Hide Sensitive Data",
                        subtitle = "Blur sensitive widgets & notifications",
                        checked = settings.hideSensitiveWidgets,
                        onCheckedChange = { v ->
                            onUpdateSettings { it.copy(hideSensitiveWidgets = v, hideNotificationContent = v) }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Local-Only Mode",
                        subtitle = "Zero cloud telemetry · 100% on-device",
                        checked = !crashReports,
                        onCheckedChange = { v -> crashReports = !v }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianAppPreferencesScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalObsidianColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 18.dp, end = 18.dp, bottom = LocalExecutingBottomClearance.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("General app behavior and experience.", style = MaterialTheme.typography.bodyMedium, color = palette.inkSecondary)
        }
        item {
            ObsidianGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Start Screen", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                        Text("Home", style = MaterialTheme.typography.bodyMedium, color = palette.accentBright)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("First Day of Week", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                        Text("Monday", style = MaterialTheme.typography.bodyMedium, color = palette.accentBright)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Time Format", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                        Text("12-hour (AM/PM)", style = MaterialTheme.typography.bodyMedium, color = palette.accentBright)
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle vibration for actions",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Sound Effects",
                        subtitle = "Minimal UI & focus sounds",
                        checked = settings.focusSoundEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(focusSoundEnabled = v) } }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    ObsidianToggleRow(
                        title = "Animations",
                        subtitle = "Smooth and fluid transitions",
                        checked = !settings.reducedMotion,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(reducedMotion = !v) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalObsidianColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.buttonPress()
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.inkSecondary,
                uncheckedTrackColor = palette.cardSoft
            )
        )
    }
}

package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.EditNote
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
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
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withBaseAppearanceMode
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.HabitStatsSummary
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import androidx.compose.material.icons.outlined.WbSunny
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ColorVibrancyEngine
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.THEME_DEFAULT_ACCENT_ID
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.isThemeDefaultAccent
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import `in`.evorez.executing.ui.theme.withEditionAccent
import `in`.evorez.executing.ui.theme.withEditionVibrancy
import `in`.evorez.executing.ui.theme.withResetEditionCustomization
import kotlin.math.abs
import kotlin.math.roundToInt
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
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
    ABOUT
}

@Composable
fun VertexEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity> = emptyList(),
    onToggleTask: (TaskEntity) -> Unit = {},
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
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
    onOpenAppearanceStudio: () -> Unit = {},
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    onOpenFocus: () -> Unit = {},
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    focusSessions: List<FocusSessionEntity> = emptyList(),
    focusCallbacks: FocusControllerCallbacks? = null
) {
    val context = LocalContext.current
    val haptics = LocalExecutingHaptics.current
    val resolved = ExecutingTheme.resolved
    val palette = remember(
        resolved.isDark,
        resolved.effectiveGlassIntensity,
        resolved.editionAccentId,
        resolved.accentIntensity
    ) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.VERTEX,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        vertexColorsFor(
            isDark = resolved.isDark,
            glassIntensity = resolved.effectiveGlassIntensity,
            accentOverride = accentOverride
        )
    }

    var selectedTab by rememberSaveable { mutableStateOf(VertexTab.HOME) }
    var showFocusTab by rememberSaveable { mutableStateOf(false) }
    var activeSubScreen by rememberSaveable { mutableStateOf(VertexSettingsSubScreen.NONE) }
    val vertexToday = rememberCurrentLocalDate()
    val vertexTodayIso = remember(vertexToday) { vertexToday.toString() }
    var calendarSelectedDateIso by rememberSaveable { mutableStateOf(vertexTodayIso) }
    val dismissSnackbar = LocalDismissSnackbar.current
    LaunchedEffect(selectedTab, activeSubScreen) {
        dismissSnackbar()
    }
    var showCreatorSheet by remember { mutableStateOf(false) }
    var creatorDefaultDateIso by remember { mutableStateOf(LocalDate.now().toString()) }
    var creatorDefaultSchedule by remember { mutableStateOf(ScheduleType.DAILY) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }

    val vertexWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.VERTEX)
    }
    val rawVertexBoardData = remember(settings, activeHabits, allHabits, allLogs, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val sharedVertexMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawVertexBoardData)
    val vertexBoardData = remember(rawVertexBoardData, sharedVertexMetrics) {
        rawVertexBoardData.copy(precomputedMetrics = sharedVertexMetrics)
    }
    val vertexTodayLogs = remember(allLogs, vertexTodayIso) {
        allLogs.filter { it.dateIso == vertexTodayIso }.associateBy { it.habitId }
    }
    val vertexWidgetCtx = VertexWidgetHostContext(
        layout = vertexWidgetLayout,
        data = vertexBoardData,
        editMode = widgetEditMode,
        onEnterEditMode = {
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                widgetEditMode = true
            }
        },
        onExitEditMode = { widgetEditMode = false },
        onOpenGalleryForPlacement = { slot ->
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                galleryTargetPlacement = slot
                replacingWidgetId = null
                showWidgetGallery = true
            }
        },
        onReplaceWidget = { id, slot ->
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
                galleryTargetPlacement = slot
                replacingWidgetId = id
                showWidgetGallery = true
            }
        },
        onUpdateLayout = { next ->
            onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.VERTEX, next) }
        },
        onToggleHabitToday = { h ->
            val isDone = vertexTodayLogs[h.id]?.state == HabitDayState.COMPLETED
            if (HabitScheduleEngine.isCompletionAllowedForDateIso(vertexTodayIso)) {
                haptics.habitCheck(!isDone)
                onToggleHabitOnDate(h, vertexTodayIso)
            }
        },
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = onOpenFocus,
        onOpenHabits = { selectedTab = VertexTab.CALENDAR },
        onOpenInsights = { selectedTab = VertexTab.STATS },
        onOpenGoals = onOpenGoals,
        onLogHydration = {
            val water = trackers.firstOrNull {
                it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
            } ?: trackers.firstOrNull()
            if (water != null) {
                val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == vertexTodayIso }?.value ?: 0.0
                val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
                onLogTrackerValue(water.id, vertexTodayIso, cur + delta)
                haptics.habitCheck(true)
            }
        },
        onToggleDiscipline = {
            haptics.buttonPress()
            onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
        }
    )

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && activeSubScreen == VertexSettingsSubScreen.NONE && (showFocusTab || selectedTab != VertexTab.HOME)) {
        if (showFocusTab) showFocusTab = false else selectedTab = VertexTab.HOME
    }

    BackHandler(enabled = activeSubScreen != VertexSettingsSubScreen.NONE) {
        activeSubScreen = if (activeSubScreen == VertexSettingsSubScreen.DESIGN_EDITION) {
            VertexSettingsSubScreen.APPEARANCE
        } else {
            VertexSettingsSubScreen.NONE
        }
    }

    val notifController = rememberNotificationPermissionController(onUpdateSettings)
    val notificationsGranted = notifController.hasSystemPermission

    fun requestNotificationPermission() {
        if (!notifController.hasSystemPermission) {
            notifController.requestEnable()
        } else {
            onEnsureRemindersEnabled()
        }
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsByDate = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val today = rememberCurrentLocalDate()
    val rescuedDateIsos = settings.streakRescuedDateIsos
    val statsByHabit = remember(activeHabits, logsByHabit, today, settings) {
        activeHabits.associate { h ->
            h.id to StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, settings)
        }
    }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val executionSummary = remember(
        allHabits,
        allLogs,
        logsByDate,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights,
        today,
        hasHistory
    ) {
        val dailyBars = (4 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            ExecutionStatsCalculator.summarizeDay(allHabits, logsByDate[d.toString()].orEmpty(), d, today).fraction
        }
        if (!hasHistory) {
            Triple<Int?, String, List<Float>>(null, "Collecting data", dailyBars)
        } else {
            val currentRangeScore = ExecutionScoreCalculator.calculateForRange(
                startDate = today.minusDays(4),
                endDate = today,
                habits = allHabits,
                logs = allLogs,
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                today = today
            ).totalScore
            val prevRangeSummary = ExecutionStatsCalculator.summarizeRange(
                allHabits,
                allLogs,
                today.minusDays(9),
                today.minusDays(5),
                today
            )
            val prevRangeScore = if (prevRangeSummary.scheduledCount >= 3) {
                ExecutionScoreCalculator.calculateForRange(
                    startDate = today.minusDays(9),
                    endDate = today.minusDays(5),
                    habits = allHabits,
                    logs = allLogs,
                    tasks = allTasks,
                    journalEntries = journalEntries,
                    trackerLogs = trackerLogs,
                    weights = settings.scoreWeights,
                    today = today
                ).totalScore
            } else null
            val deltaStr = when {
                currentRangeScore == null -> "Collecting data"
                prevRangeScore == null -> "Active"
                currentRangeScore - prevRangeScore > 0 -> "▲ +${currentRangeScore - prevRangeScore}%"
                currentRangeScore - prevRangeScore < 0 -> "▼ ${currentRangeScore - prevRangeScore}%"
                else -> "Steady"
            }
            Triple(currentRangeScore, deltaStr, dailyBars)
        }
    }

    val currentSettings = ExecutingTheme.settings
    val effectiveVertexSettings = remember(currentSettings, selectedTab, activeSubScreen) {
        if (selectedTab == VertexTab.HOME && activeSubScreen == VertexSettingsSubScreen.NONE) {
            currentSettings.copy(autoHideNavOnScroll = false)
        } else {
            currentSettings
        }
    }

    CompositionLocalProvider(
        LocalVertexColors provides palette,
        LocalAppSettings provides effectiveVertexSettings
    ) {
        val showNavBar = activeSubScreen == VertexSettingsSubScreen.NONE
        val showFab = showNavBar && !showFocusTab &&
            (selectedTab == VertexTab.HOME || selectedTab == VertexTab.CALENDAR)

        EditionFloatingPillShell(
            showNavBar = showNavBar,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.44f else 0.52f),
            resetKey = Triple(selectedTab, activeSubScreen, showFocusTab),
            floatingActionContent = if (showFab) {
                {
                    FloatingActionButton(
                        onClick = {
                            haptics.buttonPress()
                            editingHabit = null
                            creatorDefaultDateIso = today.toString()
                            creatorDefaultSchedule = if (selectedTab == VertexTab.CALENDAR) ScheduleType.ONCE else ScheduleType.DAILY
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
                            contentDescription = stringResource(R.string.a11y_new_habit_or_task),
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
                        showFocusTab = false
                        selectedTab = tab
                    },
                    hostedInExternalPill = true,
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar,
                    isFocusSelected = showFocusTab,
                    onSelectFocus = {
                        haptics.tabSelect()
                        showFocusTab = true
                    }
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
                        bottomClearance = bottomClearance,
                        onBack = {
                            activeSubScreen = if (activeSubScreen == VertexSettingsSubScreen.DESIGN_EDITION) {
                                VertexSettingsSubScreen.APPEARANCE
                            } else {
                                VertexSettingsSubScreen.NONE
                            }
                        },
                        onNavigateSubScreen = { activeSubScreen = it },
                        onRequestNotifPermission = { requestNotificationPermission() },
                        onOpenFontStudio = onOpenFontStudio,
                        onOpenAppearanceStudio = onOpenAppearanceStudio,
                        onOpenBackup = onOpenBackup,
                        onOpenLicenses = onOpenLicenses,
                        onUpdateSettings = onUpdateSettings
                    )
                } else {
                    if (showFocusTab) {
                        CompositionLocalProvider(LocalExecutingBottomClearance provides bottomClearance) {
                            FocusScreen(
                                settings = settings,
                                habits = activeHabits,
                                tasks = allTasks,
                                goals = goals,
                                sessions = focusSessions,
                                onBack = { showFocusTab = false },
                                onStartOrResume = { m, p, sec, hId, tId, gId, lbl ->
                                    focusCallbacks?.onStartOrResume?.invoke(m, p, sec, hId, tId, gId, lbl) ?: onOpenFocus()
                                },
                                onPause = { focusCallbacks?.onPause?.invoke() },
                                onFinish = { c, u -> focusCallbacks?.onFinish?.invoke(c, u, false) },
                                onCancel = { focusCallbacks?.onCancel?.invoke() },
                                onUpdateSettings = onUpdateSettings,
                                showBackButton = false,
                                focusCallbacks = focusCallbacks
                            )
                        }
                    } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (selectedTab != VertexTab.SETTINGS && selectedTab != VertexTab.STATS) {
                            VertexTopBrandBar(
                                isDark = palette.isDark,
                                hasNotificationAlert = !notificationsGranted,
                                profilePhotoPath = settings.profilePhotoPath,
                                userName = settings.userName,
                                onToggleDarkMode = {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                                },
                                onLongPressThemeToggle = onOpenAppearanceStudio,
                                onNotificationsClick = {
                                    haptics.buttonPress()
                                    if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        requestNotificationPermission()
                                    } else {
                                        selectedTab = VertexTab.SETTINGS
                                        activeSubScreen = VertexSettingsSubScreen.NOTIFICATIONS
                                    }
                                },
                                onSettingsClick = {
                                    haptics.buttonPress()
                                    selectedTab = VertexTab.SETTINGS
                                    activeSubScreen = VertexSettingsSubScreen.NONE
                                },
                                showRankBadge = selectedTab == VertexTab.HOME,
                                rankingState = rankingState,
                                rewardsSnapshot = rewardsSnapshot,
                                onOpenRanksAndRewards = onOpenRanksAndRewards
                            )
                        }

                        when (selectedTab) {
                            VertexTab.HOME -> VertexHomeTab(
                                settings = settings,
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                logsByDate = logsByDate,
                                statsByHabit = statsByHabit,
                                executionSummary = executionSummary,
                                today = today,
                                bottomClearance = bottomClearance,
                                widgetCtx = vertexWidgetCtx,
                                onCheckHabit = { habit, dateIso, isCurrentlyDone ->
                                    if (!HabitScheduleEngine.isCompletionAllowedForDateIso(dateIso)) return@VertexHomeTab
                                    haptics.habitCheck(!isCurrentlyDone)
                                    onToggleHabitOnDate(habit, dateIso)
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

                            VertexTab.CALENDAR -> VertexCalendarTab(
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                logsByDate = logsByDate,
                                statsByHabit = statsByHabit,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                trackers = trackers,
                                trackerLogs = trackerLogs,
                                journalEntries = journalEntries,
                                appLockEnabled = settings.appLockEnabled,
                                selectedDateIso = calendarSelectedDateIso,
                                onSelectDate = { calendarSelectedDateIso = it },
                                today = today,
                                widgetCtx = vertexWidgetCtx,
                                bottomClearance = bottomClearance,
                                onCheckHabit = { habit, dateIso, isCurrentlyDone ->
                                    if (!HabitScheduleEngine.isCompletionAllowedForDateIso(dateIso)) return@VertexCalendarTab
                                    haptics.habitCheck(!isCurrentlyDone)
                                    onToggleHabitOnDate(habit, dateIso)
                                },
                                onToggleTask = onToggleTask,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onEditHabit = { habit ->
                                    editingHabit = habit
                                    showCreatorSheet = true
                                },
                                onDeleteHabit = onDeleteHabit,
                                onAddForDate = { date ->
                                    editingHabit = null
                                    creatorDefaultDateIso = date.toString()
                                    creatorDefaultSchedule = ScheduleType.ONCE
                                    showCreatorSheet = true
                                },
                                onOpenJournal = onOpenJournal
                            )

                            VertexTab.STATS -> VertexStatsTab(
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                logsByDate = logsByDate,
                                statsByHabit = statsByHabit,
                                executionSummary = executionSummary,
                                today = today,
                                widgetCtx = vertexWidgetCtx,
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
                                onOpenTemplates = onOpenTemplates,
                                onOpenRanksAndRewards = onOpenRanksAndRewards,
                                onOpenPremiumPlans = onOpenPremiumPlans
                            )
                        }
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
                trackers = trackers,
                habitLogs = allLogs,
                trackerLogs = trackerLogs,
                waterCupSizeMl = settings.waterCupSizeMl,
                onDismiss = {
                    showCreatorSheet = false
                    editingHabit = null
                },
                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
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

        if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
            UniversalWidgetGallerySheet(
                hostEdition = AppEdition.VERTEX,
                currentLayout = vertexWidgetLayout,
                data = vertexBoardData,
                initialPlacement = galleryTargetPlacement,
                replacingWidgetId = replacingWidgetId,
                onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                    val next = UniversalWidgetLayoutStore.addWidget(vertexWidgetLayout, kind, useOriginStyle, slot)
                    onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.VERTEX, next) }
                    showWidgetGallery = false
                },
                onReplaceWidget = { targetId, newKind, useOriginStyle ->
                    val next = UniversalWidgetLayoutStore.replaceWidget(vertexWidgetLayout, targetId, newKind, useOriginStyle)
                    onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.VERTEX, next) }
                    replacingWidgetId = null
                    showWidgetGallery = false
                },
                onDismiss = {
                    replacingWidgetId = null
                    showWidgetGallery = false
                }
            )
        }
    }
}

internal data class VertexWidgetHostContext(
    val layout: List<UniversalWidgetInstance>,
    val data: UniversalWidgetBoardData,
    val editMode: Boolean,
    val onEnterEditMode: () -> Unit,
    val onExitEditMode: () -> Unit,
    val onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    val onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    val onUpdateLayout: (List<UniversalWidgetInstance>) -> Unit,
    val onToggleHabitToday: (HabitEntity) -> Unit,
    val onOpenHabitDetail: (Long) -> Unit,
    val onOpenFocus: () -> Unit,
    val onOpenHabits: () -> Unit,
    val onOpenInsights: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onLogHydration: () -> Unit,
    val onToggleDiscipline: () -> Unit
)

@Composable
private fun VertexWidgetSlot(
    ctx: VertexWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.VERTEX,
        layout = ctx.layout,
        data = ctx.data,
        editMode = ctx.editMode,
        sectionTitle = sectionTitle,
        lazyListState = lazyListState,
        placement = placement,
        showHeaderWhenEmpty = showHeaderWhenEmpty,
        onEnterEditMode = ctx.onEnterEditMode,
        onExitEditMode = ctx.onExitEditMode,
        onOpenGalleryForPlacement = ctx.onOpenGalleryForPlacement,
        onReplaceWidget = ctx.onReplaceWidget,
        onUpdateLayout = ctx.onUpdateLayout,
        onToggleHabitToday = ctx.onToggleHabitToday,
        onOpenHabitDetail = ctx.onOpenHabitDetail,
        onOpenFocus = ctx.onOpenFocus,
        onOpenHabits = ctx.onOpenHabits,
        onOpenInsights = ctx.onOpenInsights,
        onOpenGoals = ctx.onOpenGoals,
        onLogHydration = ctx.onLogHydration,
        onToggleDiscipline = ctx.onToggleDiscipline
    )
}

/* -------------------------------------------------------------------------- */
/*                                1. HOME TAB                                 */
/* -------------------------------------------------------------------------- */

@Composable
internal fun VertexHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int?, String, List<Float>>,
    today: LocalDate,
    bottomClearance: Dp = 104.dp,
    widgetCtx: VertexWidgetHostContext,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onCreateNew: (ScheduleType) -> Unit,
    onOpenScoreStats: () -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val todayIso = remember(today) { today.toString() }
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val todayLogs = logsByDate[selectedDateIso].orEmpty()
    val nowMinutes = remember(today) { java.time.LocalTime.now().let { it.hour * 60 + it.minute } }
    val smartNextRecommendation = remember(
        settings.showSmartNextAction,
        settings.showDayClosingPrompt,
        settings.dismissedNextActionDateIso,
        settings.dismissedNextActionKeys,
        settings.dayClosingCompletedDateIso,
        settings.waterCupSizeMl,
        settings.activeFocusRunning,
        settings.activeFocusAccumulatedMs,
        settings.activeFocusLinkedHabitId,
        settings.activeFocusLinkedTaskId,
        settings.activeFocusLinkedGoalId,
        settings.activeFocusLabel,
        activeHabits,
        widgetCtx.data.allLogs,
        widgetCtx.data.allTasks,
        widgetCtx.data.allBlocks,
        widgetCtx.data.trackers,
        today,
        nowMinutes
    ) {
        if (!settings.showSmartNextAction) null
        else SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = nowMinutes,
            habits = activeHabits,
            habitLogs = widgetCtx.data.allLogs,
            tasks = widgetCtx.data.allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var skippedExpanded by rememberSaveable { mutableStateOf(false) }

    val topPriorityResolution = remember(allHabits, todayLogs, widgetCtx.data.allTasks, settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = todayLogs,
            allTasks = widgetCtx.data.allTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val todayItems = remember(allHabits, todayLogs, selectedDate, topPriorityHabitIds) {
        HabitScheduleEngine.habitsForDate(allHabits, todayLogs, selectedDate)
            .sortedWith(
                compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                    .thenBy { it.sortOrder }
                    .thenBy { it.id }
            )
    }
    val completedItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today) == HabitDayState.COMPLETED
        }
    }
    val skippedItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
        }
    }
    val remainingItems = remember(todayItems, todayLogs, selectedDate, today) {
        todayItems.filter {
            val st = HabitScheduleEngine.resolveDayState(it, selectedDate, todayLogs[it.id], today)
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }

    val totalCount = todayItems.size
    val doneCount = completedItems.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "vertexHomeProgress")
    val pct = (progress * 100).toInt()
    val topStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekDays = remember(today, firstDayOfWeek) {
        val start = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(firstDayOfWeek))
        (0..6).map { start.plusDays(it.toLong()) }
    }
    val listState = rememberLazyListState()

    val densityTokens = ExecutingTheme.density
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "vertex_home_top_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "vertex_score") {
            VertexExecutionScoreCard(
                scorePercent = executionSummary.first,
                deltaLabel = executionSummary.second,
                barHeights = executionSummary.third,
                onClick = onOpenScoreStats
            )
        }

        item(key = "vertex_progress_ring") {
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
                            centerLabel = if (totalCount == 0) "No Data" else "$doneCount/$totalCount",
                            subLabel = if (totalCount == 0) "No tasks" else "$pct%",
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.flameSoft,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            phase4Actions?.openStreakDetails?.invoke()
                                        }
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
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "vertex_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = activeHabits,
                    logs = widgetCtx.data.allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "vertex_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "vertex_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        item(key = "vertex_home_middle_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "vertex_weekly_pulse") {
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
                            Text(stringResource(R.string.ui_weekly_pulse),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkPrimary
                            )
                            if (selectedDate != today) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = palette.accentSoft,
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            selectedDateIso = todayIso
                                        }
                                ) {
                                    Text(stringResource(R.string.a11y_today),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekDays.forEach { d ->
                                val iso = d.toString()
                                val isToday = d == today
                                val isSelected = iso == selectedDateIso
                                val dLogs = logsByDate[iso].orEmpty()
                                val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                                val completed = scheduled.count {
                                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                                }
                                val allDone = scheduled.isNotEmpty() && completed == scheduled.size
                                val partial = completed > 0 && !allDone

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            selectedDateIso = iso
                                        }
                                        .padding(vertical = 3.dp)
                                ) {
                                    Text(
                                        text = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected || isToday) palette.accent else palette.inkSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    allDone -> palette.accent
                                                    isSelected -> palette.accentSoft
                                                    partial -> palette.accentSoft
                                                    isToday -> palette.accentSoft
                                                    else -> palette.cardSoft
                                                }
                                            )
                                            .then(
                                                if (isSelected || (isToday && !allDone)) {
                                                    Modifier.border(
                                                        if (isSelected) 2.dp else 1.5.dp,
                                                        palette.accent,
                                                        CircleShape
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            allDone -> Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = stringResource(R.string.a11y_completed),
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
                                                color = if (isSelected || isToday) palette.accent else palette.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }

        item(key = "vertex_today_execution") {
            val canToggleSelectedDate = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
            if (todayItems.isEmpty()) {
                    VertexGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(stringResource(R.string.ui_make_today_count),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(stringResource(R.string.ui_create_a_habit_add_a_task_or_paste_a_list_to_lock_in_toda),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                textAlign = TextAlign.Center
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
                                    Text(stringResource(R.string.ui_create_habit), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onCreateNew(ScheduleType.ONCE) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.cardBorder)
                                ) {
                                    Text(stringResource(R.string.ui_add_task_2), color = palette.accent)
                                }
                            }
                            if (phase4Actions != null) {
                                TextButton(onClick = { phase4Actions.openSmartPaste(selectedDateIso) }) {
                                    Text(stringResource(R.string.ui_paste_multiple), color = palette.accent)
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (selectedDate == today) "Today's Execution" else "${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))} Execution",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${remainingItems.size} remaining",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkSecondary
                            )
                        }

                        if (remainingItems.isNotEmpty()) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    remainingItems.forEachIndexed { idx, habit ->
                                        VertexHabitRow(
                                            habit = habit,
                                            log = todayLogs[habit.id],
                                            streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                            isCompleted = false,
                                            onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, false) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            showDetails = false,
                                            canComplete = canToggleSelectedDate,
                                            dateIso = selectedDateIso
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
                        } else {
                            VertexGlassCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(stringResource(R.string.ui_today_s_done_well_executed),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.inkPrimary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (phase4Actions != null) {
                                            OutlinedButton(
                                                onClick = { phase4Actions.openDayClosing() },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, palette.cardBorder)
                                            ) {
                                                Text(stringResource(R.string.ui_review_day), color = palette.inkPrimary)
                                            }
                                        }
                                        Button(
                                            onClick = { onCreateNew(ScheduleType.ONCE) },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(stringResource(R.string.ui_plan_tomorrow), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (completedItems.isNotEmpty()) {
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

                            AnimatedVisibility(visible = completedExpanded) {
                                VertexGlassCard {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        completedItems.forEachIndexed { idx, habit ->
                                            VertexHabitRow(
                                                habit = habit,
                                                log = todayLogs[habit.id],
                                                streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                                isCompleted = true,
                                                onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, true) },
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onEdit = { onEditHabit(habit) },
                                                showDetails = false,
                                                canComplete = canToggleSelectedDate,
                                                dateIso = selectedDateIso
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

                        if (skippedItems.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        skippedExpanded = !skippedExpanded
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Skipped (${skippedItems.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.inkSecondary
                                )
                                Icon(
                                    imageVector = if (skippedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = skippedExpanded) {
                                VertexGlassCard {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        skippedItems.forEachIndexed { idx, habit ->
                                            VertexHabitRow(
                                                habit = habit,
                                                log = todayLogs[habit.id],
                                                streak = statsByHabit[habit.id]?.currentStreak ?: 0,
                                                isCompleted = false,
                                                onCheck = { if (canToggleSelectedDate) onCheckHabit(habit, selectedDateIso, false) },
                                                onClick = { onOpenHabitDetail(habit.id) },
                                                onEdit = { onEditHabit(habit) },
                                                showDetails = false,
                                                canComplete = canToggleSelectedDate,
                                                dateIso = selectedDateIso
                                            )
                                            if (idx < skippedItems.lastIndex) {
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

        item(key = "vertex_universal_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "Widgets",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = ExecutingTheme.settings)
        }

        item(key = "vertex_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VertexHabitRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    streak: Int,
    isCompleted: Boolean,
    onCheck: () -> Unit,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null,
    showEditActions: Boolean = false,
    showDetails: Boolean = true,
    canComplete: Boolean = true,
    dateIso: String = LocalDate.now().toString()
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    var showLongPressMenu by remember { mutableStateOf(false) }

    if (showLongPressMenu && onDelete != null) {
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { showLongPressMenu = false },
            onEdit = onEdit,
            onDetails = onClick,
            onDelete = onDelete
        )
    }
    val recorded = (log?.recordedValue ?: 0.0).toInt()
    val target = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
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

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = isCompleted,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(14.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBg)
                .then(
                    if (onDelete != null) {
                        Modifier.combinedClickable(
                            onClick = onClick,
                            onLongClick = {
                                haptics.buttonPress()
                                showLongPressMenu = true
                            }
                        )
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VertexCategoryTile(
                iconKey = habit.iconKey,
                category = habit.category,
                size = 40.dp,
                habitName = habit.name,
                emoji = habit.emoji,
                colorKey = habit.colorKey,
                customColorHex = habit.customColorHex
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDetails) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canComplete && !isCompleted && phase4Actions != null &&
                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
            ) {
                val todayIso = LocalDate.now().toString()
                HabitSmartQuickActionPill(
                    habit = habit,
                    log = log,
                    linkedTracker = null,
                    waterCupSizeMl = appSettings.waterCupSizeMl,
                    onToggleBoolean = onCheck,
                    onQuickIncrement = { delta ->
                        phase4Actions.incrementHabitQuickly(habit, log?.dateIso ?: todayIso, delta)
                    },
                    onOpenQuickLog = {
                        phase4Actions.openQuickLogForHabit(habit, log?.dateIso ?: todayIso)
                    },
                    onLaunchFocus = {
                        phase4Actions.launchFocusForHabit(habit, log?.recordedValue ?: 0.0)
                    }
                )
            }

            if (showDetails && streak > 0) {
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

            if (showEditActions) {
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.a11y_edit),
                        tint = palette.inkMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.a11y_delete),
                            tint = palette.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (isSkipped && canComplete && phase4Actions != null) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = palette.accentSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable {
                            haptics.buttonPress()
                            phase4Actions.unskipHabit(habit, dateIso)
                        }
                ) {
                    Text(stringResource(R.string.ui_restore),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (canComplete) {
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
                            contentDescription = stringResource(R.string.a11y_completed),
                            tint = palette.onAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VertexCalendarTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    allLogs: List<HabitLogEntity> = emptyList(),
    allTasks: List<TaskEntity> = emptyList(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String = LocalDate.now().toString(),
    onSelectDate: (String) -> Unit = {},
    today: LocalDate,
    widgetCtx: VertexWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onCheckHabit: (HabitEntity, String, Boolean) -> Unit,
    onToggleTask: (TaskEntity) -> Unit = {},
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val resolved = ExecutingTheme.resolved
    val phase4Actions = LocalPhase4Actions.current
    val haptics = LocalExecutingHaptics.current
    val calListState = rememberLazyListState()
    var showTimelineView by rememberSaveable { mutableStateOf(false) }

    val initialCalDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val calendarController = rememberUniversalCalendarController(initialSelectedDate = initialCalDate, initialExpanded = false)
    val selectedDate = calendarController.selectedDate
    LaunchedEffect(selectedDate) {
        onSelectDate(selectedDate.toString())
    }

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val selectedDayLogs = logsByDate[selectedIso].orEmpty()
    val selectedScheduled = remember(allHabits, selectedDayLogs, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
    }
    val selectedDoneCount = remember(selectedScheduled, selectedDayLogs, selectedDate, today) {
        selectedScheduled.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, selectedDayLogs[it.id], today) == HabitDayState.COMPLETED
        }
    }
    var filter by rememberSaveable { mutableStateOf(VertexTaskFilter.ALL) }
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var completedTasksExpanded by rememberSaveable { mutableStateOf(false) }
    val filteredAllTasks = remember(activeHabits, allHabits, filter, selectedDate, selectedDayLogs) {
        when (filter) {
            VertexTaskFilter.ALL -> activeHabits
            VertexTaskFilter.TODAY -> HabitScheduleEngine.habitsForDate(allHabits, selectedDayLogs, selectedDate)
            VertexTaskFilter.RECURRING -> activeHabits.filter { it.scheduleType != ScheduleType.ONCE }
        }
    }
    val activeLogsForList = selectedDayLogs
    val activeDateIsoForList = selectedIso
    val remainingFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter {
            val st = activeLogsForList[it.id]?.state
            st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
        }
    }
    val completedFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter { activeLogsForList[it.id]?.state == HabitDayState.COMPLETED }
    }
    val skippedFilteredTasks = remember(filteredAllTasks, activeLogsForList) {
        filteredAllTasks.filter { activeLogsForList[it.id]?.state == HabitDayState.INTENTIONALLY_SKIPPED }
    }

    val currentOverallStreak = statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0
    val longestStreak = statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }
    val vertexTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.accent,
            onAccent = palette.onAccent,
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.cardSoft,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val timelineLogsByDate = remember(allLogs, logsByDate) {
        if (logsByDate.isNotEmpty()) logsByDate
        else allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val moodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val moodByDate = remember(trackerLogs, moodTrackerId) {
        if (moodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == moodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val vertexTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = calListState,
        timelineStartIndex = 2,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Tasks",
                style = vertexTimelineStyle,
                onSelectTimeline = { showTimelineView = it },
                trailingContent = {
                    UniversalJournalPillChip(style = vertexTimelineStyle, onClick = onOpenJournal)
                }
            )
            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = vertexTimelineState,
                    style = vertexTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = calListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(14.dp)
        ) {
            item(key = "vertex_cal_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    VertexWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Habits Widgets",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            item(key = "vertex_cal_planner_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    VertexWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.PLANNER_TOP,
                        sectionTitle = "Planner Widgets",
                        lazyListState = calListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = vertexTimelineState,
                style = vertexTimelineStyle,
                habits = allHabits,
                logsByDateAndHabit = timelineLogsByDate,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    val iso = d.toString()
                    val done = timelineLogsByDate[iso]?.get(h.id)?.state == HabitDayState.COMPLETED
                    onCheckHabit(h, iso, done)
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onAddForDate,
                keyPrefix = "vertex_tl",
                moodByDate = moodByDate,
                journalsByDate = journalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {

        // Compact weekly calendar by default; expands smoothly into full monthly heatmap
        item {
            val vertexCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerCornerRadius = 20.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardSoft,
                navButtonIcon = palette.inkPrimary,
                accent = palette.accent,
                onAccent = palette.onAccent,
                selectedBg = palette.accent,
                selectedBorder = palette.inkPrimary,
                selectedText = palette.onAccent,
                todayBorder = palette.accent,
                todayText = palette.accent,
                defaultCellBg = palette.cardSoft,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkPrimary,
                futureMutedText = palette.inkSecondary,
                allDoneBg = palette.accent,
                allDoneText = palette.onAccent,
                partialBg = palette.accent.copy(alpha = 0.42f),
                missedBg = palette.cardSoft,
                plannedBg = palette.accentSoft,
                primaryDotColor = palette.accent,
                secondaryDotColor = palette.flameOrange,
                tertiaryDotColor = palette.inkPrimary,
                cellCornerRadius = 10.dp,
                cellAspectSquare = false,
                cellHeight = 38.dp
            )
            UniversalExpandableCalendar(
                controller = calendarController,
                style = vertexCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logsByDate, journalsByDate),
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { d ->
                    val dIso = d.toString()
                    val dLogs = logsByDate[dIso].orEmpty()
                    val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    val done = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                    }
                    val ratio = if (scheduled.isEmpty()) 0f else done.toFloat() / scheduled.size.toFloat()
                    val status = when {
                        d.isAfter(today) && scheduled.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        scheduled.isNotEmpty() && ratio >= 0.99f -> CalendarCompletionStatus.ALL_DONE
                        ratio > 0f -> CalendarCompletionStatus.PARTIAL
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = scheduled.isNotEmpty(),
                        hasSecondaryDot = journalsByDate.containsKey(dIso)
                    )
                }
            )
        }

        val selJournals = journalsByDate[selectedIso].orEmpty()
        if (selJournals.isNotEmpty()) {
            item(key = "vertex_day_journals") {
                VertexGlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "JOURNAL (${selJournals.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted
                            )
                            Text(stringResource(R.string.ui_open_journal_2),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier.clickable { onOpenJournal() }
                            )
                        }
                        if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (appLockEnabled) {
                                        "${selJournals.size} private reflection(s)"
                                    } else {
                                        "${selJournals.size} journal ${if (selJournals.size == 1) "entry" else "entries"} · Tap Open Journal to view"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            selJournals.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .clickable { onOpenJournal() }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.style.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accent
                                        )
                                        entry.moodLevel?.let { lvl ->
                                            Text(text = MoodEmojis.emojiFor(lvl), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(
                                        text = entry.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Selected Date Summary Header (no duplicate task list; single unified Finished/Unfinished list below)
        item {
            VertexGlassCard(highlighted = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedDate != today) {
                            Surface(
                                modifier = Modifier.clickable {
                                    haptics.calendarSelect()
                                    calendarController.jumpToToday(today)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = palette.cardSoft,
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.40f))
                            ) {
                                Text(stringResource(R.string.a11y_today),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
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
                                Text(stringResource(R.string.a11y_add), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    manageTaskActions = !manageTaskActions
                                },
                            shape = CircleShape,
                            color = if (manageTaskActions) palette.accentSoft else palette.cardSoft,
                            border = BorderStroke(1.dp, if (manageTaskActions) palette.accent else palette.cardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = if (manageTaskActions) "Done managing tasks" else "Manage tasks",
                                    tint = if (manageTaskActions) palette.accent else palette.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Single Unified Tasks Section (Finished / Unfinished with streaks on rows)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardBg,
                border = BorderStroke(1.dp, palette.cardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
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

        val selectedDateTasks = tasksByDate[activeDateIsoForList].orEmpty()
        if (filteredAllTasks.isEmpty() && selectedDateTasks.isEmpty()) {
            item {
                VertexGlassCard {
                    Text(stringResource(R.string.ui_no_tasks_here_tap_add_to_schedule_one),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            if (selectedDateTasks.isNotEmpty()) {
                item(key = "vertex_planned_tasks_$activeDateIsoForList") {
                    val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList)
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "PLANNED TASKS (${selectedDateTasks.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
                            )
                            selectedDateTasks.forEachIndexed { idx, task ->
                                val isSkipped = !task.isCompleted &&
                                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = canCompleteSel && phase4Actions != null,
                                    isCompleted = task.isCompleted,
                                    isSkipped = isSkipped,
                                    shape = RoundedCornerShape(14.dp),
                                    liteMode = resolved.liteMode,
                                    reduceMotion = ExecutingTheme.reduceMotion,
                                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                    onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.cardBg)
                                            .clickable(enabled = canCompleteSel) {
                                                haptics.habitCheck(!task.isCompleted)
                                                onToggleTask(task)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSkipped && canCompleteSel && phase4Actions != null) {
                                            Surface(
                                                shape = RoundedCornerShape(99.dp),
                                                color = palette.accentSoft,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable {
                                                        haptics.buttonPress()
                                                        phase4Actions.unskipTask(task)
                                                    }
                                            ) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.accent,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (canCompleteSel) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (task.isCompleted) palette.accent else Color.Transparent)
                                                    .border(
                                                        width = 2.dp,
                                                        color = if (task.isCompleted) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        haptics.habitCheck(!task.isCompleted)
                                                        onToggleTask(task)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (task.isCompleted) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = stringResource(R.string.a11y_completed),
                                                        tint = palette.onAccent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (idx < selectedDateTasks.lastIndex) {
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

            if (remainingFilteredTasks.isNotEmpty()) {
                item {
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingFilteredTasks.forEachIndexed { idx, habit ->
                                val log = activeLogsForList[habit.id]
                                val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                VertexHabitRow(
                                    habit = habit,
                                    log = log,
                                    streak = streak,
                                    isCompleted = false,
                                    onCheck = { onCheckHabit(habit, activeDateIsoForList, false) },
                                    onClick = { onOpenHabitDetail(habit.id) },
                                    onEdit = { onEditHabit(habit) },
                                    onDelete = { onDeleteHabit(habit.id) },
                                    showEditActions = manageTaskActions,
                                    canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                    dateIso = activeDateIsoForList
                                )
                                if (idx < remainingFilteredTasks.lastIndex) {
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

            if (completedFilteredTasks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    completedTasksExpanded = !completedTasksExpanded
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed (${completedFilteredTasks.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (completedTasksExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = completedTasksExpanded) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    completedFilteredTasks.forEachIndexed { idx, habit ->
                                        val log = activeLogsForList[habit.id]
                                        val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                        VertexHabitRow(
                                            habit = habit,
                                            log = log,
                                            streak = streak,
                                            isCompleted = true,
                                            onCheck = { onCheckHabit(habit, activeDateIsoForList, true) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            onDelete = { onDeleteHabit(habit.id) },
                                            showEditActions = manageTaskActions,
                                            canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                            dateIso = activeDateIsoForList
                                        )
                                        if (idx < completedFilteredTasks.lastIndex) {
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

            if (skippedFilteredTasks.isNotEmpty()) {
                item {
                    var skippedTasksExpanded by rememberSaveable(activeDateIsoForList) { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    skippedTasksExpanded = !skippedTasksExpanded
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skipped (${skippedFilteredTasks.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (skippedTasksExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = skippedTasksExpanded) {
                            VertexGlassCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    skippedFilteredTasks.forEachIndexed { idx, habit ->
                                        val log = activeLogsForList[habit.id]
                                        val streak = statsByHabit[habit.id]?.currentStreak ?: 0
                                        VertexHabitRow(
                                            habit = habit,
                                            log = log,
                                            streak = streak,
                                            isCompleted = false,
                                            onCheck = { onCheckHabit(habit, activeDateIsoForList, false) },
                                            onClick = { onOpenHabitDetail(habit.id) },
                                            onEdit = { onEditHabit(habit) },
                                            onDelete = { onDeleteHabit(habit.id) },
                                            showEditActions = manageTaskActions,
                                            canComplete = HabitScheduleEngine.isCompletionAllowedForDateIso(activeDateIsoForList),
                                            dateIso = activeDateIsoForList
                                        )
                                        if (idx < skippedFilteredTasks.lastIndex) {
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
                        Text(stringResource(R.string.ui_current_streak_2), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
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
                        Text(stringResource(R.string.ui_longest_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(
                            text = "$longestStreak days",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }
            }
        }

        item(key = "vertex_bottom_spacer") {
            Spacer(Modifier.height(4.dp))
        }
        }
    }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = {
                Text(
                    text = formatFriendlyDateWithDay(targetDate, today),
                    color = palette.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_quick_actions_for_this_date),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                    VertexGlassCard(
                        onClick = {
                            haptics.buttonPress()
                            calendarController.selectDate(targetDate)
                            onAddForDate(targetDate)
                            longPressedDate = null
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent)
                            Text(stringResource(R.string.ui_create_task_habit_for_this_date), color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        VertexGlassCard(
                            onClick = {
                                haptics.buttonPress()
                                calendarController.selectDate(today)
                                longPressedDate = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.inkSecondary)
                                Text(stringResource(R.string.a11y_jump_to_today), color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text(stringResource(R.string.a11y_close), color = palette.accent)
                }
            }
        )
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
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    logsByDate: Map<String, Map<Long, HabitLogEntity>>,
    statsByHabit: Map<Long, HabitStatsSummary>,
    executionSummary: Triple<Int?, String, List<Float>>,
    today: LocalDate,
    widgetCtx: VertexWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    val statsListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(VertexStatsPeriod.WEEK) }

    val rangeDates = remember(today, period) {
        ((period.days - 1) downTo 0).map { today.minusDays(it.toLong()) }
    }
    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val logsByDate = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }

    val periodStats = remember(allHabits, allLogs, logsByDate, rangeDates, today, period) {
        val startDate = today.minusDays(period.days - 1L)
        val rangeSummary = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, startDate, today, today)
        val dailyRatios = rangeDates.map { d ->
            ExecutionStatsCalculator.summarizeDay(allHabits, logsByDate[d.toString()].orEmpty(), d, today).fraction
        }
        Triple(rangeSummary.completedCount, rangeSummary.ratePercent, dailyRatios)
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val currentTopStreak = remember(statsByHabit) { statsByHabit.values.maxOfOrNull { it.currentStreak } ?: 0 }
    val bestStreak = remember(statsByHabit) { statsByHabit.values.maxOfOrNull { it.longestStreak } ?: 0 }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        state = statsListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.ui_insights),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = palette.inkPrimary
            )
        }

        item(key = "vertex_stats_widgets") {
            VertexWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = statsListState,
                showHeaderWhenEmpty = false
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VertexGlassCard(modifier = Modifier.weight(1.1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val displayRate = periodStats.second
                        Text(
                            text = displayRate?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (displayRate != null) palette.accent else palette.inkSecondary
                        )
                        Text(
                            text = if (displayRate != null) "Completion Rate" else "No tasks yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${currentTopStreak}d",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.flameOrange
                        )
                        Text(stringResource(R.string.ui_current_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
                VertexGlassCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${bestStreak}d",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.ui_best_streak), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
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
                    Text(stringResource(R.string.ui_performance_curve),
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
                                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f))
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
                Text(stringResource(R.string.ui_habit_breakdown),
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
                        VertexCategoryTile(
                            iconKey = habit.iconKey,
                            category = habit.category,
                            size = 40.dp,
                            habitName = habit.name,
                            emoji = habit.emoji,
                            colorKey = habit.colorKey,
                            customColorHex = habit.customColorHex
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

            item(key = "vertex_vs_past_you") {
                val curSettings = ExecutingTheme.settings
                `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                    allHabits = allHabits,
                    allLogs = allLogs,
                    focusSessions = emptyList(),
                    routines = emptyList(),
                    weights = curSettings.scoreWeights,
                    firstDayOfWeek = curSettings.resolvedFirstDayOfWeek()
                )
            }
            item(key = "vertex_at_risk_habits") {
                val curSettings = ExecutingTheme.settings
                val phase4 = LocalPhase4Actions.current
                `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                    habits = activeHabits,
                    logs = allLogs,
                    dismissedKeys = curSettings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
                )
            }

            item(key = "vertex_more_insights_toggle") {
                VertexGlassCard(
                    onClick = {
                        haptics.buttonPress()
                        moreInsightsExpanded = !moreInsightsExpanded
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_more_insights),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (moreInsightsExpanded) {
                item(key = "vertex_more_score") {
                    VertexExecutionScoreCard(
                        scorePercent = executionSummary.first,
                        deltaLabel = executionSummary.second,
                        barHeights = executionSummary.third
                    )
                }
            }

            item(key = "vertex_insights_bottom_spacer") {
                Spacer(Modifier.height(4.dp))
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
    executionSummary: Triple<Int?, String, List<Float>>,
    bottomClearance: Dp = 104.dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenSubScreen: (VertexSettingsSubScreen) -> Unit,
    onOpenJournal: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalExecutingHaptics.current

    var searchQuery by remember { mutableStateOf("") }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }

    var avatarBitmap by remember(settings.profilePhotoPath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val vertexPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val displayName = settings.userName.ifBlank { "Builder" }
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "EX" }

    val vertexLibraryAction = LocalPhase4Actions.current?.openLibrary
    val settingsItems = remember(settings.appEdition, goalsCount, palette.accent, vertexLibraryAction) {
        listOf(
            VertexSettingsNavItem("Executing Premium", "Free", Icons.Outlined.AutoAwesome, Color(0xFF8B5CF6), null, onOpenPremiumPlans),
            VertexSettingsNavItem("Ranks & Rewards", "", Icons.Outlined.EmojiEvents, Color(0xFFF59E0B), null, onOpenRanksAndRewards),
            VertexSettingsNavItem("Appearance", "", Icons.Outlined.Palette, palette.accent, null) {
                onOpenSubScreen(VertexSettingsSubScreen.APPEARANCE)
            },
            VertexSettingsNavItem("Design Edition", "", Icons.Outlined.Style, Color(0xFF10B981), null) {
                onOpenSubScreen(VertexSettingsSubScreen.DESIGN_EDITION)
            },
            VertexSettingsNavItem("Notifications", "", Icons.Outlined.NotificationsActive, Color(0xFFF59E0B), null) {
                onOpenSubScreen(VertexSettingsSubScreen.NOTIFICATIONS)
            },
            VertexSettingsNavItem("Privacy & Security", "", Icons.Outlined.Security, Color(0xFF84CC16), null) {
                onOpenSubScreen(VertexSettingsSubScreen.PRIVACY_SECURITY)
            },
            VertexSettingsNavItem("Data & Backup", "", Icons.Outlined.Backup, Color(0xFF06B6D4), null) {
                onOpenSubScreen(VertexSettingsSubScreen.DATA_BACKUP)
            },
            VertexSettingsNavItem("About Executing", "", Icons.Outlined.Info, Color(0xFF3B82F6), null) {
                onOpenSubScreen(VertexSettingsSubScreen.ABOUT)
            },
            VertexSettingsNavItem("Journal", "", Icons.Outlined.Book, Color(0xFFEC4899), null, onOpenJournal),
            VertexSettingsNavItem("Goals & Milestones", "", Icons.Outlined.Flag, Color(0xFFF97316), null, onOpenGoals),
            VertexSettingsNavItem("Templates Library", "", Icons.Outlined.GridView, Color(0xFF22C55E), null, onOpenTemplates),
            VertexSettingsNavItem("EXECUTING Library", "Books & applied learning", Icons.Outlined.Book, Color(0xFF8B5CF6), null) {
                vertexLibraryAction?.invoke()
            }
        )
    }

    val filteredItems = remember(settingsItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) settingsItems else settingsItems.filter {
            q in it.title.lowercase() || q in it.subtitle.lowercase()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.ui_search_settings)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.a11y_search_settings),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.a11y_clear_search),
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Profile Card (1172.png Screen 1)
        item {
            val vertexPhase4 = LocalPhase4Actions.current
            val vertexMaxAura = vertexPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        MaxAuraAvatarFrame(
                            enabled = vertexMaxAura,
                            size = 56.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.cardSoft)
                                    .border(1.5.dp, palette.accent.copy(alpha = 0.65f), CircleShape)
                                    .clickable { vertexPhotoController.openActionMenu() },
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = avatarBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = stringResource(R.string.a11y_profile_avatar),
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
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.a11y_edit_profile),
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = vertexPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = vertexPhase4?.featuredBadgeRank,
                    maxAuraActive = vertexMaxAura,
                    onClick = onOpenRanksAndRewards
                )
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

        // Appearance Toggles + Navigation
        item {
            Text(stringResource(R.string.ui_appearance_2),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = palette.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.Bolt,
                        tint = palette.accent,
                        title = "Lite Mode",
                        subtitle = "Simplify glass & motion for speed",
                        checked = settings.liteMode,
                        onCheckedChange = { enabled ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(liteMode = enabled) }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.VolumeUp,
                        tint = palette.accent,
                        title = "Sound Effects",
                        subtitle = "",
                        checked = settings.focusSoundEnabled,
                        onCheckedChange = { enabled ->
                            haptics.buttonPress()
                            onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        tint = palette.accent,
                        title = "Haptic Feedback",
                        subtitle = "",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings {
                                it.copy(
                                    hapticsEnabled = enabled,
                                    hapticIntensity = if (enabled) HapticIntensity.STANDARD else HapticIntensity.OFF
                                )
                            }
                            if (enabled) {
                                haptics.updateConfig(true, HapticIntensity.STANDARD)
                                haptics.buttonPress()
                            }
                        }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_week_starts_on), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_calendar_weekly_charts), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "Mon", 7 to "Sun", 0 to "Auto").forEach { (dayVal, label) ->
                                val selected = settings.weekStartDay == dayVal
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) palette.accent else palette.cardSoft,
                                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.cardBorder),
                                    modifier = Modifier.clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.copy(weekStartDay = dayVal) }
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.onAccent else palette.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped Settings List
        val groupedSections = if (searchQuery.isNotBlank()) {
            listOf("RESULTS" to filteredItems)
        } else {
            val byTitle = settingsItems.associateBy { it.title }
            listOf(
                "ACCOUNT & MEMBERSHIP" to listOfNotNull(
                    byTitle["Executing Premium"]
                ),
                "APPEARANCE & NOTIFICATIONS" to listOfNotNull(
                    byTitle["Appearance"],
                    byTitle["Design Edition"],
                    byTitle["Notifications"]
                ),
                "TOOLS" to listOfNotNull(
                    byTitle["Templates Library"],
                    byTitle["Goals & Milestones"],
                    byTitle["Journal"]
                ),
                "DATA, BACKUP & ABOUT" to listOfNotNull(
                    byTitle["Data & Backup"],
                    byTitle["Privacy & Security"],
                    byTitle["About Executing"],
                    byTitle["Ranks & Rewards"]
                )
            )
        }
        groupedSections.forEach { (sectionTitle, sectionItems) ->
            if (sectionItems.isNotEmpty()) {
                item(key = "vertex_settings_group_$sectionTitle") {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    VertexGlassCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            sectionItems.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.buttonPress()
                                            item.onClick()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(item.tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = item.tint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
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
                                if (idx < sectionItems.lastIndex) {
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
        }
    }

    if (showProfileDialog) {
        var nameInput by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = palette.cardBg.copy(alpha = 0.98f),
            titleContentColor = palette.inkPrimary,
            title = { Text(stringResource(R.string.ui_edit_profile), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { vertexPhotoController.openActionMenu() },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                        ) {
                            Text(if (settings.profilePhotoPath.isNotBlank()) "Photo Options" else "Choose Photo")
                        }
                    }
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(stringResource(R.string.ui_your_name)) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.saveSuccess()
                        onUpdateSettings {
                            it.copy(userName = nameInput.trim())
                        }
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
                ) {
                    Text(stringResource(R.string.ui_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary)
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
    bottomClearance: Dp,
    onBack: () -> Unit,
    onNavigateSubScreen: (VertexSettingsSubScreen) -> Unit,
    onRequestNotifPermission: () -> Unit,
    onOpenFontStudio: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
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
                        contentDescription = stringResource(R.string.a11y_back),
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
                    contentDescription = stringResource(R.string.a11y_toggle_dark_light_mode),
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        when (subScreen) {
            VertexSettingsSubScreen.APPEARANCE -> VertexAppearanceScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onOpenFontStudio = onOpenFontStudio,
                onOpenAppearanceStudio = onOpenAppearanceStudio,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DESIGN_EDITION -> VertexDesignEditionScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.NOTIFICATIONS -> VertexNotificationsScreen(
                settings = settings,
                notificationsGranted = notificationsGranted,
                bottomClearance = bottomClearance,
                onRequestNotifPermission = onRequestNotifPermission,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.PRIVACY_SECURITY -> VertexPrivacySecurityScreen(
                settings = settings,
                bottomClearance = bottomClearance,
                onUpdateSettings = onUpdateSettings
            )

            VertexSettingsSubScreen.DATA_BACKUP -> VertexDataBackupScreen(
                habitsCount = activeHabits.size,
                logsCount = allLogs.size,
                bottomClearance = bottomClearance,
                onOpenBackup = onOpenBackup
            )

            VertexSettingsSubScreen.ABOUT -> VertexAboutScreen(
                bottomClearance = bottomClearance,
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
    bottomClearance: Dp,
    onOpenFontStudio: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var transparencyDraft by remember(settings.glassIntensity) { mutableFloatStateOf(settings.glassIntensity) }
    var blurDraft by remember(settings.animationIntensity) { mutableFloatStateOf(settings.animationIntensity) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Theme Mode (Light / Dark / System)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.ui_theme_mode_2), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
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

        // Accent Color (Theme Default + 6 curated swatches + Color Vibrancy + Reset)
        item {
            val vertexAccents = remember { ThemeAccentCatalog.optionsFor(AppEdition.VERTEX) }
            val curatedAccents = remember(vertexAccents) { vertexAccents.drop(1) }
            val currentAccentId = settings.selectedAccentIdFor(AppEdition.VERTEX)
            val isDefaultAccent = settings.isThemeDefaultAccent(AppEdition.VERTEX)
            val storedVibrancy = remember(settings.editionVibrancies) {
                settings.vibrancyFor(AppEdition.VERTEX)
            }
            var vibrancyDraft by remember(storedVibrancy) { mutableFloatStateOf(storedVibrancy) }
            val previewSwatch = remember(palette.isDark, currentAccentId, vibrancyDraft) {
                ThemeAccentCatalog.resolveColor(
                    edition = AppEdition.VERTEX,
                    isDark = palette.isDark,
                    selectedId = currentAccentId,
                    accentIntensity = vibrancyDraft
                )
            }
            val vibrancyPercent = (vibrancyDraft * 100f).roundToInt().coerceIn(0, 200)
            val isDefaultVibrancy = abs(vibrancyDraft - ColorVibrancyEngine.DEFAULT_VIBRANCY) < 0.005f
            val isCustomized = !isDefaultAccent || !isDefaultVibrancy
            val resolvedAppearance = ExecutingTheme.resolved

            VertexGlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_accent_color_2),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCustomized) {
                                if (resolvedAppearance.liteMode) palette.cardSoft else previewSwatch.copy(alpha = 0.15f)
                            } else {
                                palette.cardSoft
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .border(1.dp, if (isCustomized) previewSwatch.copy(alpha = 0.6f) else palette.cardBorder, RoundedCornerShape(999.dp))
                                .clickable(enabled = isCustomized) {
                                    haptics.segmentSwitch()
                                    vibrancyDraft = ColorVibrancyEngine.DEFAULT_VIBRANCY
                                    onUpdateSettings { it.withResetEditionCustomization(AppEdition.VERTEX) }
                                }
                        ) {
                            Text(stringResource(R.string.a11y_reset),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isCustomized) previewSwatch else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    val defaultSwatch = remember(palette.isDark, vibrancyDraft) {
                        ThemeAccentCatalog.resolveColor(
                            edition = AppEdition.VERTEX,
                            isDark = palette.isDark,
                            selectedId = THEME_DEFAULT_ACCENT_ID,
                            accentIntensity = vibrancyDraft
                        )
                    }
                    val defaultOnSwatch = resolveAccentOnColor(defaultSwatch)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(defaultSwatch)
                                .border(
                                    width = if (isDefaultAccent) 2.2.dp else 1.dp,
                                    color = if (isDefaultAccent) palette.inkPrimary else palette.cardBorder,
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = "Theme default accent" }
                                .clickable {
                                    haptics.segmentSwitch()
                                    onUpdateSettings { it.withEditionAccent(AppEdition.VERTEX, null) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDefaultAccent) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = defaultOnSwatch, modifier = Modifier.size(15.dp))
                            }
                        }

                        curatedAccents.forEach { opt ->
                            val selected = !isDefaultAccent && currentAccentId == opt.id
                            val swatch = remember(opt, palette.isDark, vibrancyDraft) {
                                ColorVibrancyEngine.apply(opt.colorFor(palette.isDark), palette.isDark, vibrancyDraft)
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) palette.inkPrimary else palette.cardBorder,
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = opt.label }
                                    .clickable {
                                        haptics.segmentSwitch()
                                        onUpdateSettings { it.withEditionAccent(AppEdition.VERTEX, opt.id) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = resolveAccentOnColor(swatch),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Color Vibrancy Slider (0-200%)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_color_vibrancy), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(
                                text = "$vibrancyPercent%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = previewSwatch
                            )
                        }
                        Slider(
                            value = vibrancyDraft,
                            onValueChange = { vibrancyDraft = it.coerceIn(ColorVibrancyEngine.MIN_VIBRANCY, ColorVibrancyEngine.MAX_VIBRANCY) },
                            onValueChangeFinished = {
                                onUpdateSettings { it.withEditionVibrancy(AppEdition.VERTEX, vibrancyDraft) }
                            },
                            valueRange = ColorVibrancyEngine.MIN_VIBRANCY..ColorVibrancyEngine.MAX_VIBRANCY,
                            colors = SliderDefaults.colors(
                                thumbColor = previewSwatch,
                                activeTrackColor = previewSwatch,
                                inactiveTrackColor = palette.cardBorder
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0.0f to "0%", 0.5f to "50%", 1.0f to "100%", 1.5f to "150%", 2.0f to "200%").forEach { (stopVal, stopLabel) ->
                                val selected = abs(vibrancyDraft - stopVal) < 0.04f
                                Text(
                                    text = stopLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                    color = if (selected) palette.inkPrimary else palette.inkSecondary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected && !resolvedAppearance.liteMode) previewSwatch.copy(alpha = 0.16f) else palette.cardSoft)
                                        .border(1.dp, if (selected) previewSwatch else palette.cardBorder, RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.segmentSwitch()
                                            vibrancyDraft = stopVal
                                            onUpdateSettings { it.withEditionVibrancy(AppEdition.VERTEX, stopVal) }
                                        }
                                        .padding(vertical = 5.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transparency & Blur Intensity sliders (1172.png Screen 2)
        item {
            VertexGlassCard {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(stringResource(R.string.ui_transparency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = transparencyDraft,
                        onValueChange = { transparencyDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(glassIntensity = transparencyDraft) }
                        },
                        valueRange = 0.2f..1.0f,
                        modifier = Modifier.height(34.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_subtle), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(stringResource(R.string.ui_strong), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))

                    Text(stringResource(R.string.ui_blur_intensity), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    Slider(
                        value = blurDraft,
                        onValueChange = { blurDraft = it },
                        onValueChangeFinished = {
                            onUpdateSettings { it.copy(blurIntensity = blurDraft) }
                        },
                        valueRange = 0.2f..1.2f,
                        modifier = Modifier.height(34.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.cardSoft
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.ui_low), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        Text(stringResource(R.string.ui_high), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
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
                        Text(stringResource(R.string.ui_font_style), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(settings.fontChoice.tagline, style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                    Text(stringResource(R.string.ui_aa), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                }
            }
        }

        item {
            VertexGlassCard(onClick = onOpenAppearanceStudio) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_appearance_studio), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        Text(
                            "Density (${settings.cardDensity.label}), Launcher Icon & Display",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                    Text(stringResource(R.string.ui_open_2), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.accent)
                }
            }
        }
    }
}

/* --- 6b. Vertex Design Edition (1172.png Screen 3) --- */
@Composable
private fun VertexDesignEditionScreen(
    settings: AppSettings,
    bottomClearance: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val haptics = LocalExecutingHaptics.current
    var previewEdition by remember(settings.appEdition) { mutableStateOf(settings.appEdition) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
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
                VertexMountainHeroArt(
                    modifier = Modifier.fillMaxSize(),
                    accentOverride = when (previewEdition) {
                        AppEdition.CLASSIC -> Color(0xFF64748B)
                        AppEdition.NEON -> Color(0xFF00F0FF)
                        AppEdition.LUMINA -> Color(0xFF7C3AED)
                        AppEdition.MOCHI -> Color(0xFF7B5BF2)
                        AppEdition.AURA -> Color(0xFF7364F0)
                        AppEdition.VERTEX -> palette.accent
                    }
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Vertex Edition"
                            AppEdition.NEON -> "Neon Edition"
                            AppEdition.LUMINA -> "Lumina Edition"
                            AppEdition.MOCHI -> "Mochi Edition"
                            AppEdition.AURA -> "Aura Edition"
                            AppEdition.CLASSIC -> "EXECUTING Basic"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = when (previewEdition) {
                            AppEdition.VERTEX -> "Performance & Discipline"
                            AppEdition.NEON -> "Futuristic & Electric"
                            AppEdition.LUMINA -> "Pastel Sunrise & Clarity"
                            AppEdition.MOCHI -> "Soft 3D Claymorphism"
                            AppEdition.AURA -> "Alabaster Lavender Frost"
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
                            Text(stringResource(R.string.a11y_active), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
            }
        }

        // Edition Preview strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_edition_preview), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cards = listOf(
                        Triple(AppEdition.CLASSIC, "Basic", listOf(Color(0xFF1F242D), Color(0xFF0A0C10))),
                        Triple(AppEdition.VERTEX, "Vertex", listOf(Color(0xFF2B6018), Color(0xFF070C07))),
                        Triple(AppEdition.NEON, "Neon", listOf(Color(0xFF00B8D9), Color(0xFF2D1658))),
                        Triple(AppEdition.LUMINA, "Lumina", listOf(Color(0xFF8B5CF6), Color(0xFFFFD8C2))),
                        Triple(AppEdition.MOCHI, "Mochi", listOf(Color(0xFF8B5CF6), Color(0xFFF3EEFC))),
                        Triple(AppEdition.AURA, "Aura", listOf(Color(0xFF7364F0), Color(0xFFF7F6FC)))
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
                    Text(stringResource(R.string.ui_edition_features), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                    val features = when (previewEdition) {
                        AppEdition.VERTEX -> listOf(
                            "Obsidian-Emerald Glass UI",
                            "Customizable Neon Accent",
                            "Live Execution Score Card",
                            "Dedicated Settings & Widgets Suite",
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
                        AppEdition.MOCHI -> listOf(
                            "Soft 3D Claymorphism Visual Suite",
                            "Original 3D Icons & Clay Illustrations",
                            "Universal Modular Drag & Resize Widgets",
                            "Expandable Weekly-to-Monthly Calendar",
                            "All 6 Schedule Frequencies"
                        )
                        AppEdition.AURA -> listOf(
                            "Alabaster & Lavender Frost Aesthetic",
                            "Execution Score & Top 3 Priorities",
                            "5-Day Habit Matrix & Vertical Timeline",
                            "30-Day Heatmap & Category Breakdown",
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
    bottomClearance: Dp,
    onRequestNotifPermission: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    var showDebriefTimePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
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
            Text(stringResource(R.string.ui_notification_types), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        tint = palette.accent,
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
                            .clickable { showDebriefTimePicker = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.ui_notification_time), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_daily_debrief_time), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        Text(
                            text = "${formatTime12Hour(settings.dailyDebriefTimeMinutes)} >",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.WbSunny,
                        tint = Color(0xFFF59E0B),
                        title = "Morning Summary",
                        subtitle = formatTime12Hour(settings.morningSummaryTimeMinutes.coerceIn(0, 1439)),
                        checked = settings.morningSummaryEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(morningSummaryEnabled = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.Nightlight,
                        tint = Color(0xFF84CC16),
                        title = "Quiet Hours",
                        subtitle = "${formatTime12Hour(settings.quietHoursStartMinutes)} – ${formatTime12Hour(settings.quietHoursEndMinutes)}",
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    VertexSwitchRow(
                        icon = Icons.Outlined.AutoAwesome,
                        tint = palette.accent,
                        title = "Daily Quotes",
                        subtitle = "Show daily execution prompt on Home",
                        checked = settings.showDailyQuotes,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showDailyQuotes = v) } }
                    )

                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))

                    var showVertexSavedQuotes by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVertexSavedQuotes = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_saved_quotes),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${`in`.evorez.executing.domain.engine.DailyQuoteCatalog.resolveFavoriteQuotes(settings.favoriteQuoteIds).size} saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = palette.inkMuted
                        )
                    }
                    if (showVertexSavedQuotes) {
                        `in`.evorez.executing.ui.components.SavedQuotesSheet(
                            favoriteQuoteIds = settings.favoriteQuoteIds,
                            onRemoveFavorite = { quoteId ->
                                onUpdateSettings { cur ->
                                    cur.copy(favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.removeFavoriteIds(cur.favoriteQuoteIds, quoteId))
                                }
                            },
                            onDismiss = { showVertexSavedQuotes = false }
                        )
                    }
                }
            }
        }
    }

    if (showDebriefTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = settings.dailyDebriefTimeMinutes,
            onDismiss = { showDebriefTimePicker = false },
            onConfirm = { h, m ->
                onUpdateSettings { it.copy(dailyDebriefTimeMinutes = h * 60 + m) }
                showDebriefTimePicker = false
            }
        )
    }
}

/* --- 6d. Vertex Privacy & Security (1172.png Screen 5) --- */
@Composable
private fun VertexPrivacySecurityScreen(
    settings: AppSettings,
    bottomClearance: Dp,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    var lockStatusMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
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
                        onCheckedChange = { enable ->
                            AppLockManager.requestAppLockToggle(
                                context = context,
                                activity = activity,
                                desiredEnabled = enable,
                                onUpdateSettings = onUpdateSettings,
                                onStatusMessage = { lockStatusMessage = it }
                            )
                        }
                    )
                    if (lockStatusMessage != null) {
                        Text(
                            text = lockStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExecutingTheme.colors.warning,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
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
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexSwitchRow(
                        icon = Icons.Outlined.EditNote,
                        tint = palette.accent,
                        title = "Show Journal Previews",
                        subtitle = if (settings.appLockEnabled) "Disabled while App Lock is active" else "Preview journal snippets on calendar & timeline",
                        checked = settings.showJournalPreviews && !settings.appLockEnabled,
                        onCheckedChange = { v ->
                            if (!settings.appLockEnabled) {
                                onUpdateSettings { it.copy(showJournalPreviews = v) }
                            }
                        }
                    )
                }
            }
        }

        item {
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.Policy,
                        tint = Color(0xFF84CC16),
                        title = "100% Local-First Storage",
                        subtitle = "No cloud tracking or analytics"
                    ) {
                        Toast.makeText(context, "All data stays stored locally on your device.", Toast.LENGTH_SHORT).show()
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
    bottomClearance: Dp,
    onOpenBackup: () -> Unit
) {
    val palette = LocalVertexColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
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
                            Text(stringResource(R.string.ui_local_vault), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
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
                        Text(stringResource(R.string.ui_open_backup_restore), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            val vertexCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
            VertexGlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VertexActionRow(
                        icon = Icons.Outlined.CloudQueue,
                        tint = palette.accent,
                        title = "Account & Cloud Backup",
                        subtitle = "Google Sign-In, Drive appDataFolder backup & recovery",
                        onClick = { vertexCloudAction?.invoke() ?: onOpenBackup() }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.55f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    VertexActionRow(
                        icon = Icons.Outlined.CloudUpload,
                        tint = palette.accent,
                        title = "Backup File, Spreadsheet & Google Drive",
                        subtitle = "Create local backups or link Google Drive export",
                        onClick = onOpenBackup
                    )
                }
            }
        }
    }
}

/* --- 6g. Vertex About Executing (1172.png Screen 8) --- */
@Composable
private fun VertexAboutScreen(
    bottomClearance: Dp,
    onOpenLicenses: () -> Unit
) {
    val palette = LocalVertexColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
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
                Text(stringResource(R.string.ui_executing),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = palette.inkPrimary
                )
                Text(stringResource(R.string.ui_version_1_6_0_vertex_edition),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
                Text(stringResource(R.string.ui_minimal_powerful_yours),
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
                        subtitle = "v1.6.0 · Vertex Special Edition"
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
                    Text(stringResource(R.string.ui_thank_you_for_being_part_of_executing),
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
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalVertexColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = if (subtitle.isBlank()) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
            }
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

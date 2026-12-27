package `in`.evorez.executing.ui.screens.neon

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.HapticIntensity
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.HabitRhythmPulsePill
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.MaxAuraAvatarFrame
import `in`.evorez.executing.ui.components.ProfileFeaturedBadgeStrip
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.formatFriendlyDateWithDay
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
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private enum class NeonHabitsFilter(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    PAUSED("Paused")
}

private enum class NeonStatusPeriod(val label: String, val days: Long) {
    WEEK("This Week", 7L),
    MONTH("30 Days", 30L),
    QUARTER("90 Days", 90L)
}

@Composable
fun NeonEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allHabits: List<HabitEntity> = activeHabits,
    allTasks: List<TaskEntity> = emptyList(),
    allBlocks: List<PlannerBlockEntity> = emptyList(),
    routines: List<RoutineWithHabits> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity> = emptyList(),
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit = {},
    onArchiveHabit: (Long, Boolean) -> Unit = { _, _ -> },
    onToggleTopThree: (HabitEntity) -> Unit = {},
    onToggleTask: (TaskEntity) -> Unit = {},
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit = {},
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit = {},
    onOpenTrackers: () -> Unit = {},
    onOpenWeeklyReview: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    focusCallbacks: FocusControllerCallbacks? = null
) {
    val resolved = ExecutingTheme.resolved
    val palette = remember(resolved.isDark, resolved.editionAccentId, resolved.accentIntensity) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.NEON,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        neonColorsFor(isDark = resolved.isDark, accentOverride = accentOverride)
    }
    var selectedTab by rememberSaveable { mutableStateOf(NeonTab.HOME) }
    var showFocusTab by rememberSaveable { mutableStateOf(false) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showCreateHabit by rememberSaveable { mutableStateOf(false) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }

    val neonWidgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.NEON)
    }
    val rawNeonBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, allBlocks, focusSessions, trackers, trackerLogs, journalEntries, goals, rankingState) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allHabits = allHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            allBlocks = allBlocks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs,
            journalEntries = journalEntries,
            goals = goals.map { it.goal },
            rankingState = rankingState
        )
    }
    val sharedNeonMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawNeonBoardData)
    val neonBoardData = remember(rawNeonBoardData, sharedNeonMetrics) {
        rawNeonBoardData.copy(precomputedMetrics = sharedNeonMetrics)
    }
    val neonWidgetCtx = NeonWidgetHostContext(
        layout = neonWidgetLayout,
        data = neonBoardData,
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
            onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.NEON, next) }
        },
        onToggleHabitToday = { h -> onToggleHabitOnDate(h, LocalDate.now().toString()) },
        onToggleTask = onToggleTask,
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = onOpenFocus,
        onOpenHabits = { selectedTab = NeonTab.HABITS },
        onOpenInsights = { selectedTab = NeonTab.STATUS },
        onOpenGoals = onOpenGoals,
        onLogHydration = {
            val todayIso = LocalDate.now().toString()
            val water = trackers.firstOrNull {
                it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
            } ?: trackers.firstOrNull()
            if (water != null) {
                val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
                val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
                onLogTrackerValue(water.id, todayIso, cur + delta)
            }
        },
        onToggleDiscipline = {
            onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
        }
    )
    val dismissSnackbar = LocalDismissSnackbar.current
    LaunchedEffect(selectedTab, showCreateHabit) {
        dismissSnackbar()
    }
    var editingHabitId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingHabit = remember(editingHabitId, allHabits) {
        editingHabitId?.let { id -> allHabits.firstOrNull { it.id == id } }
    }

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && (showCreateHabit || showFocusTab || selectedTab != NeonTab.HOME)) {
        if (showCreateHabit) {
            showCreateHabit = false
            editingHabitId = null
        } else if (showFocusTab) {
            showFocusTab = false
        } else {
            selectedTab = NeonTab.HOME
        }
    }

    val currentSettings = ExecutingTheme.settings
    val effectiveNeonSettings = remember(currentSettings, selectedTab, showCreateHabit, showFocusTab) {
        if (selectedTab == NeonTab.HOME && !showCreateHabit && !showFocusTab) {
            currentSettings.copy(autoHideNavOnScroll = false)
        } else {
            currentSettings
        }
    }

    CompositionLocalProvider(
        LocalNeonColors provides palette,
        LocalAppSettings provides effectiveNeonSettings
    ) {
        EditionFloatingPillShell(
            showNavBar = !showCreateHabit,
            litePillBackgroundColor = palette.navBg.copy(alpha = 1f),
            litePillBorderColor = palette.cardBorder,
            glassTintColor = palette.navBg.copy(alpha = if (palette.isDark) 0.46f else 0.54f),
            resetKey = Triple(selectedTab, showCreateHabit, showFocusTab),
            navBarContent = { onInteractionChanged ->
                NeonBottomNavBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        showCreateHabit = false
                        showFocusTab = false
                        editingHabitId = null
                        selectedTab = tab
                    },
                    hostedInExternalPill = true,
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar,
                    isFocusSelected = showFocusTab,
                    onSelectFocus = {
                        showCreateHabit = false
                        editingHabitId = null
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
                NeonBackdropCanvas()

                if (showFocusTab && !showCreateHabit) {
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
                    if (!showCreateHabit && (selectedTab == NeonTab.HOME || selectedTab == NeonTab.HABITS)) {
                        NeonTopBrandBar(
                            isDark = palette.isDark,
                            profilePhotoPath = settings.profilePhotoPath,
                            userName = settings.userName,
                            onToggleTheme = { onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) } },
                            onLongPressThemeToggle = onOpenAppearanceStudio,
                            onOpenNotifications = onOpenNotifications,
                            onOpenSettings = onOpenSettings,
                            showRankBadge = selectedTab == NeonTab.HOME,
                            rankingState = rankingState,
                            rewardsSnapshot = rewardsSnapshot,
                            onOpenRanksAndRewards = onOpenRanksAndRewards
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (showCreateHabit) {
                            val todayForEdit = rememberCurrentLocalDate()
                            val rescuedDates = ExecutingTheme.settings
                            val editingStreak = remember(editingHabit, allLogs, todayForEdit, rescuedDates) {
                                editingHabit?.let { h ->
                                    StreakCalculator.calculate(
                                        h,
                                        allLogs.filter { it.habitId == h.id },
                                        todayForEdit,
                                        rescuedDates
                                    ).currentStreak
                                } ?: 0
                            }
                            NeonCreateHabitScreen(
                                initial = editingHabit,
                                currentStreak = editingStreak,
                                defaultDateIso = selectedDateIso,
                                bottomClearance = bottomClearance,
                                trackers = trackers,
                                habitLogs = allLogs,
                                trackerLogs = trackerLogs,
                                waterCupSizeMl = settings.waterCupSizeMl,
                                onCancelEdit = {
                                    showCreateHabit = false
                                    editingHabitId = null
                                },
                                onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                onSave = { habit ->
                                    onSaveHabit(habit)
                                    if (habit.reminderEnabled) onEnsureRemindersEnabled()
                                    showCreateHabit = false
                                    editingHabitId = null
                                }
                            )
                        } else {
                            when (selectedTab) {
                                NeonTab.HOME -> NeonHomeTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    journalEntries = journalEntries,
                                    trackerLogs = trackerLogs,
                                    selectedDateIso = selectedDateIso,
                                    bottomClearance = bottomClearance,
                                    widgetCtx = neonWidgetCtx,
                                    onSelectDateIso = { selectedDateIso = it },
                                    onToggleHabitOnDate = onToggleHabitOnDate,
                                    onToggleTask = onToggleTask,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onOpenAdd = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenFocus = onOpenFocus,
                                    onOpenPlan = { selectedTab = NeonTab.PLAN },
                                    onOpenProfile = { selectedTab = NeonTab.PROFILE }
                                )

                                NeonTab.HABITS -> NeonHabitsTab(
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    trackers = trackers,
                                    trackerLogs = trackerLogs,
                                    journalEntries = journalEntries,
                                    appLockEnabled = settings.appLockEnabled,
                                    selectedDateIso = selectedDateIso,
                                    widgetCtx = neonWidgetCtx,
                                    bottomClearance = bottomClearance,
                                    onToggleHabitOnDate = onToggleHabitOnDate,
                                    onToggleTask = onToggleTask,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { habit ->
                                        editingHabitId = habit.id
                                        showCreateHabit = true
                                    },
                                    onArchiveHabit = onArchiveHabit,
                                    onDeleteHabit = onDeleteHabit,
                                    onOpenAdd = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenAddForDate = { d ->
                                        selectedDateIso = d.toString()
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenJournal = onOpenJournal
                                )

                                NeonTab.PLAN -> NeonPlanTab(
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    allBlocks = allBlocks,
                                    goals = goals,
                                    routines = routines,
                                    journalEntries = journalEntries,
                                    appLockEnabled = settings.appLockEnabled,
                                    selectedDateIso = selectedDateIso,
                                    widgetCtx = neonWidgetCtx,
                                    bottomClearance = bottomClearance,
                                    onSelectDateIso = { selectedDateIso = it },
                                    onToggleHabitOnDate = onToggleHabitOnDate,
                                    onToggleTask = onToggleTask,
                                    onToggleTopThree = onToggleTopThree,
                                    onOpenNumericLog = onOpenNumericLog,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onEditHabit = { habit ->
                                        editingHabitId = habit.id
                                        showCreateHabit = true
                                    },
                                    onDeleteHabit = onDeleteHabit,
                                    onOpenAddForDate = {
                                        editingHabitId = null
                                        showCreateHabit = true
                                    },
                                    onOpenGoals = onOpenGoals,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onOpenTemplates = onOpenTemplates
                                )

                                NeonTab.STATUS -> NeonStatusTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allHabits = allHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    goals = goals,
                                    journalEntries = journalEntries,
                                    trackers = trackers,
                                    trackerLogs = trackerLogs,
                                    focusSessions = focusSessions,
                                    widgetCtx = neonWidgetCtx,
                                    bottomClearance = bottomClearance,
                                    onOpenGoals = onOpenGoals,
                                    onOpenTrackers = onOpenTrackers,
                                    onOpenWeeklyReview = onOpenWeeklyReview,
                                    onOpenFocus = onOpenFocus
                                )

                                NeonTab.PROFILE -> NeonProfileTab(
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    goals = goals,
                                    journalEntries = journalEntries,
                                    trackerLogs = trackerLogs,
                                    focusSessions = focusSessions,
                                    bottomClearance = bottomClearance,
                                    onEnsureRemindersEnabled = onEnsureRemindersEnabled,
                                    onOpenFocus = onOpenFocus,
                                    onOpenGoals = onOpenGoals,
                                    onOpenAppearanceStudio = onOpenAppearanceStudio,
                                    onOpenBackup = onOpenBackup,
                                    onOpenSettings = onOpenSettings,
                                    onUpdateSettings = onUpdateSettings,
                                    onOpenRanksAndRewards = onOpenRanksAndRewards,
                                    onOpenPremiumPlans = onOpenPremiumPlans
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.NEON,
            currentLayout = neonWidgetLayout,
            data = neonBoardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(neonWidgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.NEON, next) }
                showWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(neonWidgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.NEON, next) }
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

private data class NeonWidgetHostContext(
    val layout: List<UniversalWidgetInstance>,
    val data: UniversalWidgetBoardData,
    val editMode: Boolean,
    val onEnterEditMode: () -> Unit,
    val onExitEditMode: () -> Unit,
    val onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    val onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    val onUpdateLayout: (List<UniversalWidgetInstance>) -> Unit,
    val onToggleHabitToday: (HabitEntity) -> Unit,
    val onToggleTask: (TaskEntity) -> Unit,
    val onOpenHabitDetail: (Long) -> Unit,
    val onOpenFocus: () -> Unit,
    val onOpenHabits: () -> Unit,
    val onOpenInsights: () -> Unit,
    val onOpenGoals: () -> Unit,
    val onLogHydration: () -> Unit,
    val onToggleDiscipline: () -> Unit
)

@Composable
private fun NeonWidgetSlot(
    ctx: NeonWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.NEON,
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
        onToggleTask = ctx.onToggleTask,
        onOpenHabitDetail = ctx.onOpenHabitDetail,
        onOpenFocus = ctx.onOpenFocus,
        onOpenHabits = ctx.onOpenHabits,
        onOpenInsights = ctx.onOpenInsights,
        onOpenGoals = ctx.onOpenGoals,
        onLogHydration = ctx.onLogHydration,
        onToggleDiscipline = ctx.onToggleDiscipline
    )
}

// =============================================================================
// TAB 1: HOME — NEON: OVERDRIVE COCKPIT
// =============================================================================

@Composable
private fun NeonHomeTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackerLogs: List<TrackerLogEntity>,
    selectedDateIso: String,
    bottomClearance: Dp = 104.dp,
    widgetCtx: NeonWidgetHostContext,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekDays = remember(selectedDate, firstDayOfWeek) {
        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        (0..6).map { monday.plusDays(it.toLong()) }
    }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateMap, selectedDateIso) { logsByDateMap[selectedDateIso].orEmpty() }

    val scheduledForDate = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
    }
    val completedForDate = remember(scheduledForDate, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        scheduledForDate.count {
            HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }
    val pct = if (scheduledForDate.isNotEmpty() && !selectedDate.isAfter(today)) ((completedForDate * 100f) / scheduledForDate.size).toInt() else 0

    val tasksForDate = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }

    val rescuedDates = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val todayScore = remember(
        selectedDate,
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights,
        today,
        hasHistory
    ) {
        if (!hasHistory) null
        else {
            ExecutionScoreCalculator.calculateForDate(
                date = selectedDate,
                habits = allHabits,
                logsForDate = allLogs.filter { it.dateIso == selectedDateIso },
                tasksForDate = allTasks.filter { it.dateIso == selectedDateIso },
                journalEntriesForDate = journalEntries.filter { it.dateIso == selectedDateIso },
                trackerLogsForDate = trackerLogs.filter { it.dateIso == selectedDateIso },
                weights = settings.scoreWeights,
                today = today
            ).totalScore
        }
    }

    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val nowMinutes = remember(today) { LocalTime.now().let { it.hour * 60 + it.minute } }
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
        allLogs,
        allTasks,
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
            habitLogs = allLogs,
            tasks = allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    val densityTokens = ExecutingTheme.density
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 4.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "neon_home_top_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "PINNED TOP",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        // Asymmetric Progress Bento (Large Ring + 3 Stacked Telemetry Cards)
        item(key = "neon_progress_bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonGlassCard(
                    cornerRadius = 20.dp,
                    borderBrush = Brush.linearGradient(
                        listOf(palette.cyan.copy(alpha = 0.65f), palette.violet.copy(alpha = 0.65f), palette.magenta.copy(alpha = 0.65f))
                    ),
                    modifier = Modifier.weight(1.05f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NeonProgressRing(
                            percent = pct,
                            subtitle = "DAILY COMPLETE",
                            size = 132.dp,
                            strokeDp = 12.dp,
                            hasData = scheduledForDate.isNotEmpty()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonBentoStatCard(
                        icon = Icons.Outlined.LocalFireDepartment,
                        accent = palette.flameOrange,
                        value = "$bestStreak Day",
                        label = "STREAK",
                        onClick = { phase4Actions?.openStreakDetails?.invoke() }
                    )
                    NeonBentoStatCard(
                        icon = Icons.Outlined.Bolt,
                        accent = palette.magenta,
                        value = todayScore?.let { "$it / 100" } ?: "—",
                        label = "EXECUTION SCORE"
                    )
                    NeonBentoStatCard(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.lime,
                        value = "$completedForDate / ${scheduledForDate.size}",
                        label = "MISSIONS DONE"
                    )
                }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "neon_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = activeHabits,
                    logs = allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "neon_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "neon_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        // 3) Compact 7-Day Cyber Strip
        item(key = "neon_week_strip") {
            NeonGlassCard(cornerRadius = 16.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatFriendlyDateWithDay(selectedDate, today).uppercase(),
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.7.sp,
                            color = palette.cyan
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedDate != today) {
                                Text(stringResource(R.string.ui_today),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = palette.lime,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptics.calendarSelect()
                                            onSelectDateIso(today.toString())
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(stringResource(R.string.ui_full_plan),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.magenta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        onOpenPlan()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayFmt = DateTimeFormatter.ofPattern("EEE")
                        weekDays.forEach { d ->
                            val iso = d.toString()
                            val selected = iso == selectedDateIso
                            val dayLogMap = logsByDateMap[iso].orEmpty()
                            val dayScheduled = HabitScheduleEngine.habitsForDate(allHabits, dayLogMap, d)
                            val dayDone = dayScheduled.isNotEmpty() && dayScheduled.all {
                                HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                            }
                            val dayPartial = !dayDone && dayScheduled.any {
                                HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(palette.violet.copy(alpha = 0.55f), palette.cyan.copy(alpha = 0.24f))
                                                    )
                                                )
                                                .border(1.1.dp, palette.cyan, RoundedCornerShape(12.dp))
                                        } else Modifier
                                    )
                                    .clickable {
                                        haptics.calendarSelect()
                                        onSelectDateIso(iso)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = d.format(dayFmt).uppercase(),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else palette.inkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .then(
                                            when {
                                                dayDone -> Modifier.background(palette.lime)
                                                dayPartial -> Modifier
                                                    .background(palette.cyan.copy(alpha = 0.22f))
                                                    .border(1.4.dp, palette.cyan, CircleShape)
                                                !d.isAfter(today) -> Modifier.border(1.2.dp, palette.violet.copy(alpha = 0.65f), CircleShape)
                                                else -> Modifier.border(1.dp, palette.inkMuted.copy(alpha = 0.45f), CircleShape)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayDone) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF050814), modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "neon_home_middle_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        // 4) TODAY'S MISSIONS
        item(key = "neon_missions_header") {
            val heading = if (selectedDate == today) {
                "TODAY'S MISSIONS ($completedForDate/${scheduledForDate.size})"
            } else {
                "MISSIONS · ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d")).uppercase()} ($completedForDate/${scheduledForDate.size})"
            }
            NeonSectionHeader(
                title = heading,
                trailing = "+ ADD",
                modifier = Modifier.clickable {
                    haptics.buttonPress()
                    onOpenAdd()
                }
            )
        }

        if (scheduledForDate.isEmpty() && tasksForDate.isEmpty()) {
            item(key = "neon_missions_empty") {
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenAdd) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.ui_make_today_count), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        Text(stringResource(R.string.ui_deploy_a_habit_add_a_task_or_paste_a_list), style = MaterialTheme.typography.bodySmall, color = palette.cyan)
                        if (phase4Actions != null) {
                            Text(stringResource(R.string.ui_paste_multiple_2),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.magenta,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptics.buttonPress()
                                        phase4Actions.openSmartPaste(selectedDateIso)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        } else {
            val remainingForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                val st = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
            }
            val completedListForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
            }
            val skippedListForDate = scheduledForDate.filter { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.INTENTIONALLY_SKIPPED
            }

            if (remainingForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_active") {
                    NeonGlassCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            remainingForDate.forEachIndexed { idx, habit ->
                                val log = logByHabitAndDate[habit.id to selectedDateIso]
                                val frac = HabitScheduleEngine.progressFraction(habit, log)
                                val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                    StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                }
                                NeonMissionRow(
                                    habit = habit,
                                    log = log,
                                    done = false,
                                    progressFraction = frac,
                                    streakDays = hStreak,
                                    canComplete = canCompleteSel,
                                    onToggle = {
                                        if (!canCompleteSel) return@NeonMissionRow
                                        haptics.habitCheck(true)
                                        onToggleHabitOnDate(habit, selectedDateIso)
                                    },
                                    onOpenDetail = {
                                        haptics.buttonPress()
                                        onOpenHabitDetail(habit.id)
                                    }
                                )
                                if (idx < remainingForDate.lastIndex) {
                                    HorizontalDivider(
                                        color = palette.cardBorder.copy(alpha = 0.55f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (scheduledForDate.isNotEmpty()) {
                item(key = "neon_missions_all_done") {
                    NeonGlassCard(cornerRadius = 16.dp) {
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
                                    tint = palette.lime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(stringResource(R.string.ui_today_s_done_well_executed),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.lime
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (phase4Actions != null) {
                                    Text(stringResource(R.string.ui_review_day_2),
                                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = palette.cyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.buttonPress()
                                                phase4Actions.openDayClosing()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                Text(stringResource(R.string.ui_plan_tomorrow_2),
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = palette.magenta,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptics.buttonPress()
                                            onOpenPlan()
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (tasksForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_scheduled_tasks") {
                    NeonGlassCard(cornerRadius = 18.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            tasksForDate.forEachIndexed { idx, task ->
                                val isSkipped = !task.isCompleted &&
                                    "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    enabled = canCompleteSel && phase4Actions != null,
                                    isCompleted = task.isCompleted,
                                    isSkipped = isSkipped,
                                    shape = RoundedCornerShape(14.dp),
                                    liteMode = settings.liteMode,
                                    reduceMotion = ExecutingTheme.reduceMotion,
                                    onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                    onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) }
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
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        NeonMissionCheckbox(
                                            done = task.isCompleted,
                                            enabled = canCompleteSel,
                                            onToggle = {
                                                haptics.habitCheck(!task.isCompleted)
                                                onToggleTask(task)
                                            }
                                        )
                                    }
                                }
                                if (idx < tasksForDate.lastIndex) {
                                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (completedListForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_completed") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.buttonPress()
                                    completedExpanded = !completedExpanded
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "COMPLETED (${completedListForDate.size})",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = palette.lime
                            )
                            Icon(
                                imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = completedExpanded) {
                            NeonGlassCard(cornerRadius = 18.dp) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    completedListForDate.forEachIndexed { idx, habit ->
                                        val log = logByHabitAndDate[habit.id to selectedDateIso]
                                        val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                            StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                        }
                                        NeonMissionRow(
                                            habit = habit,
                                            log = log,
                                            done = true,
                                            progressFraction = 1f,
                                            streakDays = hStreak,
                                            canComplete = canCompleteSel,
                                            onToggle = {
                                                if (!canCompleteSel) return@NeonMissionRow
                                                haptics.habitCheck(false)
                                                onToggleHabitOnDate(habit, selectedDateIso)
                                            },
                                            onOpenDetail = {
                                                haptics.buttonPress()
                                                onOpenHabitDetail(habit.id)
                                            }
                                        )
                                        if (idx < completedListForDate.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.45f),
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

            if (skippedListForDate.isNotEmpty()) {
                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                item(key = "neon_missions_skipped") {
                    var skippedExpanded by rememberSaveable(selectedDateIso) { mutableStateOf(false) }
                    NeonGlassCard(cornerRadius = 16.dp) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.buttonPress()
                                        skippedExpanded = !skippedExpanded
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SKIPPED (${skippedListForDate.size})",
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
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
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    skippedListForDate.forEachIndexed { idx, habit ->
                                        val log = logByHabitAndDate[habit.id to selectedDateIso]
                                        val hStreak = remember(habit, allLogs, today, rescuedDates) {
                                            StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                                        }
                                        NeonMissionRow(
                                            habit = habit,
                                            log = log,
                                            done = false,
                                            progressFraction = 0f,
                                            streakDays = hStreak,
                                            canComplete = canCompleteSel,
                                            onToggle = {
                                                if (!canCompleteSel) return@NeonMissionRow
                                                phase4Actions?.unskipHabit?.invoke(habit, selectedDateIso)
                                                    ?: onToggleHabitOnDate(habit, selectedDateIso)
                                            },
                                            onOpenDetail = {
                                                haptics.buttonPress()
                                                onOpenHabitDetail(habit.id)
                                            }
                                        )
                                        if (idx < skippedListForDate.lastIndex) {
                                            HorizontalDivider(
                                                color = palette.cardBorder.copy(alpha = 0.45f),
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

        // 5) Functional EXECUTE NOW >> Quick Action -> Focus Studio
        item(key = "neon_execute_now") {
            NeonChamferButton(
                label = "EXECUTE NOW",
                leadingIcon = Icons.Outlined.FlashOn,
                trailingText = ">>",
                brush = Brush.horizontalGradient(
                    listOf(palette.lime, palette.cyan, palette.magenta)
                ),
                onClick = {
                    haptics.buttonPress()
                    onOpenFocus()
                }
            )
        }

        item(key = "neon_universal_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "NEON WIDGETS",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = ExecutingTheme.settings)
        }

        item(key = "neon_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun NeonBentoStatCard(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(
        cornerRadius = 14.dp,
        borderBrush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), palette.cardBorder)),
        modifier = if (onClick != null) {
            Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
        } else {
            Modifier
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CyberChamferShape(cutDp = 5.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    fontFamily = ExecutingFonts.ManropeFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp,
                    color = palette.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NeonBadgeChip(
    text: String,
    accent: Color
) {
    Surface(
        shape = CyberChamferShape(cutDp = 4.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            color = accent,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun NeonMissionCheckbox(
    done: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit
) {
    if (!enabled) return
    val palette = LocalNeonColors.current
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(shape)
            .then(
                if (done) {
                    Modifier
                        .background(palette.lime)
                        .border(1.2.dp, palette.lime, shape)
                } else {
                    Modifier
                        .background(palette.cardSoft)
                        .border(1.4.dp, palette.cyan.copy(alpha = 0.65f), shape)
                }
            )
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_done), tint = Color(0xFF050814), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun NeonMissionRow(
    habit: HabitEntity,
    log: HabitLogEntity?,
    done: Boolean,
    progressFraction: Float,
    streakDays: Int = 0,
    canComplete: Boolean = true,
    showDetails: Boolean = false,
    onToggle: () -> Unit,
    onOpenDetail: () -> Unit
) {
    val palette = LocalNeonColors.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val dateIso = log?.dateIso ?: LocalDate.now().toString()
    val isSkipped = log?.state == HabitDayState.INTENTIONALLY_SKIPPED
    val leadColor = when (habit.colorKey) {
        "magenta" -> palette.magenta
        "violet", "amethyst" -> palette.violet
        "lime" -> palette.lime
        else -> palette.cyan
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canComplete && phase4Actions != null,
        isCompleted = done,
        isSkipped = isSkipped,
        shape = RoundedCornerShape(14.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, dateIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, dateIso) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.cardBg)
                .clickable(onClick = onOpenDetail)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val customLead = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                colorKey = habit.colorKey,
                customColorHex = habit.customColorHex,
                isDark = palette.isDark
            ) ?: leadColor
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CyberChamferShape(cutDp = 6.dp))
                    .background(customLead.copy(alpha = 0.14f))
                    .border(1.dp, customLead.copy(alpha = 0.45f), CyberChamferShape(cutDp = 6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (habit.emoji.isNotBlank()) {
                    Text(text = habit.emoji, fontSize = 18.sp)
                } else {
                    Image(
                        painter = painterResource(id = fluentHabitIconRes(habit.iconKey, habit.category, habit.name)),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isSkipped) "${habit.name} · Skipped" else habit.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (done || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (done || isSkipped) palette.inkSecondary else palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (showDetails) {
                    val curVal = (log?.recordedValue ?: 0.0).toInt()
                    val target = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
                    val sub = when (habit.type) {
                        HabitType.DURATION -> "${if (done) target else curVal} of $target min"
                        HabitType.NUMERICAL -> "${if (done) target else curVal} of $target ${habit.unit}".trim()
                        else -> habit.reminderTimeMinutes?.let { formatTime12Hour(it) } ?: habit.category
                    }
                    Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1)
                }
            }

            if (showDetails) {
                if (habit.isTopThree) {
                    NeonBadgeChip(text = "TOP 3", accent = palette.magenta)
                } else if (streakDays > 0) {
                    NeonBadgeChip(text = "${streakDays}D", accent = palette.flameOrange)
                } else {
                    NeonBadgeChip(text = habit.category.take(6).uppercase(), accent = leadColor)
                }

                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.cardSoft)
                ) {
                    val barFrac = progressFraction.coerceIn(if (done) 1f else 0.10f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFrac)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (done) palette.lime else leadColor)
                    )
                }
            }

            if (canComplete && !done && phase4Actions != null &&
                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
            ) {
                HabitSmartQuickActionPill(
                    habit = habit,
                    log = log,
                    linkedTracker = null,
                    waterCupSizeMl = appSettings.waterCupSizeMl,
                    onToggleBoolean = onToggle,
                    onQuickIncrement = { delta ->
                        phase4Actions.incrementHabitQuickly(habit, dateIso, delta)
                    },
                    onOpenQuickLog = {
                        phase4Actions.openQuickLogForHabit(habit, dateIso)
                    },
                    onLaunchFocus = {
                        phase4Actions.launchFocusForHabit(habit, log?.recordedValue ?: 0.0)
                    }
                )
            }

            NeonMissionCheckbox(done = done, enabled = canComplete, onToggle = onToggle)
        }
    }
}

// =============================================================================
// TAB 2: HABITS — DAILY QUESTS & MISSION MANAGEMENT
// =============================================================================

@Composable
private fun NeonHabitsTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenAdd: () -> Unit,
    onOpenAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val habitsListState = rememberLazyListState()
    val todayIso = remember(today) { today.toString() }
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }

    var filter by rememberSaveable { mutableStateOf(NeonHabitsFilter.ACTIVE) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    var manageMode by rememberSaveable { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }

    val completedHabits = remember(activeHabits, logByHabitAndDate, selectedDateIso, selectedDate, today) {
        activeHabits.filter { h ->
            HabitScheduleEngine.resolveDayState(h, selectedDate, logByHabitAndDate[h.id to selectedDateIso], today) == HabitDayState.COMPLETED
        }
    }
    val activeRemainingHabits = remember(activeHabits, completedHabits) {
        val completedIds = completedHabits.map { it.id }.toSet()
        activeHabits.filter { it.id !in completedIds }
    }
    val pausedHabits = remember(allHabits) {
        allHabits.filter { it.isArchived }
    }

    val baseList = when (filter) {
        NeonHabitsFilter.ACTIVE -> activeRemainingHabits
        NeonHabitsFilter.COMPLETED -> completedHabits
        NeonHabitsFilter.PAUSED -> pausedHabits
    }

    val categories = remember(allHabits) {
        listOf("All") + allHabits.map { it.category }.filter { it.isNotBlank() }.distinct()
    }

    val filteredList = remember(baseList, selectedCategory) {
        if (selectedCategory == "All") baseList
        else baseList.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val neonTimelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.cyan,
            onAccent = resolveAccentOnColor(palette.cyan),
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
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }
    val timelineHabits = remember(activeHabits, selectedCategory) {
        if (selectedCategory == "All") activeHabits
        else activeHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
    val neonMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val neonMoodByDate = remember(trackerLogs, neonMoodTrackerId) {
        if (neonMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == neonMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val neonJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val neonTimelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = habitsListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                UniversalJournalPillChip(style = neonTimelineStyle, onClick = onOpenJournal)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonCircleIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = if (manageMode) "Done managing" else "Manage habits",
                        onClick = {
                            haptics.buttonPress()
                            manageMode = !manageMode
                        }
                    )
                    val addShape = CyberChamferShape(cutDp = 8.dp)
                    Row(
                        modifier = Modifier
                            .clip(addShape)
                            .background(Brush.horizontalGradient(listOf(palette.magenta, palette.violet)))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), addShape)
                            .clickable {
                                haptics.buttonPress()
                                onOpenAdd()
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.ui_add_habit),
                            fontFamily = ExecutingFonts.ManropeFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }

            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = neonTimelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )

            if (categories.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        val chipShape = CyberChamferShape(cutDp = 6.dp)
                        Row(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (selected) palette.lime.copy(alpha = 0.18f) else palette.cardSoft
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.lime else palette.cardBorder,
                                    shape = chipShape
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    selectedCategory = cat
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (cat != "All") {
                                Icon(
                                    imageVector = neonIconForKey("", cat),
                                    contentDescription = null,
                                    tint = if (selected) palette.lime else palette.cyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = cat,
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selected) palette.lime else palette.inkSecondary
                            )
                        }
                    }
                }
            }

            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = neonTimelineState,
                    style = neonTimelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()

        LazyColumn(
            state = habitsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "neon_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 8.dp else 0.dp)) {
                    NeonWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "HABITS WIDGETS",
                        lazyListState = habitsListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
            universalCompactTimelineItems(
                state = neonTimelineState,
                style = neonTimelineStyle,
                habits = timelineHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = { h, d ->
                    haptics.habitCheck(true)
                    onToggleHabitOnDate(h, d.toString())
                },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onOpenAddForDate,
                keyPrefix = "neon_tl",
                moodByDate = neonMoodByDate,
                journalsByDate = neonJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {
        // Active (N) | Completed (N) | Paused (N) Filter Strip
        item(key = "neon_habits_status_tabs") {
            NeonGlassCard(cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val counts = mapOf(
                        NeonHabitsFilter.ACTIVE to activeRemainingHabits.size,
                        NeonHabitsFilter.COMPLETED to completedHabits.size,
                        NeonHabitsFilter.PAUSED to pausedHabits.size
                    )
                    NeonHabitsFilter.entries.forEach { tab ->
                        val selected = filter == tab
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .then(
                                    if (selected) {
                                        Modifier
                                            .background(Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.25f), palette.violet.copy(alpha = 0.30f))))
                                            .border(1.dp, palette.cyan, shape)
                                    } else Modifier
                                )
                                .clickable {
                                    haptics.segmentSwitch()
                                    filter = tab
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tab.label} (${counts[tab] ?: 0})",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (selected) palette.cyan else palette.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (filteredList.isEmpty()) {
            item(key = "neon_habits_empty") {
                NeonGlassCard(cornerRadius = 18.dp, onClick = onOpenAdd) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = when (filter) {
                                NeonHabitsFilter.ACTIVE -> "All quests completed for today"
                                NeonHabitsFilter.COMPLETED -> "No completed quests yet"
                                NeonHabitsFilter.PAUSED -> "No paused habits"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.inkPrimary
                        )
                        Text(stringResource(R.string.ui_tap_add_habit_to_create_a_new_quest),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.cyan
                        )
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { habit ->
                val log = logByHabitAndDate[habit.id to selectedDateIso]
                val done = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today) == HabitDayState.COMPLETED
                val rescuedDates = ExecutingTheme.settings
                val hStreak = remember(habit, allLogs, today, rescuedDates) {
                    StreakCalculator.calculate(habit, allLogs, today, rescuedDates).currentStreak
                }
                val leadColor = when (habit.colorKey) {
                    "magenta" -> palette.magenta
                    "violet", "amethyst" -> palette.violet
                    "lime" -> palette.lime
                    else -> palette.cyan
                }

                val targetIso = if (selectedDateIso.isNotBlank()) selectedDateIso else todayIso
                val canCompleteTarget = HabitScheduleEngine.isCompletionAllowedForDateIso(targetIso)
                val targetLog = logByHabitAndDate[habit.id to targetIso]
                val isSkipped = targetLog?.state == HabitDayState.INTENTIONALLY_SKIPPED
                val phase4Actions = LocalPhase4Actions.current

                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = !habit.isArchived && canCompleteTarget && phase4Actions != null,
                    isCompleted = done,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(18.dp),
                    liteMode = ExecutingTheme.settings.liteMode,
                    reduceMotion = ExecutingTheme.reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, targetIso) },
                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, targetIso) },
                    onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, targetIso) }
                ) {
                    NeonGlassCard(
                        cornerRadius = 18.dp,
                        borderBrush = Brush.horizontalGradient(
                            listOf(leadColor.copy(alpha = 0.55f), palette.cardBorder)
                        ),
                        onClick = {
                            haptics.buttonPress()
                            onOpenHabitDetail(habit.id)
                        },
                        onLongClick = {
                            haptics.buttonPress()
                            longPressedHabit = habit
                        }
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val customLead = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                            colorKey = habit.colorKey,
                            customColorHex = habit.customColorHex,
                            isDark = palette.isDark
                        ) ?: leadColor
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(customLead.copy(alpha = 0.14f))
                                .border(1.dp, customLead.copy(alpha = 0.5f), CyberChamferShape(cutDp = 7.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (habit.emoji.isNotBlank()) {
                                Text(text = habit.emoji, fontSize = 20.sp)
                            } else {
                                Image(
                                    painter = painterResource(id = fluentHabitIconRes(habit.iconKey, habit.category, habit.name)),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = habit.name,
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val targetStr = when (habit.type) {
                                HabitType.DURATION -> "${habit.targetValue.toInt()} min"
                                HabitType.NUMERICAL -> "${habit.targetValue.toInt()} ${habit.unit}".trim()
                                else -> habit.category
                            }
                            val schedStr = when (habit.scheduleType) {
                                ScheduleType.DAILY -> "Daily"
                                ScheduleType.HOURLY -> "Every ${habit.intervalDays}h"
                                ScheduleType.ONCE -> "One-time"
                                ScheduleType.WEEKLY_FREQUENCY, ScheduleType.SELECTED_WEEKDAYS -> "Weekly"
                                ScheduleType.MONTHLY_FREQUENCY -> "Monthly"
                                ScheduleType.YEARLY -> "Yearly"
                                else -> "Scheduled"
                            }
                            Text(
                                text = "$targetStr · $schedStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary,
                                maxLines = 1
                            )
                        }

                        if (!manageMode) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isSkipped && canCompleteTarget && phase4Actions != null) {
                                    Text(stringResource(R.string.ui_restore),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.cyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.cyan.copy(alpha = 0.14f))
                                            .clickable {
                                                haptics.buttonPress()
                                                phase4Actions.unskipHabit(habit, targetIso)
                                            }
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                } else {
                                    val badgeText = when {
                                        habit.isArchived -> "PAUSED"
                                        habit.isTopThree -> "TOP 3"
                                        hStreak > 0 -> "${hStreak}D"
                                        else -> habit.category.take(6).uppercase()
                                    }
                                    val badgeAccent = when {
                                        habit.isArchived -> palette.amber
                                        habit.isTopThree -> palette.magenta
                                        hStreak > 0 -> palette.flameOrange
                                        else -> palette.cyan
                                    }
                                    NeonBadgeChip(text = badgeText, accent = badgeAccent)
                                }
                            }
                        }

                        if (manageMode) {
                            IconButton(onClick = { onEditHabit(habit) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_habit), tint = palette.cyan, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { onArchiveHabit(habit.id, !habit.isArchived) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (habit.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Repeat,
                                    contentDescription = if (habit.isArchived) "Resume habit" else "Pause habit",
                                    tint = palette.amber,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_habit), tint = palette.danger, modifier = Modifier.size(17.dp))
                            }
                        } else if (habit.isArchived) {
                            Surface(
                                shape = CyberChamferShape(cutDp = 5.dp),
                                color = palette.cyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.cyan),
                                modifier = Modifier.clickable {
                                    haptics.buttonPress()
                                    onArchiveHabit(habit.id, false)
                                }
                            ) {
                                Text(stringResource(R.string.a11y_resume),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.cyan,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            val targetIso = if (selectedDateIso.isNotBlank()) selectedDateIso else todayIso
                            val canCompleteTarget = HabitScheduleEngine.isCompletionAllowedForDateIso(targetIso)
                            if (canCompleteTarget && !done && phase4Actions != null &&
                                (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                            ) {
                                HabitSmartQuickActionPill(
                                    habit = habit,
                                    log = targetLog,
                                    linkedTracker = null,
                                    waterCupSizeMl = ExecutingTheme.settings.waterCupSizeMl,
                                    onToggleBoolean = {
                                        haptics.habitCheck(!done)
                                        onToggleHabitOnDate(habit, targetIso)
                                    },
                                    onQuickIncrement = { delta ->
                                        phase4Actions.incrementHabitQuickly(habit, targetIso, delta)
                                    },
                                    onOpenQuickLog = {
                                        phase4Actions.openQuickLogForHabit(habit, targetIso)
                                    },
                                    onLaunchFocus = {
                                        phase4Actions.launchFocusForHabit(habit, targetLog?.recordedValue ?: 0.0)
                                    }
                                )
                            }
                            NeonMissionCheckbox(
                                done = done,
                                enabled = canCompleteTarget,
                                onToggle = {
                                    if (!canCompleteTarget) return@NeonMissionCheckbox
                                    haptics.habitCheck(!done)
                                    onToggleHabitOnDate(habit, targetIso)
                                }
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

// =============================================================================
// TAB 3: PLAN — CALENDAR, TIMELINE, TOP 3, GOALS & ROUTINES
// =============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NeonPlanTab(
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    goals: List<GoalWithMilestones>,
    routines: List<RoutineWithHabits>,
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    selectedDateIso: String,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onSelectDateIso: (String) -> Unit,
    onToggleHabitOnDate: (HabitEntity, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleTopThree: (HabitEntity) -> Unit,
    onOpenNumericLog: (HabitEntity, String) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onEditHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    onOpenAddForDate: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val palette = LocalNeonColors.current
    val settings = ExecutingTheme.settings
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val planListState = rememberLazyListState()
    val selectedDate = remember(selectedDateIso, today) {
        runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)
    }
    val neonCalController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = false)
    LaunchedEffect(selectedDate) {
        if (neonCalController.selectedDate != selectedDate) {
            neonCalController.selectDate(selectedDate)
        }
    }

    var dayDetailsExpanded by rememberSaveable { mutableStateOf(true) }
    var manageTaskActions by rememberSaveable { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }

    longPressedHabit?.let { targetHabit ->
        `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog(
            habit = targetHabit,
            onDismiss = { longPressedHabit = null },
            onEdit = { onEditHabit(targetHabit) },
            onDetails = { onOpenHabitDetail(targetHabit.id) },
            onDelete = { onDeleteHabit(targetHabit.id) }
        )
    }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }
    var longPressedDate by remember { mutableStateOf<LocalDate?>(null) }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val selectedLogsMap = remember(logsByDateMap, selectedDateIso) { logsByDateMap[selectedDateIso].orEmpty() }
    val selectedDayHabits = remember(allHabits, selectedLogsMap, selectedDate) {
        HabitScheduleEngine.habitsForDate(allHabits, selectedLogsMap, selectedDate)
            .sortedWith(compareBy<HabitEntity> { it.startTimeMinutes ?: it.reminderTimeMinutes ?: Int.MAX_VALUE }.thenBy { it.sortOrder })
    }
    val selectedDayTasks = remember(allTasks, selectedDateIso) {
        allTasks.filter { it.dateIso == selectedDateIso }
    }
    val topPriorityResolution = remember(selectedDate, allHabits, selectedLogsMap, selectedDayTasks, settings.skippedTaskKeys, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = selectedDayTasks,
            skippedTaskKeys = settings.skippedTaskKeys,
            today = today
        )
    }
    val topThreeHabits = topPriorityResolution.topPriorityHabits
    val selectedDayBlocks = remember(allBlocks, selectedDateIso) {
        allBlocks.filter { it.dateIso == selectedDateIso }.sortedBy { it.startMinutes }
    }

    LazyColumn(
        state = planListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "neon_plan_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "PLANNER WIDGETS",
                lazyListState = planListState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "neon_plan_header") {
            val planJournalStyle = remember(palette) {
                UniversalTimelineStyle(
                    accent = palette.cyan,
                    onAccent = resolveAccentOnColor(palette.cyan),
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.cardBg,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.cardSoft,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = false
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_plan),
                        fontFamily = ExecutingFonts.ManropeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = palette.inkPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UniversalJournalPillChip(style = planJournalStyle, onClick = onOpenJournal)
                    Surface(
                        shape = CyberChamferShape(cutDp = 7.dp),
                        color = palette.cyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.cyan),
                        modifier = Modifier.clickable {
                            haptics.buttonPress()
                            onOpenAddForDate()
                        }
                    ) {
                        Text(stringResource(R.string.ui_add),
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = palette.cyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Universal Expandable Calendar (Compact Weekly -> Full Monthly)
        item(key = "neon_plan_calendar") {
            val neonCalStyle = UniversalCalendarStyle(
                containerBg = palette.cardBg,
                containerBorder = palette.cardBorder,
                containerBorderBrush = Brush.verticalGradient(listOf(palette.cyan.copy(alpha = 0.55f), palette.magenta.copy(alpha = 0.35f))),
                containerCornerRadius = 20.dp,
                titleColor = palette.inkPrimary,
                weekdayColor = palette.inkMuted,
                navButtonBg = palette.cardSoft,
                navButtonIcon = palette.inkPrimary,
                accent = palette.cyan,
                onAccent = resolveAccentOnColor(palette.cyan),
                selectedBg = palette.violet.copy(alpha = 0.50f),
                selectedBorder = palette.cyan,
                selectedText = Color.White,
                todayBorder = palette.magenta.copy(alpha = 0.75f),
                todayText = palette.cyan,
                defaultCellBg = Color.Transparent,
                defaultCellBorder = Color.Transparent,
                defaultCellText = palette.inkSecondary,
                futureMutedText = palette.inkMuted,
                allDoneBg = palette.lime,
                allDoneText = Color(0xFF050814),
                partialBg = palette.cyan.copy(alpha = 0.25f),
                missedBg = Color.Transparent,
                plannedBg = palette.violet.copy(alpha = 0.18f),
                primaryDotColor = palette.cyan,
                secondaryDotColor = palette.magenta,
                tertiaryDotColor = palette.lime,
                cellCornerRadius = 11.dp,
                cellAspectSquare = false,
                cellHeight = 36.dp,
                useShortWeekdayLabels = true
            )
            val neonJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
            UniversalExpandableCalendar(
                controller = neonCalController,
                style = neonCalStyle,
                today = today,
                visualCacheKey = Triple(allHabits, logByHabitAndDate, neonJournalsByDate),
                onDateSelected = { d -> onSelectDateIso(d.toString()) },
                onDateLongClick = { d ->
                    haptics.buttonPress()
                    longPressedDate = d
                },
                dayVisualFor = { d ->
                    val iso = d.toString()
                    val dayLogMap = logsByDateMap[iso].orEmpty()
                    val scheduled = HabitScheduleEngine.habitsForDate(allHabits, dayLogMap, d)
                    val doneCount = scheduled.count {
                        HabitScheduleEngine.resolveDayState(it, d, dayLogMap[it.id], today) == HabitDayState.COMPLETED
                    }
                    val status = when {
                        d.isAfter(today) && scheduled.isNotEmpty() -> CalendarCompletionStatus.PLANNED
                        scheduled.isNotEmpty() && doneCount == scheduled.size -> CalendarCompletionStatus.ALL_DONE
                        doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                        scheduled.isNotEmpty() -> CalendarCompletionStatus.SCHEDULED
                        else -> CalendarCompletionStatus.NONE
                    }
                    CalendarDayCellVisual(
                        status = status,
                        hasPrimaryDot = doneCount > 0,
                        hasSecondaryDot = neonJournalsByDate.containsKey(iso)
                    )
                }
            )
        }

        val selDayJournals = journalEntries.filter { it.dateIso == selectedDateIso }
        if (selDayJournals.isNotEmpty()) {
            item(key = "neon_plan_day_journals") {
                NeonGlassCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NeonSectionHeader(title = "JOURNAL (${selDayJournals.size})")
                            Text(stringResource(R.string.ui_open),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.cyan,
                                modifier = Modifier.clickable { onOpenJournal() }
                            )
                        }
                        if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (appLockEnabled) {
                                        "${selDayJournals.size} private reflection(s)"
                                    } else {
                                        "${selDayJournals.size} journal ${if (selDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        } else {
                            selDayJournals.forEach { entry ->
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
                                            color = palette.cyan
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

        // Top 3 Priorities Banner
        if (topThreeHabits.isNotEmpty()) {
            item(key = "neon_plan_top3") {
                NeonGlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.magenta.copy(alpha = 0.65f), palette.violet.copy(alpha = 0.65f)))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeonSectionHeader(title = "TOP PRIORITIES", trailing = "${topThreeHabits.size}/3")
                        val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                        val phase4Actions = LocalPhase4Actions.current
                        val appSettings = ExecutingTheme.settings
                        val reduceMotion = ExecutingTheme.reduceMotion
                        topThreeHabits.forEach { habit ->
                            val log = logByHabitAndDate[habit.id to selectedDateIso]
                            val dayState = HabitScheduleEngine.resolveDayState(habit, selectedDate, log, today)
                            val done = dayState == HabitDayState.COMPLETED
                            val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                            `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                enabled = canCompleteSel && phase4Actions != null,
                                isCompleted = done,
                                isSkipped = skipped,
                                shape = RoundedCornerShape(10.dp),
                                liteMode = appSettings.liteMode,
                                reduceMotion = reduceMotion,
                                onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedDateIso) },
                                onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.cardSoft)
                                        .clickable { onOpenHabitDetail(habit.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (skipped) "${habit.name} · Skipped" else habit.name,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (done || skipped) TextDecoration.LineThrough else null
                                        ),
                                        color = if (done || skipped) palette.inkSecondary else palette.inkPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { onToggleTopThree(habit) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Outlined.Star, contentDescription = stringResource(R.string.a11y_unpin_priority), tint = palette.magenta, modifier = Modifier.size(16.dp))
                                    }
                                    NeonMissionCheckbox(done = done, enabled = canCompleteSel, onToggle = {
                                        if (!canCompleteSel) return@NeonMissionCheckbox
                                        haptics.habitCheck(!done)
                                        onToggleHabitOnDate(habit, selectedDateIso)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Timeline & Scheduled Missions (flat pending list + single collapsed completed expansion)
        item(key = "neon_plan_timeline") {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatFriendlyDateWithDay(selectedDate, today),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${selectedDayHabits.size} missions · ${selectedDayTasks.size} tasks · ${selectedDayBlocks.size} blocks",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (manageTaskActions) palette.cyan.copy(alpha = 0.16f) else palette.cardSoft,
                            border = BorderStroke(1.dp, if (manageTaskActions) palette.cyan else palette.cardBorder),
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.buttonPress()
                                    manageTaskActions = !manageTaskActions
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.a11y_manage),
                                    tint = if (manageTaskActions) palette.cyan else palette.inkSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedDayBlocks.isNotEmpty()) {
                                selectedDayBlocks.forEach { block ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.violet.copy(alpha = 0.14f))
                                            .border(1.dp, palette.violet.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${formatTime12Hour(block.startMinutes)} – ${formatTime12Hour(block.endMinutes)}",
                                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                            fontSize = 10.sp,
                                            color = palette.cyan
                                        )
                                        Text(
                                            text = block.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (selectedDayHabits.isEmpty() && selectedDayTasks.isEmpty()) {
                                Text(stringResource(R.string.ui_no_habits_or_tasks_scheduled_for_this_date),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            } else {
                                val remaining = selectedDayHabits.filter {
                                    val st = HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today)
                                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                                }
                                val completed = selectedDayHabits.filter {
                                    HabitScheduleEngine.resolveDayState(it, selectedDate, logByHabitAndDate[it.id to selectedDateIso], today) == HabitDayState.COMPLETED
                                }

                                val canCompleteSel = HabitScheduleEngine.isCompletionAllowedForDateIso(selectedDateIso)
                                val phase4Actions = LocalPhase4Actions.current
                                val appSettings = ExecutingTheme.settings
                                val reduceMotion = ExecutingTheme.reduceMotion
                                remaining.forEach { habit ->
                                    val timeMin = habit.startTimeMinutes ?: habit.reminderTimeMinutes
                                    val habitSkipped = logByHabitAndDate[habit.id to selectedDateIso]?.state == HabitDayState.INTENTIONALLY_SKIPPED
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSel && phase4Actions != null,
                                        isCompleted = false,
                                        isSkipped = habitSkipped,
                                        shape = RoundedCornerShape(12.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedDateIso) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft)
                                                .combinedClickable(
                                                    onClick = { onOpenHabitDetail(habit.id) },
                                                    onLongClick = {
                                                        haptics.buttonPress()
                                                        longPressedHabit = habit
                                                    }
                                                )
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (habitSkipped) "${habit.name} · Skipped" else habit.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        textDecoration = if (habitSkipped) TextDecoration.LineThrough else null
                                                    ),
                                                    color = if (habitSkipped) palette.inkSecondary else palette.inkPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (timeMin != null) {
                                                    Text(
                                                        text = formatTime12Hour(timeMin),
                                                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                                        fontSize = 10.sp,
                                                        color = palette.cyan
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onToggleTopThree(habit) },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (habit.isTopThree) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                                    contentDescription = stringResource(R.string.a11y_pin_priority),
                                                    tint = if (habit.isTopThree) palette.magenta else palette.inkMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            if (manageTaskActions) {
                                                IconButton(onClick = { onEditHabit(habit) }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit), tint = palette.cyan, modifier = Modifier.size(15.dp))
                                                }
                                                IconButton(onClick = { onDeleteHabit(habit.id) }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete), tint = palette.danger, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            NeonMissionCheckbox(done = false, enabled = canCompleteSel, onToggle = {
                                                if (!canCompleteSel) return@NeonMissionCheckbox
                                                haptics.habitCheck(true)
                                                onToggleHabitOnDate(habit, selectedDateIso)
                                            })
                                        }
                                    }
                                }

                                selectedDayTasks.forEach { task ->
                                    val isSkipped = !task.isCompleted &&
                                        "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSel && phase4Actions != null,
                                        isCompleted = task.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(12.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                        onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoft)
                                                .clickable(enabled = canCompleteSel) { onToggleTask(task) }
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (task.isCompleted || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSkipped && canCompleteSel && phase4Actions != null) {
                                                Text(stringResource(R.string.ui_restore),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.cyan,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable {
                                                            haptics.buttonPress()
                                                            phase4Actions.unskipTask(task)
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            NeonMissionCheckbox(done = task.isCompleted, enabled = canCompleteSel, onToggle = { onToggleTask(task) })
                                        }
                                    }
                                }

                                if (completed.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { completedExpanded = !completedExpanded }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Completed (${completed.size})", style = MaterialTheme.typography.labelSmall, color = palette.lime)
                                        Icon(
                                            imageVector = if (completedExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    AnimatedVisibility(visible = completedExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            completed.forEach { habit ->
                                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                                    enabled = canCompleteSel && phase4Actions != null,
                                                    isCompleted = true,
                                                    isSkipped = false,
                                                    shape = RoundedCornerShape(12.dp),
                                                    liteMode = appSettings.liteMode,
                                                    reduceMotion = reduceMotion,
                                                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedDateIso) }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(palette.cardSoft)
                                                            .combinedClickable(
                                                                onClick = { onOpenHabitDetail(habit.id) },
                                                                onLongClick = {
                                                                    haptics.buttonPress()
                                                                    longPressedHabit = habit
                                                                }
                                                            )
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = habit.name,
                                                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                                            color = palette.inkSecondary,
                                                            modifier = Modifier.weight(1f),
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        NeonMissionCheckbox(done = true, enabled = canCompleteSel, onToggle = {
                                                            if (!canCompleteSel) return@NeonMissionCheckbox
                                                            haptics.habitCheck(false)
                                                            onToggleHabitOnDate(habit, selectedDateIso)
                                                        })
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

        // Goals, Routines, Journal, Templates Quick Access Grid
        item(key = "neon_plan_hubs") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonSectionHeader(title = "COMMAND MODULES")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenGoals) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_goals), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${goals.count { !it.goal.isCompleted }} active", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenRoutines) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.Repeat, contentDescription = null, tint = palette.magenta)
                            Text(stringResource(R.string.ui_routines), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text("${routines.size} stacks", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenJournal) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.Book, contentDescription = null, tint = palette.lime)
                            Text(stringResource(R.string.ui_journal), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_daily_debrief), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenTemplates) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.a11y_templates), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_starter_packs), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
                val neonLibraryAction = LocalPhase4Actions.current?.openLibrary
                NeonGlassCard(
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { neonLibraryAction?.invoke() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Book, contentDescription = null, tint = palette.cyan)
                        Column {
                            Text(stringResource(R.string.ui_executing_library), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                            Text(stringResource(R.string.ui_books_applied_learning), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    longPressedDate?.let { targetDate ->
        AlertDialog(
            onDismissRequest = { longPressedDate = null },
            containerColor = palette.cardBg,
            title = { Text(formatFriendlyDateWithDay(targetDate), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonGlassCard(
                        cornerRadius = 14.dp,
                        onClick = {
                            onSelectDateIso(targetDate.toString())
                            onOpenAddForDate()
                            longPressedDate = null
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_create_habit_for_this_date), color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (targetDate != today) {
                        NeonGlassCard(
                            cornerRadius = 14.dp,
                            onClick = {
                                onSelectDateIso(today.toString())
                                longPressedDate = null
                            }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = palette.magenta)
                                Text(stringResource(R.string.a11y_jump_to_today), color = palette.inkPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { longPressedDate = null }) {
                    Text(stringResource(R.string.a11y_close), color = palette.cyan)
                }
            }
        )
    }
}

// =============================================================================
// TAB 4: STATUS — CYBERPUNK PERFORMANCE TELEMETRY (100% GENUINE METRICS)
// =============================================================================

@Composable
private fun NeonStatusTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: NeonWidgetHostContext,
    bottomClearance: Dp = 104.dp,
    onOpenGoals: () -> Unit,
    onOpenTrackers: () -> Unit,
    onOpenWeeklyReview: () -> Unit,
    onOpenFocus: () -> Unit
) {
    val palette = LocalNeonColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()
    val statusListState = rememberLazyListState()
    var period by rememberSaveable { mutableStateOf(NeonStatusPeriod.WEEK) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val startDate = remember(today, period) { today.minusDays(period.days - 1) }
    val prevStartDate = remember(startDate, period) { startDate.minusDays(period.days) }
    val prevEndDate = remember(startDate) { startDate.minusDays(1) }

    val logByHabitAndDate = remember(allLogs) { allLogs.associateBy { it.habitId to it.dateIso } }
    val logsByDateMap = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }

    val stats = remember(
        allHabits,
        allLogs,
        startDate,
        today,
        allTasks,
        journalEntries,
        trackerLogs,
        settings.scoreWeights
    ) {
        ExecutionStatsCalculator.computeStats(
            habits = allHabits,
            logs = allLogs,
            startDate = startDate,
            endDate = today,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        )
    }

    val prevSummary = remember(allHabits, allLogs, prevStartDate, prevEndDate, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStartDate, prevEndDate, today)
    }

    val hasPrevComparison = remember(hasHistory, stats, prevSummary) {
        hasHistory && stats.completionSummary.ratePercent != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4
    }
    val deltaPct = if (hasPrevComparison) {
        (stats.completionSummary.ratePercent ?: 0) - (prevSummary.ratePercent ?: 0)
    } else null

    val rescuedDates = ExecutingTheme.settings
    val currentBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }
    val allTimeBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).longestStreak } ?: 0
    }
    val totalCompletedCount = remember(allLogs, startDate, today) {
        allLogs.count { l ->
            l.state == HabitDayState.COMPLETED &&
                runCatching {
                    val d = LocalDate.parse(l.dateIso)
                    !d.isBefore(startDate) && !d.isAfter(today)
                }.getOrDefault(false)
        }
    }
    val focusMinutesInPeriod = remember(focusSessions, startDate, today) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions, startDate, today).totalMinutes
    }

    // Weekly / 7-bucket bar chart values
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val monday = remember(today, firstDayOfWeek) { today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)) }
    val chartBars = remember(period, monday, today, allHabits, allLogs, logsByDateMap) {
        if (period == NeonStatusPeriod.WEEK) {
            val fmt = DateTimeFormatter.ofPattern("EEE")
            (0..6).map { offset ->
                val d = monday.plusDays(offset.toLong())
                val rate = if (d.isAfter(today)) 0f else {
                    val dLogs = logsByDateMap[d.toString()].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    if (sched.isEmpty()) 0f
                    else sched.count {
                        HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                    }.toFloat() / sched.size.toFloat()
                }
                d.format(fmt) to rate.coerceIn(0f, 1f)
            }
        } else {
            val bucketDays = (period.days / 7L).coerceAtLeast(1L)
            (0 until 7).map { idx ->
                val bStart = startDate.plusDays(idx * bucketDays)
                val bEnd = minOf(bStart.plusDays(bucketDays - 1), today)
                val summary = ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, bStart, bEnd, today)
                "W${idx + 1}" to summary.fraction.coerceIn(0f, 1f)
            }
        }
    }

    // 30-day heat grid (real daily ratios)
    val heat30Days = remember(today, allHabits, logsByDateMap) {
        (29L downTo 0L).map { ago ->
            val d = today.minusDays(ago)
            val dLogs = logsByDateMap[d.toString()].orEmpty()
            val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
            if (sched.isEmpty()) 0f
            else {
                val done = sched.count {
                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                }
                (done.toFloat() / sched.size.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    LazyColumn(
        state = statusListState,
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "neon_status_widgets") {
            NeonWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "INSIGHTS WIDGETS",
                lazyListState = statusListState,
                showHeaderWhenEmpty = false
            )
        }

        // Header + Period Switcher
        item(key = "neon_status_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_status),
                        fontFamily = ExecutingFonts.ManropeFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = palette.inkPrimary
                    )
                }
                Surface(
                    shape = CyberChamferShape(cutDp = 7.dp),
                    color = palette.cardSoft,
                    border = BorderStroke(1.dp, palette.cyan.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable {
                        haptics.segmentSwitch()
                        val entries = NeonStatusPeriod.entries
                        period = entries[(entries.indexOf(period) + 1) % entries.size]
                    }
                ) {
                    Text(
                        text = "${period.label} ▾",
                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = palette.cyan,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Top Split Bento: Completion Ring + Consistency / Execution Score
        item(key = "neon_status_hero_bento") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeonGlassCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.weight(0.95f)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NeonProgressRing(
                            percent = stats.completionSummary.ratePercent ?: 0,
                            subtitle = "COMPLETION",
                            size = 104.dp,
                            strokeDp = 10.dp,
                            hasData = stats.completionSummary.scheduledCount > 0
                        )
                    }
                }

                NeonGlassCard(
                    cornerRadius = 18.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.cyan.copy(alpha = 0.55f), palette.magenta.copy(alpha = 0.55f))),
                    modifier = Modifier.weight(1.15f),
                    onClick = { showScoreInfoDialog = true }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_execution_score),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp,
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.a11y_how_execution_score_works),
                                tint = palette.cyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val score = if (hasHistory) stats.periodScore.totalScore else null
                            Text(
                                text = score?.toString() ?: "—",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "/ 100",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 12.sp,
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                            if (deltaPct != null) {
                                Text(
                                    text = when {
                                        deltaPct > 0 -> "▲ +$deltaPct%"
                                        deltaPct < 0 -> "▼ $deltaPct%"
                                        else -> "0%"
                                    },
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = when {
                                        deltaPct > 0 -> palette.lime
                                        deltaPct < 0 -> palette.danger
                                        else -> palette.inkSecondary
                                    },
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }
                        // Genuine weighted breakdown bar
                        val scoreRatio = ((stats.periodScore.totalScore ?: 0) / 100f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.cardSoft)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (hasHistory) scoreRatio.coerceAtLeast(0.05f) else 0f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.cyan, palette.lime)))
                            )
                        }
                        Text(
                            text = if (hasHistory) {
                                "H ${stats.periodScore.habitScore ?: 0}% · P ${stats.periodScore.priorityScore ?: 0}% · R ${stats.periodScore.reflectionScore ?: 0}%"
                            } else {
                                "Collecting 4+ days of history"
                            },
                            fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                            fontSize = 9.5.sp,
                            color = palette.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3-Column KPI Strip (Current Streak | Best Streak | Completed)
        item(key = "neon_status_kpis") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonStatusKpiTile(
                    icon = Icons.Outlined.LocalFireDepartment,
                    accent = palette.flameOrange,
                    value = "${currentBestStreak}d",
                    label = "Current Streak",
                    modifier = Modifier.weight(1f)
                )
                NeonStatusKpiTile(
                    icon = Icons.Outlined.EmojiEvents,
                    accent = palette.lime,
                    value = "${allTimeBestStreak}d",
                    label = "Best Streak",
                    modifier = Modifier.weight(1f)
                )
                NeonStatusKpiTile(
                    icon = Icons.Outlined.Check,
                    accent = palette.cyan,
                    value = "$totalCompletedCount",
                    label = "Completed",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly / Period Progress Gradient Bar Chart
        item(key = "neon_status_bar_chart") {
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonSectionHeader(
                        title = "${period.label.uppercase()} PROGRESS",
                        trailing = if (hasHistory) "${stats.completionSummary.ratePercent ?: 0}% AVG" else "BUILDING"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().height(118.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartBars.forEach { (label, frac) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(88.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.cardSoft),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (frac > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(frac.coerceAtLeast(0.08f))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(palette.magenta, palette.violet, palette.cyan)
                                                    )
                                                )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                    fontSize = 9.5.sp,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Genuine Habit Consistency Highlights
        item(key = "neon_status_insights") {
            val qualifiedRates = activeHabits.mapNotNull { h ->
                val hLogs = allLogs.filter { it.habitId == h.id }
                if (!ExecutionStatsCalculator.hasSufficientHistory(h, hLogs, today)) return@mapNotNull null
                val summary = ExecutionStatsCalculator.summarizeRange(listOf(h), hLogs, startDate, today, today)
                val rate = summary.ratePercent ?: return@mapNotNull null
                if (summary.scheduledCount < 3) return@mapNotNull null
                h to rate
            }
            val topHabit = qualifiedRates.maxByOrNull { it.second }
            val lowHabit = qualifiedRates.filter { it.second < 85 }.minByOrNull { it.second }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonSectionHeader(title = "HABIT BREAKDOWN")
                if (topHabit == null) {
                    NeonInsightBanner(
                        icon = Icons.Outlined.AutoAwesome,
                        accent = palette.cyan,
                        title = "Collecting data",
                        subtitle = "Complete at least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days to unlock habit consistency signals."
                    )
                } else {
                    NeonInsightBanner(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.lime,
                        title = "Strongest consistency",
                        subtitle = "${topHabit.first.name} · ${topHabit.second}%"
                    )
                    if (lowHabit != null && lowHabit.first.id != topHabit.first.id) {
                        NeonInsightBanner(
                            icon = Icons.Outlined.TrendingUp,
                            accent = palette.magenta,
                            title = "Needs attention",
                            subtitle = "${lowHabit.first.name} · ${lowHabit.second}%"
                        )
                    }
                }
            }
        }

        item(key = "neon_vs_past_you") {
            `in`.evorez.executing.ui.components.VsPastYouInsightCard(
                allHabits = allHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                routines = emptyList(),
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                firstDayOfWeek = settings.resolvedFirstDayOfWeek()
            )
        }
        item(key = "neon_at_risk_habits") {
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = settings.dismissedRiskHabitKeys,
                onOpenHabitDetail = { hid -> phase4?.openHabitDetailById?.invoke(hid) },
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        // Secondary stats & deep links collapsed under MORE INSIGHTS
        item(key = "neon_more_insights_toggle") {
            NeonGlassCard(
                cornerRadius = 16.dp,
                onClick = {
                    haptics.buttonPress()
                    moreInsightsExpanded = !moreInsightsExpanded
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_more_insights_2),
                        fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.cyan
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = palette.cyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            item(key = "neon_status_heat_and_goals") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1.25f)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_streak_heat_30d),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.inkPrimary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (r in 0 until 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (c in 0 until 10) {
                                            val idx = r * 10 + c
                                            val v = heat30Days[idx]
                                            val cellColor = when {
                                                v >= 0.99f -> palette.lime
                                                v >= 0.50f -> palette.cyan
                                                v > 0f -> palette.violet.copy(alpha = 0.72f)
                                                else -> palette.cardSoft
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(12.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(cellColor)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "Focus time: ${focusMinutesInPeriod / 60}h ${focusMinutesInPeriod % 60}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                    }

                    NeonGlassCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.weight(0.95f),
                        onClick = onOpenGoals
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.ui_goals_2),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = palette.inkPrimary
                            )
                            val doneGoals = goals.count { it.goal.isCompleted }
                            Text(
                                text = "$doneGoals / ${goals.size}",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = palette.cyan
                            )
                            Text(stringResource(R.string.a11y_completed),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = "${trackers.count { it.isEnabled }} trackers >",
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 10.sp,
                                color = palette.magenta,
                                modifier = Modifier.clickable { onOpenTrackers() }
                            )
                        }
                    }
                }
            }

            item(key = "neon_status_deep_links") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenWeeklyReview) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = palette.cyan, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.a11y_weekly_review), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                    }
                    NeonGlassCard(cornerRadius = 16.dp, modifier = Modifier.weight(1f), onClick = onOpenFocus) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = palette.lime, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.ui_focus_studio), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_how_execution_score_works), color = palette.inkPrimary) },
            text = {
                Text(
                    text = if (!hasHistory) {
                        "Your Execution Score (0–100) combines weighted habit completion, Top 3 priorities, and journal/tracker logs. Collecting data — at least ${ExecutionStatsCalculator.MIN_HISTORY_DAYS_FOR_RATE} active days are required."
                    } else {
                        stats.periodScore.explanation
                    },
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfoDialog = false }) {
                    Text(stringResource(R.string.ui_got_it), color = palette.cyan)
                }
            }
        )
    }
}

@Composable
private fun NeonStatusKpiTile(
    icon: ImageVector,
    accent: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(cornerRadius = 16.dp, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                fontFamily = ExecutingFonts.ManropeFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NeonInsightBanner(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    val palette = LocalNeonColors.current
    NeonGlassCard(
        cornerRadius = 16.dp,
        borderBrush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.65f), palette.cardBorder))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CyberChamferShape(cutDp = 6.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// =============================================================================
// TAB 5: PROFILE — CYBERPUNK IDENTITY DASHBOARD
// =============================================================================

@Composable
private fun NeonProfileTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    goals: List<GoalWithMilestones>,
    journalEntries: List<JournalEntryEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    bottomClearance: Dp = 104.dp,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val palette = LocalNeonColors.current
    val haptics = LocalExecutingHaptics.current
    val today = rememberCurrentLocalDate()

    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
        }
    }

    val neonPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { saved ->
            onUpdateSettings { it.copy(profilePhotoPath = saved) }
        }
    )

    val notifController = rememberNotificationPermissionController { transform ->
        val updated = transform(settings)
        onUpdateSettings { updated }
        if (updated.notificationsEnabled) onEnsureRemindersEnabled()
    }

    val hasHistory = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(activeHabits, allLogs, today)
    }
    val rescuedDates = ExecutingTheme.settings
    val currentBestStreak = remember(activeHabits, allLogs, today, rescuedDates) {
        activeHabits.maxOfOrNull { StreakCalculator.calculate(it, allLogs, today, rescuedDates).currentStreak } ?: 0
    }
    val totalCompletedAllTime = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val todayScore = remember(activeHabits, allLogs, allTasks, journalEntries, trackerLogs, settings.scoreWeights, today, hasHistory) {
        if (!hasHistory) null
        else {
            ExecutionScoreCalculator.calculateForDate(
                date = today,
                habits = activeHabits,
                logsForDate = allLogs.filter { it.dateIso == today.toString() },
                tasksForDate = allTasks.filter { it.dateIso == today.toString() },
                journalEntriesForDate = journalEntries.filter { it.dateIso == today.toString() },
                trackerLogsForDate = trackerLogs.filter { it.dateIso == today.toString() },
                weights = settings.scoreWeights,
                today = today
            ).totalScore
        }
    }
    val totalFocusMinutes = remember(focusSessions) {
        ExecutionStatsCalculator.summarizeFocus(focusSessions).totalMinutes
    }

    var showEditName by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.userName) { mutableStateOf(settings.userName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .executingTopSafePadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cyberpunk Identity Hero Card
        item(key = "neon_profile_identity") {
            val neonPhase4 = LocalPhase4Actions.current
            val neonMaxAura = neonPhase4?.isMaxAuraActive == true
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlassCard(
                    cornerRadius = 20.dp,
                    borderBrush = Brush.horizontalGradient(listOf(palette.cyan, palette.magenta))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        NeonCyberCityHeaderArt(modifier = Modifier.matchParentSize())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val avatarShape = CyberChamferShape(cutDp = 12.dp, topLeftCut = true, topRightCut = false, bottomRightCut = true, bottomLeftCut = false)
                            MaxAuraAvatarFrame(
                                enabled = neonMaxAura,
                                size = 76.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(avatarShape)
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(listOf(palette.cyan, palette.magenta)),
                                            shape = avatarShape
                                        )
                                        .clickable {
                                            haptics.buttonPress()
                                            neonPhotoController.openActionMenu()
                                        }
                                ) {
                                    val bmp = avatarBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = stringResource(R.string.a11y_profile_photo),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        NeonCyberExecutorAvatar()
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable { showEditName = true }
                                ) {
                                    Text(
                                        text = settings.userName.ifBlank { "Executor" },
                                        fontFamily = ExecutingFonts.ManropeFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_edit_name), tint = palette.cyan, modifier = Modifier.size(16.dp))
                                }
                                Text(stringResource(R.string.ui_build_execute_stay_locked_in),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NeonBadgeChip(
                                        text = "${currentBestStreak}D STREAK",
                                        accent = palette.flameOrange
                                    )
                                    NeonBadgeChip(
                                        text = "${totalFocusMinutes / 60}H ${totalFocusMinutes % 60}M FOCUS",
                                        accent = palette.lime
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileFeaturedBadgeStrip(
                    highestRank = neonPhase4?.highestEarnedRank ?: `in`.evorez.executing.domain.engine.DisciplineRank.UNRANKED,
                    featuredRank = neonPhase4?.featuredBadgeRank,
                    maxAuraActive = neonMaxAura,
                    onClick = onOpenRanksAndRewards
                )
            }
        }

        // Appearance
        item(key = "neon_settings_appearance") {
            NeonSectionHeader(title = "APPEARANCE")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(if (palette.isDark) Icons.Outlined.DarkMode else Icons.Outlined.LightMode, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.ui_dark_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = palette.isDark,
                            onCheckedChange = { v ->
                                haptics.buttonPress()
                                onUpdateSettings { it.withUnifiedDarkMode(v) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.cyan), checkedTrackColor = palette.cyan)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Palette,
                        accent = palette.magenta,
                        title = "Theme & Appearance",
                        trailingText = "",
                        onClick = onOpenAppearanceStudio
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.cyan)
                            Column {
                                Text(stringResource(R.string.ui_lite_mode), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                                Text(stringResource(R.string.ui_simplify_glow_glass_for_speed), style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Switch(
                            checked = settings.liteMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(liteMode = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = resolveAccentOnColor(palette.cyan), checkedTrackColor = palette.cyan)
                        )
                    }
                }
            }
        }

        // Notifications
        item(key = "neon_settings_notifications") {
            NeonSectionHeader(title = "NOTIFICATIONS")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = palette.cyan)
                            Text(stringResource(R.string.a11y_reminders), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = notifController.isChecked(settings),
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                notifController.setEnabled(enabled)
                                if (enabled && notifController.hasSystemPermission) onEnsureRemindersEnabled()
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF050814), checkedTrackColor = palette.lime)
                        )
                    }
                }
            }
        }

        // Focus & Behavior
        item(key = "neon_settings_focus_behavior") {
            NeonSectionHeader(title = "FOCUS & BEHAVIOR")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonProfileNavRow(
                        icon = Icons.Outlined.FlashOn,
                        accent = palette.lime,
                        title = "Focus Studio",
                        trailingText = "",
                        onClick = onOpenFocus
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_sound_effects), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
                            checked = settings.focusSoundEnabled,
                            onCheckedChange = { enabled ->
                                haptics.buttonPress()
                                onUpdateSettings { it.copy(focusSoundEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Vibration, contentDescription = null, tint = palette.violet)
                            Text(stringResource(R.string.ui_haptic_feedback), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
                        }
                        Switch(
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
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = palette.violet)
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.TrackChanges,
                        accent = palette.magenta,
                        title = "Goals",
                        trailingText = "",
                        onClick = onOpenGoals
                    )
                }
            }
        }

        // Data, Backup & About
        item(key = "neon_settings_data_about") {
            NeonSectionHeader(title = "DATA, BACKUP & ABOUT")
            Spacer(Modifier.height(6.dp))
            NeonGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val neonCloudAction = LocalPhase4Actions.current?.openAccountCloudBackup
                    NeonProfileNavRow(
                        icon = Icons.Outlined.CloudQueue,
                        accent = palette.cyan,
                        title = "Account & Cloud Backup",
                        trailingText = "",
                        onClick = { neonCloudAction?.invoke() ?: onOpenBackup() }
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Backup,
                        accent = palette.cyan,
                        title = "Backup & Restore",
                        trailingText = "",
                        onClick = onOpenBackup
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.Settings,
                        accent = palette.inkSecondary,
                        title = "All Preferences & About",
                        trailingText = "",
                        onClick = onOpenSettings
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.EmojiEvents,
                        accent = palette.cyan,
                        title = "Ranks & Rewards",
                        trailingText = "",
                        onClick = onOpenRanksAndRewards
                    )
                    HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                    NeonProfileNavRow(
                        icon = Icons.Outlined.AutoAwesome,
                        accent = palette.lime,
                        title = "Executing Premium",
                        trailingText = "Free",
                        onClick = onOpenPremiumPlans
                    )
                }
            }
        }

        // Bottom Genuine Telemetry Row (Execution Score | Habits Completed)
        item(key = "neon_profile_bottom_telemetry") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(palette.magenta.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.magenta)
                        }
                        Column {
                            Text(stringResource(R.string.ui_execution_score),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 9.sp,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = todayScore?.let { "$it / 100" } ?: "—",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
                NeonGlassCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CyberChamferShape(cutDp = 7.dp))
                                .background(palette.lime.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.lime)
                        }
                        Column {
                            Text(stringResource(R.string.ui_habits_completed),
                                fontFamily = ExecutingFonts.IbmPlexMonoFamily,
                                fontSize = 9.sp,
                                color = palette.inkSecondary
                            )
                            Text(
                                text = "$totalCompletedAllTime",
                                fontFamily = ExecutingFonts.ManropeFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = palette.cardBg,
            title = { Text(stringResource(R.string.ui_profile_name), color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text(stringResource(R.string.ui_display_name_2)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateSettings { it.copy(userName = draftName.trim()) }
                    showEditName = false
                }) { Text(stringResource(R.string.ui_save), color = palette.cyan) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(stringResource(R.string.a11y_cancel), color = palette.inkSecondary) }
            }
        )
    }
}

@Composable
private fun NeonProfileNavRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    trailingText: String,
    onClick: () -> Unit
) {
    val palette = LocalNeonColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.inkPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (trailingText.isNotEmpty()) {
                Text(trailingText, style = MaterialTheme.typography.labelSmall, color = palette.cyan)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}

package `in`.evorez.executing.ui.screens.vanguard

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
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
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
import `in`.evorez.executing.ui.components.fluentHabitIconRes
import `in`.evorez.executing.ui.components.rememberUniversalCalendarController
import `in`.evorez.executing.ui.components.rememberUniversalCompactTimelineState
import `in`.evorez.executing.ui.components.rememberUniversalProfilePhotoController
import `in`.evorez.executing.ui.components.universalCompactTimelineItems
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class VanguardHabitsFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    ARCHIVE("Archive")
}

private enum class VanguardStatsPeriod(val label: String, val days: Long) {
    WEEK("Week", 7L),
    MONTH("Month", 30L),
    YEAR("Year", 365L)
}

private enum class VanguardPlanSubTab(val label: String) {
    CALENDAR("Calendar"),
    ROUTINES("Routines")
}

private val vanguardHeaderDateFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)
private val vanguardDayBannerFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val vanguardImpactWords = listOf("POW!", "BAM!", "DONE!", "ZAP!", "BOOM!")

@Composable
fun VanguardEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    routines: List<RoutineWithHabits>,
    focusSessions: List<FocusSessionEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onOpenNumericLog: (HabitEntity, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onArchiveHabit: (Long, Boolean) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSavePlannerBlock: (PlannerBlockEntity) -> Unit,
    onDeletePlannerBlock: (Long) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenAppearanceStudio: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {}
) {
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val palette = remember(resolved.isDark, resolved.editionAccentId, resolved.accentIntensity) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.VANGUARD,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        buildVanguardPalette(resolved.isDark, accentOverride = accentOverride)
    }

    var currentTab by rememberSaveable { mutableStateOf(VanguardTab.HOME) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) { LocalDate.parse(selectedDateIso) }
    val today = rememberCurrentLocalDate()

    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }
    var showPlannerCreator by remember { mutableStateOf(false) }

    var impactBurstId by remember { mutableIntStateOf(0) }
    var impactWordIndex by remember { mutableIntStateOf(0) }

    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by remember { mutableStateOf<String?>(null) }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }

    val photoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val widgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.VANGUARD)
    }
    val boardData = remember(settings, activeHabits, allLogs, allTasks, allBlocks, focusSessions, trackers, trackerLogs) {
        UniversalWidgetBoardData(
            settings = settings,
            activeHabits = activeHabits,
            allLogs = allLogs,
            allTasks = allTasks,
            allBlocks = allBlocks,
            focusSessions = focusSessions,
            trackers = trackers,
            trackerLogs = trackerLogs
        )
    }

    val bestStreak = remember(activeHabits, allLogs, today) {
        val logsByHabit = allLogs.groupBy { it.habitId }
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today).currentStreak
        } ?: 0
    }

    val triggerImpact = {
        impactWordIndex = (impactWordIndex + 1) % vanguardImpactWords.size
        impactBurstId++
    }

    val handleHabitToggle: (HabitEntity, LocalDate) -> Unit = { habit, date ->
        if (habit.type == HabitType.NUMERICAL) {
            onOpenNumericLog(habit, date)
        } else {
            val iso = date.toString()
            val existing = allLogs.firstOrNull { it.habitId == habit.id && it.dateIso == iso }
            val willComplete = existing?.state != HabitDayState.COMPLETED
            haptics.habitCheck(willComplete)
            if (willComplete) triggerImpact()
            onToggleHabitOnDate(habit, date)
        }
    }

    val handleTaskToggle: (TaskEntity) -> Unit = { task ->
        val willComplete = !task.isCompleted
        haptics.habitCheck(willComplete)
        if (willComplete) triggerImpact()
        onToggleTask(task)
    }

    val logHydration: () -> Unit = {
        val todayIso = today.toString()
        val water = trackers.firstOrNull {
            it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
        } ?: trackers.firstOrNull()
        if (water != null) {
            val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
            onLogTrackerValue(water.id, todayIso, cur + 1.0)
            haptics.habitCheck(true)
            triggerImpact()
        }
    }

    BackHandler(enabled = searchOpen || widgetEditMode || currentTab != VanguardTab.HOME) {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            widgetEditMode -> widgetEditMode = false
            else -> currentTab = VanguardTab.HOME
        }
    }

    val userInitials = remember(settings.userName) {
        settings.userName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "E" }
    }

    val openGalleryForSlot: (UniversalWidgetPlacement) -> Unit = { slot ->
        galleryTargetPlacement = slot
        replacingWidgetId = null
        showWidgetGallery = true
    }
    val openReplaceForWidget: (String, UniversalWidgetPlacement) -> Unit = { id, slot ->
        galleryTargetPlacement = slot
        replacingWidgetId = id
        showWidgetGallery = true
    }
    val updateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit = { next ->
        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.VANGUARD, next) }
    }

    CompositionLocalProvider(LocalVanguardColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = !searchOpen,
            litePillBackgroundColor = palette.panelBg,
            litePillBorderColor = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline,
            glassTintColor = Color.Transparent,
            resetKey = currentTab,
            floatingActionContent = if (!searchOpen && (currentTab == VanguardTab.HOME || currentTab == VanguardTab.HABITS || currentTab == VanguardTab.PLAN)) {
                {
                    VanguardComicFab(
                        onClick = {
                            haptics.buttonPress()
                            if (currentTab == VanguardTab.PLAN) {
                                showPlannerCreator = true
                            } else {
                                editingHabit = null
                                showHabitEditor = true
                            }
                        }
                    )
                }
            } else null,
            navBarContent = { onInteractionChanged ->
                VanguardBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        haptics.segmentSwitch()
                        currentTab = tab
                    },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged
                )
            }
        ) { bottomClearance ->
            VanguardComicBackdrop {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().executingTopSafePadding()) {
                        if (currentTab == VanguardTab.HOME && !searchOpen) {
                            VanguardTopBrandBar(
                                dateSubtitle = today.format(vanguardHeaderDateFmt),
                                streakDays = bestStreak,
                                userInitials = userInitials,
                                avatarBitmap = avatarBitmap,
                                onToggleTheme = {
                                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                                },
                                onCalendarClick = { currentTab = VanguardTab.PLAN },
                                onSearchClick = { searchOpen = true },
                                onProfileClick = { currentTab = VanguardTab.PROFILE },
                                onProfilePhotoClick = { photoController.openActionMenu() },
                                onOpenSettings = onOpenSettings,
                                onOpenAppearanceStudio = onOpenAppearanceStudio,
                                onOpenFocus = onOpenFocus,
                                onOpenGoals = onOpenGoals,
                                onOpenRoutines = onOpenRoutines,
                                onOpenBackup = onOpenBackup,
                                showRankBadge = true,
                                rankingState = rankingState,
                                rewardsSnapshot = rewardsSnapshot,
                                onOpenRanksAndRewards = onOpenRanksAndRewards,
                                onOpenPremiumPlans = onOpenPremiumPlans
                            )
                        }

                        if (searchOpen) {
                            VanguardSearchPanel(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                activeHabits = activeHabits,
                                onClose = {
                                    searchOpen = false
                                    searchQuery = ""
                                },
                                onSelectHabit = { habit ->
                                    searchOpen = false
                                    searchQuery = ""
                                    onOpenHabitDetail(habit.id)
                                }
                            )
                        } else {
                            when (currentTab) {
                                VanguardTab.HOME -> VanguardHomeTab(
                                    today = today,
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    bestStreak = bestStreak,
                                    widgetLayout = widgetLayout,
                                    boardData = boardData,
                                    widgetEditMode = widgetEditMode,
                                    onEnterWidgetEdit = { widgetEditMode = true },
                                    onExitWidgetEdit = { widgetEditMode = false },
                                    onOpenGalleryForPlacement = openGalleryForSlot,
                                    onReplaceWidget = openReplaceForWidget,
                                    onUpdateWidgetLayout = updateWidgetLayout,
                                    onToggleHabitOnDate = handleHabitToggle,
                                    onToggleTask = handleTaskToggle,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onLongPressHabit = { longPressedHabit = it },
                                    onOpenFocus = onOpenFocus,
                                    onOpenHabits = { currentTab = VanguardTab.HABITS },
                                    onOpenInsights = { currentTab = VanguardTab.STATS },
                                    onOpenGoals = onOpenGoals,
                                    onLogHydration = logHydration,
                                    onToggleDiscipline = {
                                        onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
                                    },
                                    bottomClearance = bottomClearance
                                )

                                VanguardTab.HABITS -> VanguardHabitsTab(
                                    today = today,
                                    activeHabits = activeHabits,
                                    archivedHabits = archivedHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    widgetLayout = widgetLayout,
                                    boardData = boardData,
                                    widgetEditMode = widgetEditMode,
                                    onEnterWidgetEdit = { widgetEditMode = true },
                                    onExitWidgetEdit = { widgetEditMode = false },
                                    onOpenGalleryForPlacement = openGalleryForSlot,
                                    onReplaceWidget = openReplaceForWidget,
                                    onUpdateWidgetLayout = updateWidgetLayout,
                                    onOpenSearch = { searchOpen = true },
                                    onOpenFocus = onOpenFocus,
                                    onOpenGoals = onOpenGoals,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onToggleHabitOnDate = handleHabitToggle,
                                    onToggleTask = handleTaskToggle,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onLongPressHabit = { longPressedHabit = it },
                                    onUnarchiveHabit = { id -> onArchiveHabit(id, false) },
                                    onAddHabit = {
                                        editingHabit = null
                                        showHabitEditor = true
                                    },
                                    onOpenAppearanceStudio = onOpenAppearanceStudio,
                                    bottomClearance = bottomClearance
                                )

                                VanguardTab.PLAN -> VanguardPlanTab(
                                    today = today,
                                    selectedDate = selectedDate,
                                    onSelectDate = { selectedDateIso = it.toString() },
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    allBlocks = allBlocks,
                                    routines = routines,
                                    widgetLayout = widgetLayout,
                                    boardData = boardData,
                                    widgetEditMode = widgetEditMode,
                                    onEnterWidgetEdit = { widgetEditMode = true },
                                    onExitWidgetEdit = { widgetEditMode = false },
                                    onOpenGalleryForPlacement = openGalleryForSlot,
                                    onReplaceWidget = openReplaceForWidget,
                                    onUpdateWidgetLayout = updateWidgetLayout,
                                    onToggleHabitOnDate = handleHabitToggle,
                                    onToggleTask = handleTaskToggle,
                                    onToggleBlockCompleted = { block ->
                                        val next = !block.isCompleted
                                        haptics.habitCheck(next)
                                        if (next) triggerImpact()
                                        onSavePlannerBlock(block.copy(isCompleted = next))
                                    },
                                    onDeleteBlock = { onDeletePlannerBlock(it.id) },
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onOpenCreateBlock = { showPlannerCreator = true },
                                    bottomClearance = bottomClearance
                                )

                                VanguardTab.STATS -> VanguardStatsTab(
                                    today = today,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    bestStreak = bestStreak,
                                    widgetLayout = widgetLayout,
                                    boardData = boardData,
                                    widgetEditMode = widgetEditMode,
                                    onEnterWidgetEdit = { widgetEditMode = true },
                                    onExitWidgetEdit = { widgetEditMode = false },
                                    onOpenGalleryForPlacement = openGalleryForSlot,
                                    onReplaceWidget = openReplaceForWidget,
                                    onUpdateWidgetLayout = updateWidgetLayout,
                                    bottomClearance = bottomClearance
                                )

                                VanguardTab.PROFILE -> VanguardProfileTab(
                                    today = today,
                                    settings = settings,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
                                    bestStreak = bestStreak,
                                    userInitials = userInitials,
                                    avatarBitmap = avatarBitmap,
                                    rankingState = rankingState,
                                    onChangePhoto = { photoController.openActionMenu() },
                                    onOpenAppearanceStudio = onOpenAppearanceStudio,
                                    onToggleWidgetsCustomize = {
                                        onUpdateSettings { it.copy(widgetCustomizationEnabled = !it.widgetCustomizationEnabled) }
                                        currentTab = VanguardTab.HOME
                                        widgetEditMode = true
                                    },
                                    onOpenSettings = onOpenSettings,
                                    onOpenGoals = onOpenGoals,
                                    onOpenRanksAndRewards = onOpenRanksAndRewards,
                                    onOpenPremiumPlans = onOpenPremiumPlans,
                                    onOpenBackup = onOpenBackup,
                                    bottomClearance = bottomClearance
                                )
                            }
                        }
                    }

                    // Comic impact burst pop on task completion
                    VanguardImpactBurstOverlay(
                        burstTriggerId = impactBurstId,
                        impactWord = vanguardImpactWords[impactWordIndex],
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 84.dp)
                    )
                }
            }
        }
    }

    if (showHabitEditor) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            defaultDateIso = selectedDateIso,
            defaultScheduleType = ScheduleType.DAILY,
            onDismiss = {
                showHabitEditor = false
                editingHabit = null
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveHabit(saved)
                showHabitEditor = false
                editingHabit = null
            }
        )
    }

    if (showPlannerCreator) {
        VanguardPlannerBlockSheet(
            date = selectedDate,
            onDismiss = { showPlannerCreator = false },
            onSave = { block ->
                onSavePlannerBlock(block)
                showPlannerCreator = false
            }
        )
    }

    longPressedHabit?.let { habit ->
        TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { longPressedHabit = null },
            onEdit = {
                editingHabit = habit
                longPressedHabit = null
                showHabitEditor = true
            },
            onDetails = {
                longPressedHabit = null
                onOpenHabitDetail(habit.id)
            },
            onDelete = {
                habitPendingDelete = habit
                longPressedHabit = null
            }
        )
    }

    habitPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            containerColor = palette.panelBg,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = {
                Text(
                    "Delete Habit?",
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic
                )
            },
            text = {
                Text("Remove \"${target.name}\" and its logs from your Vanguard roster?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHabit(target)
                        habitPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }

    if (showWidgetGallery) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.VANGUARD,
            currentLayout = widgetLayout,
            data = boardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, targetSlot ->
                val next = UniversalWidgetLayoutStore.addWidget(widgetLayout, kind, useOriginStyle, targetSlot)
                updateWidgetLayout(next)
            },
            onReplaceWidget = { oldId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(widgetLayout, oldId, newKind, useOriginStyle)
                updateWidgetLayout(next)
            },
            onDismiss = {
                showWidgetGallery = false
                replacingWidgetId = null
            }
        )
    }
}

@Composable
private fun VanguardComicFab(onClick: () -> Unit) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val shadowOff = if (resolved.liteMode || !resolved.shadowsEnabled) 0.dp else 3.dp
    val border = if (palette.isDark) palette.inkPrimary else palette.inkOutline

    Box(
        modifier = Modifier
            .size(54.dp)
            .then(
                if (shadowOff > 0.dp) {
                    Modifier.drawBehind {
                        val o = shadowOff.toPx()
                        drawCircle(
                            color = if (palette.isDark) Color.Black else palette.shadowInk,
                            radius = size.minDimension / 2f,
                            center = Offset(size.width / 2f + o, size.height / 2f + o)
                        )
                    }
                } else Modifier
            )
            .clip(CircleShape)
            .background(palette.accent)
            .border(2.dp, border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "Add",
            tint = palette.onAccent,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun VanguardHomeTab(
    today: LocalDate,
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    bestStreak: Int,
    widgetLayout: List<UniversalWidgetInstance>,
    boardData: UniversalWidgetBoardData,
    widgetEditMode: Boolean,
    onEnterWidgetEdit: () -> Unit,
    onExitWidgetEdit: () -> Unit,
    onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    onUpdateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenGoals: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalVanguardColors.current
    val todayIso = remember(today) { today.toString() }
    val todayLogsByHabit = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val scheduledHabits = remember(activeHabits, today) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) }
    }
    val todayTasks = remember(allTasks, todayIso) {
        allTasks.filter { it.dateIso == todayIso }
    }

    val doneHabits = scheduledHabits.count { h ->
        HabitScheduleEngine.resolveDayState(h, today, todayLogsByHabit[h.id], today) == HabitDayState.COMPLETED
    }
    val doneTasks = todayTasks.count { it.isCompleted }
    val totalToday = scheduledHabits.size + todayTasks.size
    val doneToday = doneHabits + doneTasks
    val progressFrac = if (totalToday == 0) 0f else doneToday.toFloat() / totalToday.toFloat()

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Optional TOP widget slot
        item(key = "vanguard_home_top_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.VANGUARD,
                layout = widgetLayout,
                data = boardData,
                editMode = widgetEditMode,
                lazyListState = listState,
                placement = UniversalWidgetPlacement.HOME_TOP,
                onEnterEditMode = onEnterWidgetEdit,
                onExitEditMode = onExitWidgetEdit,
                onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                onReplaceWidget = onReplaceWidget,
                onUpdateLayout = onUpdateWidgetLayout,
                onToggleHabitToday = { h -> onToggleHabitOnDate(h, today) },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onOpenFocus = onOpenFocus,
                onOpenHabits = onOpenHabits,
                onOpenInsights = onOpenInsights,
                onOpenGoals = onOpenGoals,
                onLogHydration = onLogHydration,
                onToggleDiscipline = onToggleDiscipline
            )
        }

        // 1. Hero Comic Panel Banner ("DISCIPLINE BUILDS MOMENTUM")
        item(key = "vanguard_hero_banner") {
            VanguardHeroComicBanner(
                completedToday = doneToday,
                totalToday = totalToday,
                streakDays = bestStreak
            )
        }

        // 2. Today's Progress + Speed-Line Progress Bar
        item(key = "vanguard_today_progress") {
            VanguardComicPanel(
                padding = PaddingValues(14.dp),
                halftoneAccent = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Progress",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        ),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "$doneToday / $totalToday",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.accent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                VanguardSpeedLineProgressBar(progress = progressFrac)
            }
        }

        // Optional MIDDLE widget slot
        item(key = "vanguard_home_mid_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.VANGUARD,
                layout = widgetLayout,
                data = boardData,
                editMode = widgetEditMode,
                lazyListState = listState,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                onEnterEditMode = onEnterWidgetEdit,
                onExitEditMode = onExitWidgetEdit,
                onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                onReplaceWidget = onReplaceWidget,
                onUpdateLayout = onUpdateWidgetLayout,
                onToggleHabitToday = { h -> onToggleHabitOnDate(h, today) },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onOpenFocus = onOpenFocus,
                onOpenHabits = onOpenHabits,
                onOpenInsights = onOpenInsights,
                onOpenGoals = onOpenGoals,
                onLogHydration = onLogHydration,
                onToggleDiscipline = onToggleDiscipline
            )
        }

        // 3. Today's Habits & Tasks List
        if (scheduledHabits.isEmpty() && todayTasks.isEmpty()) {
            item(key = "vanguard_empty_today") {
                VanguardComicPanel(padding = PaddingValues(18.dp)) {
                    Text(
                        text = "No missions scheduled today",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        ),
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + to add a daily habit or mission to your Vanguard roster.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
            }
        } else {
            items(scheduledHabits, key = { "vh_habit_${it.id}" }) { habit ->
                val dayState = HabitScheduleEngine.resolveDayState(
                    habit,
                    today,
                    todayLogsByHabit[habit.id],
                    today
                )
                val completed = dayState == HabitDayState.COMPLETED
                val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                VanguardChecklistRow(
                    habit = habit,
                    completed = completed,
                    streak = streak,
                    onToggle = { onToggleHabitOnDate(habit, today) },
                    onClick = { onOpenHabitDetail(habit.id) },
                    onLongClick = { onLongPressHabit(habit) }
                )
            }

            items(todayTasks, key = { "vh_task_${it.id}" }) { task ->
                VanguardTaskRow(
                    task = task,
                    onToggle = { onToggleTask(task) }
                )
            }
        }

        // 4. Built-in Comic Strip Summary Widget + Customizable Universal Widget Board
        item(key = "vanguard_home_widgets") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VanguardQuickStreakAndWeekStripWidget(
                    today = today,
                    bestStreak = bestStreak,
                    doneToday = doneToday,
                    totalToday = totalToday,
                    activeHabits = activeHabits,
                    allLogs = allLogs
                )

                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.VANGUARD,
                    layout = widgetLayout,
                    data = boardData,
                    editMode = widgetEditMode,
                    lazyListState = listState,
                    placement = UniversalWidgetPlacement.HOME_BOTTOM,
                    onEnterEditMode = onEnterWidgetEdit,
                    onExitEditMode = onExitWidgetEdit,
                    onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                    onReplaceWidget = onReplaceWidget,
                    onUpdateLayout = onUpdateWidgetLayout,
                    onToggleHabitToday = { h -> onToggleHabitOnDate(h, today) },
                    onToggleTask = onToggleTask,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus,
                    onOpenHabits = onOpenHabits,
                    onOpenInsights = onOpenInsights,
                    onOpenGoals = onOpenGoals,
                    onLogHydration = onLogHydration,
                    onToggleDiscipline = onToggleDiscipline
                )
            }
        }
    }
}

@Composable
private fun VanguardQuickStreakAndWeekStripWidget(
    today: LocalDate,
    bestStreak: Int,
    doneToday: Int,
    totalToday: Int,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>
) {
    val palette = LocalVanguardColors.current
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    VanguardComicPanel(padding = PaddingValues(14.dp), halftoneAccent = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left stat cell: Day Streak
            VanguardComicPanel(
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp,
                containerColor = palette.paperRecessed,
                outlineWidth = 1.5.dp,
                shadowOffset = 2.dp,
                padding = PaddingValues(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "$bestStreak",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Day Streak",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkSecondary
                        )
                    }
                }
            }

            // Right stat cell: Today Done/Total
            VanguardComicPanel(
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp,
                containerColor = palette.paperRecessed,
                outlineWidth = 1.5.dp,
                shadowOffset = 2.dp,
                padding = PaddingValues(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = palette.emerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "$doneToday/$totalToday",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { d ->
                val iso = d.toString()
                val dLogs = logsByDate[iso].orEmpty().associateBy { it.habitId }
                val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                val allDone = sched.isNotEmpty() && sched.all { h ->
                    HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
                }
                val isToday = d == today
                val border = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = d.dayOfWeek.name.take(1),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isToday) FontWeight.Black else FontWeight.Bold
                        ),
                        color = if (isToday) palette.accent else palette.inkSecondary
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (allDone) palette.accent else palette.panelElevated)
                            .border(
                                width = if (isToday) 2.dp else 1.4.dp,
                                color = if (isToday && !allDone) palette.accent else border,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (allDone) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Complete",
                                tint = palette.onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VanguardChecklistRow(
    habit: HabitEntity,
    completed: Boolean,
    streak: Int,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val shape = RoundedCornerShape(14.dp)
    val border = if (palette.isDark) {
        if (completed) palette.accent else Color(0xFF3E5283)
    } else palette.inkOutline
    val shadowOff = if (resolved.liteMode || !resolved.shadowsEnabled) 0.dp else 3.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (shadowOff > 0.dp) {
                    Modifier.drawBehind {
                        val o = shadowOff.toPx()
                        val r = 14.dp.toPx()
                        drawRoundRect(
                            color = if (palette.isDark) Color.Black.copy(alpha = 0.7f) else palette.shadowInk,
                            topLeft = Offset(o, o),
                            size = size,
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                } else Modifier
            )
            .clip(shape)
            .background(palette.panelBg)
            .border(1.8.dp, border, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (completed) palette.accentSoft else palette.navyPrimary.copy(alpha = 0.12f))
                .border(1.4.dp, border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            val iconRes = fluentHabitIconRes(habit.iconKey, habit.name)
            if (iconRes != null) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Icon(
                    imageVector = vanguardHabitIcon(habit),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (completed) palette.inkMuted else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                if (habit.category.isNotBlank()) append(habit.category)
                if (habit.reminderTimeMinutes != null) {
                    if (isNotEmpty()) append(" · ")
                    append(formatTime12Hour(habit.reminderTimeMinutes))
                }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (streak > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.goldSoft,
                border = BorderStroke(1.2.dp, border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$streak",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (palette.isDark) palette.gold else palette.inkPrimary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (completed) palette.accent else palette.panelElevated)
                .border(2.dp, if (completed) border else palette.inkOutline, CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Done",
                    tint = palette.onAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun VanguardTaskRow(
    task: TaskEntity,
    onToggle: () -> Unit
) {
    val palette = LocalVanguardColors.current
    val border = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline
    VanguardComicPanel(
        cornerRadius = 14.dp,
        outlineWidth = 1.6.dp,
        shadowOffset = 2.5.dp,
        onClick = onToggle,
        padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (task.isCompleted) palette.accent else palette.panelElevated)
                    .border(1.8.dp, border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Complete",
                        tint = palette.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (task.isCompleted) palette.inkMuted else palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VanguardHabitsTab(
    today: LocalDate,
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    widgetLayout: List<UniversalWidgetInstance>,
    boardData: UniversalWidgetBoardData,
    widgetEditMode: Boolean,
    onEnterWidgetEdit: () -> Unit,
    onExitWidgetEdit: () -> Unit,
    onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    onUpdateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onUnarchiveHabit: (Long) -> Unit,
    onAddHabit: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalVanguardColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    var filter by rememberSaveable { mutableStateOf(VanguardHabitsFilter.ALL) }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }

    val allCombined = remember(activeHabits, archivedHabits) { activeHabits + archivedHabits }
    val filteredHabits = remember(filter, activeHabits, archivedHabits, allCombined) {
        when (filter) {
            VanguardHabitsFilter.ALL -> allCombined
            VanguardHabitsFilter.ACTIVE -> activeHabits
            VanguardHabitsFilter.ARCHIVE -> archivedHabits
        }
    }

    val todayIso = remember(today) { today.toString() }
    val todayLogs = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }

    val listState = rememberLazyListState()
    val timelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = listState,
        timelineStartIndex = 2,
        active = showTimelineView
    )
    val timelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.accent,
            onAccent = palette.onAccent,
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.panelBg,
            cardBorder = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline,
            chipBg = palette.chipInactiveBg,
            railColor = palette.accent.copy(alpha = 0.35f),
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned comic header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Habits",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic
                    ),
                    color = palette.inkPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            onOpenSearch()
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.panelBg)
                            .border(1.5.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline, CircleShape)
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            onOpenAppearanceStudio()
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.panelBg)
                            .border(1.5.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline, CircleShape)
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = "Appearance", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = timelineStyle,
                onSelectTimeline = { showTimelineView = it }
            )

            if (!showTimelineView) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VanguardComicPill(
                        text = "All (${allCombined.size})",
                        selected = filter == VanguardHabitsFilter.ALL,
                        onClick = {
                            haptics.segmentChange()
                            filter = VanguardHabitsFilter.ALL
                        }
                    )
                    VanguardComicPill(
                        text = "Active (${activeHabits.size})",
                        selected = filter == VanguardHabitsFilter.ACTIVE,
                        onClick = {
                            haptics.segmentChange()
                            filter = VanguardHabitsFilter.ACTIVE
                        }
                    )
                    VanguardComicPill(
                        text = "Archive (${archivedHabits.size})",
                        selected = filter == VanguardHabitsFilter.ARCHIVE,
                        onClick = {
                            haptics.segmentChange()
                            filter = VanguardHabitsFilter.ARCHIVE
                        }
                    )
                }
            } else {
                UniversalCompactTimelineJumpBar(
                    state = timelineState,
                    style = timelineStyle
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "vanguard_habits_top_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.VANGUARD,
                    layout = widgetLayout,
                    data = boardData,
                    editMode = widgetEditMode,
                    lazyListState = listState,
                    placement = UniversalWidgetPlacement.HABITS_TOP,
                    onEnterEditMode = onEnterWidgetEdit,
                    onExitEditMode = onExitWidgetEdit,
                    onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                    onReplaceWidget = onReplaceWidget,
                    onUpdateLayout = onUpdateWidgetLayout,
                    onToggleHabitToday = { h -> onToggleHabitOnDate(h, today) },
                    onToggleTask = onToggleTask,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onOpenFocus = onOpenFocus,
                    onOpenHabits = {},
                    onOpenInsights = {},
                    onOpenGoals = onOpenGoals,
                    onLogHydration = {},
                    onToggleDiscipline = {}
                )
            }

            if (showTimelineView) {
                item(key = "vanguard_tl_spacer") { Spacer(modifier = Modifier.height(2.dp)) }
                universalCompactTimelineItems(
                    state = timelineState,
                    style = timelineStyle,
                    habits = activeHabits,
                    logsByDateAndHabit = logsByDateAndHabit,
                    tasksByDate = tasksByDate,
                    onToggleHabitOnDate = onToggleHabitOnDate,
                    onToggleTask = onToggleTask,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onQuickAddForDate = { onAddHabit() },
                    keyPrefix = "vanguard_tl"
                )
            } else {
                if (filteredHabits.isEmpty()) {
                    item(key = "vanguard_habits_empty") {
                        VanguardComicPanel(padding = PaddingValues(18.dp)) {
                            Text(
                                text = if (filter == VanguardHabitsFilter.ARCHIVE) "No archived habits" else "No habits yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic),
                                color = palette.inkPrimary
                            )
                        }
                    }
                } else {
                    items(filteredHabits, key = { "vh_all_${it.id}" }) { habit ->
                        val completed = HabitScheduleEngine.resolveDayState(habit, today, todayLogs[habit.id], today) == HabitDayState.COMPLETED
                        val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                        if (habit.isArchived) {
                            VanguardComicPanel(
                                padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                onClick = { onOpenHabitDetail(habit.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.inkSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onUnarchiveHabit(habit.id) }) {
                                        Icon(Icons.Outlined.Unarchive, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restore", color = palette.accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            VanguardChecklistRow(
                                habit = habit,
                                completed = completed,
                                streak = streak,
                                onToggle = { onToggleHabitOnDate(habit, today) },
                                onClick = { onOpenHabitDetail(habit.id) },
                                onLongClick = { onLongPressHabit(habit) }
                            )
                        }
                    }
                }

                item(key = "vanguard_add_habit_cta") {
                    VanguardComicPanel(
                        cornerRadius = 14.dp,
                        containerColor = palette.accent,
                        outlineWidth = 2.dp,
                        shadowOffset = 3.5.dp,
                        onClick = {
                            haptics.buttonPress()
                            onAddHabit()
                        },
                        padding = PaddingValues(vertical = 13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add Habit",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = palette.onAccent
                            )
                        }
                    }
                }

                item(key = "vanguard_quick_tools") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VanguardComicPill(text = "Focus", selected = false, onClick = onOpenFocus, modifier = Modifier.weight(1f))
                        VanguardComicPill(text = "Routines", selected = false, onClick = onOpenRoutines, modifier = Modifier.weight(1f))
                        VanguardComicPill(text = "Journal", selected = false, onClick = onOpenJournal, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun VanguardPlanTab(
    today: LocalDate,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    routines: List<RoutineWithHabits>,
    widgetLayout: List<UniversalWidgetInstance>,
    boardData: UniversalWidgetBoardData,
    widgetEditMode: Boolean,
    onEnterWidgetEdit: () -> Unit,
    onExitWidgetEdit: () -> Unit,
    onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    onUpdateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleBlockCompleted: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (PlannerBlockEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenCreateBlock: () -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalVanguardColors.current
    val haptics = LocalExecutingHaptics.current
    var subTab by rememberSaveable { mutableStateOf(VanguardPlanSubTab.CALENDAR) }
    val calController = rememberUniversalCalendarController(initialSelectedDate = selectedDate, initialExpanded = true)
    LaunchedEffect(calController.selectedDate) {
        if (calController.selectedDate != selectedDate) {
            onSelectDate(calController.selectedDate)
        }
    }

    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val dayLogs = remember(logsByDate, selectedIso) { logsByDate[selectedIso].orEmpty().associateBy { it.habitId } }
    val dayHabits = remember(activeHabits, selectedDate) {
        activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, selectedDate) }
    }
    val dayTasks = remember(allTasks, selectedIso) { allTasks.filter { it.dateIso == selectedIso } }
    val dayBlocks = remember(allBlocks, selectedIso) {
        allBlocks.filter { it.dateIso == selectedIso }.sortedBy { it.startMinutes }
    }

    val calStyle = remember(palette) {
        val border = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline
        UniversalCalendarStyle(
            containerBg = palette.panelBg,
            containerBorder = border,
            containerCornerRadius = 16.dp,
            titleColor = palette.inkPrimary,
            weekdayColor = palette.inkSecondary,
            navButtonBg = palette.paperRecessed,
            navButtonIcon = palette.inkPrimary,
            accent = palette.accent,
            onAccent = palette.onAccent,
            selectedBg = palette.accent,
            selectedBorder = border,
            selectedText = palette.onAccent,
            todayBorder = palette.accent,
            todayText = palette.accent,
            defaultCellBg = palette.panelElevated,
            defaultCellBorder = border.copy(alpha = 0.28f),
            defaultCellText = palette.inkPrimary,
            futureMutedText = palette.inkMuted,
            allDoneBg = palette.emeraldSoft,
            allDoneText = palette.emerald,
            partialBg = palette.accentSoft,
            missedBg = palette.danger.copy(alpha = 0.14f),
            plannedBg = palette.goldSoft,
            primaryDotColor = palette.emerald,
            secondaryDotColor = palette.gold,
            tertiaryDotColor = palette.accent,
            cellCornerRadius = 10.dp,
            cellAspectSquare = true,
            showContainerCard = true,
            useShortWeekdayLabels = true
        )
    }

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vanguard_plan_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Plan",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        ),
                        color = palette.inkPrimary
                    )
                    if (selectedDate != today && subTab == VanguardPlanSubTab.CALENDAR) {
                        VanguardComicPill(
                            text = "Today",
                            selected = true,
                            onClick = {
                                haptics.calendarSelect()
                                calController.selectDate(today)
                                onSelectDate(today)
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VanguardPlanSubTab.entries.forEach { tab ->
                        VanguardComicPill(
                            text = tab.label,
                            selected = subTab == tab,
                            onClick = {
                                haptics.segmentChange()
                                subTab = tab
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "vanguard_plan_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.VANGUARD,
                layout = widgetLayout,
                data = boardData,
                editMode = widgetEditMode,
                lazyListState = listState,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                onEnterEditMode = onEnterWidgetEdit,
                onExitEditMode = onExitWidgetEdit,
                onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                onReplaceWidget = onReplaceWidget,
                onUpdateLayout = onUpdateWidgetLayout,
                onToggleHabitToday = { h -> onToggleHabitOnDate(h, today) },
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onOpenFocus = {},
                onOpenHabits = {},
                onOpenInsights = {},
                onOpenGoals = {},
                onLogHydration = {},
                onToggleDiscipline = {}
            )
        }

        if (subTab == VanguardPlanSubTab.CALENDAR) {
            item(key = "vanguard_calendar_card") {
                UniversalExpandableCalendar(
                    controller = calController,
                    style = calStyle,
                    today = today,
                    dayVisualFor = { d ->
                        val dIso = d.toString()
                        val dLogs = logsByDate[dIso].orEmpty().associateBy { it.habitId }
                        val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                        val done = sched.count { h ->
                            HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
                        }
                        val status = when {
                            sched.isEmpty() -> CalendarCompletionStatus.NONE
                            d.isAfter(today) -> CalendarCompletionStatus.PLANNED
                            done == sched.size -> CalendarCompletionStatus.ALL_DONE
                            done > 0 -> CalendarCompletionStatus.PARTIAL
                            else -> CalendarCompletionStatus.MISSED
                        }
                        CalendarDayCellVisual(
                            status = status,
                            hasPrimaryDot = sched.isNotEmpty()
                        )
                    }
                )
            }

            item(key = "vanguard_selected_day_title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = if (selectedDate == today) "Today · ${selectedDate.format(vanguardDayBannerFmt)}"
                    else selectedDate.format(vanguardHeaderDateFmt)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        ),
                        color = palette.inkPrimary
                    )
                    TextButton(onClick = onOpenCreateBlock) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Time Block", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(dayBlocks, key = { "vp_blk_${it.id}" }) { block ->
                VanguardComicPanel(
                    padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { onToggleBlockCompleted(block) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "${formatTime12Hour(block.startMinutes)} – ${formatTime12Hour(block.endMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSecondary
                            )
                        }
                        TextButton(onClick = { onDeleteBlock(block) }) {
                            Text("Remove", color = palette.danger, fontSize = 11.sp)
                        }
                    }
                }
            }

            items(dayHabits, key = { "vp_hab_${it.id}" }) { habit ->
                val completed = HabitScheduleEngine.resolveDayState(habit, selectedDate, dayLogs[habit.id], today) == HabitDayState.COMPLETED
                val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                VanguardChecklistRow(
                    habit = habit,
                    completed = completed,
                    streak = streak,
                    onToggle = { onToggleHabitOnDate(habit, selectedDate) },
                    onClick = { onOpenHabitDetail(habit.id) },
                    onLongClick = { onOpenHabitDetail(habit.id) }
                )
            }

            items(dayTasks, key = { "vp_tsk_${it.id}" }) { task ->
                VanguardTaskRow(task = task, onToggle = { onToggleTask(task) })
            }

            if (dayHabits.isEmpty() && dayTasks.isEmpty() && dayBlocks.isEmpty()) {
                item(key = "vanguard_plan_empty") {
                    VanguardComicPanel(padding = PaddingValues(16.dp)) {
                        Text(
                            text = "No missions or time blocks on this day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        } else {
            item(key = "vanguard_routines_cta") {
                VanguardComicPanel(padding = PaddingValues(14.dp), onClick = onOpenRoutines) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Repeat, contentDescription = null, tint = palette.accent)
                            Column {
                                Text("Manage Routines", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic), color = palette.inkPrimary)
                                Text("${routines.size} configured routines", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.inkSecondary)
                    }
                }
            }

            items(routines, key = { "vp_rt_${it.routine.id}" }) { rwh ->
                VanguardComicPanel(padding = PaddingValues(14.dp), onClick = onOpenRoutines) {
                    Text(
                        text = rwh.routine.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${rwh.habits.size} habits in sequence",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSecondary
                    )
                }
            }

            item(key = "vanguard_journal_link") {
                VanguardComicPill(
                    text = "Open Daily Journal",
                    selected = false,
                    onClick = onOpenJournal,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun VanguardStatsTab(
    today: LocalDate,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    bestStreak: Int,
    widgetLayout: List<UniversalWidgetInstance>,
    boardData: UniversalWidgetBoardData,
    widgetEditMode: Boolean,
    onEnterWidgetEdit: () -> Unit,
    onExitWidgetEdit: () -> Unit,
    onOpenGalleryForPlacement: (UniversalWidgetPlacement) -> Unit,
    onReplaceWidget: (String, UniversalWidgetPlacement) -> Unit,
    onUpdateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalVanguardColors.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    var period by rememberSaveable { mutableStateOf(VanguardStatsPeriod.WEEK) }

    val startDate = remember(today, period) { today.minusDays(period.days - 1) }
    val prevStart = remember(startDate, period) { startDate.minusDays(period.days) }
    val prevEnd = remember(startDate) { startDate.minusDays(1) }

    val summary = remember(activeHabits, allLogs, startDate, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, startDate, today, today)
    }
    val prevSummary = remember(activeHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, prevStart, prevEnd, today)
    }
    val consistencyPct = summary.ratePercent ?: 0
    val prevPct = prevSummary.ratePercent ?: consistencyPct
    val deltaPct = consistencyPct - prevPct

    val todayIso = remember(today) { today.toString() }
    val todayLogs = remember(allLogs, todayIso) { allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId } }
    val schedToday = remember(activeHabits, today) { activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, today) } }
    val todayDone = schedToday.count { h ->
        HabitScheduleEngine.resolveDayState(h, today, todayLogs[h.id], today) == HabitDayState.COMPLETED
    }

    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val weekRates = remember(activeHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = logsByDate[d.toString()].orEmpty().associateBy { it.habitId }
            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (sched.isEmpty()) 0f
            else sched.count { h ->
                HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED
            }.toFloat() / sched.size.toFloat()
        }
    }

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vanguard_stats_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stats",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic
                    ),
                    color = palette.inkPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VanguardStatsPeriod.entries.forEach { p ->
                        VanguardComicPill(
                            text = p.label,
                            selected = period == p,
                            onClick = {
                                haptics.segmentChange()
                                period = p
                            }
                        )
                    }
                }
            }
        }

        // Hero Consistency Comic Panel with Bullseye Target
        item(key = "vanguard_stats_hero") {
            VanguardComicPanel(
                cornerRadius = 18.dp,
                containerColor = palette.accent,
                outlineWidth = 2.dp,
                shadowOffset = 4.dp,
                padding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Consistency",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic
                            ),
                            color = palette.onAccent.copy(alpha = 0.92f)
                        )
                        Text(
                            text = "$consistencyPct%",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.onAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0E1629).copy(alpha = 0.28f)
                        ) {
                            val sign = if (deltaPct >= 0) "+" else ""
                            Text(
                                text = "$sign$deltaPct% vs prior ${period.label.lowercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.gold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    VanguardTargetIllustration(size = 82.dp)
                }
            }
        }

        // 3 Metric Tiles: Streak / Done / Total
        item(key = "vanguard_stats_trio") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VanguardStatTile(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = palette.accent,
                    value = "$bestStreak",
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
                VanguardStatTile(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.emerald,
                    value = "$todayDone",
                    label = "Done",
                    modifier = Modifier.weight(1f)
                )
                VanguardStatTile(
                    icon = Icons.Outlined.ListAlt,
                    iconTint = palette.sky,
                    value = "${schedToday.size}",
                    label = "Total",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Weekly Progress Comic Bar Chart
        item(key = "vanguard_weekly_bars") {
            VanguardComicPanel(padding = PaddingValues(16.dp), halftoneAccent = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weekly Progress",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        ),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Mon – Sun",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkSecondary
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weekDays.forEachIndexed { idx, d ->
                        val frac = weekRates.getOrElse(idx) { 0f }
                        val animFrac by animateFloatAsState(
                            targetValue = frac.coerceIn(0.06f, 1f),
                            animationSpec = tween(if (reduceMotion) 0 else 420),
                            label = "vanguardBar_$idx"
                        )
                        val isToday = d == today
                        val border = if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .weight(1f),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(animFrac)
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                        .background(if (frac > 0f) palette.accent else palette.chipInactiveBg)
                                        .border(
                                            1.5.dp,
                                            if (isToday) palette.inkPrimary else border,
                                            RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isToday) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (isToday) palette.accent else palette.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Insight Callout Card
        item(key = "vanguard_insight_callout") {
            val insightText = when {
                bestStreak >= 7 && deltaPct >= 0 ->
                    "You're on a ${bestStreak}-day streak and holding ${consistencyPct}% consistency. Keep the momentum!"
                deltaPct > 0 ->
                    "You're ${deltaPct}% more consistent than the previous ${period.label.lowercase()}. Strong upward curve."
                schedToday.isNotEmpty() && todayDone == schedToday.size ->
                    "100% of today's scheduled missions are locked in. Recovery and preparation win tomorrow."
                else ->
                    "Lock in your first core habit early to anchor your daily execution score."
            }
            VanguardComicPanel(
                cornerRadius = 16.dp,
                containerColor = palette.goldSoft,
                padding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.gold)
                            .border(1.6.dp, palette.inkOutline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF0E1629),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Insight",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic
                            ),
                            color = if (palette.isDark) palette.gold else palette.inkPrimary
                        )
                        Text(
                            text = insightText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (palette.isDark) palette.inkPrimary else palette.inkSecondary
                        )
                    }
                }
            }
        }

        item(key = "vanguard_stats_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.VANGUARD,
                layout = widgetLayout,
                data = boardData,
                editMode = widgetEditMode,
                lazyListState = listState,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                onEnterEditMode = onEnterWidgetEdit,
                onExitEditMode = onExitWidgetEdit,
                onOpenGalleryForPlacement = onOpenGalleryForPlacement,
                onReplaceWidget = onReplaceWidget,
                onUpdateLayout = onUpdateWidgetLayout,
                onToggleHabitToday = {},
                onToggleTask = {},
                onOpenHabitDetail = {},
                onOpenFocus = {},
                onOpenHabits = {},
                onOpenInsights = {},
                onOpenGoals = {},
                onLogHydration = {},
                onToggleDiscipline = {}
            )
        }
    }
}

@Composable
private fun VanguardStatTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalVanguardColors.current
    VanguardComicPanel(
        modifier = modifier,
        cornerRadius = 14.dp,
        padding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.inkPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.inkSecondary
            )
        }
    }
}

@Composable
private fun VanguardProfileTab(
    today: LocalDate,
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    bestStreak: Int,
    userInitials: String,
    avatarBitmap: Bitmap?,
    rankingState: DisciplineRankingState,
    onChangePhoto: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onToggleWidgetsCustomize: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRanksAndRewards: () -> Unit,
    onOpenPremiumPlans: () -> Unit,
    onOpenBackup: () -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalVanguardColors.current
    val haptics = LocalExecutingHaptics.current

    val totalCompletions = remember(allLogs) {
        allLogs.count { it.state == HabitDayState.COMPLETED }
    }
    val consistency30 = remember(activeHabits, allLogs, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, today.minusDays(29), today, today).ratePercent ?: 0
    }
    val displayName = settings.userName.trim().ifBlank { "EXECUTER" }.uppercase()
    val currentRank = rankingState.highestEarnedRank

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vanguard_profile_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic
                    ),
                    color = palette.inkPrimary
                )
                IconButton(
                    onClick = {
                        haptics.buttonPress()
                        onOpenSettings()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.panelBg)
                        .border(1.5.dp, if (palette.isDark) Color(0xFF3E5283) else palette.inkOutline, CircleShape)
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Hero Starburst Avatar Card (real name + real rank)
        item(key = "vanguard_profile_hero") {
            VanguardComicPanel(
                cornerRadius = 18.dp,
                halftoneAccent = true,
                padding = PaddingValues(18.dp),
                onClick = onChangePhoto
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VanguardProfileStarburstBadge(
                        avatarBitmap = avatarBitmap,
                        userInitials = userInitials,
                        size = 86.dp
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.6.sp
                        ),
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "Rank ${currentRank.romanNumeral} · ${currentRank.title} (${rankingState.currentQualifyingStreak}d)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent
                    )
                }
            }
        }

        // 3 Real Stats Tiles
        item(key = "vanguard_profile_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VanguardStatTile(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = palette.accent,
                    value = "$bestStreak",
                    label = "Streak",
                    modifier = Modifier.weight(1f)
                )
                VanguardStatTile(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.emerald,
                    value = "$totalCompletions",
                    label = "Completed",
                    modifier = Modifier.weight(1f)
                )
                VanguardStatTile(
                    icon = Icons.Outlined.TrendingUp,
                    iconTint = palette.sky,
                    value = "$consistency30%",
                    label = "Consistency",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Navigation List inside Comic Panel
        item(key = "vanguard_profile_menu") {
            VanguardComicPanel(cornerRadius = 16.dp, padding = PaddingValues(vertical = 4.dp)) {
                VanguardProfileMenuRow(Icons.Outlined.Palette, "Appearance", "Vanguard", onOpenAppearanceStudio)
                HorizontalDivider(color = palette.inkOutline.copy(alpha = 0.16f))
                VanguardProfileMenuRow(Icons.Outlined.Widgets, "Widgets", null, onToggleWidgetsCustomize)
                HorizontalDivider(color = palette.inkOutline.copy(alpha = 0.16f))
                VanguardProfileMenuRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", currentRank.title, onOpenRanksAndRewards)
                HorizontalDivider(color = palette.inkOutline.copy(alpha = 0.16f))
                VanguardProfileMenuRow(Icons.Outlined.Flag, "Goals & Milestones", null, onOpenGoals)
                HorizontalDivider(color = palette.inkOutline.copy(alpha = 0.16f))
                VanguardProfileMenuRow(Icons.Outlined.Settings, "Settings", null, onOpenSettings)
                HorizontalDivider(color = palette.inkOutline.copy(alpha = 0.16f))
                VanguardProfileMenuRow(Icons.Outlined.Backup, "Data & Backup", null, onOpenBackup)
            }
        }

        item(key = "vanguard_premium_banner") {
            VanguardComicPanel(
                cornerRadius = 16.dp,
                containerColor = palette.navyPrimary,
                onClick = onOpenPremiumPlans,
                padding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "EXECUTING PREMIUM",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic
                            ),
                            color = palette.gold
                        )
                        Text(
                            text = "View Special Edition plans & milestones",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun VanguardProfileMenuRow(
    icon: ImageVector,
    title: String,
    badge: String?,
    onClick: () -> Unit
) {
    val palette = LocalVanguardColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.buttonPress()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.accentSoft
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = palette.inkMuted)
    }
}

@Composable
private fun VanguardSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeHabits: List<HabitEntity>,
    onClose: () -> Unit,
    onSelectHabit: (HabitEntity) -> Unit
) {
    val palette = LocalVanguardColors.current
    val matches = remember(query, activeHabits) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) activeHabits
        else activeHabits.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search Vanguard habits...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close search", tint = palette.inkPrimary)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches, key = { "vs_${it.id}" }) { habit ->
                VanguardComicPanel(
                    padding = PaddingValues(12.dp),
                    onClick = { onSelectHabit(habit) }
                ) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.inkPrimary
                    )
                    if (habit.category.isNotBlank()) {
                        Text(
                            text = habit.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VanguardPlannerBlockSheet(
    date: LocalDate,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val palette = LocalVanguardColors.current
    var title by remember { mutableStateOf("") }
    var startMin by remember { mutableIntStateOf(9 * 60) }
    var endMin by remember { mutableIntStateOf(10 * 60) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panelBg,
        titleContentColor = palette.inkPrimary,
        title = {
            Text(
                text = "New Time Block",
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Mission title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VanguardComicPill(
                        text = "Start: ${formatTime12Hour(startMin)}",
                        selected = false,
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f)
                    )
                    VanguardComicPill(
                        text = "End: ${formatTime12Hour(endMin)}",
                        selected = false,
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) {
                        onSave(
                            PlannerBlockEntity(
                                dateIso = date.toString(),
                                title = trimmed,
                                startMinutes = startMin,
                                endMinutes = maxOf(endMin, startMin + 15)
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)
            ) {
                Text("Add", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkSecondary)
            }
        }
    )

    if (pickingStart) {
        ExecutingTimePickerDialog(
            initialMinutes = startMin,
            onDismiss = { pickingStart = false },
            onConfirm = { h, m ->
                startMin = h * 60 + m
                if (endMin <= startMin) endMin = (startMin + 45).coerceAtMost(23 * 60 + 45)
                pickingStart = false
            }
        )
    }
    if (pickingEnd) {
        ExecutingTimePickerDialog(
            initialMinutes = endMin,
            onDismiss = { pickingEnd = false },
            onConfirm = { h, m ->
                endMin = h * 60 + m
                pickingEnd = false
            }
        )
    }
}

private fun vanguardHabitIcon(habit: HabitEntity): ImageVector {
    val k = "${habit.iconKey.lowercase()} ${habit.name.lowercase()} ${habit.category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "fit" in k || "gym" in k || "run" in k || "walk" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "medit" in k || "mind" in k || "breath" in k -> Icons.Outlined.SelfImprovement
        "sleep" in k || "night" in k -> Icons.Outlined.Nightlight
        "work" in k || "code" in k || "deep" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}

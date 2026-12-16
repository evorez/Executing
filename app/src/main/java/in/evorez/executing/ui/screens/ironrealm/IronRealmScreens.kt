package `in`.evorez.executing.ui.screens.ironrealm

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Backup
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
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import `in`.evorez.executing.ui.components.ExecutingProgressRing
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.components.UniversalCalendarStyle
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.executingTopSafePadding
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
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class IronRealmHabitsFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    ARCHIVE("Archive")
}

private enum class IronRealmStatsPeriod(val label: String, val days: Long) {
    WEEKLY("Weekly", 7L),
    MONTHLY("Monthly", 30L),
    ALL_TIME("All Time", 365L)
}

private enum class IronRealmPlanSubTab(val label: String) {
    CALENDAR("Calendar"),
    ROUTINES("Routines")
}

private val ironRealmDateFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)

@Composable
fun IronRealmEditionRoot(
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
            edition = AppEdition.IRON_REALM,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        buildIronRealmPalette(resolved.isDark, accentOverride = accentOverride)
    }

    var currentTab by rememberSaveable { mutableStateOf(IronRealmTab.HOME) }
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

    var goldBurstId by remember { mutableIntStateOf(0) }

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
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.IRON_REALM)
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

    val handleHabitToggle: (HabitEntity, LocalDate) -> Unit = { habit, date ->
        if (habit.type == HabitType.NUMERICAL) {
            onOpenNumericLog(habit, date)
        } else {
            val iso = date.toString()
            val existing = allLogs.firstOrNull { it.habitId == habit.id && it.dateIso == iso }
            val willComplete = existing?.state != HabitDayState.COMPLETED
            haptics.habitCheck(willComplete)
            if (willComplete) goldBurstId++
            onToggleHabitOnDate(habit, date)
        }
    }

    val handleTaskToggle: (TaskEntity) -> Unit = { task ->
        val willComplete = !task.isCompleted
        haptics.habitCheck(willComplete)
        if (willComplete) goldBurstId++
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
            goldBurstId++
        }
    }

    BackHandler(enabled = searchOpen || widgetEditMode || currentTab != IronRealmTab.HOME) {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            widgetEditMode -> widgetEditMode = false
            else -> currentTab = IronRealmTab.HOME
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
        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.IRON_REALM, next) }
    }

    CompositionLocalProvider(LocalIronRealmColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = !searchOpen,
            litePillBackgroundColor = palette.navPillBg,
            litePillBorderColor = palette.engravedBorder,
            glassTintColor = Color.Transparent,
            resetKey = currentTab,
            floatingActionContent = if (!searchOpen && (currentTab == IronRealmTab.HOME || currentTab == IronRealmTab.HABITS || currentTab == IronRealmTab.PLAN)) {
                {
                    IronRealmFab(
                        onClick = {
                            haptics.buttonPress()
                            if (currentTab == IronRealmTab.PLAN) {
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
                IronRealmBottomNavBar(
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
            IronRealmBackdrop {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().executingTopSafePadding()) {
                        if (currentTab == IronRealmTab.HOME && !searchOpen) {
                            IronRealmTopBrandBar(
                                dateSubtitle = today.format(ironRealmDateFmt),
                                streakDays = bestStreak,
                                userInitials = userInitials,
                                avatarBitmap = avatarBitmap,
                                onToggleTheme = {
                                    onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                                },
                                onCalendarClick = { currentTab = IronRealmTab.PLAN },
                                onSearchClick = { searchOpen = true },
                                onProfileClick = { currentTab = IronRealmTab.PROFILE },
                                onProfilePhotoClick = { photoController.openActionMenu() },
                                onOpenSettings = onOpenSettings,
                                onOpenAppearanceStudio = onOpenAppearanceStudio,
                                onOpenFocus = onOpenFocus,
                                onOpenGoals = onOpenGoals,
                                onOpenRoutines = onOpenRoutines,
                                onOpenBackup = onOpenBackup,
                                rankingState = rankingState,
                                rewardsSnapshot = rewardsSnapshot,
                                onOpenRanksAndRewards = onOpenRanksAndRewards,
                                onOpenPremiumPlans = onOpenPremiumPlans
                            )
                        }

                        if (searchOpen) {
                            IronRealmSearchPanel(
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
                                IronRealmTab.HOME -> IronRealmHomeTab(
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
                                    onToggleHabitOnDate = handleHabitToggle,
                                    onToggleTask = handleTaskToggle,
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onLongPressHabit = { longPressedHabit = it },
                                    onAddHabit = {
                                        editingHabit = null
                                        showHabitEditor = true
                                    },
                                    onOpenFocus = onOpenFocus,
                                    onOpenHabits = { currentTab = IronRealmTab.HABITS },
                                    onOpenInsights = { currentTab = IronRealmTab.STATS },
                                    onOpenGoals = onOpenGoals,
                                    onLogHydration = logHydration,
                                    onToggleDiscipline = {
                                        onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
                                    },
                                    bottomClearance = bottomClearance
                                )

                                IronRealmTab.HABITS -> IronRealmHabitsTab(
                                    today = today,
                                    activeHabits = activeHabits,
                                    archivedHabits = archivedHabits,
                                    allLogs = allLogs,
                                    allTasks = allTasks,
                                    routines = routines,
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

                                IronRealmTab.PLAN -> IronRealmPlanTab(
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
                                        if (next) goldBurstId++
                                        onSavePlannerBlock(block.copy(isCompleted = next))
                                    },
                                    onDeleteBlock = { onDeletePlannerBlock(it.id) },
                                    onOpenHabitDetail = onOpenHabitDetail,
                                    onOpenRoutines = onOpenRoutines,
                                    onOpenJournal = onOpenJournal,
                                    onOpenCreateBlock = { showPlannerCreator = true },
                                    bottomClearance = bottomClearance
                                )

                                IronRealmTab.STATS -> IronRealmStatsTab(
                                    today = today,
                                    activeHabits = activeHabits,
                                    allLogs = allLogs,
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

                                IronRealmTab.PROFILE -> IronRealmProfileTab(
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
                                        currentTab = IronRealmTab.HOME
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

                    IronRealmGoldIlluminationOverlay(
                        triggerId = goldBurstId,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 86.dp)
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
        IronRealmPlannerBlockDialog(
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
            containerColor = palette.ironTop,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = {
                Text(
                    "Abandon Quest?",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Remove \"${target.name}\" and its logs from your Iron Realm?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHabit(target)
                        habitPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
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
            hostEdition = AppEdition.IRON_REALM,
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
private fun IronRealmFab(onClick: () -> Unit) {
    val palette = LocalIronRealmColors.current
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(listOf(palette.crimsonBanner, lerp(palette.crimsonBanner, Color.Black, 0.35f)))
            )
            .border(1.8.dp, palette.accentBright, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Add, contentDescription = "Add", tint = Color(0xFFF9EED7), modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun IronRealmHomeTab(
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
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onAddHabit: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenGoals: () -> Unit,
    onLogHydration: () -> Unit,
    onToggleDiscipline: () -> Unit,
    bottomClearance: Dp
) {
    val palette = LocalIronRealmColors.current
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

    val weekSummary = remember(activeHabits, allLogs, today) {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, weekStart, today, today)
    }
    val weeklyPercent = weekSummary.ratePercent ?: 0
    val thisWeekDone = weekSummary.completedCount
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ir_top_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.IRON_REALM,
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

        item(key = "ir_hero_castle") {
            IronRealmCastleHeroBanner()
        }

        item(key = "ir_crest_trio") {
            IronRealmCrestStatTrio(
                thisWeekDone = thisWeekDone,
                streakDays = bestStreak,
                weeklyPercent = weeklyPercent
            )
        }

        item(key = "ir_quests_divider") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = palette.engravedBorder.copy(alpha = 0.55f))
                Text(
                    text = "TODAY'S QUESTS",
                    fontFamily = ExecutingFonts.SourceSerif4Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.6.sp,
                    color = palette.accentBright
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = palette.engravedBorder.copy(alpha = 0.55f))
            }
        }

        if (scheduledHabits.isEmpty() && todayTasks.isEmpty()) {
            item(key = "ir_empty_quests") {
                IronRealmIronPanel(padding = PaddingValues(18.dp)) {
                    Text(
                        text = "No quests sworn for today",
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Forge your first daily habit to begin your Iron Realm streak.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary
                    )
                }
            }
        } else {
            items(scheduledHabits, key = { "ir_h_${it.id}" }) { habit ->
                val dayState = HabitScheduleEngine.resolveDayState(habit, today, todayLogsByHabit[habit.id], today)
                val completed = dayState == HabitDayState.COMPLETED
                val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                IronRealmQuestRow(
                    habit = habit,
                    completed = completed,
                    streak = streak,
                    onToggle = { onToggleHabitOnDate(habit, today) },
                    onClick = { onOpenHabitDetail(habit.id) },
                    onLongClick = { onLongPressHabit(habit) }
                )
            }

            items(todayTasks, key = { "ir_t_${it.id}" }) { task ->
                IronRealmTaskRow(task = task, onToggle = { onToggleTask(task) })
            }
        }

        item(key = "ir_add_habit_btn") {
            IronRealmIronPanel(
                cornerRadius = 12.dp,
                accentHighlight = true,
                onClick = onAddHabit,
                padding = PaddingValues(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ADD HABIT",
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.4.sp,
                        color = palette.accentBright
                    )
                }
            }
        }

        item(key = "ir_home_bottom_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.IRON_REALM,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IronRealmQuestRow(
    habit: HabitEntity,
    completed: Boolean,
    streak: Int,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalIronRealmColors.current
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.ironTop, palette.ironBottom)))
            .border(1.2.dp, if (completed) palette.accent else palette.engravedBorder, shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IronRealmHeraldicIconBadge(
            iconKey = habit.iconKey,
            habitName = habit.name,
            fallbackIcon = ironRealmHabitIcon(habit),
            completed = completed
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.name,
                fontFamily = ExecutingFonts.SourceSerif4Family,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (completed) palette.inkMuted else palette.inkPrimary,
                textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None,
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
            Text(
                text = "${streak}d",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentBright
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (completed) palette.accentSoft else palette.stoneRecessed)
                .border(1.4.dp, if (completed) palette.accentBright else palette.engravedBorder, RoundedCornerShape(6.dp))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = palette.accentBright, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun IronRealmTaskRow(
    task: TaskEntity,
    onToggle: () -> Unit
) {
    val palette = LocalIronRealmColors.current
    IronRealmIronPanel(
        cornerRadius = 12.dp,
        accentHighlight = task.isCompleted,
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
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (task.isCompleted) palette.accentSoft else palette.stoneRecessed)
                    .border(1.4.dp, if (task.isCompleted) palette.accentBright else palette.engravedBorder, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (task.isCompleted) {
                    Icon(Icons.Outlined.Check, contentDescription = "Done", tint = palette.accentBright, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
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
private fun IronRealmHabitsTab(
    today: LocalDate,
    activeHabits: List<HabitEntity>,
    archivedHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    routines: List<RoutineWithHabits>,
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
    val palette = LocalIronRealmColors.current
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    var filter by rememberSaveable { mutableStateOf(IronRealmHabitsFilter.ALL) }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }

    val todayIso = remember(today) { today.toString() }
    val todayLogs = remember(allLogs, todayIso) {
        allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) { allTasks.groupBy { it.dateIso } }

    val allCombined = remember(activeHabits, archivedHabits) { activeHabits + archivedHabits }
    val filteredHabits = remember(filter, activeHabits, archivedHabits, allCombined, todayLogs, today) {
        when (filter) {
            IronRealmHabitsFilter.ALL -> allCombined
            IronRealmHabitsFilter.ACTIVE -> activeHabits
            IronRealmHabitsFilter.COMPLETED -> activeHabits.filter { h ->
                HabitScheduleEngine.resolveDayState(h, today, todayLogs[h.id], today) == HabitDayState.COMPLETED
            }
            IronRealmHabitsFilter.ARCHIVE -> archivedHabits
        }
    }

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
            cardBg = palette.ironTop,
            cardBorder = palette.engravedBorder,
            chipBg = palette.stoneRecessed,
            railColor = palette.engravedBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "HABITS",
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        letterSpacing = 1.6.sp,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = "BUILD BETTER RITUALS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = palette.inkMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { haptics.buttonPress(); onOpenSearch() }) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = palette.inkPrimary)
                    }
                    IconButton(onClick = { haptics.buttonPress(); onOpenAppearanceStudio() }) {
                        Icon(Icons.Outlined.Palette, contentDescription = "Appearance", tint = palette.accentBright)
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
                    IronRealmPill("All (${allCombined.size})", filter == IronRealmHabitsFilter.ALL, { haptics.segmentChange(); filter = IronRealmHabitsFilter.ALL })
                    IronRealmPill("Active (${activeHabits.size})", filter == IronRealmHabitsFilter.ACTIVE, { haptics.segmentChange(); filter = IronRealmHabitsFilter.ACTIVE })
                    IronRealmPill("Completed", filter == IronRealmHabitsFilter.COMPLETED, { haptics.segmentChange(); filter = IronRealmHabitsFilter.COMPLETED })
                    IronRealmPill("Archive (${archivedHabits.size})", filter == IronRealmHabitsFilter.ARCHIVE, { haptics.segmentChange(); filter = IronRealmHabitsFilter.ARCHIVE })
                }
            } else {
                UniversalCompactTimelineJumpBar(state = timelineState, style = timelineStyle)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "ir_habits_widgets") {
                UniversalWidgetBoardSection(
                    hostEdition = AppEdition.IRON_REALM,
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
                item(key = "ir_tl_spacer") { Spacer(modifier = Modifier.height(2.dp)) }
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
                    keyPrefix = "ir_tl"
                )
            } else {
                items(filteredHabits, key = { "ir_all_${it.id}" }) { habit ->
                    val completed = HabitScheduleEngine.resolveDayState(habit, today, todayLogs[habit.id], today) == HabitDayState.COMPLETED
                    val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                    if (habit.isArchived) {
                        IronRealmIronPanel(padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), onClick = { onOpenHabitDetail(habit.id) }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall, color = palette.inkSecondary, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnarchiveHabit(habit.id) }) {
                                    Icon(Icons.Outlined.Unarchive, null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore", color = palette.accentBright)
                                }
                            }
                        }
                    } else {
                        IronRealmQuestRow(
                            habit = habit,
                            completed = completed,
                            streak = streak,
                            onToggle = { onToggleHabitOnDate(habit, today) },
                            onClick = { onOpenHabitDetail(habit.id) },
                            onLongClick = { onLongPressHabit(habit) }
                        )
                    }
                }

                item(key = "ir_new_habit_cta") {
                    IronRealmIronPanel(
                        cornerRadius = 12.dp,
                        accentHighlight = true,
                        onClick = { haptics.buttonPress(); onAddHabit() },
                        padding = PaddingValues(vertical = 12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NEW HABIT",
                                fontFamily = ExecutingFonts.SourceSerif4Family,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.4.sp,
                                color = palette.accentBright
                            )
                        }
                    }
                }

                if (routines.isNotEmpty()) {
                    item(key = "ir_routines_divider") {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = palette.engravedBorder.copy(alpha = 0.55f))
                            Text("ROUTINES", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 1.4.sp, color = palette.inkSecondary)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = palette.engravedBorder.copy(alpha = 0.55f))
                        }
                    }
                    item(key = "ir_routines_row") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            routines.take(2).forEach { r ->
                                IronRealmIronPanel(
                                    modifier = Modifier.weight(1f),
                                    padding = PaddingValues(11.dp),
                                    onClick = onOpenRoutines
                                ) {
                                    Text(r.routine.name, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${r.habits.size} habits", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                }
                            }
                        }
                    }
                }

                item(key = "ir_tools_row") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IronRealmPill("Focus Vigil", false, onOpenFocus, Modifier.weight(1f))
                        IronRealmPill("Routines", false, onOpenRoutines, Modifier.weight(1f))
                        IronRealmPill("Chronicle", false, onOpenJournal, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun IronRealmPlanTab(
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
    val palette = LocalIronRealmColors.current
    val haptics = LocalExecutingHaptics.current
    var subTab by rememberSaveable { mutableStateOf(IronRealmPlanSubTab.CALENDAR) }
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
        UniversalCalendarStyle(
            containerBg = palette.ironTop,
            containerBorder = palette.engravedBorder,
            containerCornerRadius = 16.dp,
            titleColor = palette.inkPrimary,
            weekdayColor = palette.inkMuted,
            navButtonBg = palette.stoneRecessed,
            navButtonIcon = palette.accentBright,
            accent = palette.accent,
            onAccent = palette.onAccent,
            selectedBg = palette.crimsonBanner,
            selectedBorder = palette.accentBright,
            selectedText = Color(0xFFF9EED7),
            todayBorder = palette.accentBright,
            todayText = palette.accentBright,
            defaultCellBg = palette.stoneRecessed,
            defaultCellBorder = palette.engravedBorder.copy(alpha = 0.40f),
            defaultCellText = palette.inkPrimary,
            futureMutedText = palette.inkMuted,
            allDoneBg = palette.emeraldSoft,
            allDoneText = palette.emerald,
            partialBg = palette.accentSoft,
            missedBg = palette.crimsonSoft,
            plannedBg = palette.parchmentBg,
            primaryDotColor = palette.accentBright,
            secondaryDotColor = palette.emerald,
            tertiaryDotColor = palette.emberGlow,
            cellCornerRadius = 8.dp,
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
        item(key = "ir_plan_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("PLANNER", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = 1.6.sp, color = palette.inkPrimary)
                        Text("PLAN · EXECUTE · STAY CONSISTENT", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp), color = palette.inkMuted)
                    }
                    if (selectedDate != today && subTab == IronRealmPlanSubTab.CALENDAR) {
                        IronRealmPill("Today", true, { haptics.calendarSelect(); calController.selectDate(today); onSelectDate(today) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IronRealmPlanSubTab.entries.forEach { tab ->
                        IronRealmPill(tab.label, subTab == tab, { haptics.segmentChange(); subTab = tab }, Modifier.weight(1f))
                    }
                }
            }
        }

        item(key = "ir_plan_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.IRON_REALM,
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

        if (subTab == IronRealmPlanSubTab.CALENDAR) {
            item(key = "ir_calendar_card") {
                UniversalExpandableCalendar(
                    controller = calController,
                    style = calStyle,
                    today = today,
                    dayVisualFor = { d ->
                        val dIso = d.toString()
                        val dLogs = logsByDate[dIso].orEmpty().associateBy { it.habitId }
                        val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
                        val done = sched.count { h -> HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED }
                        val status = when {
                            sched.isEmpty() -> CalendarCompletionStatus.NONE
                            d.isAfter(today) -> CalendarCompletionStatus.PLANNED
                            done == sched.size -> CalendarCompletionStatus.ALL_DONE
                            done > 0 -> CalendarCompletionStatus.PARTIAL
                            else -> CalendarCompletionStatus.MISSED
                        }
                        CalendarDayCellVisual(status = status, hasPrimaryDot = sched.isNotEmpty())
                    }
                )
            }

            item(key = "ir_selected_day_banner") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = selectedDate.format(ironRealmDateFmt).uppercase(),
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.accentBright
                    )
                    TextButton(onClick = onOpenCreateBlock) {
                        Icon(Icons.Outlined.Add, null, tint = palette.accentBright, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Time Block", color = palette.accentBright, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(dayBlocks, key = { "ir_blk_${it.id}" }) { block ->
                IronRealmIronPanel(padding = PaddingValues(12.dp), onClick = { onToggleBlockCompleted(block) }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Schedule, null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(block.title, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.inkPrimary, textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None)
                            Text("${formatTime12Hour(block.startMinutes)} – ${formatTime12Hour(block.endMinutes)}", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                        }
                        TextButton(onClick = { onDeleteBlock(block) }) {
                            Text("Remove", color = palette.danger, fontSize = 11.sp)
                        }
                    }
                }
            }

            items(dayHabits, key = { "ir_ph_${it.id}" }) { habit ->
                val completed = HabitScheduleEngine.resolveDayState(habit, selectedDate, dayLogs[habit.id], today) == HabitDayState.COMPLETED
                val streak = StreakCalculator.calculate(habit, logsByHabit[habit.id].orEmpty(), today).currentStreak
                IronRealmQuestRow(habit, completed, streak, { onToggleHabitOnDate(habit, selectedDate) }, { onOpenHabitDetail(habit.id) }, { onOpenHabitDetail(habit.id) })
            }

            items(dayTasks, key = { "ir_pt_${it.id}" }) { task ->
                IronRealmTaskRow(task, { onToggleTask(task) })
            }

            if (dayHabits.isEmpty() && dayTasks.isEmpty() && dayBlocks.isEmpty()) {
                item(key = "ir_plan_empty") {
                    IronRealmIronPanel(padding = PaddingValues(16.dp)) {
                        Text("No quests or time blocks scheduled for this date.", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    }
                }
            }
        } else {
            item(key = "ir_rt_open") {
                IronRealmIronPanel(onClick = onOpenRoutines) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.Repeat, null, tint = palette.accentBright)
                            Column {
                                Text("Manage Routines", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                                Text("${routines.size} configured rituals", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                            }
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.inkSecondary)
                    }
                }
            }
            items(routines, key = { "ir_rt_${it.routine.id}" }) { rwh ->
                IronRealmIronPanel(onClick = onOpenRoutines) {
                    Text(rwh.routine.name, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                    Text("${rwh.habits.size} habits in order", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                }
            }
            item(key = "ir_journal_btn") {
                IronRealmPill("Open Daily Chronicle", false, onOpenJournal, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun IronRealmStatsTab(
    today: LocalDate,
    activeHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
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
    val palette = LocalIronRealmColors.current
    val reduceMotion = ExecutingTheme.reduceMotion
    val haptics = LocalExecutingHaptics.current
    var period by rememberSaveable { mutableStateOf(IronRealmStatsPeriod.WEEKLY) }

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

    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val logsByDate = remember(allLogs) { allLogs.groupBy { it.dateIso } }
    val weekRates = remember(activeHabits, logsByDate, weekDays, today) {
        weekDays.map { d ->
            val dLogs = logsByDate[d.toString()].orEmpty().associateBy { it.habitId }
            val sched = activeHabits.filter { HabitScheduleEngine.isScheduledOn(it, d) }
            if (sched.isEmpty()) 0f
            else sched.count { h -> HabitScheduleEngine.resolveDayState(h, d, dLogs[h.id], today) == HabitDayState.COMPLETED }.toFloat() / sched.size.toFloat()
        }
    }
    val thisWeekCount = remember(activeHabits, allLogs, weekStart, today) {
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, weekStart, today, today).completedCount
    }

    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ir_stats_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STATS & INSIGHTS", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = 1.4.sp, color = palette.inkPrimary)
                Text("TRACK PROGRESS. BUILD MOMENTUM.", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp), color = palette.inkMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IronRealmStatsPeriod.entries.forEach { p ->
                        IronRealmPill(p.label, period == p, { haptics.segmentChange(); period = p }, Modifier.weight(1f))
                    }
                }
            }
        }

        // Weekly / Period Progress Hero Panel with Engraved Bar
        item(key = "ir_stats_hero") {
            IronRealmIronPanel(cornerRadius = 16.dp, accentHighlight = true, padding = PaddingValues(16.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${period.label.uppercase()} PROGRESS", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp), color = palette.inkMuted)
                    Text(
                        text = "$consistencyPct%",
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = palette.accentBright
                    )
                    Text("${summary.completedCount} of ${summary.scheduledCount} quests completed", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    IronRealmEngravedProgressBar(progress = consistencyPct / 100f)
                }
            }
        }

        // Consistency Ring + Streak & This Week split
        item(key = "ir_stats_split") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IronRealmIronPanel(modifier = Modifier.weight(1.1f), padding = PaddingValues(12.dp)) {
                    Text("CONSISTENCY", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp), color = palette.inkMuted)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExecutingProgressRing(
                            progress = consistencyPct / 100f,
                            centerLabel = "",
                            size = 54.dp,
                            strokeWidth = 6.dp,
                            progressColor = palette.accent
                        )
                        Column {
                            Text("$consistencyPct%", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = palette.inkPrimary)
                            val sign = if (deltaPct >= 0) "+" else ""
                            Text("$sign$deltaPct% vs prior", style = MaterialTheme.typography.labelSmall, color = if (deltaPct >= 0) palette.emerald else palette.danger)
                        }
                    }
                }
                Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IronRealmIronPanel(padding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.LocalFireDepartment, null, tint = palette.emberGlow, modifier = Modifier.size(18.dp))
                            Column {
                                Text("$bestStreak", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = palette.inkPrimary)
                                Text("Day Streak", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                        }
                    }
                    IronRealmIronPanel(padding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.EmojiEvents, null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
                            Column {
                                Text("$thisWeekCount", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = palette.inkPrimary)
                                Text("This Week", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                        }
                    }
                }
            }
        }

        // Antique Gold Weekly Activity Chart
        item(key = "ir_weekly_chart") {
            IronRealmIronPanel(padding = PaddingValues(16.dp)) {
                Text("WEEKLY ACTIVITY", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = palette.inkMuted)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(126.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weekDays.forEachIndexed { idx, d ->
                        val frac = weekRates.getOrElse(idx) { 0f }
                        val animFrac by animateFloatAsState(
                            targetValue = frac.coerceIn(0.06f, 1f),
                            animationSpec = tween(if (reduceMotion) 0 else 420),
                            label = "irBar_$idx"
                        )
                        val isToday = d == today
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(modifier = Modifier.fillMaxWidth(0.72f).weight(1f), contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(animFrac)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(
                                            if (frac > 0f) Brush.verticalGradient(listOf(palette.accentBright, palette.accentDeep))
                                            else Brush.verticalGradient(listOf(palette.stoneRecessed, palette.stoneRecessed))
                                        )
                                        .border(1.dp, if (isToday) palette.accentBright else palette.engravedBorder.copy(alpha = 0.55f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal),
                                color = if (isToday) palette.accentBright else palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Parchment Insight Card
        item(key = "ir_insight_parchment") {
            val msg = when {
                bestStreak >= 7 && deltaPct >= 0 -> "Stronghold held! ${bestStreak}-day streak with ${consistencyPct}% consistency."
                deltaPct > 0 -> "You're ${deltaPct}% more consistent than the prior ${period.label.lowercase()}."
                else -> "Forge daily consistency early to strengthen your Iron Realm."
            }
            IronRealmParchmentPanel(padding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IronRealmCrownEmblem(size = 24.dp, tint = if (palette.isDark) palette.accentBright else palette.accentDeep)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Great Consistency!", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.parchmentInk)
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = palette.parchmentInk.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item(key = "ir_stats_widgets") {
            UniversalWidgetBoardSection(
                hostEdition = AppEdition.IRON_REALM,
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
private fun IronRealmProfileTab(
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
    val palette = LocalIronRealmColors.current
    val haptics = LocalExecutingHaptics.current
    val totalCompleted = remember(allLogs) { allLogs.count { it.state == HabitDayState.COMPLETED } }
    val weeklyRate = remember(activeHabits, allLogs, today) {
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        ExecutionStatsCalculator.summarizeRange(activeHabits, allLogs, weekStart, today, today).ratePercent ?: 0
    }
    val displayName = settings.userName.trim().ifBlank { "Iron Walker" }
    val rank = rankingState.highestEarnedRank

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ir_profile_header") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("PROFILE & SETTINGS", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 1.2.sp, color = palette.inkPrimary)
                    Text("YOUR REALM. YOUR STYLE.", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp), color = palette.inkMuted)
                }
                IconButton(onClick = { haptics.buttonPress(); onOpenSettings() }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.accentBright)
                }
            }
        }

        item(key = "ir_profile_hero") {
            IronRealmIronPanel(cornerRadius = 16.dp, accentHighlight = true, padding = PaddingValues(16.dp), onClick = onChangePhoto) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IronRealmPortraitFrame(avatarBitmap = avatarBitmap, userInitials = userInitials, size = 76.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(displayName, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = palette.inkPrimary)
                        Surface(shape = RoundedCornerShape(6.dp), color = palette.crimsonSoft, border = BorderStroke(1.dp, palette.engravedBorder)) {
                            Text(
                                text = "Rank ${rank.romanNumeral} · ${rank.title}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text("${rankingState.currentQualifyingStreak}-day genuine streak", style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
            }
        }

        item(key = "ir_profile_stats") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IronRealmStatCard(Icons.Outlined.LocalFireDepartment, palette.emberGlow, "$bestStreak", "Day Streak", Modifier.weight(1f))
                IronRealmStatCard(Icons.Outlined.CheckCircle, palette.emerald, "$totalCompleted", "Completed", Modifier.weight(1f))
                IronRealmStatCard(Icons.Outlined.TrendingUp, palette.accentBright, "$weeklyRate%", "Weekly", Modifier.weight(1f))
            }
        }

        item(key = "ir_profile_menu") {
            IronRealmIronPanel(cornerRadius = 16.dp, padding = PaddingValues(vertical = 4.dp)) {
                IronRealmMenuRow(Icons.Outlined.Settings, "Settings", null, onOpenSettings)
                HorizontalDivider(color = palette.engravedBorder.copy(alpha = 0.40f))
                IronRealmMenuRow(Icons.Outlined.Palette, "Appearance", "Iron Realm", onOpenAppearanceStudio)
                HorizontalDivider(color = palette.engravedBorder.copy(alpha = 0.40f))
                IronRealmMenuRow(Icons.Outlined.Widgets, "Widgets", null, onToggleWidgetsCustomize)
                HorizontalDivider(color = palette.engravedBorder.copy(alpha = 0.40f))
                IronRealmMenuRow(Icons.Outlined.EmojiEvents, "Ranks & Rewards", rank.title, onOpenRanksAndRewards)
                HorizontalDivider(color = palette.engravedBorder.copy(alpha = 0.40f))
                IronRealmMenuRow(Icons.Outlined.Flag, "Goals & Milestones", null, onOpenGoals)
                HorizontalDivider(color = palette.engravedBorder.copy(alpha = 0.40f))
                IronRealmMenuRow(Icons.Outlined.Backup, "Data & Backup", null, onOpenBackup)
            }
        }

        item(key = "ir_premium_card") {
            IronRealmParchmentPanel(onClick = onOpenPremiumPlans, padding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("EXECUTING PREMIUM", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.parchmentInk)
                        Text("Explore Special Editions & cloud sync", style = MaterialTheme.typography.labelSmall, color = palette.parchmentInk.copy(alpha = 0.80f))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.parchmentInk)
                }
            }
        }
    }
}

@Composable
private fun IronRealmStatCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalIronRealmColors.current
    IronRealmIronPanel(modifier = modifier, padding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Text(value, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = palette.inkPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
        }
    }
}

@Composable
private fun IronRealmMenuRow(
    icon: ImageVector,
    title: String,
    badge: String?,
    onClick: () -> Unit
) {
    val palette = LocalIronRealmColors.current
    val haptics = LocalExecutingHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { haptics.buttonPress(); onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = palette.accentBright, modifier = Modifier.size(19.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = palette.inkPrimary, modifier = Modifier.weight(1f))
        if (!badge.isNullOrBlank()) {
            Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentBright)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.inkMuted)
    }
}

@Composable
private fun IronRealmSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeHabits: List<HabitEntity>,
    onClose: () -> Unit,
    onSelectHabit: (HabitEntity) -> Unit
) {
    val palette = LocalIronRealmColors.current
    val matches = remember(query, activeHabits) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) activeHabits else activeHabits.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search realm quests...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.inkPrimary)
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(matches, key = { "irs_${it.id}" }) { habit ->
                IronRealmIronPanel(padding = PaddingValues(12.dp), onClick = { onSelectHabit(habit) }) {
                    Text(habit.name, fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                    if (habit.category.isNotBlank()) {
                        Text(habit.category, style = MaterialTheme.typography.labelSmall, color = palette.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun IronRealmPlannerBlockDialog(
    date: LocalDate,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val palette = LocalIronRealmColors.current
    var title by remember { mutableStateOf("") }
    var startMin by remember { mutableIntStateOf(9 * 60) }
    var endMin by remember { mutableIntStateOf(10 * 60) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.ironTop,
        titleContentColor = palette.inkPrimary,
        title = {
            Text("Schedule Time Block", fontFamily = ExecutingFonts.SourceSerif4Family, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Quest / Block Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IronRealmPill("Start: ${formatTime12Hour(startMin)}", false, { pickingStart = true }, Modifier.weight(1f))
                    IronRealmPill("End: ${formatTime12Hour(endMin)}", false, { pickingEnd = true }, Modifier.weight(1f))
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
                Text("Forge Block", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.inkSecondary) }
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

private fun ironRealmHabitIcon(habit: HabitEntity): ImageVector {
    val k = "${habit.iconKey.lowercase()} ${habit.name.lowercase()} ${habit.category.lowercase()}"
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "fit" in k || "gym" in k || "run" in k || "walk" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "medit" in k || "mind" in k || "breath" in k -> Icons.Outlined.SelfImprovement
        "sleep" in k || "night" in k -> Icons.Outlined.Nightlight
        "work" in k || "code" in k || "deep" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Shield
    }
}

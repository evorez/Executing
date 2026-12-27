package `in`.evorez.executing.ui.screens.aura

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import `in`.evorez.executing.domain.time.DateLabels
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.preferences.withUnifiedDarkMode
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.SmartNextActionEngine
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.CalendarCompletionStatus
import `in`.evorez.executing.ui.components.CalendarDayCellVisual
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.components.HabitSmartQuickActionPill
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.SmartNextActionCard
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.TaskLongPressOptionsDialog
import `in`.evorez.executing.ui.components.UniversalCompactTimelineJumpBar
import `in`.evorez.executing.ui.components.UniversalExpandableCalendar
import `in`.evorez.executing.ui.components.UniversalJournalPillChip
import `in`.evorez.executing.ui.components.UniversalTimelineModeToggle
import `in`.evorez.executing.ui.components.UniversalTimelineStyle
import `in`.evorez.executing.ui.components.defaultBasicCalendarStyle
import `in`.evorez.executing.ui.components.executePlannerBlockSave
import `in`.evorez.executing.ui.components.executingTopSafePadding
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
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.resolveAccentOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.Year
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

private enum class AuraInsightsRange(val label: String, val days: Long) {
    D7("7D", 7L),
    D14("14D", 14L),
    D30("30D", 30L),
    W12("12W", 84L),
    W52("52W", 364L)
}

private enum class AuraPlannerMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

@Composable
fun AuraEditionRoot(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    focusSessions: List<FocusSessionEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    onLogTrackerValue: (Long, String, Double) -> Unit = { _, _, _ -> },
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onOpenNumericLog: (HabitEntity, LocalDate) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (HabitEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSavePlannerBlock: (PlannerBlockEntity) -> Unit,
    onDeletePlannerBlock: (Long) -> Unit,
    onEnsureRemindersEnabled: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenAppearanceStudio: () -> Unit,
    onOpenTemplates: () -> Unit = {},
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    rankingState: DisciplineRankingState = DisciplineRankingState(),
    rewardsSnapshot: RewardsEngineSnapshot = RewardsEngineSnapshot(),
    onOpenRanksAndRewards: () -> Unit = {},
    onOpenPremiumPlans: () -> Unit = {},
    focusCallbacks: FocusControllerCallbacks? = null
) {
    val resolved = ExecutingTheme.resolved
    val haptics = LocalExecutingHaptics.current
    val palette = remember(resolved.isDark, resolved.editionAccentId, resolved.accentIntensity) {
        val accentOverride = ThemeAccentCatalog.resolveAccentOverrideOrNull(
            edition = AppEdition.AURA,
            isDark = resolved.isDark,
            selectedId = resolved.editionAccentId,
            accentIntensity = resolved.accentIntensity
        )
        buildAuraPalette(resolved.isDark, accentOverride = accentOverride)
    }

    var currentTab by rememberSaveable { mutableStateOf(AuraTab.TODAY) }
    var showFocusTab by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = remember(selectedDateIso) { LocalDate.parse(selectedDateIso) }

    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var editorDefaultTopThree by remember { mutableStateOf(false) }
    var longPressedHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var habitPendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    var showPlannerCreator by remember { mutableStateOf(false) }
    var showScoreInfoDialog by remember { mutableStateOf(false) }
    var widgetEditMode by rememberSaveable { mutableStateOf(false) }
    var showWidgetGallery by rememberSaveable { mutableStateOf(false) }
    var galleryTargetPlacement by rememberSaveable { mutableStateOf(UniversalWidgetPlacement.HOME_BOTTOM) }
    var replacingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(settings.profilePhotoPath) {
        avatarBitmap = if (settings.profilePhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                AvatarImageHelper.decodeSampledAvatarBitmap(settings.profilePhotoPath)
            }
        } else null
    }
    val auraPhotoController = rememberUniversalProfilePhotoController(
        currentPhotoPath = settings.profilePhotoPath,
        avatarBitmap = avatarBitmap,
        onPhotoUpdated = { savedPath ->
            onUpdateSettings { it.copy(profilePhotoPath = savedPath) }
        }
    )

    val widgetLayout = remember(settings.universalWidgetLayoutsJson) {
        UniversalWidgetLayoutStore.decodeForEdition(settings, AppEdition.AURA)
    }
    val rawBoardData = remember(settings, activeHabits, allHabits, allLogs, allTasks, allBlocks, focusSessions, trackers, trackerLogs, journalEntries, goals, rankingState) {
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
    val sharedBoardMetrics = `in`.evorez.executing.ui.components.widgets.rememberComputedMetrics(rawBoardData)
    val boardData = remember(rawBoardData, sharedBoardMetrics) {
        rawBoardData.copy(precomputedMetrics = sharedBoardMetrics)
    }

    val logHydration: () -> Unit = {
        val todayIso = LocalDate.now().toString()
        val water = trackers.firstOrNull {
            it.name.contains("water", ignoreCase = true) || it.name.contains("hydrat", ignoreCase = true)
        } ?: trackers.firstOrNull()
        if (water != null) {
            val cur = trackerLogs.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
            val delta = LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, settings.waterCupSizeMl)
            onLogTrackerValue(water.id, todayIso, cur + delta)
            haptics.habitCheck(true)
        }
    }

    val activeWidgetSession = LocalUniversalWidgetSession.current
    BackHandler(enabled = activeWidgetSession?.isEditing != true && (searchOpen || widgetEditMode || currentTab != AuraTab.TODAY)) {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            widgetEditMode -> widgetEditMode = false
            else -> currentTab = AuraTab.TODAY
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
        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
            galleryTargetPlacement = slot
            replacingWidgetId = null
            showWidgetGallery = true
        }
    }
    val openReplaceForWidget: (String, UniversalWidgetPlacement) -> Unit = { id, slot ->
        if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
            galleryTargetPlacement = slot
            replacingWidgetId = id
            showWidgetGallery = true
        }
    }
    val updateWidgetLayout: (List<UniversalWidgetInstance>) -> Unit = { next ->
        onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
    }
    val widgetCtx = AuraWidgetHostContext(
        layout = widgetLayout,
        data = boardData,
        editMode = widgetEditMode,
        onEnterEditMode = {
            if (`in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.canEnterEditMode(settings)) {
                widgetEditMode = true
            }
        },
        onExitEditMode = { widgetEditMode = false },
        onOpenGalleryForPlacement = openGalleryForSlot,
        onReplaceWidget = openReplaceForWidget,
        onUpdateLayout = updateWidgetLayout,
        onToggleHabitToday = { h ->
            val today = LocalDate.now()
            haptics.habitCheck(true)
            onToggleHabitOnDate(h, today)
        },
        onToggleTask = { t ->
            haptics.habitCheck(!t.isCompleted)
            onToggleTask(t)
        },
        onOpenHabitDetail = onOpenHabitDetail,
        onOpenFocus = onOpenFocus,
        onOpenHabits = { currentTab = AuraTab.HABITS },
        onOpenInsights = { currentTab = AuraTab.INSIGHTS },
        onOpenGoals = onOpenGoals,
        onLogHydration = logHydration,
        onToggleDiscipline = {
            haptics.buttonPress()
            onUpdateSettings { it.copy(disciplineModeEnabled = !it.disciplineModeEnabled) }
        }
    )

    CompositionLocalProvider(LocalAuraColors provides palette) {
        EditionFloatingPillShell(
            showNavBar = !searchOpen,
            litePillBackgroundColor = palette.cardBg,
            litePillBorderColor = palette.cardBorder,
            glassTintColor = Color.Transparent,
            resetKey = currentTab to showFocusTab,
            floatingActionContent = if (!searchOpen && !showFocusTab && (currentTab == AuraTab.HABITS || currentTab == AuraTab.PLANNER)) {
                {
                    AuraGradientFab(
                        onClick = {
                            haptics.buttonPress()
                            if (currentTab == AuraTab.HABITS) {
                                editingHabit = null
                                editorDefaultTopThree = false
                                showHabitEditor = true
                            } else {
                                showPlannerCreator = true
                            }
                        }
                    )
                }
            } else null,
            navBarContent = { onInteractionChanged ->
                AuraBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        haptics.segmentSwitch()
                        showFocusTab = false
                        currentTab = tab
                    },
                    useExternalGlassSurface = true,
                    onInteractionChanged = onInteractionChanged,
                    showFocusTab = settings.focusShowInNavbar,
                    isFocusSelected = showFocusTab,
                    onSelectFocus = {
                        haptics.segmentSwitch()
                        showFocusTab = true
                    }
                )
            }
        ) { bottomClearance ->
            AuraWaveBackdrop {
                if (showFocusTab && !searchOpen) {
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
                Column(modifier = Modifier.fillMaxSize().executingTopSafePadding()) {
                    AuraTopBrandBar(
                        showAvatar = currentTab == AuraTab.TODAY,
                        userInitials = userInitials,
                        avatarBitmap = avatarBitmap,
                        onToggleTheme = {
                            onUpdateSettings { it.withUnifiedDarkMode(!palette.isDark) }
                        },
                        onSearchClick = {
                            haptics.buttonPress()
                            searchOpen = !searchOpen
                        },
                        onAvatarOrProfileClick = onOpenSettings,
                        onProfilePhotoClick = { auraPhotoController.openActionMenu() },
                        onOpenSettings = onOpenSettings,
                        onOpenAppearanceStudio = onOpenAppearanceStudio,
                        onOpenTemplates = onOpenTemplates,
                        onOpenFocus = onOpenFocus,
                        onOpenGoals = onOpenGoals,
                        onOpenRoutines = onOpenRoutines,
                        onOpenBackup = onOpenBackup,
                        showRankBadge = currentTab == AuraTab.TODAY && !searchOpen,
                        rankingState = rankingState,
                        rewardsSnapshot = rewardsSnapshot,
                        onOpenRanksAndRewards = onOpenRanksAndRewards,
                        onOpenPremiumPlans = onOpenPremiumPlans
                    )

                    if (searchOpen) {
                        val searchTodayIso = remember { LocalDate.now().toString() }
                        val searchTodayLogs = remember(allLogs, searchTodayIso) {
                            allLogs.filter { it.dateIso == searchTodayIso }.associateBy { it.habitId }
                        }
                        AuraSearchPanel(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            activeHabits = activeHabits,
                            todayLogsMap = searchTodayLogs,
                            todayIso = searchTodayIso,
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
                            AuraTab.TODAY -> AuraHomeTab(
                                settings = settings,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onQuickAdd = {
                                    editingHabit = null
                                    editorDefaultTopThree = false
                                    showHabitEditor = true
                                }
                            )

                            AuraTab.HABITS -> AuraHabitsTab(
                                selectedDate = selectedDate,
                                onSelectDate = { selectedDateIso = it.toString() },
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                trackers = trackers,
                                trackerLogs = trackerLogs,
                                journalEntries = journalEntries,
                                appLockEnabled = settings.appLockEnabled,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onToggleHabitOnDate = { h, d ->
                                    haptics.habitCheck(true)
                                    onToggleHabitOnDate(h, d)
                                },
                                onToggleTask = onToggleTask,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = { longPressedHabit = it },
                                onQuickAddForDate = { d ->
                                    selectedDateIso = d.toString()
                                    editingHabit = null
                                    editorDefaultTopThree = false
                                    showHabitEditor = true
                                },
                                onOpenJournal = onOpenJournal
                            )

                            AuraTab.PLANNER -> AuraPlannerTab(
                                selectedDate = selectedDate,
                                onSelectDate = { selectedDateIso = it.toString() },
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                allBlocks = allBlocks,
                                trackers = trackers,
                                trackerLogs = trackerLogs,
                                journalEntries = journalEntries,
                                appLockEnabled = settings.appLockEnabled,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onToggleHabitOnDate = { h, d ->
                                    haptics.habitCheck(true)
                                    onToggleHabitOnDate(h, d)
                                },
                                onToggleTask = onToggleTask,
                                onToggleBlockCompleted = { block ->
                                    haptics.habitCheck(!block.isCompleted)
                                    onSavePlannerBlock(block.copy(isCompleted = !block.isCompleted))
                                },
                                onDeleteBlock = { onDeletePlannerBlock(it.id) },
                                onOpenFocus = onOpenFocus,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onOpenCreateBlock = { showPlannerCreator = true },
                                onOpenJournal = onOpenJournal
                            )

                            AuraTab.INSIGHTS -> AuraInsightsTab(
                                settings = settings,
                                activeHabits = activeHabits,
                                allHabits = allHabits,
                                allLogs = allLogs,
                                allTasks = allTasks,
                                journalEntries = journalEntries,
                                trackerLogs = trackerLogs,
                                focusSessions = focusSessions,
                                widgetCtx = widgetCtx,
                                bottomClearance = bottomClearance,
                                onShowScoreInfo = { showScoreInfoDialog = true },
                                onOpenHabitDetail = onOpenHabitDetail
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showHabitEditor) {
        TaskEditorSheet(
            initial = editingHabit,
            goals = goals,
            defaultDateIso = selectedDateIso,
            defaultScheduleType = ScheduleType.ONCE,
            defaultTopThree = editorDefaultTopThree,
            trackers = trackers,
            habitLogs = allLogs,
            trackerLogs = trackerLogs,
            waterCupSizeMl = settings.waterCupSizeMl,
            onDismiss = {
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            },
            onEnsureRemindersEnabled = onEnsureRemindersEnabled,
            onSave = { saved ->
                onSaveHabit(saved)
                showHabitEditor = false
                editingHabit = null
                editorDefaultTopThree = false
            }
        )
    }

    if (showPlannerCreator) {
        AuraPlannerBlockSheet(
            date = selectedDate,
            onDismiss = { showPlannerCreator = false },
            onSave = { block ->
                onSavePlannerBlock(block)
            }
        )
    }

    longPressedHabit?.let { habit ->
        TaskLongPressOptionsDialog(
            habit = habit,
            onDismiss = { longPressedHabit = null },
            onEdit = {
                longPressedHabit = null
                editingHabit = habit
                editorDefaultTopThree = habit.isTopThree
                showHabitEditor = true
            },
            onDetails = {
                longPressedHabit = null
                onOpenHabitDetail(habit.id)
            },
            onDelete = {
                longPressedHabit = null
                habitPendingDelete = habit
            }
        )
    }

    habitPendingDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            containerColor = palette.cardBg,
            title = { Text("Delete \"${habit.name}\"?", color = palette.inkPrimary) },
            text = {
                Text(
                    "This removes the habit and its logged history.",
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteHabit(habit)
                    habitPendingDelete = null
                }) {
                    Text("Delete", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }

    if (showScoreInfoDialog) {
        AlertDialog(
            onDismissRequest = { showScoreInfoDialog = false },
            containerColor = palette.cardBg,
            title = { Text("Execution Score", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your Execution Score (0–100) combines habit completion rate, priority task follow-through, and momentum consistency over your active window.",
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showScoreInfoDialog = false }) {
                    Text("Got it", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showWidgetGallery && `in`.evorez.executing.ui.components.widgets.WidgetCustomizationPolicy.isCustomizationEnabled(settings)) {
        UniversalWidgetGallerySheet(
            hostEdition = AppEdition.AURA,
            currentLayout = widgetLayout,
            data = boardData,
            initialPlacement = galleryTargetPlacement,
            replacingWidgetId = replacingWidgetId,
            onAddWidgetToPlacement = { kind, useOriginStyle, slot ->
                val next = UniversalWidgetLayoutStore.addWidget(widgetLayout, kind, useOriginStyle, slot)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
                showWidgetGallery = false
            },
            onReplaceWidget = { targetId, newKind, useOriginStyle ->
                val next = UniversalWidgetLayoutStore.replaceWidget(widgetLayout, targetId, newKind, useOriginStyle)
                onUpdateSettings { UniversalWidgetLayoutStore.encodeForEdition(it, AppEdition.AURA, next) }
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

private data class AuraWidgetHostContext(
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
private fun AuraWidgetSlot(
    ctx: AuraWidgetHostContext,
    placement: UniversalWidgetPlacement,
    sectionTitle: String,
    lazyListState: androidx.compose.foundation.lazy.LazyListState? = null,
    showHeaderWhenEmpty: Boolean = (placement == UniversalWidgetPlacement.HOME_BOTTOM)
) {
    UniversalWidgetBoardSection(
        hostEdition = AppEdition.AURA,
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

@Composable
private fun AuraSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    activeHabits: List<HabitEntity>,
    todayLogsMap: Map<Long, HabitLogEntity>,
    todayIso: String,
    onClose: () -> Unit,
    onSelectHabit: (HabitEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val today = remember(todayIso) { runCatching { LocalDate.parse(todayIso) }.getOrDefault(LocalDate.now()) }
    val filtered = remember(query, activeHabits) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) activeHabits
        else activeHabits.filter {
            it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search habits & priorities...", color = palette.inkMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_close_search), tint = palette.inkSecondary)
            }
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            items(filtered, key = { it.id }) { habit ->
                val dayState = HabitScheduleEngine.resolveDayState(habit, today, todayLogsMap[habit.id], today)
                val isDone = dayState == HabitDayState.COMPLETED
                val isSkipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                    enabled = phase4Actions != null,
                    isCompleted = isDone,
                    isSkipped = isSkipped,
                    shape = RoundedCornerShape(22.dp),
                    liteMode = appSettings.liteMode,
                    reduceMotion = reduceMotion,
                    onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, todayIso) },
                    onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, todayIso) },
                    onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, todayIso) }
                ) {
                    AuraCard(onClick = { onSelectHabit(habit) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val customAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                                    colorKey = habit.colorKey,
                                    customColorHex = habit.customColorHex,
                                    isDark = palette.isDark
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(customAccent?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: palette.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (habit.emoji.isNotBlank()) {
                                        Text(text = habit.emoji, fontSize = 18.sp)
                                    } else {
                                        Icon(
                                            imageVector = auraIconForHabit(habit),
                                            contentDescription = null,
                                            tint = customAccent ?: palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = when {
                                            isSkipped -> "${habit.name} · Skipped"
                                            isDone -> "${habit.name} · Done"
                                            else -> habit.name
                                        },
                                        color = if (isDone || isSkipped) palette.inkSecondary else palette.inkPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                    Text(habit.category.ifBlank { "General" }, color = palette.inkSecondary, fontSize = 12.sp)
                                }
                            }
                            if (isSkipped && phase4Actions != null) {
                                TextButton(onClick = { phase4Actions.unskipHabit(habit, todayIso) }) {
                                    Text("Restore", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            } else {
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SCREEN 1 — TODAY (Aura Glass + Universal All-Widget Board)
// =========================================================================
@Composable
private fun AuraHomeTab(
    settings: AppSettings,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onQuickAdd: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val listState = rememberLazyListState()
    val phase4Actions = LocalPhase4Actions.current
    val today = rememberCurrentLocalDate()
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
        widgetCtx.data,
        today,
        nowMinutes
    ) {
        if (!settings.showSmartNextAction) null
        else SmartNextActionEngine.recommendNext(
            today = today,
            nowMinutes = nowMinutes,
            habits = widgetCtx.data.activeHabits,
            habitLogs = widgetCtx.data.allLogs,
            tasks = widgetCtx.data.allTasks,
            blocks = widgetCtx.data.allBlocks,
            trackers = widgetCtx.data.trackers,
            settings = settings
        )
    }

    val trimmedName = settings.userName.trim()
    val greetingHeader = remember(trimmedName) {
        val period = when (LocalTime.now().hour) {
            in 4..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            else -> "GOOD EVENING"
        }
        if (trimmedName.isNotEmpty()) "$period," else period
    }
    val headlineText = if (trimmedName.isNotEmpty()) "$trimmedName." else "Today."

    val densityTokens = ExecutingTheme.density
    val todayLogsMap = remember(widgetCtx.data.allLogs, today) {
        val todayIso = today.toString()
        widgetCtx.data.allLogs.filter { it.dateIso == todayIso }.associateBy { it.habitId }
    }
    val scheduledToday = remember(widgetCtx.data.activeHabits, todayLogsMap, today) {
        HabitScheduleEngine.habitsForDate(widgetCtx.data.activeHabits, todayLogsMap, today)
    }
    val completedToday = remember(scheduledToday, todayLogsMap, today) {
        scheduledToday.count {
            HabitScheduleEngine.resolveDayState(it, today, todayLogsMap[it.id], today) == HabitDayState.COMPLETED
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = densityTokens.horizontalMargin, end = densityTokens.horizontalMargin, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(densityTokens.listSpacing)
    ) {
        item(key = "aura_home_top_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_TOP,
                sectionTitle = "Pinned Top",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        if (settings.showGreetings) {
            item(key = "aura_greeting") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greetingHeader,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.6.sp
                            ),
                            color = palette.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 31.sp,
                                letterSpacing = (-0.5).sp
                            ),
                            color = palette.inkPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = if (scheduledToday.isEmpty()) "0 scheduled" else "$completedToday / ${scheduledToday.size} done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (phase4Actions != null && settings.atRiskPredictorAlertsEnabled) {
            item(key = "aura_at_risk_banner") {
                `in`.evorez.executing.ui.components.AtRiskHomeBanner(
                    habits = widgetCtx.data.activeHabits,
                    logs = widgetCtx.data.allLogs,
                    dismissedKeys = settings.dismissedRiskHabitKeys,
                    onOpenHabitDetail = { hid -> phase4Actions.openHabitDetailById(hid) },
                    onDismissRisk = { key -> phase4Actions.dismissAtRiskHabit(key) }
                )
            }
        }

        if (smartNextRecommendation != null && phase4Actions != null) {
            item(key = "aura_smart_next_action") {
                SmartNextActionCard(
                    recommendation = smartNextRecommendation,
                    onPrimaryAction = { phase4Actions.executeSmartNextAction(smartNextRecommendation) },
                    onOpenDetails = { phase4Actions.openSmartNextDetails(smartNextRecommendation) },
                    onDismiss = { phase4Actions.dismissSmartNextAction(smartNextRecommendation.key) }
                )
            }
        }

        if (phase4Actions != null) {
            item(key = "aura_smart_productivity_strip") {
                `in`.evorez.executing.ui.components.inbox.SmartProductivityActionStrip()
            }
        }

        item(key = "aura_home_middle_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_MIDDLE,
                sectionTitle = "Inside Feed",
                lazyListState = listState,
                showHeaderWhenEmpty = false
            )
        }

        item(key = "home_personal_growth_strip") {
            `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip(settings = settings)
        }

        item(key = "aura_universal_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.HOME_BOTTOM,
                sectionTitle = "Aura Widgets",
                lazyListState = listState,
                showHeaderWhenEmpty = true
            )
        }

        item(key = "aura_daily_quote") {
            `in`.evorez.executing.ui.components.DailyQuoteFooter(
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// =========================================================================
// SCREEN 2 — HABITS (365-Day Complete Year Timeline + All Habits Matrix)
// =========================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AuraHabitsTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onQuickAddForDate: (LocalDate) -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val today = rememberCurrentLocalDate()
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showTimelineView by rememberSaveable { mutableStateOf(false) }
    val habitsListState = rememberLazyListState()

    val categories = remember(activeHabits) {
        val extras = activeHabits.map { it.category.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        listOf("All") + extras
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val matrixDays = remember(selectedDate) { (4 downTo 0).map { selectedDate.minusDays(it.toLong()) } }

    val logsByDateAndHabit = remember(allLogs) {
        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
    }
    val tasksByDate = remember(allTasks) {
        allTasks.groupBy { it.dateIso }
    }
    val auraMoodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val auraMoodByDate = remember(trackerLogs, auraMoodTrackerId) {
        if (auraMoodTrackerId == null) emptyMap()
        else trackerLogs.filter { it.trackerId == auraMoodTrackerId }
            .associate { it.dateIso to it.value.roundToInt().coerceIn(1, 5) }
    }
    val auraJournalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }

    val selectedLogsMap = remember(logsByDateAndHabit, selectedDate) {
        logsByDateAndHabit[selectedDate.toString()].orEmpty()
    }
    val topPriorityResolution = remember(allHabits, selectedLogsMap, allTasks, widgetCtx.data.settings.skippedTaskKeys, selectedDate, today) {
        TopPriorityEngine.resolveForDate(
            targetDate = selectedDate,
            allHabits = allHabits,
            logsForTargetDate = selectedLogsMap,
            allTasks = allTasks,
            skippedTaskKeys = widgetCtx.data.settings.skippedTaskKeys,
            today = today
        )
    }
    val topPriorityHabitIds = remember(topPriorityResolution) {
        topPriorityResolution.topPriorityHabits.map { it.id }.toSet()
    }
    val filteredHabits = remember(activeHabits, selectedCategory, topPriorityHabitIds) {
        val base = if (selectedCategory == "All") activeHabits
        else activeHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        base.sortedWith(
            compareByDescending<HabitEntity> { it.isTopThree || it.id in topPriorityHabitIds }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )
    }
    val timelineHabits = remember(allHabits, selectedCategory) {
        if (selectedCategory == "All") allHabits
        else allHabits.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val timelineStyle = remember(palette, resolved.liteMode) {
        UniversalTimelineStyle(
            accent = palette.accent,
            onAccent = Color.White,
            inkPrimary = palette.inkPrimary,
            inkSecondary = palette.inkSecondary,
            inkMuted = palette.inkMuted,
            cardBg = palette.cardBg,
            cardBorder = palette.cardBorder,
            chipBg = palette.chipInactiveBg,
            railColor = palette.cardBorder,
            isDark = palette.isDark,
            isLite = resolved.liteMode
        )
    }
    val timelineState = rememberUniversalCompactTimelineState(
        today = today,
        listState = habitsListState,
        timelineStartIndex = 1,
        active = showTimelineView
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tasks & Habits",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = palette.inkPrimary
                )
                UniversalJournalPillChip(style = timelineStyle, onClick = onOpenJournal)
            }

            UniversalTimelineModeToggle(
                showTimeline = showTimelineView,
                listLabel = "All Habits",
                style = timelineStyle,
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(auraGlassChipFill(selected))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.accent.copy(alpha = 0.5f) else palette.cardBorder.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = if (selected) Color.White else palette.inkSecondary
                            )
                        }
                    }
                }
            }

            if (showTimelineView) {
                UniversalCompactTimelineJumpBar(
                    state = timelineState,
                    style = timelineStyle
                )
            }
        }

        val showJournalPreviews = ExecutingTheme.settings.canShowJournalPreviews()
        var auraCompletedExpanded by rememberSaveable { mutableStateOf(false) }
        var auraSkippedExpanded by rememberSaveable { mutableStateOf(false) }

        LazyColumn(
            state = habitsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomClearance),
            verticalArrangement = if (showTimelineView) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp)
        ) {
            item(key = "aura_habits_widgets") {
                Box(modifier = Modifier.padding(bottom = if (showTimelineView) 6.dp else 0.dp)) {
                    AuraWidgetSlot(
                        ctx = widgetCtx,
                        placement = UniversalWidgetPlacement.HABITS_TOP,
                        sectionTitle = "Habits Widgets",
                        lazyListState = habitsListState,
                        showHeaderWhenEmpty = false
                    )
                }
            }

            if (showTimelineView) {
                universalCompactTimelineItems(
                state = timelineState,
                style = timelineStyle,
                habits = timelineHabits,
                logsByDateAndHabit = logsByDateAndHabit,
                tasksByDate = tasksByDate,
                onToggleHabitOnDate = onToggleHabitOnDate,
                onToggleTask = onToggleTask,
                onOpenHabitDetail = onOpenHabitDetail,
                onQuickAddForDate = onQuickAddForDate,
                keyPrefix = "aura_tl",
                moodByDate = auraMoodByDate,
                journalsByDate = auraJournalsByDate,
                onOpenJournal = onOpenJournal,
                appLockEnabled = appLockEnabled,
                showJournalPreviews = showJournalPreviews
            )
        } else {
            // 7-day strip with < ... > and compact Today toggle on the right
            item {
                val isTodaySelected = selectedDate == today
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onSelectDate(selectedDate.minusWeeks(1)) },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(R.string.a11y_previous_week), tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                    }

                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> palette.accent
                                        isToday -> palette.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(day) }
                                .padding(horizontal = 2.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = DateLabels.weekdayShort(day.dayOfWeek),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White.copy(alpha = 0.88f) else palette.inkSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> palette.accent
                                    else -> palette.inkPrimary
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusWeeks(1)) },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(R.string.a11y_next_week), tint = palette.inkSecondary, modifier = Modifier.size(18.dp))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isTodaySelected) SolidColor(palette.accent) else auraGlassChipFill(false))
                            .border(
                                width = 1.dp,
                                color = if (isTodaySelected) palette.accent else palette.accent.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectDate(today) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Today",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTodaySelected) Color.White else palette.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (filteredHabits.isEmpty()) {
                item {
                    AuraCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No habits in $selectedCategory yet",
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap + below to create a new habit.",
                                color = palette.inkSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                val selectedIso = selectedDate.toString()
                val selDayLogs = logsByDateAndHabit[selectedIso].orEmpty()
                val pendingAuraHabits = filteredHabits.filter { h ->
                    val st = HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today)
                    st != HabitDayState.COMPLETED && st != HabitDayState.INTENTIONALLY_SKIPPED
                }
                val completedAuraHabits = filteredHabits.filter { h ->
                    HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today) == HabitDayState.COMPLETED
                }
                val skippedAuraHabits = filteredHabits.filter { h ->
                    HabitScheduleEngine.resolveDayState(h, selectedDate, selDayLogs[h.id], today) == HabitDayState.INTENTIONALLY_SKIPPED
                }

                items(pendingAuraHabits, key = { "aura_pending_${it.id}" }) { habit ->
                    AuraHabitMatrixCard(
                        habit = habit,
                        selectedDate = selectedDate,
                        today = today,
                        matrixDays = matrixDays,
                        logsByDateAndHabit = logsByDateAndHabit,
                        onOpenHabitDetail = onOpenHabitDetail,
                        onLongPressHabit = onLongPressHabit,
                        onToggleHabitOnDate = onToggleHabitOnDate
                    )
                }

                if (completedAuraHabits.isNotEmpty()) {
                    item(key = "aura_completed_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { auraCompletedExpanded = !auraCompletedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Completed (${completedAuraHabits.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (auraCompletedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (auraCompletedExpanded) {
                        items(completedAuraHabits, key = { "aura_done_${it.id}" }) { habit ->
                            AuraHabitMatrixCard(
                                habit = habit,
                                selectedDate = selectedDate,
                                today = today,
                                matrixDays = matrixDays,
                                logsByDateAndHabit = logsByDateAndHabit,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = onLongPressHabit,
                                onToggleHabitOnDate = onToggleHabitOnDate
                            )
                        }
                    }
                }

                if (skippedAuraHabits.isNotEmpty()) {
                    item(key = "aura_skipped_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { auraSkippedExpanded = !auraSkippedExpanded }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Skipped (${skippedAuraHabits.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.inkSecondary
                            )
                            Icon(
                                imageVector = if (auraSkippedExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (auraSkippedExpanded) {
                        items(skippedAuraHabits, key = { "aura_skipped_${it.id}" }) { habit ->
                            AuraHabitMatrixCard(
                                habit = habit,
                                selectedDate = selectedDate,
                                today = today,
                                matrixDays = matrixDays,
                                logsByDateAndHabit = logsByDateAndHabit,
                                onOpenHabitDetail = onOpenHabitDetail,
                                onLongPressHabit = onLongPressHabit,
                                onToggleHabitOnDate = onToggleHabitOnDate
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
private fun AuraHabitMatrixCard(
    habit: HabitEntity,
    selectedDate: LocalDate,
    today: LocalDate,
    matrixDays: List<LocalDate>,
    logsByDateAndHabit: Map<String, Map<Long, HabitLogEntity>>,
    onOpenHabitDetail: (Long) -> Unit,
    onLongPressHabit: (HabitEntity) -> Unit,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit
) {
    val palette = LocalAuraColors.current
    val phase4Actions = LocalPhase4Actions.current
    val appSettings = ExecutingTheme.settings
    val reduceMotion = ExecutingTheme.reduceMotion
    val selectedIso = selectedDate.toString()
    val selectedLog = logsByDateAndHabit[selectedIso]?.get(habit.id)
    val canCompleteSelected = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    val selectedDayState = HabitScheduleEngine.resolveDayState(habit, selectedDate, selectedLog, today)
    val isSelectedDone = selectedDayState == HabitDayState.COMPLETED
    val isSelectedSkipped = selectedDayState == HabitDayState.INTENTIONALLY_SKIPPED
    val subtitle = remember(habit, selectedLog) {
        val sched = when (habit.scheduleType) {
            ScheduleType.DAILY -> "Daily"
            ScheduleType.SELECTED_WEEKDAYS -> "Weekdays"
            ScheduleType.CUSTOM -> "Custom"
            else -> "Scheduled"
        }
        if (habit.type == HabitType.NUMERICAL && habit.targetValue > 0) {
            val valStr = (selectedLog?.recordedValue ?: 0.0).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
            }
            val targetStr = if (habit.targetValue % 1.0 == 0.0) habit.targetValue.toInt().toString() else habit.targetValue.toString()
            "$sched · $valStr / $targetStr ${habit.unit.ifBlank { "" }}".trim()
        } else {
            "$sched · ${habit.category.ifBlank { "Focus" }}"
        }
    }

    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
        enabled = canCompleteSelected && phase4Actions != null,
        isCompleted = isSelectedDone,
        isSkipped = isSelectedSkipped,
        shape = RoundedCornerShape(20.dp),
        liteMode = appSettings.liteMode,
        reduceMotion = reduceMotion,
        onSwipeComplete = { phase4Actions?.swipeCompleteHabit?.invoke(habit, selectedIso) },
        onSwipeSkip = { phase4Actions?.swipeSkipHabit?.invoke(habit, selectedIso) },
        onSwipeUnskip = { phase4Actions?.unskipHabit?.invoke(habit, selectedIso) }
    ) {
        AuraCard(cornerRadius = 20.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onOpenHabitDetail(habit.id) },
                        onLongClick = { onLongPressHabit(habit) }
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val customAccent = `in`.evorez.executing.ui.components.HabitCustomizationCatalog.resolveHabitColor(
                        colorKey = habit.colorKey,
                        customColorHex = habit.customColorHex,
                        isDark = palette.isDark
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(customAccent?.copy(alpha = if (palette.isDark) 0.24f else 0.16f) ?: palette.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        if (habit.emoji.isNotBlank()) {
                            Text(text = habit.emoji, fontSize = 19.sp)
                        } else {
                            Icon(
                                imageVector = auraIconForHabit(habit),
                                contentDescription = null,
                                tint = customAccent ?: palette.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSelectedSkipped) "${habit.name} · Skipped" else habit.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                textDecoration = if (isSelectedDone || isSelectedSkipped) TextDecoration.LineThrough else null
                            ),
                            color = if (isSelectedDone || isSelectedSkipped) palette.inkMuted else palette.inkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val p4 = LocalPhase4Actions.current
                    val appSettings = ExecutingTheme.settings
                    val selIso = selectedDate.toString()
                    val selLog = logsByDateAndHabit[selIso]?.get(habit.id)
                    val selDone = HabitScheduleEngine.resolveDayState(habit, selectedDate, selLog, today) == HabitDayState.COMPLETED
                    if (isSelectedSkipped && canCompleteSelected && p4 != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { p4.unskipHabit(habit, selIso) }
                        ) {
                            Text(
                                text = "Restore",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else if (!selDone && p4 != null &&
                        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today) &&
                        (habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION)
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HabitSmartQuickActionPill(
                            habit = habit,
                            log = selLog,
                            linkedTracker = null,
                            waterCupSizeMl = appSettings.waterCupSizeMl,
                            onToggleBoolean = { onToggleHabitOnDate(habit, selectedDate) },
                            onQuickIncrement = { delta ->
                                p4.incrementHabitQuickly(habit, selIso, delta)
                            },
                            onOpenQuickLog = {
                                p4.openQuickLogForHabit(habit, selIso)
                            },
                            onLaunchFocus = {
                                p4.launchFocusForHabit(habit, selLog?.recordedValue ?: 0.0)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 5-day check strip (checkboxes only for Today and Yesterday)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                matrixDays.forEach { d ->
                    val dLog = logsByDateAndHabit[d.toString()]?.get(habit.id)
                    val state = HabitScheduleEngine.resolveDayState(habit, d, dLog, today)
                    val scheduled = HabitScheduleEngine.isScheduledOn(habit, d)
                    val isTargetDay = d == selectedDate
                    val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(d, today)

                    if (dateEditable) {
                        val boxBg = when {
                            state == HabitDayState.COMPLETED -> if (isTargetDay) palette.accent else palette.accentSoft
                            state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> Color.Transparent
                            else -> palette.chipInactiveBg
                        }
                        val borderColor = when {
                            state == HabitDayState.COMPLETED -> Color.Transparent
                            state == HabitDayState.MISSED || (scheduled && d.isBefore(today) && state != HabitDayState.COMPLETED) -> palette.cardBorder
                            isTargetDay -> palette.accent.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }

                        Box(
                            modifier = Modifier
                                .size(21.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(boxBg)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(1.1.dp, borderColor, RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onToggleHabitOnDate(habit, d) },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state == HabitDayState.COMPLETED -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = if (isTargetDay) Color.White else palette.accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                state == HabitDayState.MISSED || (scheduled && d.isBefore(today)) -> Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = palette.inkMuted.copy(alpha = 0.7f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(21.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state == HabitDayState.COMPLETED -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.accent.copy(alpha = 0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                                state == HabitDayState.MISSED || (scheduled && d.isBefore(today)) -> Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = palette.inkMuted.copy(alpha = 0.55f),
                                    modifier = Modifier.size(10.dp)
                                )
                                else -> Text(
                                    text = "·",
                                    fontSize = 13.sp,
                                    color = palette.inkMuted.copy(alpha = 0.5f)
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

// =========================================================================
// SCREEN 3 — PLANNER (Copy-paste of Image 2 Screen 3: Timeline + Switcher)
// =========================================================================
private data class AuraTimelineItem(
    val id: String,
    val title: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val isCompleted: Boolean,
    val isSkipped: Boolean = false,
    val habit: HabitEntity? = null,
    val tintKind: Int,
    val iconKey: String = "check",
    val onToggle: () -> Unit,
    val onOpenDetail: () -> Unit
)

@Composable
private fun AuraPlannerTab(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity>,
    allBlocks: List<PlannerBlockEntity>,
    trackers: List<PersonalTrackerEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    appLockEnabled: Boolean = false,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onToggleHabitOnDate: (HabitEntity, LocalDate) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onToggleBlockCompleted: (PlannerBlockEntity) -> Unit,
    onDeleteBlock: (PlannerBlockEntity) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit,
    onOpenCreateBlock: () -> Unit,
    onOpenJournal: () -> Unit = {}
) {
    val palette = LocalAuraColors.current
    val resolved = ExecutingTheme.resolved
    val today = rememberCurrentLocalDate()
    var mode by rememberSaveable { mutableStateOf(AuraPlannerMode.DAY) }
    val plannerListState = rememberLazyListState()

    val selectedIso = remember(selectedDate) { selectedDate.toString() }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH) }
    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val weekStart = remember(selectedDate, firstDayOfWeek) {
        selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }

    val timelineItems = remember(selectedDate, selectedIso, allHabits, allLogs, allTasks, allBlocks, today) {
        val dateEditable = HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
        val dayLogs = allLogs.filter { it.dateIso == selectedIso }.associateBy { it.habitId }
        val blocksForDay = allBlocks.filter { b ->
            b.dateIso == selectedIso || (b.recurrenceMask != 0 && (b.recurrenceMask and (1 shl (selectedDate.dayOfWeek.value - 1))) != 0)
        }.mapIndexed { idx, block ->
            AuraTimelineItem(
                id = "blk_${block.id}",
                title = block.title,
                startMinutes = block.startMinutes,
                endMinutes = block.endMinutes,
                isCompleted = block.isCompleted,
                tintKind = idx % 4,
                iconKey = "bolt",
                onToggle = { if (dateEditable) onToggleBlockCompleted(block) },
                onOpenDetail = onOpenFocus
            )
        }
        val habitBlocks = HabitScheduleEngine.habitsForDate(allHabits, dayLogs, selectedDate)
            .mapIndexedNotNull { idx, h ->
                val start = h.startTimeMinutes ?: h.reminderTimeMinutes ?: return@mapIndexedNotNull null
                val dayState = HabitScheduleEngine.resolveDayState(h, selectedDate, dayLogs[h.id], today)
                val done = dayState == HabitDayState.COMPLETED
                val skipped = dayState == HabitDayState.INTENTIONALLY_SKIPPED
                AuraTimelineItem(
                    id = "hab_${h.id}",
                    title = h.name,
                    startMinutes = start,
                    endMinutes = (start + 45).coerceAtMost(1439),
                    isCompleted = done,
                    isSkipped = skipped,
                    habit = h,
                    tintKind = (idx + 1) % 4,
                    iconKey = h.iconKey,
                    onToggle = { if (dateEditable) onToggleHabitOnDate(h, selectedDate) },
                    onOpenDetail = { onOpenHabitDetail(h.id) }
                )
            }
        (blocksForDay + habitBlocks).sortedBy { it.startMinutes }
    }

    val canCompleteSelectedDate = remember(selectedDate, today) {
        HabitScheduleEngine.isCompletionAllowedForDate(selectedDate, today)
    }

    val dayTasks = remember(allTasks, selectedIso) {
        allTasks.filter { it.dateIso == selectedIso }
    }
    val moodTrackerId = remember(trackers) { trackers.firstOrNull { it.key == "mood" }?.id }
    val selectedDayMood = remember(trackerLogs, moodTrackerId, selectedIso) {
        moodTrackerId?.let { id ->
            trackerLogs.firstOrNull { it.trackerId == id && it.dateIso == selectedIso }?.value?.roundToInt()?.coerceIn(1, 5)
        }
    }
    val journalsByDate = remember(journalEntries) { journalEntries.groupBy { it.dateIso } }
    val selectedDayJournals = remember(journalsByDate, selectedIso) { journalsByDate[selectedIso].orEmpty() }

    val nowMinutes = remember(selectedDate, today) {
        if (selectedDate == today) {
            val now = LocalTime.now()
            now.hour * 60 + now.minute
        } else {
            -1
        }
    }

    LazyColumn(
        state = plannerListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val plannerJournalStyle = remember(palette, resolved.liteMode) {
                UniversalTimelineStyle(
                    accent = palette.accent,
                    onAccent = Color.White,
                    inkPrimary = palette.inkPrimary,
                    inkSecondary = palette.inkSecondary,
                    inkMuted = palette.inkMuted,
                    cardBg = palette.cardBg,
                    cardBorder = palette.cardBorder,
                    chipBg = palette.chipInactiveBg,
                    railColor = palette.cardBorder,
                    isDark = palette.isDark,
                    isLite = resolved.liteMode
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Planner",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = palette.inkPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UniversalJournalPillChip(style = plannerJournalStyle, onClick = onOpenJournal)

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accentSoft)
                            .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                            .clickable { onOpenCreateBlock() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Block",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                }
            }
        }

        // Frosted 7-day calendar strip matching Screenshot 2
        item {
            AuraCard(cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onSelectDate(selectedDate.minusWeeks(1)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(R.string.a11y_previous_week), tint = palette.inkSecondary)
                    }

                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSelected -> palette.accent
                                        isToday -> palette.accentSoft
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(day) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = DateLabels.weekdayShort(day.dayOfWeek),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White.copy(alpha = 0.88f) else palette.inkMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isSelected -> Color.White
                                    isToday -> palette.accent
                                    else -> palette.inkPrimary
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusWeeks(1)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(R.string.a11y_next_week), tint = palette.inkSecondary)
                    }
                }
            }
        }

        item(key = "aura_planner_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.PLANNER_TOP,
                sectionTitle = "Planner Widgets",
                lazyListState = plannerListState,
                showHeaderWhenEmpty = false
            )
        }

        // Day / Week / Month Segmented Switcher + Date subheader
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.chipInactiveBg)
                        .padding(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AuraPlannerMode.entries.forEach { m ->
                            val active = mode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) palette.cardBg else Color.Transparent)
                                    .clickable { mode = m }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = m.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) palette.inkPrimary else palette.inkSecondary
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedDate.format(dateFormatter),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = palette.inkSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val totalDayItems = timelineItems.size + dayTasks.size
                        val doneDayItems = timelineItems.count { it.isCompleted } + dayTasks.count { it.isCompleted }
                        if (totalDayItems > 0) {
                            val dayPct = ((doneDayItems * 100f) / totalDayItems).roundToInt()
                            Text(
                                text = "$dayPct%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accent
                            )
                        }
                        if (nowMinutes >= 0) {
                            Text(
                                text = "Now · ${formatTime12Hour(nowMinutes)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                }
            }
        }

        when (mode) {
            AuraPlannerMode.DAY -> {
                if (timelineItems.isEmpty()) {
                    item {
                        AuraCard(cornerRadius = 22.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No timed blocks for ${selectedDate.format(dateFormatter)}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "Add a time block or assign a time to a habit to build your hourly capsule timeline.",
                                    fontSize = 13.sp,
                                    color = palette.inkSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onOpenCreateBlock,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Schedule a block")
                                }
                            }
                        }
                    }
                } else {
                    items(timelineItems.size, key = { idx -> timelineItems[idx].id }) { idx ->
                        val item = timelineItems[idx]
                        val nextItem = timelineItems.getOrNull(idx + 1)
                        val durationMin = (item.endMinutes - item.startMinutes).coerceAtLeast(15)
                        val durationLabel = when {
                            durationMin >= 60 && durationMin % 60 == 0 -> "${durationMin / 60}h"
                            durationMin >= 60 -> "${durationMin / 60}h ${durationMin % 60}m"
                            else -> "${durationMin}m"
                        }
                        val capsuleHeight = (54 + ((durationMin - 15) / 15) * 7).coerceIn(54, 102).dp
                        val glassAlpha = if (resolved.liteMode || !resolved.glassEnabled) 1f else resolved.effectiveTransparency.coerceIn(0.62f, 0.94f)
                        val isActiveNow = nowMinutes in item.startMinutes..item.endMinutes
                        val iconTint = when (item.tintKind) {
                            0 -> palette.mintInk
                            1 -> palette.accent
                            2 -> palette.peachInk
                            else -> palette.skyInk
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { item.onOpenDetail() }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left timestamp column
                                Column(
                                    modifier = Modifier.width(62.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatTime12Hour(item.startMinutes),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isActiveNow) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActiveNow) palette.accent else palette.inkMuted
                                    )
                                    if (isActiveNow) {
                                        Text(
                                            text = "LIVE",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.accent
                                        )
                                    }
                                }

                                // Central vertical frosted capsule
                                Box(
                                    modifier = Modifier.width(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val capsuleBrush = if (item.isCompleted) {
                                        Brush.verticalGradient(
                                            listOf(
                                                palette.accentMid.copy(alpha = 0.96f),
                                                palette.accentDeep.copy(alpha = 0.96f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (palette.isDark) 0.16f else (glassAlpha * 0.86f)),
                                                palette.cardBg.copy(alpha = glassAlpha * 0.72f)
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(capsuleHeight)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(capsuleBrush)
                                            .border(
                                                width = if (isActiveNow) 1.5.dp else 1.dp,
                                                color = when {
                                                    item.isCompleted -> palette.accent.copy(alpha = 0.55f)
                                                    isActiveNow -> palette.accent.copy(alpha = 0.8f)
                                                    else -> palette.cardBorder.copy(alpha = 0.88f)
                                                },
                                                shape = RoundedCornerShape(22.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.habit?.emoji?.isNotBlank() == true) {
                                            Text(text = item.habit.emoji, fontSize = 19.sp)
                                        } else {
                                            Icon(
                                                imageVector = auraHabitIcon(item.iconKey),
                                                contentDescription = null,
                                                tint = if (item.isCompleted) Color.White else iconTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Right frosted row content + circular check button
                                val timelineHabit = item.habit
                                val phase4Actions = LocalPhase4Actions.current
                                val appSettings = ExecutingTheme.settings
                                val reduceMotion = ExecutingTheme.reduceMotion
                                `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                    modifier = Modifier.weight(1f),
                                    enabled = canCompleteSelectedDate && timelineHabit != null && phase4Actions != null,
                                    isCompleted = item.isCompleted,
                                    isSkipped = item.isSkipped,
                                    shape = RoundedCornerShape(18.dp),
                                    liteMode = appSettings.liteMode,
                                    reduceMotion = reduceMotion,
                                    onSwipeComplete = {
                                        timelineHabit?.let { phase4Actions?.swipeCompleteHabit?.invoke(it, selectedIso) }
                                    },
                                    onSwipeSkip = {
                                        timelineHabit?.let { phase4Actions?.swipeSkipHabit?.invoke(it, selectedIso) }
                                    }
                                ) {
                                    AuraCard(
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "${formatTime12Hour(item.startMinutes)} – ${formatTime12Hour(item.endMinutes)} · $durationLabel",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = palette.inkSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (item.isSkipped) "${item.title} · Skipped" else item.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (item.isCompleted || item.isSkipped) palette.inkMuted else palette.inkPrimary,
                                                    textDecoration = if (item.isCompleted || item.isSkipped) TextDecoration.LineThrough else TextDecoration.None,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (canCompleteSelectedDate) {
                                                Spacer(modifier = Modifier.width(8.dp))

                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(if (item.isCompleted) palette.accent else palette.cardSoftBg)
                                                        .border(
                                                            width = if (item.isCompleted) 0.dp else 1.5.dp,
                                                            color = if (item.isCompleted) Color.Transparent else palette.inkMuted.copy(alpha = 0.55f),
                                                            shape = CircleShape
                                                        )
                                                        .clickable { item.onToggle() },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (item.isCompleted) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = stringResource(R.string.a11y_done),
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

                            // Dashed timeline connector + gap indicator between consecutive blocks
                            if (nextItem != null) {
                                val gapMin = (nextItem.startMinutes - item.endMinutes).coerceAtLeast(0)
                                val gapLabel = when {
                                    gapMin >= 60 && gapMin % 60 == 0 -> "${gapMin / 60}h gap"
                                    gapMin >= 60 -> "${gapMin / 60}h ${gapMin % 60}m gap"
                                    gapMin >= 5 -> "$gapMin min gap"
                                    else -> null
                                }
                                val spineColor = palette.cardBorder.copy(alpha = 0.9f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Spacer(modifier = Modifier.width(62.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .height(if (gapLabel != null) 34.dp else 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxHeight().width(2.dp)) {
                                            drawLine(
                                                color = spineColor,
                                                start = Offset(size.width / 2f, 0f),
                                                end = Offset(size.width / 2f, size.height),
                                                strokeWidth = 3f,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                            )
                                        }
                                    }
                                    if (gapLabel != null) {
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = gapLabel,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.inkMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (dayTasks.isNotEmpty()) {
                    item {
                        val phase4Actions = LocalPhase4Actions.current
                        val appSettings = ExecutingTheme.settings
                        val reduceMotion = ExecutingTheme.reduceMotion
                        AuraCard(cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Unscheduled Tasks", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.inkPrimary)
                                dayTasks.forEach { task ->
                                    val isSkipped = !task.isCompleted &&
                                        "${task.id}|${task.dateIso}" in (phase4Actions?.skippedTaskKeys.orEmpty())
                                    `in`.evorez.executing.ui.components.ExecutingSwipeActionRow(
                                        enabled = canCompleteSelectedDate && phase4Actions != null,
                                        isCompleted = task.isCompleted,
                                        isSkipped = isSkipped,
                                        shape = RoundedCornerShape(10.dp),
                                        liteMode = appSettings.liteMode,
                                        reduceMotion = reduceMotion,
                                        onSwipeComplete = { phase4Actions?.swipeCompleteTask?.invoke(task) },
                                        onSwipeSkip = { phase4Actions?.swipeSkipTask?.invoke(task) },
                                        onSwipeUnskip = { phase4Actions?.unskipTask?.invoke(task) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (canCompleteSelectedDate) Modifier.clickable { onToggleTask(task) }
                                                    else Modifier
                                                )
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (canCompleteSelectedDate) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    tint = when {
                                                        task.isCompleted -> palette.mintInk
                                                        isSkipped -> palette.inkMuted
                                                        else -> palette.inkMuted
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isSkipped) "${task.title} · Skipped" else task.title,
                                                color = if (task.isCompleted || isSkipped) palette.inkMuted else palette.inkPrimary,
                                                textDecoration = if (task.isCompleted || isSkipped) TextDecoration.LineThrough else TextDecoration.None,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isSkipped && canCompleteSelectedDate && phase4Actions != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = palette.mintInk.copy(alpha = 0.14f),
                                                    modifier = Modifier.clickable { phase4Actions.unskipTask(task) }
                                                ) {
                                                    Text(
                                                        text = "Restore",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.mintInk,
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

                if (selectedDayMood != null || selectedDayJournals.isNotEmpty()) {
                    item(key = "aura_day_mood_journal") {
                        AuraCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (selectedDayMood != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Mood",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = MoodEmojis.emojiFor(selectedDayMood),
                                            fontSize = 18.sp
                                        )
                                    }
                                }
                                if (selectedDayJournals.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Journal (${selectedDayJournals.size})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = "Open →",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.accent,
                                            modifier = Modifier.clickable { onOpenJournal() }
                                        )
                                    }
                                    if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (appLockEnabled) {
                                                    "${selectedDayJournals.size} private reflection(s)"
                                                } else {
                                                    "${selectedDayJournals.size} journal ${if (selectedDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                                },
                                                fontSize = 13.sp,
                                                color = palette.inkSecondary
                                            )
                                        }
                                    } else {
                                        selectedDayJournals.forEach { entry ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(palette.cardSoftBg)
                                                    .clickable { onOpenJournal() }
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = entry.style.displayName,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = palette.accent
                                                    )
                                                    entry.moodLevel?.let { lvl ->
                                                        Text(text = MoodEmojis.emojiFor(lvl), fontSize = 12.sp)
                                                    }
                                                }
                                                Text(
                                                    text = entry.content,
                                                    fontSize = 13.sp,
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
                }
            }

            AuraPlannerMode.WEEK -> {
                val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                val weekDays = (0..6).map { weekStart.plusDays(it.toLong()) }
                items(weekDays, key = { it.toString() }) { day ->
                    val iso = day.toString()
                    val dayLogsMap = allLogs.filter { it.dateIso == iso }.associateBy { it.habitId }
                    val schedHabits = HabitScheduleEngine.habitsForDate(allHabits, dayLogsMap, day)
                    val dayBlocks = allBlocks.filter { it.dateIso == iso }
                    val scheduledCount = schedHabits.size + dayBlocks.size
                    val doneCount = schedHabits.count {
                        HabitScheduleEngine.resolveDayState(it, day, dayLogsMap[it.id], today) == HabitDayState.COMPLETED
                    } + dayBlocks.count { it.isCompleted }
                    val isFuture = day.isAfter(today)
                    val dayPct = if (scheduledCount > 0 && !isFuture) ((doneCount * 100f) / scheduledCount).roundToInt() else null
                    val hasJournal = journalsByDate.containsKey(iso)
                    AuraCard(
                        cornerRadius = 18.dp,
                        onClick = {
                            onSelectDate(day)
                            mode = AuraPlannerMode.DAY
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = DateLabels.weekdayFull(day.dayOfWeek),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (day == selectedDate) palette.accent else palette.inkPrimary
                                )
                                Text(
                                    text = day.format(DateTimeFormatter.ofPattern("d MMM")) + if (hasJournal) " · 📝" else "",
                                    fontSize = 12.sp,
                                    color = palette.inkSecondary
                                )
                            }
                            Text(
                                text = when {
                                    isFuture && scheduledCount > 0 -> "$scheduledCount planned"
                                    dayPct != null -> "$scheduledCount scheduled · $dayPct%"
                                    else -> "$scheduledCount scheduled"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent
                            )
                        }
                    }
                }
            }

            AuraPlannerMode.MONTH -> {
                item {
                    val calController = rememberUniversalCalendarController(
                        initialSelectedDate = selectedDate,
                        initialExpanded = true
                    )
                    val baseCalStyle = defaultBasicCalendarStyle()
                    val auraCalStyle = baseCalStyle.copy(
                        containerBg = palette.cardBg,
                        containerBorder = palette.cardBorder,
                        titleColor = palette.inkPrimary,
                        weekdayColor = palette.inkSecondary,
                        navButtonBg = palette.chipInactiveBg,
                        navButtonIcon = palette.inkPrimary,
                        accent = palette.accent,
                        onAccent = resolveAccentOnColor(palette.accent),
                        selectedBg = palette.accent,
                        selectedBorder = palette.accent,
                        selectedText = resolveAccentOnColor(palette.accent),
                        todayBorder = palette.accent,
                        todayText = palette.accent,
                        defaultCellBg = palette.cardSoftBg,
                        defaultCellBorder = palette.cardBorder,
                        defaultCellText = palette.inkPrimary,
                        futureMutedText = palette.inkMuted,
                        allDoneBg = palette.mintBg,
                        allDoneText = palette.mintInk,
                        partialBg = palette.accentSoft,
                        missedBg = palette.peachBg,
                        plannedBg = palette.skyBg,
                        primaryDotColor = palette.accent,
                        secondaryDotColor = palette.mintInk,
                        tertiaryDotColor = palette.peachInk,
                        showContainerCard = false
                    )
                    val auraMonthLogsByDate = remember(allLogs) {
                        allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
                    }
                    AuraCard(cornerRadius = 22.dp) {
                        UniversalExpandableCalendar(
                            controller = calController,
                            style = auraCalStyle,
                            visualCacheKey = Triple(allBlocks, allHabits, auraMonthLogsByDate to journalsByDate),
                            dayVisualFor = { d ->
                                val dIso = d.toString()
                                val dLogs = auraMonthLogsByDate[dIso].orEmpty()
                                val dHabits = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                                val dBlocks = allBlocks.filter { it.dateIso == dIso }
                                val totalScheduled = dHabits.size + dBlocks.size
                                val doneCount = dHabits.count {
                                    HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                                } + dBlocks.count { it.isCompleted }
                                val status = when {
                                    totalScheduled == 0 -> CalendarCompletionStatus.NONE
                                    d.isAfter(today) -> CalendarCompletionStatus.PLANNED
                                    doneCount == totalScheduled -> CalendarCompletionStatus.ALL_DONE
                                    doneCount > 0 -> CalendarCompletionStatus.PARTIAL
                                    else -> CalendarCompletionStatus.SCHEDULED
                                }
                                CalendarDayCellVisual(
                                    status = status,
                                    hasPrimaryDot = totalScheduled > 0,
                                    hasSecondaryDot = journalsByDate.containsKey(dIso)
                                )
                            },
                            today = today,
                            onDateSelected = {
                                onSelectDate(it)
                            }
                        )
                    }
                }

                if (selectedDayJournals.isNotEmpty()) {
                    item(key = "aura_month_journals") {
                        AuraCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Journal (${selectedDayJournals.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = "Open →",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        modifier = Modifier.clickable { onOpenJournal() }
                                    )
                                }
                                if (appLockEnabled || !ExecutingTheme.settings.showJournalPreviews) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.inkSecondary, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = if (appLockEnabled) {
                                                "${selectedDayJournals.size} private reflection(s)"
                                            } else {
                                                "${selectedDayJournals.size} journal ${if (selectedDayJournals.size == 1) "entry" else "entries"} · Tap Open to read"
                                            },
                                            fontSize = 13.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                } else {
                                    selectedDayJournals.forEach { entry ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(palette.cardSoftBg)
                                                .clickable { onOpenJournal() }
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = entry.style.displayName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.accent
                                                )
                                                entry.moodLevel?.let { lvl ->
                                                    Text(text = MoodEmojis.emojiFor(lvl), fontSize = 12.sp)
                                                }
                                            }
                                            Text(
                                                text = entry.content,
                                                fontSize = 13.sp,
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
            }
        }
    }
}

private fun auraFmtTime(minutes: Int): String {
    val h = (minutes / 60).coerceIn(0, 23)
    val m = (minutes % 60).coerceIn(0, 59)
    return String.format(Locale.US, "%02d:%02d", h, m)
}

@Composable
private fun AuraPlannerBlockSheet(
    date: LocalDate,
    onDismiss: () -> Unit,
    onSave: (PlannerBlockEntity) -> Unit
) {
    val palette = LocalAuraColors.current
    val haptics = LocalExecutingHaptics.current
    val phase4Actions = LocalPhase4Actions.current
    val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("Deep Work") }
    var startMin by rememberSaveable { mutableIntStateOf(9 * 60) }
    var endMin by rememberSaveable { mutableIntStateOf(10 * 60) }
    var pickingStart by remember { mutableStateOf<Boolean?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = palette.cardBg,
        title = { Text("Schedule Time Block", color = palette.inkPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                saveError?.let { err ->
                    Text(err, color = Color(0xFFDC2626), fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Deep Work", "Health", "Admin", "Study").forEach { cat ->
                        val active = category == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) palette.accent else palette.chipInactiveBg)
                                .clickable { category = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(cat, fontSize = 11.5.sp, color = if (active) Color.White else palette.inkSecondary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = true },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Start", fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(startMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pickingStart = false },
                        color = palette.chipInactiveBg,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("End", fontSize = 11.sp, color = palette.inkSecondary)
                            Text(auraFmtTime(endMin), fontWeight = FontWeight.Bold, color = palette.inkPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isSubmitting) return@Button
                    isSubmitting = true
                    val clean = title.trim().ifBlank { "Focused Session" }
                    val candidate = PlannerBlockEntity(
                        title = clean,
                        category = category,
                        dateIso = date.toString(),
                        startMinutes = startMin,
                        endMinutes = endMin.coerceAtLeast(startMin + 15)
                    )
                    scope.launch {
                        executePlannerBlockSave(
                            savePlannerBlockGuarded = phase4Actions?.savePlannerBlockGuarded,
                            candidate = candidate,
                            onSuccessHaptic = { haptics.saveSuccess() },
                            onFallbackSyncSave = onSave,
                            onPersistedClose = { onDismiss() },
                            onSubmittingChanged = { isSubmitting = it },
                            onError = { saveError = it }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
            ) {
                Text(if (isSubmitting) "Saving..." else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text("Cancel", color = palette.inkSecondary)
            }
        }
    )

    pickingStart?.let { isStart ->
        val cur = if (isStart) startMin else endMin
        ExecutingTimePickerDialog(
            initialMinutes = cur,
            title = if (isStart) "Start Time" else "End Time",
            onDismiss = { pickingStart = null },
            onConfirm = { h, m ->
                val total = h * 60 + m
                if (isStart) {
                    startMin = total
                    if (endMin <= startMin) endMin = (startMin + 45).coerceAtMost(1439)
                } else {
                    endMin = total.coerceAtLeast(startMin + 15)
                }
                pickingStart = null
            }
        )
    }
}

// =========================================================================
// SCREEN 4 — INSIGHTS (Copy-paste of Image 2 Screen 4: Sparkline + Heatmap)
// =========================================================================
@Composable
private fun AuraInsightsTab(
    settings: AppSettings,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity> = activeHabits,
    allLogs: List<HabitLogEntity>,
    allTasks: List<TaskEntity> = emptyList(),
    journalEntries: List<JournalEntryEntity> = emptyList(),
    trackerLogs: List<TrackerLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity>,
    widgetCtx: AuraWidgetHostContext,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onShowScoreInfo: () -> Unit,
    onOpenHabitDetail: (Long) -> Unit
) {
    val palette = LocalAuraColors.current
    val today = rememberCurrentLocalDate()
    val insightsListState = rememberLazyListState()
    var range by rememberSaveable { mutableStateOf(AuraInsightsRange.D30) }

    val periodStart = remember(today, range) { today.minusDays(range.days - 1) }
    val prevStart = remember(periodStart, range) { periodStart.minusDays(range.days) }
    val prevEnd = remember(periodStart) { periodStart.minusDays(1) }

    val hasHistory = remember(allHabits, allLogs, today) {
        ExecutionStatsCalculator.hasSufficientAppHistory(allHabits, allLogs, today)
    }
    val currentSummary = remember(allHabits, allLogs, periodStart, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, periodStart, today, today)
    }
    val prevSummary = remember(allHabits, allLogs, prevStart, prevEnd, today) {
        ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, prevStart, prevEnd, today)
    }
    val currentRate: Int? = if (hasHistory) currentSummary.ratePercent else null
    val delta: Int? = if (hasHistory && currentRate != null && prevSummary.ratePercent != null && prevSummary.scheduledCount >= 4) {
        currentRate - prevSummary.ratePercent
    } else null

    val score: Int? = remember(
        allHabits,
        allLogs,
        allTasks,
        journalEntries,
        trackerLogs,
        periodStart,
        today,
        settings.scoreWeights,
        hasHistory
    ) {
        if (!hasHistory) null
        else ExecutionScoreCalculator.calculateForRange(
            startDate = periodStart,
            endDate = today,
            habits = allHabits,
            logs = allLogs,
            tasks = allTasks,
            journalEntries = journalEntries,
            trackerLogs = trackerLogs,
            weights = settings.scoreWeights,
            today = today
        ).totalScore
    }

    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }
    val appSettings = ExecutingTheme.settings
    val bestStreak = remember(activeHabits, logsByHabit, today, appSettings) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, appSettings).currentStreak
        } ?: 0
    }
    val bestAllTimeStreak = remember(activeHabits, logsByHabit, today, appSettings) {
        activeHabits.maxOfOrNull { h ->
            StreakCalculator.calculate(h, logsByHabit[h.id].orEmpty(), today, appSettings).longestStreak
        } ?: 0
    }
    var moreInsightsExpanded by rememberSaveable { mutableStateOf(false) }

    val sparkPoints = remember(allHabits, allLogs, periodStart, today, range) {
        val buckets = 7
        val step = (range.days / buckets).coerceAtLeast(1L)
        (0 until buckets).map { idx ->
            val bStart = periodStart.plusDays(idx * step)
            val bEnd = if (idx == buckets - 1) today else bStart.plusDays(step - 1)
            (ExecutionStatsCalculator.summarizeRange(allHabits, allLogs, bStart, bEnd, today).ratePercent ?: 0) / 100f
        }
    }

    val categoryRates = remember(activeHabits, allLogs, periodStart, today) {
        activeHabits.groupBy { it.category.ifBlank { "Life" } }
            .map { (cat, list) ->
                val pct = ExecutionStatsCalculator.summarizeRange(list, allLogs, periodStart, today, today).ratePercent ?: 0
                Triple(cat, list.first(), pct)
            }
            .sortedByDescending { it.third }
            .take(5)
    }

    val firstDayOfWeek = ExecutingTheme.settings.resolvedFirstDayOfWeek()
    val heatmapGrid = remember(allHabits, allLogs, today, firstDayOfWeek) {
        val monday = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek)).minusWeeks(4)
        val logsByIso = allLogs.groupBy { it.dateIso }.mapValues { (_, list) -> list.associateBy { it.habitId } }
        (0 until 7).map { row ->
            (0 until 5).map { col ->
                val d = monday.plusWeeks(col.toLong()).plusDays(row.toLong())
                if (d.isAfter(today)) {
                    -1f
                } else {
                    val dLogs = logsByIso[d.toString()].orEmpty()
                    val sched = HabitScheduleEngine.habitsForDate(allHabits, dLogs, d)
                    if (sched.isEmpty()) 0f
                    else {
                        val done = sched.count {
                            HabitScheduleEngine.resolveDayState(it, d, dLogs[it.id], today) == HabitDayState.COMPLETED
                        }
                        done.toFloat() / sched.size.toFloat()
                    }
                }
            }
        }
    }

    LazyColumn(
        state = insightsListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp
                    ),
                    color = palette.inkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Your progress, in perspective.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                    color = palette.inkSecondary
                )
            }
        }

        item(key = "aura_insights_widgets") {
            AuraWidgetSlot(
                ctx = widgetCtx,
                placement = UniversalWidgetPlacement.INSIGHTS_TOP,
                sectionTitle = "Insights Widgets",
                lazyListState = insightsListState,
                showHeaderWhenEmpty = false
            )
        }

        // Range chips: 7D, 14D, 30D, 12W, 52W
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuraInsightsRange.entries.forEach { r ->
                    val active = r == range
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.accent else palette.chipInactiveBg)
                            .clickable { range = r }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = r.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) Color.White else palette.inkSecondary
                        )
                    }
                }
            }
        }

        // Execution Score + Sparkline Card
        item {
            AuraCard(cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clickable { onShowScoreInfo() }
                    ) {
                        Text(
                            text = "Execution Score",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                            color = palette.inkPrimary
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.a11y_score_info),
                            tint = palette.inkMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = score?.toString() ?: "—",
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = " / 100",
                                fontSize = 15.5.sp,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Text(
                            text = when {
                                !hasHistory -> "Collecting data"
                                delta == null -> "No prior period data"
                                delta >= 0 -> "▲ +$delta from last ${range.label}"
                                else -> "▼ $delta from last ${range.label}"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                delta == null -> palette.inkSecondary
                                delta >= 0 -> palette.mintInk
                                else -> palette.peachInk
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Smooth cubic bezier sparkline + glowing endpoint
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val pts = if (sparkPoints.size >= 2) sparkPoints else listOf(0f, 0f)
                        val w = size.width
                        val h = size.height
                        val padY = 10.dp.toPx()
                        val usableH = (h - padY * 2f).coerceAtLeast(10f)
                        val coords = pts.mapIndexed { idx, v ->
                            val x = w * (idx.toFloat() / (pts.size - 1))
                            val y = h - padY - v.coerceIn(0f, 1f) * usableH
                            Offset(x, y)
                        }
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val cur = coords[i]
                                val midX = (prev.x + cur.x) * 0.5f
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
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.accent.copy(alpha = 0.24f), palette.accent.copy(alpha = 0f)),
                                startY = 0f,
                                endY = h
                            )
                        )
                        drawPath(
                            path = linePath,
                            brush = Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep)),
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val last = coords.last()
                        drawCircle(palette.accent.copy(alpha = 0.22f), radius = 8.dp.toPx(), center = last)
                        drawCircle(palette.accent, radius = 4.dp.toPx(), center = last)
                    }
                }
            }
        }

        // 3 Stat Chips (Current Streak | Best Streak | Consistency)
        item {
            val phase4Actions = LocalPhase4Actions.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuraStatPillCard(
                    icon = Icons.Outlined.LocalFireDepartment,
                    iconTint = Color(0xFFF97316),
                    value = "${bestStreak}d",
                    label = "Current Streak",
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.CheckCircle,
                    iconTint = palette.mintInk,
                    value = "${bestAllTimeStreak}d",
                    label = "Best Streak",
                    onClick = { phase4Actions?.openStreakDetails?.invoke() },
                    modifier = Modifier.weight(1f)
                )
                AuraStatPillCard(
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = palette.accent,
                    value = currentRate?.let { "${it}%" } ?: "—",
                    label = "Consistency",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Concise Habit Breakdown
        if (activeHabits.isNotEmpty()) {
            item(key = "aura_habit_breakdown") {
                AuraCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Habit Breakdown",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary
                        )
                        activeHabits.take(6).forEach { habit ->
                            val hLogs = logsByHabit[habit.id].orEmpty()
                            val hasEnough = ExecutionStatsCalculator.hasSufficientHistory(habit, hLogs, today)
                            val pct = if (hasEnough) {
                                ExecutionStatsCalculator.summarizeRange(listOf(habit), hLogs, periodStart, today, today).ratePercent
                            } else null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHabitDetail(habit.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = habit.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.inkPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.chipInactiveBg)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(((pct ?: 0) / 100f).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep)))
                                    )
                                }
                                Text(
                                    text = pct?.let { "$it%" } ?: "—",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pct != null) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.width(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "aura_vs_past_you") {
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
        item(key = "aura_at_risk_habits") {
            val phase4 = LocalPhase4Actions.current
            `in`.evorez.executing.ui.components.AtRiskHabitsInsightCard(
                habits = activeHabits,
                logs = allLogs,
                dismissedKeys = settings.dismissedRiskHabitKeys,
                onOpenHabitDetail = onOpenHabitDetail,
                onDismissRisk = { key -> phase4?.dismissAtRiskHabit?.invoke(key) }
            )
        }

        // Secondary Insights collapsed under More Insights
        item(key = "aura_more_insights_toggle") {
            AuraCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { moreInsightsExpanded = !moreInsightsExpanded }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "More Insights",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                        color = palette.inkPrimary
                    )
                    Icon(
                        imageVector = if (moreInsightsExpanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (moreInsightsExpanded) {
            // Habit Heatmap · Last 30 Days
            item {
                val dayLabels = remember(firstDayOfWeek) {
                    (0 until 7).map { offset ->
                        firstDayOfWeek.plus(offset.toLong())
                            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
                    }
                }
                AuraCard(cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Habit Heatmap · Last 30 Days",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            heatmapGrid.forEachIndexed { rowIdx, rowVals ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = dayLabels[rowIdx],
                                        fontSize = 11.sp,
                                        color = palette.inkMuted,
                                        modifier = Modifier.width(30.dp)
                                    )
                                    rowVals.forEach { frac ->
                                        val cellColor = when {
                                            frac < 0f -> palette.chipInactiveBg.copy(alpha = 0.45f)
                                            frac == 0f -> palette.chipInactiveBg
                                            frac < 0.4f -> palette.accent.copy(alpha = 0.28f)
                                            frac < 0.75f -> palette.accent.copy(alpha = 0.56f)
                                            else -> palette.accent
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
                        }
                    }
                }
            }

            // Category Performance
            item {
                AuraCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category Performance",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary
                            )
                            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
                        }

                        if (categoryRates.isEmpty()) {
                            Text("Create habits to see category trends.", color = palette.inkSecondary, fontSize = 13.sp)
                        } else {
                            categoryRates.forEach { (cat, sampleHabit, pct) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenHabitDetail(sampleHabit.id) },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = auraIconForHabit(sampleHabit),
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = cat,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.width(72.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.chipInactiveBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((pct / 100f).coerceIn(0.04f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.horizontalGradient(listOf(palette.accentMid, palette.accentDeep))
                                                )
                                        )
                                    }
                                    Text(
                                        text = "$pct%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.inkPrimary,
                                        modifier = Modifier.width(38.dp)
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

@Composable
private fun AuraStatPillCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalAuraColors.current
    AuraCard(
        cornerRadius = 18.dp,
        modifier = if (onClick != null) {
            modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
        } else {
            modifier
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun auraIconForHabit(habit: HabitEntity): ImageVector {
    val k = "${habit.iconKey.lowercase()} ${habit.name.lowercase()} ${habit.category.lowercase()}"
    return auraHabitIcon(k)
}

private fun auraHabitIcon(key: String): ImageVector {
    val k = key.lowercase()
    return when {
        "water" in k || "hydrat" in k || "drink" in k -> Icons.Outlined.WaterDrop
        "read" in k || "book" in k || "study" in k -> Icons.Outlined.AutoStories
        "fit" in k || "gym" in k || "run" in k || "walk" in k || "workout" in k -> Icons.Outlined.FitnessCenter
        "medit" in k || "mind" in k || "breath" in k || "health" in k -> Icons.Outlined.SelfImprovement
        "work" in k || "code" in k || "deep" in k -> Icons.Outlined.WorkOutline
        else -> Icons.Outlined.Bolt
    }
}

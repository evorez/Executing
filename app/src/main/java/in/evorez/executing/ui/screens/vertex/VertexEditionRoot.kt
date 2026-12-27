package `in`.evorez.executing.ui.screens.vertex

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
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
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.rememberCurrentLocalDate
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.rememberNotificationPermissionController
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardSection
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetGallerySheet
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetInstance
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetPlacement
import `in`.evorez.executing.ui.navigation.EditionFloatingPillShell
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import java.time.LocalDate

internal enum class VertexSettingsSubScreen {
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
internal fun VertexWidgetSlot(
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

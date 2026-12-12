package `in`.evorez.executing.ui.navigation

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.LocalExecutingSafeInsets
import `in`.evorez.executing.ui.components.SafeAreaInsets
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.screens.habits.HabitDetailScreen
import `in`.evorez.executing.ui.screens.habits.HabitEditorSheet
import `in`.evorez.executing.ui.screens.habits.HabitsScreen
import `in`.evorez.executing.ui.screens.habits.NumericHabitLogDialog
import `in`.evorez.executing.ui.screens.habits.RoutinesScreen
import `in`.evorez.executing.ui.screens.home.HomeScreen
import `in`.evorez.executing.ui.screens.journal.DailyDebriefScreen
import `in`.evorez.executing.ui.screens.journal.JournalScreen
import `in`.evorez.executing.ui.screens.onboarding.OnboardingScreen
import `in`.evorez.executing.ui.screens.planner.CalendarScreen
import `in`.evorez.executing.ui.screens.planner.GoalDetailScreen
import `in`.evorez.executing.ui.screens.planner.GoalsScreen
import `in`.evorez.executing.ui.screens.planner.PlannerScreen
import `in`.evorez.executing.ui.screens.settings.AboutScreen
import `in`.evorez.executing.ui.screens.settings.AppearanceStudioScreen
import `in`.evorez.executing.ui.screens.settings.BackupRestoreScreen
import `in`.evorez.executing.ui.screens.settings.FontStudioScreen
import `in`.evorez.executing.ui.screens.settings.LicensesScreen
import `in`.evorez.executing.ui.screens.settings.NotificationsSettingsScreen
import `in`.evorez.executing.ui.screens.settings.PrivacySecurityScreen
import `in`.evorez.executing.ui.screens.settings.SettingsScreen
import `in`.evorez.executing.ui.screens.stats.StatsScreen
import `in`.evorez.executing.ui.screens.stats.WeeklyReviewScreen
import `in`.evorez.executing.ui.screens.templates.TemplatesScreen
import `in`.evorez.executing.ui.screens.trackers.TrackersScreen
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ExecutingAppShell(
    viewModel: ExecutingViewModel,
    initialDeepLinkRoute: String? = null
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val archivedHabits by viewModel.archivedHabits.collectAsStateWithLifecycle()
    val allHabits by viewModel.allHabits.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val allBlocks by viewModel.allBlocks.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val trackerLogs by viewModel.trackerLogs.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val customTemplates by viewModel.customTemplates.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val undoState by viewModel.undoState.collectAsStateWithLifecycle()

    val colors = ExecutingTheme.colors
    val composeDensity = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current
    val topCutoutPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues()
    val bottomBarPadding = WindowInsets.navigationBars.asPaddingValues()
    val safeInsets = SafeAreaInsets(
        top = topCutoutPadding.calculateTopPadding(),
        bottom = bottomBarPadding.calculateBottomPadding(),
        start = topCutoutPadding.calculateLeftPadding(layoutDir),
        end = topCutoutPadding.calculateRightPadding(layoutDir)
    )
    val navBarBottomInsetPx = WindowInsets.navigationBars.getBottom(composeDensity)

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val parentComposition = rememberCompositionContext()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(undoState) {
        if (undoState != null) {
            delay(4_000L)
            viewModel.dismissUndo()
        }
    }

    LaunchedEffect(initialDeepLinkRoute, settings.onboardingCompleted) {
        if (settings.onboardingCompleted && initialDeepLinkRoute == "focus") {
            navController.navigate(Routes.FOCUS)
        }
    }

    var showQuickHabitSheet by remember { mutableStateOf(false) }
    var showQuickTaskDialog by remember { mutableStateOf(false) }
    var quickNumericHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val primaryTabRoutes = remember { PrimaryTab.entries.map { it.route }.toSet() }
    val showBottomBar = settings.onboardingCompleted && currentRoute in primaryTabRoutes
    val selectedTab = PrimaryTab.entries.firstOrNull { it.route == currentRoute } ?: PrimaryTab.HOME

    // NAV-03: Scroll-aware navbar visibility state (never unmounts or resets lens position)
    var isNavVisible by remember { mutableStateOf(true) }
    var isNavInteracting by remember { mutableStateOf(false) }
    val scrollAccum = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedTab, settings.autoHideNavOnScroll, showBottomBar) {
        isNavVisible = true
        scrollAccum.floatValue = 0f
    }

    fun navigateToPrimaryTab(tab: PrimaryTab) {
        isNavVisible = true
        scrollAccum.floatValue = 0f
        if (tab == PrimaryTab.HOME) {
            val popped = navController.popBackStack(PrimaryTab.HOME.route, inclusive = false)
            if (!popped) {
                navController.navigate(PrimaryTab.HOME.route) {
                    launchSingleTop = true
                }
            }
        } else {
            navController.navigate(tab.route) {
                popUpTo(PrimaryTab.HOME.route) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val safeInsetsState = rememberUpdatedState(safeInsets)
    val settingsState = rememberUpdatedState(settings)
    val activeHabitsState = rememberUpdatedState(activeHabits)
    val archivedHabitsState = rememberUpdatedState(archivedHabits)
    val allHabitsState = rememberUpdatedState(allHabits)
    val allLogsState = rememberUpdatedState(allLogs)
    val routinesState = rememberUpdatedState(routines)
    val goalsState = rememberUpdatedState(goals)
    val allTasksState = rememberUpdatedState(allTasks)
    val allBlocksState = rememberUpdatedState(allBlocks)
    val journalEntriesState = rememberUpdatedState(journalEntries)
    val trackersState = rememberUpdatedState(trackers)
    val trackerLogsState = rememberUpdatedState(trackerLogs)
    val focusSessionsState = rememberUpdatedState(focusSessions)
    val customTemplatesState = rememberUpdatedState(customTemplates)
    val reviewsState = rememberUpdatedState(reviews)
    val undoStateState = rememberUpdatedState(undoState)
    val showBottomBarState = rememberUpdatedState(showBottomBar)
    val isNavVisibleState = rememberUpdatedState(isNavVisible)
    val isNavInteractingState = rememberUpdatedState(isNavInteracting)
    val selectedTabState = rememberUpdatedState(selectedTab)
    val colorsState = rememberUpdatedState(colors)

    val viewRefs = remember {
        object {
            var backdropSource: BackdropSourceLayout? = null
            var liquidGlass: LiquidGlassView? = null
            var haloView: NavOuterHaloView? = null
            var navBarBottomInsetPx: Int = 0
            var lastIsDark: Boolean? = null
            var lastAccentArgb: Int? = null
            var lastShowBottomBar: Boolean? = null
            var lastNavVisible: Boolean? = null
            var lastShowLabels: Boolean? = null
        }
    }

    val navMotionInterpolator = remember { PathInterpolator(0.22f, 1f, 0.36f, 1f) }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val density = ctx.resources.displayMetrics.density
            val horizMarginPx = (18f * density).roundToInt()
            val maxWidthPx = (500f * density).roundToInt()
            val vertMarginPx = (10f * density).roundToInt()
            val haloPadPx = (12f * density).roundToInt()

            val rootFrame = FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                clipChildren = false
                clipToPadding = false
            }

            // 1. BackdropSourceLayout wraps ALL scrollable screen content (never contains LiquidGlassView)
            val backdropSource = BackdropSourceLayout(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val contentComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    val liveSettings = settingsState.value
                    val liveColors = colorsState.value
                    val liveSafeInsets = safeInsetsState.value
                    val liveActiveHabits = activeHabitsState.value
                    val liveArchivedHabits = archivedHabitsState.value
                    val liveAllHabits = allHabitsState.value
                    val liveAllLogs = allLogsState.value
                    val liveRoutines = routinesState.value
                    val liveGoals = goalsState.value
                    val liveAllTasks = allTasksState.value
                    val liveAllBlocks = allBlocksState.value
                    val liveJournalEntries = journalEntriesState.value
                    val liveTrackers = trackersState.value
                    val liveTrackerLogs = trackerLogsState.value
                    val liveFocusSessions = focusSessionsState.value
                    val liveCustomTemplates = customTemplatesState.value
                    val liveReviews = reviewsState.value
                    val liveUndoState = undoStateState.value
                    val liveShowBottomBar = showBottomBarState.value
                    val liveNavVisible = isNavVisibleState.value
                    val startDest = if (liveSettings.onboardingCompleted) PrimaryTab.HOME.route else Routes.ONBOARDING

                    val hideThresholdPx = with(LocalDensity.current) { 42.dp.toPx() }
                    val showThresholdPx = with(LocalDensity.current) { 24.dp.toPx() }

                    val navScrollConnection = remember(hideThresholdPx, showThresholdPx) {
                        object : NestedScrollConnection {
                            private fun handleVerticalDelta(dy: Float, dx: Float) {
                                if (!settingsState.value.autoHideNavOnScroll || !showBottomBarState.value) return
                                if (isNavInteractingState.value) return
                                // Ignore horizontal gestures (Daily Grid, LazyRow, Sliders)
                                if (abs(dy) <= abs(dx) || abs(dy) < 0.5f) return

                                val prev = scrollAccum.floatValue
                                // Reset accumulator when scroll direction flips cleanly
                                val next = if ((prev > 0f && dy < 0f) || (prev < 0f && dy > 0f)) {
                                    dy
                                } else {
                                    (prev + dy).coerceIn(-hideThresholdPx * 2f, showThresholdPx * 2f)
                                }
                                scrollAccum.floatValue = next

                                if (next <= -hideThresholdPx && isNavVisible) {
                                    isNavVisible = false
                                } else if (next >= showThresholdPx && !isNavVisible) {
                                    isNavVisible = true
                                }
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource
                            ): Offset {
                                if (source == NestedScrollSource.UserInput) {
                                    handleVerticalDelta(consumed.y, consumed.x)
                                }
                                return Offset.Zero
                            }
                        }
                    }

                    CompositionLocalProvider(LocalExecutingSafeInsets provides liveSafeInsets) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(liveColors.background)
                                .nestedScroll(navScrollConnection)
                        ) {
                            val enterDur = if (liveSettings.reducedMotion) 0 else 220
                            val exitDur = if (liveSettings.reducedMotion) 0 else 160

                            NavHost(
                                navController = navController,
                                startDestination = startDest,
                                enterTransition = {
                                    if (liveSettings.reducedMotion) {
                                        fadeIn(tween(0))
                                    } else {
                                        fadeIn(tween(enterDur, easing = ExecutingMotion.StandardEasing)) +
                                            scaleIn(
                                                initialScale = 0.978f,
                                                animationSpec = tween(enterDur, easing = ExecutingMotion.StandardEasing)
                                            )
                                    }
                                },
                                exitTransition = {
                                    if (liveSettings.reducedMotion) {
                                        fadeOut(tween(0))
                                    } else {
                                        fadeOut(tween(exitDur, easing = ExecutingMotion.FastOutEasing)) +
                                            scaleOut(
                                                targetScale = 0.986f,
                                                animationSpec = tween(exitDur, easing = ExecutingMotion.FastOutEasing)
                                            )
                                    }
                                },
                                popEnterTransition = {
                                    if (liveSettings.reducedMotion) {
                                        fadeIn(tween(0))
                                    } else {
                                        fadeIn(tween(enterDur, easing = ExecutingMotion.StandardEasing)) +
                                            scaleIn(
                                                initialScale = 0.982f,
                                                animationSpec = tween(enterDur, easing = ExecutingMotion.StandardEasing)
                                            )
                                    }
                                },
                                popExitTransition = {
                                    if (liveSettings.reducedMotion) {
                                        fadeOut(tween(0))
                                    } else {
                                        fadeOut(tween(exitDur, easing = ExecutingMotion.FastOutEasing)) +
                                            scaleOut(
                                                targetScale = 0.975f,
                                                animationSpec = tween(exitDur, easing = ExecutingMotion.FastOutEasing)
                                            )
                                    }
                                }
                            ) {
                                composable(Routes.ONBOARDING) {
                                    OnboardingScreen(
                                        currentBase = liveSettings.baseAppearance,
                                        currentAccent = liveSettings.accentPalette,
                                        onPreviewAppearance = { base, accent ->
                                            viewModel.updateSettings { it.copy(baseAppearance = base, accentPalette = accent) }
                                        },
                                        onComplete = { base, accent, tpl, firstHabit ->
                                            viewModel.completeOnboarding(base, accent, tpl, firstHabit)
                                            navController.navigate(PrimaryTab.HOME.route) {
                                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                                            }
                                        },
                                        onSkip = {
                                            viewModel.updateSettings { it.copy(onboardingCompleted = true) }
                                            navController.navigate(PrimaryTab.HOME.route) {
                                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                                            }
                                        }
                                    )
                                }

                                composable(PrimaryTab.HOME.route) {
                                    HomeScreen(
                                        settings = liveSettings,
                                        activeHabits = liveActiveHabits,
                                        allLogs = liveAllLogs,
                                        goals = liveGoals,
                                        allTasks = liveAllTasks,
                                        allBlocks = liveAllBlocks,
                                        trackers = liveTrackers,
                                        trackerLogs = liveTrackerLogs,
                                        reviews = liveReviews,
                                        onToggleHabit = { viewModel.toggleHabit(it) },
                                        onLogHabitDelta = { h, delta ->
                                            val todayIso = LocalDate.now().toString()
                                            val cur = liveAllLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }?.recordedValue ?: 0.0
                                            viewModel.logHabitValue(h, todayIso, cur + delta)
                                        },
                                        onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                        onOpenHabitCreator = { showQuickHabitSheet = true },
                                        onOpenHabitNumericLog = { quickNumericHabit = it },
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onOpenQuickTaskCreator = { showQuickTaskDialog = true },
                                        onOpenPlanner = { navigateToPrimaryTab(PrimaryTab.PLANNER) },
                                        onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                        onOpenDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                                        onOpenStats = { navigateToPrimaryTab(PrimaryTab.STATS) },
                                        onOpenGoals = { navController.navigate(Routes.GOALS) },
                                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                        onLogMood = { level ->
                                            val moodTracker = liveTrackers.firstOrNull { it.key == "mood" }
                                            if (moodTracker != null) {
                                                viewModel.logTrackerValue(moodTracker.id, LocalDate.now().toString(), level.toDouble())
                                            }
                                        },
                                        onUpdateSettings = { viewModel.updateSettings(it) }
                                    )
                                }

                                composable(PrimaryTab.HABITS.route) {
                                    HabitsScreen(
                                        activeHabits = liveActiveHabits,
                                        archivedHabits = liveArchivedHabits,
                                        allLogs = liveAllLogs,
                                        goals = liveGoals,
                                        onToggleHabit = { viewModel.toggleHabit(it) },
                                        onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                        onLogHabitValue = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                        onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                        onSaveHabit = { viewModel.saveHabit(it) },
                                        onDuplicateHabit = { viewModel.duplicateHabit(it) },
                                        onArchiveHabit = { id, arch -> viewModel.setHabitArchived(id, arch) },
                                        onDeleteHabit = { viewModel.deleteHabit(it) },
                                        onReorderHabits = { viewModel.reorderHabits(it) },
                                        onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                        onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                        onOpenTemplates = { navController.navigate(Routes.TEMPLATES) }
                                    )
                                }

                                composable(PrimaryTab.PLANNER.route) {
                                    PlannerScreen(
                                        allTasks = liveAllTasks,
                                        allBlocks = liveAllBlocks,
                                        activeHabits = liveActiveHabits,
                                        goals = liveGoals,
                                        customTemplates = liveCustomTemplates,
                                        onSaveTask = { viewModel.saveTask(it) },
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onDeleteTask = { viewModel.deleteTask(it) },
                                        onRolloverTasks = { ids, target -> viewModel.rolloverTasks(ids, target) },
                                        onSaveBlock = { viewModel.savePlannerBlock(it) },
                                        onDeleteBlock = { viewModel.deletePlannerBlock(it) },
                                        onApplyTemplateDay = { tpl, dateIso ->
                                            tpl.timeBlocks.forEach { b ->
                                                viewModel.savePlannerBlock(
                                                    PlannerBlockEntity(
                                                        title = b.title,
                                                        category = b.category,
                                                        dateIso = dateIso,
                                                        startMinutes = b.startMinutes,
                                                        endMinutes = b.endMinutes
                                                    )
                                                )
                                            }
                                        },
                                        onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                                        onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) },
                                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                                        onOpenGoals = { navController.navigate(Routes.GOALS) },
                                        onOpenJournal = { navController.navigate(Routes.JOURNAL) }
                                    )
                                }

                                composable(PrimaryTab.STATS.route) {
                                    StatsScreen(
                                        settings = liveSettings,
                                        activeHabits = liveActiveHabits,
                                        allHabits = liveAllHabits,
                                        allLogs = liveAllLogs,
                                        routines = liveRoutines,
                                        goals = liveGoals,
                                        allTasks = liveAllTasks,
                                        journalEntries = liveJournalEntries,
                                        trackers = liveTrackers,
                                        trackerLogs = liveTrackerLogs,
                                        focusSessions = liveFocusSessions,
                                        onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                        onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                        onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                        onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                        onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                        onUpdateScoreWeights = { w -> viewModel.updateSettings { it.copy(scoreWeights = w) } }
                                    )
                                }

                                composable(
                                    route = Routes.HABIT_DETAIL,
                                    arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                                ) { entry ->
                                    val habitId = entry.arguments?.getLong("habitId") ?: -1L
                                    val habit = liveAllHabits.firstOrNull { it.id == habitId }
                                    val hLogs = liveAllLogs.filter { it.habitId == habitId }
                                    HabitDetailScreen(
                                        habit = habit,
                                        logs = hLogs,
                                        goals = liveGoals,
                                        onBack = { navController.popBackStack() },
                                        onToggleDate = { h, d -> viewModel.toggleHabit(h, d) },
                                        onLogValueDate = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                        onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                        onSaveHabit = { viewModel.saveHabit(it) },
                                        onArchive = { id, arch -> viewModel.setHabitArchived(id, arch) },
                                        onDelete = { viewModel.deleteHabit(it) }
                                    )
                                }

                                composable(Routes.ROUTINES) {
                                    RoutinesScreen(
                                        routines = liveRoutines,
                                        activeHabits = liveActiveHabits,
                                        allLogs = liveAllLogs,
                                        onBack = { navController.popBackStack() },
                                        onSaveRoutine = { r, ids -> viewModel.saveRoutine(r, ids) },
                                        onDeleteRoutine = { viewModel.deleteRoutine(it) },
                                        onToggleHabit = { viewModel.toggleHabit(it) }
                                    )
                                }

                                composable(Routes.GOALS) {
                                    GoalsScreen(
                                        goals = liveGoals,
                                        habits = liveActiveHabits,
                                        logs = liveAllLogs,
                                        tasks = liveAllTasks,
                                        onBack = { navController.popBackStack() },
                                        onOpenGoalDetail = { id -> navController.navigate(Routes.goalDetail(id)) },
                                        onSaveGoal = { g, milestones -> viewModel.saveGoal(g, milestones) }
                                    )
                                }

                                composable(
                                    route = Routes.GOAL_DETAIL,
                                    arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                                ) { entry ->
                                    val goalId = entry.arguments?.getLong("goalId") ?: -1L
                                    val gwm = liveGoals.firstOrNull { it.goal.id == goalId }
                                    GoalDetailScreen(
                                        goalWithMilestones = gwm,
                                        habits = liveActiveHabits,
                                        logs = liveAllLogs,
                                        tasks = liveAllTasks,
                                        onBack = { navController.popBackStack() },
                                        onSaveGoal = { viewModel.saveGoal(it) },
                                        onAddMilestone = { id, title -> viewModel.addMilestone(id, title) },
                                        onToggleMilestone = { viewModel.toggleMilestone(it) },
                                        onDeleteMilestone = { viewModel.deleteMilestone(it) },
                                        onDeleteGoal = { viewModel.deleteGoal(it) }
                                    )
                                }

                                composable(Routes.CALENDAR) {
                                    CalendarScreen(
                                        habits = liveAllHabits,
                                        logs = liveAllLogs,
                                        tasks = liveAllTasks,
                                        blocks = liveAllBlocks,
                                        journalEntries = liveJournalEntries,
                                        trackers = liveTrackers,
                                        trackerLogs = liveTrackerLogs,
                                        focusSessions = liveFocusSessions,
                                        scoreWeights = liveSettings.scoreWeights,
                                        appLockEnabled = liveSettings.appLockEnabled,
                                        onBack = { navController.popBackStack() },
                                        onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                        onLogHabitValue = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                        onSetHabitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                        onToggleTask = { viewModel.toggleTask(it) },
                                        onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                        onDeleteTrackerLog = { id, d -> viewModel.deleteTrackerLog(id, d) },
                                        onOpenJournal = { navController.navigate(Routes.JOURNAL) }
                                    )
                                }

                                composable(Routes.FOCUS) {
                                    FocusScreen(
                                        settings = liveSettings,
                                        habits = liveActiveHabits,
                                        tasks = liveAllTasks,
                                        goals = liveGoals,
                                        sessions = liveFocusSessions,
                                        onBack = { navController.popBackStack() },
                                        onStartOrResume = { m, p, sec, hId, tId, gId, lbl ->
                                            viewModel.startOrResumeFocus(m, p, sec, hId, tId, gId, lbl)
                                        },
                                        onPause = { viewModel.pauseFocus() },
                                        onFinish = { completed, updateHabit -> viewModel.finishFocusSession(completed, updateHabit) },
                                        onCancel = { viewModel.cancelFocusSession() },
                                        onUpdateSettings = { viewModel.updateSettings(it) }
                                    )
                                }

                                composable(Routes.JOURNAL) {
                                    JournalScreen(
                                        entries = liveJournalEntries,
                                        onBack = { navController.popBackStack() },
                                        onSaveEntryImmediate = { viewModel.saveJournalEntryImmediate(it) },
                                        onDeleteEntry = { viewModel.deleteJournalEntry(it) },
                                        onOpenDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) }
                                    )
                                }

                                composable(Routes.DAILY_DEBRIEF) {
                                    DailyDebriefScreen(
                                        habits = liveActiveHabits,
                                        logs = liveAllLogs,
                                        entries = liveJournalEntries,
                                        onBack = { navController.popBackStack() },
                                        onSaveDebrief = { d, w, s, l, imp, mood, done ->
                                            viewModel.saveDailyDebrief(d, w, s, l, imp, mood, done)
                                        }
                                    )
                                }

                                composable(Routes.TRACKERS) {
                                    TrackersScreen(
                                        trackers = liveTrackers,
                                        trackerLogs = liveTrackerLogs,
                                        onBack = { navController.popBackStack() },
                                        onSetEnabled = { t, e -> viewModel.setTrackerEnabled(t, e) },
                                        onLogValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                        onDeleteLog = { id, d -> viewModel.deleteTrackerLog(id, d) },
                                        onUpdateTarget = { t, target -> viewModel.updateTrackerTarget(t, target) },
                                        onSaveCustomTracker = { viewModel.saveCustomTracker(it) },
                                        onDeleteCustomTracker = { viewModel.deleteCustomTracker(it) }
                                    )
                                }

                                composable(Routes.TEMPLATES) {
                                    TemplatesScreen(
                                        activeHabits = liveActiveHabits,
                                        customTemplates = liveCustomTemplates,
                                        onBack = { navController.popBackStack() },
                                        onImportTemplate = { tpl, h, b, r -> viewModel.importTemplate(tpl, h, b, r) },
                                        onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                                        onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) }
                                    )
                                }

                                composable(Routes.WEEKLY_REVIEW) {
                                    WeeklyReviewScreen(
                                        habits = liveActiveHabits,
                                        logs = liveAllLogs,
                                        tasks = liveAllTasks,
                                        goals = liveGoals,
                                        focusSessions = liveFocusSessions,
                                        existingReviews = liveReviews,
                                        onBack = { navController.popBackStack() },
                                        onSaveReview = { viewModel.saveWeeklyReview(it) },
                                        onExportPng = { viewModel.exportReportPng(it) },
                                        onExportPdf = { viewModel.exportReportPdf(it) }
                                    )
                                }

                                composable(Routes.SETTINGS) {
                                    SettingsScreen(
                                        settings = liveSettings,
                                        onBack = { navController.popBackStack() },
                                        onOpenAppearance = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                        onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                        onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                                        onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                                        onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                        onUpdateSettings = { viewModel.updateSettings(it) }
                                    )
                                }

                                composable(Routes.APPEARANCE_STUDIO) {
                                    AppearanceStudioScreen(
                                        settings = liveSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onResetAppearance = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    baseAppearance = BaseAppearance.AMOLED,
                                                    accentPalette = AccentPalette.CRIMSON,
                                                    cardDensity = CardDensity.COMPACT,
                                                    glassEffectsEnabled = true,
                                                    backgroundIllustrationEnabled = true,
                                                    accentIntensity = 1.0f
                                                )
                                            }
                                        }
                                    )
                                }

                                composable(Routes.FONT_STUDIO) {
                                    FontStudioScreen(
                                        settings = liveSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateSettings = { viewModel.updateSettings(it) },
                                        onResetFonts = {
                                            viewModel.updateSettings {
                                                it.copy(
                                                    fontChoice = FontChoice.DEFAULT,
                                                    fontScaleMultiplier = 1.0f,
                                                    headingFontChoice = FontChoice.DEFAULT,
                                                    headingOnlyCustomFont = false,
                                                    notebookJournalTypography = true
                                                )
                                            }
                                        }
                                    )
                                }

                                composable(Routes.NOTIFICATIONS_SETTINGS) {
                                    NotificationsSettingsScreen(
                                        settings = liveSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateSettings = { viewModel.updateSettings(it) }
                                    )
                                }

                                composable(Routes.BACKUP_RESTORE) {
                                    BackupRestoreScreen(
                                        habitCount = liveAllHabits.size,
                                        logCount = liveAllLogs.size,
                                        journalCount = liveJournalEntries.size,
                                        onBack = { navController.popBackStack() },
                                        onCreateBackupJson = { viewModel.buildBackupJson() },
                                        onCreateCsv = { viewModel.buildCsvExport() },
                                        onValidateBackup = { viewModel.validateBackup(it) },
                                        onRestoreBackup = { viewModel.restoreBackup(it) },
                                        onClearAllData = { viewModel.clearAllData() }
                                    )
                                }

                                composable(Routes.PRIVACY_SECURITY) {
                                    PrivacySecurityScreen(
                                        settings = liveSettings,
                                        onBack = { navController.popBackStack() },
                                        onUpdateSettings = { viewModel.updateSettings(it) }
                                    )
                                }

                                composable(Routes.ABOUT) {
                                    AboutScreen(
                                        onBack = { navController.popBackStack() },
                                        onOpenLicenses = { navController.navigate(Routes.LICENSES) }
                                    )
                                }

                                composable(Routes.LICENSES) {
                                    LicensesScreen(onBack = { navController.popBackStack() })
                                }
                            }

                            // Undo Check-In Pill Bar
                            AnimatedVisibility(
                                visible = liveUndoState != null,
                                enter = fadeIn() + slideInVertically { it / 2 },
                                exit = fadeOut() + slideOutVertically { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        bottom = if (liveShowBottomBar && liveNavVisible) 100.dp else 24.dp,
                                        start = 20.dp,
                                        end = 20.dp
                                    )
                            ) {
                                liveUndoState?.let { u ->
                                    Surface(
                                        shape = RoundedCornerShape(ExecutingRadii.pill),
                                        color = liveColors.surfaceElevated,
                                        border = androidx.compose.foundation.BorderStroke(0.75.dp, liveColors.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "Updated \"${u.habitName}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = liveColors.textPrimary
                                            )
                                            TextButton(onClick = { viewModel.undoLastHabitAction() }) {
                                                Text("UNDO", color = liveColors.accent)
                                            }
                                        }
                                    }
                                }
                            }

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (liveShowBottomBar && liveNavVisible) 96.dp else 16.dp)
                            )
                        }
                    }
                }
            }
            backdropSource.addView(contentComposeView)
            rootFrame.addView(backdropSource)

            // 2. Unclipped outward halo sibling behind LiquidGlassView
            val initialNavHeightDp = if (settingsState.value.showNavLabels) 64f else 54f
            val initialW = minOf(
                (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2).coerceAtLeast(1),
                maxWidthPx
            )
            val initialH = (initialNavHeightDp * density).roundToInt()

            val haloView = NavOuterHaloView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initialW + haloPadPx * 2,
                    initialH + haloPadPx * 2,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    topMargin = (vertMarginPx - haloPadPx).coerceAtLeast(0)
                    bottomMargin = (navBarBottomInsetPx + vertMarginPx - haloPadPx).coerceAtLeast(0)
                }
                updateStyle(colorsState.value.isDark, colorsState.value.accent.toArgb())
                visibility = if (showBottomBarState.value) View.VISIBLE else View.GONE
            }
            rootFrame.addView(haloView)

            // 3. LiquidGlassView floating above BackdropSourceLayout & haloView
            val liquidGlass = LiquidGlassView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initialW,
                    initialH,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    topMargin = vertMarginPx
                    bottomMargin = navBarBottomInsetPx + vertMarginPx
                }
                visibility = if (showBottomBarState.value) View.VISIBLE else View.GONE
            }

            val navComposeView = ComposeView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setParentCompositionContext(parentComposition)
                setContent {
                    ExecutingBottomNavBar(
                        selectedTab = selectedTabState.value,
                        onSelectTab = { navigateToPrimaryTab(it) },
                        useExternalGlassSurface = true,
                        onInteractionChanged = { interacting -> isNavInteracting = interacting }
                    )
                }
            }
            liquidGlass.addView(navComposeView)
            rootFrame.addView(liquidGlass)

            liquidGlass.attachGlass(
                source = backdropSource,
                isDarkTheme = colorsState.value.isDark,
                cornerRadiusDp = 999f,
                blurDp = 22f
            )
            liquidGlass.elevation = (if (colorsState.value.isDark) 16f else 12f) * density

            fun syncGlassBounds() {
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val navHeightDp = if (settingsState.value.showNavLabels) 64f else 54f
                val targetH = (navHeightDp * density).roundToInt()
                val targetBottomMargin = viewRefs.navBarBottomInsetPx + vertMarginPx

                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                if (lp.width != targetW || lp.height != targetH || lp.bottomMargin != targetBottomMargin) {
                    lp.width = targetW
                    lp.height = targetH
                    lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    lp.topMargin = vertMarginPx
                    lp.bottomMargin = targetBottomMargin
                    liquidGlass.layoutParams = lp
                }

                val hLp = haloView.layoutParams as FrameLayout.LayoutParams
                val targetHaloW = targetW + haloPadPx * 2
                val targetHaloH = targetH + haloPadPx * 2
                val targetHaloBottom = (targetBottomMargin - haloPadPx).coerceAtLeast(0)
                if (hLp.width != targetHaloW || hLp.height != targetHaloH || hLp.bottomMargin != targetHaloBottom) {
                    hLp.width = targetHaloW
                    hLp.height = targetHaloH
                    hLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    hLp.bottomMargin = targetHaloBottom
                    haloView.layoutParams = hLp
                }
            }

            rootFrame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                syncGlassBounds()
            }

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.haloView = haloView
            viewRefs.navBarBottomInsetPx = navBarBottomInsetPx
            viewRefs.lastIsDark = colorsState.value.isDark
            viewRefs.lastAccentArgb = colorsState.value.accent.toArgb()
            viewRefs.lastShowBottomBar = showBottomBarState.value
            viewRefs.lastNavVisible = true
            viewRefs.lastShowLabels = settingsState.value.showNavLabels

            rootFrame
        },
        update = { rootFrame ->
            val backdropSource = viewRefs.backdropSource ?: return@AndroidView
            val liquidGlass = viewRefs.liquidGlass ?: return@AndroidView
            val haloView = viewRefs.haloView ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density
            val horizMarginPx = (18f * viewDensity).roundToInt()
            val maxWidthPx = (500f * viewDensity).roundToInt()
            val vertMarginPx = (10f * viewDensity).roundToInt()
            val haloPadPx = (12f * viewDensity).roundToInt()
            val accentArgb = colors.accent.toArgb()

            if (viewRefs.lastIsDark != colors.isDark || viewRefs.lastAccentArgb != accentArgb) {
                viewRefs.lastIsDark = colors.isDark
                viewRefs.lastAccentArgb = accentArgb
                liquidGlass.attachGlass(
                    source = backdropSource,
                    isDarkTheme = colors.isDark,
                    cornerRadiusDp = 999f,
                    blurDp = 22f
                )
                liquidGlass.elevation = (if (colors.isDark) 16f else 12f) * viewDensity
                haloView.updateStyle(colors.isDark, accentArgb)
            }

            if (viewRefs.lastShowLabels != settings.showNavLabels || viewRefs.navBarBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastShowLabels = settings.showNavLabels
                viewRefs.navBarBottomInsetPx = navBarBottomInsetPx
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (rootFrame.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val navHeightDp = if (settings.showNavLabels) 64f else 54f
                val targetH = (navHeightDp * viewDensity).roundToInt()
                val targetBottom = navBarBottomInsetPx + vertMarginPx

                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                lp.width = targetW
                lp.height = targetH
                lp.bottomMargin = targetBottom
                liquidGlass.layoutParams = lp

                val hLp = haloView.layoutParams as FrameLayout.LayoutParams
                hLp.width = targetW + haloPadPx * 2
                hLp.height = targetH + haloPadPx * 2
                hLp.bottomMargin = (targetBottom - haloPadPx).coerceAtLeast(0)
                haloView.layoutParams = hLp
            }

            if (viewRefs.lastShowBottomBar != showBottomBar) {
                viewRefs.lastShowBottomBar = showBottomBar
                val vis = if (showBottomBar) View.VISIBLE else View.GONE
                haloView.visibility = vis
                liquidGlass.visibility = vis
                if (showBottomBar) {
                    backdropSource.invalidate()
                    haloView.invalidate()
                    liquidGlass.invalidate()
                }
            }

            val effectiveVisible = showBottomBar && (isNavVisible || !settings.autoHideNavOnScroll)
            if (viewRefs.lastNavVisible != effectiveVisible) {
                viewRefs.lastNavVisible = effectiveVisible
                val hideOffsetPx = (112f * viewDensity) + navBarBottomInsetPx
                val targetTranslation = if (effectiveVisible) 0f else hideOffsetPx
                val targetAlpha = if (effectiveVisible) 1f else 0f
                val duration = if (settings.reducedMotion) 0L else 240L

                liquidGlass.animate().cancel()
                haloView.animate().cancel()
                if (duration == 0L) {
                    liquidGlass.translationY = targetTranslation
                    liquidGlass.alpha = targetAlpha
                    haloView.translationY = targetTranslation
                    haloView.alpha = targetAlpha
                } else {
                    liquidGlass.animate()
                        .translationY(targetTranslation)
                        .alpha(targetAlpha)
                        .setDuration(duration)
                        .setInterpolator(navMotionInterpolator)
                        .start()
                    haloView.animate()
                        .translationY(targetTranslation)
                        .alpha(targetAlpha)
                        .setDuration(duration)
                        .setInterpolator(navMotionInterpolator)
                        .start()
                }
            }
        }
    )

    if (showQuickHabitSheet) {
        HabitEditorSheet(
            initial = null,
            goals = goals,
            onDismiss = { showQuickHabitSheet = false },
            onSave = {
                viewModel.saveHabit(it)
                showQuickHabitSheet = false
            }
        )
    }

    if (showQuickTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var top3 by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showQuickTaskDialog = false },
            shape = RoundedCornerShape(ExecutingRadii.lg),
            containerColor = colors.surfaceElevated,
            title = { Text("Quick Task", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("Task title") },
                        singleLine = true,
                        shape = RoundedCornerShape(ExecutingRadii.sm),
                        colors = executingTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Top 3 Priority", color = colors.textPrimary)
                        Switch(checked = top3, onCheckedChange = { top3 = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (taskTitle.isNotBlank()) {
                            viewModel.saveTask(
                                TaskEntity(
                                    title = taskTitle.trim(),
                                    dateIso = LocalDate.now().toString(),
                                    isTopThree = top3
                                )
                            )
                            showQuickTaskDialog = false
                        }
                    },
                    enabled = taskTitle.isNotBlank(),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.textPrimary, contentColor = colors.background)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showQuickTaskDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    quickNumericHabit?.let { habit ->
        val todayIso = LocalDate.now().toString()
        val cur = allLogs.firstOrNull { it.habitId == habit.id && it.dateIso == todayIso }?.recordedValue ?: 0.0
        NumericHabitLogDialog(
            habit = habit,
            currentValue = cur,
            onDismiss = { quickNumericHabit = null },
            onSave = { v ->
                viewModel.logHabitValue(habit, todayIso, v)
                quickNumericHabit = null
            }
        )
    }
}

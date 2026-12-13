package com.evorez.executing.ui.navigation

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.preferences.withResetAppearance
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.AppEdition
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.CardDensity
import com.evorez.executing.domain.model.FontChoice
import com.evorez.executing.domain.model.JournalFontStyle
import com.evorez.executing.domain.model.ScheduleType
import com.evorez.executing.ui.ExecutingViewModel
import com.evorez.executing.ui.components.LocalAllowTaskSharedElements
import com.evorez.executing.ui.components.LocalAnimatedVisibilityScope
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.LocalExecutingSafeInsets
import com.evorez.executing.ui.components.LocalSharedTransitionScope
import com.evorez.executing.ui.components.SafeAreaInsets
import com.evorez.executing.ui.components.TaskEditorSheet
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.screens.focus.FocusScreen
import com.evorez.executing.ui.screens.habits.HabitDetailScreen
import com.evorez.executing.ui.screens.habits.RoutinesScreen
import com.evorez.executing.ui.screens.home.HomeScreen
import com.evorez.executing.ui.screens.journal.DailyDebriefScreen
import com.evorez.executing.ui.screens.journal.JournalScreen
import com.evorez.executing.ui.screens.onboarding.OnboardingScreen
import com.evorez.executing.ui.screens.planner.CalendarScreen
import com.evorez.executing.ui.screens.planner.GoalDetailScreen
import com.evorez.executing.ui.screens.planner.GoalsScreen
import com.evorez.executing.ui.screens.tasks.NumericHabitLogDialog
import com.evorez.executing.ui.screens.tasks.TasksScreen
import com.evorez.executing.ui.screens.templates.TemplatesScreen
import com.evorez.executing.ui.screens.settings.AboutScreen
import com.evorez.executing.ui.screens.settings.AppearanceStudioScreen
import com.evorez.executing.ui.screens.settings.BackupRestoreScreen
import com.evorez.executing.ui.screens.settings.FontStudioScreen
import com.evorez.executing.ui.screens.settings.LicensesScreen
import com.evorez.executing.ui.screens.settings.NotificationsSettingsScreen
import com.evorez.executing.ui.screens.settings.PrivacySecurityScreen
import com.evorez.executing.ui.screens.settings.SettingsScreen
import com.evorez.executing.ui.screens.stats.StatsScreen
import com.evorez.executing.ui.screens.stats.WeeklyReviewScreen
import com.evorez.executing.ui.screens.aurora.AuroraEditionRoot
import com.evorez.executing.ui.screens.glacier.GlacierEditionRoot
import com.evorez.executing.ui.screens.halo.HaloEditionRoot
import com.evorez.executing.ui.screens.lumina.LuminaEditionRoot
import com.evorez.executing.ui.screens.neon.NeonEditionRoot
import com.evorez.executing.ui.screens.nova.NovaEditionRoot
import com.evorez.executing.ui.screens.obsidian.ObsidianEditionRoot
import com.evorez.executing.ui.screens.trackers.TrackersScreen
import com.evorez.executing.ui.screens.vertex.VertexEditionRoot
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SUB_SCREEN_DIM_ALPHA = 0.30f

@Composable
private fun ScreenTransitionContainer(
    scope: AnimatedContentScope,
    entry: NavBackStackEntry,
    activeEntry: NavBackStackEntry?,
    visibleEntries: List<NavBackStackEntry>,
    primaryTabRoutes: Set<String>,
    prevCommittedRoute: String?,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    var hasBeenVisible by rememberSaveable { mutableStateOf(false) }
    val transition = scope.transition

    LaunchedEffect(transition.currentState) {
        if (transition.currentState == EnterExitState.Visible) {
            hasBeenVisible = true
        }
    }

    val activeRoute = activeEntry?.destination?.route
    val isActiveSubScreen = activeRoute != null && activeRoute !in primaryTabRoutes && activeRoute != Routes.ONBOARDING
    val myIndex = visibleEntries.indexOfLast { it.id == entry.id }
    val activeIndex = visibleEntries.indexOfLast { it.id == activeEntry?.id }
    val hasSubScreenAbove = isActiveSubScreen && activeEntry?.id != entry.id &&
        (myIndex < 0 || activeIndex < 0 || myIndex < activeIndex)
    val isReturningFromSubScreen = hasBeenVisible && (
        (activeEntry != null && activeEntry.id != entry.id && isActiveSubScreen) ||
            (prevCommittedRoute != null && prevCommittedRoute !in primaryTabRoutes && prevCommittedRoute != Routes.ONBOARDING)
        )

    val dimAlpha by transition.animateFloat(
        transitionSpec = { ExecutingMotion.iosSlideTween(reduceMotion) },
        label = "subScreenDim"
    ) { state ->
        when (state) {
            EnterExitState.Visible -> 0f
            EnterExitState.PostExit -> if (hasSubScreenAbove) SUB_SCREEN_DIM_ALPHA else 0f
            EnterExitState.PreEnter -> if (isReturningFromSubScreen) SUB_SCREEN_DIM_ALPHA else 0f
        }
    }

    CompositionLocalProvider(LocalAnimatedVisibilityScope provides scope) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    if (dimAlpha > 0.001f) {
                        drawRect(Color.Black.copy(alpha = dimAlpha))
                    }
                }
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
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
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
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
    var quickNumericHabit by remember { mutableStateOf<HabitEntity?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val primaryTabRoutes = remember { PrimaryTab.entries.map { it.route }.toSet() }
    val showBottomBar = settings.onboardingCompleted &&
        currentRoute in primaryTabRoutes &&
        settings.appEdition == AppEdition.CLASSIC
    val selectedTab = PrimaryTab.entries.firstOrNull { it.route == currentRoute } ?: PrimaryTab.HOME

    LaunchedEffect(settings.appEdition, currentRoute) {
        if (settings.appEdition != AppEdition.CLASSIC &&
            (currentRoute == PrimaryTab.TASKS.route || currentRoute == PrimaryTab.STATS.route)
        ) {
            navController.navigate(PrimaryTab.HOME.route) {
                popUpTo(PrimaryTab.HOME.route) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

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
    val reduceMotionState = rememberUpdatedState(reduceMotion)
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
    val resolvedState = rememberUpdatedState(resolved)

    val viewRefs = remember {
        object {
            var backdropSource: BackdropSourceLayout? = null
            var liquidGlass: LiquidGlassView? = null
            var haloView: NavOuterHaloView? = null
            var navBarBottomInsetPx: Int = 0
            var lastIsDark: Boolean? = null
            var lastAccentArgb: Int? = null
            var lastUseGlass: Boolean? = null
            var lastBlurDp: Float? = null
            var lastGlassIntensity: Float? = null
            var lastLiteBgArgb: Int? = null
            var lastLiteBorderArgb: Int? = null
            var lastNavVisible: Boolean? = null
            var lastShowLabels: Boolean? = null
        }
    }

    val navMotionInterpolator = remember { PathInterpolator(0.22f, 1f, 0.36f, 1f) }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val density = ctx.resources.displayMetrics.density
            val horizMarginPx = (EditionNavbarLayout.HorizontalMarginDp.value * density).roundToInt()
            val maxWidthPx = (EditionNavbarLayout.MaxWidthDp.value * density).roundToInt()
            val pillBottomMarginPx = EditionNavbarLayout.pillBottomMarginPx(navBarBottomInsetPx, density)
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
                    val liveReduceMotion = reduceMotionState.value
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

                    val visibleEntries by navController.visibleEntries.collectAsStateWithLifecycle()
                    val activeEntry by navController.currentBackStackEntryAsState()
                    val activeRoute = activeEntry?.destination?.route
                    var currentCommittedRoute by remember { mutableStateOf<String?>(null) }
                    var prevCommittedRoute by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(activeRoute) {
                        if (activeRoute != currentCommittedRoute) {
                            prevCommittedRoute = currentCommittedRoute
                            currentCommittedRoute = activeRoute
                        }
                    }
                    val allowTaskSharedElements =
                        activeRoute == Routes.HABIT_DETAIL || prevCommittedRoute == Routes.HABIT_DETAIL

                    val hasBottomOverlay = liveUndoState != null || snackbarHostState.currentSnackbarData != null
                    val dynamicBottomClearance = EditionNavbarLayout.bottomClearanceDp(
                        navBarBottomInsetDp = liveSafeInsets.bottom,
                        showNavLabels = liveSettings.showNavLabels,
                        pillVisible = liveShowBottomBar && liveNavVisible,
                        showNavBar = liveShowBottomBar,
                        hasFab = false
                    ) + (if (hasBottomOverlay) 68.dp else 16.dp)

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

                    SharedTransitionLayout {
                        CompositionLocalProvider(
                            LocalExecutingSafeInsets provides liveSafeInsets,
                            LocalExecutingBottomClearance provides dynamicBottomClearance,
                            LocalSharedTransitionScope provides this,
                            LocalAllowTaskSharedElements provides allowTaskSharedElements
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(liveColors.background)
                                    .nestedScroll(navScrollConnection)
                            ) {
                                fun isTabSwitch(from: String?, to: String?): Boolean =
                                    from != null && to != null && from in primaryTabRoutes && to in primaryTabRoutes

                                fun isOnboardingFlow(from: String?, to: String?): Boolean =
                                    from == Routes.ONBOARDING || to == Routes.ONBOARDING

                                NavHost(
                                    navController = navController,
                                    startDestination = startDest,
                                    enterTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        when {
                                            liveReduceMotion -> EnterTransition.None
                                            isTabSwitch(from, to) || isOnboardingFlow(from, to) ->
                                                fadeIn(
                                                    tween(
                                                        durationMillis = ExecutingMotion.TabFadeDurationMs,
                                                        easing = ExecutingMotion.StandardEasing
                                                    )
                                                )
                                            else ->
                                                slideInHorizontally(
                                                    animationSpec = ExecutingMotion.iosSlideTween(false)
                                                ) { fullWidth -> fullWidth }
                                        }
                                    },
                                    exitTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        when {
                                            liveReduceMotion -> ExitTransition.None
                                            isTabSwitch(from, to) || isOnboardingFlow(from, to) ->
                                                fadeOut(
                                                    tween(
                                                        durationMillis = ExecutingMotion.TabFadeDurationMs,
                                                        easing = ExecutingMotion.FastOutEasing
                                                    )
                                                )
                                            else ->
                                                slideOutHorizontally(
                                                    animationSpec = ExecutingMotion.iosSlideTween(false)
                                                ) { fullWidth -> -(fullWidth * 0.30f).roundToInt() }
                                        }
                                    },
                                    popEnterTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        when {
                                            liveReduceMotion -> EnterTransition.None
                                            isTabSwitch(from, to) || isOnboardingFlow(from, to) ->
                                                fadeIn(
                                                    tween(
                                                        durationMillis = ExecutingMotion.TabFadeDurationMs,
                                                        easing = ExecutingMotion.StandardEasing
                                                    )
                                                )
                                            else ->
                                                slideInHorizontally(
                                                    animationSpec = ExecutingMotion.iosSlideTween(false)
                                                ) { fullWidth -> -(fullWidth * 0.30f).roundToInt() }
                                        }
                                    },
                                    popExitTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        when {
                                            liveReduceMotion -> ExitTransition.None
                                            isTabSwitch(from, to) || isOnboardingFlow(from, to) ->
                                                fadeOut(
                                                    tween(
                                                        durationMillis = ExecutingMotion.TabFadeDurationMs,
                                                        easing = ExecutingMotion.FastOutEasing
                                                    )
                                                )
                                            else ->
                                                slideOutHorizontally(
                                                    animationSpec = ExecutingMotion.iosSlideTween(false)
                                                ) { fullWidth -> fullWidth }
                                        }
                                    }
                                ) {
                                composable(Routes.ONBOARDING) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(PrimaryTab.HOME.route) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        when (liveSettings.appEdition) {
                                            AppEdition.AURORA -> AuroraEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.VERTEX -> VertexEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) }
                                            )

                                            AppEdition.OBSIDIAN -> ObsidianEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.NEON -> NeonEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.LUMINA -> LuminaEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onStartOrResumeFocus = { mode, phase, sec, hid, label ->
                                                    viewModel.startOrResumeFocus(mode, phase, sec, hid, null, null, label)
                                                },
                                                onPauseFocus = { viewModel.pauseFocus() },
                                                onFinishFocus = { completed, updateHabit ->
                                                    viewModel.finishFocusSession(completed, updateHabit)
                                                },
                                                onCancelFocus = { viewModel.cancelFocusSession() },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.HALO -> HaloEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onOpenGoalDetail = { id -> navController.navigate(Routes.goalDetail(id)) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenDailyDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                                                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.NOVA -> NovaEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onOpenGoalDetail = { id -> navController.navigate(Routes.goalDetail(id)) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenDailyDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                                                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.GLACIER -> GlacierEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                archivedHabits = liveArchivedHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { quickNumericHabit = it },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenDailyDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                                                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                                onOpenExecutionScore = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )

                                            AppEdition.CLASSIC -> HomeScreen(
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
                                                onToggleTopThree = { viewModel.toggleHabitTopThree(it) },
                                                onLogHabitDelta = { h, delta ->
                                                    val todayIso = LocalDate.now().toString()
                                                    val cur = liveAllLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }?.recordedValue ?: 0.0
                                                    viewModel.logHabitValue(h, todayIso, cur + delta)
                                                },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onOpenHabitCreator = { showQuickHabitSheet = true },
                                                onOpenHabitNumericLog = { quickNumericHabit = it },
                                                onOpenTasks = { navigateToPrimaryTab(PrimaryTab.TASKS) },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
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
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) }
                                            )
                                        }
                                    }
                                }

                                composable(PrimaryTab.TASKS.route) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        TasksScreen(
                                            activeHabits = liveActiveHabits,
                                            archivedHabits = liveArchivedHabits,
                                            allLogs = liveAllLogs,
                                            goals = liveGoals,
                                            customTemplates = liveCustomTemplates,
                                            deletedBuiltInTemplateIds = liveSettings.deletedBuiltInTemplateIds,
                                            onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                            onLogHabitValue = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                            onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                            onSaveTask = { viewModel.saveHabit(it) },
                                            onDuplicateHabit = { viewModel.duplicateHabit(it) },
                                            onToggleTopThree = { viewModel.toggleHabitTopThree(it) },
                                            onArchiveHabit = { id, arch -> viewModel.setHabitArchived(id, arch) },
                                            onDeleteTask = { viewModel.deleteHabit(it) },
                                            onReorderHabits = { viewModel.reorderHabits(it) },
                                            onRolloverTasks = { ids, target -> viewModel.rolloverOnceTasks(ids, target) },
                                            onApplyTemplateDay = { tpl, dateIso ->
                                                viewModel.applyTemplateDay(tpl, dateIso)
                                            },
                                            onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                                            onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) },
                                            onDeleteBuiltInTemplate = { id ->
                                                viewModel.updateSettings { s ->
                                                    s.copy(deletedBuiltInTemplateIds = s.deletedBuiltInTemplateIds + id)
                                                }
                                            },
                                            onRestoreDefaultTemplates = {
                                                viewModel.updateSettings { s ->
                                                    s.copy(deletedBuiltInTemplateIds = emptySet())
                                                }
                                            },
                                            onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                            onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                            onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                            onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                                            onOpenGoals = { navController.navigate(Routes.GOALS) },
                                            onOpenJournal = { navController.navigate(Routes.JOURNAL) }
                                        )
                                    }
                                }

                                composable(PrimaryTab.STATS.route) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(
                                    route = Routes.HABIT_DETAIL,
                                    arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                                ) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.ROUTINES) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.GOALS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(
                                    route = Routes.GOAL_DETAIL,
                                    arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                                ) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.CALENDAR) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        CalendarScreen(
                                            habits = liveAllHabits,
                                            logs = liveAllLogs,
                                            tasks = liveAllTasks,
                                            blocks = liveAllBlocks,
                                            journalEntries = liveJournalEntries,
                                            trackers = liveTrackers,
                                            trackerLogs = liveTrackerLogs,
                                            focusSessions = liveFocusSessions,
                                            goals = liveGoals,
                                            scoreWeights = liveSettings.scoreWeights,
                                            appLockEnabled = liveSettings.appLockEnabled,
                                            onBack = { navController.popBackStack() },
                                            onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                            onLogHabitValue = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                            onSetHabitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                            onToggleTask = { viewModel.toggleTask(it) },
                                            onSaveTask = { viewModel.saveHabit(it) },
                                            onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                            onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                            onDeleteTrackerLog = { id, d -> viewModel.deleteTrackerLog(id, d) },
                                            onOpenJournal = { navController.navigate(Routes.JOURNAL) }
                                        )
                                    }
                                }

                                composable(Routes.FOCUS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.JOURNAL) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        JournalScreen(
                                            entries = liveJournalEntries,
                                            onBack = { navController.popBackStack() },
                                            onSaveEntryImmediate = { viewModel.saveJournalEntryImmediate(it) },
                                            onDeleteEntry = { viewModel.deleteJournalEntry(it) },
                                            onOpenDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                                            onUpdateJournalFont = { font ->
                                                viewModel.updateSettings { s -> s.copy(journalFont = font) }
                                            }
                                        )
                                    }
                                }

                                composable(Routes.DAILY_DEBRIEF) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.TRACKERS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.TEMPLATES) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        TemplatesScreen(
                                            activeHabits = liveActiveHabits,
                                            customTemplates = liveCustomTemplates,
                                            deletedBuiltInIds = liveSettings.deletedBuiltInTemplateIds,
                                            onBack = { navController.popBackStack() },
                                            onImportTemplate = { tpl, h, b, r -> viewModel.importTemplate(tpl, h, b, r) },
                                            onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                                            onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) },
                                            onDeleteBuiltInTemplate = { id ->
                                                viewModel.updateSettings { s ->
                                                    s.copy(deletedBuiltInTemplateIds = s.deletedBuiltInTemplateIds + id)
                                                }
                                            },
                                            onRestoreDefaultTemplates = {
                                                viewModel.updateSettings { s ->
                                                    s.copy(deletedBuiltInTemplateIds = emptySet())
                                                }
                                            }
                                        )
                                    }
                                }

                                composable(Routes.WEEKLY_REVIEW) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.SETTINGS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.APPEARANCE_STUDIO) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        AppearanceStudioScreen(
                                            settings = liveSettings,
                                            onBack = { navController.popBackStack() },
                                            onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            onResetAppearance = {
                                                viewModel.updateSettings { it.withResetAppearance() }
                                            }
                                        )
                                    }
                                }

                                composable(Routes.FONT_STUDIO) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                                        notebookJournalTypography = true,
                                                        journalFont = JournalFontStyle.DEFAULT
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }

                                composable(Routes.NOTIFICATIONS_SETTINGS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        NotificationsSettingsScreen(
                                            settings = liveSettings,
                                            onBack = { navController.popBackStack() },
                                            onUpdateSettings = { viewModel.updateSettings(it) }
                                        )
                                    }
                                }

                                composable(Routes.BACKUP_RESTORE) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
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
                                }

                                composable(Routes.PRIVACY_SECURITY) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        PrivacySecurityScreen(
                                            settings = liveSettings,
                                            onBack = { navController.popBackStack() },
                                            onUpdateSettings = { viewModel.updateSettings(it) }
                                        )
                                    }
                                }

                                composable(Routes.ABOUT) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        AboutScreen(
                                            onBack = { navController.popBackStack() },
                                            onOpenLicenses = { navController.navigate(Routes.LICENSES) }
                                        )
                                    }
                                }

                                composable(Routes.LICENSES) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        LicensesScreen(onBack = { navController.popBackStack() })
                                    }
                                }
                            }

                            // Undo Check-In Pill Bar (positioned cleanly above raised nav/gesture bar)
                            val overlayBottomPad = liveSafeInsets.bottom +
                                if (liveShowBottomBar && liveNavVisible) {
                                    EditionNavbarLayout.PillBottomMarginDp +
                                        EditionNavbarLayout.pillHeightDp(liveSettings.showNavLabels).dp +
                                        12.dp
                                } else {
                                    16.dp
                                }
                            AnimatedVisibility(
                                visible = liveUndoState != null,
                                enter = if (liveReduceMotion) EnterTransition.None else fadeIn() + slideInVertically { it / 2 },
                                exit = if (liveReduceMotion) ExitTransition.None else fadeOut() + slideOutVertically { it / 2 },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(
                                        bottom = overlayBottomPad,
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
                                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Updated \"${u.habitName}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = liveColors.textPrimary,
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            TextButton(onClick = { viewModel.undoLastHabitAction() }) {
                                                Text("UNDO", color = liveColors.accent)
                                            }
                                            IconButton(
                                                onClick = { viewModel.dismissUndo() },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Dismiss",
                                                    tint = liveColors.textTertiary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = overlayBottomPad)
                            )
                        }
                    }
                    }
                }
            }
            backdropSource.addView(contentComposeView)
            rootFrame.addView(backdropSource)

            // 2. Unclipped outward halo sibling behind LiquidGlassView
            val initialNavHeightDp = EditionNavbarLayout.pillHeightDp(settingsState.value.showNavLabels)
            val initialW = minOf(
                (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2).coerceAtLeast(1),
                maxWidthPx
            )
            val initialH = (initialNavHeightDp * density).roundToInt()
            val initialHideOffsetPx = EditionNavbarLayout.hideOffsetPx(
                navBarBottomInsetPx = navBarBottomInsetPx,
                showNavLabels = settingsState.value.showNavLabels,
                density = density
            )
            val startNavVisible = showBottomBarState.value

            val initResolved = resolvedState.value
            val useGlassInit = !initResolved.liteMode && initResolved.glassEnabled
            val initLiteBg = colorsState.value.surfaceElevated.copy(alpha = 1f).toArgb()
            val initLiteBorder = colorsState.value.border.toArgb()

            val haloView = NavOuterHaloView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initialW + haloPadPx * 2,
                    initialH + haloPadPx * 2,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = (pillBottomMarginPx - haloPadPx).coerceAtLeast(0)
                }
                updateStyle(colorsState.value.isDark, colorsState.value.accent.toArgb())
                visibility = if (startNavVisible && useGlassInit) View.VISIBLE else View.GONE
                alpha = if (startNavVisible) 1f else 0f
                translationY = if (startNavVisible) 0f else initialHideOffsetPx
            }
            rootFrame.addView(haloView)

            // 3. LiquidGlassView floating above BackdropSourceLayout & haloView
            val liquidGlass = LiquidGlassView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initialW,
                    initialH,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = pillBottomMarginPx
                }
                visibility = if (startNavVisible) View.VISIBLE else View.GONE
                alpha = if (startNavVisible) 1f else 0f
                translationY = if (startNavVisible) 0f else initialHideOffsetPx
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

            liquidGlass.elevation = 0f
            if (useGlassInit) {
                liquidGlass.attachGlass(
                    source = backdropSource,
                    isDarkTheme = colorsState.value.isDark,
                    cornerRadiusDp = 999f,
                    blurDp = initResolved.effectiveBlurDp,
                    glassIntensity = initResolved.effectiveGlassIntensity
                )
            } else {
                liquidGlass.attachOpaquePill(
                    fillColor = initLiteBg,
                    borderColor = initLiteBorder,
                    cornerRadiusDp = 999f
                )
            }

            fun syncGlassBounds() {
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (ctx.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val navHeightDp = EditionNavbarLayout.pillHeightDp(settingsState.value.showNavLabels)
                val targetH = (navHeightDp * density).roundToInt()
                val targetBottomMargin = EditionNavbarLayout.pillBottomMarginPx(viewRefs.navBarBottomInsetPx, density)

                val lp = liquidGlass.layoutParams as FrameLayout.LayoutParams
                if (lp.width != targetW || lp.height != targetH || lp.bottomMargin != targetBottomMargin) {
                    lp.width = targetW
                    lp.height = targetH
                    lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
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
            viewRefs.lastUseGlass = useGlassInit
            viewRefs.lastBlurDp = initResolved.effectiveBlurDp
            viewRefs.lastGlassIntensity = initResolved.effectiveGlassIntensity
            viewRefs.lastLiteBgArgb = initLiteBg
            viewRefs.lastLiteBorderArgb = initLiteBorder
            viewRefs.lastNavVisible = startNavVisible
            viewRefs.lastShowLabels = settingsState.value.showNavLabels

            rootFrame
        },
        update = { rootFrame ->
            val backdropSource = viewRefs.backdropSource ?: return@AndroidView
            val liquidGlass = viewRefs.liquidGlass ?: return@AndroidView
            val haloView = viewRefs.haloView ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density
            val horizMarginPx = (EditionNavbarLayout.HorizontalMarginDp.value * viewDensity).roundToInt()
            val maxWidthPx = (EditionNavbarLayout.MaxWidthDp.value * viewDensity).roundToInt()
            val haloPadPx = (12f * viewDensity).roundToInt()
            val accentArgb = colors.accent.toArgb()
            val useGlass = !resolved.liteMode && resolved.glassEnabled
            val liteBgArgb = colors.surfaceElevated.copy(alpha = 1f).toArgb()
            val liteBorderArgb = colors.border.toArgb()
            val effectiveVisible = showBottomBar && (isNavVisible || !settings.autoHideNavOnScroll)

            if (viewRefs.lastIsDark != colors.isDark ||
                viewRefs.lastAccentArgb != accentArgb ||
                viewRefs.lastUseGlass != useGlass ||
                viewRefs.lastBlurDp != resolved.effectiveBlurDp ||
                viewRefs.lastGlassIntensity != resolved.effectiveGlassIntensity ||
                viewRefs.lastLiteBgArgb != liteBgArgb ||
                viewRefs.lastLiteBorderArgb != liteBorderArgb
            ) {
                viewRefs.lastIsDark = colors.isDark
                viewRefs.lastAccentArgb = accentArgb
                viewRefs.lastUseGlass = useGlass
                viewRefs.lastBlurDp = resolved.effectiveBlurDp
                viewRefs.lastGlassIntensity = resolved.effectiveGlassIntensity
                viewRefs.lastLiteBgArgb = liteBgArgb
                viewRefs.lastLiteBorderArgb = liteBorderArgb

                liquidGlass.elevation = 0f
                if (useGlass) {
                    liquidGlass.attachGlass(
                        source = backdropSource,
                        isDarkTheme = colors.isDark,
                        cornerRadiusDp = 999f,
                        blurDp = resolved.effectiveBlurDp,
                        glassIntensity = resolved.effectiveGlassIntensity
                    )
                    haloView.updateStyle(colors.isDark, accentArgb)
                    haloView.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                } else {
                    liquidGlass.attachOpaquePill(
                        fillColor = liteBgArgb,
                        borderColor = liteBorderArgb,
                        cornerRadiusDp = 999f
                    )
                    haloView.visibility = View.GONE
                }
            }

            if (viewRefs.lastShowLabels != settings.showNavLabels || viewRefs.navBarBottomInsetPx != navBarBottomInsetPx) {
                viewRefs.lastShowLabels = settings.showNavLabels
                viewRefs.navBarBottomInsetPx = navBarBottomInsetPx
                val availableW = (rootFrame.width - horizMarginPx * 2)
                    .takeIf { it > 0 }
                    ?: (rootFrame.resources.displayMetrics.widthPixels - horizMarginPx * 2)
                val targetW = minOf(availableW.coerceAtLeast(1), maxWidthPx)
                val navHeightDp = EditionNavbarLayout.pillHeightDp(settings.showNavLabels)
                val targetH = (navHeightDp * viewDensity).roundToInt()
                val targetBottom = EditionNavbarLayout.pillBottomMarginPx(navBarBottomInsetPx, viewDensity)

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

            if (viewRefs.lastNavVisible != effectiveVisible) {
                viewRefs.lastNavVisible = effectiveVisible
                val hideOffsetPx = EditionNavbarLayout.hideOffsetPx(
                    navBarBottomInsetPx = navBarBottomInsetPx,
                    showNavLabels = settings.showNavLabels,
                    density = viewDensity
                )
                val targetTranslation = if (effectiveVisible) 0f else hideOffsetPx
                val targetAlpha = if (effectiveVisible) 1f else 0f
                val duration = if (reduceMotion) 0L else if (effectiveVisible) 240L else 220L

                liquidGlass.animate().cancel()
                haloView.animate().cancel()

                if (duration == 0L) {
                    liquidGlass.translationY = targetTranslation
                    liquidGlass.alpha = targetAlpha
                    haloView.translationY = targetTranslation
                    haloView.alpha = targetAlpha
                    liquidGlass.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                    haloView.visibility = if (effectiveVisible && useGlass) View.VISIBLE else View.GONE
                    if (effectiveVisible && useGlass) {
                        backdropSource.invalidate()
                        haloView.invalidate()
                        liquidGlass.invalidate()
                    }
                } else if (effectiveVisible) {
                    if (liquidGlass.visibility != View.VISIBLE) {
                        liquidGlass.translationY = hideOffsetPx
                        liquidGlass.alpha = 0f
                        liquidGlass.visibility = View.VISIBLE
                    }
                    if (useGlass && haloView.visibility != View.VISIBLE) {
                        haloView.translationY = hideOffsetPx
                        haloView.alpha = 0f
                        haloView.visibility = View.VISIBLE
                    }
                    if (useGlass) {
                        backdropSource.invalidate()
                        haloView.invalidate()
                    }
                    liquidGlass.invalidate()

                    liquidGlass.animate()
                        .translationY(0f)
                        .alpha(1f)
                        .setDuration(duration)
                        .setInterpolator(navMotionInterpolator)
                        .withEndAction(null)
                        .start()
                    if (useGlass) {
                        haloView.animate()
                            .translationY(0f)
                            .alpha(1f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction(null)
                            .start()
                    }
                } else {
                    if (liquidGlass.visibility == View.VISIBLE) {
                        liquidGlass.animate()
                            .translationY(hideOffsetPx)
                            .alpha(0f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction {
                                if (viewRefs.lastNavVisible == false) {
                                    liquidGlass.visibility = View.GONE
                                }
                            }
                            .start()
                    }
                    if (useGlass && haloView.visibility == View.VISIBLE) {
                        haloView.animate()
                            .translationY(hideOffsetPx)
                            .alpha(0f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction {
                                if (viewRefs.lastNavVisible == false) {
                                    haloView.visibility = View.GONE
                                }
                            }
                            .start()
                    } else {
                        haloView.visibility = View.GONE
                    }
                }
            }
        }
    )

    if (showQuickHabitSheet) {
        TaskEditorSheet(
            initial = null,
            goals = goals,
            defaultScheduleType = ScheduleType.DAILY,
            defaultTopThree = false,
            onDismiss = {
                showQuickHabitSheet = false
            },
            onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
            onSave = {
                viewModel.saveHabit(it)
                showQuickHabitSheet = false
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

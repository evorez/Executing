package `in`.evorez.executing.ui.navigation

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import `in`.evorez.executing.widget.HomescreenWidgetsSettingsScreen
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexThemeMode
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.engine.DayClosingEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.SmartNextKind
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.engine.WelcomeBackAction
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.ui.screens.settings.MarkdownExportSheet
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.ui.components.CompletionCelebrationOverlay
import `in`.evorez.executing.ui.components.CompletionCelebrationPolicy
import `in`.evorez.executing.ui.components.DayClosingSheet
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalPhase4Actions
import `in`.evorez.executing.ui.components.Phase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.RankUnlockCelebrationOverlay
import `in`.evorez.executing.ui.components.StreakMilestonePolicy
import `in`.evorez.executing.ui.components.LocalAllowTaskSharedElements
import `in`.evorez.executing.ui.components.LocalAnimatedVisibilityScope
import `in`.evorez.executing.ui.components.LocalDismissSnackbar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.LocalExecutingSafeInsets
import `in`.evorez.executing.ui.components.LocalSharedTransitionScope
import `in`.evorez.executing.ui.components.SafeAreaInsets
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.inbox.QuickCaptureSheet
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteSheet
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.widgets.LocalUniversalWidgetSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetBoardData
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetEditSession
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetLayoutStore
import `in`.evorez.executing.ui.components.widgets.UniversalWidgetSessionOverlay
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.screens.habits.HabitDetailScreen
import `in`.evorez.executing.ui.screens.habits.RoutinesScreen
import `in`.evorez.executing.ui.screens.home.HomeScreen
import `in`.evorez.executing.ui.screens.inbox.InboxScreen
import `in`.evorez.executing.ui.screens.journal.DailyDebriefScreen
import `in`.evorez.executing.ui.screens.journal.JournalScreen
import `in`.evorez.executing.ui.screens.onboarding.OnboardingScreen
import `in`.evorez.executing.ui.screens.planner.CalendarScreen
import `in`.evorez.executing.ui.screens.planner.GoalDetailScreen
import `in`.evorez.executing.ui.screens.planner.GoalsScreen
import `in`.evorez.executing.ui.screens.rewards.PremiumPlansScreen
import `in`.evorez.executing.ui.screens.rewards.RanksAndRewardsScreen
import `in`.evorez.executing.ui.screens.rewards.StreakDetailsScreen
import `in`.evorez.executing.ui.screens.tasks.TasksScreen
import `in`.evorez.executing.ui.screens.templates.TemplatesScreen
import `in`.evorez.executing.ui.screens.timetable.TimetableImportScreen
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
import `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthState
import `in`.evorez.executing.ui.screens.rewards.LocalHomePersonalGrowthState
import `in`.evorez.executing.ui.screens.aura.AuraEditionRoot
import `in`.evorez.executing.ui.screens.lumina.LuminaEditionRoot
import `in`.evorez.executing.ui.screens.mochi.MochiBackdrop
import `in`.evorez.executing.ui.screens.mochi.MochiBouncingDots
import `in`.evorez.executing.ui.screens.mochi.MochiClayLogo3D
import `in`.evorez.executing.ui.screens.mochi.MochiEditionRoot
import `in`.evorez.executing.ui.screens.mochi.LocalMochiColors
import `in`.evorez.executing.ui.screens.mochi.buildMochiPalette
import `in`.evorez.executing.ui.screens.neon.NeonEditionRoot
import `in`.evorez.executing.ui.screens.trackers.TrackersScreen
import `in`.evorez.executing.ui.screens.vertex.VertexEditionRoot
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingTheme
import `in`.evorez.executing.ui.theme.LocalAppSettings
import `in`.evorez.executing.ui.theme.LocalExecutingColors
import `in`.evorez.executing.ui.theme.LocalReduceMotion
import `in`.evorez.executing.ui.theme.LocalResolvedAppearance
import `in`.evorez.executing.ui.theme.ThemeAccentCatalog
import `in`.evorez.executing.ui.theme.selectedAccentIdFor
import `in`.evorez.executing.ui.theme.vibrancyFor
import kotlinx.coroutines.flow.collectLatest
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
    initialDeepLinkRoute: String? = null,
    onConsumeDeepLinkRoute: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentDate by viewModel.currentDate.collectAsStateWithLifecycle()
    val activeHabits by viewModel.activeHabits.collectAsStateWithLifecycle()
    val archivedHabits by viewModel.archivedHabits.collectAsStateWithLifecycle()
    val allHabits by viewModel.allHabits.collectAsStateWithLifecycle()
    val allLogs by viewModel.allLogs.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val routineCrossRefs by viewModel.routineCrossRefs.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val allBlocks by viewModel.allBlocks.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val trackerLogs by viewModel.trackerLogs.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val customTemplates by viewModel.customTemplates.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val inboxItems by viewModel.inboxItems.collectAsStateWithLifecycle()
    val inboxCount by viewModel.inboxCount.collectAsStateWithLifecycle()
    val timetableBatches by viewModel.timetableBatches.collectAsStateWithLifecycle()
    val timetableEntries by viewModel.timetableEntries.collectAsStateWithLifecycle()
    val timetableOverrides by viewModel.timetableOverrides.collectAsStateWithLifecycle()
    val executionStreak by viewModel.executionStreak.collectAsStateWithLifecycle()
    val rankingState by viewModel.rankingState.collectAsStateWithLifecycle()
    val rewardsSnapshot by viewModel.rewardsSnapshot.collectAsStateWithLifecycle()
    val entitlementState by viewModel.entitlementState.collectAsStateWithLifecycle()
    val streakIntelligence by viewModel.streakIntelligence.collectAsStateWithLifecycle()
    val featuredBadgeRank by viewModel.featuredBadgeRank.collectAsStateWithLifecycle()
    val isMaxAuraActive by viewModel.isMaxAuraActive.collectAsStateWithLifecycle()
    val pendingRankCelebration by viewModel.pendingRankCelebration.collectAsStateWithLifecycle()
    val pendingRankCelebrationQueue by viewModel.pendingRankCelebrationQueue.collectAsStateWithLifecycle()
    val restoreEpoch by viewModel.restoreEpoch.collectAsStateWithLifecycle()
    val voiceAttachments by viewModel.voiceAttachments.collectAsStateWithLifecycle()
    val commitments by viewModel.commitments.collectAsStateWithLifecycle()
    val programEnrollments by viewModel.programEnrollments.collectAsStateWithLifecycle()
    val rewardLedgerEntries by viewModel.rewardLedgerEntries.collectAsStateWithLifecycle()
    val bossFightState by viewModel.bossFightState.collectAsStateWithLifecycle()
    val streakFreezeState by viewModel.streakFreezeState.collectAsStateWithLifecycle()
    val lastVariableRewardOutcome by viewModel.lastVariableRewardOutcome.collectAsStateWithLifecycle()

    val colors = ExecutingTheme.colors
    val resolved = ExecutingTheme.resolved
    val reduceMotion = ExecutingTheme.reduceMotion
    val composeDensity = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current
    val topCutoutPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues()
    val bottomBarPadding = WindowInsets.navigationBars.union(WindowInsets.displayCutout).asPaddingValues()
    val imeBottomPadding = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val safeInsets = SafeAreaInsets(
        top = topCutoutPadding.calculateTopPadding(),
        bottom = bottomBarPadding.calculateBottomPadding(),
        start = maxOf(topCutoutPadding.calculateLeftPadding(layoutDir), bottomBarPadding.calculateLeftPadding(layoutDir)),
        end = maxOf(topCutoutPadding.calculateRightPadding(layoutDir), bottomBarPadding.calculateRightPadding(layoutDir)),
        imeBottom = imeBottomPadding
    )
    val navBarBottomInsetPx = WindowInsets.navigationBars.getBottom(composeDensity)

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val dismissSnackbar: () -> Unit = remember(snackbarHostState) {
        { snackbarHostState.currentSnackbarData?.dismiss() }
    }
    val parentComposition = rememberCompositionContext()

    var showQuickHabitSheet by remember { mutableStateOf(false) }
    var showQuickCaptureSheet by rememberSaveable { mutableStateOf(false) }
    var quickNumericRequest by remember { mutableStateOf<Pair<HabitEntity, String>?>(null) }
    var quickTrackerRequest by remember { mutableStateOf<Pair<PersonalTrackerEntity, String>?>(null) }
    var showDayClosingSheet by remember { mutableStateOf(false) }
    var showMarkdownExportSheet by remember { mutableStateOf(false) }
    var markdownInitialScope by remember { mutableStateOf(MarkdownExportScope.DAILY_EXECUTION) }
    var markdownSingleEntryId by remember { mutableStateOf<Long?>(null) }
    var flexCardCategory by remember { mutableStateOf<FlexCardCategory?>(null) }
    var smartPasteRequest by rememberSaveable { mutableStateOf<String?>(null) }
    val smartPasteDraft by viewModel.smartPasteDraft.collectAsStateWithLifecycle()
    val welcomeBackSuggestion by viewModel.welcomeBackSuggestion.collectAsStateWithLifecycle()
    val isAppUnlocked by `in`.evorez.executing.platform.security.AppLockManager.isUnlocked.collectAsStateWithLifecycle()
    var deepLinkStatsTab by remember { mutableStateOf<Int?>(null) }
    var deepLinkStatsSection by remember { mutableStateOf<String?>(null) }
    var deepLinkCalendarDateIso by remember { mutableStateOf<String?>(null) }
    var deepLinkTrackerKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialDeepLinkRoute, settings.onboardingCompleted) {
        val rawRoute = initialDeepLinkRoute?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (!settings.onboardingCompleted) return@LaunchedEffect
        val parsedDeepLink = DeepLinkValidator.parseRoute(rawRoute)
        if (parsedDeepLink == null) {
            onConsumeDeepLinkRoute()
            return@LaunchedEffect
        }
        val isClassic = settings.appEdition == AppEdition.CLASSIC
        fun navigateWidgetScreen(target: String) {
            navController.navigate(target) {
                popUpTo(PrimaryTab.HOME.route) { inclusive = false }
                launchSingleTop = true
            }
        }
        when (parsedDeepLink) {
            is ValidatedDeepLink.Static -> when (parsedDeepLink.route) {
                "insights/score" -> {
                    deepLinkStatsTab = 0
                    deepLinkStatsSection = "score"
                    if (isClassic) {
                        navController.navigate(PrimaryTab.STATS.route) {
                            popUpTo(PrimaryTab.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navigateWidgetScreen(Routes.WIDGET_INSIGHTS)
                    }
                }
                "insights/week" -> {
                    deepLinkStatsTab = 0
                    deepLinkStatsSection = null
                    if (isClassic) {
                        navController.navigate(PrimaryTab.STATS.route) {
                            popUpTo(PrimaryTab.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navigateWidgetScreen(Routes.WIDGET_INSIGHTS)
                    }
                }
                "insights/month" -> {
                    deepLinkStatsTab = 1
                    deepLinkStatsSection = null
                    if (isClassic) {
                        navController.navigate(PrimaryTab.STATS.route) {
                            popUpTo(PrimaryTab.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navigateWidgetScreen(Routes.WIDGET_INSIGHTS)
                    }
                }
                "tasks" -> {
                    if (isClassic) {
                        navController.navigate(PrimaryTab.TASKS.route) {
                            popUpTo(PrimaryTab.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    } else {
                        navigateWidgetScreen(Routes.WIDGET_TASKS)
                    }
                }
                "focus" -> navigateWidgetScreen(Routes.FOCUS)
                "add_task" -> showQuickHabitSheet = true
                "quick_capture" -> showQuickCaptureSheet = true
                "inbox" -> navigateWidgetScreen(Routes.INBOX)
                "inbox_review" -> navigateWidgetScreen(Routes.INBOX_REVIEW)
                "smart_paste" -> smartPasteRequest = currentDate.toString()
                "timetable_import" -> navigateWidgetScreen(Routes.TIMETABLE_IMPORT)
                "journal" -> navigateWidgetScreen(Routes.JOURNAL)
                "daily_debrief" -> navigateWidgetScreen(Routes.DAILY_DEBRIEF)
                "goals" -> navigateWidgetScreen(Routes.GOALS)
                "ranks_rewards" -> navigateWidgetScreen(Routes.RANKS_REWARDS)
                "streak_details" -> navigateWidgetScreen(Routes.STREAK_DETAILS)
            }
            is ValidatedDeepLink.Calendar -> {
                deepLinkCalendarDateIso = parsedDeepLink.dateIso
                navigateWidgetScreen(Routes.CALENDAR)
            }
            is ValidatedDeepLink.GoalDetail -> {
                val goalId = parsedDeepLink.goalId
                if (goals.isEmpty() || goals.any { it.goal.id == goalId }) {
                    navigateWidgetScreen(Routes.goalDetail(goalId))
                } else {
                    navigateWidgetScreen(Routes.GOALS)
                }
            }
            is ValidatedDeepLink.Trackers -> {
                val key = parsedDeepLink.trackerKey
                deepLinkTrackerKey = if (key != null && (trackers.isEmpty() || trackers.any { it.key == key })) {
                    key
                } else {
                    null
                }
                navigateWidgetScreen(Routes.TRACKERS)
            }
        }
        onConsumeDeepLinkRoute()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarSuppressedRoutes = remember {
        setOf(
            Routes.ABOUT,
            Routes.LICENSES,
            Routes.ONBOARDING,
            Routes.SETTINGS,
            Routes.APPEARANCE_STUDIO,
            Routes.HOMESCREEN_WIDGETS,
            Routes.FONT_STUDIO,
            Routes.NOTIFICATIONS_SETTINGS,
            Routes.PRIVACY_SECURITY
        )
    }

    LaunchedEffect(currentRoute, settings.appEdition) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    DisposableEffect(navController, snackbarHostState) {
        val listener = NavController.OnDestinationChangedListener { _, _, _ ->
            snackbarHostState.currentSnackbarData?.dismiss()
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute == null || currentRoute in snackbarSuppressedRoutes) return@LaunchedEffect
        viewModel.messages.collectLatest { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute == null || currentRoute in snackbarSuppressedRoutes) return@LaunchedEffect
        viewModel.undoEvents.collectLatest { undo ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = undo.label,
                actionLabel = "Undo",
                withDismissAction = true,
                duration = if (undo.smartPasteSnapshots != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.performUndo(undo)
            }
        }
    }
    val primaryTabRoutes = remember { PrimaryTab.entries.map { it.route }.toSet() }
    val usesUnifiedShell = settings.appEdition == AppEdition.CLASSIC
    val showBottomBar = settings.onboardingCompleted &&
        usesUnifiedShell &&
        (currentRoute in primaryTabRoutes || (currentRoute == Routes.FOCUS && settings.focusShowInNavbar))
    val selectedTab = PrimaryTab.entries.firstOrNull { it.route == currentRoute } ?: PrimaryTab.HOME
    val isFocusRoute = currentRoute == Routes.FOCUS

    LaunchedEffect(settings.appEdition, currentRoute) {
        if (!usesUnifiedShell &&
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

    BackHandler(
        enabled = settings.onboardingCompleted &&
            usesUnifiedShell &&
            currentRoute in primaryTabRoutes &&
            currentRoute != PrimaryTab.HOME.route
    ) {
        navigateToPrimaryTab(PrimaryTab.HOME)
    }

    LaunchedEffect(isAppUnlocked, settings.onboardingCompleted) {
        if (isAppUnlocked && settings.onboardingCompleted) {
            viewModel.onGenuineForegroundVisit(isUnlocked = true)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.refreshCurrentDate()
                viewModel.ensureFocusRecoveryOnStart()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCurrentDate()
                if (`in`.evorez.executing.platform.security.AppLockManager.isUnlocked.value) {
                    viewModel.onGenuineForegroundVisit(isUnlocked = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val currentDateState = rememberUpdatedState(currentDate)
    val safeInsetsState = rememberUpdatedState(safeInsets)
    val settingsState = rememberUpdatedState(settings)
    val reduceMotionState = rememberUpdatedState(reduceMotion)
    val activeHabitsState = rememberUpdatedState(activeHabits)
    val archivedHabitsState = rememberUpdatedState(archivedHabits)
    val allHabitsState = rememberUpdatedState(allHabits)
    val allLogsState = rememberUpdatedState(allLogs)
    val routinesState = rememberUpdatedState(routines)
    val routineCrossRefsState = rememberUpdatedState(routineCrossRefs)
    val goalsState = rememberUpdatedState(goals)
    val allTasksState = rememberUpdatedState(allTasks)
    val allBlocksState = rememberUpdatedState(allBlocks)
    val journalEntriesState = rememberUpdatedState(journalEntries)
    val trackersState = rememberUpdatedState(trackers)
    val trackerLogsState = rememberUpdatedState(trackerLogs)
    val focusSessionsState = rememberUpdatedState(focusSessions)
    val customTemplatesState = rememberUpdatedState(customTemplates)
    val reviewsState = rememberUpdatedState(reviews)
    val inboxItemsState = rememberUpdatedState(inboxItems)
    val inboxCountState = rememberUpdatedState(inboxCount)
    val timetableBatchesState = rememberUpdatedState(timetableBatches)
    val timetableEntriesState = rememberUpdatedState(timetableEntries)
    val timetableOverridesState = rememberUpdatedState(timetableOverrides)
    val executionStreakState = rememberUpdatedState(executionStreak)
    val rankingStateHolder = rememberUpdatedState(rankingState)
    val rewardsSnapshotState = rememberUpdatedState(rewardsSnapshot)
    val entitlementStateHolder = rememberUpdatedState(entitlementState)
    val streakIntelligenceState = rememberUpdatedState(streakIntelligence)
    val featuredBadgeRankState = rememberUpdatedState(featuredBadgeRank)
    val isMaxAuraActiveState = rememberUpdatedState(isMaxAuraActive)
    val pendingRankCelebrationState = rememberUpdatedState(pendingRankCelebration)
    val pendingRankCelebrationQueueState = rememberUpdatedState(pendingRankCelebrationQueue)
    val voiceAttachmentsState = rememberUpdatedState(voiceAttachments)
    val commitmentsState = rememberUpdatedState(commitments)
    val programEnrollmentsState = rememberUpdatedState(programEnrollments)
    val rewardLedgerEntriesState = rememberUpdatedState(rewardLedgerEntries)
    val bossFightStateHolder = rememberUpdatedState(bossFightState)
    val streakFreezeStateHolder = rememberUpdatedState(streakFreezeState)
    val lastVariableRewardOutcomeState = rememberUpdatedState(lastVariableRewardOutcome)
    val showBottomBarState = rememberUpdatedState(showBottomBar)
    val isNavVisibleState = rememberUpdatedState(isNavVisible)
    val isNavInteractingState = rememberUpdatedState(isNavInteracting)
    val selectedTabState = rememberUpdatedState(selectedTab)
    val isFocusRouteState = rememberUpdatedState(isFocusRoute)
    val colorsState = rememberUpdatedState(colors)
    val resolvedState = rememberUpdatedState(resolved)

    val viewRefs = remember {
        object {
            var backdropSource: BackdropSourceLayout? = null
            var liquidGlass: LiquidGlassView? = null
            var glowView: NavOuterGlowView? = null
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
            val glowPadPx = (12f * density).roundToInt()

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
                    val liveResolved = resolvedState.value
                    val liveSafeInsets = safeInsetsState.value
                    val liveActiveHabits = activeHabitsState.value
                    val liveArchivedHabits = archivedHabitsState.value
                    val liveAllHabits = allHabitsState.value
                    val liveAllLogs = allLogsState.value
                    val liveRoutines = routinesState.value
                    val liveRoutineCrossRefs = routineCrossRefsState.value
                    val liveGoals = goalsState.value
                    val liveAllTasks = allTasksState.value
                    val liveAllBlocks = allBlocksState.value
                    val liveJournalEntries = journalEntriesState.value
                    val liveTrackers = trackersState.value
                    val liveTrackerLogs = trackerLogsState.value
                    val liveFocusSessions = focusSessionsState.value
                    val liveCustomTemplates = customTemplatesState.value
                    val liveReviews = reviewsState.value
                    val liveInboxItems = inboxItemsState.value
                    val liveInboxCount = inboxCountState.value
                    val liveTimetableBatches = timetableBatchesState.value
                    val liveTimetableEntries = timetableEntriesState.value
                    val liveTimetableOverrides = timetableOverridesState.value
                    val liveExecutionStreak = executionStreakState.value
                    val liveRankingState = rankingStateHolder.value
                    val liveRewardsSnapshot = rewardsSnapshotState.value
                    val liveEntitlementState = entitlementStateHolder.value
                    val liveStreakIntelligence = streakIntelligenceState.value
                    val liveFeaturedBadgeRank = featuredBadgeRankState.value
                    val liveIsMaxAuraActive = isMaxAuraActiveState.value
                    val livePendingRankCelebration = pendingRankCelebrationState.value
                    val livePendingRankCelebrationQueue = pendingRankCelebrationQueueState.value
                    val liveVoiceAttachments = voiceAttachmentsState.value
                    val liveCommitments = commitmentsState.value
                    val liveProgramEnrollments = programEnrollmentsState.value
                    val liveRewardLedgerEntries = rewardLedgerEntriesState.value
                    val liveBossFightState = bossFightStateHolder.value
                    val liveStreakFreezeState = streakFreezeStateHolder.value
                    val liveLastVariableRewardOutcome = lastVariableRewardOutcomeState.value
                    val liveShowBottomBar = showBottomBarState.value
                    val liveNavVisible = isNavVisibleState.value
                    val startDest = if (liveSettings.onboardingCompleted) PrimaryTab.HOME.route else Routes.ONBOARDING

                    // Track 100% daily task/habit completion transitions across all 5 editions
                    val shellHaptics = LocalExecutingHaptics.current
                    val celebrationToday = currentDateState.value
                    val celebrationTodayIso = remember(celebrationToday) { celebrationToday.toString() }
                    val scheduledTodayCount = remember(liveActiveHabits, liveAllLogs, celebrationToday, celebrationTodayIso) {
                        val todaySched = liveActiveHabits.filter { HabitScheduleEngine.isScheduledOn(it, celebrationToday) }
                        if (todaySched.isEmpty()) {
                            0 to 0
                        } else {
                            val todayLogByHabit = liveAllLogs.asSequence()
                                .filter { it.dateIso == celebrationTodayIso }
                                .associateBy { it.habitId }
                            val doneCount = todaySched.count { h ->
                                HabitScheduleEngine.resolveDayState(h, celebrationToday, todayLogByHabit[h.id], celebrationToday) == HabitDayState.COMPLETED
                            }
                            doneCount to todaySched.size
                        }
                    }
                    val allTodayComplete = liveSettings.onboardingCompleted &&
                        scheduledTodayCount.second > 0 &&
                        scheduledTodayCount.first == scheduledTodayCount.second
                    val habitCurrentStreaks = remember(
                        liveActiveHabits,
                        liveAllLogs,
                        celebrationToday,
                        liveSettings.streakRescuedDateIsos,
                        liveSettings.streakProtectionHistoryJson
                    ) {
                        val byHabit = liveAllLogs.groupBy { it.habitId }
                        val freezeHistory = StreakFreezeEngine.decodeHistory(liveSettings.streakProtectionHistoryJson)
                        liveActiveHabits.associate { h ->
                            val habitRescued = if (h.streakProtectionEnabled) {
                                StreakFreezeEngine.protectedDatesForHabit(
                                    habitId = h.id,
                                    history = freezeHistory,
                                    fallbackProtectedIsos = liveSettings.streakRescuedDateIsos
                                )
                            } else {
                                emptySet()
                            }
                            h.id to StreakCalculator.calculate(
                                h,
                                byHabit[h.id].orEmpty(),
                                celebrationToday,
                                habitRescued
                            ).currentStreak
                        }
                    }
                    val currentBestStreak = remember(habitCurrentStreaks) {
                        habitCurrentStreaks.values.maxOrNull() ?: 0
                    }
                    val totalGenuineCompletions = remember(liveAllLogs) {
                        liveAllLogs.count { it.state == HabitDayState.COMPLETED }
                    }
                    val eligibleFeedbackBand = remember(
                        liveSettings.onboardingCompleted,
                        liveSettings.feedbackPromptDismissed,
                        liveSettings.lastFeedbackPromptMilestoneCount,
                        totalGenuineCompletions,
                        currentBestStreak
                    ) {
                        if (
                            `in`.evorez.executing.domain.engine.FeedbackPromptPolicy.shouldShow(
                                onboardingCompleted = liveSettings.onboardingCompleted,
                                feedbackPromptDismissed = liveSettings.feedbackPromptDismissed,
                                lastPromptedMilestoneBand = liveSettings.lastFeedbackPromptMilestoneCount,
                                totalGenuineCompletions = totalGenuineCompletions,
                                maxStreakDays = currentBestStreak
                            )
                        ) {
                            `in`.evorez.executing.domain.engine.FeedbackPromptPolicy.currentMilestoneBand(
                                totalGenuineCompletions = totalGenuineCompletions,
                                maxStreakDays = currentBestStreak
                            )
                        } else {
                            null
                        }
                    }
                    var prevProgressPair by remember(celebrationToday, restoreEpoch) { mutableStateOf<Pair<Int, Int>?>(null) }
                    var prevHabitStreaks by remember(celebrationToday, restoreEpoch) { mutableStateOf<Map<Long, Int>?>(null) }
                    var showCompletionCelebration by remember { mutableStateOf(false) }
                    var celebrationBurstId by remember { mutableIntStateOf(0) }
                    var celebrationStreakCount by remember { mutableIntStateOf(0) }
                    var celebrationFireMilestone by remember { mutableStateOf(false) }
                    var celebrationAllComplete by remember { mutableStateOf(true) }
                    LaunchedEffect(celebrationToday, restoreEpoch) {
                        showCompletionCelebration = false
                    }
                    LaunchedEffect(scheduledTodayCount, habitCurrentStreaks, liveSettings.onboardingCompleted) {
                        val prev = prevProgressPair
                        val alreadyCelebratedToday = liveSettings.lastCelebratedAllDoneDateIso == celebrationTodayIso
                        val allCompleteHit = CompletionCelebrationPolicy.shouldTrigger(
                            onboardingCompleted = liveSettings.onboardingCompleted,
                            previous = prev,
                            current = scheduledTodayCount,
                            alreadyCelebratedToday = alreadyCelebratedToday
                        )
                        val reCompletedToday = alreadyCelebratedToday && CompletionCelebrationPolicy.shouldTrigger(
                            onboardingCompleted = liveSettings.onboardingCompleted,
                            previous = prev,
                            current = scheduledTodayCount,
                            alreadyCelebratedToday = false
                        )
                        val seventhDayHit = StreakMilestonePolicy.highestNewlyReachedSeventhDayMilestone(
                            onboardingCompleted = liveSettings.onboardingCompleted,
                            previousStreaks = prevHabitStreaks,
                            currentStreaks = habitCurrentStreaks
                        )
                        if (seventhDayHit != null || allCompleteHit) {
                            if (allCompleteHit) {
                                viewModel.updateSettings { it.copy(lastCelebratedAllDoneDateIso = celebrationTodayIso) }
                            }
                            celebrationBurstId++
                            val resolvedStreak = seventhDayHit ?: currentBestStreak
                            celebrationStreakCount = resolvedStreak
                            celebrationFireMilestone = StreakMilestonePolicy.isSeventhDayMilestone(resolvedStreak)
                            celebrationAllComplete = allCompleteHit
                            showCompletionCelebration = true
                        } else if (reCompletedToday) {
                            // Subtle feedback only when unchecking & re-completing on the same day
                            shellHaptics.segmentSwitch()
                        } else if (!allTodayComplete && !celebrationFireMilestone && showCompletionCelebration) {
                            showCompletionCelebration = false
                        }
                        prevProgressPair = scheduledTodayCount
                        prevHabitStreaks = habitCurrentStreaks
                    }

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

                    val hasBottomOverlay = snackbarHostState.currentSnackbarData != null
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
                                if (selectedTabState.value == PrimaryTab.HOME) {
                                    if (!isNavVisible) isNavVisible = true
                                    return
                                }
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

                    val widgetSession = remember(viewModel) {
                        UniversalWidgetEditSession(
                            getSettings = { settingsState.value },
                            onPersistLayout = { ed, next ->
                                viewModel.updateSettings { s ->
                                    UniversalWidgetLayoutStore.encodeForEdition(s, ed, next)
                                }
                            },
                            onUpdateSettings = { transform -> viewModel.updateSettings(transform) }
                        )
                    }
                    LaunchedEffect(liveSettings.appEdition) {
                        if (widgetSession.isEditing && widgetSession.editingEdition != liveSettings.appEdition) {
                            widgetSession.cancelEdit()
                        }
                    }
                    BackHandler(enabled = widgetSession.isEditing) {
                        widgetSession.cancelEdit()
                    }
                    val sharedWidgetBoardData = remember(
                        liveSettings,
                        liveActiveHabits,
                        liveAllHabits,
                        liveAllLogs,
                        liveAllTasks,
                        liveAllBlocks,
                        liveFocusSessions,
                        liveTrackers,
                        liveTrackerLogs,
                        liveJournalEntries,
                        liveGoals,
                        liveRankingState,
                        celebrationToday
                    ) {
                        UniversalWidgetBoardData(
                            settings = liveSettings,
                            activeHabits = liveActiveHabits,
                            allHabits = liveAllHabits,
                            allLogs = liveAllLogs,
                            allTasks = liveAllTasks,
                            allBlocks = liveAllBlocks,
                            focusSessions = liveFocusSessions,
                            trackers = liveTrackers,
                            trackerLogs = liveTrackerLogs,
                            journalEntries = liveJournalEntries,
                            goals = liveGoals.map { it.goal },
                            rankingState = liveRankingState,
                            today = celebrationToday
                        )
                    }

                    val shouldPromptEveningInbox = remember(
                        liveInboxCount,
                        liveSettings.eveningInboxReviewEnabled,
                        liveSettings.eveningInboxReviewTimeMinutes,
                        liveSettings.lastEveningReviewPromptDateIso,
                        liveSettings.quietHoursEnabled,
                        liveSettings.quietHoursStartMinutes,
                        liveSettings.quietHoursEndMinutes,
                        liveSettings.activeFocusRunning,
                        celebrationTodayIso
                    ) {
                        val nowTime = java.time.LocalTime.now()
                        InboxEngine.shouldShowEveningReviewPrompt(
                            eveningReviewEnabled = liveSettings.eveningInboxReviewEnabled,
                            inboxCount = liveInboxCount,
                            reviewTimeMinutes = liveSettings.eveningInboxReviewTimeMinutes,
                            nowMinutes = nowTime.hour * 60 + nowTime.minute,
                            todayIso = celebrationTodayIso,
                            lastPromptedDateIso = liveSettings.lastEveningReviewPromptDateIso,
                            isFocusRunning = liveSettings.activeFocusRunning,
                            quietHoursEnabled = liveSettings.quietHoursEnabled,
                            quietStartMinutes = liveSettings.quietHoursStartMinutes,
                            quietEndMinutes = liveSettings.quietHoursEndMinutes
                        )
                    }

                    val phase4Actions = remember(
                        viewModel,
                        navController,
                        celebrationTodayIso,
                        liveFeaturedBadgeRank,
                        liveSettings.skippedTaskKeys,
                        liveRankingState.highestEarnedRank,
                        liveIsMaxAuraActive,
                        liveInboxCount,
                        shouldPromptEveningInbox
                    ) {
                        Phase4Actions(
                            openQuickLogForHabit = { habit, dateIso ->
                                quickNumericRequest = habit to dateIso
                            },
                            openQuickLogForTracker = { tracker, dateIso ->
                                quickTrackerRequest = tracker to dateIso
                            },
                            incrementHabitQuickly = { habit, dateIso, delta ->
                                viewModel.incrementHabitQuickly(habit, dateIso, delta)
                            },
                            incrementTrackerQuickly = { trackerId, dateIso, delta ->
                                viewModel.incrementTrackerQuickly(trackerId, dateIso, delta)
                            },
                            launchFocusForHabit = { habit, currentRecorded ->
                                viewModel.prepareFocusForHabit(habit, currentRecorded)
                                navController.navigate(Routes.FOCUS) {
                                    launchSingleTop = true
                                }
                            },
                            launchFocusForTask = { task ->
                                viewModel.prepareFocusForTask(task)
                                navController.navigate(Routes.FOCUS) {
                                    launchSingleTop = true
                                }
                            },
                            launchFocusForPlannerBlock = { block ->
                                viewModel.prepareFocusForPlannerBlock(block)
                                navController.navigate(Routes.FOCUS) {
                                    launchSingleTop = true
                                }
                            },
                            launchFocusForRoutine = { routine ->
                                viewModel.prepareFocusForRoutine(routine)
                                navController.navigate(Routes.FOCUS) {
                                    launchSingleTop = true
                                }
                            },
                            launchFocusForGoal = { goal ->
                                viewModel.prepareFocusForGoal(goal)
                                navController.navigate(Routes.FOCUS) {
                                    launchSingleTop = true
                                }
                            },
                            openDayClosing = {
                                showDayClosingSheet = true
                            },
                            dismissSmartNextAction = { key ->
                                viewModel.dismissSmartNextAction(key)
                            },
                            executeSmartNextAction = { rec ->
                                when (rec.kind) {
                                    SmartNextKind.FOCUS_SESSION -> {
                                        // Open existing Focus experience directly without overwriting or duplicating the active/paused session
                                        navController.navigate(Routes.FOCUS) {
                                            launchSingleTop = true
                                        }
                                    }
                                    SmartNextKind.HABIT -> {
                                        val h = rec.habit ?: return@Phase4Actions
                                        when (h.type) {
                                            HabitType.DURATION -> {
                                                viewModel.prepareFocusForHabit(h, rec.currentValue)
                                                navController.navigate(Routes.FOCUS) {
                                                    launchSingleTop = true
                                                }
                                            }
                                            HabitType.NUMERICAL -> {
                                                val step = LinkedTrackerEngine.quickStepForHabit(
                                                    h,
                                                    rec.linkedTracker,
                                                    settingsState.value.waterCupSizeMl
                                                )
                                                viewModel.incrementHabitQuickly(h, currentDateState.value.toString(), step)
                                            }
                                            HabitType.BOOLEAN, HabitType.AVOIDANCE -> {
                                                viewModel.toggleHabit(h, currentDateState.value.toString())
                                            }
                                        }
                                    }
                                    SmartNextKind.TASK -> rec.task?.let { viewModel.toggleTask(it) }
                                    SmartNextKind.PLANNER_BLOCK -> rec.block?.let { viewModel.togglePlannerBlock(it) }
                                    SmartNextKind.DAY_CLOSING -> showDayClosingSheet = true
                                }
                            },
                            openSmartNextDetails = { rec ->
                                when (rec.kind) {
                                    SmartNextKind.FOCUS_SESSION -> {
                                        navController.navigate(Routes.FOCUS) {
                                            launchSingleTop = true
                                        }
                                    }
                                    SmartNextKind.HABIT -> rec.habit?.let { h ->
                                        if (h.type == HabitType.NUMERICAL) {
                                            quickNumericRequest = h to currentDateState.value.toString()
                                        } else {
                                            navController.navigate(Routes.habitDetail(h.id))
                                        }
                                    }
                                    SmartNextKind.TASK -> navController.navigate(Routes.CALENDAR)
                                    SmartNextKind.PLANNER_BLOCK -> navController.navigate(Routes.CALENDAR)
                                    SmartNextKind.DAY_CLOSING -> showDayClosingSheet = true
                                }
                            },
                            linkHabitToTracker = { habitId, trackerId, strategy, refDateIso ->
                                viewModel.linkHabitToTracker(habitId, trackerId, strategy, refDateIso)
                            },
                            unlinkHabitFromTracker = { habitId ->
                                viewModel.unlinkHabitFromTracker(habitId)
                            },
                            openStreakDetails = {
                                navController.navigate(Routes.STREAK_DETAILS) {
                                    launchSingleTop = true
                                }
                            },
                            openSmartPaste = { dateIso ->
                                smartPasteRequest = dateIso ?: currentDateState.value.toString()
                            },
                            openQuickCapture = {
                                showQuickCaptureSheet = true
                            },
                            openInbox = {
                                navController.navigate(Routes.INBOX) {
                                    launchSingleTop = true
                                }
                            },
                            openEveningInboxReview = {
                                navController.navigate(Routes.INBOX_REVIEW) {
                                    launchSingleTop = true
                                }
                            },
                            openTimetableImport = {
                                navController.navigate(Routes.TIMETABLE_IMPORT) {
                                    launchSingleTop = true
                                }
                            },
                            dismissEveningInboxReviewToday = {
                                viewModel.dismissEveningInboxReviewForToday()
                            },
                            dismissAtRiskHabit = { key ->
                                viewModel.dismissAtRiskHabit(key)
                            },
                            openHabitDetailById = { hid ->
                                navController.navigate(Routes.habitDetail(hid)) {
                                    launchSingleTop = true
                                }
                            },
                            toggleFavoriteQuote = { qid ->
                                viewModel.toggleFavoriteQuote(qid)
                            },
                            refreshDailyQuote = {
                                viewModel.refreshDailyQuote()
                            },
                            hideDailyQuotes = {
                                viewModel.hideDailyQuotes()
                            },
                            openFlexCard = { cat ->
                                flexCardCategory = cat
                            },
                            inboxCount = liveInboxCount,
                            shouldPromptEveningInboxReview = shouldPromptEveningInbox,
                            saveHabitGuarded = { habit ->
                                viewModel.saveHabitGuarded(habit)
                            },
                            saveTaskGuarded = { task ->
                                viewModel.saveTaskGuarded(task)
                            },
                            savePlannerBlockGuarded = { block ->
                                viewModel.savePlannerBlockGuarded(block)
                            },
                            linkHabitToTrackerGuarded = { habitId, trackerId, strategy, refDateIso ->
                                viewModel.linkHabitToTrackerGuarded(habitId, trackerId, strategy, refDateIso)
                            },
                            swipeCompleteHabit = { habit, dateIso ->
                                viewModel.swipeCompleteHabit(habit, dateIso)
                            },
                            swipeSkipHabit = { habit, dateIso ->
                                viewModel.swipeSkipHabit(habit, dateIso)
                            },
                            unskipHabit = { habit, dateIso ->
                                viewModel.unskipHabit(habit, dateIso)
                            },
                            swipeCompleteTask = { task ->
                                viewModel.swipeCompleteTask(task)
                            },
                            swipeSkipTask = { task ->
                                viewModel.swipeSkipTask(task)
                            },
                            unskipTask = { task ->
                                viewModel.unskipTask(task)
                            },
                            skippedTaskKeys = liveSettings.skippedTaskKeys,
                            featuredBadgeRank = liveFeaturedBadgeRank,
                            highestEarnedRank = liveRankingState.highestEarnedRank,
                            isMaxAuraActive = liveIsMaxAuraActive
                        )
                    }

                    SharedTransitionLayout {
                        CompositionLocalProvider(
                            LocalExecutingColors provides liveColors,
                            LocalAppSettings provides liveSettings,
                            LocalResolvedAppearance provides liveResolved,
                            LocalReduceMotion provides liveReduceMotion,
                            LocalExecutingSafeInsets provides liveSafeInsets,
                            LocalExecutingBottomClearance provides dynamicBottomClearance,
                            LocalDismissSnackbar provides dismissSnackbar,
                            LocalSharedTransitionScope provides this,
                            LocalAllowTaskSharedElements provides allowTaskSharedElements,
                            LocalUniversalWidgetSession provides widgetSession,
                            LocalPhase4Actions provides phase4Actions,
                            LocalHomePersonalGrowthState provides HomePersonalGrowthState(
                                bossState = liveBossFightState?.state,
                                activeCommitments = liveCommitments,
                                lastVariableRewardOutcome = liveLastVariableRewardOutcome,
                                onCompleteCommitment = { viewModel.completeCommitmentChallenge(it) },
                                onDismissCommitment = { viewModel.dismissCommitmentChallenge(it) },
                                onDismissVariableReward = { viewModel.dismissVariableRewardOutcome() },
                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                feedbackMilestoneBand = eligibleFeedbackBand,
                                onRecordFeedbackMilestone = { band, _ ->
                                    viewModel.updateSettings { s ->
                                        s.copy(lastFeedbackPromptMilestoneCount = maxOf(s.lastFeedbackPromptMilestoneCount, band))
                                    }
                                },
                                onDismissFeedbackPermanently = {
                                    viewModel.updateSettings { s ->
                                        s.copy(feedbackPromptDismissed = true)
                                    }
                                }
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(liveColors.background)
                                    .nestedScroll(navScrollConnection)
                            ) {
                                val sharedFocusCallbacks = remember(viewModel, liveAllBlocks, ctx) {
                                    FocusControllerCallbacks(
                                        plannerBlocks = liveAllBlocks,
                                        onStartOrResume = { m, p, sec, hId, tId, gId, lbl ->
                                            viewModel.startOrResumeFocus(m, p, sec, hId, tId, gId, lbl)
                                        },
                                        onPause = { viewModel.pauseFocus() },
                                        onFinish = { completed, updateHabit, completeTask ->
                                            viewModel.finishFocusSession(completed, updateHabit, completeTask)
                                        },
                                        onCancel = { viewModel.cancelFocusSession() },
                                        onExtendFocus = { mins -> viewModel.extendActiveFocusMinutes(mins) },
                                        onSkipBreak = { viewModel.skipActiveFocusBreak() },
                                        onSelectProfile = { profile -> viewModel.selectFocusProfile(profile) },
                                        onSetDefaultProfile = { id -> viewModel.setDefaultFocusProfile(id) },
                                        onSaveProfile = { profile -> viewModel.saveFocusProfile(profile) },
                                        onDeleteProfile = { id -> viewModel.deleteFocusProfile(id) },
                                        onSaveSchedule = { rule -> viewModel.saveFocusSchedule(rule) },
                                        onDeleteSchedule = { id -> viewModel.deleteFocusSchedule(id) },
                                        onSkipScheduleToday = { id -> viewModel.skipFocusScheduleToday(id) },
                                        onSetAmbientSound = { sound, vol -> viewModel.setFocusAmbientSound(sound, vol) },
                                        onShowToast = { msg ->
                                            android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }

                                fun isTabSwitch(from: String?, to: String?): Boolean =
                                    from != null && to != null &&
                                        (from in primaryTabRoutes || from == Routes.FOCUS) &&
                                        (to in primaryTabRoutes || to == Routes.FOCUS)

                                fun isOnboardingFlow(from: String?, to: String?): Boolean =
                                    from == Routes.ONBOARDING || to == Routes.ONBOARDING

                                Box(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = startDest,
                                    enterTransition = {
                                        val from = initialState.destination.route
                                        val to = targetState.destination.route
                                        when {
                                            liveReduceMotion -> EnterTransition.None
                                            isOnboardingFlow(from, to) ->
                                                fadeIn(
                                                    tween(
                                                        durationMillis = 420,
                                                        easing = ExecutingMotion.StandardEasing
                                                    )
                                                ) + scaleIn(
                                                    initialScale = 0.96f,
                                                    animationSpec = tween(
                                                        durationMillis = 420,
                                                        easing = ExecutingMotion.StandardEasing
                                                    )
                                                )
                                            isTabSwitch(from, to) ->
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
                                            onComplete = { base, accent, name, chosenHabits, enableNotif ->
                                                viewModel.completeOnboarding(base, accent, name, chosenHabits, enableNotif) { res ->
                                                    if (res.isSuccess) {
                                                        navController.navigate(PrimaryTab.HOME.route) {
                                                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                                                        }
                                                    }
                                                }
                                            },
                                            onSkip = {
                                                viewModel.updateSettings {
                                                    val safeEdition = if (OnboardingEngine.isEditionUnlocked(it.appEdition, liveEntitlementState)) {
                                                        it.appEdition
                                                    } else {
                                                        AppEdition.CLASSIC
                                                    }
                                                    it.copy(
                                                        onboardingCompleted = true,
                                                        onboardingLastStep = 0,
                                                        appEdition = safeEdition
                                                    )
                                                }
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
                                            AppEdition.VERTEX -> VertexEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allHabits = liveAllHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                allTasks = liveAllTasks,
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { h, d -> quickNumericRequest = h to d },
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
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                journalEntries = liveJournalEntries,
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                focusSessions = liveFocusSessions,
                                                focusCallbacks = sharedFocusCallbacks
                                            )

                                            AppEdition.NEON -> NeonEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                allHabits = liveAllHabits,
                                                allTasks = liveAllTasks,
                                                allBlocks = liveAllBlocks,
                                                routines = liveRoutines,
                                                journalEntries = liveJournalEntries,
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { h, d -> quickNumericRequest = h to d },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onArchiveHabit = { id, arch -> viewModel.setHabitArchived(id, arch) },
                                                onToggleTopThree = { viewModel.toggleHabitTopThree(it) },
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                focusCallbacks = sharedFocusCallbacks
                                            )

                                            AppEdition.LUMINA -> LuminaEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allHabits = liveAllHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                focusSessions = liveFocusSessions,
                                                allTasks = liveAllTasks,
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { h, d -> quickNumericRequest = h to d },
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
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                journalEntries = liveJournalEntries,
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                focusCallbacks = sharedFocusCallbacks
                                            )

                                            AppEdition.MOCHI -> MochiEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allHabits = liveAllHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                allTasks = liveAllTasks,
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                journalEntries = liveJournalEntries,
                                                focusSessions = liveFocusSessions,
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                                                onOpenNumericLog = { h, d -> quickNumericRequest = h to d },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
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
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                                                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                focusCallbacks = sharedFocusCallbacks
                                            )

                                            AppEdition.AURA -> AuraEditionRoot(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allHabits = liveAllHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                allTasks = liveAllTasks,
                                                allBlocks = liveAllBlocks,
                                                focusSessions = liveFocusSessions,
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                journalEntries = liveJournalEntries,
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                                onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d.toString()) },
                                                onOpenNumericLog = { h, d -> quickNumericRequest = h to d.toString() },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onDeleteHabit = { viewModel.deleteHabit(it.id) },
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                onSaveTask = { viewModel.saveTask(it) },
                                                onDeleteTask = { viewModel.deleteTask(it) },
                                                onSavePlannerBlock = { viewModel.savePlannerBlock(it) },
                                                onDeletePlannerBlock = { viewModel.deletePlannerBlock(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                                onOpenGoals = { navController.navigate(Routes.GOALS) },
                                                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                                                onOpenBackup = { navController.navigate(Routes.BACKUP_RESTORE) },
                                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                focusCallbacks = sharedFocusCallbacks
                                            )

                                            AppEdition.CLASSIC -> HomeScreen(
                                                settings = liveSettings,
                                                activeHabits = liveActiveHabits,
                                                allHabits = liveAllHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                allTasks = liveAllTasks,
                                                allBlocks = liveAllBlocks,
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                reviews = liveReviews,
                                                journalEntries = liveJournalEntries,
                                                onToggleHabit = { viewModel.toggleHabit(it) },
                                                onToggleTopThree = { viewModel.toggleHabitTopThree(it) },
                                                onLogHabitDelta = { h, delta ->
                                                    viewModel.incrementHabitQuickly(h, currentDateState.value.toString(), delta)
                                                },
                                                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                                onOpenHabitCreator = { showQuickHabitSheet = true },
                                                onOpenHabitNumericLog = { h -> quickNumericRequest = h to LocalDate.now().toString() },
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
                                                onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                                onSaveHabit = { viewModel.saveHabit(it) },
                                                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onOpenAppearanceStudio = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                                                rankingState = liveRankingState,
                                                rewardsSnapshot = liveRewardsSnapshot,
                                                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                                bossState = liveBossFightState?.state,
                                                activeCommitments = liveCommitments,
                                                onCompleteCommitment = { viewModel.completeCommitmentChallenge(it) },
                                                onDismissCommitment = { viewModel.dismissCommitmentChallenge(it) },
                                                lastVariableRewardOutcome = liveLastVariableRewardOutcome,
                                                onDismissVariableReward = { viewModel.dismissVariableRewardOutcome() }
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
                                            journalEntries = liveJournalEntries,
                                            trackers = liveTrackers,
                                            trackerLogs = liveTrackerLogs,
                                            appLockEnabled = liveSettings.appLockEnabled,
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
                                            onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                            allTasks = liveAllTasks,
                                            onToggleTask = { viewModel.toggleTask(it) },
                                            settings = liveSettings,
                                            onUpdateSettings = { viewModel.updateSettings(it) }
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
                                            onUpdateScoreWeights = { w -> viewModel.updateSettings { it.copy(scoreWeights = w) } },
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            initialPeriodTab = deepLinkStatsTab,
                                            initialSection = deepLinkStatsSection,
                                            onConsumeInitialFocus = {
                                                deepLinkStatsTab = null
                                                deepLinkStatsSection = null
                                            },
                                            onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
                                        )
                                    }
                                }

                                composable(Routes.WIDGET_INSIGHTS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
                                            ExecutingTopBar(
                                                title = "Insights",
                                                onBack = { navController.popBackStack() }
                                            )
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
                                                onUpdateScoreWeights = { w -> viewModel.updateSettings { it.copy(scoreWeights = w) } },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                initialPeriodTab = deepLinkStatsTab,
                                                initialSection = deepLinkStatsSection,
                                                onConsumeInitialFocus = {
                                                    deepLinkStatsTab = null
                                                    deepLinkStatsSection = null
                                                },
                                                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
                                            )
                                        }
                                    }
                                }

                                composable(Routes.WIDGET_TASKS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
                                            ExecutingTopBar(
                                                title = "Tasks & Habits",
                                                onBack = { navController.popBackStack() }
                                            )
                                            TasksScreen(
                                                activeHabits = liveActiveHabits,
                                                archivedHabits = liveArchivedHabits,
                                                allLogs = liveAllLogs,
                                                goals = liveGoals,
                                                customTemplates = liveCustomTemplates,
                                                deletedBuiltInTemplateIds = liveSettings.deletedBuiltInTemplateIds,
                                                journalEntries = liveJournalEntries,
                                                trackers = liveTrackers,
                                                trackerLogs = liveTrackerLogs,
                                                appLockEnabled = liveSettings.appLockEnabled,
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
                                                onApplyTemplateDay = { tpl, dateIso -> viewModel.applyTemplateDay(tpl, dateIso) },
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
                                                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                                allTasks = liveAllTasks,
                                                onToggleTask = { viewModel.toggleTask(it) },
                                                settings = liveSettings,
                                                onUpdateSettings = { viewModel.updateSettings(it) }
                                            )
                                        }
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
                                            trackers = liveTrackers,
                                            trackerLogs = liveTrackerLogs,
                                            onBack = { navController.popBackStack() },
                                            onToggleDate = { h, d -> viewModel.toggleHabit(h, d) },
                                            onLogValueDate = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                                            onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                                            onSaveHabit = { viewModel.saveHabit(it) },
                                            onArchive = { id, arch -> viewModel.setHabitArchived(id, arch) },
                                            onDelete = { viewModel.deleteHabit(it) },
                                            commitments = liveCommitments.filter { it.habitId == habitId },
                                            onCompleteCommitment = { viewModel.completeCommitmentChallenge(it) },
                                            onRescheduleCommitment = { viewModel.rescheduleCommitmentChallenge(it) },
                                            onDismissCommitment = { viewModel.dismissCommitmentChallenge(it) }
                                        )
                                    }
                                }

                                composable(Routes.ROUTINES) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        RoutinesScreen(
                                            routines = liveRoutines,
                                            routineCrossRefs = liveRoutineCrossRefs,
                                            activeHabits = liveActiveHabits,
                                            allLogs = liveAllLogs,
                                            onBack = { navController.popBackStack() },
                                            onSaveRoutine = { r, ids -> viewModel.saveRoutine(r, ids) },
                                            onSaveRoutineWithSteps = { r, steps -> viewModel.saveRoutineWithSteps(r, steps) },
                                            onDeleteRoutine = { viewModel.deleteRoutine(it) },
                                            onToggleHabit = { viewModel.toggleHabit(it) },
                                            onStartGuidedRoutine = { viewModel.startGuidedRoutine(it) },
                                            onPauseGuidedRoutine = { viewModel.pauseGuidedRoutine() },
                                            onResumeGuidedRoutine = { viewModel.resumeGuidedRoutine() },
                                            onCompleteGuidedStep = { viewModel.completeGuidedRoutineStep() },
                                            onSkipGuidedStep = { viewModel.skipGuidedRoutineStep() },
                                            onPreviousGuidedStep = { viewModel.previousGuidedRoutineStep() },
                                            onAddGuidedExtraTime = { viewModel.addGuidedRoutineExtraTime(it) },
                                            onTickGuidedRoutine = { viewModel.tickGuidedRoutine() },
                                            onStopGuidedRoutine = { viewModel.stopGuidedRoutine() }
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
                                            onDeleteGoal = { viewModel.deleteGoal(it) },
                                            onStartFocus = {
                                                gwm?.goal?.let { viewModel.prepareFocusForGoal(it) }
                                                navController.navigate(Routes.FOCUS)
                                            }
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
                                            onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                                            onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                                            onLogTrackerValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                                            onDeleteTrackerLog = { id, d -> viewModel.deleteTrackerLog(id, d) },
                                            onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                                            settings = liveSettings,
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            initialDateIso = deepLinkCalendarDateIso,
                                            onConsumeInitialDate = { deepLinkCalendarDateIso = null },
                                            timetableBatches = liveTimetableBatches,
                                            timetableEntries = liveTimetableEntries,
                                            timetableOverrides = liveTimetableOverrides,
                                            onOpenTimetableImport = { navController.navigate(Routes.TIMETABLE_IMPORT) },
                                            onSkipTimetableDate = { id, d -> viewModel.skipTimetableOccurrenceForDate(id, d) },
                                            onUnskipTimetableDate = { id, d -> viewModel.unskipTimetableOccurrenceForDate(id, d) },
                                            onEditTimetableSingle = { id, d, s, r, i, st, en ->
                                                viewModel.editTimetableSingleOccurrence(id, d, s, r, i, st, en)
                                            },
                                            onEditTimetableFuture = { id, d, s, r, i, st, en, rem, off ->
                                                viewModel.editTimetableFutureOccurrences(id, d, s, r, i, st, en, rem, off)
                                            },
                                            onSetTimetableBatchPaused = { id, p -> viewModel.setTimetableBatchPaused(id, p) },
                                            onSetTimetableBatchArchived = { id, a -> viewModel.setTimetableBatchArchived(id, a) },
                                            onDeleteTimetableBatch = { id -> viewModel.deleteTimetableBatch(id) }
                                        )
                                    }
                                }

                                composable(Routes.INBOX) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        InboxScreen(
                                            items = liveInboxItems,
                                            todayIso = celebrationTodayIso,
                                            isEveningReviewMode = false,
                                            onBack = { navController.popBackStack() },
                                            onOpenQuickCapture = { showQuickCaptureSheet = true },
                                            onOpenSmartImport = { smartPasteRequest = celebrationTodayIso },
                                            onUpdateItem = { viewModel.updateInboxItem(it) },
                                            onTogglePin = { viewModel.toggleInboxPin(it) },
                                            onDeleteItem = { viewModel.deleteInboxItem(it) },
                                            onBulkDelete = { viewModel.deleteInboxItems(it) },
                                            onBulkSetKind = { ids, k -> viewModel.bulkSetInboxKind(ids, k) },
                                            onConvertToTasks = { list, d, top3 ->
                                                viewModel.convertInboxItemsToTasks(list, d, isTopThree = top3)
                                            },
                                            onConvertToHabit = { item, sched ->
                                                viewModel.convertInboxItemToHabit(item, sched)
                                            },
                                            onConvertToJournal = { list, d ->
                                                viewModel.convertInboxItemsToJournal(list, d)
                                            }
                                        )
                                    }
                                }

                                composable(Routes.INBOX_REVIEW) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        InboxScreen(
                                            items = liveInboxItems,
                                            todayIso = celebrationTodayIso,
                                            isEveningReviewMode = true,
                                            onBack = { navController.popBackStack() },
                                            onOpenQuickCapture = { showQuickCaptureSheet = true },
                                            onOpenSmartImport = { smartPasteRequest = celebrationTodayIso },
                                            onUpdateItem = { viewModel.updateInboxItem(it) },
                                            onTogglePin = { viewModel.toggleInboxPin(it) },
                                            onDeleteItem = { viewModel.deleteInboxItem(it) },
                                            onBulkDelete = { viewModel.deleteInboxItems(it) },
                                            onBulkSetKind = { ids, k -> viewModel.bulkSetInboxKind(ids, k) },
                                            onConvertToTasks = { list, d, top3 ->
                                                viewModel.convertInboxItemsToTasks(list, d, isTopThree = top3)
                                            },
                                            onConvertToHabit = { item, sched ->
                                                viewModel.convertInboxItemToHabit(item, sched)
                                            },
                                            onConvertToJournal = { list, d ->
                                                viewModel.convertInboxItemsToJournal(list, d)
                                            },
                                            onDismissEveningReview = {
                                                viewModel.dismissEveningInboxReviewForToday()
                                                navController.popBackStack()
                                            }
                                        )
                                    }
                                }

                                composable(Routes.TIMETABLE_IMPORT) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        TimetableImportScreen(
                                            existingEntries = liveTimetableEntries,
                                            existingBlocks = liveAllBlocks,
                                            todayIso = celebrationTodayIso,
                                            existingBatches = liveTimetableBatches,
                                            onBack = { navController.popBackStack() },
                                            onImportBatch = { name, src, entries, fromIso, untilIso ->
                                                viewModel.importTimetableBatch(name, src, entries, fromIso, untilIso)
                                            }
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
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            showBackButton = !(liveSettings.appEdition == AppEdition.CLASSIC && liveSettings.focusShowInNavbar),
                                            focusCallbacks = sharedFocusCallbacks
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
                                            },
                                            voiceAttachments = liveVoiceAttachments,
                                            onSaveVoiceAttachment = { entryId, dateIso, tempFile, dur, title ->
                                                viewModel.saveVoiceAttachmentFromTempFile(entryId, dateIso, tempFile, dur, title)
                                            },
                                            onRenameVoiceAttachment = { attId, title ->
                                                viewModel.renameVoiceAttachmentById(attId, title)
                                            },
                                            onDeleteVoiceAttachment = { viewModel.deleteVoiceAttachment(it) },
                                            onUndoDeleteVoiceAttachment = { viewModel.undoDeleteVoiceAttachment(it) },
                                            onOpenMarkdownExport = { entryId ->
                                                markdownInitialScope = if (entryId != null) {
                                                    MarkdownExportScope.SINGLE_ENTRY
                                                } else {
                                                    MarkdownExportScope.ALL_JOURNALS
                                                }
                                                markdownSingleEntryId = entryId
                                                showMarkdownExportSheet = true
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
                                            onDeleteCustomTracker = { viewModel.deleteCustomTracker(it) },
                                            initialTrackerKey = deepLinkTrackerKey,
                                            onConsumeInitialTrackerKey = { deepLinkTrackerKey = null }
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
                                            onDuplicateCustomTemplate = { viewModel.duplicateCustomTemplate(it) },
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
                                            programEnrollments = liveProgramEnrollments,
                                            onStartProgram = { prog, slot, reminder, habitIds, maxActive ->
                                                viewModel.startGuidedProgram(prog, slot, reminder, habitIds, maxActive)
                                            },
                                            onUpdateProgramEnrollment = { viewModel.updateGuidedProgramEnrollment(it) }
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
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                            onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                            onOpenHomescreenWidgets = { navController.navigate(Routes.HOMESCREEN_WIDGETS) },
                                            onOpenFocus = { navController.navigate(Routes.FOCUS) },
                                            onOpenMarkdownExport = {
                                                markdownInitialScope = MarkdownExportScope.DAILY_EXECUTION
                                                markdownSingleEntryId = null
                                                showMarkdownExportSheet = true
                                            }
                                        )
                                    }
                                }

                                composable(Routes.HOMESCREEN_WIDGETS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        HomescreenWidgetsSettingsScreen(
                                            settings = liveSettings,
                                            onBack = { navController.popBackStack() },
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
                                        )
                                    }
                                }

                                composable(Routes.RANKS_REWARDS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        RanksAndRewardsScreen(
                                            executionStreak = liveExecutionStreak,
                                            rankingState = liveRankingState,
                                            rewardsSnapshot = liveRewardsSnapshot,
                                            entitlementState = liveEntitlementState,
                                            onBack = { navController.popBackStack() },
                                            onClaimReward = { rewardId -> viewModel.claimReward(rewardId) },
                                            onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                                            onOpenStreakDetails = {
                                                navController.navigate(Routes.STREAK_DETAILS) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            featuredBadgeRank = liveFeaturedBadgeRank,
                                            onSelectFeaturedBadge = { rank -> viewModel.setFeaturedBadgeRank(rank) },
                                            maxAuraEnabled = liveSettings.maxAuraEnabled,
                                            onToggleMaxAura = { enabled -> viewModel.setMaxAuraEnabled(enabled) },
                                            activeEdition = liveSettings.appEdition,
                                            bossReconcile = liveBossFightState,
                                            rewardLedgerEntries = liveRewardLedgerEntries,
                                            onUpdateSettings = { viewModel.updateSettings(it) }
                                        )
                                    }
                                }

                                composable(Routes.STREAK_DETAILS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        StreakDetailsScreen(
                                            intelligence = liveStreakIntelligence,
                                            rankingState = liveRankingState,
                                            onBack = { navController.popBackStack() },
                                            onOpenRanksAndRewards = {
                                                navController.navigate(Routes.RANKS_REWARDS) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            streakFreezeEval = liveStreakFreezeState,
                                            onToggleStreakFreezeEnabled = { enabled ->
                                                viewModel.updateSettings { it.copy(streakFreezeEnabled = enabled) }
                                            },
                                            onToggleAutoFreeze = { enabled ->
                                                viewModel.updateSettings { it.copy(autoStreakFreezeEnabled = enabled) }
                                            },
                                            onApplyManualFreeze = { dateIso ->
                                                viewModel.applyManualStreakFreeze(dateIso)
                                            },
                                            onApplyManualFreezeHabit = { dateIso, habitId ->
                                                viewModel.applyManualStreakFreeze(dateIso, habitId)
                                            }
                                        )
                                    }
                                }

                                composable(Routes.PREMIUM_PLANS) { entry ->
                                    ScreenTransitionContainer(this, entry, activeEntry, visibleEntries, primaryTabRoutes, prevCommittedRoute, liveReduceMotion) {
                                        PremiumPlansScreen(
                                            entitlementState = liveEntitlementState,
                                            onBack = { navController.popBackStack() },
                                            onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                                            activeEdition = liveSettings.appEdition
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
                                            },
                                            onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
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
                                            onCreateEncryptedBackup = { pwdChars -> viewModel.buildEncryptedBackup(pwdChars) },
                                            onCreateBackupJson = { viewModel.buildBackupJson() },
                                            onCreateEncryptedBackupWithVoice = { pwdChars, includeVoice ->
                                                viewModel.buildEncryptedBackup(pwdChars, includeVoiceAudio = includeVoice)
                                            },
                                            onCreateBackupJsonWithVoice = { includeVoice ->
                                                viewModel.buildBackupJson(includeVoiceAudio = includeVoice)
                                            },
                                            onOpenMarkdownExport = {
                                                markdownInitialScope = MarkdownExportScope.DAILY_EXECUTION
                                                markdownSingleEntryId = null
                                                showMarkdownExportSheet = true
                                            },
                                            onCreateCsv = { viewModel.buildCsvExport() },
                                            onInspectBackupFormat = { raw -> viewModel.inspectBackupFormat(raw) },
                                            onValidateEncryptedBackup = { raw, pwdChars ->
                                                viewModel.validateEncryptedBackup(raw, pwdChars)
                                            },
                                            onValidateBackup = { viewModel.validateBackup(it) },
                                            onRestoreEncryptedBackup = { raw, pwdChars ->
                                                viewModel.restoreEncryptedBackup(raw, pwdChars)
                                            },
                                            onRestoreBackup = { viewModel.restoreBackup(it) },
                                            onRecordLocalBackupSaved = { viewModel.recordLocalBackupTimestamp() },
                                            onClearAllData = {
                                                viewModel.updateSmartPasteDraft(null)
                                                viewModel.clearAllData()
                                            },
                                            settings = liveSettings,
                                            onUpdateSettings = { viewModel.updateSettings(it) }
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
                            }

                            // Overlay positioning cleanly above raised nav/gesture bar in ALL 5 themes
                            val editionHasFloatingNav = liveSettings.appEdition != AppEdition.CLASSIC &&
                                activeEntry?.destination?.route == PrimaryTab.HOME.route
                            val navClearsOverlay = (liveShowBottomBar && liveNavVisible) || editionHasFloatingNav
                            val overlayBottomPad = liveSafeInsets.bottom +
                                if (navClearsOverlay) {
                                    EditionNavbarLayout.PillBottomMarginDp +
                                        EditionNavbarLayout.pillHeightDp(liveSettings.showNavLabels).dp +
                                        22.dp
                                } else {
                                    24.dp
                                }

                            if (activeRoute !in snackbarSuppressedRoutes) {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = overlayBottomPad)
                                )
                            }

                            CompletionCelebrationOverlay(
                                visible = showCompletionCelebration,
                                completedCount = scheduledTodayCount.first,
                                streakCount = celebrationStreakCount,
                                isFireMilestone = celebrationFireMilestone,
                                triggeredByAllComplete = celebrationAllComplete,
                                burstId = celebrationBurstId,
                                reducedMotion = liveReduceMotion,
                                edition = liveSettings.appEdition,
                                onDismiss = { showCompletionCelebration = false }
                            )

                            RankUnlockCelebrationOverlay(
                                unlockedRank = if (!showCompletionCelebration) livePendingRankCelebration else null,
                                liteMode = liveSettings.liteMode,
                                reducedMotion = liveReduceMotion,
                                remainingQueuedCount = (livePendingRankCelebrationQueue.size - 1).coerceAtLeast(0),
                                onContinue = { viewModel.dismissRankCelebration() },
                                onViewReward = {
                                    viewModel.dismissRankCelebration()
                                    navController.navigate(Routes.RANKS_REWARDS) {
                                        launchSingleTop = true
                                    }
                                }
                            )

                            UniversalWidgetSessionOverlay(
                                session = widgetSession,
                                settings = liveSettings,
                                data = sharedWidgetBoardData,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                    }
                    }
                }
            }
            backdropSource.addView(contentComposeView)
            rootFrame.addView(backdropSource)

            // 2. Unclipped outward glow sibling behind LiquidGlassView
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
            val useGlassInit = initResolved.glassEnabled
            val initLiteBg = colorsState.value.surfaceElevated.copy(alpha = 1f).toArgb()
            val initLiteBorder = colorsState.value.border.toArgb()

            val glowView = NavOuterGlowView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    initialW + glowPadPx * 2,
                    initialH + glowPadPx * 2,
                    Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                ).apply {
                    bottomMargin = (pillBottomMarginPx - glowPadPx).coerceAtLeast(0)
                }
                updateStyle(colorsState.value.isDark, colorsState.value.accent.toArgb())
                visibility = if (startNavVisible && useGlassInit) View.VISIBLE else View.GONE
                alpha = if (startNavVisible) 1f else 0f
                translationY = if (startNavVisible) 0f else initialHideOffsetPx
            }
            rootFrame.addView(glowView)

            // 3. LiquidGlassView floating above BackdropSourceLayout & glowView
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
                        onInteractionChanged = { interacting -> isNavInteracting = interacting },
                        showFocusTab = settingsState.value.focusShowInNavbar,
                        isFocusSelected = isFocusRouteState.value,
                        onSelectFocus = {
                            isNavVisible = true
                            scrollAccum.floatValue = 0f
                            navController.navigate(Routes.FOCUS) {
                                popUpTo(PrimaryTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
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

                val hLp = glowView.layoutParams as FrameLayout.LayoutParams
                val targetGlowW = targetW + glowPadPx * 2
                val targetGlowH = targetH + glowPadPx * 2
                val targetGlowBottom = (targetBottomMargin - glowPadPx).coerceAtLeast(0)
                if (hLp.width != targetGlowW || hLp.height != targetGlowH || hLp.bottomMargin != targetGlowBottom) {
                    hLp.width = targetGlowW
                    hLp.height = targetGlowH
                    hLp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    hLp.bottomMargin = targetGlowBottom
                    glowView.layoutParams = hLp
                }
            }

            rootFrame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                syncGlassBounds()
            }

            viewRefs.backdropSource = backdropSource
            viewRefs.liquidGlass = liquidGlass
            viewRefs.glowView = glowView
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
            val glowView = viewRefs.glowView ?: return@AndroidView
            val viewDensity = rootFrame.resources.displayMetrics.density
            val horizMarginPx = (EditionNavbarLayout.HorizontalMarginDp.value * viewDensity).roundToInt()
            val maxWidthPx = (EditionNavbarLayout.MaxWidthDp.value * viewDensity).roundToInt()
            val glowPadPx = (12f * viewDensity).roundToInt()
            val accentArgb = colors.accent.toArgb()
            val useGlass = resolved.glassEnabled
            val liteBgArgb = colors.surfaceElevated.copy(alpha = 1f).toArgb()
            val liteBorderArgb = colors.border.toArgb()
            val effectiveVisible = showBottomBar && (isNavVisible || !settings.autoHideNavOnScroll || selectedTab == PrimaryTab.HOME)
            val effectiveBubbleIntensity = if (useGlass) {
                (LiquidGlassLiveState.liveBubbleIntensityOverride ?: resolved.effectiveGlassIntensity).coerceIn(0f, 1f)
            } else {
                0f
            }

            val glassConfigChanged = viewRefs.lastIsDark != colors.isDark ||
                viewRefs.lastAccentArgb != accentArgb ||
                viewRefs.lastUseGlass != useGlass ||
                viewRefs.lastBlurDp != resolved.effectiveBlurDp ||
                viewRefs.lastLiteBgArgb != liteBgArgb ||
                viewRefs.lastLiteBorderArgb != liteBorderArgb

            if (glassConfigChanged) {
                viewRefs.lastIsDark = colors.isDark
                viewRefs.lastAccentArgb = accentArgb
                viewRefs.lastUseGlass = useGlass
                viewRefs.lastBlurDp = resolved.effectiveBlurDp
                viewRefs.lastGlassIntensity = effectiveBubbleIntensity
                viewRefs.lastLiteBgArgb = liteBgArgb
                viewRefs.lastLiteBorderArgb = liteBorderArgb

                liquidGlass.elevation = 0f
                if (useGlass) {
                    liquidGlass.attachGlass(
                        source = backdropSource,
                        isDarkTheme = colors.isDark,
                        cornerRadiusDp = 999f,
                        blurDp = resolved.effectiveBlurDp,
                        glassIntensity = effectiveBubbleIntensity
                    )
                    glowView.updateStyle(colors.isDark, accentArgb)
                    glowView.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                } else {
                    liquidGlass.attachOpaquePill(
                        fillColor = liteBgArgb,
                        borderColor = liteBorderArgb,
                        cornerRadiusDp = 999f
                    )
                    glowView.visibility = View.GONE
                }
            } else if (useGlass && viewRefs.lastGlassIntensity != effectiveBubbleIntensity) {
                viewRefs.lastGlassIntensity = effectiveBubbleIntensity
                liquidGlass.updateBubbleIntensity(effectiveBubbleIntensity)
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

                val hLp = glowView.layoutParams as FrameLayout.LayoutParams
                hLp.width = targetW + glowPadPx * 2
                hLp.height = targetH + glowPadPx * 2
                hLp.bottomMargin = (targetBottom - glowPadPx).coerceAtLeast(0)
                glowView.layoutParams = hLp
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
                glowView.animate().cancel()

                if (duration == 0L) {
                    liquidGlass.translationY = targetTranslation
                    liquidGlass.alpha = targetAlpha
                    glowView.translationY = targetTranslation
                    glowView.alpha = targetAlpha
                    liquidGlass.visibility = if (effectiveVisible) View.VISIBLE else View.GONE
                    glowView.visibility = if (effectiveVisible && useGlass) View.VISIBLE else View.GONE
                    if (effectiveVisible && useGlass) {
                        backdropSource.invalidate()
                        glowView.invalidate()
                        liquidGlass.invalidate()
                    }
                } else if (effectiveVisible) {
                    if (liquidGlass.visibility != View.VISIBLE) {
                        liquidGlass.translationY = hideOffsetPx
                        liquidGlass.alpha = 0f
                        liquidGlass.visibility = View.VISIBLE
                    }
                    if (useGlass && glowView.visibility != View.VISIBLE) {
                        glowView.translationY = hideOffsetPx
                        glowView.alpha = 0f
                        glowView.visibility = View.VISIBLE
                    }
                    if (useGlass) {
                        backdropSource.invalidate()
                        glowView.invalidate()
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
                        glowView.animate()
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
                    if (useGlass && glowView.visibility == View.VISIBLE) {
                        glowView.animate()
                            .translationY(hideOffsetPx)
                            .alpha(0f)
                            .setDuration(duration)
                            .setInterpolator(navMotionInterpolator)
                            .withEndAction {
                                if (viewRefs.lastNavVisible == false) {
                                    glowView.visibility = View.GONE
                                }
                            }
                            .start()
                    } else {
                        glowView.visibility = View.GONE
                    }
                }
            }
        }
    )

    if (showQuickHabitSheet) {
        TaskEditorSheet(
            initial = null,
            goals = goals,
            defaultScheduleType = ScheduleType.ONCE,
            defaultTopThree = false,
            trackers = trackers,
            habitLogs = allLogs,
            trackerLogs = trackerLogs,
            waterCupSizeMl = settings.waterCupSizeMl,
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

    quickNumericRequest?.let { (habit, targetDateIso) ->
        val linkedTracker = habit.linkedTrackerId?.let { tid -> trackers.firstOrNull { it.id == tid } }
        QuickLogBottomSheet(
            target = QuickLogTarget.HabitTarget(
                habit = habit,
                logs = allLogs,
                linkedTracker = linkedTracker
            ),
            initialDateIso = targetDateIso,
            waterCupSizeMl = settings.waterCupSizeMl,
            onDismiss = { quickNumericRequest = null },
            onSaveHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValue(h, dIso, v, note)
            },
            onSaveTrackerValue = { tId, dIso, v, note ->
                viewModel.logTrackerValue(tId, dIso, v, note)
            },
            onCommitHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValueAwait(h, dIso, v, note, allowClearNote = true)
            },
            onCommitTrackerValue = { tId, dIso, v, note ->
                viewModel.logTrackerValueAwait(tId, dIso, v, note)
            },
            onLaunchFocusForHabit = { h, curVal ->
                viewModel.prepareFocusForHabit(h, curVal)
                navController.navigate(Routes.FOCUS) {
                    launchSingleTop = true
                }
            }
        )
    }

    quickTrackerRequest?.let { (tracker, targetDateIso) ->
        val linkedCount = activeHabits.count { it.linkedTrackerId == tracker.id }
        QuickLogBottomSheet(
            target = QuickLogTarget.TrackerTarget(
                tracker = tracker,
                logs = trackerLogs,
                linkedHabitsCount = linkedCount
            ),
            initialDateIso = targetDateIso,
            waterCupSizeMl = settings.waterCupSizeMl,
            onDismiss = { quickTrackerRequest = null },
            onSaveHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValue(h, dIso, v, note)
            },
            onSaveTrackerValue = { tId, dIso, v, note ->
                viewModel.logTrackerValue(tId, dIso, v, note)
            },
            onCommitHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValueAwait(h, dIso, v, note, allowClearNote = true)
            },
            onCommitTrackerValue = { tId, dIso, v, note ->
                viewModel.logTrackerValueAwait(tId, dIso, v, note)
            },
            onClearTrackerLog = { tId, dIso ->
                viewModel.deleteTrackerLog(tId, dIso)
            }
        )
    }

    if (showDayClosingSheet) {
        val summary = remember(
            currentDate,
            allHabits,
            allLogs,
            allTasks,
            focusSessions,
            trackers,
            trackerLogs,
            journalEntries,
            settings.skippedTaskKeys
        ) {
            DayClosingEngine.buildSummary(
                today = currentDate,
                habits = allHabits,
                habitLogs = allLogs,
                tasks = allTasks,
                focusSessions = focusSessions,
                trackers = trackers,
                trackerLogs = trackerLogs,
                journalEntries = journalEntries,
                skippedTaskKeys = settings.skippedTaskKeys
            )
        }
        DayClosingSheet(
            summary = summary,
            onDismiss = { showDayClosingSheet = false },
            onSaveDebriefAndClose = { reflectionText, moodLevel, tomorrowTopThree, replaceExistingTopThree, rolloverOnceIds, rolloverTaskIds ->
                if (reflectionText.isNotBlank() || moodLevel != null) {
                    viewModel.saveDailyDebrief(
                        dateIso = summary.dateIso,
                        wentWell = reflectionText,
                        struggled = "",
                        learned = "",
                        improveTomorrow = "",
                        moodLevel = moodLevel
                    )
                }
                if (replaceExistingTopThree || tomorrowTopThree.isNotEmpty()) {
                    viewModel.saveTomorrowTopThree(
                        tomorrowIso = summary.tomorrowIso,
                        titles = tomorrowTopThree,
                        replaceExisting = replaceExistingTopThree
                    )
                }
                if (rolloverOnceIds.isNotEmpty() || rolloverTaskIds.isNotEmpty()) {
                    viewModel.rolloverDayClosingSelection(rolloverOnceIds, rolloverTaskIds, summary.tomorrowIso)
                }
                viewModel.markDayClosingCompleted(summary.dateIso)
                showDayClosingSheet = false
            }
        )
    }

    flexCardCategory?.let { initialFlexCategory ->
        val isDarkNow = ExecutingTheme.colors.isDark
        val flexData = remember(
            initialFlexCategory,
            settings.appEdition,
            settings.baseAppearance,
            isDarkNow,
            allHabits,
            allLogs,
            focusSessions,
            routines,
            allTasks,
            journalEntries,
            trackerLogs,
            executionStreak,
            rankingState,
            currentDate
        ) {
            val today = currentDate
            val weekSummary = `in`.evorez.executing.domain.engine.ExecutionStatsCalculator.summarizeRange(
                habits = allHabits,
                logs = allLogs,
                startDate = today.minusDays(6),
                endDate = today,
                today = today
            )
            val monthSummary = `in`.evorez.executing.domain.engine.ExecutionStatsCalculator.summarizeRange(
                habits = allHabits,
                logs = allLogs,
                startDate = today.minusDays(29),
                endDate = today,
                today = today
            )
            val todayLogs = allLogs.filter { it.dateIso == today.toString() }.associateBy { it.habitId }
            val daySummary = `in`.evorez.executing.domain.engine.ExecutionStatsCalculator.summarizeDay(
                habits = allHabits,
                logsForDate = todayLogs,
                date = today,
                today = today
            )
            val focusSummary = `in`.evorez.executing.domain.engine.ExecutionStatsCalculator.summarizeFocus(focusSessions)
            val vsPast = `in`.evorez.executing.domain.engine.VsPastYouEngine.compare(
                period = `in`.evorez.executing.domain.engine.VsPastYouPeriod.WEEK_OVER_WEEK,
                allHabits = allHabits,
                allLogs = allLogs,
                focusSessions = focusSessions,
                routines = routines,
                tasks = allTasks,
                journalEntries = journalEntries,
                trackerLogs = trackerLogs,
                weights = settings.scoreWeights,
                firstDayOfWeek = settings.resolvedFirstDayOfWeek(),
                today = today
            )
            val primaryDelta = vsPast.metrics.firstOrNull()?.deltaLabel ?: "0%"
            val totalXpEstimate = (executionStreak.totalQualifyingDays * 100) + (focusSummary.totalMinutes * 2)
            val levelEstimate = (totalXpEstimate / 500) + 1
            val themeMode = when (settings.baseAppearance) {
                BaseAppearance.WHITE -> FlexThemeMode.LIGHT
                BaseAppearance.AMOLED -> FlexThemeMode.AMOLED
                BaseAppearance.SYSTEM -> if (isDarkNow) FlexThemeMode.DARK else FlexThemeMode.LIGHT
            }
            val todayQuote = `in`.evorez.executing.domain.engine.DailyQuoteEngine.quoteForDate(
                date = today,
                refreshOffset = settings.dailyQuoteRefreshOffset,
                refreshDateIso = settings.dailyQuoteRefreshDateIso
            )
            ExecutionFlexCardData(
                category = initialFlexCategory,
                edition = settings.appEdition,
                themeMode = themeMode,
                showHabitNames = false,
                displayName = settings.userName,
                quoteText = todayQuote.text,
                currentStreakDays = executionStreak.currentExecutionStreak,
                bestStreakDays = executionStreak.longestExecutionStreak,
                weeklyRatePercent = weekSummary.ratePercent ?: 0,
                monthlyRatePercent = monthSummary.ratePercent ?: 0,
                vsPastYouDeltaLabel = primaryDelta,
                vsPastYouPeriodLabel = vsPast.period.label,
                totalFocusMinutes = focusSummary.totalMinutes,
                todayCompletedCount = daySummary.completedCount,
                todayScheduledCount = daySummary.scheduledCount,
                rank = rankingState.highestEarnedRank,
                totalXp = totalXpEstimate,
                level = levelEstimate,
                optionalHabitLabels = activeHabits.take(3).map { it.name },
                dateIso = today.toString()
            )
        }
        `in`.evorez.executing.ui.components.ExecutionFlexCardSheet(
            baseData = flexData,
            initialCategory = initialFlexCategory,
            onDismiss = { flexCardCategory = null }
        )
    }

    welcomeBackSuggestion?.let { suggestion ->
        var showFreshStartChecklist by remember(suggestion.inactivityKey) { mutableStateOf(false) }
        var approvedSkipIds by remember(suggestion.inactivityKey) { mutableStateOf(emptySet<Long>()) }
        val candidates = suggestion.simplifyCandidates
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.resolveWelcomeBack(WelcomeBackAction.MAYBE_LATER) },
            containerColor = colors.surfaceElevated,
            shape = RoundedCornerShape(ExecutingRadii.lg),
            title = {
                Text(
                    if (showFreshStartChecklist) "Approve Fresh Start Plan" else suggestion.headline,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!showFreshStartChecklist) {
                        Text(suggestion.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        if (suggestion.priorityHabitNames.isNotEmpty()) {
                            Text(
                                text = "Suggested focus today: ${suggestion.priorityHabitNames.joinToString(", ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    } else {
                        Text(
                            "Select any habits you explicitly want to skip for today only. Unselected habits stay active, and all history, streaks, goals, rewards & schedules remain intact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        candidates.forEach { cand ->
                            val checked = cand.habitId in approvedSkipIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ExecutingRadii.sm))
                                    .clickable {
                                        approvedSkipIds = if (checked) {
                                            approvedSkipIds - cand.habitId
                                        } else {
                                            approvedSkipIds + cand.habitId
                                        }
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        approvedSkipIds = if (isChecked) {
                                            approvedSkipIds + cand.habitId
                                        } else {
                                            approvedSkipIds - cand.habitId
                                        }
                                    }
                                )
                                Text(
                                    text = cand.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!showFreshStartChecklist && candidates.isNotEmpty()) {
                    androidx.compose.material3.Button(
                        onClick = { showFreshStartChecklist = true },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Text("Customize Fresh Start")
                    }
                } else {
                    androidx.compose.material3.Button(
                        onClick = {
                            viewModel.resolveWelcomeBack(
                                action = WelcomeBackAction.FRESH_START,
                                approvedSkipHabitIds = approvedSkipIds
                            )
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        )
                    ) {
                        Text(
                            if (approvedSkipIds.isEmpty()) "Fresh Start (Keep All)"
                            else "Confirm (${approvedSkipIds.size} Skipped)"
                        )
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showFreshStartChecklist) {
                        androidx.compose.material3.TextButton(
                            onClick = { showFreshStartChecklist = false }
                        ) { Text("Back", color = colors.textSecondary) }
                    } else {
                        androidx.compose.material3.TextButton(
                            onClick = { viewModel.resolveWelcomeBack(WelcomeBackAction.MAYBE_LATER) }
                        ) { Text("Maybe Later", color = colors.textSecondary) }
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { viewModel.resolveWelcomeBack(WelcomeBackAction.CONTINUE) }
                    ) { Text("Continue", color = colors.textPrimary) }
                }
            }
        )
    }

    if (showQuickCaptureSheet) {
        QuickCaptureSheet(
            todayIso = currentDate.toString(),
            onDismiss = { showQuickCaptureSheet = false },
            onSaveToInbox = { rawText, kind, note, splitMultiline ->
                viewModel.addToInbox(
                    rawText = rawText,
                    kind = kind,
                    note = note,
                    sourceType = InboxSourceType.MANUAL,
                    splitMultiline = splitMultiline
                )
            },
            onSaveAndScheduleNow = { rawText, note, targetDateIso ->
                val title = rawText.lines().firstOrNull().orEmpty().trim().ifBlank { rawText.trim() }
                val tail = rawText.lines().drop(1).joinToString("\n").trim()
                val fullNotes = listOf(tail, note).filter { it.isNotBlank() }.joinToString("\n")
                viewModel.saveHabit(
                    HabitEntity(
                        name = title.take(240),
                        description = fullNotes,
                        category = "Planning",
                        type = HabitType.BOOLEAN,
                        scheduleType = ScheduleType.ONCE,
                        startDateIso = targetDateIso,
                        notes = fullNotes
                    )
                )
            }
        )
    }

    smartPasteRequest?.let { initialDateIso ->
        SmartPasteSheet(
            activeHabits = activeHabits,
            allTasks = allTasks,
            initialDateIso = initialDateIso,
            maxActiveTasksLimit = entitlementState.maxActiveTasks,
            initialDraft = smartPasteDraft,
            onDraftChanged = viewModel::updateSmartPasteDraft,
            onDismiss = { smartPasteRequest = null },
            onSaveToInbox = { titles, onDone ->
                val text = titles.joinToString("\n")
                viewModel.addToInbox(
                    rawText = text,
                    sourceType = InboxSourceType.SMART_PASTE,
                    splitMultiline = true
                )
                onDone(true, null)
            },
                onSubmit = { titles, bulkSettings, saveAsTemplate, importAsTasks, templateName, templateDescription, onDone ->
                viewModel.submitSmartPaste(
                    titles = titles,
                    bulkSettings = bulkSettings,
                    saveAsTemplate = saveAsTemplate,
                    importAsTasks = importAsTasks,
                    templateName = templateName,
                    templateDescription = templateDescription,
                    onCompleted = onDone
                )
            }
        )
    }

    if (showMarkdownExportSheet) {
        MarkdownExportSheet(
            settings = settings,
            initialScope = markdownInitialScope,
            singleEntryId = markdownSingleEntryId,
            onDismiss = {
                showMarkdownExportSheet = false
                markdownSingleEntryId = null
            },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onRunFolderExport = { uri, scope, rangeStart, rangeEnd, entryId ->
                viewModel.runMarkdownFolderExport(uri, scope, rangeStart, rangeEnd, entryId)
            },
            onGenerateSingleMarkdown = { scope, rangeStart, rangeEnd, entryId ->
                viewModel.generateSingleMarkdownPayload(scope, rangeStart, rangeEnd, entryId)
            }
        )
    }
}

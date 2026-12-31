package `in`.evorez.executing.ui.navigation

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import `in`.evorez.executing.data.cloud.findActivityOrNull
import `in`.evorez.executing.data.workspace.LegacyDataImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
internal fun ScreenTransitionContainer(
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
    hasInitialLocalData: Boolean = false,
    initialDeepLinkRoute: String? = null,
    onConsumeDeepLinkRoute: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudUiState by viewModel.cloudUiState.collectAsStateWithLifecycle()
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
                "library" -> navigateWidgetScreen(Routes.LIBRARY)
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
            Routes.AUTH_GATE,
            Routes.ONBOARDING,
            Routes.SETTINGS,
            Routes.APPEARANCE_STUDIO,
            Routes.HOMESCREEN_WIDGETS,
            Routes.FONT_STUDIO,
            Routes.NOTIFICATIONS_SETTINGS,
            Routes.ACCOUNT_CLOUD_BACKUP,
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
            } else if (event == Lifecycle.Event.ON_STOP) {
                viewModel.lockAllLockedNotebooksOnBackground()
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
                    val liveStreakFreezeState = streakFreezeStateHolder.value
                    val liveLastVariableRewardOutcome = lastVariableRewardOutcomeState.value
                    val liveShowBottomBar = showBottomBarState.value
                    val liveNavVisible = isNavVisibleState.value
                    val startDest = remember(hasInitialLocalData) {
                        when (
                            `in`.evorez.executing.domain.engine.AuthStartupPolicy.resolveStartupDestination(
                                settings = settingsState.value,
                                hasPopulatedLocalData = hasInitialLocalData
                            )
                        ) {
                            `in`.evorez.executing.domain.engine.StartupDestination.AUTH_GATE -> Routes.AUTH_GATE
                            `in`.evorez.executing.domain.engine.StartupDestination.ONBOARDING -> Routes.ONBOARDING
                            `in`.evorez.executing.domain.engine.StartupDestination.HOME -> PrimaryTab.HOME.route
                        }
                    }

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
                        buildShellPhase4Actions(
                            viewModel = viewModel,
                            navController = navController,
                            settingsState = settingsState,
                            currentDateState = currentDateState,
                            liveInboxCount = liveInboxCount,
                            shouldPromptEveningInbox = shouldPromptEveningInbox,
                            skippedTaskKeys = liveSettings.skippedTaskKeys,
                            featuredBadgeRank = liveFeaturedBadgeRank,
                            highestEarnedRank = liveRankingState.highestEarnedRank,
                            isMaxAuraActive = liveIsMaxAuraActive,
                            onOpenQuickNumeric = { h, d -> quickNumericRequest = h to d },
                            onOpenQuickTracker = { t, d -> quickTrackerRequest = t to d },
                            onOpenDayClosing = { showDayClosingSheet = true },
                            onOpenSmartPaste = { d -> smartPasteRequest = d },
                            onOpenQuickCapture = { showQuickCaptureSheet = true },
                            onOpenFlexCard = { cat -> flexCardCategory = cat }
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
                                    from == Routes.ONBOARDING || to == Routes.ONBOARDING ||
                                        from == Routes.AUTH_GATE || to == Routes.AUTH_GATE

                                Box(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                val activeEntryState = rememberUpdatedState(activeEntry)
                                val visibleEntriesState = rememberUpdatedState(visibleEntries)
                                val prevCommittedRouteState = rememberUpdatedState(prevCommittedRoute)
                                val sharedFocusCallbacksState = rememberUpdatedState(sharedFocusCallbacks)
                                val deepLinkStatsTabState = rememberUpdatedState(deepLinkStatsTab)
                                val deepLinkStatsSectionState = rememberUpdatedState(deepLinkStatsSection)
                                val deepLinkCalendarDateIsoState = rememberUpdatedState(deepLinkCalendarDateIso)
                                val deepLinkTrackerKeyState = rememberUpdatedState(deepLinkTrackerKey)
                                val shellNavScope = remember(navController, viewModel) {
                                    ExecutingShellNavScope(
                                        viewModel = viewModel,
                                        navController = navController,
                                        primaryTabRoutes = primaryTabRoutes,
                                        activeEntryState = activeEntryState,
                                        visibleEntriesState = visibleEntriesState,
                                        prevCommittedRouteState = prevCommittedRouteState,
                                        reduceMotionState = reduceMotionState,
                                        colorsState = colorsState,
                                        settingsState = settingsState,
                                        currentDateState = currentDateState,
                                        activeHabitsState = activeHabitsState,
                                        archivedHabitsState = archivedHabitsState,
                                        allHabitsState = allHabitsState,
                                        allLogsState = allLogsState,
                                        routinesState = routinesState,
                                        routineCrossRefsState = routineCrossRefsState,
                                        goalsState = goalsState,
                                        allTasksState = allTasksState,
                                        allBlocksState = allBlocksState,
                                        journalEntriesState = journalEntriesState,
                                        trackersState = trackersState,
                                        trackerLogsState = trackerLogsState,
                                        focusSessionsState = focusSessionsState,
                                        customTemplatesState = customTemplatesState,
                                        reviewsState = reviewsState,
                                        inboxItemsState = inboxItemsState,
                                        timetableBatchesState = timetableBatchesState,
                                        timetableEntriesState = timetableEntriesState,
                                        timetableOverridesState = timetableOverridesState,
                                        executionStreakState = executionStreakState,
                                        rankingState = rankingStateHolder,
                                        rewardsSnapshotState = rewardsSnapshotState,
                                        entitlementState = entitlementStateHolder,
                                        streakIntelligenceState = streakIntelligenceState,
                                        featuredBadgeRankState = featuredBadgeRankState,
                                        voiceAttachmentsState = voiceAttachmentsState,
                                        commitmentsState = commitmentsState,
                                        programEnrollmentsState = programEnrollmentsState,
                                        rewardLedgerEntriesState = rewardLedgerEntriesState,
                                        streakFreezeState = streakFreezeStateHolder,
                                        lastVariableRewardOutcomeState = lastVariableRewardOutcomeState,
                                        focusCallbacksState = sharedFocusCallbacksState,
                                        deepLinkStatsTabState = deepLinkStatsTabState,
                                        deepLinkStatsSectionState = deepLinkStatsSectionState,
                                        deepLinkCalendarDateIsoState = deepLinkCalendarDateIsoState,
                                        deepLinkTrackerKeyState = deepLinkTrackerKeyState,
                                        onConsumeStatsFocus = {
                                            deepLinkStatsTab = null
                                            deepLinkStatsSection = null
                                        },
                                        onConsumeCalendarDate = { deepLinkCalendarDateIso = null },
                                        onConsumeTrackerKey = { deepLinkTrackerKey = null },
                                        navigateToPrimaryTab = { navigateToPrimaryTab(it) },
                                        onOpenQuickHabitSheet = { showQuickHabitSheet = true },
                                        onOpenQuickCaptureSheet = { showQuickCaptureSheet = true },
                                        onOpenQuickNumeric = { h, d -> quickNumericRequest = h to d },
                                        onOpenSmartPaste = { d -> smartPasteRequest = d },
                                        onOpenMarkdownExport = { scope, entryId ->
                                            markdownInitialScope = scope
                                            markdownSingleEntryId = entryId
                                            showMarkdownExportSheet = true
                                        }
                                    )
                                }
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
                                    registerExecutingRoutes(shellNavScope)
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

                            val voiceRecordingActive by `in`.evorez.executing.platform.journal.VoiceRecordingSessionTracker
                                .isRecordingActive.collectAsStateWithLifecycle()
                            val isDeferringRankCelebration = showCompletionCelebration ||
                                liveSettings.activeFocusRunning ||
                                activeRoute == Routes.FOCUS ||
                                activeRoute == Routes.JOURNAL ||
                                activeRoute == Routes.DAILY_DEBRIEF ||
                                activeRoute == Routes.AUTH_GATE ||
                                activeRoute == Routes.ONBOARDING ||
                                voiceRecordingActive
                            val displayedRankCelebration = if (!isDeferringRankCelebration) {
                                livePendingRankCelebration
                            } else {
                                null
                            }
                            LaunchedEffect(displayedRankCelebration?.id) {
                                if (displayedRankCelebration != null) {
                                    viewModel.markRankCelebrationPresented(displayedRankCelebration)
                                }
                            }

                            RankUnlockCelebrationOverlay(
                                unlockedRank = displayedRankCelebration,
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
                    // Base Appearance: its own container. No lens travelling under the icons, no
                    // shared pill engine — a flat item row with a hairline underline that grows
                    // under the active tab. The pill it sits in is the shell's glass surface; what
                    // changed is the structure inside it, which is what survives a greyscale
                    // screenshot. Vertex, Neon and Aura render their own containers from their own
                    // files. The two protected editions do not pass through this branch at all.
                    val navSettings = settingsState.value
                    val navTabs = PrimaryTab.entries
                    val navShowFocus = navSettings.focusShowInNavbar
                    val navFocusSelected = isFocusRouteState.value
                    val navItems = if (!navShowFocus) {
                        navTabs.map { tab ->
                            EditionNavItem(tab.label, tab.unselectedIcon, tab.unselectedIcon)
                        }
                    } else {
                        listOf(
                            EditionNavItem(PrimaryTab.HOME.label, PrimaryTab.HOME.unselectedIcon, PrimaryTab.HOME.unselectedIcon),
                            EditionNavItem(PrimaryTab.TASKS.label, PrimaryTab.TASKS.unselectedIcon, PrimaryTab.TASKS.unselectedIcon),
                            EditionNavItem("Focus", ExecutingNavbarIcons.Focus, ExecutingNavbarIcons.Focus),
                            EditionNavItem(PrimaryTab.STATS.label, PrimaryTab.STATS.unselectedIcon, PrimaryTab.STATS.unselectedIcon)
                        )
                    }
                    val navIndex = if (!navShowFocus) {
                        navTabs.indexOf(selectedTabState.value).coerceAtLeast(0)
                    } else if (navFocusSelected) {
                        2
                    } else {
                        when (selectedTabState.value) {
                            PrimaryTab.HOME -> 0
                            PrimaryTab.TASKS -> 1
                            PrimaryTab.STATS -> 3
                        }
                    }
                    val navColors = colorsState.value
                    EditionChromeNavBar(
                        items = navItems,
                        selectedIndex = navIndex,
                        onSelectIndex = { idx ->
                            if (!navShowFocus) {
                                navTabs.getOrNull(idx)?.let { navigateToPrimaryTab(it) }
                            } else {
                                when (idx) {
                                    0 -> navigateToPrimaryTab(PrimaryTab.HOME)
                                    1 -> navigateToPrimaryTab(PrimaryTab.TASKS)
                                    2 -> {
                                        isNavVisible = true
                                        scrollAccum.floatValue = 0f
                                        navController.navigate(Routes.FOCUS) {
                                            popUpTo(PrimaryTab.HOME.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    else -> navigateToPrimaryTab(PrimaryTab.STATS)
                                }
                            }
                        },
                        containerColor = navColors.surfaceElevated,
                        containerBorderColor = navColors.border,
                        lensFillBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                navColors.accent.copy(alpha = 0.18f),
                                navColors.accent.copy(alpha = 0.06f)
                            )
                        ),
                        activeContentColor = navColors.accent,
                        // Semantic colour, not a literal: unselected nav icons sit at the theme's
                        // secondary text tier, which the contrast audit already guarantees.
                        inactiveContentColor = navColors.textSecondary,
                        hostedInExternalPill = true,
                        showLabels = navSettings.showNavLabels,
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
            // P3: while the keyboard is open the floating pill steps aside instead of being
            // squeezed by the IME; content keeps its own ime-aware padding.
            val imeVisible = safeInsets.imeBottom > 8.dp
            val effectiveVisible = showBottomBar && !imeVisible &&
                (isNavVisible || !settings.autoHideNavOnScroll || selectedTab == PrimaryTab.HOME)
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

    ExecutingAppShellOverlays(
        viewModel = viewModel,
        navController = navController,
        colors = colors,
        settings = settings,
        currentDate = currentDate,
        activeHabits = activeHabits,
        allHabits = allHabits,
        allLogs = allLogs,
        routines = routines,
        goals = goals,
        allTasks = allTasks,
        journalEntries = journalEntries,
        trackers = trackers,
        trackerLogs = trackerLogs,
        focusSessions = focusSessions,
        executionStreak = executionStreak,
        rankingState = rankingState,
        entitlementState = entitlementState,
        showQuickHabitSheet = showQuickHabitSheet,
        onDismissQuickHabitSheet = { showQuickHabitSheet = false },
        quickNumericRequest = quickNumericRequest,
        onDismissQuickNumeric = { quickNumericRequest = null },
        quickTrackerRequest = quickTrackerRequest,
        onDismissQuickTracker = { quickTrackerRequest = null },
        showDayClosingSheet = showDayClosingSheet,
        onDismissDayClosing = { showDayClosingSheet = false },
        flexCardCategory = flexCardCategory,
        onDismissFlexCard = { flexCardCategory = null },
        welcomeBackSuggestion = welcomeBackSuggestion,
        showQuickCaptureSheet = showQuickCaptureSheet,
        onDismissQuickCapture = { showQuickCaptureSheet = false },
        smartPasteRequest = smartPasteRequest,
        smartPasteDraft = smartPasteDraft,
        onDismissSmartPaste = { smartPasteRequest = null },
        showMarkdownExportSheet = showMarkdownExportSheet,
        markdownInitialScope = markdownInitialScope,
        markdownSingleEntryId = markdownSingleEntryId,
        onDismissMarkdownExport = {
            showMarkdownExportSheet = false
            markdownSingleEntryId = null
        }
    )

    // Sprint 1: Google Sign-In is the only way into the authenticated area. The dev-only
    // "unconfigured OAuth" escape hatch is honoured exclusively in debug builds.
    val sessionAuthenticated = settings.cloudAccountV1.isSignedIn ||
        (`in`.evorez.executing.BuildConfig.DEBUG && settings.cloudAccountV1.unconfiguredAuthBypassed)

    // Sprint 1 (Option B): a sign-in that switches workspace relaunches the process, so the Drive
    // discovery / restore offer owed by that sign-in is resumed exactly once here instead of being
    // lost. The CHECKING status is the marker the sign-in handler persisted before restarting.
    var postSignInDiscoveryResumed by rememberSaveable { mutableStateOf(false) }
    // Captured during composition: LocalContext.current is a @Composable read and must not be
    // called from inside LaunchedEffect's coroutine.
    val hostActivity = LocalContext.current.findActivityOrNull()
    LaunchedEffect(sessionAuthenticated, settings.cloudAccountV1.lastCloudStatus) {
        val cloud = settings.cloudAccountV1
        if (!postSignInDiscoveryResumed &&
            sessionAuthenticated &&
            cloud.driveAuthorized &&
            cloud.lastCloudStatus == `in`.evorez.executing.domain.model.CloudBackupSyncStatus.CHECKING.name
        ) {
            postSignInDiscoveryResumed = true
            if (hostActivity != null) {
                viewModel.cloudController.requestDriveAuthorizationAndDiscover(hostActivity)
            }
        }
    }

    // Sprint 1 (Option B) — the one-time "import your pre-isolation data?" offer. It runs after the
    // workspace is bound (i.e. after the post-sign-in relaunch), shows once per process, and only
    // when the legacy file really holds unclaimed rows and the user has never answered. Declining
    // records a permanent device-wide flag, so the question is never asked again for any account.
    val legacyImportContext = LocalContext.current
    val legacyImportScope = rememberCoroutineScope()
    var legacyImportChecked by rememberSaveable { mutableStateOf(false) }
    var legacyImportPromptVisible by remember { mutableStateOf(false) }
    var legacyImportInFlight by remember { mutableStateOf(false) }
    LaunchedEffect(sessionAuthenticated) {
        if (!legacyImportChecked && sessionAuthenticated) {
            legacyImportChecked = true
            legacyImportPromptVisible = withContext(Dispatchers.IO) {
                runCatching { LegacyDataImporter.shouldOfferImport(legacyImportContext) }.getOrDefault(false)
            }
        }
    }
    if (legacyImportPromptVisible) {
        AlertDialog(
            onDismissRequest = { if (!legacyImportInFlight) legacyImportPromptVisible = false },
            title = { Text(stringResource(R.string.ui_import_existing_local_data)) },
            text = {
                Text(
                    "This device still holds data that was created before accounts were separated. " +
                        "Import it into this account? Your data is copied, not moved."
                )
            },
            confirmButton = {
                Button(
                    enabled = !legacyImportInFlight,
                    onClick = {
                        legacyImportInFlight = true
                        legacyImportScope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    LegacyDataImporter.importIntoCurrentWorkspace(legacyImportContext)
                                }
                            }
                            legacyImportInFlight = false
                            legacyImportPromptVisible = false
                        }
                    }
                ) { Text(if (legacyImportInFlight) "Importing…" else "Import into this account") }
            },
            dismissButton = {
                Button(
                    enabled = !legacyImportInFlight,
                    onClick = {
                        legacyImportScope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    LegacyDataImporter.declineImportForever(legacyImportContext)
                                }
                            }
                            legacyImportPromptVisible = false
                        }
                    }
                ) { Text(stringResource(R.string.ui_no_never_ask_again)) }
            }
        )
    }

    LaunchedEffect(settings.onboardingCompleted, sessionAuthenticated, currentRoute) {
        // Previously this ignored authentication entirely, so a signed-out upgrade could be pushed
        // from the sign-in screen straight into HOME (a login bypass).
        if (sessionAuthenticated && currentRoute == Routes.AUTH_GATE && settings.onboardingCompleted) {
            navController.navigate(PrimaryTab.HOME.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(sessionAuthenticated, currentRoute) {
        // An explicit sign-out must leave the authenticated area immediately: clear the whole back
        // stack so Android Back can never return to the previous dashboard.
        if (!sessionAuthenticated && currentRoute != null && currentRoute != Routes.AUTH_GATE) {
            navController.navigate(Routes.AUTH_GATE) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(cloudUiState.pendingPostAuthNavigation, currentRoute) {
        val pending = cloudUiState.pendingPostAuthNavigation ?: return@LaunchedEffect
        if (currentRoute == Routes.AUTH_GATE) return@LaunchedEffect
        viewModel.cloudController.clearPendingNavigation()
        when (pending) {
            `in`.evorez.executing.domain.engine.StartupDestination.ONBOARDING -> {
                navController.navigate(Routes.ONBOARDING) {
                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                }
            }
            `in`.evorez.executing.domain.engine.StartupDestination.HOME -> {
                navController.navigate(PrimaryTab.HOME.route) {
                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                }
            }
            `in`.evorez.executing.domain.engine.StartupDestination.AUTH_GATE -> {
                navController.navigate(Routes.AUTH_GATE) {
                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                }
            }
        }
    }

    `in`.evorez.executing.ui.screens.auth.CloudAccountModalHost(
        controller = viewModel.cloudController,
        uiState = cloudUiState
    )
}

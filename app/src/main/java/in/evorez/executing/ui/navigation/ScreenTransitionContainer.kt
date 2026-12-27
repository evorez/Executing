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

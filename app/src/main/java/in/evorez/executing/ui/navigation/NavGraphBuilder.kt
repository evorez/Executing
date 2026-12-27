package `in`.evorez.executing.ui.navigation

import `in`.evorez.executing.ui.applyTemplateDay
import `in`.evorez.executing.ui.cancelFocusSession
import `in`.evorez.executing.ui.completeCommitmentChallenge
import `in`.evorez.executing.ui.completeOnboarding
import `in`.evorez.executing.ui.deleteCustomTemplate
import `in`.evorez.executing.ui.deletePlannerBlock
import `in`.evorez.executing.ui.deleteTask
import `in`.evorez.executing.ui.dismissCommitmentChallenge
import `in`.evorez.executing.ui.dismissVariableRewardOutcome
import `in`.evorez.executing.ui.ensureRemindersEnabled
import `in`.evorez.executing.ui.finishFocusSession
import `in`.evorez.executing.ui.logTrackerValue
import `in`.evorez.executing.ui.pauseFocus
import `in`.evorez.executing.ui.rescheduleCommitmentChallenge
import `in`.evorez.executing.ui.rolloverOnceTasks
import `in`.evorez.executing.ui.saveCustomTemplate
import `in`.evorez.executing.ui.savePlannerBlock
import `in`.evorez.executing.ui.saveTask
import `in`.evorez.executing.ui.startOrResumeFocus
import `in`.evorez.executing.ui.toggleTask
import `in`.evorez.executing.ui.updateSettings
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakFreezeEvaluationResult
import `in`.evorez.executing.domain.engine.StreakIntelligenceSummary
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.screens.aura.AuraEditionRoot
import `in`.evorez.executing.ui.screens.focus.FocusControllerCallbacks
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.screens.habits.HabitDetailScreen
import `in`.evorez.executing.ui.screens.habits.RoutinesScreen
import `in`.evorez.executing.ui.screens.home.HomeScreen
import `in`.evorez.executing.ui.screens.inbox.InboxScreen
import `in`.evorez.executing.ui.screens.journal.DailyDebriefScreen
import `in`.evorez.executing.ui.screens.journal.DigitalDiaryHostScreen
import `in`.evorez.executing.ui.screens.library.BookDetailsScreen
import `in`.evorez.executing.ui.screens.library.BookReaderScreen
import `in`.evorez.executing.ui.screens.library.LibraryHomeScreen
import `in`.evorez.executing.ui.screens.lumina.LuminaEditionRoot
import `in`.evorez.executing.ui.screens.mochi.MochiEditionRoot
import `in`.evorez.executing.ui.screens.neon.NeonEditionRoot
import `in`.evorez.executing.ui.screens.onboarding.OnboardingScreen
import `in`.evorez.executing.ui.screens.planner.CalendarScreen
import `in`.evorez.executing.ui.screens.planner.GoalDetailScreen
import `in`.evorez.executing.ui.screens.planner.GoalsScreen
import `in`.evorez.executing.ui.screens.rewards.PremiumPlansScreen
import `in`.evorez.executing.ui.screens.rewards.RanksAndRewardsScreen
import `in`.evorez.executing.ui.screens.rewards.StreakDetailsScreen
import `in`.evorez.executing.ui.screens.settings.AboutScreen
import `in`.evorez.executing.ui.screens.settings.AccountCloudBackupScreen
import `in`.evorez.executing.ui.screens.settings.AppearanceStudioScreen
import `in`.evorez.executing.ui.screens.settings.BackupRestoreScreen
import `in`.evorez.executing.ui.screens.settings.FontStudioScreen
import `in`.evorez.executing.ui.screens.settings.LicensesScreen
import `in`.evorez.executing.ui.screens.settings.NotificationsSettingsScreen
import `in`.evorez.executing.ui.screens.settings.PrivacySecurityScreen
import `in`.evorez.executing.ui.screens.settings.SettingsScreen
import `in`.evorez.executing.ui.screens.stats.StatsScreen
import `in`.evorez.executing.ui.screens.stats.WeeklyReviewScreen
import `in`.evorez.executing.ui.screens.tasks.TasksScreen
import `in`.evorez.executing.ui.screens.templates.TemplatesScreen
import `in`.evorez.executing.ui.screens.timetable.TimetableImportScreen
import `in`.evorez.executing.ui.screens.trackers.TrackersScreen
import `in`.evorez.executing.ui.screens.vertex.VertexEditionRoot
import `in`.evorez.executing.ui.theme.ExecutingColors
import `in`.evorez.executing.widget.HomescreenWidgetsSettingsScreen
import java.time.LocalDate

internal class ExecutingShellNavScope(
    val viewModel: ExecutingViewModel,
    val navController: NavHostController,
    val primaryTabRoutes: Set<String>,
    val activeEntryState: State<NavBackStackEntry?>,
    val visibleEntriesState: State<List<NavBackStackEntry>>,
    val prevCommittedRouteState: State<String?>,
    val reduceMotionState: State<Boolean>,
    val colorsState: State<ExecutingColors>,
    val settingsState: State<AppSettings>,
    val currentDateState: State<LocalDate>,
    val activeHabitsState: State<List<HabitEntity>>,
    val archivedHabitsState: State<List<HabitEntity>>,
    val allHabitsState: State<List<HabitEntity>>,
    val allLogsState: State<List<HabitLogEntity>>,
    val routinesState: State<List<RoutineWithHabits>>,
    val routineCrossRefsState: State<List<RoutineHabitCrossRef>>,
    val goalsState: State<List<GoalWithMilestones>>,
    val allTasksState: State<List<TaskEntity>>,
    val allBlocksState: State<List<PlannerBlockEntity>>,
    val journalEntriesState: State<List<JournalEntryEntity>>,
    val trackersState: State<List<PersonalTrackerEntity>>,
    val trackerLogsState: State<List<TrackerLogEntity>>,
    val focusSessionsState: State<List<FocusSessionEntity>>,
    val customTemplatesState: State<List<CustomTemplateEntity>>,
    val reviewsState: State<List<ReviewRecordEntity>>,
    val inboxItemsState: State<List<InboxItemEntity>>,
    val timetableBatchesState: State<List<TimetableBatchEntity>>,
    val timetableEntriesState: State<List<TimetableEntryEntity>>,
    val timetableOverridesState: State<List<TimetableOccurrenceOverrideEntity>>,
    val executionStreakState: State<ExecutionStreakSummary>,
    val rankingState: State<DisciplineRankingState>,
    val rewardsSnapshotState: State<RewardsEngineSnapshot>,
    val entitlementState: State<EntitlementState>,
    val streakIntelligenceState: State<StreakIntelligenceSummary>,
    val featuredBadgeRankState: State<DisciplineRank?>,
    val voiceAttachmentsState: State<List<VoiceJournalAttachmentEntity>>,
    val commitmentsState: State<List<CommitmentChallengeEntity>>,
    val programEnrollmentsState: State<List<GuidedProgramEnrollmentEntity>>,
    val rewardLedgerEntriesState: State<List<RewardLedgerEntryEntity>>,
    val streakFreezeState: State<StreakFreezeEvaluationResult>,
    val lastVariableRewardOutcomeState: State<VariableRewardOutcome?>,
    val focusCallbacksState: State<FocusControllerCallbacks>,
    val deepLinkStatsTabState: State<Int?>,
    val deepLinkStatsSectionState: State<String?>,
    val deepLinkCalendarDateIsoState: State<String?>,
    val deepLinkTrackerKeyState: State<String?>,
    val onConsumeStatsFocus: () -> Unit,
    val onConsumeCalendarDate: () -> Unit,
    val onConsumeTrackerKey: () -> Unit,
    val navigateToPrimaryTab: (PrimaryTab) -> Unit,
    val onOpenQuickHabitSheet: () -> Unit,
    val onOpenQuickCaptureSheet: () -> Unit,
    val onOpenQuickNumeric: (HabitEntity, String) -> Unit,
    val onOpenSmartPaste: (String) -> Unit,
    val onOpenMarkdownExport: (MarkdownExportScope, Long?) -> Unit
)

internal fun NavGraphBuilder.registerExecutingRoutes(s: ExecutingShellNavScope) {
    registerOnboardingAndHomeRoutes(s)
    registerPlannerAndInboxRoutes(s)
    registerJournalAndGrowthRoutes(s)
    registerSettingsRoutes(s)
}

internal fun NavGraphBuilder.registerOnboardingAndHomeRoutes(s: ExecutingShellNavScope) {
    composable(Routes.AUTH_GATE) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val cloudUiState = s.viewModel.cloudUiState.collectAsStateWithLifecycle().value
            `in`.evorez.executing.ui.screens.auth.GoogleSignInScreen(
                settings = liveSettings,
                controller = s.viewModel.cloudController,
                uiState = cloudUiState,
                onProceedToOnboarding = {
                    s.navController.navigate(Routes.ONBOARDING) {
                        popUpTo(Routes.AUTH_GATE) { inclusive = true }
                    }
                },
                onProceedToHome = {
                    s.navController.navigate(PrimaryTab.HOME.route) {
                        popUpTo(Routes.AUTH_GATE) { inclusive = true }
                    }
                }
            )
        }
    }

    composable(Routes.ONBOARDING) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val liveEntitlementState = s.entitlementState.value
            OnboardingScreen(
                currentBase = liveSettings.baseAppearance,
                currentAccent = liveSettings.accentPalette,
                onPreviewAppearance = { base, accent ->
                    s.viewModel.updateSettings { it.copy(baseAppearance = base, accentPalette = accent) }
                },
                onComplete = { base, accent, name, chosenHabits, enableNotif ->
                    s.viewModel.completeOnboarding(base, accent, name, chosenHabits, enableNotif) { res ->
                        if (res.isSuccess) {
                            s.navController.navigate(PrimaryTab.HOME.route) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    }
                },
                onSkip = {
                    s.viewModel.updateSettings {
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
                    s.navController.navigate(PrimaryTab.HOME.route) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
    }

    composable(PrimaryTab.HOME.route) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val liveActiveHabits = s.activeHabitsState.value
            val liveAllHabits = s.allHabitsState.value
            val liveAllLogs = s.allLogsState.value
            val liveGoals = s.goalsState.value
            val liveAllTasks = s.allTasksState.value
            val liveAllBlocks = s.allBlocksState.value
            val liveRoutines = s.routinesState.value
            val liveJournalEntries = s.journalEntriesState.value
            val liveTrackers = s.trackersState.value
            val liveTrackerLogs = s.trackerLogsState.value
            val liveFocusSessions = s.focusSessionsState.value
            val liveReviews = s.reviewsState.value
            val liveRankingState = s.rankingState.value
            val liveRewardsSnapshot = s.rewardsSnapshotState.value
            val sharedFocusCallbacks = s.focusCallbacksState.value
            val navController = s.navController
            val viewModel = s.viewModel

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
                    onOpenNumericLog = { h, d -> s.onOpenQuickNumeric(h, d) },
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
                    onOpenNumericLog = { h, d -> s.onOpenQuickNumeric(h, d) },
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
                    onOpenNumericLog = { h, d -> s.onOpenQuickNumeric(h, d) },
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
                    onOpenNumericLog = { h, d -> s.onOpenQuickNumeric(h, d) },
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
                    onOpenNumericLog = { h, d -> s.onOpenQuickNumeric(h, d.toString()) },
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
                        viewModel.incrementHabitQuickly(h, s.currentDateState.value.toString(), delta)
                    },
                    onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                    onOpenHabitCreator = s.onOpenQuickHabitSheet,
                    onOpenHabitNumericLog = { h -> s.onOpenQuickNumeric(h, LocalDate.now().toString()) },
                    onOpenTasks = { s.navigateToPrimaryTab(PrimaryTab.TASKS) },
                    onOpenFocus = { navController.navigate(Routes.FOCUS) },
                    onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                    onOpenDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) },
                    onOpenStats = { s.navigateToPrimaryTab(PrimaryTab.STATS) },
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
                    activeCommitments = s.commitmentsState.value,
                    onCompleteCommitment = { viewModel.completeCommitmentChallenge(it) },
                    onDismissCommitment = { viewModel.dismissCommitmentChallenge(it) },
                    lastVariableRewardOutcome = s.lastVariableRewardOutcomeState.value,
                    onDismissVariableReward = { viewModel.dismissVariableRewardOutcome() }
                )
            }
        }
    }

    composable(PrimaryTab.TASKS.route) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val viewModel = s.viewModel
            val navController = s.navController
            TasksScreen(
                activeHabits = s.activeHabitsState.value,
                archivedHabits = s.archivedHabitsState.value,
                allLogs = s.allLogsState.value,
                goals = s.goalsState.value,
                customTemplates = s.customTemplatesState.value,
                deletedBuiltInTemplateIds = liveSettings.deletedBuiltInTemplateIds,
                journalEntries = s.journalEntriesState.value,
                trackers = s.trackersState.value,
                trackerLogs = s.trackerLogsState.value,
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
                    viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = st.deletedBuiltInTemplateIds + id) }
                },
                onRestoreDefaultTemplates = {
                    viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = emptySet()) }
                },
                onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                onOpenGoals = { navController.navigate(Routes.GOALS) },
                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                allTasks = s.allTasksState.value,
                onToggleTask = { viewModel.toggleTask(it) },
                settings = liveSettings,
                onUpdateSettings = { viewModel.updateSettings(it) }
            )
        }
    }

    composable(PrimaryTab.STATS.route) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            val navController = s.navController
            StatsScreen(
                settings = s.settingsState.value,
                activeHabits = s.activeHabitsState.value,
                allHabits = s.allHabitsState.value,
                allLogs = s.allLogsState.value,
                routines = s.routinesState.value,
                goals = s.goalsState.value,
                allTasks = s.allTasksState.value,
                journalEntries = s.journalEntriesState.value,
                trackers = s.trackersState.value,
                trackerLogs = s.trackerLogsState.value,
                focusSessions = s.focusSessionsState.value,
                onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                onUpdateScoreWeights = { w -> viewModel.updateSettings { it.copy(scoreWeights = w) } },
                onUpdateSettings = { viewModel.updateSettings(it) },
                initialPeriodTab = s.deepLinkStatsTabState.value,
                initialSection = s.deepLinkStatsSectionState.value,
                onConsumeInitialFocus = s.onConsumeStatsFocus,
                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
            )
        }
    }

    composable(Routes.WIDGET_INSIGHTS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            val navController = s.navController
            Column(modifier = Modifier.fillMaxSize().background(s.colorsState.value.background)) {
                ExecutingTopBar(title = "Insights", onBack = { navController.popBackStack() })
                StatsScreen(
                    settings = s.settingsState.value,
                    activeHabits = s.activeHabitsState.value,
                    allHabits = s.allHabitsState.value,
                    allLogs = s.allLogsState.value,
                    routines = s.routinesState.value,
                    goals = s.goalsState.value,
                    allTasks = s.allTasksState.value,
                    journalEntries = s.journalEntriesState.value,
                    trackers = s.trackersState.value,
                    trackerLogs = s.trackerLogsState.value,
                    focusSessions = s.focusSessionsState.value,
                    onOpenWeeklyReview = { navController.navigate(Routes.WEEKLY_REVIEW) },
                    onOpenFocus = { navController.navigate(Routes.FOCUS) },
                    onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                    onOpenTrackers = { navController.navigate(Routes.TRACKERS) },
                    onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                    onUpdateScoreWeights = { w -> viewModel.updateSettings { it.copy(scoreWeights = w) } },
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    initialPeriodTab = s.deepLinkStatsTabState.value,
                    initialSection = s.deepLinkStatsSectionState.value,
                    onConsumeInitialFocus = s.onConsumeStatsFocus,
                    onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
                )
            }
        }
    }

    composable(Routes.WIDGET_TASKS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val viewModel = s.viewModel
            val navController = s.navController
            Column(modifier = Modifier.fillMaxSize().background(s.colorsState.value.background)) {
                ExecutingTopBar(title = "Tasks & Habits", onBack = { navController.popBackStack() })
                TasksScreen(
                    activeHabits = s.activeHabitsState.value,
                    archivedHabits = s.archivedHabitsState.value,
                    allLogs = s.allLogsState.value,
                    goals = s.goalsState.value,
                    customTemplates = s.customTemplatesState.value,
                    deletedBuiltInTemplateIds = liveSettings.deletedBuiltInTemplateIds,
                    journalEntries = s.journalEntriesState.value,
                    trackers = s.trackersState.value,
                    trackerLogs = s.trackerLogsState.value,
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
                        viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = st.deletedBuiltInTemplateIds + id) }
                    },
                    onRestoreDefaultTemplates = {
                        viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = emptySet()) }
                    },
                    onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
                    onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) },
                    onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenGoals = { navController.navigate(Routes.GOALS) },
                    onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                    allTasks = s.allTasksState.value,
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
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val habitId = entry.arguments?.getLong("habitId") ?: -1L
            val habit = s.allHabitsState.value.firstOrNull { it.id == habitId }
            val hLogs = s.allLogsState.value.filter { it.habitId == habitId }
            val viewModel = s.viewModel
            HabitDetailScreen(
                habit = habit,
                logs = hLogs,
                goals = s.goalsState.value,
                trackers = s.trackersState.value,
                trackerLogs = s.trackerLogsState.value,
                onBack = { s.navController.popBackStack() },
                onToggleDate = { h, d -> viewModel.toggleHabit(h, d) },
                onLogValueDate = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                onSaveHabit = { viewModel.saveHabit(it) },
                onArchive = { id, arch -> viewModel.setHabitArchived(id, arch) },
                onDelete = { viewModel.deleteHabit(it) },
                commitments = s.commitmentsState.value.filter { it.habitId == habitId },
                onCompleteCommitment = { viewModel.completeCommitmentChallenge(it) },
                onRescheduleCommitment = { viewModel.rescheduleCommitmentChallenge(it) },
                onDismissCommitment = { viewModel.dismissCommitmentChallenge(it) }
            )
        }
    }
}

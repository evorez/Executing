package `in`.evorez.executing.ui.navigation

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

private fun NavGraphBuilder.registerOnboardingAndHomeRoutes(s: ExecutingShellNavScope) {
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
                    onDismissVariableReward = { viewModel.dismissVariableRewardOutcome() },
                    focusSessions = s.focusSessionsState.value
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
                onUpdateSettings = { viewModel.updateSettings(it) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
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
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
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

private fun NavGraphBuilder.registerPlannerAndInboxRoutes(s: ExecutingShellNavScope) {
    composable(Routes.ROUTINES) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            RoutinesScreen(
                routines = s.routinesState.value,
                routineCrossRefs = s.routineCrossRefsState.value,
                activeHabits = s.activeHabitsState.value,
                allLogs = s.allLogsState.value,
                onBack = { s.navController.popBackStack() },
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
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            GoalsScreen(
                goals = s.goalsState.value,
                habits = s.activeHabitsState.value,
                logs = s.allLogsState.value,
                tasks = s.allTasksState.value,
                onBack = { s.navController.popBackStack() },
                onOpenGoalDetail = { id -> s.navController.navigate(Routes.goalDetail(id)) },
                onSaveGoal = { g, milestones -> s.viewModel.saveGoal(g, milestones) }
            )
        }
    }

    composable(
        route = Routes.GOAL_DETAIL,
        arguments = listOf(navArgument("goalId") { type = NavType.LongType })
    ) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val goalId = entry.arguments?.getLong("goalId") ?: -1L
            val gwm = s.goalsState.value.firstOrNull { it.goal.id == goalId }
            val viewModel = s.viewModel
            GoalDetailScreen(
                goalWithMilestones = gwm,
                habits = s.activeHabitsState.value,
                logs = s.allLogsState.value,
                tasks = s.allTasksState.value,
                onBack = { s.navController.popBackStack() },
                onSaveGoal = { viewModel.saveGoal(it) },
                onAddMilestone = { id, title -> viewModel.addMilestone(id, title) },
                onToggleMilestone = { viewModel.toggleMilestone(it) },
                onDeleteMilestone = { viewModel.deleteMilestone(it) },
                onDeleteGoal = { viewModel.deleteGoal(it) },
                onStartFocus = {
                    gwm?.goal?.let { viewModel.prepareFocusForGoal(it) }
                    s.navController.navigate(Routes.FOCUS)
                }
            )
        }
    }

    composable(Routes.CALENDAR) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val viewModel = s.viewModel
            val navController = s.navController
            CalendarScreen(
                habits = s.allHabitsState.value,
                logs = s.allLogsState.value,
                tasks = s.allTasksState.value,
                blocks = s.allBlocksState.value,
                journalEntries = s.journalEntriesState.value,
                trackers = s.trackersState.value,
                trackerLogs = s.trackerLogsState.value,
                focusSessions = s.focusSessionsState.value,
                goals = s.goalsState.value,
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
                initialDateIso = s.deepLinkCalendarDateIsoState.value,
                onConsumeInitialDate = s.onConsumeCalendarDate,
                timetableBatches = s.timetableBatchesState.value,
                timetableEntries = s.timetableEntriesState.value,
                timetableOverrides = s.timetableOverridesState.value,
                onOpenTimetableImport = { navController.navigate(Routes.TIMETABLE_IMPORT) },
                onSkipTimetableDate = { id, d -> viewModel.skipTimetableOccurrenceForDate(id, d) },
                onUnskipTimetableDate = { id, d -> viewModel.unskipTimetableOccurrenceForDate(id, d) },
                onEditTimetableSingle = { id, d, subj, r, i, st, en ->
                    viewModel.editTimetableSingleOccurrence(id, d, subj, r, i, st, en)
                },
                onEditTimetableFuture = { id, d, subj, r, i, st, en, rem, off ->
                    viewModel.editTimetableFutureOccurrences(id, d, subj, r, i, st, en, rem, off)
                },
                onSetTimetableBatchPaused = { id, p -> viewModel.setTimetableBatchPaused(id, p) },
                onSetTimetableBatchArchived = { id, a -> viewModel.setTimetableBatchArchived(id, a) },
                onDeleteTimetableBatch = { id -> viewModel.deleteTimetableBatch(id) }
            )
        }
    }

    composable(Routes.INBOX) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val todayIso = s.currentDateState.value.toString()
            val viewModel = s.viewModel
            InboxScreen(
                items = s.inboxItemsState.value,
                todayIso = todayIso,
                isEveningReviewMode = false,
                onBack = { s.navController.popBackStack() },
                onOpenQuickCapture = s.onOpenQuickCaptureSheet,
                onOpenSmartImport = { s.onOpenSmartPaste(todayIso) },
                onUpdateItem = { viewModel.updateInboxItem(it) },
                onTogglePin = { viewModel.toggleInboxPin(it) },
                onDeleteItem = { viewModel.deleteInboxItem(it) },
                onBulkDelete = { viewModel.deleteInboxItems(it) },
                onBulkSetKind = { ids, k -> viewModel.bulkSetInboxKind(ids, k) },
                onConvertToTasks = { list, d, top3 -> viewModel.convertInboxItemsToTasks(list, d, isTopThree = top3) },
                onConvertToHabit = { item, sched -> viewModel.convertInboxItemToHabit(item, sched) },
                onConvertToJournal = { list, d -> viewModel.convertInboxItemsToJournal(list, d) }
            )
        }
    }

    composable(Routes.INBOX_REVIEW) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val todayIso = s.currentDateState.value.toString()
            val viewModel = s.viewModel
            InboxScreen(
                items = s.inboxItemsState.value,
                todayIso = todayIso,
                isEveningReviewMode = true,
                onBack = { s.navController.popBackStack() },
                onOpenQuickCapture = s.onOpenQuickCaptureSheet,
                onOpenSmartImport = { s.onOpenSmartPaste(todayIso) },
                onUpdateItem = { viewModel.updateInboxItem(it) },
                onTogglePin = { viewModel.toggleInboxPin(it) },
                onDeleteItem = { viewModel.deleteInboxItem(it) },
                onBulkDelete = { viewModel.deleteInboxItems(it) },
                onBulkSetKind = { ids, k -> viewModel.bulkSetInboxKind(ids, k) },
                onConvertToTasks = { list, d, top3 -> viewModel.convertInboxItemsToTasks(list, d, isTopThree = top3) },
                onConvertToHabit = { item, sched -> viewModel.convertInboxItemToHabit(item, sched) },
                onConvertToJournal = { list, d -> viewModel.convertInboxItemsToJournal(list, d) },
                onDismissEveningReview = {
                    viewModel.dismissEveningInboxReviewForToday()
                    s.navController.popBackStack()
                }
            )
        }
    }

    composable(Routes.TIMETABLE_IMPORT) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            TimetableImportScreen(
                existingEntries = s.timetableEntriesState.value,
                existingBlocks = s.allBlocksState.value,
                todayIso = s.currentDateState.value.toString(),
                existingBatches = s.timetableBatchesState.value,
                existingOverrides = s.timetableOverridesState.value,
                onBack = { s.navController.popBackStack() },
                onImportBatch = { name, src, entries, fromIso, untilIso ->
                    s.viewModel.importTimetableBatch(name, src, entries, fromIso, untilIso)
                },
                onUpdateBatch = { batchId, name, entries, fromIso, untilIso ->
                    s.viewModel.updateTimetableBatch(batchId, name, entries, fromIso, untilIso)
                },
                onSetBatchPaused = { batchId, paused ->
                    s.viewModel.setTimetableBatchPaused(batchId, paused)
                },
                onSetBatchArchived = { batchId, archived ->
                    s.viewModel.setTimetableBatchArchived(batchId, archived)
                },
                onDeleteBatch = { batchId ->
                    s.viewModel.deleteTimetableBatch(batchId)
                },
                onSkipOccurrenceDate = { entryId, dateIso ->
                    s.viewModel.skipTimetableOccurrenceForDate(entryId, dateIso)
                },
                onUnskipOccurrenceDate = { entryId, dateIso ->
                    s.viewModel.unskipTimetableOccurrenceForDate(entryId, dateIso)
                },
                onEditSingleOccurrence = { entryId, dateIso, subj, rm, inst, st, en ->
                    s.viewModel.editTimetableSingleOccurrence(entryId, dateIso, subj, rm, inst, st, en)
                },
                onEditFutureOccurrence = { entryId, dateIso, subj, rm, inst, st, en, rem, off ->
                    s.viewModel.editTimetableFutureOccurrences(entryId, dateIso, subj, rm, inst, st, en, rem, off)
                }
            )
        }
    }

    composable(Routes.FOCUS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val viewModel = s.viewModel
            FocusScreen(
                settings = liveSettings,
                habits = s.activeHabitsState.value,
                tasks = s.allTasksState.value,
                goals = s.goalsState.value,
                sessions = s.focusSessionsState.value,
                onBack = { s.navController.popBackStack() },
                onStartOrResume = { m, p, sec, hId, tId, gId, lbl ->
                    viewModel.startOrResumeFocus(m, p, sec, hId, tId, gId, lbl)
                },
                onPause = { viewModel.pauseFocus() },
                onFinish = { completed, updateHabit -> viewModel.finishFocusSession(completed, updateHabit) },
                onCancel = { viewModel.cancelFocusSession() },
                onUpdateSettings = { viewModel.updateSettings(it) },
                showBackButton = !(liveSettings.appEdition == AppEdition.CLASSIC && liveSettings.focusShowInNavbar),
                focusCallbacks = s.focusCallbacksState.value
            )
        }
    }
}

private fun NavGraphBuilder.registerJournalAndGrowthRoutes(s: ExecutingShellNavScope) {
    composable(Routes.JOURNAL) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            val liveSettings = s.settingsState.value
            val diaryNotebooks = viewModel.diaryNotebooks.collectAsStateWithLifecycle().value
            val diaryEntryMeta = viewModel.diaryEntryMeta.collectAsStateWithLifecycle().value
            val diaryAttachments = viewModel.diaryAttachments.collectAsStateWithLifecycle().value
            val diaryDecorations = viewModel.diaryDecorations.collectAsStateWithLifecycle().value
            val diarySketches = viewModel.diarySketches.collectAsStateWithLifecycle().value
            val diaryBookmarks = viewModel.diaryBookmarks.collectAsStateWithLifecycle().value
            val diaryTemplates = viewModel.diaryTemplates.collectAsStateWithLifecycle().value
            val diaryDrafts = viewModel.diaryDrafts.collectAsStateWithLifecycle().value
            val unlockedMap = viewModel.unlockedNotebookAtMs.collectAsStateWithLifecycle().value
            `in`.evorez.executing.ui.screens.journal.DigitalDiaryHostScreen(
                notebooks = diaryNotebooks,
                entries = s.journalEntriesState.value,
                entryMetaList = diaryEntryMeta,
                attachments = diaryAttachments,
                decorations = diaryDecorations,
                sketches = diarySketches,
                bookmarks = diaryBookmarks,
                voiceAttachments = s.voiceAttachmentsState.value,
                drafts = diaryDrafts,
                customTemplates = diaryTemplates,
                diarySettings = liveSettings.diaryV1,
                entitlementState = s.entitlementState.value,
                unlockedNotebookAtMs = unlockedMap,
                todayIso = s.currentDateState.value.toString(),
                reduceMotion = s.reduceMotionState.value,
                liteMode = liveSettings.liteMode,
                encryptAtRest = liveSettings.voiceJournalEncryptFiles || liveSettings.appLockEnabled,
                appLockEnabled = liveSettings.appLockEnabled,
                onEnsureDefaultNotebook = { viewModel.ensureDefaultDiaryNotebook() },
                onMarkNotebookUnlocked = { viewModel.markNotebookUnlocked(it) },
                onLockNotebookSession = { viewModel.lockNotebookSession(it) },
                onSaveNotebook = { viewModel.saveDiaryNotebook(it) },
                onDuplicateNotebookStructure = { viewModel.duplicateDiaryNotebookStructure(it) },
                onTrashNotebook = { viewModel.trashDiaryNotebook(it) },
                onRestoreNotebook = { viewModel.restoreDiaryNotebook(it) },
                onPermanentDeleteNotebook = { id, moveTarget -> viewModel.permanentlyDeleteDiaryNotebook(id, moveTarget) },
                onSaveEntryImmediate = { e, m -> viewModel.saveDiaryEntryImmediate(e, m) },
                onMoveEntryToNotebook = { entryId, targetNb -> viewModel.moveDiaryEntryToNotebook(entryId, targetNb) },
                onTrashEntry = { viewModel.trashDiaryEntry(it) },
                onSaveAttachment = { viewModel.saveDiaryAttachment(it) },
                onDeleteAttachment = { viewModel.deleteDiaryAttachment(it) },
                onSaveDecoration = { viewModel.saveDiaryDecoration(it) },
                onDeleteDecoration = { viewModel.deleteDiaryDecoration(it) },
                onSaveSketch = { viewModel.saveDiarySketch(it) },
                onDeleteSketch = { viewModel.deleteDiarySketch(it) },
                onSaveBookmark = { viewModel.saveDiaryBookmark(it) },
                onSaveTemplate = { viewModel.saveDiaryTemplate(it) },
                onDeleteTemplate = { viewModel.deleteDiaryTemplate(it) },
                onSaveDraft = { viewModel.saveDiaryDraft(it) },
                onDeleteDraft = { viewModel.deleteDiaryDraft(it) },
                onSaveVoiceAttachment = { entryId, dateIso, tempFile, dur, title ->
                    viewModel.saveVoiceAttachmentFromTempFile(entryId, dateIso, tempFile, dur, title)
                },
                onRenameVoiceAttachment = { attId, title ->
                    viewModel.renameVoiceAttachmentById(attId, title)
                },
                onDeleteVoiceAttachment = { viewModel.deleteVoiceAttachment(it) },
                onUndoDeleteVoiceAttachment = { viewModel.undoDeleteVoiceAttachment(it) },
                onApplyReflectionAsTask = { t, eid -> viewModel.applyDiaryReflectionAsTask(t, eid) },
                onApplyReflectionAsHabit = { t, eid -> viewModel.applyDiaryReflectionAsHabit(t, eid) },
                onApplyReflectionAsGoal = { t, eid -> viewModel.applyDiaryReflectionAsGoal(t, eid) },
                onOpenFocusFromEntry = { s.navController.navigate(Routes.FOCUS) },
                onUpdateDiarySettings = { viewModel.updateDiarySettings(it) },
                onShowMessage = { viewModel.emitDiaryMessage(it) }
            )
        }
    }

    composable(Routes.DAILY_DEBRIEF) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            DailyDebriefScreen(
                habits = s.activeHabitsState.value,
                logs = s.allLogsState.value,
                entries = s.journalEntriesState.value,
                onBack = { s.navController.popBackStack() },
                onSaveDebrief = { d, w, st, l, imp, mood, done ->
                    s.viewModel.saveDailyDebrief(d, w, st, l, imp, mood, done)
                }
            )
        }
    }

    composable(Routes.TRACKERS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            TrackersScreen(
                trackers = s.trackersState.value,
                trackerLogs = s.trackerLogsState.value,
                onBack = { s.navController.popBackStack() },
                onSetEnabled = { t, e -> viewModel.setTrackerEnabled(t, e) },
                onLogValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                onDeleteLog = { id, d -> viewModel.deleteTrackerLog(id, d) },
                onUpdateTarget = { t, target -> viewModel.updateTrackerTarget(t, target) },
                onSaveCustomTracker = { viewModel.saveCustomTracker(it) },
                onDeleteCustomTracker = { viewModel.deleteCustomTracker(it) },
                initialTrackerKey = s.deepLinkTrackerKeyState.value,
                onConsumeInitialTrackerKey = s.onConsumeTrackerKey
            )
        }
    }

    composable(Routes.TEMPLATES) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            TemplatesScreen(
                activeHabits = s.activeHabitsState.value,
                customTemplates = s.customTemplatesState.value,
                deletedBuiltInIds = s.settingsState.value.deletedBuiltInTemplateIds,
                onBack = { s.navController.popBackStack() },
                onImportTemplate = { tpl, h, b, r -> viewModel.importTemplate(tpl, h, b, r) },
                onImportTemplateWithLinks = { tpl, h, b, r, links -> viewModel.importTemplate(tpl, h, b, r, links) },
                onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                onDuplicateCustomTemplate = { viewModel.duplicateCustomTemplate(it) },
                onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) },
                onDeleteBuiltInTemplate = { id ->
                    viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = st.deletedBuiltInTemplateIds + id) }
                },
                onRestoreDefaultTemplates = {
                    viewModel.updateSettings { st -> st.copy(deletedBuiltInTemplateIds = emptySet()) }
                },
                programEnrollments = s.programEnrollmentsState.value,
                onStartProgram = { prog, slot, reminder, habitIds, maxActive ->
                    viewModel.startGuidedProgram(prog, slot, reminder, habitIds, maxActive)
                },
                onUpdateProgramEnrollment = { viewModel.updateGuidedProgramEnrollment(it) }
            )
        }
    }

    composable(Routes.LIBRARY) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            LibraryHomeScreen(
                viewModel = s.viewModel,
                onBack = { s.navController.popBackStack() },
                onOpenBookDetails = { bookId ->
                    s.navController.navigate(Routes.libraryBookDetail(bookId)) { launchSingleTop = true }
                },
                onOpenReader = { bookId, secId, para, offset ->
                    s.navController.navigate(Routes.libraryReader(bookId, secId, para ?: 0, offset ?: 0)) { launchSingleTop = true }
                }
            )
        }
    }

    composable(
        route = Routes.LIBRARY_BOOK_DETAIL,
        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
    ) { entry ->
        val bookId = entry.arguments?.getString("bookId").orEmpty()
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            BookDetailsScreen(
                bookId = bookId,
                viewModel = s.viewModel,
                onBack = { s.navController.popBackStack() },
                onOpenReader = { bid, secId ->
                    s.navController.navigate(Routes.libraryReader(bid, secId)) { launchSingleTop = true }
                }
            )
        }
    }

    composable(
        route = Routes.LIBRARY_READER,
        arguments = listOf(
            navArgument("bookId") { type = NavType.StringType },
            navArgument("sectionId") { type = NavType.StringType; defaultValue = "" },
            navArgument("para") { type = NavType.IntType; defaultValue = 0 },
            navArgument("offset") { type = NavType.IntType; defaultValue = 0 }
        )
    ) { entry ->
        val bookId = entry.arguments?.getString("bookId").orEmpty()
        val sectionId = entry.arguments?.getString("sectionId")?.takeIf { it.isNotBlank() }
        val para = entry.arguments?.getInt("para") ?: 0
        val offset = entry.arguments?.getInt("offset") ?: 0
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            BookReaderScreen(
                bookId = bookId,
                initialSectionId = sectionId,
                initialParagraphIndex = para,
                initialCharOffset = offset,
                viewModel = s.viewModel,
                onBack = { s.navController.popBackStack() },
                onOpenDetails = { bid ->
                    s.navController.navigate(Routes.libraryBookDetail(bid)) { launchSingleTop = true }
                }
            )
        }
    }

    composable(Routes.WEEKLY_REVIEW) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            WeeklyReviewScreen(
                habits = s.activeHabitsState.value,
                logs = s.allLogsState.value,
                tasks = s.allTasksState.value,
                goals = s.goalsState.value,
                focusSessions = s.focusSessionsState.value,
                existingReviews = s.reviewsState.value,
                onBack = { s.navController.popBackStack() },
                onSaveReview = { viewModel.saveWeeklyReview(it) },
                onExportPng = { viewModel.exportReportPng(it) },
                onExportPdf = { viewModel.exportReportPdf(it) }
            )
        }
    }

    composable(Routes.RANKS_REWARDS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val liveSettings = s.settingsState.value
            val viewModel = s.viewModel
            val navController = s.navController
            val phase4Actions = `in`.evorez.executing.ui.components.LocalPhase4Actions.current
            RanksAndRewardsScreen(
                executionStreak = s.executionStreakState.value,
                rankingState = s.rankingState.value,
                rewardsSnapshot = s.rewardsSnapshotState.value,
                entitlementState = s.entitlementState.value,
                onBack = { navController.popBackStack() },
                onClaimReward = { rewardId -> viewModel.claimReward(rewardId) },
                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                onOpenStreakDetails = {
                    navController.navigate(Routes.STREAK_DETAILS) {
                        launchSingleTop = true
                    }
                },
                featuredBadgeRank = s.featuredBadgeRankState.value,
                onSelectFeaturedBadge = { rank -> viewModel.setFeaturedBadgeRank(rank) },
                maxAuraEnabled = liveSettings.maxAuraEnabled,
                onToggleMaxAura = { enabled -> viewModel.setMaxAuraEnabled(enabled) },
                activeEdition = liveSettings.appEdition,
                rewardLedgerEntries = s.rewardLedgerEntriesState.value,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onClaimRewardWithAlternative = { rewardId, claimAlt ->
                    viewModel.claimReward(rewardId, claimAsAlternative = claimAlt)
                }
            )
        }
    }

    composable(Routes.STREAK_DETAILS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            StreakDetailsScreen(
                intelligence = s.streakIntelligenceState.value,
                rankingState = s.rankingState.value,
                onBack = { s.navController.popBackStack() },
                onOpenRanksAndRewards = {
                    s.navController.navigate(Routes.RANKS_REWARDS) {
                        launchSingleTop = true
                    }
                },
                streakFreezeEval = s.streakFreezeState.value,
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
                },
                onStartRecoveryChallenge = { dateIso ->
                    viewModel.startStreakRecoveryChallenge(dateIso)
                }
            )
        }
    }

    composable(Routes.PREMIUM_PLANS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            PremiumPlansScreen(
                entitlementState = s.entitlementState.value,
                onBack = { s.navController.popBackStack() },
                onOpenRanksAndRewards = { s.navController.navigate(Routes.RANKS_REWARDS) },
                activeEdition = s.settingsState.value.appEdition
            )
        }
    }
}

private fun NavGraphBuilder.registerSettingsRoutes(s: ExecutingShellNavScope) {
    composable(Routes.SETTINGS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val navController = s.navController
            SettingsScreen(
                settings = s.settingsState.value,
                onBack = { navController.popBackStack() },
                onOpenAppearance = { navController.navigate(Routes.APPEARANCE_STUDIO) },
                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS_SETTINGS) },
                onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                onOpenAccountCloudBackup = { navController.navigate(Routes.ACCOUNT_CLOUD_BACKUP) },
                onOpenPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                onOpenTemplates = { navController.navigate(Routes.TEMPLATES) },
                onUpdateSettings = { s.viewModel.updateSettings(it) },
                onOpenRanksAndRewards = { navController.navigate(Routes.RANKS_REWARDS) },
                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) },
                onOpenHomescreenWidgets = { navController.navigate(Routes.HOMESCREEN_WIDGETS) },
                onOpenFocus = { navController.navigate(Routes.FOCUS) },
                onOpenMarkdownExport = { s.onOpenMarkdownExport(MarkdownExportScope.DAILY_EXECUTION, null) }
            )
        }
    }

    composable(Routes.HOMESCREEN_WIDGETS) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            HomescreenWidgetsSettingsScreen(
                settings = s.settingsState.value,
                onBack = { s.navController.popBackStack() },
                onUpdateSettings = { s.viewModel.updateSettings(it) },
                onOpenPremiumPlans = { s.navController.navigate(Routes.PREMIUM_PLANS) }
            )
        }
    }

    composable(Routes.APPEARANCE_STUDIO) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            val navController = s.navController
            AppearanceStudioScreen(
                settings = s.settingsState.value,
                onBack = { navController.popBackStack() },
                onOpenFontStudio = { navController.navigate(Routes.FONT_STUDIO) },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onResetAppearance = { viewModel.updateSettings { it.withResetAppearance() } },
                onOpenPremiumPlans = { navController.navigate(Routes.PREMIUM_PLANS) }
            )
        }
    }

    composable(Routes.FONT_STUDIO) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            FontStudioScreen(
                settings = s.settingsState.value,
                onBack = { s.navController.popBackStack() },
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
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            NotificationsSettingsScreen(
                settings = s.settingsState.value,
                onBack = { s.navController.popBackStack() },
                onUpdateSettings = { s.viewModel.updateSettings(it) }
            )
        }
    }

    composable(Routes.BACKUP_RESTORE) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            BackupRestoreScreen(
                habitCount = s.allHabitsState.value.size,
                logCount = s.allLogsState.value.size,
                journalCount = s.journalEntriesState.value.size,
                onBack = { s.navController.popBackStack() },
                onCreateEncryptedBackup = { pwdChars -> viewModel.buildEncryptedBackup(pwdChars) },
                onCreateBackupJson = { viewModel.buildBackupJson() },
                onCreateEncryptedBackupWithVoice = { pwdChars, includeVoice ->
                    viewModel.buildEncryptedBackup(pwdChars, includeVoiceAudio = includeVoice)
                },
                onCreateBackupJsonWithVoice = { includeVoice ->
                    viewModel.buildBackupJson(includeVoiceAudio = includeVoice)
                },
                onOpenMarkdownExport = { s.onOpenMarkdownExport(MarkdownExportScope.DAILY_EXECUTION, null) },
                onCreateCsv = { viewModel.buildCsvExport() },
                onInspectBackupFormat = { raw -> viewModel.inspectBackupFormat(raw) },
                onValidateEncryptedBackup = { raw, pwdChars -> viewModel.validateEncryptedBackup(raw, pwdChars) },
                onValidateBackup = { viewModel.validateBackup(it) },
                onRestoreEncryptedBackup = { raw, pwdChars, mode -> viewModel.restoreEncryptedBackup(raw, pwdChars, mode) },
                onRestoreBackup = { raw, mode -> viewModel.restoreBackup(raw, mode) },
                onRecordLocalBackupSaved = { viewModel.recordLocalBackupTimestamp() },
                onClearAllData = {
                    viewModel.updateSmartPasteDraft(null)
                    viewModel.clearAllData()
                },
                settings = s.settingsState.value,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onOpenAccountCloudBackup = { s.navController.navigate(Routes.ACCOUNT_CLOUD_BACKUP) },
                // Re-schedules the Drive worker through the controller, never by poking prefs directly.
                onSetAutoBackup = { enabled ->
                    viewModel.cloudController.updateCloudBackupPreferences(autoEnabled = enabled)
                }
            )
        }
    }

    composable(Routes.ACCOUNT_CLOUD_BACKUP) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            val viewModel = s.viewModel
            val cloudUiState = viewModel.cloudUiState.collectAsStateWithLifecycle().value
            AccountCloudBackupScreen(
                settings = s.settingsState.value,
                controller = viewModel.cloudController,
                uiState = cloudUiState,
                onUpdateSettings = { viewModel.updateSettings(it) },
                onOpenManualBackups = { s.navController.navigate(Routes.BACKUP_RESTORE) },
                onBack = { s.navController.popBackStack() }
            )
        }
    }

    composable(Routes.PRIVACY_SECURITY) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            PrivacySecurityScreen(
                settings = s.settingsState.value,
                onBack = { s.navController.popBackStack() },
                onUpdateSettings = { s.viewModel.updateSettings(it) }
            )
        }
    }

    composable(Routes.ABOUT) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            AboutScreen(
                onBack = { s.navController.popBackStack() },
                onOpenLicenses = { s.navController.navigate(Routes.LICENSES) }
            )
        }
    }

    composable(Routes.LICENSES) { entry ->
        ScreenTransitionContainer(
            this, entry, s.activeEntryState.value, s.visibleEntriesState.value,
            s.primaryTabRoutes, s.prevCommittedRouteState.value, s.reduceMotionState.value
        ) {
            LicensesScreen(onBack = { s.navController.popBackStack() })
        }
    }
}

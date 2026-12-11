package `in`.evorez.executing.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.screens.habits.DailyGridScreen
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
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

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
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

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

    fun navigateToPrimaryTab(tab: PrimaryTab) {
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

    val startDest = if (settings.onboardingCompleted) PrimaryTab.HOME.route else Routes.ONBOARDING

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = startDest,
            enterTransition = {
                if (settings.reducedMotion) fadeIn(androidx.compose.animation.core.tween(0))
                else fadeIn(androidx.compose.animation.core.tween(180))
            },
            exitTransition = {
                if (settings.reducedMotion) fadeOut(androidx.compose.animation.core.tween(0))
                else fadeOut(androidx.compose.animation.core.tween(140))
            }
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    currentBase = settings.baseAppearance,
                    currentAccent = settings.accentPalette,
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
                    settings = settings,
                    activeHabits = activeHabits,
                    allLogs = allLogs,
                    goals = goals,
                    allTasks = allTasks,
                    allBlocks = allBlocks,
                    trackers = trackers,
                    trackerLogs = trackerLogs,
                    reviews = reviews,
                    onToggleHabit = { viewModel.toggleHabit(it) },
                    onLogHabitDelta = { h, delta ->
                        val todayIso = LocalDate.now().toString()
                        val cur = allLogs.firstOrNull { it.habitId == h.id && it.dateIso == todayIso }?.recordedValue ?: 0.0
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
                        val moodTracker = trackers.firstOrNull { it.key == "mood" }
                        if (moodTracker != null) {
                            viewModel.logTrackerValue(moodTracker.id, LocalDate.now().toString(), level.toDouble())
                        }
                    },
                    onUpdateSettings = { viewModel.updateSettings(it) }
                )
            }

            composable(PrimaryTab.HABITS.route) {
                HabitsScreen(
                    activeHabits = activeHabits,
                    archivedHabits = archivedHabits,
                    allLogs = allLogs,
                    goals = goals,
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
                    onOpenDailyGrid = { navController.navigate(Routes.DAILY_GRID) },
                    onOpenRoutines = { navController.navigate(Routes.ROUTINES) },
                    onOpenTemplates = { navController.navigate(Routes.TEMPLATES) }
                )
            }

            composable(PrimaryTab.PLANNER.route) {
                PlannerScreen(
                    allTasks = allTasks,
                    allBlocks = allBlocks,
                    activeHabits = activeHabits,
                    goals = goals,
                    customTemplates = customTemplates,
                    onSaveTask = { viewModel.saveTask(it) },
                    onToggleTask = { viewModel.toggleTask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) },
                    onRolloverTasks = { ids, target -> viewModel.rolloverTasks(ids, target) },
                    onSaveBlock = { viewModel.savePlannerBlock(it) },
                    onDeleteBlock = { viewModel.deletePlannerBlock(it) },
                    onApplyTemplateDay = { tpl, dateIso ->
                        tpl.timeBlocks.forEach { b ->
                            viewModel.savePlannerBlock(
                                `in`.evorez.executing.data.db.PlannerBlockEntity(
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
                    settings = settings,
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
                val habit = allHabits.firstOrNull { it.id == habitId }
                val hLogs = allLogs.filter { it.habitId == habitId }
                HabitDetailScreen(
                    habit = habit,
                    logs = hLogs,
                    goals = goals,
                    onBack = { navController.popBackStack() },
                    onToggleDate = { h, d -> viewModel.toggleHabit(h, d) },
                    onLogValueDate = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                    onSetExplicitState = { h, d, st -> viewModel.setHabitState(h, d, st) },
                    onSaveHabit = { viewModel.saveHabit(it) },
                    onArchive = { id, arch -> viewModel.setHabitArchived(id, arch) },
                    onDelete = { viewModel.deleteHabit(it) }
                )
            }

            composable(Routes.DAILY_GRID) {
                DailyGridScreen(
                    habits = activeHabits,
                    allLogs = allLogs,
                    onBack = { navController.popBackStack() },
                    onToggleHabitOnDate = { h, d -> viewModel.toggleHabit(h, d) },
                    onLogNumericOnDate = { h, d, v -> viewModel.logHabitValue(h, d, v) },
                    onOpenHabitDetail = { id -> navController.navigate(Routes.habitDetail(id)) }
                )
            }

            composable(Routes.ROUTINES) {
                RoutinesScreen(
                    routines = routines,
                    activeHabits = activeHabits,
                    allLogs = allLogs,
                    onBack = { navController.popBackStack() },
                    onSaveRoutine = { r, ids -> viewModel.saveRoutine(r, ids) },
                    onDeleteRoutine = { viewModel.deleteRoutine(it) },
                    onToggleHabit = { viewModel.toggleHabit(it) }
                )
            }

            composable(Routes.GOALS) {
                GoalsScreen(
                    goals = goals,
                    habits = activeHabits,
                    logs = allLogs,
                    tasks = allTasks,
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
                val gwm = goals.firstOrNull { it.goal.id == goalId }
                GoalDetailScreen(
                    goalWithMilestones = gwm,
                    habits = activeHabits,
                    logs = allLogs,
                    tasks = allTasks,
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
                    habits = activeHabits,
                    logs = allLogs,
                    tasks = allTasks,
                    blocks = allBlocks,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.FOCUS) {
                FocusScreen(
                    settings = settings,
                    habits = activeHabits,
                    tasks = allTasks,
                    goals = goals,
                    sessions = focusSessions,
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
                    entries = journalEntries,
                    onBack = { navController.popBackStack() },
                    onSaveEntryImmediate = { viewModel.saveJournalEntryImmediate(it) },
                    onDeleteEntry = { viewModel.deleteJournalEntry(it) },
                    onOpenDebrief = { navController.navigate(Routes.DAILY_DEBRIEF) }
                )
            }

            composable(Routes.DAILY_DEBRIEF) {
                DailyDebriefScreen(
                    habits = activeHabits,
                    logs = allLogs,
                    entries = journalEntries,
                    onBack = { navController.popBackStack() },
                    onSaveDebrief = { d, w, s, l, imp, mood, done ->
                        viewModel.saveDailyDebrief(d, w, s, l, imp, mood, done)
                    }
                )
            }

            composable(Routes.TRACKERS) {
                TrackersScreen(
                    trackers = trackers,
                    trackerLogs = trackerLogs,
                    onBack = { navController.popBackStack() },
                    onSetEnabled = { t, e -> viewModel.setTrackerEnabled(t, e) },
                    onLogValue = { id, d, v -> viewModel.logTrackerValue(id, d, v) },
                    onSaveCustomTracker = { viewModel.saveCustomTracker(it) },
                    onDeleteCustomTracker = { viewModel.deleteCustomTracker(it) }
                )
            }

            composable(Routes.TEMPLATES) {
                TemplatesScreen(
                    activeHabits = activeHabits,
                    customTemplates = customTemplates,
                    onBack = { navController.popBackStack() },
                    onImportTemplate = { tpl, h, b, r -> viewModel.importTemplate(tpl, h, b, r) },
                    onSaveCustomTemplate = { viewModel.saveCustomTemplate(it) },
                    onDeleteCustomTemplate = { viewModel.deleteCustomTemplate(it) }
                )
            }

            composable(Routes.WEEKLY_REVIEW) {
                WeeklyReviewScreen(
                    habits = activeHabits,
                    logs = allLogs,
                    tasks = allTasks,
                    goals = goals,
                    focusSessions = focusSessions,
                    existingReviews = reviews,
                    onBack = { navController.popBackStack() },
                    onSaveReview = { viewModel.saveWeeklyReview(it) },
                    onExportPng = { viewModel.exportReportPng(it) },
                    onExportPdf = { viewModel.exportReportPdf(it) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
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
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onResetAppearance = {
                        viewModel.updateSettings {
                            it.copy(
                                baseAppearance = `in`.evorez.executing.domain.model.BaseAppearance.OBSIDIAN_AMOLED,
                                accentPalette = `in`.evorez.executing.domain.model.AccentPalette.CRIMSON,
                                cardDensity = `in`.evorez.executing.domain.model.CardDensity.COMFORTABLE,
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
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onResetFonts = {
                        viewModel.updateSettings {
                            it.copy(
                                fontChoice = `in`.evorez.executing.domain.model.FontChoice.DEFAULT,
                                fontScaleMultiplier = 1.0f,
                                headingFontChoice = `in`.evorez.executing.domain.model.FontChoice.DEFAULT,
                                headingOnlyCustomFont = false,
                                notebookJournalTypography = true
                            )
                        }
                    }
                )
            }

            composable(Routes.NOTIFICATIONS_SETTINGS) {
                NotificationsSettingsScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = { viewModel.updateSettings(it) }
                )
            }

            composable(Routes.BACKUP_RESTORE) {
                BackupRestoreScreen(
                    habitCount = allHabits.size,
                    logCount = allLogs.size,
                    journalCount = journalEntries.size,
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
                    settings = settings,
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

        // Undo Check-In Pill Bar (positioned cleanly above floating nav)
        AnimatedVisibility(
            visible = undoState != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (showBottomBar) 100.dp else 24.dp, start = 20.dp, end = 20.dp)
        ) {
            undoState?.let { u ->
                Surface(
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(0.75.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Updated \"${u.habitName}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        TextButton(onClick = { viewModel.undoLastHabitAction() }) {
                            Text("UNDO", color = colors.accent)
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (showBottomBar) 96.dp else 16.dp)
        )

        // Persistent Floating Liquid Glass Bottom Navigation Bar mounted independently of screen transitions
        if (showBottomBar) {
            ExecutingBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { navigateToPrimaryTab(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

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

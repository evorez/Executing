package `in`.evorez.executing.ui.navigation

import `in`.evorez.executing.ui.addToInbox
import `in`.evorez.executing.ui.deleteTrackerLog
import `in`.evorez.executing.ui.dismissEveningInboxReviewForToday
import `in`.evorez.executing.ui.dismissSmartNextAction
import `in`.evorez.executing.ui.ensureRemindersEnabled
import `in`.evorez.executing.ui.generateSingleMarkdownPayload
import `in`.evorez.executing.ui.hideDailyQuotes
import `in`.evorez.executing.ui.incrementTrackerQuickly
import `in`.evorez.executing.ui.logTrackerValue
import `in`.evorez.executing.ui.logTrackerValueAwait
import `in`.evorez.executing.ui.markDayClosingCompleted
import `in`.evorez.executing.ui.prepareFocusForGoal
import `in`.evorez.executing.ui.prepareFocusForPlannerBlock
import `in`.evorez.executing.ui.prepareFocusForRoutine
import `in`.evorez.executing.ui.prepareFocusForTask
import `in`.evorez.executing.ui.refreshDailyQuote
import `in`.evorez.executing.ui.resolveWelcomeBack
import `in`.evorez.executing.ui.rolloverDayClosingSelection
import `in`.evorez.executing.ui.runMarkdownFolderExport
import `in`.evorez.executing.ui.saveDailyDebrief
import `in`.evorez.executing.ui.savePlannerBlockGuarded
import `in`.evorez.executing.ui.saveTaskGuarded
import `in`.evorez.executing.ui.saveTomorrowTopThree
import `in`.evorez.executing.ui.setCommitmentAccountabilityConfig
import `in`.evorez.executing.ui.submitSmartPaste
import `in`.evorez.executing.ui.swipeCompleteTask
import `in`.evorez.executing.ui.swipeSkipTask
import `in`.evorez.executing.ui.toggleFavoriteQuote
import `in`.evorez.executing.ui.togglePlannerBlock
import `in`.evorez.executing.ui.toggleTask
import `in`.evorez.executing.ui.unskipTask
import `in`.evorez.executing.ui.updateSettings
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import `in`.evorez.executing.ui.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexThemeMode
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.DailyQuoteEngine
import `in`.evorez.executing.domain.engine.DayClosingEngine
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.SmartNextKind
import `in`.evorez.executing.domain.engine.VsPastYouEngine
import `in`.evorez.executing.domain.engine.VsPastYouPeriod
import `in`.evorez.executing.domain.engine.WelcomeBackAction
import `in`.evorez.executing.domain.engine.WelcomeBackSuggestion
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.components.DayClosingSheet
import `in`.evorez.executing.ui.components.ExecutionFlexCardSheet
import `in`.evorez.executing.ui.components.Phase4Actions
import `in`.evorez.executing.ui.components.QuickLogBottomSheet
import `in`.evorez.executing.ui.components.QuickLogTarget
import `in`.evorez.executing.ui.components.TaskEditorSheet
import `in`.evorez.executing.ui.components.inbox.QuickCaptureSheet
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteSheet
import `in`.evorez.executing.ui.screens.settings.MarkdownExportSheet
import `in`.evorez.executing.ui.theme.ExecutingColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.time.LocalDate

@Composable
internal fun ExecutingAppShellOverlays(
    viewModel: ExecutingViewModel,
    navController: NavHostController,
    colors: ExecutingColors,
    settings: AppSettings,
    currentDate: LocalDate,
    activeHabits: List<HabitEntity>,
    allHabits: List<HabitEntity>,
    allLogs: List<HabitLogEntity>,
    routines: List<RoutineWithHabits>,
    goals: List<GoalWithMilestones>,
    allTasks: List<TaskEntity>,
    journalEntries: List<JournalEntryEntity>,
    trackers: List<PersonalTrackerEntity>,
    trackerLogs: List<TrackerLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    executionStreak: ExecutionStreakSummary,
    rankingState: DisciplineRankingState,
    entitlementState: EntitlementState,
    showQuickHabitSheet: Boolean,
    onDismissQuickHabitSheet: () -> Unit,
    quickNumericRequest: Pair<HabitEntity, String>?,
    onDismissQuickNumeric: () -> Unit,
    quickTrackerRequest: Pair<PersonalTrackerEntity, String>?,
    onDismissQuickTracker: () -> Unit,
    showDayClosingSheet: Boolean,
    onDismissDayClosing: () -> Unit,
    flexCardCategory: FlexCardCategory?,
    onDismissFlexCard: () -> Unit,
    welcomeBackSuggestion: WelcomeBackSuggestion?,
    showQuickCaptureSheet: Boolean,
    onDismissQuickCapture: () -> Unit,
    smartPasteRequest: String?,
    smartPasteDraft: SmartPasteDraft?,
    onDismissSmartPaste: () -> Unit,
    showMarkdownExportSheet: Boolean,
    markdownInitialScope: MarkdownExportScope,
    markdownSingleEntryId: Long?,
    onDismissMarkdownExport: () -> Unit
) {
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
            onDismiss = onDismissQuickHabitSheet,
            onEnsureRemindersEnabled = { viewModel.ensureRemindersEnabled() },
            onSave = {
                viewModel.saveHabit(it)
                onDismissQuickHabitSheet()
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
            onDismiss = onDismissQuickNumeric,
            onSaveHabitValue = { h, dIso, v, note -> viewModel.logHabitValue(h, dIso, v, note) },
            onSaveTrackerValue = { tId, dIso, v, note -> viewModel.logTrackerValue(tId, dIso, v, note) },
            onCommitHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValueAwait(h, dIso, v, note, allowClearNote = true)
            },
            onCommitTrackerValue = { tId, dIso, v, note -> viewModel.logTrackerValueAwait(tId, dIso, v, note) },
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
            onDismiss = onDismissQuickTracker,
            onSaveHabitValue = { h, dIso, v, note -> viewModel.logHabitValue(h, dIso, v, note) },
            onSaveTrackerValue = { tId, dIso, v, note -> viewModel.logTrackerValue(tId, dIso, v, note) },
            onCommitHabitValue = { h, dIso, v, note ->
                viewModel.logHabitValueAwait(h, dIso, v, note, allowClearNote = true)
            },
            onCommitTrackerValue = { tId, dIso, v, note -> viewModel.logTrackerValueAwait(tId, dIso, v, note) },
            onClearTrackerLog = { tId, dIso -> viewModel.deleteTrackerLog(tId, dIso) }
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
            onDismiss = onDismissDayClosing,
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
                onDismissDayClosing()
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
            val weekSummary = ExecutionStatsCalculator.summarizeRange(
                habits = allHabits,
                logs = allLogs,
                startDate = today.minusDays(6),
                endDate = today,
                today = today
            )
            val monthSummary = ExecutionStatsCalculator.summarizeRange(
                habits = allHabits,
                logs = allLogs,
                startDate = today.minusDays(29),
                endDate = today,
                today = today
            )
            val todayLogs = allLogs.filter { it.dateIso == today.toString() }.associateBy { it.habitId }
            val daySummary = ExecutionStatsCalculator.summarizeDay(
                habits = allHabits,
                logsForDate = todayLogs,
                date = today,
                today = today
            )
            val focusSummary = ExecutionStatsCalculator.summarizeFocus(focusSessions)
            val vsPast = VsPastYouEngine.compare(
                period = VsPastYouPeriod.WEEK_OVER_WEEK,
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
            val todayQuote = DailyQuoteEngine.quoteForDate(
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
        ExecutionFlexCardSheet(
            baseData = flexData,
            initialCategory = initialFlexCategory,
            onDismiss = onDismissFlexCard
        )
    }

    welcomeBackSuggestion?.let { suggestion ->
        var showFreshStartChecklist by remember(suggestion.inactivityKey) { mutableStateOf(false) }
        var approvedSkipIds by remember(suggestion.inactivityKey) { mutableStateOf(emptySet<Long>()) }
        val candidates = suggestion.simplifyCandidates
        AlertDialog(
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
                        Text(stringResource(R.string.ui_select_any_habits_you_explicitly_want_to_skip_for_today_o),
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
                                        approvedSkipIds = if (checked) approvedSkipIds - cand.habitId else approvedSkipIds + cand.habitId
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        approvedSkipIds = if (isChecked) approvedSkipIds + cand.habitId else approvedSkipIds - cand.habitId
                                    }
                                )
                                Text(text = cand.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!showFreshStartChecklist && candidates.isNotEmpty()) {
                    Button(
                        onClick = { showFreshStartChecklist = true },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(stringResource(R.string.ui_customize_fresh_start))
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.resolveWelcomeBack(
                                action = WelcomeBackAction.FRESH_START,
                                approvedSkipHabitIds = approvedSkipIds
                            )
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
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
                        TextButton(onClick = { showFreshStartChecklist = false }) {
                            Text(stringResource(R.string.a11y_back), color = colors.textSecondary)
                        }
                    } else {
                        TextButton(onClick = { viewModel.resolveWelcomeBack(WelcomeBackAction.MAYBE_LATER) }) {
                            Text(stringResource(R.string.ui_maybe_later), color = colors.textSecondary)
                        }
                    }
                    TextButton(onClick = { viewModel.resolveWelcomeBack(WelcomeBackAction.CONTINUE) }) {
                        Text(stringResource(R.string.ui_continue), color = colors.textPrimary)
                    }
                }
            }
        )
    }

    if (showQuickCaptureSheet) {
        QuickCaptureSheet(
            todayIso = currentDate.toString(),
            onDismiss = onDismissQuickCapture,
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
            onDismiss = onDismissSmartPaste,
            onSaveToInbox = { titles, onDone ->
                viewModel.addToInbox(
                    rawText = titles.joinToString("\n"),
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
            onDismiss = onDismissMarkdownExport,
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

internal fun buildShellPhase4Actions(
    viewModel: ExecutingViewModel,
    navController: NavHostController,
    settingsState: State<AppSettings>,
    currentDateState: State<LocalDate>,
    liveInboxCount: Int,
    shouldPromptEveningInbox: Boolean,
    skippedTaskKeys: Set<String>,
    featuredBadgeRank: DisciplineRank?,
    highestEarnedRank: DisciplineRank,
    isMaxAuraActive: Boolean,
    onOpenQuickNumeric: (HabitEntity, String) -> Unit,
    onOpenQuickTracker: (PersonalTrackerEntity, String) -> Unit,
    onOpenDayClosing: () -> Unit,
    onOpenSmartPaste: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenFlexCard: (FlexCardCategory) -> Unit
): Phase4Actions {
    val guardedSaveHabit: suspend (HabitEntity) -> Result<Long> = { habit ->
        viewModel.saveHabitGuarded(habit)
    }
    val guardedSaveTask: suspend (TaskEntity) -> Result<Long> = { task ->
        viewModel.saveTaskGuarded(task)
    }
    val guardedSavePlanner: suspend (PlannerBlockEntity) -> Result<Long> = { block ->
        viewModel.savePlannerBlockGuarded(block)
    }
    val guardedLinkTracker: suspend (
        Long,
        Long,
        `in`.evorez.executing.domain.engine.LinkResolutionStrategy,
        String
    ) -> Result<Unit> = { habitId, trackerId, strategy, refDateIso ->
        viewModel.linkHabitToTrackerGuarded(habitId, trackerId, strategy, refDateIso)
    }
    return Phase4Actions(
    openQuickLogForHabit = { habit, dateIso -> onOpenQuickNumeric(habit, dateIso) },
    openQuickLogForTracker = { tracker, dateIso -> onOpenQuickTracker(tracker, dateIso) },
    incrementHabitQuickly = { habit, dateIso, delta ->
        viewModel.incrementHabitQuickly(habit, dateIso, delta)
    },
    incrementTrackerQuickly = { trackerId, dateIso, delta ->
        viewModel.incrementTrackerQuickly(trackerId, dateIso, delta)
    },
    launchFocusForHabit = { habit, currentRecorded ->
        viewModel.prepareFocusForHabit(habit, currentRecorded)
        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
    },
    launchFocusForTask = { task ->
        viewModel.prepareFocusForTask(task)
        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
    },
    launchFocusForPlannerBlock = { block ->
        viewModel.prepareFocusForPlannerBlock(block)
        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
    },
    launchFocusForRoutine = { routine ->
        viewModel.prepareFocusForRoutine(routine)
        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
    },
    launchFocusForGoal = { goal ->
        viewModel.prepareFocusForGoal(goal)
        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
    },
    openDayClosing = onOpenDayClosing,
    dismissSmartNextAction = { key -> viewModel.dismissSmartNextAction(key) },
    executeSmartNextAction = { rec ->
        when (rec.kind) {
            SmartNextKind.FOCUS_SESSION -> {
                navController.navigate(Routes.FOCUS) { launchSingleTop = true }
            }
            SmartNextKind.HABIT -> {
                val h = rec.habit ?: return@Phase4Actions
                when (h.type) {
                    HabitType.DURATION -> {
                        viewModel.prepareFocusForHabit(h, rec.currentValue)
                        navController.navigate(Routes.FOCUS) { launchSingleTop = true }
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
            SmartNextKind.DAY_CLOSING -> onOpenDayClosing()
        }
    },
    openSmartNextDetails = { rec ->
        when (rec.kind) {
            SmartNextKind.FOCUS_SESSION -> {
                navController.navigate(Routes.FOCUS) { launchSingleTop = true }
            }
            SmartNextKind.HABIT -> rec.habit?.let { h ->
                if (h.type == HabitType.NUMERICAL) {
                    onOpenQuickNumeric(h, currentDateState.value.toString())
                } else {
                    navController.navigate(Routes.habitDetail(h.id))
                }
            }
            SmartNextKind.TASK -> navController.navigate(Routes.CALENDAR)
            SmartNextKind.PLANNER_BLOCK -> navController.navigate(Routes.CALENDAR)
            SmartNextKind.DAY_CLOSING -> onOpenDayClosing()
        }
    },
    linkHabitToTracker = { habitId, trackerId, strategy, refDateIso ->
        viewModel.linkHabitToTracker(habitId, trackerId, strategy, refDateIso)
    },
    unlinkHabitFromTracker = { habitId -> viewModel.unlinkHabitFromTracker(habitId) },
    openStreakDetails = {
        navController.navigate(Routes.STREAK_DETAILS) { launchSingleTop = true }
    },
    openSmartPaste = { dateIso ->
        onOpenSmartPaste(dateIso ?: currentDateState.value.toString())
    },
    openQuickCapture = onOpenQuickCapture,
    openInbox = {
        navController.navigate(Routes.INBOX) { launchSingleTop = true }
    },
    openEveningInboxReview = {
        navController.navigate(Routes.INBOX_REVIEW) { launchSingleTop = true }
    },
    openTimetableImport = {
        navController.navigate(Routes.TIMETABLE_IMPORT) { launchSingleTop = true }
    },
    dismissEveningInboxReviewToday = { viewModel.dismissEveningInboxReviewForToday() },
    dismissAtRiskHabit = { key -> viewModel.dismissAtRiskHabit(key) },
    openHabitDetailById = { hid ->
        navController.navigate(Routes.habitDetail(hid)) { launchSingleTop = true }
    },
    toggleFavoriteQuote = { qid -> viewModel.toggleFavoriteQuote(qid) },
    refreshDailyQuote = { viewModel.refreshDailyQuote() },
    hideDailyQuotes = { viewModel.hideDailyQuotes() },
    openFlexCard = onOpenFlexCard,
    openLibrary = {
        navController.navigate(Routes.LIBRARY) { launchSingleTop = true }
    },
    openAccountCloudBackup = {
        navController.navigate(Routes.ACCOUNT_CLOUD_BACKUP) { launchSingleTop = true }
    },
    saveAccountabilityConfig = { habitId, cfg -> viewModel.setCommitmentAccountabilityConfig(habitId, cfg) },
    inboxCount = liveInboxCount,
    shouldPromptEveningInboxReview = shouldPromptEveningInbox,
    saveHabitGuarded = guardedSaveHabit,
    saveTaskGuarded = guardedSaveTask,
    savePlannerBlockGuarded = guardedSavePlanner,
    linkHabitToTrackerGuarded = guardedLinkTracker,
    swipeCompleteHabit = { habit, dateIso -> viewModel.swipeCompleteHabit(habit, dateIso) },
    swipeSkipHabit = { habit, dateIso -> viewModel.swipeSkipHabit(habit, dateIso) },
    unskipHabit = { habit, dateIso -> viewModel.unskipHabit(habit, dateIso) },
    swipeCompleteTask = { task -> viewModel.swipeCompleteTask(task) },
    swipeSkipTask = { task -> viewModel.swipeSkipTask(task) },
    unskipTask = { task -> viewModel.unskipTask(task) },
    skippedTaskKeys = skippedTaskKeys,
    featuredBadgeRank = featuredBadgeRank,
    highestEarnedRank = highestEarnedRank,
    isMaxAuraActive = isMaxAuraActive
)
}

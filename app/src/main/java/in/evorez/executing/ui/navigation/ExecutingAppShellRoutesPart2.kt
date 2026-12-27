package `in`.evorez.executing.ui.navigation

import `in`.evorez.executing.ui.addGuidedRoutineExtraTime
import `in`.evorez.executing.ui.addMilestone
import `in`.evorez.executing.ui.applyDiaryReflectionAsGoal
import `in`.evorez.executing.ui.applyDiaryReflectionAsTask
import `in`.evorez.executing.ui.applyManualStreakFreeze
import `in`.evorez.executing.ui.buildBackupJson
import `in`.evorez.executing.ui.buildCsvExport
import `in`.evorez.executing.ui.buildEncryptedBackup
import `in`.evorez.executing.ui.bulkSetInboxKind
import `in`.evorez.executing.ui.cancelFocusSession
import `in`.evorez.executing.ui.claimReward
import `in`.evorez.executing.ui.clearAllData
import `in`.evorez.executing.ui.completeGuidedRoutineStep
import `in`.evorez.executing.ui.convertInboxItemsToJournal
import `in`.evorez.executing.ui.convertInboxItemsToTasks
import `in`.evorez.executing.ui.deleteCustomTemplate
import `in`.evorez.executing.ui.deleteCustomTracker
import `in`.evorez.executing.ui.deleteDiaryAttachment
import `in`.evorez.executing.ui.deleteDiaryDecoration
import `in`.evorez.executing.ui.deleteDiaryDraft
import `in`.evorez.executing.ui.deleteDiarySketch
import `in`.evorez.executing.ui.deleteDiaryTemplate
import `in`.evorez.executing.ui.deleteGoal
import `in`.evorez.executing.ui.deleteInboxItem
import `in`.evorez.executing.ui.deleteInboxItems
import `in`.evorez.executing.ui.deleteMilestone
import `in`.evorez.executing.ui.deleteRoutine
import `in`.evorez.executing.ui.deleteTimetableBatch
import `in`.evorez.executing.ui.deleteTrackerLog
import `in`.evorez.executing.ui.deleteVoiceAttachment
import `in`.evorez.executing.ui.dismissEveningInboxReviewForToday
import `in`.evorez.executing.ui.duplicateCustomTemplate
import `in`.evorez.executing.ui.duplicateDiaryNotebookStructure
import `in`.evorez.executing.ui.editTimetableFutureOccurrences
import `in`.evorez.executing.ui.editTimetableSingleOccurrence
import `in`.evorez.executing.ui.emitDiaryMessage
import `in`.evorez.executing.ui.ensureDefaultDiaryNotebook
import `in`.evorez.executing.ui.ensureRemindersEnabled
import `in`.evorez.executing.ui.exportReportPdf
import `in`.evorez.executing.ui.exportReportPng
import `in`.evorez.executing.ui.finishFocusSession
import `in`.evorez.executing.ui.importTemplate
import `in`.evorez.executing.ui.importTimetableBatch
import `in`.evorez.executing.ui.inspectBackupFormat
import `in`.evorez.executing.ui.lockNotebookSession
import `in`.evorez.executing.ui.logTrackerValue
import `in`.evorez.executing.ui.markNotebookUnlocked
import `in`.evorez.executing.ui.moveDiaryEntryToNotebook
import `in`.evorez.executing.ui.pauseFocus
import `in`.evorez.executing.ui.pauseGuidedRoutine
import `in`.evorez.executing.ui.permanentlyDeleteDiaryNotebook
import `in`.evorez.executing.ui.prepareFocusForGoal
import `in`.evorez.executing.ui.previousGuidedRoutineStep
import `in`.evorez.executing.ui.recordLocalBackupTimestamp
import `in`.evorez.executing.ui.renameVoiceAttachmentById
import `in`.evorez.executing.ui.restoreBackup
import `in`.evorez.executing.ui.restoreDiaryNotebook
import `in`.evorez.executing.ui.restoreEncryptedBackup
import `in`.evorez.executing.ui.resumeGuidedRoutine
import `in`.evorez.executing.ui.saveCustomTemplate
import `in`.evorez.executing.ui.saveCustomTracker
import `in`.evorez.executing.ui.saveDailyDebrief
import `in`.evorez.executing.ui.saveDiaryBookmark
import `in`.evorez.executing.ui.saveDiaryDecoration
import `in`.evorez.executing.ui.saveDiaryDraft
import `in`.evorez.executing.ui.saveDiaryEntryImmediate
import `in`.evorez.executing.ui.saveDiaryNotebook
import `in`.evorez.executing.ui.saveDiaryTemplate
import `in`.evorez.executing.ui.saveGoal
import `in`.evorez.executing.ui.saveRoutine
import `in`.evorez.executing.ui.saveRoutineWithSteps
import `in`.evorez.executing.ui.saveVoiceAttachmentFromTempFile
import `in`.evorez.executing.ui.saveWeeklyReview
import `in`.evorez.executing.ui.setFeaturedBadgeRank
import `in`.evorez.executing.ui.setMaxAuraEnabled
import `in`.evorez.executing.ui.setTimetableBatchArchived
import `in`.evorez.executing.ui.setTimetableBatchPaused
import `in`.evorez.executing.ui.setTrackerEnabled
import `in`.evorez.executing.ui.skipGuidedRoutineStep
import `in`.evorez.executing.ui.skipTimetableOccurrenceForDate
import `in`.evorez.executing.ui.startGuidedProgram
import `in`.evorez.executing.ui.startGuidedRoutine
import `in`.evorez.executing.ui.startOrResumeFocus
import `in`.evorez.executing.ui.startStreakRecoveryChallenge
import `in`.evorez.executing.ui.stopGuidedRoutine
import `in`.evorez.executing.ui.tickGuidedRoutine
import `in`.evorez.executing.ui.toggleInboxPin
import `in`.evorez.executing.ui.toggleMilestone
import `in`.evorez.executing.ui.toggleTask
import `in`.evorez.executing.ui.trashDiaryEntry
import `in`.evorez.executing.ui.trashDiaryNotebook
import `in`.evorez.executing.ui.undoDeleteVoiceAttachment
import `in`.evorez.executing.ui.unskipTimetableOccurrenceForDate
import `in`.evorez.executing.ui.updateDiarySettings
import `in`.evorez.executing.ui.updateGuidedProgramEnrollment
import `in`.evorez.executing.ui.updateInboxItem
import `in`.evorez.executing.ui.updateSettings
import `in`.evorez.executing.ui.updateSmartPasteDraft
import `in`.evorez.executing.ui.updateTimetableBatch
import `in`.evorez.executing.ui.updateTrackerTarget
import `in`.evorez.executing.ui.validateBackup
import `in`.evorez.executing.ui.validateEncryptedBackup
import `in`.evorez.executing.ui.*
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.evorez.executing.data.preferences.withResetAppearance
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.FontChoice
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.ui.screens.focus.FocusScreen
import `in`.evorez.executing.ui.screens.habits.RoutinesScreen
import `in`.evorez.executing.ui.screens.inbox.InboxScreen
import `in`.evorez.executing.ui.screens.journal.DailyDebriefScreen
import `in`.evorez.executing.ui.screens.journal.DigitalDiaryHostScreen
import `in`.evorez.executing.ui.screens.library.BookDetailsScreen
import `in`.evorez.executing.ui.screens.library.BookReaderScreen
import `in`.evorez.executing.ui.screens.library.LibraryHomeScreen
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
import `in`.evorez.executing.ui.screens.stats.WeeklyReviewScreen
import `in`.evorez.executing.ui.screens.templates.TemplatesScreen
import `in`.evorez.executing.ui.screens.timetable.TimetableImportScreen
import `in`.evorez.executing.ui.screens.trackers.TrackersScreen
import `in`.evorez.executing.widget.HomescreenWidgetsSettingsScreen

internal fun NavGraphBuilder.registerPlannerAndInboxRoutes(s: ExecutingShellNavScope) {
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

internal fun NavGraphBuilder.registerJournalAndGrowthRoutes(s: ExecutingShellNavScope) {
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

internal fun NavGraphBuilder.registerSettingsRoutes(s: ExecutingShellNavScope) {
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
                onOpenAccountCloudBackup = { s.navController.navigate(Routes.ACCOUNT_CLOUD_BACKUP) }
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

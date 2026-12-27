package `in`.evorez.executing.ui
import android.net.Uri
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.backup.ReportExporter
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.ReminderMode
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.focus.FocusTileService
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.saveFocusProfile(profile: FocusProfile) {
    viewModelScope.launch {
        prefs.update { cur ->
            val existing = FocusStoreCodec.decodeProfiles(cur.focusProfilesJson)
            val updated = existing.filterNot { it.id == profile.id } + profile
            cur.copy(focusProfilesJson = FocusStoreCodec.encodeProfiles(updated))
        }
        FocusTileService.requestRefresh(app)
    }
}
internal fun ExecutingViewModel.deleteFocusProfile(profileId: String) {
    viewModelScope.launch {
        prefs.update { cur ->
            val existing = FocusStoreCodec.decodeProfiles(cur.focusProfilesJson)
            val remaining = existing.filterNot { it.id == profileId && !it.isBuiltIn }
            val nextActive = if (cur.activeFocusProfileId == profileId) "deep_work" else cur.activeFocusProfileId
            val nextDefault = if (cur.focusDefaultProfileId == profileId) "deep_work" else cur.focusDefaultProfileId
            cur.copy(
                focusProfilesJson = FocusStoreCodec.encodeProfiles(remaining),
                activeFocusProfileId = nextActive,
                focusDefaultProfileId = nextDefault
            )
        }
        FocusTileService.requestRefresh(app)
    }
}
internal fun ExecutingViewModel.saveFocusSchedule(rule: FocusScheduleRule) {
    viewModelScope.launch {
        prefs.update { cur ->
            val existing = FocusStoreCodec.decodeSchedules(cur.focusSchedulesJson)
            val updated = existing.filterNot { it.id == rule.id } + rule
            cur.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
        }
        ReminderScheduler.rescheduleFocusSchedules(app)
    }
}
internal fun ExecutingViewModel.deleteFocusSchedule(ruleId: String) {
    viewModelScope.launch {
        prefs.update { cur ->
            val existing = FocusStoreCodec.decodeSchedules(cur.focusSchedulesJson)
            val updated = existing.filterNot { it.id == ruleId }
            cur.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
        }
        ReminderScheduler.rescheduleFocusSchedules(app)
    }
}
internal fun ExecutingViewModel.skipFocusScheduleToday(ruleId: String) {
    viewModelScope.launch {
        val skipKey = FocusScheduleEngine.skipKey(ruleId, clock.today())
        prefs.update { cur ->
            cur.copy(
                focusSkippedScheduleKeys = (cur.focusSkippedScheduleKeys + skipKey).toList().takeLast(200).toSet()
            )
        }
        ReminderScheduler.rescheduleFocusSchedules(app)
        _messages.tryEmit("Scheduled Focus skipped for today")
    }
}
internal fun ExecutingViewModel.setFocusAmbientSound(sound: FocusAmbientSound, volume: Float) {
    viewModelScope.launch {
        val safeVol = volume.coerceIn(0f, 1f)
        prefs.update {
            it.copy(
                activeFocusAmbientSound = sound.name,
                activeFocusAmbientVolume = safeVol
            )
        }
    }
}
internal fun ExecutingViewModel.prepareFocusForTask(task: TaskEntity): Boolean {
    val cur = loadedSettings.value ?: AppSettings()
    if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
        _messages.tryEmit("Active Focus session preserved")
        return false
    }
    viewModelScope.launch {
        prefs.update {
            if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) it
            else it.copy(
                activeFocusMode = FocusModeType.POMODORO.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = it.defaultPomodoroWorkMin.coerceIn(5, 180) * 60,
                activeFocusLinkedHabitId = task.linkedHabitId ?: -1L,
                activeFocusLinkedTaskId = task.id,
                activeFocusLinkedGoalId = task.linkedGoalId ?: -1L,
                activeFocusLinkedBlockId = -1L,
                activeFocusLabel = task.title
            )
        }
    }
    return true
}
internal fun ExecutingViewModel.prepareFocusForGoal(goal: GoalEntity): Boolean {
    val cur = loadedSettings.value ?: AppSettings()
    if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
        _messages.tryEmit("Active Focus session preserved")
        return false
    }
    viewModelScope.launch {
        prefs.update {
            if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) it
            else it.copy(
                activeFocusMode = FocusModeType.POMODORO.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = it.defaultPomodoroWorkMin.coerceIn(5, 180) * 60,
                activeFocusLinkedHabitId = -1L,
                activeFocusLinkedTaskId = -1L,
                activeFocusLinkedGoalId = goal.id,
                activeFocusLinkedBlockId = -1L,
                activeFocusLabel = goal.title
            )
        }
    }
    return true
}
internal fun ExecutingViewModel.prepareFocusForPlannerBlock(block: PlannerBlockEntity): Boolean {
    val cur = loadedSettings.value ?: AppSettings()
    if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
        _messages.tryEmit("Active Focus session preserved")
        return false
    }
    val durationMin = (block.endMinutes - block.startMinutes).coerceIn(5, 180)
    val mode = if (durationMin in listOf(15, 25, 30, 45, 50, 60)) FocusModeType.POMODORO else FocusModeType.COUNTDOWN
    viewModelScope.launch {
        prefs.update {
            if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) it
            else it.copy(
                activeFocusMode = mode.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = durationMin * 60,
                activeFocusLinkedHabitId = block.linkedHabitId ?: -1L,
                activeFocusLinkedTaskId = block.linkedTaskId ?: -1L,
                activeFocusLinkedGoalId = block.linkedGoalId ?: -1L,
                activeFocusLinkedBlockId = block.id,
                activeFocusLabel = block.title
            )
        }
    }
    return true
}
internal fun ExecutingViewModel.prepareFocusForRoutine(routine: RoutineWithHabits): Boolean {
    val cur = loadedSettings.value ?: AppSettings()
    if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
        _messages.tryEmit("Active Focus session preserved")
        return false
    }
    val activeSteps = routine.habits.filter { !it.isArchived }
    val durationSum = activeSteps.sumOf { h ->
        if (h.durationMinutes > 0) h.durationMinutes
        else if (h.type == HabitType.DURATION) HabitScheduleEngine.effectiveTargetValue(h).toInt().coerceAtLeast(5)
        else 10
    }.coerceIn(10, 180)
    val primaryHabit = activeSteps.firstOrNull { it.type == HabitType.DURATION } ?: activeSteps.firstOrNull()
    val mode = if (durationSum in listOf(15, 25, 30, 45, 50, 60)) FocusModeType.POMODORO else FocusModeType.COUNTDOWN
    viewModelScope.launch {
        prefs.update {
            if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) it
            else it.copy(
                activeFocusMode = mode.name,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusPlannedSeconds = durationSum * 60,
                activeFocusLinkedHabitId = primaryHabit?.id ?: -1L,
                activeFocusLinkedTaskId = -1L,
                activeFocusLinkedGoalId = primaryHabit?.linkedGoalId ?: -1L,
                activeFocusLinkedBlockId = -1L,
                activeFocusLabel = routine.routine.name
            )
        }
    }
    return true
}
internal fun ExecutingViewModel.extendActiveFocusMinutes(minutes: Int = 5) {
    viewModelScope.launch {
        FocusSessionCoordinator.extendMinutes(app, minutes)
        _messages.tryEmit("Added +${minutes}m to Focus")
    }
}
internal fun ExecutingViewModel.skipActiveFocusBreak() {
    viewModelScope.launch {
        val cur = prefs.getSnapshot()
        val phase = runCatching { FocusSessionPhase.valueOf(cur.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
        if (phase == FocusSessionPhase.WORK) return@launch
        val profile = FocusProtectionRuntime.activeProfileFor(cur)
        val (_, nextCycle) = FocusTimerEngine.nextPomodoroPhase(phase, cur.activeFocusCycleIndex, cur.activeFocusCyclesTotal)
        prefs.update {
            it.copy(
                activeFocusRunning = false,
                activeFocusSessionId = "",
                activeFocusStartEpochMs = 0L,
                activeFocusElapsedRealtimeMs = 0L,
                activeFocusAccumulatedMs = 0L,
                activeFocusSessionAnchorMs = 0L,
                activeFocusPhase = FocusSessionPhase.WORK.name,
                activeFocusCycleIndex = nextCycle,
                activeFocusPlannedSeconds = profile.durationMinutes * 60
            )
        }
        ReminderScheduler.cancelFocusDeadlineAlarm(app)
        FocusForegroundService.stop(app)
        FocusTileService.requestRefresh(app)
        refreshWidgets(WidgetRefreshDomain.FOCUS)
    }
}
internal fun ExecutingViewModel.startOrResumeFocus(
    mode: FocusModeType,
    phase: FocusSessionPhase,
    plannedSeconds: Int,
    linkedHabitId: Long?,
    linkedTaskId: Long?,
    linkedGoalId: Long?,
    label: String
) {
    viewModelScope.launch {
        FocusSessionCoordinator.startOrResume(
            context = app,
            mode = mode,
            phase = phase,
            plannedSeconds = plannedSeconds,
            linkedHabitId = linkedHabitId,
            linkedTaskId = linkedTaskId,
            linkedGoalId = linkedGoalId,
            label = label
        )
    }
}
internal fun ExecutingViewModel.pauseFocus() {
    viewModelScope.launch {
        FocusSessionCoordinator.pause(app)
    }
}
internal fun ExecutingViewModel.finishFocusSession(
    completed: Boolean,
    updateLinkedHabit: Boolean,
    completeLinkedTask: Boolean = false
) {
    viewModelScope.launch {
        val result = FocusSessionCoordinator.finalizeSession(
            context = app,
            completed = completed,
            updateLinkedHabit = updateLinkedHabit,
            completeLinkedTask = completeLinkedTask,
            emitCompletionAlert = completed
        )
        if (!result.alreadyFinalized && result.finalized) {
            val focusDomains = if (result.updatedHabitId != null) {
                setOf(WidgetRefreshDomain.FOCUS, WidgetRefreshDomain.HABITS)
            } else {
                setOf(WidgetRefreshDomain.FOCUS)
            }
            val linkedHabitIds = result.updatedHabitId?.let { setOf(it) } ?: emptySet()
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = focusDomains,
                    reminderHabitIds = linkedHabitIds
                )
            )
            if (completed) {
                onCompletionGamificationEvent("focus_${clock.nowMillis()}_${result.elapsedSeconds}")
            }
            _messages.tryEmit(if (completed) "Focus session completed" else "Focus session saved")
        }
    }
}
internal fun ExecutingViewModel.cancelFocusSession() {
    viewModelScope.launch {
        val result = FocusSessionCoordinator.finalizeSession(
            context = app,
            completed = false,
            updateLinkedHabit = true,
            completeLinkedTask = false,
            emitCompletionAlert = false,
            cancelScheduledAutoContinue = true
        )
        if (result.finalized && result.elapsedSeconds >= FocusSessionCoordinator.MIN_PERSIST_ELAPSED_SECONDS) {
            _messages.tryEmit("Focus progress saved")
        }
    }
}
internal fun ExecutingViewModel.importTemplate(
    template: StarterTemplate,
    selectedHabitNames: Set<String>,
    selectedBlockTitles: Set<String>,
    importRoutine: Boolean,
    linkedHabitIdsByItemName: Map<String, Long> = emptyMap()
) {
    viewModelScope.launch {
        val count = repo.importTemplateSelection(
            template = template,
            selectedHabitNames = selectedHabitNames,
            selectedBlockTitles = selectedBlockTitles,
            importRoutine = importRoutine,
            linkedHabitIdsByItemName = linkedHabitIdsByItemName
        )
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS, WidgetRefreshDomain.PLANNER),
                rescheduleReminders = true
            )
        )
        _messages.tryEmit("Imported $count items from ${template.name}")
    }
}
internal fun ExecutingViewModel.applyTemplateDay(template: StarterTemplate, targetDateIso: String) {
    viewModelScope.launch {
        val added = repo.applyTemplateDayBlocks(template, targetDateIso)
        refreshWidgets(WidgetRefreshDomain.PLANNER)
        if (added > 0) {
            _messages.tryEmit("Applied $added timed task${if (added == 1) "" else "s"} from ${template.name}")
        } else {
            _messages.tryEmit("${template.name} tasks are already scheduled for this day")
        }
    }
}
internal fun ExecutingViewModel.saveCustomTemplate(template: CustomTemplateEntity) {
    viewModelScope.launch {
        repo.saveCustomTemplate(template)
        _messages.tryEmit("Custom template saved")
    }
}
internal fun ExecutingViewModel.duplicateCustomTemplate(id: Long) {
    viewModelScope.launch {
        val newId = repo.duplicateCustomTemplate(id)
        if (newId != null) {
            _messages.tryEmit("Template duplicated")
        }
    }
}
internal fun ExecutingViewModel.deleteCustomTemplate(id: Long) {
    viewModelScope.launch { repo.deleteCustomTemplate(id) }
}
internal fun ExecutingViewModel.submitSmartPaste(
    titles: List<String>,
    bulkSettings: SmartPasteBulkSettings,
    saveAsTemplate: Boolean,
    importAsTasks: Boolean,
    templateName: String = "",
    templateDescription: String = "",
    onCompleted: (Boolean, String?) -> Unit = { _, _ -> }
) {
    val opKey = "smart_paste_submit"
    if (!activeActionKeys.add(opKey)) return
    viewModelScope.launch {
        try {
            mutationMutex.withLock {
                val entries = titles.mapNotNull { raw ->
                    val t = raw.trim()
                    if (t.isEmpty()) null else SmartPasteImportEntry(
                        title = t,
                        iconKey = `in`.evorez.executing.ui.components.inferHabitIconKey(
                            name = t,
                            category = bulkSettings.category,
                            currentKey = "check"
                        )
                    )
                }
                if (entries.isEmpty()) {
                    onCompleted(false, "Select at least one task")
                    return@withLock
                }

                if (!importAsTasks && saveAsTemplate) {
                    if (templateName.trim().isEmpty()) {
                        onCompleted(false, "Enter a template name")
                        return@withLock
                    }
                    repo.saveSmartPasteTemplate(
                        templateName = templateName,
                        templateDescription = templateDescription,
                        entries = entries,
                        bulkSettings = bulkSettings
                    )
                    _smartPasteDraft.value = null
                    _messages.tryEmit("Template \"${templateName.trim()}\" saved")
                    onCompleted(true, null)
                    return@withLock
                }

                if (bulkSettings.reminderMode != ReminderMode.NONE) {
                    prefs.update {
                        if (it.notificationsEnabled && it.habitRemindersEnabled && it.plannerRemindersEnabled) it
                        else it.copy(
                            notificationsEnabled = true,
                            habitRemindersEnabled = true,
                            plannerRemindersEnabled = true
                        )
                    }
                }

                val outcome = repo.importSmartPasteBatch(
                    entries = entries,
                    bulkSettings = bulkSettings,
                    maxActiveTasksLimit = entitlementState.value.maxActiveTasks,
                    alsoSaveTemplate = if (saveAsTemplate) templateName to templateDescription else null
                )

                when (outcome) {
                    is SmartPasteBatchOutcome.Success -> {
                        _smartPasteDraft.value = null
                        enqueuePlatformRefresh(
                            PlatformRefreshRequest(
                                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                                reminderHabitIds = if (bulkSettings.reminderMode != ReminderMode.NONE) {
                                    outcome.insertedHabits.map { it.id }.toSet()
                                } else {
                                    emptySet()
                                }
                            )
                        )
                        val count = outcome.insertedHabits.size
                        val confirmMsg = if (count == 1) "1 task added successfully" else "$count tasks added successfully"
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = confirmMsg,
                                dateIso = bulkSettings.dateIso,
                                smartPasteSnapshots = outcome.insertedHabits
                            )
                        )
                        onCompleted(true, null)
                    }
                    is SmartPasteBatchOutcome.LimitExceeded -> {
                        val remaining = (outcome.maxActiveTasks - outcome.currentActiveTasks).coerceAtLeast(0)
                        val msg = "Active task limit reached (${outcome.currentActiveTasks}/${outcome.maxActiveTasks}). Only $remaining slot${if (remaining == 1) "" else "s"} available."
                        _messages.tryEmit(msg)
                        onCompleted(false, msg)
                    }
                    is SmartPasteBatchOutcome.TopThreeLimitExceeded -> {
                        val remaining = (outcome.maxTopThree - outcome.currentTopThree).coerceAtLeast(0)
                        val msg = "Top 3 limit reached (${outcome.currentTopThree}/${outcome.maxTopThree} on ${bulkSettings.dateIso}). Only $remaining priority slot${if (remaining == 1) "" else "s"} available."
                        _messages.tryEmit(msg)
                        onCompleted(false, msg)
                    }
                    is SmartPasteBatchOutcome.InvalidInput -> {
                        _messages.tryEmit(outcome.reason)
                        onCompleted(false, outcome.reason)
                    }
                }
            }
        } finally {
            activeActionKeys.remove(opKey)
        }
    }
}
internal fun ExecutingViewModel.saveWeeklyReview(record: ReviewRecordEntity) {
    viewModelScope.launch {
        repo.saveReview(record)
        _messages.tryEmit("Weekly review saved")
    }
}
internal suspend fun ExecutingViewModel.exportReportPng(data: ExecutionReportData): Uri = withContext(Dispatchers.IO) {
    ReportExporter.generatePngReportUri(app, data)
}
internal suspend fun ExecutingViewModel.exportReportPdf(data: ExecutionReportData): Uri = withContext(Dispatchers.IO) {
    ReportExporter.generatePdfReportUri(app, data)
}
internal suspend fun ExecutingViewModel.buildBackupJson(includeVoiceAudio: Boolean = false): String = withContext(Dispatchers.IO) {
    app.pendingRestoreRecovery.await()
    BackupManager.createBackupJson(
        db = db,
        prefs = prefs,
        includeVoiceAudio = includeVoiceAudio,
        context = app
    )
}
internal suspend fun ExecutingViewModel.buildEncryptedBackup(
    passwordChars: CharArray,
    includeVoiceAudio: Boolean = false
): String = withContext(Dispatchers.Default) {
    app.pendingRestoreRecovery.await()
    BackupManager.createEncryptedBackup(
        db = db,
        prefs = prefs,
        passwordChars = passwordChars,
        includeVoiceAudio = includeVoiceAudio,
        context = app
    )
}
internal suspend fun ExecutingViewModel.recordLocalBackupTimestamp(millis: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
    prefs.recordLocalBackupTimestamp(millis)
}
internal suspend fun ExecutingViewModel.buildCsvExport(): String = withContext(Dispatchers.IO) {
    app.pendingRestoreRecovery.await()
    CsvExporter.exportHabitsAndLogsCsv(db)
}
internal fun ExecutingViewModel.inspectBackupFormat(rawText: String): BackupInputFormat = BackupManager.inspectBackupFormat(rawText)

internal fun ExecutingViewModel.validateBackup(rawJson: String): BackupValidationResult = BackupManager.validateAndPreview(rawJson)

internal suspend fun ExecutingViewModel.validateEncryptedBackup(
    rawEnvelopeText: String,
    passwordChars: CharArray
): Result<BackupValidationResult.Valid> = withContext(Dispatchers.Default) {
    BackupManager.validateAndDecryptEncryptedBackup(
        rawEnvelopeText = rawEnvelopeText,
        passwordChars = passwordChars
    )
}
internal suspend fun ExecutingViewModel.restoreBackup(
    rawJson: String,
    mode: `in`.evorez.executing.data.backup.RestoreMode = `in`.evorez.executing.data.backup.RestoreMode.REPLACE
): Result<BackupPreview> = withContext(Dispatchers.IO) {
    app.pendingRestoreRecovery.await()
    BackupManager.restoreFromJson(
        rawJson = rawJson,
        db = db,
        prefs = prefs,
        journalFile = BackupManager.defaultRestoreJournalFile(app),
        context = app,
        mode = mode
    ).also {
        if (it.isSuccess) {
            suppressCelebrationsAfterRestore()
            refreshPlatformFull(forceAlarms = true)
        }
    }
}
internal suspend fun ExecutingViewModel.restoreEncryptedBackup(
    rawEnvelopeText: String,
    passwordChars: CharArray,
    mode: `in`.evorez.executing.data.backup.RestoreMode = `in`.evorez.executing.data.backup.RestoreMode.REPLACE
): Result<BackupPreview> = withContext(Dispatchers.IO) {
    app.pendingRestoreRecovery.await()
    BackupManager.restoreFromEncryptedBackup(
        rawEnvelopeText = rawEnvelopeText,
        passwordChars = passwordChars,
        db = db,
        prefs = prefs,
        journalFile = BackupManager.defaultRestoreJournalFile(app),
        context = app,
        mode = mode
    ).also {
        if (it.isSuccess) {
            suppressCelebrationsAfterRestore()
            refreshPlatformFull(forceAlarms = true)
        }
    }
}
internal suspend fun ExecutingViewModel.suppressCelebrationsAfterRestore() {
    _pendingRankCelebrationQueue.value = emptyList()
    _restoreEpoch.value = _restoreEpoch.value + 1L
    val today = clock.today()
    val habits = repo.getAllHabits()
    val logs = db.habitLogDao().getAllLogs()
    val tasks = db.taskDao().getAllTasks()
    val currentSettings = prefs.getSnapshot()
    val evaluation = DisciplineRankingEngine.evaluate(
        habits = habits,
        logs = logs,
        tasks = tasks,
        persistedRawRecords = currentSettings.rankUnlockRecords,
        today = today,
        nowMillis = clock.nowMillis()
    )
    val unlockedRankIds = evaluation.state.unlockedBadges.map { it.rank.id }.toSet()
    prefs.update {
        it.copy(
            celebratedRankIds = it.celebratedRankIds + unlockedRankIds,
            lastCelebratedAllDoneDateIso = today.toString()
        )
    }
}
internal fun ExecutingViewModel.clearAllData() {
    _smartPasteDraft.value = null
    viewModelScope.launch {
        val prevAccountKey = settings.value.cloudAccountV1.signedInAccountKey
        if (prevAccountKey.isNotBlank()) {
            CloudBackupScheduler.cancelAllForAccount(app, prevAccountKey)
        }
        withContext(Dispatchers.IO) {
            app.pendingRestoreRecovery.await()
            CloudBackupChangeObserver.runSuppressed {
                BackupManager.clearAllUserData(
                    db = db,
                    prefs = prefs,
                    context = app,
                    journalFile = BackupManager.defaultRestoreJournalFile(app)
                )
            }
        }
        refreshPlatformFull(forceAlarms = true)
        _messages.tryEmit("All local data cleared")
    }
}
internal fun ExecutingViewModel.addToInbox(
    rawText: String,
    kind: InboxItemKind? = null,
    note: String = "",
    sourceType: InboxSourceType = InboxSourceType.MANUAL,
    sourceLabel: String = "",
    splitMultiline: Boolean = false
) {
    val currentSettings = settings.value
    val existing = inboxItems.value
    viewModelScope.launch {
        mutationMutex.withLock {
            if (splitMultiline) {
                val lines = InboxEngine.splitMultilineCapture(rawText)
                if (lines.isEmpty()) {
                    _messages.tryEmit("Type a thought or task before saving")
                    return@withLock
                }
                val entities = lines.map { line ->
                    InboxEngine.createItem(
                        rawText = line,
                        note = note,
                        sourceType = sourceType,
                        sourceLabel = sourceLabel,
                        explicitKind = kind,
                        existingItems = existing
                    )
                }
                val ids = repo.addInboxItemsBatch(entities)
                if (ids.isNotEmpty()) {
                    _messages.tryEmit("Saved ${ids.size} items to Inbox")
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            } else {
                val entity = InboxEngine.createItem(
                    rawText = rawText,
                    note = note,
                    sourceType = sourceType,
                    sourceLabel = sourceLabel,
                    explicitKind = kind,
                    existingItems = existing
                )
                if (entity.content.isBlank()) {
                    _messages.tryEmit("Type a thought or task before saving")
                    return@withLock
                }
                val duplicate = InboxEngine.findDuplicate(entity.content, existing)
                val id = repo.saveInboxItem(entity)
                if (id > 0L) {
                    _messages.tryEmit(
                        if (duplicate.isDuplicate) "Saved to Inbox (similar item already captured)"
                        else "Saved to Inbox"
                    )
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            }
        }
        if (currentSettings.eveningInboxReviewEnabled) {
            ReminderScheduler.rescheduleAll(app, force = false)
        }
    }
}
internal fun ExecutingViewModel.updateInboxItem(item: InboxItemEntity) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.saveInboxItem(item)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
        }
    }
}
internal fun ExecutingViewModel.toggleInboxPin(itemId: Long) {
    viewModelScope.launch {
        mutationMutex.withLock {
            repo.toggleInboxPin(itemId)
            enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
        }
    }
}
internal fun ExecutingViewModel.deleteInboxItem(item: InboxItemEntity) {
    viewModelScope.launch {
        mutationMutex.withLock {
            val deleted = repo.deleteInboxItem(item.id)
            if (deleted != null) {
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Removed from Inbox",
                        dateIso = clock.today().toString(),
                        restoredInboxItems = listOf(deleted)
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }
}

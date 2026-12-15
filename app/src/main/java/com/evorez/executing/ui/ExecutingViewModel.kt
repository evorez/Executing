package com.evorez.executing.ui

import android.app.Application
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evorez.executing.ExecutingApplication
import com.evorez.executing.data.backup.BackupManager
import com.evorez.executing.data.backup.BackupPreview
import com.evorez.executing.data.backup.BackupValidationResult
import com.evorez.executing.data.backup.CsvExporter
import com.evorez.executing.data.backup.ExecutionReportData
import com.evorez.executing.data.backup.ReportExporter
import com.evorez.executing.data.db.CustomTemplateEntity
import com.evorez.executing.data.db.FocusSessionEntity
import com.evorez.executing.data.db.GoalEntity
import com.evorez.executing.data.db.GoalWithMilestones
import com.evorez.executing.data.db.HabitEntity
import com.evorez.executing.data.db.HabitLogEntity
import com.evorez.executing.data.db.JournalEntryEntity
import com.evorez.executing.data.db.MilestoneEntity
import com.evorez.executing.data.db.PersonalTrackerEntity
import com.evorez.executing.data.db.PlannerBlockEntity
import com.evorez.executing.data.db.ReviewRecordEntity
import com.evorez.executing.data.db.RoutineEntity
import com.evorez.executing.data.db.RoutineWithHabits
import com.evorez.executing.data.db.TaskEntity
import com.evorez.executing.data.db.TrackerLogEntity
import com.evorez.executing.data.preferences.AppSettings
import com.evorez.executing.data.templates.StarterTemplate
import com.evorez.executing.domain.engine.FocusTimerEngine
import com.evorez.executing.domain.engine.HabitScheduleEngine
import com.evorez.executing.domain.model.AccentPalette
import com.evorez.executing.domain.model.BaseAppearance
import com.evorez.executing.domain.model.FocusModeType
import com.evorez.executing.domain.model.FocusSessionPhase
import com.evorez.executing.domain.model.HabitDayState
import com.evorez.executing.domain.model.ReminderMode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.evorez.executing.domain.rewards.PetAccessoryId
import com.evorez.executing.domain.rewards.PetRewardsEngine
import com.evorez.executing.domain.rewards.PetRewardsPersistedState
import com.evorez.executing.domain.rewards.PetRewardsSnapshot
import com.evorez.executing.domain.rewards.PetRewardsStorageCodec
import com.evorez.executing.domain.rewards.PetSpeciesId
import com.evorez.executing.domain.rewards.PetStage
import com.evorez.executing.platform.focus.FocusForegroundService
import com.evorez.executing.platform.notifications.ReminderScheduler
import com.evorez.executing.ui.screens.onboarding.OnboardingHabitPreset
import com.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class ExecutingViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ExecutingApplication
    val db = app.database
    val prefs = app.preferences
    val repo = app.repository

    val loadedSettings: StateFlow<AppSettings?> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AppSettings> = loadedSettings
        .map { it ?: AppSettings() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val activeHabits: StateFlow<List<HabitEntity>> = repo.observeActiveHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedHabits: StateFlow<List<HabitEntity>> = repo.observeArchivedHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allHabits: StateFlow<List<HabitEntity>> = repo.observeAllHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allLogs: StateFlow<List<HabitLogEntity>> = repo.observeAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routines: StateFlow<List<RoutineWithHabits>> = repo.observeRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val goals: StateFlow<List<GoalWithMilestones>> = repo.observeActiveGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTasks: StateFlow<List<TaskEntity>> = repo.observeAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allBlocks: StateFlow<List<PlannerBlockEntity>> = repo.observeAllBlocks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = repo.observeAllJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trackers: StateFlow<List<PersonalTrackerEntity>> = repo.observeAllTrackers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trackerLogs: StateFlow<List<TrackerLogEntity>> = repo.observeAllTrackerLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repo.observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customTemplates: StateFlow<List<CustomTemplateEntity>> = repo.observeCustomTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reviews: StateFlow<List<ReviewRecordEntity>> = repo.observeAllReviews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val petRewardsSnapshot: StateFlow<PetRewardsSnapshot> = combine(
        settings,
        allLogs,
        allTasks
    ) { s, logs, tasks ->
        PetRewardsEngine.evaluate(
            persisted = PetRewardsStorageCodec.decode(s.petRewardsStateJson),
            habitLogs = logs,
            tasks = tasks
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PetRewardsEngine.evaluate(PetRewardsPersistedState(), emptyList(), emptyList())
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val refreshMutex = Mutex()

    private fun refreshPlatform() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshMutex.withLock {
                runCatching { WidgetRefresher.refreshAll(app) }
                runCatching { ReminderScheduler.rescheduleAll(app) }
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            prefs.update(transform)
            refreshPlatform()
        }
    }

    fun completeOnboarding(
        appearance: BaseAppearance,
        accent: AccentPalette,
        userName: String,
        selectedHabits: List<OnboardingHabitPreset>,
        enableNotifications: Boolean
    ) {
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    onboardingCompleted = true,
                    baseAppearance = appearance,
                    accentPalette = accent,
                    userName = userName.ifBlank { it.userName },
                    notificationsEnabled = enableNotifications || it.notificationsEnabled,
                    habitRemindersEnabled = if (enableNotifications) true else it.habitRemindersEnabled,
                    plannerRemindersEnabled = if (enableNotifications) true else it.plannerRemindersEnabled
                )
            }
            val todayIso = LocalDate.now().toString()
            selectedHabits.forEachIndexed { idx, preset ->
                repo.saveHabit(
                    HabitEntity(
                        name = preset.name.trim(),
                        description = if (preset.isQuitHabit) "Successful when not reached" else "",
                        category = preset.category,
                        iconKey = preset.iconKey,
                        colorKey = preset.colorKey,
                        type = preset.type,
                        targetValue = preset.targetValue,
                        unit = preset.unit,
                        durationMinutes = preset.durationMinutes,
                        startDateIso = todayIso,
                        sortOrder = idx
                    )
                )
            }
            refreshPlatform()
        }
    }

    // --- Habits ---
    fun toggleHabit(habit: HabitEntity, dateIso: String = LocalDate.now().toString()) {
        if (!HabitScheduleEngine.isCompletionAllowedForDateIso(dateIso)) {
            _messages.tryEmit("Only today's and yesterday's tasks can be completed.")
            return
        }
        viewModelScope.launch {
            repo.toggleHabitCompletion(habit, dateIso)
            refreshPlatform()
        }
    }

    fun logHabitValue(habit: HabitEntity, dateIso: String, value: Double, note: String = "") {
        if (!HabitScheduleEngine.isCompletionAllowedForDateIso(dateIso)) {
            _messages.tryEmit("Only today's and yesterday's tasks can be logged.")
            return
        }
        viewModelScope.launch {
            repo.logHabitValue(habit, dateIso, value, note)
            refreshPlatform()
        }
    }

    fun setHabitState(habit: HabitEntity, dateIso: String, state: HabitDayState, value: Double = 0.0) {
        if (!HabitScheduleEngine.isCompletionAllowedForDateIso(dateIso)) {
            _messages.tryEmit("Only today's and yesterday's tasks can be updated.")
            return
        }
        viewModelScope.launch {
            repo.setHabitExplicitState(habit.id, dateIso, state, value)
            refreshPlatform()
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val resolvedIconKey = com.evorez.executing.ui.components.inferHabitIconKey(
                name = habit.name,
                category = habit.category,
                currentKey = habit.iconKey
            )
            if (habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE) {
                prefs.update {
                    if (it.notificationsEnabled && it.habitRemindersEnabled && it.plannerRemindersEnabled) it
                    else it.copy(
                        notificationsEnabled = true,
                        habitRemindersEnabled = true,
                        plannerRemindersEnabled = true
                    )
                }
            }
            repo.saveHabit(habit.copy(iconKey = resolvedIconKey))
            refreshPlatform()
            _messages.tryEmit("Task saved")
        }
    }

    fun duplicateHabit(habit: HabitEntity) {
        viewModelScope.launch {
            repo.duplicateHabit(habit)
            refreshPlatform()
            _messages.tryEmit("Task duplicated")
        }
    }

    fun setHabitArchived(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repo.setHabitArchived(habitId, archived)
            refreshPlatform()
            _messages.tryEmit(if (archived) "Task archived (history preserved)" else "Task restored")
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            repo.deleteHabit(habitId)
            refreshPlatform()
            _messages.tryEmit("Task deleted")
        }
    }

    fun reorderHabits(orderedIds: List<Long>) {
        viewModelScope.launch {
            repo.reorderHabits(orderedIds)
            refreshPlatform()
        }
    }

    fun toggleHabitTopThree(habit: HabitEntity) {
        viewModelScope.launch {
            repo.toggleHabitTopThree(habit)
            refreshPlatform()
        }
    }

    fun rolloverOnceTasks(taskIds: List<Long>, targetDateIso: String) {
        viewModelScope.launch {
            repo.rolloverOnceTasks(taskIds, targetDateIso)
            refreshPlatform()
            _messages.tryEmit("Moved ${taskIds.size} tasks to $targetDateIso")
        }
    }

    fun ensureRemindersEnabled() {
        viewModelScope.launch {
            val current = settings.value
            if (!current.notificationsEnabled || !current.habitRemindersEnabled || !current.plannerRemindersEnabled) {
                prefs.update {
                    it.copy(
                        notificationsEnabled = true,
                        habitRemindersEnabled = true,
                        plannerRemindersEnabled = true
                    )
                }
                refreshPlatform()
            }
        }
    }

    // --- Routines ---
    fun saveRoutine(routine: RoutineEntity, habitIds: List<Long>) {
        viewModelScope.launch {
            repo.saveRoutine(routine, habitIds)
            _messages.tryEmit("Routine saved")
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            repo.deleteRoutine(routineId)
            _messages.tryEmit("Routine deleted")
        }
    }

    // --- Goals ---
    fun saveGoal(goal: GoalEntity, milestoneTitles: List<String>? = null) {
        viewModelScope.launch {
            repo.saveGoal(goal, milestoneTitles)
            _messages.tryEmit("Goal saved")
        }
    }

    fun addMilestone(goalId: Long, title: String) {
        viewModelScope.launch { repo.addMilestone(goalId, title) }
    }

    fun toggleMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch { repo.toggleMilestone(milestone) }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch { repo.deleteMilestone(id) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repo.deleteGoal(id)
            _messages.tryEmit("Goal deleted")
        }
    }

    // --- Tasks & Planner ---
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.saveTask(task)
            refreshPlatform()
        }
    }

    fun toggleTask(task: TaskEntity) {
        if (!HabitScheduleEngine.isCompletionAllowedForDateIso(task.dateIso)) {
            _messages.tryEmit("Only today's and yesterday's tasks can be completed.")
            return
        }
        viewModelScope.launch {
            repo.toggleTask(task)
            refreshPlatform()
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repo.deleteTask(taskId)
            refreshPlatform()
        }
    }

    fun rolloverTasks(taskIds: List<Long>, targetDateIso: String) {
        viewModelScope.launch {
            repo.rolloverTasks(taskIds, targetDateIso)
            refreshPlatform()
            _messages.tryEmit("Moved ${taskIds.size} tasks to $targetDateIso")
        }
    }

    fun savePlannerBlock(block: PlannerBlockEntity) {
        viewModelScope.launch {
            repo.savePlannerBlock(block)
            refreshPlatform()
        }
    }

    fun deletePlannerBlock(id: Long) {
        viewModelScope.launch {
            repo.deletePlannerBlock(id)
            refreshPlatform()
        }
    }

    // --- Journal & Debrief ---
    suspend fun saveJournalEntryImmediate(entry: JournalEntryEntity): Long {
        return repo.saveJournalEntry(entry)
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repo.deleteJournalEntry(id)
            _messages.tryEmit("Journal entry deleted")
        }
    }

    fun saveDailyDebrief(
        dateIso: String,
        wentWell: String,
        struggled: String,
        learned: String,
        improveTomorrow: String,
        moodLevel: Int?,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.saveDailyDebrief(dateIso, wentWell, struggled, learned, improveTomorrow, moodLevel)
            if (moodLevel != null) {
                val moodTracker = trackers.value.firstOrNull { it.key == "mood" }
                if (moodTracker != null) {
                    repo.logTrackerValue(moodTracker.id, dateIso, moodLevel.toDouble())
                }
            }
            _messages.tryEmit("Daily debrief saved to Journal")
            onSaved()
        }
    }

    // --- Trackers ---
    fun setTrackerEnabled(tracker: PersonalTrackerEntity, enabled: Boolean) {
        viewModelScope.launch { repo.setTrackerEnabled(tracker, enabled) }
    }

    fun saveCustomTracker(tracker: PersonalTrackerEntity) {
        viewModelScope.launch {
            repo.saveCustomTracker(tracker)
            _messages.tryEmit("Tracker saved")
        }
    }

    fun deleteCustomTracker(id: Long) {
        viewModelScope.launch { repo.deleteCustomTracker(id) }
    }

    fun logTrackerValue(trackerId: Long, dateIso: String, value: Double, note: String = "") {
        viewModelScope.launch {
            repo.logTrackerValue(trackerId, dateIso, value, note)
            refreshPlatform()
        }
    }

    fun deleteTrackerLog(trackerId: Long, dateIso: String) {
        viewModelScope.launch {
            repo.deleteTrackerLog(trackerId, dateIso)
            refreshPlatform()
        }
    }

    fun updateTrackerTarget(tracker: PersonalTrackerEntity, dailyTarget: Double?) {
        viewModelScope.launch {
            repo.updateTracker(tracker.copy(dailyTarget = dailyTarget))
            _messages.tryEmit("Target updated")
        }
    }

    fun quickLogWater(deltaLitres: Double = 0.25) {
        viewModelScope.launch {
            val water = trackers.value.firstOrNull { it.key == "water" } ?: return@launch
            val todayIso = LocalDate.now().toString()
            val cur = trackerLogs.value.firstOrNull { it.trackerId == water.id && it.dateIso == todayIso }?.value ?: 0.0
            val next = (cur + deltaLitres).coerceAtMost(water.maxScale)
            repo.logTrackerValue(water.id, todayIso, next)
            _messages.tryEmit("Water logged: %.2f %s".format(next, water.unit))
        }
    }

    // --- Focus Mode ---
    fun startOrResumeFocus(
        mode: FocusModeType,
        phase: FocusSessionPhase,
        plannedSeconds: Int,
        linkedHabitId: Long?,
        linkedTaskId: Long?,
        linkedGoalId: Long?,
        label: String
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            prefs.update {
                it.copy(
                    activeFocusRunning = true,
                    activeFocusMode = mode.name,
                    activeFocusPhase = phase.name,
                    activeFocusStartEpochMs = now,
                    activeFocusPlannedSeconds = plannedSeconds,
                    activeFocusLinkedHabitId = linkedHabitId ?: -1L,
                    activeFocusLinkedTaskId = linkedTaskId ?: -1L,
                    activeFocusLinkedGoalId = linkedGoalId ?: -1L,
                    activeFocusLabel = label
                )
            }
            FocusForegroundService.start(app)
        }
    }

    fun pauseFocus() {
        viewModelScope.launch {
            val cur = prefs.getSnapshot()
            if (!cur.activeFocusRunning) return@launch
            val totalElapsed = FocusTimerEngine.computeElapsedMillis(
                isRunning = true,
                startEpochMs = cur.activeFocusStartEpochMs,
                accumulatedMs = cur.activeFocusAccumulatedMs
            )
            prefs.update {
                it.copy(
                    activeFocusRunning = false,
                    activeFocusStartEpochMs = 0L,
                    activeFocusAccumulatedMs = totalElapsed
                )
            }
            FocusForegroundService.stop(app)
        }
    }

    fun finishFocusSession(completed: Boolean, updateLinkedHabit: Boolean) {
        viewModelScope.launch {
            val cur = prefs.getSnapshot()
            val elapsedMs = FocusTimerEngine.computeElapsedMillis(
                isRunning = cur.activeFocusRunning,
                startEpochMs = cur.activeFocusStartEpochMs,
                accumulatedMs = cur.activeFocusAccumulatedMs
            )
            val elapsedSec = (elapsedMs / 1000L).toInt()
            val mode = runCatching { FocusModeType.valueOf(cur.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
            val phase = runCatching { FocusSessionPhase.valueOf(cur.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
            val now = System.currentTimeMillis()
            val todayIso = LocalDate.now().toString()

            if (elapsedSec >= 10 || completed) {
                repo.recordFocusSession(
                    FocusSessionEntity(
                        dateIso = todayIso,
                        mode = mode,
                        phase = phase,
                        plannedSeconds = cur.activeFocusPlannedSeconds,
                        elapsedSeconds = elapsedSec,
                        startedAtMillis = now - elapsedMs,
                        endedAtMillis = now,
                        completed = completed,
                        linkedHabitId = cur.activeFocusLinkedHabitId.takeIf { it > 0 },
                        linkedTaskId = cur.activeFocusLinkedTaskId.takeIf { it > 0 },
                        linkedGoalId = cur.activeFocusLinkedGoalId.takeIf { it > 0 },
                        label = cur.activeFocusLabel
                    )
                )
                if (updateLinkedHabit && cur.activeFocusLinkedHabitId > 0 && phase == FocusSessionPhase.WORK) {
                    val mins = (elapsedSec / 60).coerceAtLeast(1)
                    repo.addFocusProgressToHabit(cur.activeFocusLinkedHabitId, todayIso, mins)
                }
            }

            if (completed && cur.focusSoundEnabled) {
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(app, uri)?.play()
                }
            }

            prefs.update {
                it.copy(
                    activeFocusRunning = false,
                    activeFocusStartEpochMs = 0L,
                    activeFocusAccumulatedMs = 0L
                )
            }
            FocusForegroundService.stop(app)
            refreshPlatform()
            _messages.tryEmit(if (completed) "Focus session completed" else "Focus session saved")
        }
    }

    fun cancelFocusSession() {
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    activeFocusRunning = false,
                    activeFocusStartEpochMs = 0L,
                    activeFocusAccumulatedMs = 0L
                )
            }
            FocusForegroundService.stop(app)
        }
    }

    // --- Templates ---
    fun importTemplate(
        template: StarterTemplate,
        selectedHabitNames: Set<String>,
        selectedBlockTitles: Set<String>,
        importRoutine: Boolean
    ) {
        viewModelScope.launch {
            val count = repo.importTemplateSelection(
                template = template,
                selectedHabitNames = selectedHabitNames,
                selectedBlockTitles = selectedBlockTitles,
                importRoutine = importRoutine
            )
            refreshPlatform()
            _messages.tryEmit("Imported $count items from ${template.name}")
        }
    }

    fun applyTemplateDay(template: StarterTemplate, targetDateIso: String) {
        viewModelScope.launch {
            val added = repo.applyTemplateDayBlocks(template, targetDateIso)
            refreshPlatform()
            if (added > 0) {
                _messages.tryEmit("Applied $added timed task${if (added == 1) "" else "s"} from ${template.name}")
            } else {
                _messages.tryEmit("${template.name} tasks are already scheduled for this day")
            }
        }
    }

    fun saveCustomTemplate(template: CustomTemplateEntity) {
        viewModelScope.launch {
            repo.saveCustomTemplate(template)
            _messages.tryEmit("Custom template saved")
        }
    }

    fun deleteCustomTemplate(id: Long) {
        viewModelScope.launch { repo.deleteCustomTemplate(id) }
    }

    // --- Weekly Review & Reports ---
    fun saveWeeklyReview(record: ReviewRecordEntity) {
        viewModelScope.launch {
            repo.saveReview(record)
            _messages.tryEmit("Weekly review saved")
        }
    }

    suspend fun exportReportPng(data: ExecutionReportData): Uri = withContext(Dispatchers.IO) {
        ReportExporter.generatePngReportUri(app, data)
    }

    suspend fun exportReportPdf(data: ExecutionReportData): Uri = withContext(Dispatchers.IO) {
        ReportExporter.generatePdfReportUri(app, data)
    }

    // --- Backup & Restore ---
    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        BackupManager.createBackupJson(db, prefs)
    }

    suspend fun buildCsvExport(): String = withContext(Dispatchers.IO) {
        CsvExporter.exportHabitsAndLogsCsv(db)
    }

    fun validateBackup(rawJson: String): BackupValidationResult = BackupManager.validateAndPreview(rawJson)

    suspend fun restoreBackup(rawJson: String): Result<BackupPreview> = withContext(Dispatchers.IO) {
        BackupManager.restoreFromJson(rawJson, db, prefs).also {
            if (it.isSuccess) refreshPlatform()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                BackupManager.clearAllUserData(db, prefs)
            }
            refreshPlatform()
            _messages.tryEmit("All local data cleared")
        }
    }

    // --- Rewards & Companion Pet ---
    fun observeCurrentClockForRewards(today: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val updated = PetRewardsEngine.recordClockObservation(current, today)
                if (updated == current) s else s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(updated))
            }
        }
    }

    fun claimPetRewardBadge(
        dayThreshold: Int,
        snapshot: PetRewardsSnapshot = petRewardsSnapshot.value,
        today: LocalDate = LocalDate.now()
    ) {
        if (snapshot.isClockRolledBack) {
            _messages.tryEmit("Device date moved backwards. Rewards resume once date catches up.")
            return
        }
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = PetRewardsEngine.claimBadge(current, dayThreshold, snapshot, today)
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }

    fun claimAllExistingUserCatchup(
        snapshot: PetRewardsSnapshot = petRewardsSnapshot.value,
        today: LocalDate = LocalDate.now()
    ) {
        if (snapshot.isClockRolledBack) return
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = PetRewardsEngine.claimAllEarnedCatchup(current, snapshot, today)
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }

    fun markPetEvolutionSeen(stage: PetStage) {
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = PetRewardsEngine.markEvolutionSeen(current, stage)
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }

    fun renamePet(newName: String) {
        val clean = newName.trim().take(24)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = current.copy(petName = clean)
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }

    fun selectPetSpecies(
        species: PetSpeciesId,
        premiumActive: Boolean = petRewardsSnapshot.value.premiumEntitlement.isActive
    ) {
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = current.copy(
                    selectedSpecies = if (species == PetSpeciesId.CAT || premiumActive) species else current.selectedSpecies
                )
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }

    fun togglePetAccessory(accessoryId: PetAccessoryId) {
        viewModelScope.launch {
            prefs.update { s ->
                val current = PetRewardsStorageCodec.decode(s.petRewardsStateJson)
                val next = PetRewardsEngine.toggleAccessory(current, accessoryId)
                s.copy(petRewardsStateJson = PetRewardsStorageCodec.encode(next))
            }
        }
    }
}

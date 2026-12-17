package `in`.evorez.executing.ui

import android.app.Application
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.backup.ReportExporter
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.engine.DisabledStreakRescuePolicy
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.ui.screens.onboarding.OnboardingHabitPreset
import `in`.evorez.executing.widget.WidgetRefresher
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
    val clock: ExecutingClock = SystemExecutingClock

    private val _currentDate = MutableStateFlow(clock.today())
    val currentDate: StateFlow<LocalDate> = _currentDate.asStateFlow()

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

    val executionStreak: StateFlow<ExecutionStreakSummary> = combine(
        allHabits,
        allLogs,
        allTasks,
        settings,
        currentDate
    ) { habits, logs, tasks, currentSettings, today ->
        StreakCalculator.calculateExecutionStreak(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = currentSettings.streakRescuedDateIsos,
            today = today,
            highestObservedDate = parseIsoDateOrNull(currentSettings.streakHighestObservedDateIso),
            rescuePolicy = DisabledStreakRescuePolicy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExecutionStreakSummary())

    private val _rankingState = MutableStateFlow(DisciplineRankingState())
    val rankingState: StateFlow<DisciplineRankingState> = _rankingState.asStateFlow()

    val rewardRecords: StateFlow<List<RewardRecordEntity>> = repo.observeRewardRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val entitlementState: StateFlow<EntitlementState> = combine(
        rewardRecords,
        currentDate
    ) { records, _ ->
        EntitlementResolver.resolve(
            rewardRecords = records,
            billingSnapshot = PlayBillingEntitlementSnapshot(),
            featureConfig = EntitlementFeatureConfig(
                enforceTaskLimits = false,
                enforceThemeLocks = false
            ),
            authority = ProductionEntitlementAuthority,
            nowMillis = clock.nowMillis()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EntitlementState())

    val rewardsSnapshot: StateFlow<RewardsEngineSnapshot> = rewardRecords
        .map { records -> RewardsEngine.buildSnapshot(records, clock.nowMillis()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsEngineSnapshot())

    private val _pendingRankCelebration = MutableStateFlow<DisciplineRank?>(null)
    val pendingRankCelebration: StateFlow<DisciplineRank?> = _pendingRankCelebration.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    private val focusFinishMutex = Mutex()

    private val refreshMutex = Mutex()

    init {
        viewModelScope.launch {
            while (isActive) {
                refreshCurrentDate()
                delay(15_000L)
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                repo.observeAllHabits(),
                repo.observeAllLogs(),
                repo.observeAllTasks(),
                loadedSettings.filterNotNull(),
                currentDate
            ) { habits, logs, tasks, currentSettings, today ->
                val evaluation = DisciplineRankingEngine.evaluate(
                    habits = habits,
                    logs = logs,
                    tasks = tasks,
                    persistedRawRecords = currentSettings.rankUnlockRecords,
                    today = today,
                    nowMillis = clock.nowMillis()
                )
                Pair(evaluation, currentSettings)
            }.collect { (evaluation, currentSettings) ->
                _rankingState.value = evaluation.state
                if (evaluation.reconciledRecords != currentSettings.rankUnlockRecords) {
                    prefs.saveRankUnlockRecordsIfChanged(evaluation.reconciledRecords)
                }
                if (currentSettings.celebratedRankIds.any { it !in evaluation.reconciledRecords.keys }) {
                    prefs.pruneCelebratedRanksTo(evaluation.reconciledRecords.keys)
                }
                if (currentSettings.onboardingCompleted) {
                    val uncelebrated = evaluation.state.newlyUnlockedRanks
                        .filter { it.id !in currentSettings.celebratedRankIds }
                    if (uncelebrated.isNotEmpty()) {
                        val highestNew = uncelebrated.maxByOrNull { it.tier }
                        if (highestNew != null) {
                            _pendingRankCelebration.value = highestNew
                        }
                        prefs.markRanksCelebrated(uncelebrated.map { it.id }.toSet())
                    }
                }
                withContext(Dispatchers.IO) {
                    repo.syncRewardsWithRanking(
                        rankingState = evaluation.state,
                        consumedRewardClaims = currentSettings.consumedRewardClaims,
                        billingSnapshot = PlayBillingEntitlementSnapshot(),
                        featureConfig = EntitlementFeatureConfig(
                            enforceTaskLimits = false,
                            enforceThemeLocks = false
                        ),
                        entitlementAuthority = ProductionEntitlementAuthority
                    )
                }
            }
        }
    }

    fun dismissRankCelebration() {
        _pendingRankCelebration.value = null
    }

    fun claimReward(rewardId: String) {
        viewModelScope.launch {
            val consumed = loadedSettings.value?.consumedRewardClaims ?: emptySet()
            val result = withContext(Dispatchers.IO) {
                repo.claimTemporaryPremiumReward(
                    rewardId = rewardId,
                    consumedRewardClaims = consumed,
                    billingSnapshot = PlayBillingEntitlementSnapshot(),
                    featureConfig = EntitlementFeatureConfig(
                        enforceTaskLimits = false,
                        enforceThemeLocks = false
                    ),
                    entitlementAuthority = ProductionEntitlementAuthority,
                    verificationProvider = ProductionRewardVerificationProvider,
                    onClaimConsumed = { claimedId -> prefs.recordConsumedRewardClaim(claimedId) }
                )
            }
            when (result) {
                is RewardClaimResult.PendingVerification ->
                    _messages.tryEmit("Reward claim submitted and awaiting server verification.")
                is RewardClaimResult.Activated ->
                    _messages.tryEmit("Temporary Premium reward activated.")
                is RewardClaimResult.PreservedDueToActiveEntitlement ->
                    _messages.tryEmit("Reward preserved while ${result.activeTier.displayName} is active.")
                is RewardClaimResult.AlreadyClaimed ->
                    _messages.tryEmit("This reward has already been claimed.")
                is RewardClaimResult.NotEarned ->
                    _messages.tryEmit("Complete the required milestone before claiming this reward.")
                is RewardClaimResult.AutoUnlockedNotManuallyClaimable ->
                    _messages.tryEmit("Badges and permanent cosmetics unlock automatically.")
                is RewardClaimResult.Rejected ->
                    _messages.tryEmit(result.reason)
            }
        }
    }

    fun refreshCurrentDate() {
        val observedToday = clock.today()
        if (observedToday != _currentDate.value) {
            _currentDate.value = observedToday
            refreshPlatform()
        }
        val highest = parseIsoDateOrNull(settings.value.streakHighestObservedDateIso)
        if (highest == null || observedToday.isAfter(highest)) {
            viewModelScope.launch {
                prefs.recordObservedDateIfHigher(observedToday.toString())
            }
        }
    }

    private fun parseIsoDateOrNull(raw: String): LocalDate? {
        if (raw.isBlank()) return null
        return runCatching { LocalDate.parse(raw) }.getOrNull()
    }

    private fun currentHighestObservedDate(): LocalDate? =
        parseIsoDateOrNull(settings.value.streakHighestObservedDateIso)

    private fun emitBlockReason(reason: HabitScheduleEngine.CompletionDateBlockReason) {
        val msg = when (reason) {
            HabitScheduleEngine.CompletionDateBlockReason.ALLOWED -> return
            HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE ->
                "Future dates are locked until they arrive."
            HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY ->
                "Only today's and yesterday's items can be updated."
            HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED ->
                "Device date appears rolled back; restore automatic date & time to log completions."
            HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT ->
                "Invalid date for completion."
        }
        _messages.tryEmit(msg)
    }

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
            val todayIso = clock.today().toString()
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
    fun toggleHabit(habit: HabitEntity, dateIso: String = _currentDate.value.toString()) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        viewModelScope.launch {
            val outcome = repo.toggleHabitCompletionGuarded(habit, dateIso, highest)
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
            } else {
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshPlatform()
            }
        }
    }

    fun logHabitValue(habit: HabitEntity, dateIso: String, value: Double, note: String = "") {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        viewModelScope.launch {
            val outcome = repo.logHabitValueGuarded(habit, dateIso, value, note, highest)
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
            } else {
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshPlatform()
            }
        }
    }

    fun setHabitState(habit: HabitEntity, dateIso: String, state: HabitDayState, value: Double = 0.0) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        viewModelScope.launch {
            val outcome = repo.setHabitExplicitStateGuarded(habit.id, dateIso, state, value, highest)
            if (!outcome.applied) {
                emitBlockReason(outcome.blockReason)
            } else {
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshPlatform()
            }
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val resolvedIconKey = `in`.evorez.executing.ui.components.inferHabitIconKey(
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
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        viewModelScope.launch {
            val outcome = repo.toggleTaskGuarded(task, highest)
            if (!outcome.allowed) {
                emitBlockReason(outcome.reason)
            } else {
                prefs.recordObservedDateIfHigher(clock.today().toString())
                refreshPlatform()
            }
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
            val todayIso = clock.today().toString()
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
            focusFinishMutex.withLock {
                val cur = prefs.getSnapshot()
                if (!cur.activeFocusRunning && cur.activeFocusAccumulatedMs <= 0L && cur.activeFocusStartEpochMs <= 0L) {
                    return@withLock
                }
                val elapsedMs = FocusTimerEngine.computeElapsedMillis(
                    isRunning = cur.activeFocusRunning,
                    startEpochMs = cur.activeFocusStartEpochMs,
                    accumulatedMs = cur.activeFocusAccumulatedMs
                )
                val elapsedSec = (elapsedMs / 1000L).toInt()
                val mode = runCatching { FocusModeType.valueOf(cur.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
                val phase = runCatching { FocusSessionPhase.valueOf(cur.activeFocusPhase) }.getOrDefault(FocusSessionPhase.WORK)
                val now = clock.nowMillis()
                val todayIso = clock.today().toString()
                val highest = parseIsoDateOrNull(cur.streakHighestObservedDateIso)

                // Clear active timer state atomically before async refresh to prevent duplicate completion
                prefs.update {
                    it.copy(
                        activeFocusRunning = false,
                        activeFocusStartEpochMs = 0L,
                        activeFocusAccumulatedMs = 0L
                    )
                }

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
                        if (repo.addFocusProgressToHabit(cur.activeFocusLinkedHabitId, todayIso, mins, highest)) {
                            prefs.recordObservedDateIfHigher(todayIso)
                        }
                    }
                }

                if (completed && cur.focusSoundEnabled) {
                    runCatching {
                        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        RingtoneManager.getRingtone(app, uri)?.play()
                    }
                }

                FocusForegroundService.stop(app)
                refreshPlatform()
                _messages.tryEmit(if (completed) "Focus session completed" else "Focus session saved")
            }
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
}

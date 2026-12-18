package `in`.evorez.executing.ui

import android.app.Application
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.backup.BackupInputFormat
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
import `in`.evorez.executing.data.repository.HabitMutationOutcome
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.data.repository.TrackerMutationOutcome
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
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.StreakIntelligenceEngine
import `in`.evorez.executing.domain.engine.StreakIntelligenceSummary
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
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

data class PendingUndoAction(
    val id: Long,
    val label: String,
    val habitId: Long? = null,
    val dateIso: String,
    val habitOutcome: HabitMutationOutcome? = null,
    val trackerOutcome: TrackerMutationOutcome? = null,
    val previousTask: TaskEntity? = null,
    val previousBlock: PlannerBlockEntity? = null,
    val smartPasteSnapshots: List<HabitEntity>? = null
)

class ExecutingViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ExecutingApplication
    val db = app.database
    val prefs = app.preferences
    val repo = app.repository
    val clock: ExecutingClock = SystemExecutingClock

    private val _currentDate = MutableStateFlow(clock.today())
    val currentDate: StateFlow<LocalDate> = _currentDate.asStateFlow()
    private val _nowMillis = MutableStateFlow(clock.nowMillis())
    private var lastObservedZoneId: java.time.ZoneId = clock.zoneId()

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

    /**
     * In-memory ViewModel-scoped Smart Paste draft so up to 200k-char inputs and 1,000-item
     * previews survive configuration changes without entering Android's Binder-limited SavedState.
     */
    private val _smartPasteDraft = MutableStateFlow<SmartPasteDraft?>(null)
    val smartPasteDraft: StateFlow<SmartPasteDraft?> = _smartPasteDraft.asStateFlow()

    fun updateSmartPasteDraft(draft: SmartPasteDraft?) {
        _smartPasteDraft.value = draft
    }

    val rewardRecords: StateFlow<List<RewardRecordEntity>> = repo.observeRewardRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val entitlementState: StateFlow<EntitlementState> = combine(
        rewardRecords,
        currentDate,
        _nowMillis
    ) { records, _, nowMs ->
        EntitlementResolver.resolve(
            rewardRecords = records,
            billingSnapshot = PlayBillingEntitlementSnapshot(),
            featureConfig = EntitlementFeatureConfig(
                enforceTaskLimits = false,
                enforceThemeLocks = false
            ),
            authority = ProductionEntitlementAuthority,
            nowMillis = nowMs
        )
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EntitlementState())

    val rewardsSnapshot: StateFlow<RewardsEngineSnapshot> = combine(
        rewardRecords,
        _nowMillis
    ) { records, nowMs ->
        RewardsEngine.buildSnapshot(records, nowMs)
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RewardsEngineSnapshot())

    val isMaxAuraActive: StateFlow<Boolean> = combine(
        rewardsSnapshot,
        settings
    ) { snapshot, currentSettings ->
        snapshot.hasMaxAuraHolderCosmetic && currentSettings.maxAuraEnabled
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val streakIntelligence: StateFlow<StreakIntelligenceSummary> = combine(
        allHabits,
        allLogs,
        allTasks,
        settings,
        _rankingState,
        currentDate
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val habits = values[0] as List<HabitEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[1] as List<HabitLogEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = values[2] as List<TaskEntity>
        val currentSettings = values[3] as AppSettings
        val currentRanking = values[4] as DisciplineRankingState
        val today = values[5] as LocalDate
        StreakIntelligenceEngine.analyze(
            habits = habits,
            logs = logs,
            tasks = tasks,
            rescuedDateIsos = currentSettings.streakRescuedDateIsos,
            rankingState = currentRanking,
            today = today,
            highestObservedDate = parseIsoDateOrNull(currentSettings.streakHighestObservedDateIso),
            rescuePolicy = DisabledStreakRescuePolicy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StreakIntelligenceSummary())

    val featuredBadgeRank: StateFlow<DisciplineRank?> = combine(
        settings,
        _rankingState
    ) { currentSettings, currentRanking ->
        val selectedId = currentSettings.featuredBadgeRankId.trim()
        if (selectedId.isEmpty()) null
        else currentRanking.unlockedBadges.firstOrNull { it.rank.id == selectedId }?.rank
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _pendingRankCelebrationQueue = MutableStateFlow<List<DisciplineRank>>(emptyList())
    val pendingRankCelebrationQueue: StateFlow<List<DisciplineRank>> = _pendingRankCelebrationQueue.asStateFlow()
    val pendingRankCelebration: StateFlow<DisciplineRank?> = _pendingRankCelebrationQueue
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    private val _undoEvents = MutableSharedFlow<PendingUndoAction>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<PendingUndoAction> = _undoEvents.asSharedFlow()
    private val focusFinishMutex = Mutex()
    private val mutationMutex = Mutex()
    private val activeActionKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val undoSeq = java.util.concurrent.atomic.AtomicLong(0L)

    private val refreshMutex = Mutex()

    init {
        viewModelScope.launch {
            while (isActive) {
                refreshCurrentDate()
                delay(15_000L)
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            app.pendingRestoreRecovery.await()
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
                val unlockedIds = evaluation.state.unlockedBadges.map { it.rank.id }.toSet()
                if (currentSettings.featuredBadgeRankId.isNotBlank() &&
                    currentSettings.featuredBadgeRankId !in unlockedIds
                ) {
                    prefs.setFeaturedBadgeRankId("")
                }
                if (currentSettings.onboardingCompleted) {
                    val alreadyQueued = _pendingRankCelebrationQueue.value.map { it.id }.toSet()
                    val uncelebrated = evaluation.state.newlyUnlockedRanks
                        .filter { it.id !in currentSettings.celebratedRankIds && it.id !in alreadyQueued }
                        .sortedBy { it.tier }
                    if (uncelebrated.isNotEmpty()) {
                        _pendingRankCelebrationQueue.value = (_pendingRankCelebrationQueue.value + uncelebrated)
                            .distinctBy { it.id }
                            .sortedBy { it.tier }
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
        val current = _pendingRankCelebrationQueue.value
        if (current.isNotEmpty()) {
            _pendingRankCelebrationQueue.value = current.drop(1)
        }
    }

    fun setFeaturedBadgeRank(rank: DisciplineRank?) {
        viewModelScope.launch {
            if (rank == null || rank == DisciplineRank.UNRANKED) {
                prefs.setFeaturedBadgeRankId("")
                _messages.tryEmit("Featured profile badge reset to your highest earned rank.")
                return@launch
            }
            val isUnlocked = _rankingState.value.unlockedBadges.any { it.rank == rank }
            if (!isUnlocked) {
                _messages.tryEmit("Unlock ${rank.title} (${rank.requiredDays}d) before featuring this badge.")
                return@launch
            }
            prefs.setFeaturedBadgeRankId(rank.id)
            _messages.tryEmit("${rank.title} equipped as featured profile badge.")
        }
    }

    fun setMaxAuraEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (!rewardsSnapshot.value.hasMaxAuraHolderCosmetic) {
                _messages.tryEmit("Earn 365 genuine qualifying days to unlock Max Aura.")
                return@launch
            }
            prefs.setMaxAuraEnabled(enabled)
            _messages.tryEmit(if (enabled) "Max Aura visual treatment enabled." else "Max Aura visual treatment paused.")
        }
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
        val nowMs = clock.nowMillis()
        val observedZone = clock.zoneId()
        val observedToday = clock.today()
        val dateOrZoneChanged = observedToday != _currentDate.value || observedZone != lastObservedZoneId
        val hasExpiryBoundaryCrossed = rewardRecords.value.any { record ->
            record.status == RewardLifecycleStatus.ACTIVE &&
                record.expiresAtMillis != null &&
                nowMs >= record.expiresAtMillis
        }
        if (dateOrZoneChanged || hasExpiryBoundaryCrossed) {
            _nowMillis.value = nowMs
        }
        if (dateOrZoneChanged) {
            lastObservedZoneId = observedZone
            _currentDate.value = observedToday
            refreshPlatform()
        }
        val currentLoaded = loadedSettings.value ?: return
        val highest = parseIsoDateOrNull(currentLoaded.streakHighestObservedDateIso)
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
        val key = "habit_toggle_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val outcome = repo.toggleHabitCompletionGuarded(habit, dateIso, highest, cupMl)
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshPlatform()
                        val wasDone = outcome.previousLog?.state == HabitDayState.COMPLETED
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = if (wasDone) "Marked incomplete: ${habit.name}" else "Completed: ${habit.name}",
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome
                            )
                        )
                    }
                }
            } finally {
                activeActionKeys.remove(key)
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
        val key = "habit_log_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val outcome = repo.logHabitValueGuarded(habit, dateIso, value, note, highest, cupMl)
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshPlatform()
                        val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                        val qty = LinkedTrackerEngine.formatQuantity(value.coerceAtLeast(0.0), unitLabel)
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = "${habit.name}: $qty",
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome
                            )
                        )
                    }
                }
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun incrementHabitQuickly(habit: HabitEntity, dateIso: String, delta: Double) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        viewModelScope.launch {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.incrementHabitValueGuarded(habit.id, dateIso, delta, highest, cupMl)
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshPlatform()
                    val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                    val target = HabitScheduleEngine.effectiveTargetValue(habit)
                    val msg = "${habit.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newRecordedValue, unitLabel)} / ${LinkedTrackerEngine.formatQuantity(target, unitLabel)}"
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = msg,
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                }
            }
        }
    }

    fun performUndo(action: PendingUndoAction) {
        val highest = currentHighestObservedDate()
        viewModelScope.launch {
            mutationMutex.withLock {
                var skippedBecauseModified = false
                action.habitOutcome?.let { hOut ->
                    action.habitId?.let { hid ->
                        val restored = repo.restoreHabitLog(
                            habitId = hid,
                            dateIso = action.dateIso,
                            previous = hOut.previousLog,
                            highestObservedDate = highest,
                            linkedTrackerId = hOut.linkedTrackerId,
                            previousTrackerLog = hOut.previousTrackerLog,
                            previousSiblingHabitLogs = hOut.previousSiblingHabitLogs,
                            expectedRecordedValue = hOut.newRecordedValue
                        )
                        if (!restored) skippedBecauseModified = true
                    }
                }
                action.trackerOutcome?.let { tOut ->
                    val restored = repo.restoreTrackerAndHabitLogs(
                        outcome = tOut,
                        highestObservedDate = highest,
                        requireUnmodifiedSinceOutcome = true
                    )
                    if (!restored) skippedBecauseModified = true
                }
                action.previousTask?.let { prevTask ->
                    val current = db.taskDao().getTask(prevTask.id)
                    if (current != null &&
                        current.title == prevTask.title &&
                        current.notes == prevTask.notes &&
                        current.dateIso == prevTask.dateIso &&
                        current.isCompleted != prevTask.isCompleted
                    ) {
                        repo.saveTask(prevTask)
                    } else {
                        skippedBecauseModified = true
                    }
                }
                action.previousBlock?.let { prevBlock ->
                    val current = db.plannerBlockDao().getBlock(prevBlock.id)
                    if (current != null &&
                        current.title == prevBlock.title &&
                        current.notes == prevBlock.notes &&
                        current.dateIso == prevBlock.dateIso &&
                        current.isCompleted != prevBlock.isCompleted
                    ) {
                        repo.savePlannerBlock(prevBlock)
                    } else {
                        skippedBecauseModified = true
                    }
                }
                action.smartPasteSnapshots?.let { snapshots ->
                    val outcome = repo.undoSmartPasteBatch(snapshots)
                    if (outcome.protectedCount > 0 && outcome.removedCount == 0) {
                        skippedBecauseModified = true
                    } else if (outcome.protectedCount > 0) {
                        _messages.tryEmit(
                            "Undid ${outcome.removedCount} task${if (outcome.removedCount == 1) "" else "s"} (${outcome.protectedCount} edited or completed kept)"
                        )
                    }
                }
                if (skippedBecauseModified) {
                    _messages.tryEmit("Undo skipped: newer edit already saved")
                }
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
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.setHabitExplicitStateGuarded(habit.id, dateIso, state, value, highest, cupMl)
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshPlatform()
                }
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
            repo.saveHabit(
                habit = habit.copy(iconKey = resolvedIconKey),
                syncTrackerOnNewLinkDateIso = clock.today().toString(),
                waterCupSizeMl = settings.value.waterCupSizeMl
            )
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
        val highest = currentHighestObservedDate()
        viewModelScope.launch {
            repo.saveTask(task, highestObservedDate = highest)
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
        val key = "task_toggle_${task.id}"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val outcome = repo.toggleTaskGuarded(task, highest)
                    if (!outcome.allowed) {
                        emitBlockReason(outcome.reason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshPlatform()
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = if (!task.isCompleted) "Completed: ${task.title}" else "Marked incomplete: ${task.title}",
                                dateIso = task.dateIso,
                                previousTask = task
                            )
                        )
                    }
                }
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun togglePlannerBlock(block: PlannerBlockEntity) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(block.dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        val key = "block_toggle_${block.id}"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val outcome = repo.togglePlannerBlockGuarded(block, highest)
                    if (!outcome.allowed) {
                        emitBlockReason(outcome.reason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshPlatform()
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = if (!block.isCompleted) "Completed block: ${block.title}" else "Reopened block: ${block.title}",
                                dateIso = block.dateIso,
                                previousBlock = block
                            )
                        )
                    }
                }
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun dismissSmartNextAction(key: String) {
        val todayIso = clock.today().toString()
        viewModelScope.launch {
            prefs.update { s ->
                val existing = if (s.dismissedNextActionDateIso == todayIso) s.dismissedNextActionKeys else emptySet()
                s.copy(
                    dismissedNextActionDateIso = todayIso,
                    dismissedNextActionKeys = existing + key
                )
            }
        }
    }

    fun rolloverDayClosingSelection(
        onceHabitIds: List<Long>,
        taskIds: List<Long>,
        targetDateIso: String
    ) {
        viewModelScope.launch {
            repo.rolloverDayClosingSelection(onceHabitIds, taskIds, targetDateIso)
            refreshPlatform()
            val total = onceHabitIds.distinct().size + taskIds.distinct().size
            if (total > 0) {
                _messages.tryEmit("Moved $total item${if (total == 1) "" else "s"} to tomorrow")
            }
        }
    }

    fun saveTomorrowTopThree(tomorrowIso: String, titles: List<String>, replaceExisting: Boolean = false) {
        viewModelScope.launch {
            repo.saveTomorrowTopThree(tomorrowIso, titles, replaceExisting)
            refreshPlatform()
            _messages.tryEmit("Tomorrow's Top 3 updated")
        }
    }

    fun markDayClosingCompleted(dateIso: String = clock.today().toString()) {
        viewModelScope.launch {
            prefs.update { it.copy(dayClosingCompletedDateIso = dateIso) }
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
        val highest = currentHighestObservedDate()
        viewModelScope.launch {
            repo.savePlannerBlock(block, highestObservedDate = highest)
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
        val key = "tracker_log_${trackerId}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val highest = currentHighestObservedDate()
                    val cupMl = settings.value.waterCupSizeMl
                    val outcome = repo.logTrackerValueWithLinkedHabits(
                        trackerId = trackerId,
                        dateIso = dateIso,
                        value = value,
                        note = note,
                        highestObservedDate = highest,
                        waterCupSizeMl = cupMl
                    )
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        refreshPlatform()
                        val t = trackers.value.firstOrNull { it.id == trackerId }
                        val label = t?.let {
                            "${it.name}: ${LinkedTrackerEngine.formatQuantity(value, it.unit)}"
                        } ?: "Tracker updated"
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = label,
                                dateIso = dateIso,
                                trackerOutcome = outcome
                            )
                        )
                    }
                }
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun deleteTrackerLog(trackerId: Long, dateIso: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val highest = currentHighestObservedDate()
                val outcome = repo.deleteTrackerLogWithLinkedHabits(trackerId, dateIso, highest)
                if (outcome.applied) {
                    refreshPlatform()
                    val t = trackers.value.firstOrNull { it.id == trackerId }
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Cleared ${t?.name ?: "tracker"} record",
                            dateIso = dateIso,
                            trackerOutcome = outcome
                        )
                    )
                }
            }
        }
    }

    fun updateTrackerTarget(tracker: PersonalTrackerEntity, dailyTarget: Double?) {
        viewModelScope.launch {
            repo.updateTracker(tracker.copy(dailyTarget = dailyTarget))
            _messages.tryEmit("Target updated")
        }
    }

    fun linkHabitToTracker(
        habitId: Long,
        trackerId: Long,
        strategy: LinkResolutionStrategy,
        referenceDateIso: String = clock.today().toString()
    ) {
        viewModelScope.launch {
            val cupMl = settings.value.waterCupSizeMl
            if (repo.linkHabitToTracker(habitId, trackerId, strategy, referenceDateIso, cupMl)) {
                refreshPlatform()
                _messages.tryEmit("Habit linked to tracker")
            }
        }
    }

    fun unlinkHabitFromTracker(habitId: Long) {
        viewModelScope.launch {
            if (repo.unlinkHabitFromTracker(habitId)) {
                refreshPlatform()
                _messages.tryEmit("Tracker unlinked (history preserved)")
            }
        }
    }

    fun incrementTrackerQuickly(trackerId: Long, dateIso: String, delta: Double, clampToScale: Boolean = true) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val highest = currentHighestObservedDate()
                val cupMl = settings.value.waterCupSizeMl
                val outcome = repo.incrementTrackerValueWithLinkedHabits(
                    trackerId = trackerId,
                    dateIso = dateIso,
                    delta = delta,
                    clampToScale = clampToScale,
                    highestObservedDate = highest,
                    waterCupSizeMl = cupMl
                )
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    refreshPlatform()
                    val t = trackers.value.firstOrNull { it.id == trackerId }
                    val label = t?.let {
                        "${it.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newTrackerValue, it.unit)}"
                    } ?: "Tracker updated"
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = label,
                            dateIso = dateIso,
                            trackerOutcome = outcome
                        )
                    )
                }
            }
        }
    }

    fun quickLogWater(deltaLitres: Double? = null) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val water = trackers.value.firstOrNull { it.key == "water" } ?: return@launch
                val cupMl = settings.value.waterCupSizeMl
                val step = deltaLitres ?: LinkedTrackerEngine.waterCupDeltaInTrackerUnit(water, cupMl)
                val todayIso = clock.today().toString()
                val highest = currentHighestObservedDate()
                val outcome = repo.incrementTrackerValueWithLinkedHabits(
                    trackerId = water.id,
                    dateIso = todayIso,
                    delta = step,
                    clampToScale = true,
                    highestObservedDate = highest,
                    waterCupSizeMl = cupMl
                )
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                } else {
                    refreshPlatform()
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "${water.name}: ${LinkedTrackerEngine.formatQuantity(outcome.newTrackerValue, water.unit)}",
                            dateIso = todayIso,
                            trackerOutcome = outcome
                        )
                    )
                }
            }
        }
    }

    /**
     * Pre-populates Focus Studio for a habit without resetting any active/paused Focus session.
     * Returns true if pre-populated cleanly, false if an active session was preserved.
     */
    fun prepareFocusForHabit(habit: HabitEntity, currentRecordedMinutes: Double = 0.0): Boolean {
        val cur = settings.value
        if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
            _messages.tryEmit("Active Focus session preserved")
            return false
        }
        val targetMin = HabitScheduleEngine.effectiveTargetValue(habit).toInt().coerceAtLeast(1)
        val remainingMin = (targetMin - currentRecordedMinutes.toInt()).coerceAtLeast(1).coerceAtMost(180)
        val mode = if (remainingMin in listOf(15, 25, 30, 45, 50, 60)) FocusModeType.POMODORO else FocusModeType.COUNTDOWN
        viewModelScope.launch {
            prefs.update {
                if (it.activeFocusRunning || it.activeFocusAccumulatedMs > 0L) {
                    it
                } else {
                    it.copy(
                        activeFocusMode = mode.name,
                        activeFocusPhase = FocusSessionPhase.WORK.name,
                        activeFocusPlannedSeconds = remainingMin * 60,
                        activeFocusLinkedHabitId = habit.id,
                        activeFocusLinkedTaskId = -1L,
                        activeFocusLinkedGoalId = habit.linkedGoalId ?: -1L,
                        activeFocusLabel = habit.name
                    )
                }
            }
        }
        return true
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
                val anchor = if (it.activeFocusAccumulatedMs <= 0L || it.activeFocusSessionAnchorMs <= 0L) {
                    now
                } else {
                    it.activeFocusSessionAnchorMs
                }
                it.copy(
                    activeFocusRunning = true,
                    activeFocusMode = mode.name,
                    activeFocusPhase = phase.name,
                    activeFocusStartEpochMs = now,
                    activeFocusSessionAnchorMs = anchor,
                    activeFocusPlannedSeconds = plannedSeconds,
                    activeFocusLinkedHabitId = linkedHabitId ?: -1L,
                    activeFocusLinkedTaskId = linkedTaskId ?: -1L,
                    activeFocusLinkedGoalId = linkedGoalId ?: -1L,
                    activeFocusLabel = label
                )
            }
            FocusForegroundService.start(app)
            launch(Dispatchers.IO) { runCatching { WidgetRefresher.refreshAll(app) } }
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
            launch(Dispatchers.IO) { runCatching { WidgetRefresher.refreshAll(app) } }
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
                val sessionStartEpoch = cur.activeFocusSessionAnchorMs.takeIf { it > 0L }
                    ?: cur.activeFocusStartEpochMs.takeIf { it > 0L }
                    ?: (now - elapsedMs).coerceAtLeast(1L)
                val alreadyCredited = sessionStartEpoch > 0L && cur.lastCreditedFocusStartEpochMs == sessionStartEpoch

                // Persist idempotently in Room FIRST so an interrupted save or process kill
                // never drops a completed session; repeated retries remain safely ignored.
                if ((elapsedSec >= 10 || completed) && !alreadyCredited) {
                    val inserted = repo.recordFocusSessionAndCreditHabitOnce(
                        session = FocusSessionEntity(
                            dateIso = todayIso,
                            mode = mode,
                            phase = phase,
                            plannedSeconds = cur.activeFocusPlannedSeconds,
                            elapsedSeconds = elapsedSec,
                            startedAtMillis = sessionStartEpoch,
                            endedAtMillis = now,
                            completed = completed,
                            linkedHabitId = cur.activeFocusLinkedHabitId.takeIf { it > 0 },
                            linkedTaskId = cur.activeFocusLinkedTaskId.takeIf { it > 0 },
                            linkedGoalId = cur.activeFocusLinkedGoalId.takeIf { it > 0 },
                            label = cur.activeFocusLabel
                        ),
                        updateLinkedHabit = updateLinkedHabit && phase == FocusSessionPhase.WORK,
                        highestObservedDate = highest,
                        waterCupSizeMl = cur.waterCupSizeMl
                    )
                    if (inserted && updateLinkedHabit && cur.activeFocusLinkedHabitId > 0 && phase == FocusSessionPhase.WORK) {
                        prefs.recordObservedDateIfHigher(todayIso)
                    }
                }

                prefs.update {
                    it.copy(
                        activeFocusRunning = false,
                        activeFocusStartEpochMs = 0L,
                        activeFocusAccumulatedMs = 0L,
                        activeFocusSessionAnchorMs = 0L,
                        lastCreditedFocusStartEpochMs = if (sessionStartEpoch > 0L) sessionStartEpoch else it.lastCreditedFocusStartEpochMs
                    )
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
                    activeFocusAccumulatedMs = 0L,
                    activeFocusSessionAnchorMs = 0L
                )
            }
            FocusForegroundService.stop(app)
            launch(Dispatchers.IO) { runCatching { WidgetRefresher.refreshAll(app) } }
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

    fun duplicateCustomTemplate(id: Long) {
        viewModelScope.launch {
            val newId = repo.duplicateCustomTemplate(id)
            if (newId != null) {
                _messages.tryEmit("Template duplicated")
            }
        }
    }

    fun deleteCustomTemplate(id: Long) {
        viewModelScope.launch { repo.deleteCustomTemplate(id) }
    }

    // --- Smart Paste Batch Import ---
    fun submitSmartPaste(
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
                            refreshPlatform()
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
        app.pendingRestoreRecovery.await()
        BackupManager.createBackupJson(db, prefs)
    }

    suspend fun buildEncryptedBackup(passwordChars: CharArray): String = withContext(Dispatchers.Default) {
        app.pendingRestoreRecovery.await()
        BackupManager.createEncryptedBackup(
            db = db,
            prefs = prefs,
            passwordChars = passwordChars
        )
    }

    suspend fun recordLocalBackupTimestamp(millis: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        prefs.recordLocalBackupTimestamp(millis)
    }

    suspend fun buildCsvExport(): String = withContext(Dispatchers.IO) {
        app.pendingRestoreRecovery.await()
        CsvExporter.exportHabitsAndLogsCsv(db)
    }

    fun inspectBackupFormat(rawText: String): BackupInputFormat = BackupManager.inspectBackupFormat(rawText)

    fun validateBackup(rawJson: String): BackupValidationResult = BackupManager.validateAndPreview(rawJson)

    suspend fun validateEncryptedBackup(
        rawEnvelopeText: String,
        passwordChars: CharArray
    ): Result<BackupValidationResult.Valid> = withContext(Dispatchers.Default) {
        BackupManager.validateAndDecryptEncryptedBackup(
            rawEnvelopeText = rawEnvelopeText,
            passwordChars = passwordChars
        )
    }

    suspend fun restoreBackup(rawJson: String): Result<BackupPreview> = withContext(Dispatchers.IO) {
        app.pendingRestoreRecovery.await()
        BackupManager.restoreFromJson(
            rawJson = rawJson,
            db = db,
            prefs = prefs,
            journalFile = BackupManager.defaultRestoreJournalFile(app)
        ).also {
            if (it.isSuccess) refreshPlatform()
        }
    }

    suspend fun restoreEncryptedBackup(
        rawEnvelopeText: String,
        passwordChars: CharArray
    ): Result<BackupPreview> = withContext(Dispatchers.IO) {
        app.pendingRestoreRecovery.await()
        BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = rawEnvelopeText,
            passwordChars = passwordChars,
            db = db,
            prefs = prefs,
            journalFile = BackupManager.defaultRestoreJournalFile(app)
        ).also {
            if (it.isSuccess) refreshPlatform()
        }
    }

    fun clearAllData() {
        _smartPasteDraft.value = null
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                app.pendingRestoreRecovery.await()
                BackupManager.clearAllUserData(
                    db = db,
                    prefs = prefs,
                    context = app,
                    journalFile = BackupManager.defaultRestoreJournalFile(app)
                )
            }
            refreshPlatform()
            _messages.tryEmit("All local data cleared")
        }
    }
}

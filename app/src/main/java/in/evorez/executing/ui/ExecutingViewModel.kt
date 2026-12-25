package `in`.evorez.executing.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.ExecutingApplication
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountUiState
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.cloud.CloudBackupScheduler
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.backup.ExecutionReportData
import `in`.evorez.executing.data.backup.ReportExporter
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GoalWithMilestones
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.repository.HabitMutationOutcome
import `in`.evorez.executing.data.repository.InboxConversionUndoSnapshot
import `in`.evorez.executing.data.repository.SmartPasteBatchOutcome
import `in`.evorez.executing.data.repository.SmartPasteBulkSettings
import `in`.evorez.executing.data.repository.SmartPasteImportEntry
import `in`.evorez.executing.data.repository.TrackerMutationOutcome
import `in`.evorez.executing.domain.engine.ComebackEngine
import `in`.evorez.executing.domain.engine.AccountabilityCommitmentConfig
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.DisabledStreakRescuePolicy
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.ExecutionStreakSummary
import `in`.evorez.executing.domain.engine.FocusScheduleEngine
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.GuidedProgramDefinition
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.GuidedRoutineEngine
import `in`.evorez.executing.domain.engine.GuidedRoutinePhase
import `in`.evorez.executing.domain.engine.GuidedRoutineSessionState
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.MarkdownExportDataset
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.domain.engine.MarkdownExportOptions
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.billing.BillingEntitlementBridge
import `in`.evorez.executing.domain.billing.PlayBillingEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakFreezeEvaluationResult
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassState
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.engine.WelcomeBackAction
import `in`.evorez.executing.domain.engine.WelcomeBackSuggestion
import `in`.evorez.executing.domain.engine.RewardsEngineSnapshot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.StreakIntelligenceEngine
import `in`.evorez.executing.domain.engine.StreakIntelligenceSummary
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.model.AccentPalette
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BaseAppearance
import `in`.evorez.executing.domain.model.FocusAmbientSound
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.FocusScheduleRule
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.display.LauncherIconVariant
import `in`.evorez.executing.platform.export.MarkdownExportWorker
import `in`.evorez.executing.platform.export.MarkdownSafStorage
import `in`.evorez.executing.platform.export.MarkdownSafWriteOutcome
import `in`.evorez.executing.platform.focus.FocusCapabilities
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.focus.FocusProtectionRuntime
import `in`.evorez.executing.platform.focus.FocusSessionCoordinator
import `in`.evorez.executing.platform.focus.FocusTileService
import `in`.evorez.executing.platform.focus.FocusUsageSyncWorker
import `in`.evorez.executing.platform.inbox.InboxTileService
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.routines.GuidedRoutineForegroundService
import `in`.evorez.executing.ui.components.smartpaste.SmartPasteDraft
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.refresh.PlatformRefreshPolicy
import `in`.evorez.executing.platform.refresh.PlatformRefreshRequest
import `in`.evorez.executing.platform.refresh.WidgetRefreshDomain
import `in`.evorez.executing.ui.screens.onboarding.OnboardingHabitPreset
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    val smartPasteSnapshots: List<HabitEntity>? = null,
    val inboxConversionSnapshot: InboxConversionUndoSnapshot? = null,
    val restoredInboxItems: List<InboxItemEntity>? = null,
    val timetableImportBatchId: Long? = null,
    val skipKeyDeltaAdd: String? = null,
    val skipKeyDeltaRemove: String? = null,
    val gamificationEventKey: String? = null
)

fun taskSkipKey(taskId: Long, dateIso: String): String =
    `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.formatKey(taskId, dateIso)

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

    private val sharedAllHabitsFlow = repo.observeAllHabits()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    private val sharedAllLogsFlow = repo.observeAllLogs()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    private val sharedAllTasksFlow = repo.observeAllTasks()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val allHabits: StateFlow<List<HabitEntity>> = sharedAllHabitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allLogs: StateFlow<List<HabitLogEntity>> = sharedAllLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routines: StateFlow<List<RoutineWithHabits>> = repo.observeRoutines()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val routineCrossRefs: StateFlow<List<RoutineHabitCrossRef>> = repo.observeRoutineCrossRefs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val goals: StateFlow<List<GoalWithMilestones>> = repo.observeActiveGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allTasks: StateFlow<List<TaskEntity>> = sharedAllTasksFlow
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

    val inboxItems: StateFlow<List<InboxItemEntity>> = repo.observeInboxItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val inboxCount: StateFlow<Int> = repo.observeInboxCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val timetableBatches: StateFlow<List<TimetableBatchEntity>> = repo.observeTimetableBatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val timetableEntries: StateFlow<List<TimetableEntryEntity>> = repo.observeTimetableEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val timetableOverrides: StateFlow<List<TimetableOccurrenceOverrideEntity>> = repo.observeTimetableOverrides()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val voiceAttachments: StateFlow<List<VoiceJournalAttachmentEntity>> = repo.observeAllVoiceAttachments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val commitments: StateFlow<List<CommitmentChallengeEntity>> = repo.observeAllCommitments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val programEnrollments: StateFlow<List<GuidedProgramEnrollmentEntity>> = repo.observeAllProgramEnrollments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rewardLedgerEntries: StateFlow<List<RewardLedgerEntryEntity>> = repo.observeAllRewardLedgerEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookReadingStates: StateFlow<List<BookReadingStateEntity>> = repo.observeBookReadingStates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookHighlights: StateFlow<List<BookHighlightEntity>> = repo.observeBookHighlights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookBookmarks: StateFlow<List<BookBookmarkEntity>> = repo.observeBookBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookReadingSessions: StateFlow<List<BookReadingSessionEntity>> = repo.observeBookReadingSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookAppliedActions: StateFlow<List<BookAppliedActionEntity>> = repo.observeBookAppliedActions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- P1-B10.2A Digital Diary & Stationery ---
    val diaryNotebooks: StateFlow<List<DiaryNotebookEntity>> = repo.observeAllDiaryNotebooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryEntryMeta: StateFlow<List<DiaryEntryMetaEntity>> = repo.observeAllDiaryEntryMeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryAttachments: StateFlow<List<DiaryAttachmentEntity>> = repo.observeAllDiaryAttachments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryDecorations: StateFlow<List<DiaryDecorationEntity>> = repo.observeAllDiaryDecorations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diarySketches: StateFlow<List<DiarySketchEntity>> = repo.observeAllDiarySketches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryBookmarks: StateFlow<List<DiaryBookmarkEntity>> = repo.observeAllDiaryBookmarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryTemplates: StateFlow<List<DiaryTemplateEntity>> = repo.observeAllDiaryTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val diaryDrafts: StateFlow<List<DiaryDraftEntity>> = repo.observeAllDiaryDrafts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _unlockedNotebookAtMs = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val unlockedNotebookAtMs: StateFlow<Map<Long, Long>> = _unlockedNotebookAtMs.asStateFlow()

    private val _bookCatalog = MutableStateFlow<List<BookCatalogItem>>(emptyList())
    val bookCatalog: StateFlow<List<BookCatalogItem>> = _bookCatalog.asStateFlow()

    val streakFreezeState: StateFlow<StreakFreezeEvaluationResult> = combine(
        allHabits,
        allLogs,
        allTasks,
        settings,
        currentDate
    ) { habits, logs, tasks, currentSettings, today ->
        StreakFreezeEngine.reconcile(
            habits = habits,
            logs = logs,
            tasks = tasks,
            existingProtectedIsos = currentSettings.streakRescuedDateIsos,
            existingHistory = StreakFreezeEngine.decodeHistory(currentSettings.streakProtectionHistoryJson),
            currentTokens = currentSettings.streakFreezeTokens,
            earnedMilestones = currentSettings.streakFreezeEarnedMilestones,
            freezeEnabled = currentSettings.streakFreezeEnabled,
            autoFreezeEnabled = false, // Read-only flow never mutates tokens; foreground/mutation reconcile commits auto-freeze
            maxTokens = currentSettings.streakFreezeMaxTokens,
            earnIntervalDays = currentSettings.streakFreezeEarnIntervalDays,
            recoveryWindowHours = currentSettings.streakFreezeRecoveryWindowHours,
            today = today,
            highestObservedDate = parseIsoDateOrNull(currentSettings.streakHighestObservedDateIso)
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            StreakFreezeEvaluationResult(
                tokens = 0,
                earnedMilestones = 0,
                protectedDateIsos = emptySet(),
                history = emptyList(),
                newlyAutoProtectedDates = emptyList(),
                eligibleManualRecoveryDates = emptyList(),
                daysTowardNextToken = 0,
                earnIntervalDays = 7
            )
        )

    private val _lastVariableRewardOutcome = MutableStateFlow<VariableRewardOutcome?>(null)
    val lastVariableRewardOutcome: StateFlow<VariableRewardOutcome?> = _lastVariableRewardOutcome.asStateFlow()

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
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExecutionStreakSummary())

    private val _rankingState = MutableStateFlow(DisciplineRankingState())
    val rankingState: StateFlow<DisciplineRankingState> = _rankingState.asStateFlow()

    /**
     * In-memory ViewModel-scoped Smart Paste draft so up to 200k-char inputs and 1,000-item
     * previews survive configuration changes without entering Android's Binder-limited SavedState.
     */
    private val _smartPasteDraft = MutableStateFlow<SmartPasteDraft?>(null)
    val smartPasteDraft: StateFlow<SmartPasteDraft?> = _smartPasteDraft.asStateFlow()

    private val _welcomeBackSuggestion = MutableStateFlow<WelcomeBackSuggestion?>(null)
    val welcomeBackSuggestion: StateFlow<WelcomeBackSuggestion?> = _welcomeBackSuggestion.asStateFlow()

    fun updateSmartPasteDraft(draft: SmartPasteDraft?) {
        _smartPasteDraft.value = draft
    }

    fun onGenuineForegroundVisit(isUnlocked: Boolean) {
        if (!isUnlocked) return
        viewModelScope.launch {
            val snap = prefs.getSnapshot()
            if (!snap.onboardingCompleted) return@launch
            val nowMs = System.currentTimeMillis()
            val suggestion = ComebackEngine.evaluateWelcomeBack(
                lastForegroundVisitEpochMs = snap.lastForegroundVisitEpochMs,
                nowEpochMs = nowMs,
                activeHabits = activeHabits.value,
                allLogs = allLogs.value,
                welcomeBackEnabled = snap.welcomeBackEnabled,
                promptedInactivityKey = snap.welcomeBackPromptedInactivityKey
            )
            if (suggestion != null && _welcomeBackSuggestion.value == null) {
                _welcomeBackSuggestion.value = suggestion
            }
            prefs.update { it.copy(lastForegroundVisitEpochMs = nowMs) }
            reconcilePersonalGrowthState()
        }
    }

    fun resolveWelcomeBack(
        action: WelcomeBackAction,
        approvedSkipHabitIds: Set<Long> = emptySet()
    ) {
        val current = _welcomeBackSuggestion.value ?: return
        _welcomeBackSuggestion.value = null
        viewModelScope.launch {
            prefs.update { cur ->
                cur.copy(welcomeBackPromptedInactivityKey = current.inactivityKey)
            }
            if (action == WelcomeBackAction.FRESH_START) {
                val allowedIds = current.simplifyCandidateHabitIds.toSet()
                val explicitToSkip = approvedSkipHabitIds.intersect(allowedIds)
                if (explicitToSkip.isNotEmpty()) {
                    val todayIso = clock.today().toString()
                    val highest = currentHighestObservedDate()
                    val cupMl = settings.value.waterCupSizeMl
                    mutationMutex.withLock {
                        explicitToSkip.forEach { hid ->
                            repo.setHabitExplicitStateGuarded(
                                habitId = hid,
                                dateIso = todayIso,
                                state = HabitDayState.INTENTIONALLY_SKIPPED,
                                value = 0.0,
                                highestObservedDate = highest,
                                waterCupSizeMl = cupMl
                            )
                        }
                    }
                    enqueuePlatformRefresh(
                        PlatformRefreshRequest(
                            widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                            reminderHabitIds = explicitToSkip
                        )
                    )
                    _messages.tryEmit("Approved Fresh Start: ${explicitToSkip.size} habit(s) paused for today only — all history preserved")
                } else {
                    _messages.tryEmit("Fresh Start active — all schedules, streaks & history preserved")
                }
            }
        }
    }

    val rewardRecords: StateFlow<List<RewardRecordEntity>> = repo.observeRewardRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Premium status is owned by [EntitlementManager]; this screen-facing flow is only a view of
     * that single source of truth. No ViewModel resolves entitlement on its own.
     */
    val entitlementState: StateFlow<EntitlementState> = EntitlementManager.state

    val rewardsSnapshot: StateFlow<RewardsEngineSnapshot> = combine(
        rewardRecords,
        settings,
        _nowMillis
    ) { records, _, nowMs ->
        RewardsEngine.buildSnapshot(
            records = records,
            nowMillis = nowMs
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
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
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StreakIntelligenceSummary())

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

    private val _restoreEpoch = MutableStateFlow(0L)
    val restoreEpoch: StateFlow<Long> = _restoreEpoch.asStateFlow()

    private val _startupLocalDataPresent = MutableStateFlow<Boolean?>(null)
    val startupLocalDataPresent: StateFlow<Boolean?> = _startupLocalDataPresent.asStateFlow()

    val cloudController: CloudAccountController = CloudAccountController(
        appContext = app,
        db = db,
        prefs = prefs,
        scope = viewModelScope,
        onAfterDataMutated = {
            suppressCelebrationsAfterRestore()
            refreshPlatformFull(forceAlarms = true)
        }
    )
    val cloudUiState: StateFlow<CloudAccountUiState> = cloudController.uiState

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    private val _undoEvents = MutableSharedFlow<PendingUndoAction>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<PendingUndoAction> = _undoEvents.asSharedFlow()
    private val mutationMutex = Mutex()
    private val onboardingMutex = Mutex()
    private val activeActionKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val undoSeq = java.util.concurrent.atomic.AtomicLong(0L)

    private val refreshStateLock = Any()
    private var pendingRefreshRequest = PlatformRefreshRequest()
    private var refreshDrainJob: Job? = null

    init {
        startEntitlementResolution()
        startEditionEntitlementReconciliation()
        viewModelScope.launch {
            settings
                .map { it.cloudAccountV1.signedInAccountKey to it.appLockEnabled }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    _unlockedNotebookAtMs.value = emptyMap()
                }
        }
        viewModelScope.launch {
            while (isActive) {
                refreshCurrentDate()
                val zone = java.time.ZoneId.systemDefault()
                val nowZdt = java.time.ZonedDateTime.now(zone)
                val nextMidnight = nowZdt.toLocalDate().plusDays(1).atStartOfDay(zone)
                val msToMidnight = java.time.Duration.between(nowZdt, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(minOf(msToMidnight, 5 * 60_000L))
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            app.pendingRestoreRecovery.await()
            val hasData = withContext(Dispatchers.IO) {
                runCatching { BackupManager.hasPopulatedDatabase(db) }.getOrDefault(false)
            }
            _startupLocalDataPresent.value = hasData
            reconcileSkippedTaskKeysWithLiveTasks()
            FocusSessionCoordinator.recoverOnStart(app)
            combine(
                sharedAllHabitsFlow,
                sharedAllLogsFlow,
                sharedAllTasksFlow,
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
                    val pendingPersisted = currentSettings.pendingInitiationCelebrationRankId
                        .takeIf { it.isNotBlank() && it !in currentSettings.celebratedRankIds }
                        ?.let { id -> DisciplineRank.entries.firstOrNull { it.id == id } }
                        ?.takeIf { rank -> evaluation.reconciledRecords.containsKey(rank.id) }
                    val uncelebrated = (evaluation.state.newlyUnlockedRanks + listOfNotNull(pendingPersisted))
                        .distinctBy { it.id }
                        .filter { it.id !in currentSettings.celebratedRankIds && it.id !in alreadyQueued }
                        .sortedBy { it.tier }
                    if (uncelebrated.isNotEmpty()) {
                        _pendingRankCelebrationQueue.value = (_pendingRankCelebrationQueue.value + uncelebrated)
                            .distinctBy { it.id }
                            .sortedBy { it.tier }
                        val firstId = uncelebrated.first().id
                        if (currentSettings.pendingInitiationCelebrationRankId != firstId) {
                            prefs.update {
                                it.copy(gamificationV2 = it.gamificationV2.copy(pendingInitiationCelebrationRankId = firstId))
                            }
                        }
                    }
                }
                reconcileTemporaryEditionPassExpiry(currentSettings, clock.nowMillis())
                withContext(Dispatchers.IO) {
                    repo.syncRewardsWithRanking(
                        rankingState = evaluation.state,
                        consumedRewardClaims = currentSettings.consumedRewardClaims,
                        billingSnapshot = BillingEntitlementBridge.snapshot.value,
                        featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
                        entitlementAuthority = PlayBillingEntitlementAuthority,
                        localEditionPass = currentSettings.parsedLocalTemporaryEditionPass()
                    )
                }
            }
        }
    }

    fun markRankCelebrationPresented(rank: DisciplineRank) {
        viewModelScope.launch {
            prefs.markRanksCelebrated(setOf(rank.id))
            prefs.update { cur ->
                if (cur.pendingInitiationCelebrationRankId == rank.id) {
                    cur.copy(gamificationV2 = cur.gamificationV2.copy(pendingInitiationCelebrationRankId = ""))
                } else cur
            }
        }
    }

    fun dismissRankCelebration() {
        val current = _pendingRankCelebrationQueue.value
        val dismissed = current.firstOrNull()
        if (dismissed != null) {
            _pendingRankCelebrationQueue.value = current.drop(1)
            markRankCelebrationPresented(dismissed)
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

    fun claimReward(rewardId: String, claimAsAlternative: Boolean = false) {
        viewModelScope.launch {
            val snap = prefs.getSnapshot()
            val consumed = snap.consumedRewardClaims
            val nowMs = clock.nowMillis()
            val result = withContext(Dispatchers.IO) {
                repo.claimTemporaryPremiumReward(
                    rewardId = rewardId,
                    consumedRewardClaims = consumed,
                    billingSnapshot = BillingEntitlementBridge.snapshot.value,
                    featureConfig = EntitlementFeatureConfig.PRODUCTION_ENFORCED,
                    entitlementAuthority = PlayBillingEntitlementAuthority,
                    verificationProvider = ProductionRewardVerificationProvider,
                    localEditionPass = snap.parsedLocalTemporaryEditionPass(),
                    claimAsAlternative = claimAsAlternative,
                    onClaimConsumed = { claimedId -> prefs.recordConsumedRewardClaim(claimedId) }
                )
            }
            when (result) {
                is RewardClaimResult.PendingVerification ->
                    _messages.tryEmit("Reward claim submitted and awaiting server verification.")
                is RewardClaimResult.Activated -> {
                    val def = RewardRegistry.findById(rewardId)
                    val pass = if (def != null && def.grantedEdition != null) {
                        TemporaryEditionPassEngine.activatePass(
                            definition = def,
                            currentEdition = snap.appEdition,
                            nowMillis = nowMs
                        )
                    } else null
                    if (pass != null) {
                        prefs.update { cur ->
                            cur.copy(
                                appEdition = pass.grantedEdition,
                                gamificationV2 = cur.gamificationV2.copy(
                                    localTemporaryEditionPassJson = EntitlementResolver.encodeEditionPass(pass)
                                )
                            )
                        }
                        if (snap.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key) {
                            LauncherIconManager.applyIconVariant(app, snap.launcherIconKey, pass.grantedEdition)
                        }
                        _messages.tryEmit("${pass.grantedEdition.label} Edition unlocked for ${def?.durationHours ?: 24}h.")
                    } else {
                        _messages.tryEmit("Temporary Premium reward activated.")
                    }
                }
                is RewardClaimResult.ActivatedAlternative -> {
                    prefs.update { cur ->
                        cur.copy(
                            gamificationV2 = cur.gamificationV2.copy(
                                unlockedAlternativeCosmeticIds = cur.unlockedAlternativeCosmeticIds + result.cosmetic.cosmeticId
                            )
                        )
                    }
                    _messages.tryEmit("Unlocked ${result.cosmetic.title} in your Rewards Vault.")
                }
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

    /**
     * The only place the app resolves Premium entitlement: feeds [EntitlementManager] from
     * rewards, settings and the clock. Everything else reads the manager's state.
     */
    private fun startEntitlementResolution() {
        viewModelScope.launch {
            combine(
                rewardRecords,
                settings,
                currentDate,
                _nowMillis
            ) { records, currentSettings, _, nowMs ->
                Triple(records, currentSettings.parsedLocalTemporaryEditionPass(), nowMs)
            }.collect { (records, localPass, nowMs) ->
                // Billing snapshot + verified Play authority come from the manager defaults, so a
                // purchase reported by PlayBillingGateway survives every recompute (rewards included).
                EntitlementManager.recompute(
                    rewardRecords = records,
                    nowMillis = nowMs,
                    localEditionPass = localPass
                )
            }
        }
    }

    /**
     * Sprint 1 continuous premium enforcement for editions.
     *
     * Re-evaluated on every settings and entitlement emission, so all of the following converge to
     * an edition the account is actually entitled to:
     *  - manual selection from Appearance Studio / onboarding / quick switchers,
     *  - restored preferences from a backup (a restored Premium edition never unlocks Premium),
     *  - expiry or revocation of a Premium entitlement,
     *  - an active temporary reward pass (honoured through [EntitlementState]).
     *
     * Only the selected edition falls back to Classic. No record, preference, theme customisation
     * or user content is ever deleted by this reconciliation.
     */
    private fun startEditionEntitlementReconciliation() {
        viewModelScope.launch {
            combine(settings, entitlementState) { currentSettings, entitlement ->
                currentSettings.appEdition to entitlement
            }
                .distinctUntilChanged()
                .collect { (edition, entitlement) ->
                    if (entitlement.isEditionAccessible(edition)) return@collect
                    prefs.update { current ->
                        if (current.appEdition == edition) {
                            current.copy(appEdition = AppEdition.CLASSIC)
                        } else {
                            current
                        }
                    }
                    _messages.tryEmit(
                        "${edition.label} Edition requires Executing Premium — switched to Classic. " +
                            "Your data and preferences are unchanged."
                    )
                    enqueuePlatformRefresh(
                        PlatformRefreshRequest(
                            widgetDomains = setOf(WidgetRefreshDomain.FULL),
                            rescheduleReminders = false
                        )
                    )
                }
        }
    }

    private suspend fun reconcileTemporaryEditionPassExpiry(currentSettings: AppSettings, nowMs: Long) {
        val pass = currentSettings.parsedLocalTemporaryEditionPass() ?: return
        val outcome = TemporaryEditionPassEngine.reconcileExpiry(
            pass = pass,
            currentEdition = currentSettings.appEdition,
            lastManualEditionSelectMillis = currentSettings.lastManualEditionSelectMillis,
            nowMillis = nowMs
        )
        if (outcome.expiredRewardId != null) {
            val nextEdition = outcome.restoredEdition ?: currentSettings.appEdition
            prefs.update { cur ->
                cur.copy(
                    appEdition = nextEdition,
                    gamificationV2 = cur.gamificationV2.copy(localTemporaryEditionPassJson = "")
                )
            }
            if (outcome.restoredEdition != null) {
                if (currentSettings.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key) {
                    LauncherIconManager.applyIconVariant(app, currentSettings.launcherIconKey, outcome.restoredEdition)
                }
                _messages.tryEmit(
                    "${pass.grantedEdition.label} trial ended — restored ${outcome.restoredEdition.label} Edition."
                )
            }
        }
    }

    fun refreshCurrentDate() {
        val nowMs = clock.nowMillis()
        val observedZone = clock.zoneId()
        val observedToday = clock.today()
        val dateOrZoneChanged = observedToday != _currentDate.value || observedZone != lastObservedZoneId
        val localPassExpired = loadedSettings.value?.parsedLocalTemporaryEditionPass()?.isActive(nowMs) == false
        val hasExpiryBoundaryCrossed = localPassExpired || rewardRecords.value.any { record ->
            record.status == RewardLifecycleStatus.ACTIVE &&
                record.expiresAtMillis != null &&
                nowMs >= record.expiresAtMillis
        }
        if (dateOrZoneChanged || hasExpiryBoundaryCrossed) {
            _nowMillis.value = nowMs
        }
        val currentLoaded = loadedSettings.value
        if (currentLoaded != null && localPassExpired) {
            viewModelScope.launch {
                reconcileTemporaryEditionPassExpiry(currentLoaded, nowMs)
            }
        }
        if (dateOrZoneChanged) {
            lastObservedZoneId = observedZone
            _currentDate.value = observedToday
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.FULL),
                    rescheduleReminders = true,
                    forceFullReminderReschedule = true
                )
            )
        }
        val highest = parseIsoDateOrNull(currentLoaded?.streakHighestObservedDateIso.orEmpty())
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

    private fun blockReasonMessage(reason: HabitScheduleEngine.CompletionDateBlockReason): String? = when (reason) {
        HabitScheduleEngine.CompletionDateBlockReason.ALLOWED -> null
        HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE ->
            "Future dates are locked until they arrive."
        HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY ->
            "Only today's and yesterday's items can be updated."
        HabitScheduleEngine.CompletionDateBlockReason.CLOCK_ROLLBACK_DETECTED ->
            "Device date appears rolled back; restore automatic date & time to log completions."
        HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT ->
            "Invalid date for completion."
    }

    private fun emitBlockReason(reason: HabitScheduleEngine.CompletionDateBlockReason) {
        blockReasonMessage(reason)?.let { _messages.tryEmit(it) }
    }

    private fun enqueuePlatformRefresh(request: PlatformRefreshRequest) {
        if (request.isEmpty) return
        val shouldLaunch = synchronized(refreshStateLock) {
            pendingRefreshRequest = pendingRefreshRequest.merge(request)
            if (refreshDrainJob?.isActive == true) {
                false
            } else {
                true
            }
        }
        if (!shouldLaunch) return
        refreshDrainJob = viewModelScope.launch(Dispatchers.IO) {
            // Brief coalescing window for rapid taps so bursts become 1 targeted refresh
            if (!request.forceFullReminderReschedule && WidgetRefreshDomain.FULL !in request.widgetDomains) {
                delay(85L)
            }
            while (true) {
                val batch = synchronized(refreshStateLock) {
                    val next = pendingRefreshRequest
                    if (next.isEmpty) {
                        refreshDrainJob = null
                        null
                    } else {
                        pendingRefreshRequest = PlatformRefreshRequest()
                        next
                    }
                } ?: break

                if (batch.widgetDomains.isNotEmpty()) {
                    runCatching { WidgetRefresher.refreshForDomains(app, batch.widgetDomains) }
                    if (WidgetRefreshDomain.HABITS in batch.widgetDomains ||
                        WidgetRefreshDomain.APPEARANCE in batch.widgetDomains ||
                        WidgetRefreshDomain.FULL in batch.widgetDomains
                    ) {
                        InboxTileService.requestRefresh(app)
                    }
                }
                when {
                    batch.rescheduleReminders -> {
                        runCatching {
                            ReminderScheduler.rescheduleAll(app, force = batch.forceFullReminderReschedule)
                        }
                    }
                    batch.reminderHabitIds.isNotEmpty() -> {
                        runCatching {
                            ReminderScheduler.rescheduleHabitReminders(app, batch.reminderHabitIds)
                        }
                    }
                }
            }
        }
    }

    private fun refreshWidgets(domain: WidgetRefreshDomain) {
        enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(domain)))
    }

    private suspend fun reconcileSkippedTaskKeysWithLiveTasks() {
        runCatching {
            mutationMutex.withLock {
                val snapshot = prefs.getSnapshot()
                if (snapshot.skippedTaskKeys.isEmpty()) return@withLock
                val validTasksById = withContext(Dispatchers.IO) {
                    db.taskDao().getAllTasks().associate { it.id to (it.dateIso to it.isCompleted) }
                }
                val reconciled = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.sanitize(
                    keys = snapshot.skippedTaskKeys,
                    validTasksById = validTasksById
                )
                if (reconciled != snapshot.skippedTaskKeys) {
                    prefs.update { it.copy(skippedTaskKeys = reconciled) }
                }
            }
        }
    }

    private fun refreshHabitAndOptionalReminder(habit: HabitEntity) {
        val hasReminder = habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                reminderHabitIds = if (hasReminder && habit.id > 0L) setOf(habit.id) else emptySet()
            )
        )
    }

    private fun refreshPlatformFull(forceAlarms: Boolean = false) {
        enqueuePlatformRefresh(
            PlatformRefreshRequest(
                widgetDomains = setOf(WidgetRefreshDomain.FULL),
                rescheduleReminders = true,
                forceFullReminderReschedule = forceAlarms
            )
        )
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val previous = prefs.getSnapshot()
            val nowMs = clock.nowMillis()
            prefs.update { cur ->
                val transformed = transform(cur)
                if (transformed.appEdition != cur.appEdition &&
                    transformed.localTemporaryEditionPassJson == cur.localTemporaryEditionPassJson
                ) {
                    transformed.copy(gamificationV2 = transformed.gamificationV2.copy(lastManualEditionSelectMillis = nowMs))
                } else {
                    transformed
                }
            }
            val updated = prefs.getSnapshot()
            if (previous.appEdition != updated.appEdition &&
                updated.launcherIconKey == LauncherIconVariant.MATCH_EDITION.key
            ) {
                LauncherIconManager.applyIconVariant(app, updated.launcherIconKey, updated.appEdition)
            }
            if (previous.markdownAutoExportEnabled != updated.markdownAutoExportEnabled ||
                previous.markdownExportUri != updated.markdownExportUri ||
                previous.markdownAutoExportTimeMinutes != updated.markdownAutoExportTimeMinutes
            ) {
                MarkdownExportWorker.syncSchedule(app, updated)
            }
            val req = PlatformRefreshPolicy.classifySettingsChange(previous, updated)
            enqueuePlatformRefresh(req)
        }
    }

    private val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    fun clearOnboardingError() {
        _onboardingError.value = null
    }

    fun completeOnboarding(
        appearance: BaseAppearance,
        accent: AccentPalette,
        userName: String,
        selectedHabits: List<OnboardingHabitPreset>,
        enableNotifications: Boolean,
        onResult: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = completeOnboardingGuarded(
                appearance = appearance,
                accent = accent,
                userName = userName,
                selectedHabits = selectedHabits,
                enableNotifications = enableNotifications
            )
            onResult(result)
        }
    }

    suspend fun completeOnboardingGuarded(
        appearance: BaseAppearance,
        accent: AccentPalette,
        userName: String,
        selectedHabits: List<OnboardingHabitPreset>,
        enableNotifications: Boolean
    ): Result<Unit> {
        return onboardingMutex.withLock {
            _onboardingError.value = null
            val snapshot = prefs.getSnapshot()
            if (snapshot.onboardingCompleted) {
                return@withLock Result.success(Unit)
            }
            val safeEdition = if (OnboardingEngine.isEditionUnlocked(snapshot.appEdition, entitlementState.value)) {
                snapshot.appEdition
            } else {
                AppEdition.CLASSIC
            }
            val writeResult = runCatching {
                val todayIso = clock.today().toString()
                val existingHabits = repo.getAllHabits()
                val rawCandidates = selectedHabits.mapIndexed { idx, preset ->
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
                        scheduleType = preset.scheduleType,
                        scheduleDaysMask = preset.scheduleDaysMask,
                        frequencyTarget = preset.frequencyTarget.coerceIn(1, 7),
                        startDateIso = todayIso,
                        sortOrder = existingHabits.size + idx
                    )
                }
                val deduped = OnboardingEngine.deduplicateHabitsForInsert(rawCandidates, existingHabits)
                repo.saveHabitsAtomically(deduped)
                prefs.update {
                    it.copy(
                        onboardingCompleted = true,
                        onboardingLastStep = 0,
                        appEdition = safeEdition,
                        baseAppearance = appearance,
                        accentPalette = accent,
                        userName = userName.ifBlank { it.userName },
                        notificationsEnabled = enableNotifications || it.notificationsEnabled,
                        habitRemindersEnabled = if (enableNotifications) true else it.habitRemindersEnabled,
                        plannerRemindersEnabled = if (enableNotifications) true else it.plannerRemindersEnabled
                    )
                }
            }
            if (writeResult.isFailure) {
                _onboardingError.value = "Could not save your starter setup. Nothing was partially saved — please try again."
                _messages.tryEmit("Could not save onboarding setup. Please try again.")
                return@withLock Result.failure(writeResult.exceptionOrNull() ?: IllegalStateException("Onboarding save failed"))
            }
            refreshPlatformFull(forceAlarms = enableNotifications)
            Result.success(Unit)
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
                        refreshHabitAndOptionalReminder(habit)
                        val wasDone = outcome.previousLog?.state == HabitDayState.COMPLETED
                        val gamificationKey = "habit_${habit.id}_$dateIso"
                        if (wasDone) {
                            revokeGamificationEvent(gamificationKey)
                        } else {
                            onCompletionGamificationEvent(gamificationKey)
                        }
                        reconcilePersonalGrowthState()
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = if (wasDone) "Marked incomplete: ${habit.name}" else "Completed: ${habit.name}",
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome,
                                gamificationEventKey = if (!wasDone) gamificationKey else null
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not update progress. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun logHabitValue(habit: HabitEntity, dateIso: String, value: Double, note: String = "") {
        viewModelScope.launch {
            logHabitValueAwait(habit, dateIso, value, note, allowClearNote = false)
        }
    }

    suspend fun logHabitValueAwait(
        habit: HabitEntity,
        dateIso: String,
        value: Double,
        note: String = "",
        allowClearNote: Boolean = false
    ): String? {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return blockReasonMessage(eligibility.reason) ?: "Date is locked for logging"
        }
        val key = "habit_log_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return null
        return try {
            mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                val safeValue = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
                val existing = db.habitLogDao().getLog(habit.id, dateIso)
                val expectedState = HabitScheduleEngine.evaluateLogState(habit, safeValue)
                val trimmedNote = note.trim()
                val noteUnchanged = if (allowClearNote) {
                    trimmedNote == (existing?.note?.trim().orEmpty())
                } else {
                    trimmedNote.isEmpty() || trimmedNote == (existing?.note?.trim().orEmpty())
                }
                if (existing != null &&
                    existing.state == expectedState &&
                    kotlin.math.abs(existing.recordedValue - safeValue) < 0.0001 &&
                    noteUnchanged
                ) {
                    return@withLock null
                }
                val outcome = repo.logHabitValueGuarded(
                    habit = habit,
                    dateIso = dateIso,
                    value = safeValue,
                    note = note,
                    highestObservedDate = highest,
                    waterCupSizeMl = cupMl,
                    allowClearNote = allowClearNote
                )
                if (!outcome.applied) {
                    emitBlockReason(outcome.blockReason)
                    blockReasonMessage(outcome.blockReason) ?: "Could not save progress"
                } else {
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshHabitAndOptionalReminder(habit)
                    val unitLabel = LinkedTrackerEngine.effectiveHabitUnit(habit)
                    val qty = LinkedTrackerEngine.formatQuantity(safeValue, unitLabel)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "${habit.name}: $qty",
                            habitId = habit.id,
                            dateIso = dateIso,
                            habitOutcome = outcome
                        )
                    )
                    null
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            val msg = "Could not save progress. Please try again."
            _messages.tryEmit(msg)
            msg
        } finally {
            activeActionKeys.remove(key)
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
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val outcome = repo.incrementHabitValueGuarded(habit.id, dateIso, delta, highest, cupMl)
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshHabitAndOptionalReminder(habit)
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
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not update progress. Please try again.")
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
                var taskRestoredCleanly = true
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
                        taskRestoredCleanly = false
                        skippedBecauseModified = true
                    }
                }
                if (taskRestoredCleanly) {
                    action.skipKeyDeltaAdd?.let { addKey ->
                        val parsed = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.parseKey(addKey)
                        val liveTask = parsed?.let { db.taskDao().getTask(it.first) }
                        if (parsed != null && liveTask != null && liveTask.dateIso == parsed.second && !liveTask.isCompleted) {
                            prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys + addKey) }
                        } else {
                            skippedBecauseModified = true
                        }
                    }
                    action.skipKeyDeltaRemove?.let { removeKey ->
                        val parsed = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.parseKey(removeKey)
                        val liveTask = parsed?.let { db.taskDao().getTask(it.first) }
                        if (parsed != null && liveTask != null && liveTask.dateIso == parsed.second) {
                            prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - removeKey) }
                        } else {
                            skippedBecauseModified = true
                        }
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
                action.inboxConversionSnapshot?.let { snapshot ->
                    repo.undoInboxConversion(snapshot)
                }
                action.restoredInboxItems?.takeIf { it.isNotEmpty() }?.let { deleted ->
                    repo.restoreInboxItems(deleted)
                }
                action.timetableImportBatchId?.let { batchId ->
                    repo.deleteTimetableBatch(batchId)
                }
                action.gamificationEventKey?.let { gKey ->
                    revokeGamificationEvent(gKey)
                }
                if (skippedBecauseModified) {
                    _messages.tryEmit("Undo skipped: newer edit already saved")
                }
                val domains = buildSet {
                    if (action.habitOutcome != null || action.smartPasteSnapshots != null || action.inboxConversionSnapshot != null || action.restoredInboxItems != null) {
                        add(WidgetRefreshDomain.HABITS)
                    }
                    if (action.trackerOutcome != null) add(WidgetRefreshDomain.TRACKERS)
                    if (action.previousTask != null || action.skipKeyDeltaAdd != null || action.skipKeyDeltaRemove != null) add(WidgetRefreshDomain.TASKS)
                    if (action.previousBlock != null || action.timetableImportBatchId != null) add(WidgetRefreshDomain.PLANNER)
                }
                val reminderHabitIds = buildSet {
                    action.habitId?.takeIf { it > 0L }?.let { add(it) }
                }
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        widgetDomains = domains,
                        reminderHabitIds = reminderHabitIds
                    )
                )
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
        val key = "habit_state_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val outcome = repo.setHabitExplicitStateGuarded(habit.id, dateIso, state, value, highest, cupMl)
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshHabitAndOptionalReminder(habit)
                        val undoLabel = when (state) {
                            HabitDayState.COMPLETED -> "Completed: ${habit.name}"
                            HabitDayState.INTENTIONALLY_SKIPPED -> "Skipped: ${habit.name}"
                            HabitDayState.PENDING -> "Reset: ${habit.name}"
                            else -> "Updated: ${habit.name}"
                        }
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = undoLabel,
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not update task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun swipeCompleteHabit(habit: HabitEntity, dateIso: String) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        val key = "habit_swipe_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val existing = db.habitLogDao().getLog(habit.id, dateIso)
                    val target = HabitScheduleEngine.effectiveTargetValue(habit)
                    val isNumeric = habit.type == HabitType.NUMERICAL || habit.type == HabitType.DURATION
                    val alreadyDone = if (isNumeric) {
                        existing?.state == HabitDayState.COMPLETED ||
                            (existing != null &&
                                existing.state != HabitDayState.INTENTIONALLY_SKIPPED &&
                                existing.recordedValue >= target)
                    } else {
                        existing?.state == HabitDayState.COMPLETED
                    }
                    if (alreadyDone) return@withLock

                    val outcome = if (isNumeric) {
                        repo.logHabitValueGuarded(
                            habit = habit,
                            dateIso = dateIso,
                            value = maxOf(existing?.recordedValue ?: 0.0, target),
                            note = existing?.note.orEmpty(),
                            highestObservedDate = highest,
                            waterCupSizeMl = cupMl
                        )
                    } else {
                        repo.setHabitExplicitStateGuarded(
                            habitId = habit.id,
                            dateIso = dateIso,
                            state = HabitDayState.COMPLETED,
                            value = 1.0,
                            highestObservedDate = highest,
                            waterCupSizeMl = cupMl
                        )
                    }
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshHabitAndOptionalReminder(habit)
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = "Completed: ${habit.name}",
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not complete task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun swipeSkipHabit(habit: HabitEntity, dateIso: String) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        val key = "habit_swipe_${habit.id}_$dateIso"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val cupMl = settings.value.waterCupSizeMl
                    val existing = db.habitLogDao().getLog(habit.id, dateIso)
                    if (existing?.state == HabitDayState.INTENTIONALLY_SKIPPED) return@withLock

                    val outcome = repo.setHabitExplicitStateGuarded(
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = HabitDayState.INTENTIONALLY_SKIPPED,
                        value = 0.0,
                        highestObservedDate = highest,
                        waterCupSizeMl = cupMl
                    )
                    if (!outcome.applied) {
                        emitBlockReason(outcome.blockReason)
                    } else {
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshHabitAndOptionalReminder(habit)
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = "Skipped: ${habit.name}",
                                habitId = habit.id,
                                dateIso = dateIso,
                                habitOutcome = outcome
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not skip task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val result = saveHabitGuarded(habit)
            if (result.isFailure) {
                _messages.tryEmit(
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Could not save task. Please try again."
                )
            }
        }
    }

    suspend fun saveHabitGuarded(habit: HabitEntity): Result<Long> {
        return try {
            val savedId = mutationMutex.withLock {
                val resolvedIconKey = `in`.evorez.executing.ui.components.inferHabitIconKey(
                    name = habit.name,
                    category = habit.category,
                    currentKey = habit.iconKey
                )
                val prevSettings = prefs.getSnapshot()
                if (habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE ||
                    habit.emoji.isNotBlank() || habit.customColorHex != null
                ) {
                    prefs.update { cur ->
                        var next = cur
                        if ((habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE) &&
                            !(cur.notificationsEnabled && cur.habitRemindersEnabled && cur.plannerRemindersEnabled)
                        ) {
                            next = next.copy(
                                notificationsEnabled = true,
                                habitRemindersEnabled = true,
                                plannerRemindersEnabled = true
                            )
                        }
                        if (habit.emoji.isNotBlank()) {
                            val updatedEmojis = (listOf(habit.emoji) + next.recentHabitEmojis.filterNot { it == habit.emoji }).take(12)
                            next = next.copy(recentHabitEmojis = updatedEmojis)
                        }
                        if (habit.customColorHex != null) {
                            val updatedColors = (listOf(habit.customColorHex) + next.recentHabitColorHexes.filterNot { it == habit.customColorHex }).take(8)
                            next = next.copy(recentHabitColorHexes = updatedColors)
                        }
                        next
                    }
                }
                val id = withContext(Dispatchers.IO) {
                    repo.saveHabit(
                        habit = habit.copy(iconKey = resolvedIconKey),
                        syncTrackerOnNewLinkDateIso = clock.today().toString(),
                        waterCupSizeMl = settings.value.waterCupSizeMl
                    )
                }
                val updatedSettings = prefs.getSnapshot()
                val settingsReq = PlatformRefreshPolicy.classifySettingsChange(prevSettings, updatedSettings)
                enqueuePlatformRefresh(
                    settingsReq.merge(
                        PlatformRefreshRequest(
                            widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                            reminderHabitIds = if (id > 0L) setOf(id) else emptySet()
                        )
                    )
                )
                id
            }
            _messages.tryEmit("Task saved")
            Result.success(savedId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun duplicateHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val duplicatedId = repo.duplicateHabit(habit)
            val hasReminder = habit.reminderEnabled || habit.reminderMode != ReminderMode.NONE
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                    reminderHabitIds = if (hasReminder && duplicatedId > 0L) setOf(duplicatedId) else emptySet()
                )
            )
            _messages.tryEmit("Task duplicated")
        }
    }

    fun setHabitArchived(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repo.setHabitArchived(habitId, archived)
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                    reminderHabitIds = setOf(habitId)
                )
            )
            _messages.tryEmit(if (archived) "Task archived (history preserved)" else "Task restored")
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            repo.deleteHabit(habitId)
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                    reminderHabitIds = setOf(habitId)
                )
            )
            _messages.tryEmit("Task deleted")
        }
    }

    fun reorderHabits(orderedIds: List<Long>) {
        viewModelScope.launch {
            repo.reorderHabits(orderedIds)
            refreshWidgets(WidgetRefreshDomain.HABITS)
        }
    }

    fun toggleHabitTopThree(habit: HabitEntity) {
        viewModelScope.launch {
            repo.toggleHabitTopThree(habit)
            refreshWidgets(WidgetRefreshDomain.HABITS)
        }
    }

    fun rolloverOnceTasks(taskIds: List<Long>, targetDateIso: String) {
        viewModelScope.launch {
            repo.rolloverOnceTasks(taskIds, targetDateIso)
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                    reminderHabitIds = taskIds.toSet()
                )
            )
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
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        rescheduleReminders = true,
                        forceFullReminderReschedule = true
                    )
                )
            }
        }
    }

    // --- Routines & Guided Routine Mode ---
    fun saveRoutine(routine: RoutineEntity, habitIds: List<Long>) {
        viewModelScope.launch {
            repo.saveRoutine(routine, habitIds)
            _messages.tryEmit("Routine saved")
        }
    }

    fun saveRoutineWithSteps(routine: RoutineEntity, steps: List<RoutineHabitCrossRef>) {
        viewModelScope.launch {
            repo.saveRoutineWithSteps(routine, steps)
            _messages.tryEmit("Routine saved")
        }
    }

    fun startGuidedRoutine(routineWithHabits: RoutineWithHabits) {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val cur = prefs.getSnapshot()
                if (GuidedRoutineEngine.shouldYieldToActiveFocus(cur.activeFocusRunning)) {
                    FocusSessionCoordinator.pause(app)
                }
                val latestRoutine = db.routineDao().getRoutine(routineWithHabits.routine.id) ?: return@withLock
                val latestCrossRefs = db.routineDao().getAllCrossRefs()
                val todayIso = clock.today().toString()
                val todayCompletedIds = db.habitLogDao().getLogsForDate(todayIso)
                    .filter { it.state == HabitDayState.COMPLETED }
                    .map { it.habitId }
                    .toSet()
                val started = GuidedRoutineEngine.start(
                    sessionId = "gr_${System.currentTimeMillis()}",
                    routineWithHabits = routineWithHabits.copy(routine = latestRoutine),
                    crossRefs = latestCrossRefs,
                    dateIso = todayIso,
                    alreadyCompletedHabitIdsToday = todayCompletedIds,
                    elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                    wallClockMs = System.currentTimeMillis()
                )
                prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(started)) }
                GuidedRoutineForegroundService.sync(app, started, prefs.getSnapshot())
            }
        }
    }

    fun pauseGuidedRoutine() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                prefs.update { cur ->
                    val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                    val updated = GuidedRoutineEngine.pause(state, nowRt, nowWall)
                    cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
                }
                val updatedSnap = prefs.getSnapshot()
                GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
            }
        }
    }

    fun resumeGuidedRoutine() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val curSnap = prefs.getSnapshot()
                if (GuidedRoutineEngine.shouldYieldToActiveFocus(curSnap.activeFocusRunning)) {
                    FocusSessionCoordinator.pause(app)
                }
                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                prefs.update { cur ->
                    val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                    val updated = GuidedRoutineEngine.resume(state, nowRt, nowWall)
                    cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
                }
                val updatedSnap = prefs.getSnapshot()
                GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
            }
        }
    }

    fun addGuidedRoutineExtraTime(seconds: Int = 60) {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                prefs.update { cur ->
                    val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                    val updated = GuidedRoutineEngine.addExtraSeconds(state, seconds)
                    cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
                }
            }
        }
    }

    fun completeGuidedRoutineStep() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                val curSettings = prefs.getSnapshot()
                val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
                val currentStep = state.currentStep ?: return@withLock
                val (nextState, newlyCredited) = GuidedRoutineEngine.completeCurrentStep(state, nowRt, nowWall)

                if (newlyCredited) {
                    val habit = allHabits.value.firstOrNull { it.id == currentStep.habitId }
                        ?: db.habitDao().getHabit(currentStep.habitId)
                    if (habit != null) {
                        val safeDate = state.dateIso.ifBlank { clock.today().toString() }
                        val existingLog = db.habitLogDao().getLog(habit.id, safeDate)
                        if (existingLog?.state != HabitDayState.COMPLETED) {
                            repo.toggleHabitCompletionGuarded(
                                habit = habit,
                                dateIso = safeDate,
                                highestObservedDate = currentHighestObservedDate(),
                                waterCupSizeMl = curSettings.waterCupSizeMl
                            )
                            enqueuePlatformRefresh(
                                PlatformRefreshRequest(
                                    widgetDomains = setOf(WidgetRefreshDomain.HABITS),
                                    reminderHabitIds = setOf(habit.id)
                                )
                            )
                        }
                    }
                }
                prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(nextState)) }
                GuidedRoutineForegroundService.sync(app, nextState, prefs.getSnapshot())
            }
        }
    }

    fun skipGuidedRoutineStep() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                val curSettings = prefs.getSnapshot()
                val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
                val outcome = GuidedRoutineEngine.skipCurrentStep(state, nowRt, nowWall)
                if (outcome.partialDurationCreditHabitId != null && outcome.partialDurationDeltaSeconds > 0) {
                    val habit = allHabits.value.firstOrNull { it.id == outcome.partialDurationCreditHabitId }
                        ?: db.habitDao().getHabit(outcome.partialDurationCreditHabitId)
                    if (habit != null && habit.type == HabitType.DURATION) {
                        repo.incrementHabitValueGuarded(
                            habitId = habit.id,
                            dateIso = state.dateIso.ifBlank { clock.today().toString() },
                            delta = outcome.partialDurationDeltaSeconds / 60.0,
                            highestObservedDate = currentHighestObservedDate(),
                            waterCupSizeMl = curSettings.waterCupSizeMl
                        )
                    }
                }
                prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(outcome.state)) }
                GuidedRoutineForegroundService.sync(app, outcome.state, prefs.getSnapshot())
            }
        }
    }

    fun previousGuidedRoutineStep() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val nowRt = SystemClock.elapsedRealtime()
                val nowWall = System.currentTimeMillis()
                prefs.update { cur ->
                    val state = GuidedRoutineEngine.decodeState(cur.guidedRoutineStateJson) ?: return@update cur
                    val updated = GuidedRoutineEngine.previousStep(state, nowRt, nowWall)
                    cur.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(updated))
                }
                val updatedSnap = prefs.getSnapshot()
                GuidedRoutineForegroundService.sync(app, GuidedRoutineEngine.decodeState(updatedSnap.guidedRoutineStateJson), updatedSnap)
            }
        }
    }

    fun tickGuidedRoutine() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val curSettings = prefs.getSnapshot()
                val state = GuidedRoutineEngine.decodeState(curSettings.guidedRoutineStateJson) ?: return@withLock
                if (state.phase != GuidedRoutinePhase.RUNNING_STEP && state.phase != GuidedRoutinePhase.TRANSITION_COUNTDOWN) return@withLock
                val outcome = GuidedRoutineEngine.tick(state, SystemClock.elapsedRealtime(), System.currentTimeMillis())
                if (outcome.state != state) {
                    if (outcome.partialDurationCreditHabitId != null && outcome.partialDurationDeltaSeconds > 0) {
                        val habit = allHabits.value.firstOrNull { it.id == outcome.partialDurationCreditHabitId }
                            ?: db.habitDao().getHabit(outcome.partialDurationCreditHabitId)
                        if (habit != null && habit.type == HabitType.DURATION) {
                            repo.incrementHabitValueGuarded(
                                habitId = habit.id,
                                dateIso = state.dateIso.ifBlank { clock.today().toString() },
                                delta = outcome.partialDurationDeltaSeconds / 60.0,
                                highestObservedDate = currentHighestObservedDate(),
                                waterCupSizeMl = curSettings.waterCupSizeMl
                            )
                        }
                    }
                    prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(outcome.state)) }
                    GuidedRoutineForegroundService.sync(app, outcome.state, prefs.getSnapshot())
                }
            }
        }
    }

    fun stopGuidedRoutine() {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                prefs.update { it.copy(guidedRoutineStateJson = "") }
                GuidedRoutineForegroundService.stop(app)
            }
        }
    }

    fun dismissAtRiskHabit(dismissKey: String) {
        if (dismissKey.isBlank()) return
        viewModelScope.launch {
            prefs.update { cur ->
                val updated = (cur.dismissedRiskHabitKeys + dismissKey).toList().takeLast(200).toSet()
                cur.copy(dismissedRiskHabitKeys = updated)
            }
        }
    }

    fun toggleFavoriteQuote(quoteId: String) {
        val numericId = quoteId.toIntOrNull() ?: return
        viewModelScope.launch {
            prefs.update { cur ->
                cur.copy(favoriteQuoteIds = `in`.evorez.executing.domain.engine.DailyQuoteCatalog.toggleFavoriteIds(cur.favoriteQuoteIds, numericId))
            }
        }
    }

    fun refreshDailyQuote() {
        viewModelScope.launch {
            val todayIso = clock.today().toString()
            prefs.update { cur ->
                val baseOffset = if (cur.dailyQuoteRefreshDateIso == todayIso) cur.dailyQuoteRefreshOffset else 0
                cur.copy(
                    dailyQuoteRefreshDateIso = todayIso,
                    dailyQuoteRefreshOffset = baseOffset + 1
                )
            }
        }
    }

    fun hideDailyQuotes() {
        viewModelScope.launch {
            prefs.update { it.copy(showDailyQuotes = false) }
            _messages.tryEmit("Daily quotes hidden (re-enable in Settings)")
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            GuidedRoutineEngine.sessionMutex.withLock {
                val snap = prefs.getSnapshot()
                val active = GuidedRoutineEngine.decodeState(snap.guidedRoutineStateJson)
                if (active != null && active.routineId == routineId) {
                    prefs.update { it.copy(guidedRoutineStateJson = "") }
                    GuidedRoutineForegroundService.stop(app)
                }
            }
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
            val result = saveTaskGuarded(task)
            if (result.isFailure) {
                _messages.tryEmit(
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Could not save task. Please try again."
                )
            }
        }
    }

    suspend fun saveTaskGuarded(task: TaskEntity): Result<Long> {
        val highest = currentHighestObservedDate()
        return try {
            val id = mutationMutex.withLock {
                val previous = if (task.id != 0L) db.taskDao().getTask(task.id) else null
                val savedId = withContext(Dispatchers.IO) {
                    repo.saveTask(task, highestObservedDate = highest)
                }
                if (previous != null && (previous.dateIso != task.dateIso || task.isCompleted)) {
                    prefs.update {
                        it.copy(
                            skippedTaskKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore
                                .removeTaskKeys(it.skippedTaskKeys, task.id)
                        )
                    }
                }
                refreshWidgets(WidgetRefreshDomain.TASKS)
                savedId
            }
            Result.success(id)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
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
                    val fresh = db.taskDao().getTask(task.id) ?: task
                    val outcome = repo.toggleTaskGuarded(fresh, highest)
                    if (!outcome.allowed) {
                        emitBlockReason(outcome.reason)
                    } else {
                        val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                        val hadSkipKey = !fresh.isCompleted && skipKey in settings.value.skippedTaskKeys
                        if (hadSkipKey) {
                            prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                        }
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshWidgets(WidgetRefreshDomain.TASKS)
                        val gKey = "task_${fresh.id}_${fresh.dateIso}"
                        if (fresh.isCompleted) {
                            revokeGamificationEvent(gKey)
                        } else {
                            onCompletionGamificationEvent(gKey)
                        }
                        reconcilePersonalGrowthState()
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = if (!fresh.isCompleted) "Completed: ${fresh.title}" else "Marked incomplete: ${fresh.title}",
                                dateIso = fresh.dateIso,
                                previousTask = fresh,
                                skipKeyDeltaAdd = if (hadSkipKey) skipKey else null,
                                gamificationEventKey = if (!fresh.isCompleted) gKey else null
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not update task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun swipeCompleteTask(task: TaskEntity) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        val key = "task_swipe_${task.id}_${task.dateIso}"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val fresh = db.taskDao().getTask(task.id) ?: task
                    if (fresh.isCompleted) return@withLock

                    val outcome = repo.toggleTaskGuarded(fresh, highest)
                    if (!outcome.allowed) {
                        emitBlockReason(outcome.reason)
                    } else {
                        val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                        val hadSkipKey = skipKey in settings.value.skippedTaskKeys
                        if (hadSkipKey) {
                            prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                        }
                        prefs.recordObservedDateIfHigher(clock.today().toString())
                        refreshWidgets(WidgetRefreshDomain.TASKS)
                        val gKey = "task_${fresh.id}_${fresh.dateIso}"
                        onCompletionGamificationEvent(gKey)
                        reconcilePersonalGrowthState()
                        _undoEvents.tryEmit(
                            PendingUndoAction(
                                id = undoSeq.incrementAndGet(),
                                label = "Completed: ${fresh.title}",
                                dateIso = fresh.dateIso,
                                previousTask = fresh,
                                skipKeyDeltaAdd = if (hadSkipKey) skipKey else null,
                                gamificationEventKey = gKey
                            )
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not complete task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun swipeSkipTask(task: TaskEntity) {
        val highest = currentHighestObservedDate()
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(task.dateIso, clock.today(), highest)
        if (!eligibility.allowed) {
            emitBlockReason(eligibility.reason)
            return
        }
        val key = "task_swipe_${task.id}_${task.dateIso}"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val fresh = db.taskDao().getTask(task.id) ?: task
                    val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                    val curSkipped = settings.value.skippedTaskKeys
                    if (!fresh.isCompleted && skipKey in curSkipped) return@withLock

                    var previousTaskForUndo: TaskEntity? = null
                    if (fresh.isCompleted) {
                        val outcome = repo.toggleTaskGuarded(fresh, highest)
                        if (!outcome.allowed) {
                            emitBlockReason(outcome.reason)
                            return@withLock
                        }
                        previousTaskForUndo = fresh
                    }

                    prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys + skipKey) }
                    prefs.recordObservedDateIfHigher(clock.today().toString())
                    refreshWidgets(WidgetRefreshDomain.TASKS)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Skipped: ${fresh.title}",
                            dateIso = fresh.dateIso,
                            previousTask = previousTaskForUndo,
                            skipKeyDeltaRemove = skipKey
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not skip task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun unskipTask(task: TaskEntity) {
        val key = "task_unskip_${task.id}_${task.dateIso}"
        if (!activeActionKeys.add(key)) return
        viewModelScope.launch {
            try {
                mutationMutex.withLock {
                    val fresh = db.taskDao().getTask(task.id) ?: task
                    val skipKey = taskSkipKey(fresh.id, fresh.dateIso)
                    if (skipKey !in settings.value.skippedTaskKeys) return@withLock
                    prefs.update { it.copy(skippedTaskKeys = it.skippedTaskKeys - skipKey) }
                    refreshWidgets(WidgetRefreshDomain.TASKS)
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Restored: ${fresh.title}",
                            dateIso = fresh.dateIso,
                            skipKeyDeltaAdd = skipKey
                        )
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _messages.tryEmit("Could not restore task. Please try again.")
            } finally {
                activeActionKeys.remove(key)
            }
        }
    }

    fun unskipHabit(habit: HabitEntity, dateIso: String) {
        setHabitState(habit, dateIso, HabitDayState.PENDING, 0.0)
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
                        refreshWidgets(WidgetRefreshDomain.PLANNER)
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
            mutationMutex.withLock {
                repo.rolloverDayClosingSelection(onceHabitIds, taskIds, targetDateIso)
                if (taskIds.isNotEmpty()) {
                    prefs.update { current ->
                        var nextKeys = current.skippedTaskKeys
                        taskIds.distinct().forEach { tid ->
                            nextKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.removeTaskKeys(nextKeys, tid)
                        }
                        current.copy(skippedTaskKeys = nextKeys)
                    }
                }
            }
            enqueuePlatformRefresh(
                PlatformRefreshRequest(
                    widgetDomains = buildSet {
                        if (onceHabitIds.isNotEmpty()) add(WidgetRefreshDomain.HABITS)
                        if (taskIds.isNotEmpty()) add(WidgetRefreshDomain.TASKS)
                    },
                    reminderHabitIds = onceHabitIds.toSet()
                )
            )
            val total = onceHabitIds.distinct().size + taskIds.distinct().size
            if (total > 0) {
                _messages.tryEmit("Moved $total item${if (total == 1) "" else "s"} to tomorrow")
            }
        }
    }

    fun saveTomorrowTopThree(tomorrowIso: String, titles: List<String>, replaceExisting: Boolean = false) {
        viewModelScope.launch {
            repo.saveTomorrowTopThree(tomorrowIso, titles, replaceExisting)
            refreshWidgets(WidgetRefreshDomain.TASKS)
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
            mutationMutex.withLock {
                repo.deleteTask(taskId)
                prefs.update {
                    it.copy(
                        skippedTaskKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore
                            .removeTaskKeys(it.skippedTaskKeys, taskId)
                    )
                }
            }
            refreshWidgets(WidgetRefreshDomain.TASKS)
        }
    }

    fun rolloverTasks(taskIds: List<Long>, targetDateIso: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.rolloverTasks(taskIds, targetDateIso)
                if (taskIds.isNotEmpty()) {
                    prefs.update { current ->
                        var nextKeys = current.skippedTaskKeys
                        taskIds.distinct().forEach { tid ->
                            nextKeys = `in`.evorez.executing.data.preferences.SkippedTaskKeyStore.removeTaskKeys(nextKeys, tid)
                        }
                        current.copy(skippedTaskKeys = nextKeys)
                    }
                }
            }
            refreshWidgets(WidgetRefreshDomain.TASKS)
            _messages.tryEmit("Moved ${taskIds.size} tasks to $targetDateIso")
        }
    }

    fun savePlannerBlock(block: PlannerBlockEntity) {
        viewModelScope.launch {
            val result = savePlannerBlockGuarded(block)
            if (result.isFailure) {
                _messages.tryEmit(
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Could not save time block. Please try again."
                )
            }
        }
    }

    suspend fun savePlannerBlockGuarded(block: PlannerBlockEntity): Result<Long> {
        val highest = currentHighestObservedDate()
        return try {
            val id = mutationMutex.withLock {
                withContext(Dispatchers.IO) {
                    repo.savePlannerBlock(block, highestObservedDate = highest)
                }.also {
                    refreshWidgets(WidgetRefreshDomain.PLANNER)
                }
            }
            Result.success(id)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun deletePlannerBlock(id: Long) {
        viewModelScope.launch {
            repo.deletePlannerBlock(id)
            refreshWidgets(WidgetRefreshDomain.PLANNER)
        }
    }

    // --- Journal & Debrief ---
    suspend fun saveJournalEntryImmediate(entry: JournalEntryEntity): Long {
        return repo.saveJournalEntry(entry)
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            val attachments = repo.getVoiceAttachmentsForJournal(id)
            attachments.forEach { att ->
                VoiceJournalStorage.deleteAttachmentFile(app, att.relativePath)
            }
            diaryAttachments.value.filter { it.journalEntryId == id }.forEach { att ->
                `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, att.relativePath)
            }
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
            logTrackerValueAwait(trackerId, dateIso, value, note)
        }
    }

    suspend fun logTrackerValueAwait(
        trackerId: Long,
        dateIso: String,
        value: Double,
        note: String = ""
    ): String? {
        val key = "tracker_log_${trackerId}_$dateIso"
        if (!activeActionKeys.add(key)) return null
        return try {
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
                    blockReasonMessage(outcome.blockReason) ?: "Could not save tracker log"
                } else {
                    refreshWidgets(WidgetRefreshDomain.TRACKERS)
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
                    null
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            val msg = "Could not save tracker log. Please try again."
            _messages.tryEmit(msg)
            msg
        } finally {
            activeActionKeys.remove(key)
        }
    }

    fun deleteTrackerLog(trackerId: Long, dateIso: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val highest = currentHighestObservedDate()
                val outcome = repo.deleteTrackerLogWithLinkedHabits(trackerId, dateIso, highest)
                if (outcome.applied) {
                    refreshWidgets(WidgetRefreshDomain.TRACKERS)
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
            val result = linkHabitToTrackerGuarded(habitId, trackerId, strategy, referenceDateIso)
            if (result.isFailure) {
                _messages.tryEmit(
                    result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Could not link habit to tracker."
                )
            }
        }
    }

    suspend fun linkHabitToTrackerGuarded(
        habitId: Long,
        trackerId: Long,
        strategy: LinkResolutionStrategy,
        referenceDateIso: String = clock.today().toString()
    ): Result<Unit> {
        return try {
            val linked = mutationMutex.withLock {
                val cupMl = settings.value.waterCupSizeMl
                withContext(Dispatchers.IO) {
                    repo.linkHabitToTracker(habitId, trackerId, strategy, referenceDateIso, cupMl)
                }
            }
            if (linked) {
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        widgetDomains = setOf(WidgetRefreshDomain.TRACKERS, WidgetRefreshDomain.HABITS),
                        reminderHabitIds = setOf(habitId)
                    )
                )
                _messages.tryEmit("Habit linked to tracker")
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Could not link habit to tracker."))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun unlinkHabitFromTracker(habitId: Long) {
        viewModelScope.launch {
            if (repo.unlinkHabitFromTracker(habitId)) {
                enqueuePlatformRefresh(
                    PlatformRefreshRequest(
                        widgetDomains = setOf(WidgetRefreshDomain.TRACKERS, WidgetRefreshDomain.HABITS)
                    )
                )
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
                    refreshWidgets(WidgetRefreshDomain.TRACKERS)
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
                    refreshWidgets(WidgetRefreshDomain.TRACKERS)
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
                        activeFocusLinkedBlockId = -1L,
                        activeFocusLabel = habit.name
                    )
                }
            }
        }
        return true
    }

    // --- Focus Mode (Authoritative Shared Engine) ---
    fun ensureFocusRecoveryOnStart() {
        viewModelScope.launch {
            FocusSessionCoordinator.recoverOnStart(app)
            GuidedRoutineEngine.sessionMutex.withLock {
                val snap = prefs.getSnapshot()
                if (snap.guidedRoutineStateJson.isNotBlank()) {
                    val decoded = GuidedRoutineEngine.decodeState(snap.guidedRoutineStateJson)
                    val todayIso = clock.today().toString()
                    val isValidRoutine = decoded != null &&
                        decoded.dateIso == todayIso &&
                        db.routineDao().getRoutine(decoded.routineId) != null
                    if (decoded != null && isValidRoutine) {
                        val recovered = GuidedRoutineEngine.recoverOnProcessOrReboot(
                            state = decoded,
                            elapsedRealtimeMs = SystemClock.elapsedRealtime(),
                            wallClockMs = System.currentTimeMillis()
                        )
                        prefs.update { it.copy(guidedRoutineStateJson = GuidedRoutineEngine.encodeState(recovered)) }
                        GuidedRoutineForegroundService.sync(app, recovered, prefs.getSnapshot())
                    } else {
                        prefs.update { it.copy(guidedRoutineStateJson = "") }
                        GuidedRoutineForegroundService.stop(app)
                    }
                }
            }
            val snap = prefs.getSnapshot()
            val limits = FocusStoreCodec.decodeAppLimits(snap.focusAppLimitsJson)
            val hasLimits = snap.focusProtectionEnabled && limits.any { it.enabled && !it.paused }
            val hasUsage = FocusCapabilities.hasUsageStatsPermission(app)
            FocusUsageSyncWorker.syncSchedule(app, hasLimits && hasUsage)
        }
    }

    fun syncFocusUsageSnapshot() {
        viewModelScope.launch {
            if (FocusCapabilities.hasUsageStatsPermission(app)) {
                FocusCapabilities.syncTodayUsageToPreferences(app, prefs)
            }
        }
    }

    fun clearFocusDistractionStats() {
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    focusDailyUsageHistoryJson = "",
                    focusInterruptionsJson = ""
                )
            }
            _messages.tryEmit("Local distraction statistics cleared")
        }
    }

    fun selectFocusProfile(profile: FocusProfile) {
        viewModelScope.launch {
            val cur = prefs.getSnapshot()
            if (cur.activeFocusRunning || cur.activeFocusAccumulatedMs > 0L) {
                prefs.update {
                    it.copy(
                        activeFocusProfileId = profile.id,
                        activeFocusBlockerMode = profile.blockerMode.name,
                        activeFocusAmbientSound = profile.ambientSound.name,
                        activeFocusAmbientVolume = profile.ambientVolume
                    )
                }
            } else {
                val plannedSec = if (profile.mode == FocusModeType.STOPWATCH) 0 else profile.durationMinutes * 60
                prefs.update {
                    it.copy(
                        activeFocusProfileId = profile.id,
                        activeFocusMode = profile.mode.name,
                        activeFocusPhase = FocusSessionPhase.WORK.name,
                        activeFocusPlannedSeconds = plannedSec,
                        activeFocusCycleIndex = 1,
                        activeFocusCyclesTotal = profile.cyclesBeforeLongBreak,
                        activeFocusAutoStartBreak = profile.autoStartBreaks,
                        activeFocusAutoStartNext = profile.autoStartNextSession,
                        activeFocusBlockerMode = profile.blockerMode.name,
                        activeFocusAmbientSound = profile.ambientSound.name,
                        activeFocusAmbientVolume = profile.ambientVolume,
                        defaultPomodoroWorkMin = profile.durationMinutes.coerceIn(5, 180),
                        defaultShortBreakMin = profile.shortBreakMinutes.coerceIn(1, 60),
                        defaultLongBreakMin = profile.longBreakMinutes.coerceIn(5, 90)
                    )
                }
            }
            FocusTileService.requestRefresh(app)
        }
    }

    fun setDefaultFocusProfile(profileId: String) {
        viewModelScope.launch {
            val clean = profileId.trim().ifBlank { "deep_work" }
            prefs.update { it.copy(focusDefaultProfileId = clean) }
            FocusTileService.requestRefresh(app)
            _messages.tryEmit("Default Focus profile updated")
        }
    }

    fun saveFocusProfile(profile: FocusProfile) {
        viewModelScope.launch {
            prefs.update { cur ->
                val existing = FocusStoreCodec.decodeProfiles(cur.focusProfilesJson)
                val updated = existing.filterNot { it.id == profile.id } + profile
                cur.copy(focusProfilesJson = FocusStoreCodec.encodeProfiles(updated))
            }
            FocusTileService.requestRefresh(app)
        }
    }

    fun deleteFocusProfile(profileId: String) {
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

    fun saveFocusSchedule(rule: FocusScheduleRule) {
        viewModelScope.launch {
            prefs.update { cur ->
                val existing = FocusStoreCodec.decodeSchedules(cur.focusSchedulesJson)
                val updated = existing.filterNot { it.id == rule.id } + rule
                cur.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
            }
            ReminderScheduler.rescheduleFocusSchedules(app)
        }
    }

    fun deleteFocusSchedule(ruleId: String) {
        viewModelScope.launch {
            prefs.update { cur ->
                val existing = FocusStoreCodec.decodeSchedules(cur.focusSchedulesJson)
                val updated = existing.filterNot { it.id == ruleId }
                cur.copy(focusSchedulesJson = FocusStoreCodec.encodeSchedules(updated))
            }
            ReminderScheduler.rescheduleFocusSchedules(app)
        }
    }

    fun skipFocusScheduleToday(ruleId: String) {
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

    fun setFocusAmbientSound(sound: FocusAmbientSound, volume: Float) {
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

    fun prepareFocusForTask(task: TaskEntity): Boolean {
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

    fun prepareFocusForGoal(goal: GoalEntity): Boolean {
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

    fun prepareFocusForPlannerBlock(block: PlannerBlockEntity): Boolean {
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

    fun prepareFocusForRoutine(routine: RoutineWithHabits): Boolean {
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

    fun extendActiveFocusMinutes(minutes: Int = 5) {
        viewModelScope.launch {
            FocusSessionCoordinator.extendMinutes(app, minutes)
            _messages.tryEmit("Added +${minutes}m to Focus")
        }
    }

    fun skipActiveFocusBreak() {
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

    fun pauseFocus() {
        viewModelScope.launch {
            FocusSessionCoordinator.pause(app)
        }
    }

    fun finishFocusSession(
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

    fun cancelFocusSession() {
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

    // --- Templates ---
    fun importTemplate(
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

    fun applyTemplateDay(template: StarterTemplate, targetDateIso: String) {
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
    suspend fun buildBackupJson(includeVoiceAudio: Boolean = false): String = withContext(Dispatchers.IO) {
        app.pendingRestoreRecovery.await()
        BackupManager.createBackupJson(
            db = db,
            prefs = prefs,
            includeVoiceAudio = includeVoiceAudio,
            context = app
        )
    }

    suspend fun buildEncryptedBackup(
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

    suspend fun restoreBackup(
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

    suspend fun restoreEncryptedBackup(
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

    private suspend fun suppressCelebrationsAfterRestore() {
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

    fun clearAllData() {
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

    // --- Brain Dump Inbox & Evening Review ---

    fun addToInbox(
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

    fun updateInboxItem(item: InboxItemEntity) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.saveInboxItem(item)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }

    fun toggleInboxPin(itemId: Long) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.toggleInboxPin(itemId)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
            }
        }
    }

    fun deleteInboxItem(item: InboxItemEntity) {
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

    fun deleteInboxItems(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            mutationMutex.withLock {
                val deleted = repo.deleteInboxItems(itemIds)
                if (deleted.isNotEmpty()) {
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Deleted ${deleted.size} Inbox item${if (deleted.size == 1) "" else "s"}",
                            dateIso = clock.today().toString(),
                            restoredInboxItems = deleted
                        )
                    )
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            }
        }
    }

    fun bulkSetInboxKind(itemIds: List<Long>, kind: InboxItemKind) {
        if (itemIds.isEmpty()) return
        viewModelScope.launch {
            mutationMutex.withLock {
                val previous = repo.bulkSetInboxKind(itemIds, kind)
                if (previous.isNotEmpty()) {
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Moved ${previous.size} to ${kind.name.lowercase().replace('_', ' ')}",
                            dateIso = clock.today().toString(),
                            inboxConversionSnapshot = InboxConversionUndoSnapshot(updatedPreviousInboxItems = previous)
                        )
                    )
                }
            }
        }
    }

    fun convertInboxItemsToTasks(
        items: List<InboxItemEntity>,
        targetDateIso: String,
        category: String = "Planning",
        isTopThree: Boolean = false
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            mutationMutex.withLock {
                val snapshot = repo.convertInboxItemsToTasks(
                    items = items,
                    targetDateIso = targetDateIso,
                    category = category,
                    isTopThree = isTopThree,
                    removeInboxSource = true
                )
                if (snapshot.createdHabitIds.isNotEmpty()) {
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Scheduled ${snapshot.createdHabitIds.size} task${if (snapshot.createdHabitIds.size == 1) "" else "s"}",
                            dateIso = targetDateIso,
                            inboxConversionSnapshot = snapshot
                        )
                    )
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            }
        }
    }

    fun convertInboxItemToHabit(
        item: InboxItemEntity,
        scheduleType: ScheduleType = ScheduleType.DAILY,
        scheduleDaysMask: Int = 0b1111111,
        category: String = "Discipline"
    ) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val snapshot = repo.convertInboxItemToHabit(
                    item = item,
                    scheduleType = scheduleType,
                    scheduleDaysMask = scheduleDaysMask,
                    category = category,
                    removeInboxSource = true
                )
                if (snapshot.createdHabitIds.isNotEmpty()) {
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Added habit: ${item.content.take(28)}",
                            dateIso = clock.today().toString(),
                            inboxConversionSnapshot = snapshot
                        )
                    )
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            }
        }
    }

    fun convertInboxItemsToJournal(items: List<InboxItemEntity>, dateIso: String = clock.today().toString()) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            mutationMutex.withLock {
                val snapshot = repo.convertInboxItemsToJournal(
                    items = items,
                    dateIso = dateIso,
                    removeInboxSource = true
                )
                if (snapshot.createdJournalId != null) {
                    _undoEvents.tryEmit(
                        PendingUndoAction(
                            id = undoSeq.incrementAndGet(),
                            label = "Saved to Journal",
                            dateIso = dateIso,
                            inboxConversionSnapshot = snapshot
                        )
                    )
                    enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.HABITS)))
                }
            }
        }
    }

    fun updateEveningInboxReviewSettings(
        enabled: Boolean,
        hour: Int,
        minute: Int,
        quietStartMinutes: Int,
        quietEndMinutes: Int
    ) {
        viewModelScope.launch {
            prefs.update {
                it.copy(
                    eveningInboxReviewEnabled = enabled,
                    eveningInboxReviewTimeMinutes = (hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)).coerceIn(0, 1439),
                    quietHoursStartMinutes = quietStartMinutes.coerceIn(0, 1439),
                    quietHoursEndMinutes = quietEndMinutes.coerceIn(0, 1439)
                )
            }
            ReminderScheduler.rescheduleAll(app, force = true)
            _messages.tryEmit(if (enabled) "Evening Inbox Review updated" else "Evening Inbox Review paused")
        }
    }

    fun dismissEveningInboxReviewForToday() {
        val todayIso = clock.today().toString()
        viewModelScope.launch {
            prefs.update { it.copy(lastEveningReviewPromptDateIso = todayIso) }
        }
    }

    // --- Student Timetable (Isolated from Habit Stats / Scores / Ranks) ---

    fun importTimetableBatch(
        batchName: String,
        sourceType: TimetableInputSource,
        entries: List<TimetableEntryEntity>,
        effectiveFromDateIso: String = clock.today().toString(),
        effectiveUntilDateIso: String? = null
    ) {
        if (entries.isEmpty()) {
            _messages.tryEmit("Select at least one class before saving")
            return
        }
        viewModelScope.launch {
            mutationMutex.withLock {
                val now = System.currentTimeMillis()
                val batch = TimetableBatchEntity(
                    name = batchName.trim().ifBlank { "Semester Timetable" },
                    sourceType = sourceType,
                    startDateIso = effectiveFromDateIso,
                    endDateIso = effectiveUntilDateIso,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                val normalizedEntries = entries.map {
                    it.copy(
                        effectiveFromDateIso = it.effectiveFromDateIso.ifBlank { effectiveFromDateIso },
                        effectiveUntilDateIso = it.effectiveUntilDateIso ?: effectiveUntilDateIso,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                val outcome = repo.importTimetableBatch(batch, normalizedEntries)
                _undoEvents.tryEmit(
                    PendingUndoAction(
                        id = undoSeq.incrementAndGet(),
                        label = "Imported ${outcome.entryIds.size} timetable classes",
                        dateIso = effectiveFromDateIso,
                        timetableImportBatchId = outcome.batchId
                    )
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
                _messages.tryEmit("Saved ${outcome.entryIds.size} classes to Schedule")
            }
        }
    }

    fun updateTimetableBatch(
        batchId: Long,
        batchName: String,
        entries: List<TimetableEntryEntity>,
        effectiveFromDateIso: String = clock.today().toString(),
        effectiveUntilDateIso: String? = null
    ) {
        if (entries.isEmpty()) {
            _messages.tryEmit("Add at least one period before saving")
            return
        }
        viewModelScope.launch {
            mutationMutex.withLock {
                val now = System.currentTimeMillis()
                val normalizedEntries = entries.map {
                    it.copy(
                        effectiveFromDateIso = effectiveFromDateIso,
                        effectiveUntilDateIso = effectiveUntilDateIso,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                }
                val outcome = repo.replaceTimetableBatch(
                    batchId = batchId,
                    name = batchName.trim().ifBlank { "Semester Timetable" },
                    startDateIso = effectiveFromDateIso,
                    endDateIso = effectiveUntilDateIso,
                    entries = normalizedEntries
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
                _messages.tryEmit("Updated timetable (${outcome.entryIds.size} periods)")
            }
        }
    }

    fun setTimetableBatchPaused(batchId: Long, paused: Boolean) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.setTimetableBatchPaused(batchId, paused)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            }
        }
    }

    fun setTimetableBatchArchived(batchId: Long, archived: Boolean) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.setTimetableBatchArchived(batchId, archived)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            }
        }
    }

    fun deleteTimetableBatch(batchId: Long) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.deleteTimetableBatch(batchId)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
                _messages.tryEmit("Timetable batch removed")
            }
        }
    }

    fun setTimetableEntryPaused(entryId: Long, paused: Boolean) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.setTimetableEntryPaused(entryId, paused)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            }
        }
    }

    fun skipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.skipTimetableOccurrenceForDate(entryId, dateIso)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            }
        }
    }

    fun unskipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.unskipTimetableOccurrenceForDate(entryId, dateIso)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
            }
        }
    }

    fun editTimetableSingleOccurrence(
        entryId: Long,
        dateIso: String,
        subject: String,
        room: String,
        instructor: String,
        startMinutes: Int,
        endMinutes: Int
    ) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.editTimetableSingleOccurrence(entryId, dateIso, subject, room, instructor, startMinutes, endMinutes)
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
                _messages.tryEmit("Updated class for $dateIso")
            }
        }
    }

    fun editTimetableFutureOccurrences(
        entryId: Long,
        fromDateIso: String,
        subject: String,
        room: String,
        instructor: String,
        startMinutes: Int,
        endMinutes: Int,
        reminderEnabled: Boolean,
        reminderOffsetMinutes: Int
    ) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.editTimetableFutureOccurrences(
                    entryId = entryId,
                    fromDateIso = fromDateIso,
                    subject = subject,
                    room = room,
                    instructor = instructor,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    reminderEnabled = reminderEnabled,
                    reminderOffsetMinutes = reminderOffsetMinutes
                )
                enqueuePlatformRefresh(PlatformRefreshRequest(widgetDomains = setOf(WidgetRefreshDomain.PLANNER), rescheduleReminders = true, forceFullReminderReschedule = true))
                _messages.tryEmit("Updated future classes")
            }
        }
    }

    // --- P1-B10.0.7: Personal Growth, Gamification, Voice Journal & Markdown Export ---

    fun reconcilePersonalGrowthState() {
        viewModelScope.launch {
            val summary = `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.reconcile(
                context = app,
                db = db,
                prefs = prefs,
                repo = repo,
                today = clock.today(),
                nowMillis = clock.nowMillis(),
                sendCommitmentNotification = true
            )
            if (summary.newlyAutoProtectedDates.isNotEmpty()) {
                _messages.tryEmit("Streak Freeze protected ${summary.newlyAutoProtectedDates.last()}")
            }
        }
    }

    private suspend fun onCompletionGamificationEvent(eventKey: String) {
        val snap = prefs.getSnapshot()
        val today = clock.today()
        val todayIso = today.toString()
        val nowMs = clock.nowMillis()
        val habitId = if (eventKey.startsWith("habit_")) {
            eventKey.removePrefix("habit_").substringBefore("_").toLongOrNull()
        } else null
        val habitDateIso = if (habitId != null) {
            eventKey.removePrefix("habit_${habitId}_").ifBlank { todayIso }
        } else todayIso

        if (habitId != null && habitDateIso == todayIso) {
            `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.autoCheckInLinkedPrograms(
                db = db,
                repo = repo,
                habitId = habitId,
                today = today,
                nowMillis = nowMs
            )
        }

        if (snap.variableRewardsEnabled && (habitId != null || eventKey.startsWith("focus_"))) {
            val entries = repo.getAllRewardLedgerEntries()
            val outcome = if (habitId != null) {
                VariableRewardEngine.evaluateForHabitCompletion(
                    habitId = habitId,
                    dateIso = habitDateIso,
                    existingEntries = entries,
                    unlockedAchievements = snap.variableRewardUnlockedAchievements,
                    unlockedCosmetics = snap.variableRewardUnlockedCosmetics,
                    dailyXpCap = snap.variableRewardDailyXpCap,
                    nowMillis = nowMs,
                    dailyRollLimit = snap.variableRewardDailyRollLimit
                )
            } else {
                VariableRewardEngine.evaluateForFocusCompletion(
                    sessionToken = eventKey,
                    dateIso = todayIso,
                    existingEntries = entries,
                    unlockedAchievements = snap.variableRewardUnlockedAchievements,
                    unlockedCosmetics = snap.variableRewardUnlockedCosmetics,
                    dailyXpCap = snap.variableRewardDailyXpCap,
                    nowMillis = nowMs,
                    dailyRollLimit = snap.variableRewardDailyRollLimit
                )
            }
            if (outcome != null) {
                repo.upsertRewardLedgerEntry(outcome.ledgerEntry)
                val nextAch = outcome.unlockedAchievement?.id?.let { snap.variableRewardUnlockedAchievements + it }
                    ?: snap.variableRewardUnlockedAchievements
                val nextCos = if (outcome.temporaryCosmeticGrant == null) {
                    outcome.unlockedCosmetic?.id?.let { snap.variableRewardUnlockedCosmetics + it }
                        ?: snap.variableRewardUnlockedCosmetics
                } else snap.variableRewardUnlockedCosmetics
                val tempGrant = outcome.temporaryCosmeticGrant
                val existingTemp = VariableRewardEngine.activeTemporaryCosmetics(snap.variableRewardTempCosmeticsJson, nowMs)
                val nextTempJson = if (tempGrant != null) {
                    VariableRewardEngine.encodeTemporaryCosmetics((existingTemp + tempGrant).distinctBy { it.cosmeticId })
                } else snap.variableRewardTempCosmeticsJson
                if (nextAch != snap.variableRewardUnlockedAchievements ||
                    nextCos != snap.variableRewardUnlockedCosmetics ||
                    nextTempJson != snap.variableRewardTempCosmeticsJson
                ) {
                    prefs.update {
                        it.copy(
                            variableRewardUnlockedAchievements = nextAch,
                            variableRewardUnlockedCosmetics = nextCos,
                            gamificationV2 = it.gamificationV2.copy(variableRewardTempCosmeticsJson = nextTempJson)
                        )
                    }
                }
                _lastVariableRewardOutcome.value = outcome
            }
        }
        reconcilePersonalGrowthState()
    }

    private suspend fun revokeGamificationEvent(eventKey: String) {
        if (eventKey.startsWith("habit_")) {
            val rest = eventKey.removePrefix("habit_")
            val habitId = rest.substringBefore("_").toLongOrNull()
            val dateIso = rest.substringAfter("_", "")
            if (habitId != null && dateIso.isNotBlank()) {
                val ledgerKey = VariableRewardEngine.ledgerKeyForHabitDate(habitId, dateIso)
                repo.revokeRewardLedgerByKey(ledgerKey)
            }
        }
        reconcilePersonalGrowthState()
    }

    fun dismissVariableRewardOutcome() {
        _lastVariableRewardOutcome.value = null
    }

    fun applyManualStreakFreeze(dateIso: String, habitId: Long? = null) {
        viewModelScope.launch {
            val snap = prefs.getSnapshot()
            if (!snap.streakFreezeEnabled) {
                _messages.tryEmit("Streak Freeze is disabled in Settings")
                return@launch
            }
            val currentEval = streakFreezeState.value
            val applied = StreakFreezeEngine.applyManualFreeze(
                targetDateIso = dateIso,
                currentTokens = snap.streakFreezeTokens,
                existingProtectedIsos = snap.streakRescuedDateIsos,
                existingHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson),
                eligibleDates = currentEval.eligibleManualRecoveryDates,
                targetHabitId = habitId,
                eligibleItems = currentEval.eligibleManualRecoveryItems,
                nowMillis = clock.nowMillis()
            )
            if (applied == null) {
                _messages.tryEmit("No eligible freeze token available for $dateIso")
            } else {
                val (nextTokens, nextProtected, nextHistory) = applied
                prefs.update {
                    it.copy(
                        streakFreezeTokens = nextTokens,
                        streakRescuedDateIsos = nextProtected,
                        streakProtectionHistoryJson = StreakFreezeEngine.encodeHistory(nextHistory)
                    )
                }
                val habitLabel = habitId?.let { id ->
                    currentEval.eligibleManualRecoveryItems.firstOrNull { it.habitId == id }?.habitName
                }
                _messages.tryEmit(
                    if (habitLabel != null) "Applied Streak Freeze to $habitLabel ($dateIso)"
                    else "Applied Streak Freeze to $dateIso"
                )
            }
        }
    }

    fun completeCommitmentChallenge(challenge: CommitmentChallengeEntity) {
        viewModelScope.launch {
            repo.saveCommitment(CommitmentEngine.completeChallenge(challenge, clock.nowMillis()))
            _messages.tryEmit("Reset step completed")
        }
    }

    fun rescheduleCommitmentChallenge(challenge: CommitmentChallengeEntity) {
        viewModelScope.launch {
            repo.saveCommitment(CommitmentEngine.rescheduleChallenge(challenge, extraDays = 1, today = clock.today(), nowMillis = clock.nowMillis()))
            _messages.tryEmit("Reset step moved forward 1 day")
        }
    }

    fun dismissCommitmentChallenge(challenge: CommitmentChallengeEntity) {
        viewModelScope.launch {
            repo.saveCommitment(CommitmentEngine.dismissChallenge(challenge, clock.nowMillis()))
        }
    }

    fun startStreakRecoveryChallenge(missedDateIso: String, requiredCompletions: Int = 1) {
        viewModelScope.launch {
            val snap = prefs.getSnapshot()
            if (!snap.streakFreezeEnabled) {
                _messages.tryEmit("Streak Freeze & Recovery Challenges are disabled in Settings.")
                return@launch
            }
            val currentEval = streakFreezeState.value
            if (missedDateIso !in currentEval.eligibleManualRecoveryDates) {
                _messages.tryEmit("$missedDateIso is outside the active recovery window.")
                return@launch
            }
            val existing = StreakRecoveryChallengeEngine.decodeChallenges(snap.streakRecoveryChallengesJson)
            val candidate = currentEval.eligibleManualRecoveryItems.firstOrNull { it.dateIso == missedDateIso }
            val updated = StreakRecoveryChallengeEngine.createOptInChallenge(
                existing = existing,
                habitId = candidate?.habitId ?: 0L,
                habitName = candidate?.habitName ?: "Daily Execution",
                missedDateIso = missedDateIso,
                customTitle = "Complete $requiredCompletions genuine scheduled check-in${if (requiredCompletions == 1) "" else "s"}",
                targetSteps = requiredCompletions,
                nowMillis = clock.nowMillis()
            )
            if (updated == null) {
                _messages.tryEmit("Recovery challenge already active for $missedDateIso.")
                return@launch
            }
            prefs.update { cur ->
                cur.copy(
                    gamificationV2 = cur.gamificationV2.copy(
                        streakRecoveryChallengesJson = StreakRecoveryChallengeEngine.encodeChallenges(updated)
                    )
                )
            }
            _messages.tryEmit("Recovery challenge started for $missedDateIso — complete your focus goal to restore continuity.")
        }
    }

    fun setCommitmentAccountabilityConfig(habitId: Long, config: AccountabilityCommitmentConfig) {
        viewModelScope.launch {
            prefs.update { cur ->
                val map = CommitmentEngine.decodeConfigs(cur.commitmentAccountabilityConfigsJson).toMutableMap()
                map[habitId] = config.copy(habitId = habitId)
                cur.copy(
                    gamificationV2 = cur.gamificationV2.copy(
                        commitmentAccountabilityConfigsJson = CommitmentEngine.encodeConfigs(map)
                    )
                )
            }
            _messages.tryEmit("Accountability reminder saved.")
        }
    }

    fun startGuidedProgram(
        program: GuidedProgramDefinition,
        durationDays: Int,
        startDateIso: String,
        linkedHabitIds: List<Long>,
        targetScalePercent: Int
    ) {
        viewModelScope.launch {
            val enrollment = GuidedProgramEngine.startEnrollment(
                program = program,
                durationDays = durationDays,
                startDateIso = startDateIso,
                linkedHabitIds = linkedHabitIds,
                targetScalePercent = targetScalePercent,
                nowMillis = clock.nowMillis()
            )
            repo.upsertProgramEnrollment(enrollment)
            _messages.tryEmit("Started ${program.title}")
        }
    }

    fun updateGuidedProgramEnrollment(enrollment: GuidedProgramEnrollmentEntity) {
        viewModelScope.launch {
            repo.upsertProgramEnrollment(enrollment)
            if (enrollment.status == GuidedProgramEngine.STATUS_COMPLETED) {
                `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper.recordProgramCompletionReward(
                    repo = repo,
                    programId = enrollment.programId,
                    enrollmentId = enrollment.id,
                    dateIso = clock.today().toString(),
                    nowMillis = clock.nowMillis()
                )
            }
        }
    }

    suspend fun saveVoiceAttachmentFromTempFile(
        journalEntryId: Long,
        dateIso: String,
        tempFile: java.io.File,
        durationMs: Long,
        title: String
    ): Long = withContext(Dispatchers.IO) {
        val snap = prefs.getSnapshot()
        val committed = VoiceJournalStorage.commitTempRecording(
            context = app,
            tempFile = tempFile,
            encryptAtRest = snap.voiceJournalEncryptFiles || snap.appLockEnabled
        ) ?: return@withContext -1L
        val (relPath, isEnc) = committed
        val sizeBytes = VoiceJournalStorage.resolveAudioFile(app, relPath)?.length() ?: 0L
        val now = clock.nowMillis()
        repo.addVoiceAttachment(
            VoiceJournalAttachmentEntity(
                journalEntryId = journalEntryId,
                dateIso = dateIso,
                title = title.ifBlank { "Voice Note" },
                relativePath = relPath,
                durationMs = durationMs,
                sizeBytes = sizeBytes,
                isEncryptedFile = isEnc,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    fun renameVoiceAttachmentById(attachmentId: Long, newTitle: String) {
        viewModelScope.launch {
            val att = voiceAttachments.value.firstOrNull { it.id == attachmentId } ?: return@launch
            repo.updateVoiceAttachment(
                att.copy(
                    title = newTitle.trim().ifBlank { "Voice Note" },
                    updatedAtMillis = clock.nowMillis()
                )
            )
        }
    }

    fun deleteVoiceAttachment(attachment: VoiceJournalAttachmentEntity) {
        viewModelScope.launch {
            repo.deleteVoiceAttachment(attachment.id)
        }
    }

    fun undoDeleteVoiceAttachment(attachment: VoiceJournalAttachmentEntity) {
        viewModelScope.launch {
            repo.addVoiceAttachment(attachment)
        }
    }

    suspend fun runMarkdownFolderExport(
        treeUri: Uri,
        scope: MarkdownExportScope,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        singleEntryId: Long?
    ): MarkdownSafWriteOutcome = withContext(Dispatchers.IO) {
        val snap = prefs.getSnapshot()
        val dataset = MarkdownExportDataset(
            habits = allHabits.value,
            logs = allLogs.value,
            tasks = allTasks.value,
            focusSessions = focusSessions.value,
            journalEntries = journalEntries.value,
            voiceAttachments = voiceAttachments.value,
            reviews = reviews.value,
            executionStreak = executionStreak.value,
            protectionHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson)
        )
        val docs = MarkdownExportEngine.generateDocuments(
            scope = scope,
            dataset = dataset,
            options = MarkdownExportOptions(
                includeFrontmatter = snap.markdownIncludeFrontmatter,
                includeAudioLinks = snap.markdownIncludeAudioLinks,
                firstDayOfWeek = snap.resolvedFirstDayOfWeek()
            ),
            targetDate = clock.today(),
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            singleEntryId = singleEntryId
        )
        val outcome = MarkdownSafStorage.writeDocumentsToSafTree(
            context = app,
            treeUri = treeUri,
            documents = docs,
            existingManifestJson = snap.markdownManifestJson
        )
        if (outcome is MarkdownSafWriteOutcome.Success) {
            prefs.update {
                it.copy(
                    markdownManifestJson = outcome.updatedManifestJson,
                    lastMarkdownExportMillis = clock.nowMillis()
                )
            }
        }
        outcome
    }

    suspend fun generateSingleMarkdownPayload(
        scope: MarkdownExportScope,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        singleEntryId: Long?
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        val snap = prefs.getSnapshot()
        val dataset = MarkdownExportDataset(
            habits = allHabits.value,
            logs = allLogs.value,
            tasks = allTasks.value,
            focusSessions = focusSessions.value,
            journalEntries = journalEntries.value,
            voiceAttachments = voiceAttachments.value,
            reviews = reviews.value,
            executionStreak = executionStreak.value,
            protectionHistory = StreakFreezeEngine.decodeHistory(snap.streakProtectionHistoryJson)
        )
        val docs = MarkdownExportEngine.generateDocuments(
            scope = scope,
            dataset = dataset,
            options = MarkdownExportOptions(
                includeFrontmatter = snap.markdownIncludeFrontmatter,
                includeAudioLinks = false,
                firstDayOfWeek = snap.resolvedFirstDayOfWeek()
            ),
            targetDate = clock.today(),
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            singleEntryId = singleEntryId
        )
        if (docs.isEmpty()) return@withContext null
        val fileName = if (docs.size == 1) docs.first().fileName else "EXECUTING_${scope.name.lowercase()}_${clock.today()}.md"
        val combined = docs.joinToString("\n\n---\n\n") { it.content }
        fileName to combined
    }

    // --- EXECUTING Library, Immersive Reader & Applied Learning ---

    fun loadLibraryCatalogIfNeeded() {
        if (_bookCatalog.value.isNotEmpty()) return
        viewModelScope.launch {
            val loaded = runCatching { app.libraryCatalog.getCatalog() }.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) {
                _bookCatalog.value = loaded
            }
        }
    }

    suspend fun loadBookContent(bookId: String): BookContent? =
        app.libraryCatalog.getBook(bookId)

    fun toggleBookFavourite(bookId: String) {
        viewModelScope.launch {
            repo.toggleBookFavourite(bookId)
        }
    }

    fun markBookOpened(bookId: String, contentVersion: Int) {
        viewModelScope.launch {
            val defaultDepth = prefs.getSnapshot().readerDefaultDepth
            repo.markBookOpened(bookId, contentVersion, defaultDepth)
        }
    }

    fun setBookReadingDepth(bookId: String, depth: ReadingDepth) {
        viewModelScope.launch {
            repo.setBookReadingDepth(bookId, depth.name)
        }
    }

    fun saveBookAnchor(
        bookId: String,
        sectionId: String,
        paragraphIndex: Int,
        charOffset: Int,
        progressPercent: Float,
        contentVersion: Int,
        depth: ReadingDepth
    ) {
        viewModelScope.launch {
            repo.saveBookAnchor(
                bookId = bookId,
                sectionId = sectionId,
                paragraphIndex = paragraphIndex,
                charOffset = charOffset,
                progressPercent = progressPercent,
                contentVersion = contentVersion,
                readingDepth = depth.name
            )
        }
    }

    fun setBookCompletedExplicit(bookId: String, completed: Boolean) {
        viewModelScope.launch {
            repo.setBookCompletedExplicit(bookId, completed)
            _messages.tryEmit(if (completed) "Marked as completed" else "Marked in progress")
        }
    }

    fun markBookUnread(bookId: String) {
        viewModelScope.launch {
            repo.markBookUnread(bookId)
            _messages.tryEmit("Book reset to unread")
        }
    }

    fun clearLibraryReadingHistory() {
        viewModelScope.launch {
            repo.clearReadingHistory()
            _messages.tryEmit("Reading history cleared")
        }
    }

    fun saveBookHighlight(highlight: BookHighlightEntity, message: String? = "Highlight saved") {
        viewModelScope.launch {
            repo.saveBookHighlight(highlight)
            if (!message.isNullOrBlank()) _messages.tryEmit(message)
        }
    }

    fun deleteBookHighlight(id: Long) {
        viewModelScope.launch {
            repo.deleteBookHighlight(id)
            _messages.tryEmit("Highlight removed")
        }
    }

    fun saveBookBookmark(bookmark: BookBookmarkEntity) {
        viewModelScope.launch {
            repo.saveBookBookmark(bookmark)
            _messages.tryEmit("Bookmark saved")
        }
    }

    fun deleteBookBookmark(id: Long) {
        viewModelScope.launch {
            repo.deleteBookBookmark(id)
            _messages.tryEmit("Bookmark removed")
        }
    }

    fun recordActiveReadingSession(
        bookId: String,
        durationSeconds: Long,
        startedAtMillis: Long,
        endedAtMillis: Long
    ) {
        if (durationSeconds <= 0L) return
        viewModelScope.launch {
            val dateIso = java.time.Instant.ofEpochMilli(startedAtMillis)
                .atZone(clock.zoneId())
                .toLocalDate()
                .toString()
            repo.recordReadingSession(
                bookId = bookId,
                dateIso = dateIso,
                durationSeconds = durationSeconds,
                startedAtMillis = startedAtMillis,
                endedAtMillis = endedAtMillis
            )
        }
    }

    fun updateReaderPreferences(transform: (ReaderPreferencesState) -> ReaderPreferencesState) {
        updateSettings { current ->
            current.withReaderPreferences(transform(current.toReaderPreferencesState()))
        }
    }

    suspend fun findAppliedLesson(bookId: String, lessonKey: String): BookAppliedActionEntity? =
        repo.findAppliedLesson(bookId, lessonKey)

    suspend fun applyBookLesson(
        bookId: String,
        bookTitle: String,
        lessonKey: String,
        sectionId: String = "",
        actionType: BookApplyActionType,
        title: String,
        notes: String,
        category: String,
        emoji: String,
        suggestedMinutes: Int,
        targetValue: Double,
        unit: String,
        scheduleLabel: String,
        allowDuplicate: Boolean = false
    ): Result<Long> {
        val cleanTitle = title.trim().ifBlank { return Result.failure(IllegalArgumentException("Title cannot be empty.")) }
        if (!allowDuplicate) {
            val existing = repo.findAppliedLesson(bookId, lessonKey)
            if (existing != null) {
                return Result.failure(IllegalStateException("DUPLICATE_LESSON:${existing.titleSnapshot}"))
            }
        }
        val todayIso = clock.today().toString()
        val now = clock.nowMillis()
        val createdEntityId: Long = when (actionType) {
            BookApplyActionType.HABIT -> {
                val res = saveHabitGuarded(
                    HabitEntity(
                        name = cleanTitle,
                        description = notes.trim(),
                        category = category.ifBlank { "Learning" },
                        emoji = emoji.ifBlank { "📖" },
                        type = if (targetValue > 1.0 && unit.isNotBlank()) HabitType.NUMERICAL else HabitType.BOOLEAN,
                        targetValue = targetValue.coerceAtLeast(1.0),
                        unit = unit.trim(),
                        scheduleType = ScheduleType.DAILY,
                        startDateIso = todayIso,
                        durationMinutes = suggestedMinutes.coerceIn(2, 180),
                        notes = "From $bookTitle • $scheduleLabel"
                    )
                )
                res.getOrElse { return Result.failure(it) }
            }
            BookApplyActionType.TASK -> {
                val res = saveTaskGuarded(
                    TaskEntity(
                        title = cleanTitle,
                        notes = buildString {
                            if (notes.isNotBlank()) append(notes.trim()).append("\n")
                            append("Applied from $bookTitle ($scheduleLabel)")
                        },
                        dateIso = todayIso
                    )
                )
                res.getOrElse { return Result.failure(it) }
            }
            BookApplyActionType.FOCUS -> {
                val mins = suggestedMinutes.coerceIn(5, 180)
                startOrResumeFocus(
                    mode = FocusModeType.COUNTDOWN,
                    phase = FocusSessionPhase.WORK,
                    plannedSeconds = mins * 60,
                    linkedHabitId = null,
                    linkedTaskId = null,
                    linkedGoalId = null,
                    label = cleanTitle
                )
                now
            }
            BookApplyActionType.ROUTINE -> {
                val stepHabitId = saveHabitGuarded(
                    HabitEntity(
                        name = cleanTitle,
                        description = notes.trim(),
                        category = category.ifBlank { "Routine" },
                        emoji = emoji.ifBlank { "🔁" },
                        type = HabitType.BOOLEAN,
                        scheduleType = ScheduleType.DAILY,
                        startDateIso = todayIso,
                        durationMinutes = suggestedMinutes.coerceIn(2, 90),
                        notes = "From $bookTitle"
                    )
                ).getOrElse { return Result.failure(it) }
                withContext(Dispatchers.IO) {
                    repo.saveRoutine(
                        RoutineEntity(
                            name = cleanTitle,
                            description = notes.trim().ifBlank { "Applied from $bookTitle" }
                        ),
                        listOf(stepHabitId)
                    )
                }
            }
            BookApplyActionType.JOURNAL -> {
                withContext(Dispatchers.IO) {
                    val nb = repo.ensureDefaultDiaryNotebook()
                    repo.saveDiaryEntryWithMeta(
                        entry = JournalEntryEntity(
                            dateIso = todayIso,
                            title = cleanTitle,
                            content = notes.trim().ifBlank { "Reflection inspired by $bookTitle." },
                            style = JournalStyle.LEARNING_NOTES,
                            promptUsed = bookTitle
                        ),
                        meta = DiaryEntryMetaEntity(
                            journalEntryId = 0L,
                            notebookId = nb.id,
                            templateId = "reading_journal",
                            sourceBookId = bookId,
                            sourceBookTitle = bookTitle,
                            sourceHighlightText = notes.trim()
                        )
                    )
                }
            }
            BookApplyActionType.GOAL -> {
                withContext(Dispatchers.IO) {
                    repo.saveGoal(
                        GoalEntity(
                            title = cleanTitle,
                            description = notes.trim().ifBlank { "Applied from $bookTitle" },
                            horizon = GoalHorizon.MONTHLY,
                            targetValue = targetValue.takeIf { it > 0.0 },
                            unit = unit.trim()
                        ),
                        milestoneTitles = null
                    )
                }
            }
        }
        val uniqueKey = if (allowDuplicate) "${lessonKey}_$now" else lessonKey
        repo.recordAppliedLesson(
            BookAppliedActionEntity(
                bookId = bookId,
                sectionId = sectionId,
                lessonKey = uniqueKey,
                actionType = actionType.name,
                targetEntityId = createdEntityId,
                titleSnapshot = cleanTitle,
                createdAtMillis = now
            )
        )
        _messages.tryEmit("Applied to Executing: $cleanTitle")
        return Result.success(createdEntityId)
    }

    fun startBookSevenDayChallenge(
        book: BookContent,
        startDateIso: String,
        customAnchorHabitTitle: String = "",
        createAnchorHabit: Boolean = true
    ) {
        viewModelScope.launch {
            val program = GuidedProgramEngine.toGuidedProgramDefinition(book)
            val existingActive = programEnrollments.value.firstOrNull {
                it.programId == program.id && it.status in setOf(
                    GuidedProgramEngine.STATUS_ACTIVE,
                    GuidedProgramEngine.STATUS_PAUSED
                )
            }
            if (existingActive != null) {
                _messages.tryEmit("${book.title} 7-Day Challenge is already active")
                return@launch
            }
            val linkedIds = if (createAnchorHabit) {
                val habitName = customAnchorHabitTitle.trim()
                    .ifBlank { "${book.title}: 7-Day Action" }
                val res = saveHabitGuarded(
                    HabitEntity(
                        name = habitName,
                        description = "7-day practical challenge from ${book.title}",
                        category = "Learning",
                        emoji = "📚",
                        scheduleType = ScheduleType.DAILY,
                        startDateIso = startDateIso,
                        durationMinutes = 10
                    )
                )
                listOfNotNull(res.getOrNull())
            } else {
                emptyList()
            }
            val enrollment = GuidedProgramEngine.startEnrollment(
                program = program,
                durationDays = 7,
                startDateIso = startDateIso,
                linkedHabitIds = linkedIds,
                targetScalePercent = 100,
                nowMillis = clock.nowMillis()
            )
            repo.upsertProgramEnrollment(enrollment)
            _messages.tryEmit("Started 7-Day Challenge: ${book.title}")
        }
    }

    // --- P1-B10.2A Digital Diary & Stationery Actions ---

    fun ensureDefaultDiaryNotebook() {
        viewModelScope.launch {
            repo.ensureDefaultDiaryNotebook()
        }
    }

    fun emitDiaryMessage(message: String) {
        _messages.tryEmit(message)
    }

    fun isNotebookUnlocked(notebook: DiaryNotebookEntity): Boolean {
        if (!notebook.isLocked) return true
        val unlockedAt = _unlockedNotebookAtMs.value[notebook.id] ?: return false
        val relockMinutes = notebook.autoRelockMinutes.coerceAtLeast(0)
        if (relockMinutes == 0) return true
        val elapsedMs = SystemClock.elapsedRealtime() - unlockedAt
        return elapsedMs <= relockMinutes * 60_000L
    }

    fun markNotebookUnlocked(notebookId: Long) {
        _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value + (notebookId to SystemClock.elapsedRealtime())
    }

    fun lockNotebookSession(notebookId: Long) {
        _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value - notebookId
    }

    fun lockAllLockedNotebooksOnBackground() {
        if (settings.value.diaryV1.lockNotebooksOnBackground) {
            _unlockedNotebookAtMs.value = emptyMap()
        }
    }

    fun updateDiarySettings(transform: (`in`.evorez.executing.domain.model.DiaryExtensionSettings) -> `in`.evorez.executing.domain.model.DiaryExtensionSettings) {
        viewModelScope.launch {
            prefs.update { cur ->
                cur.copy(diaryV1 = transform(cur.diaryV1))
            }
        }
    }

    suspend fun saveDiaryNotebookImmediate(notebook: DiaryNotebookEntity): Long {
        return repo.saveDiaryNotebook(notebook)
    }

    fun saveDiaryNotebook(notebook: DiaryNotebookEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.saveDiaryNotebook(notebook)
            onSaved(id)
        }
    }

    fun trashDiaryNotebook(notebookId: Long) {
        viewModelScope.launch {
            val current = diaryNotebooks.value.firstOrNull { it.id == notebookId } ?: return@launch
            repo.saveDiaryNotebook(
                current.copy(
                    isTrashed = true,
                    trashedAtMillis = clock.nowMillis()
                )
            )
            _messages.tryEmit("Moved \"${current.title}\" to Recently Deleted")
        }
    }

    fun restoreDiaryNotebook(notebookId: Long) {
        viewModelScope.launch {
            val current = diaryNotebooks.value.firstOrNull { it.id == notebookId } ?: return@launch
            repo.saveDiaryNotebook(
                current.copy(
                    isTrashed = false,
                    trashedAtMillis = null
                )
            )
            _messages.tryEmit("Restored \"${current.title}\"")
        }
    }

    fun duplicateDiaryNotebookStructure(source: DiaryNotebookEntity) {
        viewModelScope.launch {
            val now = clock.nowMillis()
            val maxSort = diaryNotebooks.value.maxOfOrNull { it.sortOrder } ?: 0
            val copyTitle = "${source.title} (Copy)".take(60)
            val duplicated = source.copy(
                id = 0L,
                slug = "",
                title = copyTitle,
                customCoverPath = "",
                isFavorite = false,
                isPinned = false,
                sortOrder = maxSort + 1,
                isArchived = false,
                isTrashed = false,
                trashedAtMillis = null,
                isLocked = false,
                lastOpenedEntryId = null,
                lastOpenedCharOffset = 0,
                lastActivityAtMillis = now,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            repo.saveDiaryNotebook(duplicated)
            _messages.tryEmit("Duplicated notebook design \"$copyTitle\"")
        }
    }

    fun permanentlyDeleteDiaryNotebook(notebookId: Long, moveEntriesToNotebookId: Long? = null) {
        viewModelScope.launch {
            val targetNotebook = diaryNotebooks.value.firstOrNull { it.id == notebookId }
            val metas = diaryEntryMeta.value.filter { it.notebookId == notebookId }
            val voicePaths = if (moveEntriesToNotebookId == null) {
                metas.flatMap { meta ->
                    voiceAttachments.value.filter { it.journalEntryId == meta.journalEntryId }.map { it.relativePath }
                }
            } else emptyList()
            val mediaPaths = if (moveEntriesToNotebookId == null) {
                metas.flatMap { meta ->
                    diaryAttachments.value.filter { it.journalEntryId == meta.journalEntryId }.map { it.relativePath }
                }
            } else emptyList()
            repo.deleteDiaryNotebook(notebookId, moveEntriesToNotebookId)
            voicePaths.forEach { rel -> VoiceJournalStorage.deleteAttachmentFile(app, rel) }
            mediaPaths.forEach { rel -> `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, rel) }
            if (targetNotebook?.customCoverPath?.isNotBlank() == true) {
                `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, targetNotebook.customCoverPath)
            }
            _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value - notebookId
            _messages.tryEmit("Notebook permanently deleted")
        }
    }

    suspend fun saveDiaryEntryImmediate(
        entry: JournalEntryEntity,
        meta: DiaryEntryMetaEntity
    ): Long = repo.saveDiaryEntryWithMeta(entry, meta)

    fun saveDiaryEntryMeta(meta: DiaryEntryMetaEntity) {
        viewModelScope.launch { repo.saveDiaryEntryMeta(meta) }
    }

    fun trashDiaryEntry(entryId: Long) {
        viewModelScope.launch {
            val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == entryId }
                ?: DiaryEntryMetaEntity(journalEntryId = entryId, notebookId = 1L)
            repo.saveDiaryEntryMeta(
                existing.copy(
                    isTrashed = true,
                    trashedAtMillis = clock.nowMillis()
                )
            )
            diaryDrafts.value.filter { it.journalEntryId == entryId }.forEach { draft ->
                repo.deleteDiaryDraft(draft.draftKey)
            }
            _messages.tryEmit("Page moved to Recently Deleted")
        }
    }

    fun restoreDiaryEntry(entryId: Long) {
        viewModelScope.launch {
            val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == entryId } ?: return@launch
            repo.saveDiaryEntryMeta(existing.copy(isTrashed = false, trashedAtMillis = null))
            _messages.tryEmit("Page restored")
        }
    }

    fun moveDiaryEntryToNotebook(entryId: Long, targetNotebookId: Long) {
        viewModelScope.launch {
            repo.moveDiaryEntryToNotebook(entryId, targetNotebookId)
            _messages.tryEmit("Page moved to notebook")
        }
    }

    suspend fun saveDiaryAttachmentImmediate(attachment: DiaryAttachmentEntity): Long =
        repo.saveDiaryAttachment(attachment)

    fun saveDiaryAttachment(attachment: DiaryAttachmentEntity) {
        viewModelScope.launch { repo.saveDiaryAttachment(attachment) }
    }

    fun deleteDiaryAttachment(attachment: DiaryAttachmentEntity) {
        viewModelScope.launch {
            `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, attachment.relativePath)
            repo.deleteDiaryAttachment(attachment.id)
        }
    }

    fun saveDiaryDecoration(decoration: DiaryDecorationEntity) {
        viewModelScope.launch { repo.saveDiaryDecoration(decoration) }
    }

    fun deleteDiaryDecoration(id: Long) {
        viewModelScope.launch { repo.deleteDiaryDecoration(id) }
    }

    suspend fun saveDiarySketchImmediate(sketch: DiarySketchEntity): Long =
        repo.saveDiarySketch(sketch)

    fun saveDiarySketch(sketch: DiarySketchEntity) {
        viewModelScope.launch { repo.saveDiarySketch(sketch) }
    }

    fun deleteDiarySketch(id: Long) {
        viewModelScope.launch { repo.deleteDiarySketch(id) }
    }

    fun saveDiaryBookmark(bookmark: DiaryBookmarkEntity) {
        viewModelScope.launch { repo.saveDiaryBookmark(bookmark) }
    }

    fun deleteDiaryBookmark(id: Long) {
        viewModelScope.launch { repo.deleteDiaryBookmark(id) }
    }

    fun saveDiaryTemplate(template: DiaryTemplateEntity) {
        viewModelScope.launch { repo.saveDiaryTemplate(template) }
    }

    fun deleteDiaryTemplate(id: String) {
        viewModelScope.launch { repo.deleteDiaryTemplate(id) }
    }

    fun saveDiaryDraft(draft: DiaryDraftEntity) {
        viewModelScope.launch { repo.saveDiaryDraft(draft) }
    }

    fun deleteDiaryDraft(draftKey: String) {
        viewModelScope.launch { repo.deleteDiaryDraft(draftKey) }
    }

    fun applyDiaryReflectionAsTask(title: String, sourceEntryId: Long?) {
        val clean = title.trim().ifBlank { return }
        viewModelScope.launch {
            val todayIso = clock.today().toString()
            val taskId = repo.saveTask(
                TaskEntity(
                    title = clean,
                    dateIso = todayIso,
                    notes = "Created from Digital Diary reflection"
                )
            )
            if (sourceEntryId != null && sourceEntryId > 0L) {
                val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                    ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
                repo.saveDiaryEntryMeta(existing.copy(linkedTaskId = taskId))
            }
            _messages.tryEmit("Added task \"$clean\" to Today")
        }
    }

    fun applyDiaryReflectionAsHabit(title: String, sourceEntryId: Long?) {
        val clean = title.trim().ifBlank { return }
        viewModelScope.launch {
            val todayIso = clock.today().toString()
            val res = saveHabitGuarded(
                HabitEntity(
                    name = clean,
                    description = "Habit created from Digital Diary reflection",
                    category = "Personal Growth",
                    emoji = "✍️",
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = todayIso,
                    durationMinutes = 10
                )
            )
            val habitId = res.getOrNull()
            if (habitId != null && sourceEntryId != null && sourceEntryId > 0L) {
                val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                    ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
                repo.saveDiaryEntryMeta(existing.copy(linkedHabitId = habitId))
            }
            _messages.tryEmit("Created habit \"$clean\"")
        }
    }

    fun applyDiaryReflectionAsGoal(title: String, sourceEntryId: Long?) {
        val clean = title.trim().ifBlank { return }
        viewModelScope.launch {
            val goalId = repo.saveGoal(
                GoalEntity(
                    title = clean,
                    description = "Goal created from Digital Diary reflection"
                )
            )
            if (sourceEntryId != null && sourceEntryId > 0L) {
                val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == sourceEntryId }
                    ?: DiaryEntryMetaEntity(journalEntryId = sourceEntryId, notebookId = 1L)
                repo.saveDiaryEntryMeta(existing.copy(linkedGoalId = goalId))
            }
            _messages.tryEmit("Created goal \"$clean\"")
        }
    }
}

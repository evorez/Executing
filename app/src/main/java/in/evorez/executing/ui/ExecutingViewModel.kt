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
    internal val app = application as ExecutingApplication
    val db = app.database
    val prefs = app.preferences
    val repo = app.repository
    val clock: ExecutingClock = SystemExecutingClock

    internal val _currentDate = MutableStateFlow(clock.today())
    val currentDate: StateFlow<LocalDate> = _currentDate.asStateFlow()
    internal val _nowMillis = MutableStateFlow(clock.nowMillis())
    internal var lastObservedZoneId: java.time.ZoneId = clock.zoneId()

    val loadedSettings: StateFlow<AppSettings?> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<AppSettings> = loadedSettings
        .map { it ?: AppSettings() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val activeHabits: StateFlow<List<HabitEntity>> = repo.observeActiveHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedHabits: StateFlow<List<HabitEntity>> = repo.observeArchivedHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    internal val sharedAllHabitsFlow = repo.observeAllHabits()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    internal val sharedAllLogsFlow = repo.observeAllLogs()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    internal val sharedAllTasksFlow = repo.observeAllTasks()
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

    internal val _unlockedNotebookAtMs = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val unlockedNotebookAtMs: StateFlow<Map<Long, Long>> = _unlockedNotebookAtMs.asStateFlow()

    internal val _bookCatalog = MutableStateFlow<List<BookCatalogItem>>(emptyList())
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

    internal val _lastVariableRewardOutcome = MutableStateFlow<VariableRewardOutcome?>(null)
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

    internal val _rankingState = MutableStateFlow(DisciplineRankingState())
    val rankingState: StateFlow<DisciplineRankingState> = _rankingState.asStateFlow()

    /**
     * In-memory ViewModel-scoped Smart Paste draft so up to 200k-char inputs and 1,000-item
     * previews survive configuration changes without entering Android's Binder-limited SavedState.
     */
    internal val _smartPasteDraft = MutableStateFlow<SmartPasteDraft?>(null)
    val smartPasteDraft: StateFlow<SmartPasteDraft?> = _smartPasteDraft.asStateFlow()

    internal val _welcomeBackSuggestion = MutableStateFlow<WelcomeBackSuggestion?>(null)
    val welcomeBackSuggestion: StateFlow<WelcomeBackSuggestion?> = _welcomeBackSuggestion.asStateFlow()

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

    internal val _pendingRankCelebrationQueue = MutableStateFlow<List<DisciplineRank>>(emptyList())
    val pendingRankCelebrationQueue: StateFlow<List<DisciplineRank>> = _pendingRankCelebrationQueue.asStateFlow()
    val pendingRankCelebration: StateFlow<DisciplineRank?> = _pendingRankCelebrationQueue
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    internal val _restoreEpoch = MutableStateFlow(0L)
    val restoreEpoch: StateFlow<Long> = _restoreEpoch.asStateFlow()

    internal val _startupLocalDataPresent = MutableStateFlow<Boolean?>(null)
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

    internal val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()
    internal val _undoEvents = MutableSharedFlow<PendingUndoAction>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<PendingUndoAction> = _undoEvents.asSharedFlow()
    internal val mutationMutex = Mutex()
    internal val onboardingMutex = Mutex()
    internal val activeActionKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    internal val undoSeq = java.util.concurrent.atomic.AtomicLong(0L)

    internal val refreshStateLock = Any()
    internal var pendingRefreshRequest = PlatformRefreshRequest()
    internal var refreshDrainJob: Job? = null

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

    /**
     * The only place the app resolves Premium entitlement: feeds [EntitlementManager] from
     * rewards, settings and the clock. Everything else reads the manager's state.
     */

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

    internal val _onboardingError = MutableStateFlow<String?>(null)
    val onboardingError: StateFlow<String?> = _onboardingError.asStateFlow()

    // --- Habits ---

    // --- Routines & Guided Routine Mode ---

    // --- Goals ---

    // --- Tasks & Planner ---

    // --- Journal & Debrief ---

    // --- Trackers ---

    /**
     * Pre-populates Focus Studio for a habit without resetting any active/paused Focus session.
     * Returns true if pre-populated cleanly, false if an active session was preserved.
     */

    // --- Focus Mode (Authoritative Shared Engine) ---

    // --- Templates ---

    // --- Smart Paste Batch Import ---

    // --- Weekly Review & Reports ---

    // --- Backup & Restore ---

    // --- Brain Dump Inbox & Evening Review ---

    // --- Student Timetable (Isolated from Habit Stats / Scores / Ranks) ---

    // --- P1-B10.0.7: Personal Growth, Gamification, Voice Journal & Markdown Export ---

    // --- EXECUTING Library, Immersive Reader & Applied Learning ---

    // --- P1-B10.2A Digital Diary & Stationery Actions ---

}

package `in`.evorez.executing.data.repository

import `in`.evorez.executing.ui.*
import androidx.room.withTransaction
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
import `in`.evorez.executing.data.db.ExecutingDatabase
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
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateHabitItem
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.entitlement.EntitlementManager
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.InboxEngine
import `in`.evorez.executing.domain.engine.LinkResolutionStrategy
import `in`.evorez.executing.domain.engine.LinkedTrackerEngine
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.SmartPasteParser
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardClaimVerificationOutcome
import `in`.evorez.executing.domain.engine.RewardClaimVerificationRequest
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.model.AccessTier
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

data class HabitMutationOutcome(
    val applied: Boolean,
    val previousLog: HabitLogEntity? = null,
    val newRecordedValue: Double = 0.0,
    val linkedTrackerId: Long? = null,
    val previousTrackerLog: TrackerLogEntity? = null,
    val previousSiblingHabitLogs: Map<Long, HabitLogEntity?> = emptyMap(),
    val blockReason: HabitScheduleEngine.CompletionDateBlockReason = HabitScheduleEngine.CompletionDateBlockReason.ALLOWED
)

data class TrackerMutationOutcome(
    val applied: Boolean,
    val trackerId: Long,
    val dateIso: String,
    val newTrackerValue: Double = 0.0,
    val previousTrackerLog: TrackerLogEntity? = null,
    val previousHabitLogs: Map<Long, HabitLogEntity?> = emptyMap(),
    val blockReason: HabitScheduleEngine.CompletionDateBlockReason = HabitScheduleEngine.CompletionDateBlockReason.ALLOWED
)

data class SmartPasteBulkSettings(
    val category: String = "General",
    val scheduleType: ScheduleType = ScheduleType.ONCE,
    val dateIso: String,
    val startTimeMinutes: Int? = null,
    val durationMinutes: Int = 30,
    val reminderMode: ReminderMode = ReminderMode.NONE,
    val reminderTimeMinutes: Int? = null,
    val isTopThree: Boolean = false
)

data class SmartPasteImportEntry(
    val title: String,
    val iconKey: String = "check"
)

sealed class SmartPasteBatchOutcome {
    data class Success(
        val insertedHabits: List<HabitEntity>,
        val savedTemplateId: Long? = null
    ) : SmartPasteBatchOutcome()

    data class LimitExceeded(
        val maxActiveTasks: Int,
        val currentActiveTasks: Int,
        val requestedCount: Int
    ) : SmartPasteBatchOutcome()

    data class TopThreeLimitExceeded(
        val maxTopThree: Int,
        val currentTopThree: Int,
        val requestedCount: Int
    ) : SmartPasteBatchOutcome()

    data class InvalidInput(val reason: String) : SmartPasteBatchOutcome()
}

data class SmartPasteUndoOutcome(
    val removedCount: Int,
    val protectedCount: Int
)

data class InboxConversionUndoSnapshot(
    val restoredInboxItems: List<InboxItemEntity> = emptyList(),
    val createdHabitIds: List<Long> = emptyList(),
    val createdJournalId: Long? = null,
    val previousJournalSnapshot: JournalEntryEntity? = null,
    val updatedPreviousInboxItems: List<InboxItemEntity> = emptyList()
)

data class TimetableImportOutcome(
    val batchId: Long,
    val entryIds: List<Long>
)

package `in`.evorez.executing.data.repository

import `in`.evorez.executing.ui.*
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType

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

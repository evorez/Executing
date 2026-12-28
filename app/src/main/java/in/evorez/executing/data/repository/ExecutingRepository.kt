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
    val entryIds: List<Long>,
    /** Same-weekday overlaps found after the save. Reported, never silently "fixed". */
    val conflicts: List<`in`.evorez.executing.domain.engine.TimetableConflict> = emptyList()
)

class ExecutingRepository(
    private val db: ExecutingDatabase,
    private val clock: ExecutingClock = SystemExecutingClock,
    private val fieldProtector: SelectiveFieldProtector = SelectiveFieldProtector()
) {

    private val habitDao = db.habitDao()
    private val habitLogDao = db.habitLogDao()
    private val routineDao = db.routineDao()
    private val goalDao = db.goalDao()
    private val taskDao = db.taskDao()
    private val plannerDao = db.plannerBlockDao()
    private val journalDao = db.journalDao()
    private val trackerDao = db.personalTrackerDao()
    private val focusDao = db.focusSessionDao()
    private val templateDao = db.customTemplateDao()
    private val reviewDao = db.reviewRecordDao()
    private val rewardDao = db.rewardDao()
    private val inboxDao = db.inboxDao()
    private val timetableDao = db.timetableDao()
    private val voiceJournalDao = db.voiceJournalDao()
    private val commitmentChallengeDao = db.commitmentChallengeDao()
    private val guidedProgramDao = db.guidedProgramDao()
    private val rewardLedgerDao = db.rewardLedgerDao()
    private val libraryDao = db.libraryDao()
    private val diaryDao = db.diaryDao()
    private val rewardTransactionMutex = Mutex()
    private val diaryDefaultNotebookMutex = Mutex()

    // --- Habits ---
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
        .map { list -> list.map(fieldProtector::unprotectHabit) }
        .flowOn(Dispatchers.Default)
    fun observeArchivedHabits(): Flow<List<HabitEntity>> = habitDao.observeArchivedHabits()
        .map { list -> list.map(fieldProtector::unprotectHabit) }
        .flowOn(Dispatchers.Default)
    fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAllHabits()
        .map { list -> list.map(fieldProtector::unprotectHabit) }
        .flowOn(Dispatchers.Default)
    suspend fun getAllHabits(): List<HabitEntity> = habitDao.getAllHabits()
        .map(fieldProtector::unprotectHabit)
    fun observeHabit(id: Long): Flow<HabitEntity?> = habitDao.observeHabit(id)
        .map { it?.let(fieldProtector::unprotectHabit) }
        .flowOn(Dispatchers.Default)
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForDate(dateIso)
        .map { list -> list.map(fieldProtector::unprotectHabitLog) }
        .flowOn(Dispatchers.Default)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForHabit(habitId)
        .map { list -> list.map(fieldProtector::unprotectHabitLog) }
        .flowOn(Dispatchers.Default)
    fun observeAllLogs(): Flow<List<HabitLogEntity>> = habitLogDao.observeAllLogs()
        .map { list -> list.map(fieldProtector::unprotectHabitLog) }
        .flowOn(Dispatchers.Default)

    suspend fun saveHabit(
        habit: HabitEntity,
        syncTrackerOnNewLinkDateIso: String? = null,
        waterCupSizeMl: Int = 250
    ): Long {
        val normalized = normalizeHabitForSave(habit)
        val savedId = if (normalized.id == 0L) {
            val nextOrder = habitDao.getActiveHabits().size
            insertHabitProtected(normalized.copy(sortOrder = nextOrder))
        } else {
            val existingRaw = habitDao.getHabit(normalized.id)
            val protectedHabit = fieldProtector.protectHabit(normalized, existingRaw = existingRaw)
            habitDao.update(protectedHabit)
            protectedHabit.id
        }
        val trackerId = normalized.linkedTrackerId
        if (normalized.id == 0L && trackerId != null && !syncTrackerOnNewLinkDateIso.isNullOrBlank()) {
            val savedHabit = habitDao.getHabit(savedId)
            val parsedDate = runCatching { LocalDate.parse(syncTrackerOnNewLinkDateIso) }.getOrNull()
            if (savedHabit != null && parsedDate != null &&
                LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(savedHabit, parsedDate) &&
                HabitScheduleEngine.checkCompletionEligibility(syncTrackerOnNewLinkDateIso, clock.today(), null).allowed
            ) {
                val tracker = trackerDao.getTracker(trackerId)
                val tLog = trackerDao.getLog(trackerId, syncTrackerOnNewLinkDateIso)
                if (tracker != null && tLog != null && tLog.value > 0.0) {
                    val hVal = LinkedTrackerEngine.trackerValueToHabitValue(tLog.value, tracker, savedHabit, waterCupSizeMl)
                    val state = HabitScheduleEngine.evaluateLogState(savedHabit, hVal)
                    if (state != HabitDayState.PENDING) {
                        habitLogDao.upsert(
                            HabitLogEntity(
                                habitId = savedHabit.id,
                                dateIso = syncTrackerOnNewLinkDateIso,
                                state = state,
                                recordedValue = hVal,
                                updatedAtMillis = clock.nowMillis()
                            )
                        )
                    }
                }
            }
        }
        return savedId
    }

    suspend fun saveHabitsAtomically(habits: List<HabitEntity>): List<Long> {
        if (habits.isEmpty()) return emptyList()
        return db.withTransaction {
            var nextOrder = habitDao.getActiveHabits().size
            habits.map { raw ->
                val normalized = normalizeHabitForSave(
                    raw.copy(id = 0L, sortOrder = nextOrder++)
                )
                insertHabitProtected(normalized)
            }
        }
    }

    companion object {
        fun normalizeHabitForSave(habit: HabitEntity): HabitEntity {
            val effectiveReminderTime = habit.reminderTimeMinutes ?: habit.startTimeMinutes
            return habit.copy(
                startTimeMinutes = habit.startTimeMinutes,
                reminderEnabled = habit.reminderMode != ReminderMode.NONE && effectiveReminderTime != null,
                reminderTimeMinutes = if (habit.reminderMode != ReminderMode.NONE) effectiveReminderTime else null,
                durationMinutes = habit.durationMinutes.coerceIn(5, 720)
            )
        }
    }

    suspend fun toggleHabitTopThree(habit: HabitEntity) {
        val existingRaw = if (habit.id != 0L) habitDao.getHabit(habit.id) else null
        val safeHabit = fieldProtector.protectHabit(
            habit.copy(isTopThree = !habit.isTopThree),
            existingRaw = existingRaw
        )
        habitDao.update(safeHabit)
    }

    suspend fun rolloverOnceTasks(taskIds: List<Long>, targetDateIso: String) {
        db.withTransaction {
            taskIds.forEach { id ->
                val h = habitDao.getHabit(id) ?: return@forEach
                if (h.scheduleType == ScheduleType.ONCE) {
                    habitDao.update(h.copy(startDateIso = targetDateIso))
                }
            }
        }
    }

    suspend fun duplicateHabit(habit: HabitEntity): Long {
        val nextOrder = habitDao.getActiveHabits().size
        return insertHabitProtected(
            habit.copy(
                id = 0,
                name = "${habit.name} (Copy)",
                sortOrder = nextOrder,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    private suspend fun insertHabitProtected(habit: HabitEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return habitDao.insert(habit)
        }
        return db.withTransaction {
            val newId = habitDao.insert(habit.copy(notes = "", description = "", commitmentText = ""))
            habitDao.update(fieldProtector.protectHabit(habit.copy(id = newId)))
            newId
        }
    }

    private suspend fun insertGoalProtected(goal: GoalEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return goalDao.insertGoal(goal)
        }
        val newId = goalDao.insertGoal(goal.copy(notes = "", description = ""))
        goalDao.updateGoal(fieldProtector.protectGoal(goal.copy(id = newId)))
        return newId
    }

    private suspend fun insertTaskProtected(task: TaskEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return taskDao.insert(task)
        }
        return db.withTransaction {
            val newId = taskDao.insert(task.copy(notes = ""))
            taskDao.update(fieldProtector.protectTask(task.copy(id = newId)))
            newId
        }
    }

    private suspend fun insertPlannerBlockProtected(block: PlannerBlockEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return plannerDao.insert(block)
        }
        return db.withTransaction {
            val newId = plannerDao.insert(block.copy(notes = ""))
            plannerDao.update(fieldProtector.protectPlannerBlock(block.copy(id = newId)))
            newId
        }
    }

    private suspend fun insertJournalProtected(entry: JournalEntryEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return journalDao.upsert(entry)
        }
        return db.withTransaction {
            val newId = journalDao.upsert(
                entry.copy(title = "", content = "", tagsCsv = "", promptUsed = null)
            )
            journalDao.upsert(fieldProtector.protectJournalEntry(entry.copy(id = newId)))
            newId
        }
    }

    suspend fun setHabitArchived(habitId: Long, archived: Boolean) = habitDao.setArchived(habitId, archived)

    suspend fun deleteHabit(habitId: Long) = habitDao.deleteById(habitId)

    suspend fun reorderHabits(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { idx, id -> habitDao.updateSortOrder(id, idx) }
        }
    }

    /**
     * Toggles a boolean/avoidance habit or logs an exact state, enforcing Today/Yesterday eligibility
     * at the repository layer and keeping any linked tracker + sibling habits in sync.
     * Returns [HabitMutationOutcome] with the previous log(s) for Undo.
     */
    suspend fun toggleHabitCompletionGuarded(
        habit: HabitEntity,
        dateIso: String,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        return db.withTransaction {
            val freshHabit = habitDao.getHabit(habit.id) ?: habit
            val existing = habitLogDao.getLog(freshHabit.id, dateIso)
            val isCurrentlyDone = existing?.state == HabitDayState.COMPLETED
            val nextState = if (isCurrentlyDone) HabitDayState.PENDING else HabitDayState.COMPLETED
            val effectiveTarget = HabitScheduleEngine.effectiveTargetValue(freshHabit)
            val nextValue = if (isCurrentlyDone) {
                0.0
            } else if (freshHabit.type == HabitType.NUMERICAL || freshHabit.type == HabitType.DURATION) {
                maxOf(existing?.recordedValue ?: 0.0, effectiveTarget)
            } else {
                effectiveTarget
            }
            if (nextState == HabitDayState.PENDING && existing?.note.isNullOrBlank()) {
                habitLogDao.deleteForHabitOnDate(freshHabit.id, dateIso)
            } else {
                habitLogDao.upsert(
                    fieldProtector.protectHabitLog(
                        HabitLogEntity(
                            id = existing?.id ?: 0,
                            habitId = freshHabit.id,
                            dateIso = dateIso,
                            state = nextState,
                            recordedValue = nextValue,
                            note = existing?.note.orEmpty(),
                            updatedAtMillis = clock.nowMillis()
                        ),
                        existingRaw = existing
                    )
                )
            }
            val (prevTrackerLog, prevSiblingLogs) = syncLinkedTrackerFromHabitInTx(
                habit = freshHabit,
                dateIso = dateIso,
                parsedDate = parsedDate,
                habitValue = nextValue,
                waterCupSizeMl = waterCupSizeMl
            )
            HabitMutationOutcome(
                applied = true,
                previousLog = existing,
                newRecordedValue = nextValue,
                linkedTrackerId = freshHabit.linkedTrackerId,
                previousTrackerLog = prevTrackerLog,
                previousSiblingHabitLogs = prevSiblingLogs
            )
        }
    }

    suspend fun toggleHabitCompletion(
        habit: HabitEntity,
        dateIso: String
    ): HabitLogEntity? = toggleHabitCompletionGuarded(habit, dateIso).previousLog

    suspend fun incrementHabitValueGuarded(
        habitId: Long,
        dateIso: String,
        delta: Double,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val safeDelta = if (delta.isFinite()) delta else 0.0
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        return db.withTransaction {
            val habit = habitDao.getHabit(habitId)
                ?: return@withTransaction HabitMutationOutcome(applied = false)
            val existing = habitLogDao.getLog(habit.id, dateIso)
            val nextValue = LinkedTrackerEngine.roundClean(((existing?.recordedValue ?: 0.0) + safeDelta).coerceAtLeast(0.0))
            logHabitValueInTx(
                habit = habit,
                dateIso = dateIso,
                parsedDate = parsedDate,
                sanitized = nextValue,
                note = "",
                existing = existing,
                waterCupSizeMl = waterCupSizeMl
            )
        }
    }

    suspend fun logHabitValueGuarded(
        habit: HabitEntity,
        dateIso: String,
        value: Double,
        note: String = "",
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250,
        allowClearNote: Boolean = false
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val sanitized = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        return db.withTransaction {
            val freshHabit = habitDao.getHabit(habit.id) ?: habit
            val existing = habitLogDao.getLog(freshHabit.id, dateIso)
            logHabitValueInTx(
                habit = freshHabit,
                dateIso = dateIso,
                parsedDate = parsedDate,
                sanitized = sanitized,
                note = note,
                existing = existing,
                waterCupSizeMl = waterCupSizeMl,
                allowClearNote = allowClearNote
            )
        }
    }

    private suspend fun logHabitValueInTx(
        habit: HabitEntity,
        dateIso: String,
        parsedDate: LocalDate?,
        sanitized: Double,
        note: String,
        existing: HabitLogEntity?,
        waterCupSizeMl: Int,
        allowClearNote: Boolean = false
    ): HabitMutationOutcome {
        val state = HabitScheduleEngine.evaluateLogState(habit, sanitized)
        val effectiveNoteBlank = if (allowClearNote) note.isBlank() else (note.isBlank() && existing?.note.isNullOrBlank())
        if (state == HabitDayState.PENDING && effectiveNoteBlank) {
            habitLogDao.deleteForHabitOnDate(habit.id, dateIso)
        } else {
            val rawNote = when {
                note.isNotBlank() -> note
                allowClearNote -> ""
                else -> existing?.note.orEmpty()
            }
            habitLogDao.upsert(
                fieldProtector.protectHabitLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = sanitized,
                        note = rawNote,
                        updatedAtMillis = clock.nowMillis()
                    ),
                    existingRaw = if (!allowClearNote && note.isBlank()) existing else null
                )
            )
        }

        val (prevTrackerLog, prevSiblingLogs) = syncLinkedTrackerFromHabitInTx(
            habit = habit,
            dateIso = dateIso,
            parsedDate = parsedDate,
            habitValue = sanitized,
            waterCupSizeMl = waterCupSizeMl
        )

        return HabitMutationOutcome(
            applied = true,
            previousLog = existing,
            newRecordedValue = sanitized,
            linkedTrackerId = habit.linkedTrackerId,
            previousTrackerLog = prevTrackerLog,
            previousSiblingHabitLogs = prevSiblingLogs
        )
    }

    private suspend fun syncLinkedTrackerFromHabitInTx(
        habit: HabitEntity,
        dateIso: String,
        parsedDate: LocalDate?,
        habitValue: Double,
        waterCupSizeMl: Int
    ): Pair<TrackerLogEntity?, Map<Long, HabitLogEntity?>> {
        val trackerId = habit.linkedTrackerId ?: return null to emptyMap()
        val tracker = trackerDao.getTracker(trackerId) ?: return null to emptyMap()
        val prevTrackerLog = trackerDao.getLog(tracker.id, dateIso)
        val trackerValue = LinkedTrackerEngine.habitValueToTrackerValue(
            habitValue = habitValue,
            habit = habit,
            tracker = tracker,
            waterCupSizeMl = waterCupSizeMl
        )
        if (trackerValue <= 0.0 && prevTrackerLog?.note.isNullOrBlank()) {
            trackerDao.deleteLog(tracker.id, dateIso)
        } else {
            trackerDao.upsertLog(
                TrackerLogEntity(
                    id = prevTrackerLog?.id ?: 0,
                    trackerId = tracker.id,
                    dateIso = dateIso,
                    value = trackerValue,
                    note = prevTrackerLog?.note.orEmpty(),
                    updatedAtMillis = clock.nowMillis()
                )
            )
        }
        val prevSiblingLogs = linkedMapOf<Long, HabitLogEntity?>()
        if (parsedDate != null) {
            habitDao.getHabitsLinkedToTracker(tracker.id)
                .filter { it.id != habit.id && LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(it, parsedDate) }
                .forEach { sibling ->
                    val sibExisting = habitLogDao.getLog(sibling.id, dateIso)
                    prevSiblingLogs[sibling.id] = sibExisting
                    val sibVal = LinkedTrackerEngine.trackerValueToHabitValue(trackerValue, tracker, sibling, waterCupSizeMl)
                    val sibState = HabitScheduleEngine.evaluateLogState(sibling, sibVal)
                    if (sibState == HabitDayState.PENDING && sibExisting?.note.isNullOrBlank()) {
                        habitLogDao.deleteForHabitOnDate(sibling.id, dateIso)
                    } else {
                        habitLogDao.upsert(
                            HabitLogEntity(
                                id = sibExisting?.id ?: 0,
                                habitId = sibling.id,
                                dateIso = dateIso,
                                state = sibState,
                                recordedValue = sibVal,
                                note = sibExisting?.note.orEmpty(),
                                updatedAtMillis = clock.nowMillis()
                            )
                        )
                    }
                }
        }
        return prevTrackerLog to prevSiblingLogs
    }

    suspend fun logHabitValue(
        habit: HabitEntity,
        dateIso: String,
        value: Double,
        note: String = ""
    ): HabitLogEntity? = logHabitValueGuarded(habit, dateIso, value, note).previousLog

    suspend fun setHabitExplicitStateGuarded(
        habitId: Long,
        dateIso: String,
        state: HabitDayState,
        value: Double = 0.0,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val sanitized = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        return db.withTransaction {
            val habit = habitDao.getHabit(habitId)
            val existing = habitLogDao.getLog(habitId, dateIso)
            if (state == HabitDayState.PENDING && existing?.note.isNullOrBlank()) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habitId,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = if (state == HabitDayState.PENDING) 0.0 else sanitized,
                        note = existing?.note.orEmpty(),
                        updatedAtMillis = clock.nowMillis()
                    )
                )
            }
            var prevTrackerLog: TrackerLogEntity? = null
            var prevSiblingLogs: Map<Long, HabitLogEntity?> = emptyMap()
            if (habit != null && habit.linkedTrackerId != null &&
                (state == HabitDayState.COMPLETED || state == HabitDayState.PENDING)
            ) {
                val syncedVal = if (state == HabitDayState.PENDING) 0.0 else sanitized
                val synced = syncLinkedTrackerFromHabitInTx(
                    habit = habit,
                    dateIso = dateIso,
                    parsedDate = parsedDate,
                    habitValue = syncedVal,
                    waterCupSizeMl = waterCupSizeMl
                )
                prevTrackerLog = synced.first
                prevSiblingLogs = synced.second
            }
            HabitMutationOutcome(
                applied = true,
                previousLog = existing,
                newRecordedValue = if (state == HabitDayState.PENDING) 0.0 else sanitized,
                linkedTrackerId = habit?.linkedTrackerId,
                previousTrackerLog = prevTrackerLog,
                previousSiblingHabitLogs = prevSiblingLogs
            )
        }
    }

    suspend fun setHabitExplicitState(
        habitId: Long,
        dateIso: String,
        state: HabitDayState,
        value: Double = 0.0
    ): HabitLogEntity? = setHabitExplicitStateGuarded(habitId, dateIso, state, value).previousLog

    suspend fun restoreHabitLog(
        habitId: Long,
        dateIso: String,
        previous: HabitLogEntity?,
        highestObservedDate: LocalDate? = null,
        linkedTrackerId: Long? = null,
        previousTrackerLog: TrackerLogEntity? = null,
        previousSiblingHabitLogs: Map<Long, HabitLogEntity?> = emptyMap(),
        expectedRecordedValue: Double? = null
    ): Boolean {
        if (!HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed) {
            return false
        }
        return db.withTransaction {
            if (expectedRecordedValue != null) {
                val currentVal = habitLogDao.getLog(habitId, dateIso)?.recordedValue ?: 0.0
                if (kotlin.math.abs(currentVal - expectedRecordedValue) > 0.001) {
                    return@withTransaction false
                }
            }
            if (previous == null) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(previous)
            }
            if (linkedTrackerId != null) {
                if (previousTrackerLog == null) {
                    trackerDao.deleteLog(linkedTrackerId, dateIso)
                } else {
                    trackerDao.upsertLog(previousTrackerLog)
                }
            }
            previousSiblingHabitLogs.forEach { (sibId, prevSib) ->
                if (prevSib == null) {
                    habitLogDao.deleteForHabitOnDate(sibId, dateIso)
                } else {
                    habitLogDao.upsert(prevSib)
                }
            }
            true
        }
    }

    suspend fun addFocusProgressToHabit(
        habitId: Long,
        dateIso: String,
        minutesCompleted: Int,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): Boolean {
        if (minutesCompleted <= 0) return false
        if (!HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed) {
            return false
        }
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
        db.withTransaction {
            val habit = habitDao.getHabit(habitId) ?: return@withTransaction
            val existing = habitLogDao.getLog(habitId, dateIso)
            when (habit.type) {
                HabitType.DURATION -> {
                    val total = (existing?.recordedValue ?: 0.0) + minutesCompleted.toDouble()
                    val nextState = HabitScheduleEngine.evaluateLogState(habit, total)
                    habitLogDao.upsert(
                        HabitLogEntity(
                            id = existing?.id ?: 0,
                            habitId = habit.id,
                            dateIso = dateIso,
                            state = nextState,
                            recordedValue = total,
                            note = existing?.note.orEmpty(),
                            updatedAtMillis = clock.nowMillis()
                        )
                    )
                    val trackerId = habit.linkedTrackerId
                    if (trackerId != null && (parsedDate == null || LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(habit, parsedDate))) {
                        val tracker = trackerDao.getTracker(trackerId)
                        if (tracker != null) {
                            val prevT = trackerDao.getLog(tracker.id, dateIso)
                            val trackerVal = LinkedTrackerEngine.habitValueToTrackerValue(total, habit, tracker, waterCupSizeMl)
                            trackerDao.upsertLog(
                                TrackerLogEntity(
                                    id = prevT?.id ?: 0,
                                    trackerId = tracker.id,
                                    dateIso = dateIso,
                                    value = trackerVal,
                                    note = prevT?.note.orEmpty(),
                                    updatedAtMillis = clock.nowMillis()
                                )
                            )
                        }
                    }
                }
                HabitType.BOOLEAN -> {
                    habitLogDao.upsert(
                        HabitLogEntity(
                            id = existing?.id ?: 0,
                            habitId = habit.id,
                            dateIso = dateIso,
                            state = HabitDayState.COMPLETED,
                            recordedValue = 1.0,
                            note = existing?.note.orEmpty(),
                            updatedAtMillis = clock.nowMillis()
                        )
                    )
                }
                HabitType.NUMERICAL, HabitType.AVOIDANCE -> Unit
            }
        }
        return true
    }

    /**
     * Records a Focus session once (idempotent by startedAtMillis + phase) and credits any linked
     * habit exclusively on WORK sessions (never on breaks).
     */
    suspend fun recordFocusSessionAndCreditHabitOnce(
        session: FocusSessionEntity,
        updateLinkedHabit: Boolean,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): Boolean {
        return db.withTransaction {
            val alreadyRecorded = focusDao.countByStartAndPhase(session.startedAtMillis, session.phase) > 0
            if (alreadyRecorded) {
                return@withTransaction false
            }
            focusDao.insert(session)
            val hid = session.linkedHabitId
            if (updateLinkedHabit &&
                hid != null &&
                hid > 0L &&
                session.phase == FocusSessionPhase.WORK &&
                HabitScheduleEngine.checkCompletionEligibility(session.dateIso, clock.today(), highestObservedDate).allowed
            ) {
                val mins = if (session.completed) {
                    (session.elapsedSeconds / 60).coerceAtLeast(1)
                } else {
                    (session.elapsedSeconds / 60).coerceAtLeast(0)
                }
                val habit = habitDao.getHabit(hid)
                if (habit != null) {
                    val existing = habitLogDao.getLog(hid, session.dateIso)
                    val parsedDate = runCatching { LocalDate.parse(session.dateIso) }.getOrNull()
                    when (habit.type) {
                        HabitType.DURATION -> if (mins > 0) {
                            val total = (existing?.recordedValue ?: 0.0) + mins.toDouble()
                            val nextState = HabitScheduleEngine.evaluateLogState(habit, total)
                            habitLogDao.upsert(
                                HabitLogEntity(
                                    id = existing?.id ?: 0,
                                    habitId = habit.id,
                                    dateIso = session.dateIso,
                                    state = nextState,
                                    recordedValue = total,
                                    note = existing?.note.orEmpty(),
                                    updatedAtMillis = clock.nowMillis()
                                )
                            )
                            val trackerId = habit.linkedTrackerId
                            if (trackerId != null && (parsedDate == null || LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(habit, parsedDate))) {
                                val tracker = trackerDao.getTracker(trackerId)
                                if (tracker != null) {
                                    val prevT = trackerDao.getLog(tracker.id, session.dateIso)
                                    val trackerVal = LinkedTrackerEngine.habitValueToTrackerValue(total, habit, tracker, waterCupSizeMl)
                                    trackerDao.upsertLog(
                                        TrackerLogEntity(
                                            id = prevT?.id ?: 0,
                                            trackerId = tracker.id,
                                            dateIso = session.dateIso,
                                            value = trackerVal,
                                            note = prevT?.note.orEmpty(),
                                            updatedAtMillis = clock.nowMillis()
                                        )
                                    )
                                }
                            }
                        }
                        HabitType.BOOLEAN -> if (session.completed) {
                            habitLogDao.upsert(
                                HabitLogEntity(
                                    id = existing?.id ?: 0,
                                    habitId = habit.id,
                                    dateIso = session.dateIso,
                                    state = HabitDayState.COMPLETED,
                                    recordedValue = 1.0,
                                    note = existing?.note.orEmpty(),
                                    updatedAtMillis = clock.nowMillis()
                                )
                            )
                        }
                        HabitType.NUMERICAL, HabitType.AVOIDANCE -> Unit
                    }
                }
            }
            true
        }
    }

    // --- Routines ---
    fun observeRoutines(): Flow<List<RoutineWithHabits>> = routineDao.observeRoutinesWithHabits()
    fun observeRoutineCrossRefs(): Flow<List<RoutineHabitCrossRef>> = routineDao.observeCrossRefs()

    suspend fun saveRoutine(routine: RoutineEntity, habitIds: List<Long>): Long {
        return db.withTransaction {
            val id = if (routine.id == 0L) routineDao.insertRoutine(routine) else {
                routineDao.updateRoutine(routine)
                routine.id
            }
            routineDao.replaceRoutineHabits(id, habitIds)
            id
        }
    }

    suspend fun saveRoutineWithSteps(routine: RoutineEntity, steps: List<RoutineHabitCrossRef>): Long {
        return db.withTransaction {
            val id = if (routine.id == 0L) routineDao.insertRoutine(routine) else {
                routineDao.updateRoutine(routine)
                routine.id
            }
            routineDao.replaceRoutineSteps(id, steps)
            id
        }
    }

    suspend fun deleteRoutine(routineId: Long) = routineDao.deleteRoutine(routineId)

    // --- Goals & Milestones ---
    fun observeActiveGoals(): Flow<List<GoalWithMilestones>> = goalDao.observeActiveGoalsWithMilestones()
        .map { list -> list.map { it.copy(goal = fieldProtector.unprotectGoal(it.goal)) } }
        .flowOn(Dispatchers.Default)
    fun observeGoal(id: Long): Flow<GoalWithMilestones?> = goalDao.observeGoalWithMilestones(id)
        .map { gm -> gm?.copy(goal = fieldProtector.unprotectGoal(gm.goal)) }
        .flowOn(Dispatchers.Default)

    suspend fun saveGoal(goal: GoalEntity, milestoneTitles: List<String>? = null): Long {
        return db.withTransaction {
            val gid = if (goal.id == 0L) {
                insertGoalProtected(goal)
            } else {
                val existingRaw = goalDao.getGoal(goal.id)
                val protectedGoal = fieldProtector.protectGoal(goal, existingRaw = existingRaw)
                goalDao.updateGoal(protectedGoal)
                protectedGoal.id
            }
            if (milestoneTitles != null && goal.id == 0L) {
                val items = milestoneTitles.filter { it.isNotBlank() }.mapIndexed { idx, t ->
                    MilestoneEntity(goalId = gid, title = t.trim(), sortOrder = idx)
                }
                if (items.isNotEmpty()) goalDao.insertMilestones(items)
            }
            gid
        }
    }

    suspend fun addMilestone(goalId: Long, title: String) {
        if (title.isBlank()) return
        goalDao.insertMilestone(MilestoneEntity(goalId = goalId, title = title.trim()))
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        goalDao.updateMilestone(milestone.copy(isCompleted = !milestone.isCompleted))
    }

    suspend fun deleteMilestone(id: Long) = goalDao.deleteMilestone(id)
    suspend fun deleteGoal(id: Long) = goalDao.deleteGoal(id)

    // --- Tasks & Top 3 Priorities ---
    fun observeTasksForDate(dateIso: String): Flow<List<TaskEntity>> = taskDao.observeTasksForDate(dateIso)
        .map { list -> list.map(fieldProtector::unprotectTask) }
        .flowOn(Dispatchers.Default)
    fun observeUnfinishedPastTasks(todayIso: String): Flow<List<TaskEntity>> = taskDao.observeUnfinishedPastTasks(todayIso)
        .map { list -> list.map(fieldProtector::unprotectTask) }
        .flowOn(Dispatchers.Default)
    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()
        .map { list -> list.map(fieldProtector::unprotectTask) }
        .flowOn(Dispatchers.Default)

    suspend fun saveTask(task: TaskEntity, highestObservedDate: LocalDate? = null): Long {
        val existing = if (task.id != 0L) taskDao.getTask(task.id) else null
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = task.dateIso,
            today = clock.today(),
            highestObservedDate = highestObservedDate
        )
        val guardedTask = if (
            task.isCompleted &&
            (existing == null || !existing.isCompleted || existing.dateIso != task.dateIso) &&
            !eligibility.allowed
        ) {
            task.copy(
                isCompleted = existing?.isCompleted ?: false,
                completedAtMillis = existing?.completedAtMillis
            )
        } else {
            task
        }
        return if (guardedTask.id == 0L) {
            insertTaskProtected(guardedTask)
        } else {
            taskDao.update(fieldProtector.protectTask(guardedTask, existingRaw = existing))
            guardedTask.id
        }
    }

    suspend fun getTask(id: Long): TaskEntity? = taskDao.getTask(id)?.let { fieldProtector.unprotectTask(it) }

    suspend fun toggleTaskGuarded(
        task: TaskEntity,
        highestObservedDate: LocalDate? = null
    ): HabitScheduleEngine.CompletionEligibility {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = task.dateIso,
            today = clock.today(),
            highestObservedDate = highestObservedDate
        )
        if (!eligibility.allowed) return eligibility
        val existingRaw = if (task.id != 0L) taskDao.getTask(task.id) else null
        val next = !task.isCompleted
        val safeTask = fieldProtector.protectTask(
            task.copy(
                isCompleted = next,
                completedAtMillis = if (next) clock.nowMillis() else null
            ),
            existingRaw = existingRaw
        )
        taskDao.update(safeTask)
        return eligibility
    }

    suspend fun toggleTask(task: TaskEntity): Boolean =
        toggleTaskGuarded(task).allowed

    suspend fun deleteTask(taskId: Long) = taskDao.delete(taskId)

    /**
     * Explicit user-confirmed rollover: moves selected past unfinished tasks to targetDateIso.
     */
    suspend fun rolloverTasks(taskIds: List<Long>, targetDateIso: String) {
        db.withTransaction {
            val all = taskDao.getAllTasks().associateBy { it.id }
            taskIds.forEach { id ->
                val t = all[id] ?: return@forEach
                taskDao.update(t.copy(dateIso = targetDateIso))
            }
        }
    }

    // --- Planner Blocks ---
    fun observeBlocksForDate(dateIso: String): Flow<List<PlannerBlockEntity>> = plannerDao.observeBlocksForDate(dateIso)
        .map { list -> list.map(fieldProtector::unprotectPlannerBlock) }
        .flowOn(Dispatchers.Default)
    fun observeBlocksBetween(startIso: String, endIso: String): Flow<List<PlannerBlockEntity>> =
        plannerDao.observeBlocksBetween(startIso, endIso)
            .map { list -> list.map(fieldProtector::unprotectPlannerBlock) }
            .flowOn(Dispatchers.Default)
    fun observeAllBlocks(): Flow<List<PlannerBlockEntity>> = plannerDao.observeAllBlocks()
        .map { list -> list.map(fieldProtector::unprotectPlannerBlock) }
        .flowOn(Dispatchers.Default)

    suspend fun savePlannerBlock(
        block: PlannerBlockEntity,
        highestObservedDate: LocalDate? = null
    ): Long {
        val existing = if (block.id != 0L) plannerDao.getBlock(block.id) else null
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = block.dateIso,
            today = clock.today(),
            highestObservedDate = highestObservedDate
        )
        val guardedBlock = if (
            block.isCompleted &&
            (existing == null || !existing.isCompleted || existing.dateIso != block.dateIso) &&
            !eligibility.allowed
        ) {
            block.copy(isCompleted = existing?.isCompleted ?: false)
        } else {
            block
        }
        return if (guardedBlock.id == 0L) {
            insertPlannerBlockProtected(guardedBlock)
        } else {
            plannerDao.update(fieldProtector.protectPlannerBlock(guardedBlock, existingRaw = existing))
            guardedBlock.id
        }
    }
    suspend fun getPlannerBlock(id: Long): PlannerBlockEntity? =
        plannerDao.getBlock(id)?.let(fieldProtector::unprotectPlannerBlock)

    suspend fun deletePlannerBlock(id: Long) = plannerDao.delete(id)

    suspend fun togglePlannerBlockGuarded(
        block: PlannerBlockEntity,
        highestObservedDate: LocalDate? = null
    ): HabitScheduleEngine.CompletionEligibility {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(
            dateIso = block.dateIso,
            today = clock.today(),
            highestObservedDate = highestObservedDate
        )
        if (!eligibility.allowed) return eligibility
        val existingRaw = if (block.id != 0L) plannerDao.getBlock(block.id) else null
        plannerDao.update(
            fieldProtector.protectPlannerBlock(
                block.copy(isCompleted = !block.isCompleted),
                existingRaw = existingRaw
            )
        )
        return eligibility
    }

    suspend fun togglePlannerBlock(block: PlannerBlockEntity): Boolean =
        togglePlannerBlockGuarded(block).allowed

    /**
     * Explicit Day Closing rollover: moves only user-selected unfinished ONCE habits and Tasks
     * to [targetDateIso]. Preserves distinct items sharing identical titles, never auto-transfers,
     * and never marks future items complete.
     */
    suspend fun rolloverDayClosingSelection(
        onceHabitIds: List<Long>,
        taskIds: List<Long>,
        targetDateIso: String
    ) {
        val targetDate = runCatching { LocalDate.parse(targetDateIso) }.getOrNull() ?: return
        val today = clock.today()
        if (targetDate.isBefore(today)) return
        val todayIso = today.toString()
        db.withTransaction {
            onceHabitIds.distinct().forEach { hid ->
                val h = habitDao.getHabit(hid) ?: return@forEach
                if (!h.isArchived &&
                    h.scheduleType == ScheduleType.ONCE &&
                    h.startDateIso <= todayIso &&
                    h.startDateIso < targetDateIso
                ) {
                    habitDao.update(h.copy(startDateIso = targetDateIso))
                }
            }
            if (taskIds.isNotEmpty()) {
                val allTasksById = taskDao.getAllTasks().associateBy { it.id }
                taskIds.distinct().forEach { tid ->
                    val t = allTasksById[tid] ?: return@forEach
                    if (!t.isCompleted &&
                        t.dateIso <= todayIso &&
                        t.dateIso < targetDateIso
                    ) {
                        taskDao.update(t.copy(dateIso = targetDateIso))
                    }
                }
            }
        }
    }

    /**
     * Saves tomorrow's Top 3 priorities without silently overwriting existing priorities.
     * - When [replaceExisting] is false, preserves all existing Top-3 tasks on [tomorrowIso]
     *   and appends non-duplicate [titles] up to 3 total.
     * - When [replaceExisting] is true (explicit user edits in Day Closing), preserves existing
     *   task metadata for matching titles and updates priority order cleanly.
     */
    suspend fun saveTomorrowTopThree(
        tomorrowIso: String,
        titles: List<String>,
        replaceExisting: Boolean = false
    ) {
        val cleaned = titles.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(3)
        db.withTransaction {
            val existing = taskDao.getAllTasks()
                .filter { it.dateIso == tomorrowIso && it.isTopThree }
                .sortedWith(compareBy<TaskEntity> { it.priorityOrder }.thenBy { it.id })

            if (!replaceExisting) {
                val existingNorm = existing.map { it.title.trim().lowercase() }.toMutableSet()
                var nextOrder = (existing.maxOfOrNull { it.priorityOrder } ?: -1) + 1
                var count = existing.size
                cleaned.forEach { title ->
                    if (count < 3 && existingNorm.add(title.lowercase())) {
                        taskDao.insert(
                            TaskEntity(
                                title = title,
                                dateIso = tomorrowIso,
                                isTopThree = true,
                                priorityOrder = nextOrder++,
                                isCompleted = false
                            )
                        )
                        count++
                    }
                }
                return@withTransaction
            }

            val existingByNorm = existing.associateBy { it.title.trim().lowercase() }
            val desiredNorms = cleaned.map { it.lowercase() }.toSet()
            existing.filter { it.title.trim().lowercase() !in desiredNorms }
                .forEach { taskDao.delete(it.id) }

            cleaned.forEachIndexed { idx, title ->
                val match = existingByNorm[title.lowercase()]
                if (match != null) {
                    taskDao.update(match.copy(title = title, priorityOrder = idx))
                } else {
                    taskDao.insert(
                        TaskEntity(
                            title = title,
                            dateIso = tomorrowIso,
                            isTopThree = true,
                            priorityOrder = idx,
                            isCompleted = false
                        )
                    )
                }
            }
        }
    }

    // --- Journal & Daily Debrief ---
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>> = journalDao.observeAllEntries()
        .map { list -> list.map(fieldProtector::unprotectJournalEntry) }
        .flowOn(Dispatchers.Default)
    fun observeJournalForDate(dateIso: String): Flow<List<JournalEntryEntity>> = journalDao.observeEntriesForDate(dateIso)
        .map { list -> list.map(fieldProtector::unprotectJournalEntry) }
        .flowOn(Dispatchers.Default)

    suspend fun saveJournalEntry(entry: JournalEntryEntity): Long {
        val updated = entry.copy(updatedAtMillis = System.currentTimeMillis())
        return if (updated.id == 0L) {
            insertJournalProtected(updated)
        } else {
            val existingRaw = journalDao.getEntry(updated.id)
            journalDao.upsert(fieldProtector.protectJournalEntry(updated, existingRaw = existingRaw))
        }
    }

    suspend fun saveDailyDebrief(
        dateIso: String,
        wentWell: String,
        struggled: String,
        learned: String,
        improveTomorrow: String,
        moodLevel: Int?
    ): Long {
        val body = buildString {
            if (wentWell.isNotBlank()) appendLine("What went well:\n$wentWell\n")
            if (struggled.isNotBlank()) appendLine("What I struggled with:\n$struggled\n")
            if (learned.isNotBlank()) appendLine("What I learned:\n$learned\n")
            if (improveTomorrow.isNotBlank()) appendLine("What I will improve tomorrow:\n$improveTomorrow")
        }.trim()
        val existing = journalDao.getDebriefForDate(dateIso)
        val rawEntry = JournalEntryEntity(
            id = existing?.id ?: 0,
            dateIso = dateIso,
            title = "Daily Debrief · $dateIso",
            content = body,
            style = JournalStyle.DAILY_REFLECTION,
            tagsCsv = "debrief",
            moodLevel = moodLevel,
            isDailyDebrief = true,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis()
        )
        return if (rawEntry.id == 0L) {
            insertJournalProtected(rawEntry)
        } else {
            journalDao.upsert(fieldProtector.protectJournalEntry(rawEntry, existingRaw = existing))
        }
    }

    suspend fun deleteJournalEntry(id: Long) = journalDao.delete(id)

    // --- Trackers ---
    fun observeAllTrackers(): Flow<List<PersonalTrackerEntity>> = trackerDao.observeAllTrackers()
    fun observeEnabledTrackers(): Flow<List<PersonalTrackerEntity>> = trackerDao.observeEnabledTrackers()
    fun observeTrackerLogsForDate(dateIso: String): Flow<List<TrackerLogEntity>> = trackerDao.observeLogsForDate(dateIso)
        .map { list -> list.map(fieldProtector::unprotectTrackerLog) }
        .flowOn(Dispatchers.Default)
    fun observeAllTrackerLogs(): Flow<List<TrackerLogEntity>> = trackerDao.observeAllTrackerLogs()
        .map { list -> list.map(fieldProtector::unprotectTrackerLog) }
        .flowOn(Dispatchers.Default)

    suspend fun setTrackerEnabled(tracker: PersonalTrackerEntity, enabled: Boolean) {
        trackerDao.updateTracker(tracker.copy(isEnabled = enabled))
    }

    suspend fun saveCustomTracker(tracker: PersonalTrackerEntity): Long = trackerDao.upsertTracker(tracker)
    suspend fun deleteCustomTracker(id: Long) = trackerDao.deleteCustomTracker(id)

    suspend fun logTrackerValue(
        trackerId: Long,
        dateIso: String,
        value: Double,
        note: String = "",
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ) {
        logTrackerValueWithLinkedHabits(
            trackerId = trackerId,
            dateIso = dateIso,
            value = value,
            note = note,
            highestObservedDate = highestObservedDate,
            waterCupSizeMl = waterCupSizeMl
        )
    }

    suspend fun incrementTrackerValueWithLinkedHabits(
        trackerId: Long,
        dateIso: String,
        delta: Double,
        clampToScale: Boolean = true,
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): TrackerMutationOutcome {
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            ?: return TrackerMutationOutcome(
                applied = false,
                trackerId = trackerId,
                dateIso = dateIso,
                blockReason = HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT
            )
        if (parsedDate.isAfter(clock.today())) {
            return TrackerMutationOutcome(
                applied = false,
                trackerId = trackerId,
                dateIso = dateIso,
                blockReason = HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE
            )
        }
        val safeDelta = if (delta.isFinite()) delta else 0.0
        return db.withTransaction {
            val tracker = trackerDao.getTracker(trackerId)
                ?: return@withTransaction TrackerMutationOutcome(
                    applied = false,
                    trackerId = trackerId,
                    dateIso = dateIso
                )
            val prevTrackerLog = trackerDao.getLog(trackerId, dateIso)
            val baseVal = prevTrackerLog?.value ?: tracker.minScale
            val rawNext = LinkedTrackerEngine.roundClean(baseVal + safeDelta)
            val nextVal = if (clampToScale) {
                rawNext.coerceIn(tracker.minScale.coerceAtLeast(0.0), tracker.maxScale.coerceAtLeast(tracker.minScale))
            } else {
                rawNext.coerceAtLeast(0.0)
            }
            logTrackerValueInTx(
                tracker = tracker,
                dateIso = dateIso,
                parsedDate = parsedDate,
                clampedValue = nextVal,
                note = "",
                prevTrackerLog = prevTrackerLog,
                highestObservedDate = highestObservedDate,
                waterCupSizeMl = waterCupSizeMl
            )
        }
    }

    suspend fun logTrackerValueWithLinkedHabits(
        trackerId: Long,
        dateIso: String,
        value: Double,
        note: String = "",
        highestObservedDate: LocalDate? = null,
        waterCupSizeMl: Int = 250
    ): TrackerMutationOutcome {
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            ?: return TrackerMutationOutcome(
                applied = false,
                trackerId = trackerId,
                dateIso = dateIso,
                blockReason = HabitScheduleEngine.CompletionDateBlockReason.INVALID_DATE_FORMAT
            )
        if (parsedDate.isAfter(clock.today())) {
            return TrackerMutationOutcome(
                applied = false,
                trackerId = trackerId,
                dateIso = dateIso,
                blockReason = HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE
            )
        }
        val sanitized = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0

        return db.withTransaction {
            val tracker = trackerDao.getTracker(trackerId)
                ?: return@withTransaction TrackerMutationOutcome(
                    applied = false,
                    trackerId = trackerId,
                    dateIso = dateIso
                )
            val prevTrackerLog = trackerDao.getLog(trackerId, dateIso)
            val clampedValue = sanitized.coerceIn(0.0, tracker.maxScale.coerceAtLeast(sanitized))
            logTrackerValueInTx(
                tracker = tracker,
                dateIso = dateIso,
                parsedDate = parsedDate,
                clampedValue = clampedValue,
                note = note,
                prevTrackerLog = prevTrackerLog,
                highestObservedDate = highestObservedDate,
                waterCupSizeMl = waterCupSizeMl
            )
        }
    }

    private suspend fun logTrackerValueInTx(
        tracker: PersonalTrackerEntity,
        dateIso: String,
        parsedDate: LocalDate,
        clampedValue: Double,
        note: String,
        prevTrackerLog: TrackerLogEntity?,
        highestObservedDate: LocalDate?,
        waterCupSizeMl: Int
    ): TrackerMutationOutcome {
        if (clampedValue <= 0.0 && note.isBlank() && prevTrackerLog?.note.isNullOrBlank()) {
            trackerDao.deleteLog(tracker.id, dateIso)
        } else {
            val rawNote = if (note.isNotBlank()) note else prevTrackerLog?.note.orEmpty()
            trackerDao.upsertLog(
                fieldProtector.protectTrackerLog(
                    TrackerLogEntity(
                        id = prevTrackerLog?.id ?: 0,
                        trackerId = tracker.id,
                        dateIso = dateIso,
                        value = clampedValue,
                        note = rawNote,
                        updatedAtMillis = clock.nowMillis()
                    ),
                    existingRaw = if (note.isBlank()) prevTrackerLog else null
                )
            )
        }

        val prevHabitLogs = linkedMapOf<Long, HabitLogEntity?>()
        val canSyncHabitLogs = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed
        if (canSyncHabitLogs) {
            habitDao.getHabitsLinkedToTracker(tracker.id).forEach { linkedHabit ->
                // Rest-day rule: never fabricate a habit completion on a non-scheduled / rest day
                if (LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(linkedHabit, parsedDate)) {
                    val existingHLog = habitLogDao.getLog(linkedHabit.id, dateIso)
                    prevHabitLogs[linkedHabit.id] = existingHLog
                    val habitVal = LinkedTrackerEngine.trackerValueToHabitValue(
                        trackerValue = clampedValue,
                        tracker = tracker,
                        habit = linkedHabit,
                        waterCupSizeMl = waterCupSizeMl
                    )
                    val nextState = HabitScheduleEngine.evaluateLogState(linkedHabit, habitVal)
                    if (nextState == HabitDayState.PENDING && existingHLog?.note.isNullOrBlank()) {
                        habitLogDao.deleteForHabitOnDate(linkedHabit.id, dateIso)
                    } else {
                        habitLogDao.upsert(
                            HabitLogEntity(
                                id = existingHLog?.id ?: 0,
                                habitId = linkedHabit.id,
                                dateIso = dateIso,
                                state = nextState,
                                recordedValue = habitVal,
                                note = existingHLog?.note.orEmpty(),
                                updatedAtMillis = clock.nowMillis()
                            )
                        )
                    }
                }
            }
        }

        return TrackerMutationOutcome(
            applied = true,
            trackerId = tracker.id,
            dateIso = dateIso,
            newTrackerValue = clampedValue,
            previousTrackerLog = prevTrackerLog,
            previousHabitLogs = prevHabitLogs
        )
    }

    suspend fun deleteTrackerLogWithLinkedHabits(
        trackerId: Long,
        dateIso: String,
        highestObservedDate: LocalDate? = null
    ): TrackerMutationOutcome {
        val parsedDate = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            ?: return TrackerMutationOutcome(applied = false, trackerId = trackerId, dateIso = dateIso)
        return db.withTransaction {
            val prevTrackerLog = trackerDao.getLog(trackerId, dateIso)
            trackerDao.deleteLog(trackerId, dateIso)

            val prevHabitLogs = linkedMapOf<Long, HabitLogEntity?>()
            val canSyncHabitLogs = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed
            if (canSyncHabitLogs) {
                habitDao.getHabitsLinkedToTracker(trackerId).forEach { linkedHabit ->
                    if (LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(linkedHabit, parsedDate)) {
                        val existingHLog = habitLogDao.getLog(linkedHabit.id, dateIso)
                        prevHabitLogs[linkedHabit.id] = existingHLog
                        habitLogDao.deleteForHabitOnDate(linkedHabit.id, dateIso)
                    }
                }
            }
            TrackerMutationOutcome(
                applied = true,
                trackerId = trackerId,
                dateIso = dateIso,
                previousTrackerLog = prevTrackerLog,
                previousHabitLogs = prevHabitLogs
            )
        }
    }

    suspend fun deleteTrackerLog(trackerId: Long, dateIso: String) {
        deleteTrackerLogWithLinkedHabits(trackerId, dateIso)
    }

    suspend fun restoreTrackerAndHabitLogs(
        outcome: TrackerMutationOutcome,
        highestObservedDate: LocalDate? = null,
        requireUnmodifiedSinceOutcome: Boolean = true
    ): Boolean {
        if (!outcome.applied) return false
        return db.withTransaction {
            if (requireUnmodifiedSinceOutcome) {
                val currentTrackerVal = trackerDao.getLog(outcome.trackerId, outcome.dateIso)?.value ?: 0.0
                if (kotlin.math.abs(currentTrackerVal - outcome.newTrackerValue) > 0.001) {
                    return@withTransaction false
                }
            }
            if (outcome.previousTrackerLog == null) {
                trackerDao.deleteLog(outcome.trackerId, outcome.dateIso)
            } else {
                trackerDao.upsertLog(outcome.previousTrackerLog)
            }
            if (HabitScheduleEngine.checkCompletionEligibility(outcome.dateIso, clock.today(), highestObservedDate).allowed) {
                outcome.previousHabitLogs.forEach { (habitId, prevLog) ->
                    if (prevLog == null) {
                        habitLogDao.deleteForHabitOnDate(habitId, outcome.dateIso)
                    } else {
                        habitLogDao.upsert(prevLog)
                    }
                }
            }
            true
        }
    }

    suspend fun linkHabitToTracker(
        habitId: Long,
        trackerId: Long,
        strategy: LinkResolutionStrategy,
        referenceDateIso: String = clock.today().toString(),
        waterCupSizeMl: Int = 250
    ): Boolean {
        val parsedDate = runCatching { LocalDate.parse(referenceDateIso) }.getOrNull() ?: clock.today()
        return db.withTransaction {
            val habit = habitDao.getHabit(habitId) ?: return@withTransaction false
            val tracker = trackerDao.getTracker(trackerId) ?: return@withTransaction false
            if (!LinkedTrackerEngine.isHabitCompatibleWithTracker(habit, tracker)) {
                return@withTransaction false
            }
            val updatedHabit = habit.copy(linkedTrackerId = trackerId)
            habitDao.update(updatedHabit)

            val hLog = habitLogDao.getLog(habitId, referenceDateIso)
            val tLog = trackerDao.getLog(trackerId, referenceDateIso)
            val hVal = hLog?.takeIf { it.recordedValue > 0.0 || it.state == HabitDayState.COMPLETED }?.recordedValue
            val tVal = tLog?.takeIf { it.value > 0.0 }?.value

            if (hVal != null || tVal != null) {
                val (resolvedH, resolvedT) = LinkedTrackerEngine.resolveConflictValues(
                    habit = updatedHabit,
                    tracker = tracker,
                    habitValue = hVal,
                    trackerValue = tVal,
                    strategy = strategy,
                    waterCupSizeMl = waterCupSizeMl
                )
                if (resolvedT > 0.0) {
                    trackerDao.upsertLog(
                        TrackerLogEntity(
                            id = tLog?.id ?: 0,
                            trackerId = trackerId,
                            dateIso = referenceDateIso,
                            value = resolvedT.coerceIn(0.0, tracker.maxScale.coerceAtLeast(resolvedT)),
                            note = tLog?.note.orEmpty(),
                            updatedAtMillis = clock.nowMillis()
                        )
                    )
                } else if (tLog != null && tLog.note.isBlank()) {
                    trackerDao.deleteLog(trackerId, referenceDateIso)
                }

                if (LinkedTrackerEngine.shouldSyncHabitCompletionOnDate(updatedHabit, parsedDate) &&
                    HabitScheduleEngine.checkCompletionEligibility(referenceDateIso, clock.today(), null).allowed
                ) {
                    val state = HabitScheduleEngine.evaluateLogState(updatedHabit, resolvedH)
                    if (state == HabitDayState.PENDING && hLog?.note.isNullOrBlank()) {
                        habitLogDao.deleteForHabitOnDate(habitId, referenceDateIso)
                    } else {
                        habitLogDao.upsert(
                            HabitLogEntity(
                                id = hLog?.id ?: 0,
                                habitId = habitId,
                                dateIso = referenceDateIso,
                                state = state,
                                recordedValue = resolvedH,
                                note = hLog?.note.orEmpty(),
                                updatedAtMillis = clock.nowMillis()
                            )
                        )
                    }
                }
            }
            true
        }
    }

    /**
     * Unlinks a habit from its personal tracker while preserving all historical habit & tracker logs.
     */
    suspend fun unlinkHabitFromTracker(habitId: Long): Boolean {
        return db.withTransaction {
            val habit = habitDao.getHabit(habitId) ?: return@withTransaction false
            if (habit.linkedTrackerId == null) return@withTransaction true
            habitDao.update(habit.copy(linkedTrackerId = null))
            true
        }
    }

    suspend fun updateTracker(tracker: PersonalTrackerEntity) {
        trackerDao.updateTracker(tracker)
    }

    // --- Focus ---
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>> = focusDao.observeAllSessions()
    suspend fun recordFocusSession(session: FocusSessionEntity): Long = focusDao.insert(session)

    // --- Templates ---
    fun observeCustomTemplates(): Flow<List<CustomTemplateEntity>> = templateDao.observeTemplates()
    suspend fun saveCustomTemplate(t: CustomTemplateEntity): Long = templateDao.insert(t)
    suspend fun deleteCustomTemplate(id: Long) = templateDao.delete(id)

    suspend fun duplicateCustomTemplate(id: Long): Long? {
        val existing = templateDao.getTemplate(id) ?: return null
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = runCatching { json.decodeFromString<StarterTemplate>(existing.payloadJson) }.getOrNull()
        val copyName = "${existing.name.trim()} (Copy)"
        val copyPayload = if (decoded != null) {
            json.encodeToString(
                StarterTemplate.serializer(),
                decoded.copy(
                    id = "custom_${clock.nowMillis()}",
                    name = copyName
                )
            )
        } else {
            existing.payloadJson
        }
        return templateDao.insert(
            CustomTemplateEntity(
                id = 0,
                name = copyName,
                description = existing.description,
                category = existing.category,
                payloadJson = copyPayload,
                isBuiltInOverride = false,
                createdAtMillis = clock.nowMillis()
            )
        )
    }

    suspend fun saveSmartPasteTemplate(
        templateName: String,
        templateDescription: String,
        entries: List<SmartPasteImportEntry>,
        bulkSettings: SmartPasteBulkSettings
    ): Long {
        val cleanName = templateName.trim()
        require(cleanName.isNotEmpty()) { "Template name must not be blank" }
        val cleanEntries = entries.mapNotNull { entry ->
            val t = entry.title.trim()
            if (t.isEmpty()) null else entry.copy(title = t)
        }
        require(cleanEntries.isNotEmpty()) { "Template must contain at least one task" }

        val effectiveReminderTime = if (bulkSettings.reminderMode != ReminderMode.NONE) {
            bulkSettings.reminderTimeMinutes ?: bulkSettings.startTimeMinutes
        } else {
            null
        }
        val effectiveReminderMode = if (bulkSettings.reminderMode != ReminderMode.NONE && effectiveReminderTime != null) {
            bulkSettings.reminderMode
        } else {
            ReminderMode.NONE
        }

        val tpl = StarterTemplate(
            id = "smart_paste_${clock.nowMillis()}",
            name = cleanName,
            category = bulkSettings.category.trim().ifBlank { "General" },
            description = templateDescription.trim().ifBlank { "Saved from Smart Paste (${cleanEntries.size} tasks)" },
            habits = cleanEntries.map { entry ->
                TemplateHabitItem(
                    name = entry.title,
                    description = "",
                    category = bulkSettings.category.trim().ifBlank { "General" },
                    iconKey = entry.iconKey.ifBlank { "check" },
                    type = HabitType.BOOLEAN,
                    targetValue = 1.0,
                    unit = "",
                    scheduleType = bulkSettings.scheduleType,
                    scheduleDaysMask = 0b1111111,
                    startTimeMinutes = bulkSettings.startTimeMinutes,
                    durationMinutes = bulkSettings.durationMinutes.coerceIn(5, 720),
                    reminderMode = effectiveReminderMode,
                    reminderTimeMinutes = effectiveReminderTime,
                    isTopThree = bulkSettings.isTopThree
                )
            }
        )
        val json = kotlinx.serialization.json.Json { encodeDefaults = true }
        return templateDao.insert(
            CustomTemplateEntity(
                name = tpl.name,
                description = tpl.description,
                category = tpl.category,
                payloadJson = json.encodeToString(StarterTemplate.serializer(), tpl),
                isBuiltInOverride = false,
                createdAtMillis = clock.nowMillis()
            )
        )
    }

    /**
     * Imports a Smart Paste batch in a single Room transaction.
     * Never grants completion, streak, rank, reward, or score credit.
     */
    suspend fun importSmartPasteBatch(
        entries: List<SmartPasteImportEntry>,
        bulkSettings: SmartPasteBulkSettings,
        maxActiveTasksLimit: Int? = null,
        alsoSaveTemplate: Pair<String, String>? = null,
        beforeCommitHook: (suspend () -> Unit)? = null
    ): SmartPasteBatchOutcome {
        val parsedDate = runCatching { LocalDate.parse(bulkSettings.dateIso) }.getOrNull()
            ?: return SmartPasteBatchOutcome.InvalidInput("Invalid target date")
        val cleanEntries = entries.mapNotNull { entry ->
            val trimmed = entry.title.trim()
            if (trimmed.isEmpty()) null else entry.copy(title = trimmed)
        }
        if (cleanEntries.isEmpty()) {
            return SmartPasteBatchOutcome.InvalidInput("No tasks selected to import")
        }
        if (cleanEntries.size > SmartPasteParser.MAX_PARSED_ITEMS) {
            return SmartPasteBatchOutcome.InvalidInput(
                "Smart Paste batch exceeds the ${SmartPasteParser.MAX_PARSED_ITEMS}-item limit"
            )
        }

        val cleanCategory = bulkSettings.category.trim().ifBlank { "General" }
        val effectiveReminderTime = if (bulkSettings.reminderMode != ReminderMode.NONE) {
            bulkSettings.reminderTimeMinutes ?: bulkSettings.startTimeMinutes
        } else {
            null
        }
        val effectiveReminderMode = if (bulkSettings.reminderMode != ReminderMode.NONE && effectiveReminderTime != null) {
            bulkSettings.reminderMode
        } else {
            ReminderMode.NONE
        }
        val reminderEnabled = effectiveReminderMode != ReminderMode.NONE && effectiveReminderTime != null

        return db.withTransaction {
            val activeHabits = habitDao.getActiveHabits()
            if (maxActiveTasksLimit != null && activeHabits.size + cleanEntries.size > maxActiveTasksLimit) {
                return@withTransaction SmartPasteBatchOutcome.LimitExceeded(
                    maxActiveTasks = maxActiveTasksLimit,
                    currentActiveTasks = activeHabits.size,
                    requestedCount = cleanEntries.size
                )
            }

            val targetDateIso = parsedDate.toString()
            if (bulkSettings.isTopThree) {
                val existingTopHabits = activeHabits.count {
                    it.isTopThree && HabitScheduleEngine.isScheduledOn(it, parsedDate)
                }
                val existingTopStandaloneTasks = taskDao.getTasksForDate(targetDateIso).count {
                    it.isTopThree && it.linkedHabitId == null
                }
                val existingTopCount = existingTopHabits + existingTopStandaloneTasks
                if (existingTopCount + cleanEntries.size > 3) {
                    return@withTransaction SmartPasteBatchOutcome.TopThreeLimitExceeded(
                        maxTopThree = 3,
                        currentTopThree = existingTopCount,
                        requestedCount = cleanEntries.size
                    )
                }
            }

            val savedTemplateId = if (alsoSaveTemplate != null) {
                val (tplName, tplDesc) = alsoSaveTemplate
                if (tplName.trim().isEmpty()) {
                    return@withTransaction SmartPasteBatchOutcome.InvalidInput("Template name cannot be blank")
                }
                saveSmartPasteTemplate(
                    templateName = tplName,
                    templateDescription = tplDesc,
                    entries = cleanEntries,
                    bulkSettings = bulkSettings
                )
            } else {
                null
            }

            val baseOrder = (activeHabits.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val nowMillis = clock.nowMillis()
            val inserted = ArrayList<HabitEntity>(cleanEntries.size)

            cleanEntries.forEachIndexed { idx, entry ->
                val toInsert = HabitEntity(
                    name = entry.title,
                    description = "",
                    category = cleanCategory,
                    iconKey = entry.iconKey.ifBlank { "check" },
                    colorKey = "ACCENT",
                    type = HabitType.BOOLEAN,
                    targetValue = 1.0,
                    unit = "",
                    scheduleType = bulkSettings.scheduleType,
                    scheduleDaysMask = 0b1111111,
                    startDateIso = targetDateIso,
                    startTimeMinutes = bulkSettings.startTimeMinutes,
                    durationMinutes = bulkSettings.durationMinutes.coerceIn(5, 720),
                    reminderEnabled = reminderEnabled,
                    reminderTimeMinutes = effectiveReminderTime,
                    reminderMode = effectiveReminderMode,
                    isTopThree = bulkSettings.isTopThree,
                    linkedGoalId = null,
                    linkedTrackerId = null,
                    sortOrder = baseOrder + idx,
                    isArchived = false,
                    createdAtMillis = nowMillis
                )
                val insertedId = habitDao.insert(toInsert)
                inserted.add(toInsert.copy(id = insertedId))
            }

            beforeCommitHook?.invoke()

            SmartPasteBatchOutcome.Success(
                insertedHabits = inserted,
                savedTemplateId = savedTemplateId
            )
        }
    }

    /**
     * Undoes a specific Smart Paste batch import while strictly protecting any task
     * that was subsequently edited or logged/completed.
     */
    suspend fun undoSmartPasteBatch(snapshots: List<HabitEntity>): SmartPasteUndoOutcome {
        if (snapshots.isEmpty()) return SmartPasteUndoOutcome(0, 0)
        return db.withTransaction {
            var removed = 0
            var protected = 0
            for (snap in snapshots) {
                val current = habitDao.getHabit(snap.id) ?: continue
                val logsCount = habitLogDao.countLogsForHabit(snap.id)
                val isUnmodified = current.name == snap.name &&
                    current.description == snap.description &&
                    current.category == snap.category &&
                    current.type == snap.type &&
                    current.targetValue == snap.targetValue &&
                    current.unit == snap.unit &&
                    current.scheduleType == snap.scheduleType &&
                    current.scheduleDaysMask == snap.scheduleDaysMask &&
                    current.startDateIso == snap.startDateIso &&
                    current.startTimeMinutes == snap.startTimeMinutes &&
                    current.durationMinutes == snap.durationMinutes &&
                    current.reminderEnabled == snap.reminderEnabled &&
                    current.reminderTimeMinutes == snap.reminderTimeMinutes &&
                    current.reminderMode == snap.reminderMode &&
                    current.isTopThree == snap.isTopThree &&
                    current.isArchived == snap.isArchived &&
                    current.linkedGoalId == snap.linkedGoalId &&
                    current.linkedTrackerId == snap.linkedTrackerId &&
                    current.notes == snap.notes
                if (isUnmodified && logsCount == 0) {
                    habitDao.deleteById(snap.id)
                    removed++
                } else {
                    protected++
                }
            }
            SmartPasteUndoOutcome(removedCount = removed, protectedCount = protected)
        }
    }

    /**
     * Imports selected items from a template with duplicate prevention by case-insensitive name.
     */
    suspend fun importTemplateSelection(
        template: StarterTemplate,
        selectedHabitNames: Set<String>,
        selectedBlockTitles: Set<String>,
        importRoutine: Boolean,
        targetDateIso: String = clock.today().toString(),
        linkedHabitIdsByItemName: Map<String, Long> = emptyMap()
    ): Int {
        return db.withTransaction {
            val existingHabits = habitDao.getActiveHabits()
            val existingByName = existingHabits.associateBy { it.name.trim().lowercase() }
            val existingById = existingHabits.associateBy { it.id }
            var order = existingHabits.size
            val routineHabitIds = mutableListOf<Long>()
            var importedCount = 0

            template.habits
                .filter { it.name in selectedHabitNames }
                .forEach { item ->
                    val explicitLinkId = linkedHabitIdsByItemName[item.name]?.takeIf { it in existingById }
                    val existing = explicitLinkId?.let { existingById[it] } ?: existingByName[item.name.trim().lowercase()]
                    if (existing != null) {
                        routineHabitIds += existing.id
                    } else {
                        val hid = insertHabitProtected(
                            HabitEntity(
                                name = item.name,
                                description = item.description,
                                category = item.category,
                                iconKey = item.iconKey,
                                colorKey = item.colorKey,
                                type = item.type,
                                targetValue = item.targetValue,
                                unit = item.unit,
                                scheduleType = item.scheduleType,
                                scheduleDaysMask = item.scheduleDaysMask,
                                frequencyTarget = item.frequencyTarget.coerceIn(1, 7),
                                startDateIso = targetDateIso,
                                startTimeMinutes = item.startTimeMinutes,
                                durationMinutes = item.durationMinutes.coerceIn(5, 720),
                                reminderEnabled = item.reminderMode != ReminderMode.NONE && item.reminderTimeMinutes != null,
                                reminderTimeMinutes = item.reminderTimeMinutes,
                                reminderMode = item.reminderMode,
                                isTopThree = item.isTopThree,
                                sortOrder = order++
                            )
                        )
                        routineHabitIds += hid
                        importedCount++
                    }
                }

            val existingTimedKeys = habitDao.getActiveHabits()
                .filter { HabitScheduleEngine.isScheduledOn(it, LocalDate.parse(targetDateIso)) }
                .mapNotNull { habit ->
                    habit.startTimeMinutes?.let { blockDedupKey(habit.name, it) }
                }
                .toMutableSet()
            template.timeBlocks
                .filter { it.title in selectedBlockTitles }
                .forEach { b ->
                    val key = blockDedupKey(b.title, b.startMinutes)
                    if (existingTimedKeys.add(key)) {
                        habitDao.insert(
                            HabitEntity(
                                name = b.title,
                                category = b.category,
                                scheduleType = ScheduleType.ONCE,
                                startDateIso = targetDateIso,
                                startTimeMinutes = b.startMinutes,
                                durationMinutes = (b.endMinutes - b.startMinutes).coerceAtLeast(15),
                                sortOrder = order++
                            )
                        )
                        importedCount++
                    }
                }

            if (importRoutine && !template.createRoutineName.isNullOrBlank() && routineHabitIds.isNotEmpty()) {
                val existingRoutines = routineDao.getAllRoutines()
                    .associateBy { it.name.trim().lowercase() }
                val rName = template.createRoutineName
                if (!existingRoutines.containsKey(rName.trim().lowercase())) {
                    val rid = routineDao.insertRoutine(RoutineEntity(name = rName, description = template.description))
                    routineDao.replaceRoutineHabits(rid, routineHabitIds)
                    importedCount++
                }
            }

            importedCount
        }
    }

    suspend fun applyTemplateDayBlocks(
        template: StarterTemplate,
        targetDateIso: String
    ): Int {
        return db.withTransaction {
            val activeHabits = habitDao.getActiveHabits()
            var order = activeHabits.size
            val existingTimedKeys = activeHabits
                .filter { HabitScheduleEngine.isScheduledOn(it, LocalDate.parse(targetDateIso)) }
                .mapNotNull { habit ->
                    habit.startTimeMinutes?.let { blockDedupKey(habit.name, it) }
                }
                .toMutableSet()
            var addedCount = 0
            template.timeBlocks.forEach { b ->
                val key = blockDedupKey(b.title, b.startMinutes)
                if (existingTimedKeys.add(key)) {
                    habitDao.insert(
                        HabitEntity(
                            name = b.title,
                            category = b.category,
                            scheduleType = ScheduleType.ONCE,
                            startDateIso = targetDateIso,
                            startTimeMinutes = b.startMinutes,
                            durationMinutes = (b.endMinutes - b.startMinutes).coerceAtLeast(15),
                            sortOrder = order++
                        )
                    )
                    addedCount++
                }
            }
            addedCount
        }
    }

    private fun blockDedupKey(title: String, startMinutes: Int): String {
        return "${title.trim().lowercase()}|$startMinutes"
    }

    // --- Reviews ---
    fun observeAllReviews(): Flow<List<ReviewRecordEntity>> = reviewDao.observeAllReviews()
        .map { list -> list.map(fieldProtector::unprotectReviewRecord) }
        .flowOn(Dispatchers.Default)
    suspend fun getReview(periodKey: String, reviewType: String): ReviewRecordEntity? =
        reviewDao.getReview(periodKey, reviewType)?.let(fieldProtector::unprotectReviewRecord)
    suspend fun saveReview(review: ReviewRecordEntity): Long {
        val existingRaw = if (review.id != 0L) reviewDao.getReview(review.periodKey, review.reviewType) else null
        return reviewDao.upsert(fieldProtector.protectReviewRecord(review, existingRaw = existingRaw))
    }

    // --- Rewards & Entitlements (Project Legacy Phase 03) ---
    fun observeRewardRecords(): Flow<List<RewardRecordEntity>> = rewardDao.observeAllRewards()

    suspend fun getRewardRecords(): List<RewardRecordEntity> = rewardDao.getAllRewards()

    suspend fun syncRewardsWithRanking(
        rankingState: DisciplineRankingState,
        consumedRewardClaims: Set<String> = emptySet(),
        billingSnapshot: PlayBillingEntitlementSnapshot = PlayBillingEntitlementSnapshot(),
        featureConfig: EntitlementFeatureConfig = EntitlementManager.FEATURE_CONFIG,
        entitlementAuthority: EntitlementAuthority = ProductionEntitlementAuthority,
        localEditionPass: `in`.evorez.executing.domain.engine.TemporaryEditionPassState? = null
    ): List<RewardRecordEntity> = rewardTransactionMutex.withLock {
        val nowMillis = clock.nowMillis()
        db.withTransaction {
            val current = rewardDao.getAllRewards()
            val entitlementState: EntitlementState = EntitlementResolver.resolve(
                rewardRecords = current,
                billingSnapshot = billingSnapshot,
                featureConfig = featureConfig,
                authority = entitlementAuthority,
                nowMillis = nowMillis,
                localEditionPass = localEditionPass
            )
            val reconciled = RewardsEngine.reconcileRecords(
                existingRecords = current,
                rankingState = rankingState,
                entitlementState = entitlementState,
                consumedRewardClaims = consumedRewardClaims,
                nowMillis = nowMillis
            )
            if (reconciled != current) {
                rewardDao.upsertAll(reconciled)
            }
            reconciled
        }
    }

    suspend fun claimTemporaryPremiumReward(
        rewardId: String,
        consumedRewardClaims: Set<String> = emptySet(),
        billingSnapshot: PlayBillingEntitlementSnapshot = PlayBillingEntitlementSnapshot(),
        featureConfig: EntitlementFeatureConfig = EntitlementManager.FEATURE_CONFIG,
        entitlementAuthority: EntitlementAuthority = ProductionEntitlementAuthority,
        verificationProvider: RewardVerificationProvider = ProductionRewardVerificationProvider,
        localEditionPass: `in`.evorez.executing.domain.engine.TemporaryEditionPassState? = null,
        claimAsAlternative: Boolean = false,
        durationHourOverrides: Map<String, Int> = emptyMap(),
        onClaimConsumed: suspend (String) -> Unit = {}
    ): RewardClaimResult = rewardTransactionMutex.withLock {
        val definition = RewardRegistry.findById(rewardId)
            ?: return@withLock RewardClaimResult.Rejected(rewardId, "Unknown reward ID")
        if (definition.autoUnlock) {
            return@withLock RewardClaimResult.AutoUnlockedNotManuallyClaimable(rewardId)
        }
        val requestedTier = definition.entitlementTier
        if (requestedTier == null && definition.grantedEdition == null) {
            return@withLock RewardClaimResult.Rejected(rewardId, "Reward has no entitlement tier")
        }

        val nowMillis = clock.nowMillis()
        db.withTransaction {
            val allRecords = rewardDao.getAllRewards()
            val existing = allRecords.firstOrNull { it.rewardId == rewardId }

            if (rewardId in consumedRewardClaims) {
                return@withTransaction RewardClaimResult.AlreadyClaimed(
                    rewardId = rewardId,
                    currentStatus = existing?.status ?: RewardLifecycleStatus.EXPIRED
                )
            }
            if (existing == null || existing.status == RewardLifecycleStatus.LOCKED) {
                return@withTransaction RewardClaimResult.NotEarned(rewardId)
            }
            if (existing.claimedAtMillis != null || existing.status in setOf(
                    RewardLifecycleStatus.PENDING_VERIFICATION,
                    RewardLifecycleStatus.ACTIVE,
                    RewardLifecycleStatus.EXPIRED,
                    RewardLifecycleStatus.COMPLETED
                )
            ) {
                return@withTransaction RewardClaimResult.AlreadyClaimed(
                    rewardId = rewardId,
                    currentStatus = existing.status
                )
            }

            if (claimAsAlternative) {
                val cosmetic = `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
                    .findById(definition.alternativeCosmeticId)
                    ?: return@withTransaction RewardClaimResult.Rejected(
                        rewardId,
                        "No alternative cosmetic available for this reward"
                    )
                val completedRecord = existing.copy(
                    status = RewardLifecycleStatus.COMPLETED,
                    claimedAtMillis = nowMillis,
                    activatedAtMillis = nowMillis,
                    expiresAtMillis = null,
                    verificationStatus = RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED,
                    verificationProofId = null,
                    updatedAtMillis = nowMillis
                )
                rewardDao.upsert(completedRecord)
                onClaimConsumed(rewardId)
                return@withTransaction RewardClaimResult.ActivatedAlternative(
                    record = completedRecord,
                    cosmetic = cosmetic
                )
            }

            val currentEntitlement = EntitlementResolver.resolve(
                rewardRecords = allRecords,
                billingSnapshot = billingSnapshot,
                featureConfig = featureConfig,
                authority = entitlementAuthority,
                nowMillis = nowMillis,
                localEditionPass = localEditionPass
            )
            if (EntitlementResolver.shouldPreserveUnactivatedReward(
                    rewardTier = requestedTier,
                    activeEntitlementState = currentEntitlement,
                    grantedEdition = definition.grantedEdition
                )
            ) {
                if (existing.status != RewardLifecycleStatus.EARNED) {
                    rewardDao.upsert(
                        existing.copy(
                            status = RewardLifecycleStatus.EARNED,
                            updatedAtMillis = nowMillis
                        )
                    )
                }
                return@withTransaction RewardClaimResult.PreservedDueToActiveEntitlement(
                    rewardId = rewardId,
                    activeTier = currentEntitlement.effectiveTier
                )
            }

            // Local Edition Discovery Passes (e.g. 24h Lumina) in pre-billing mode activate locally
            // without granting AccessTier.FULL_PREMIUM or bypassing Play Billing verification.
            if (definition.rewardType == RewardType.TEMPORARY_EDITION &&
                !entitlementAuthority.isTrustedAuthorityAvailable
            ) {
                val durationMs = RewardRegistry.durationMillisFor(definition, durationHourOverrides)
                if (durationMs <= 0L) {
                    return@withTransaction RewardClaimResult.Rejected(rewardId, "Invalid pass duration")
                }
                val activeRecord = existing.copy(
                    status = RewardLifecycleStatus.ACTIVE,
                    claimedAtMillis = nowMillis,
                    activatedAtMillis = nowMillis,
                    expiresAtMillis = nowMillis + durationMs,
                    verificationStatus = RewardVerificationStatus.LOCAL_MILESTONE_VERIFIED,
                    verificationProofId = null,
                    updatedAtMillis = nowMillis
                )
                rewardDao.upsert(activeRecord)
                onClaimConsumed(rewardId)
                return@withTransaction RewardClaimResult.Activated(activeRecord)
            }

            val verificationOutcome = verificationProvider.verifyRewardClaim(
                RewardClaimVerificationRequest(
                    rewardId = rewardId,
                    milestoneId = definition.milestoneId,
                    requestedTier = requestedTier ?: AccessTier.PREMIUM_LITE,
                    durationDays = definition.durationDays.coerceAtLeast(1),
                    earnedAtMillis = existing.earnedAtMillis ?: nowMillis,
                    requestedAtMillis = nowMillis
                )
            )

            when (verificationOutcome) {
                RewardClaimVerificationOutcome.PendingServerVerification -> {
                    val pendingRecord = existing.copy(
                        status = RewardLifecycleStatus.PENDING_VERIFICATION,
                        claimedAtMillis = nowMillis,
                        activatedAtMillis = null,
                        expiresAtMillis = null,
                        verificationStatus = RewardVerificationStatus.PENDING_SERVER_VERIFICATION,
                        verificationProofId = null,
                        updatedAtMillis = nowMillis
                    )
                    rewardDao.upsert(pendingRecord)
                    onClaimConsumed(rewardId)
                    RewardClaimResult.PendingVerification(pendingRecord)
                }

                is RewardClaimVerificationOutcome.Verified -> {
                    val activatedAt = verificationOutcome.verifiedAtMillis.coerceAtLeast(nowMillis)
                    val durationMs = RewardRegistry.durationMillisFor(definition, durationHourOverrides)
                    val expiresAt = activatedAt + durationMs
                    val activeRecord = existing.copy(
                        status = RewardLifecycleStatus.ACTIVE,
                        claimedAtMillis = nowMillis,
                        activatedAtMillis = activatedAt,
                        expiresAtMillis = expiresAt,
                        verificationStatus = RewardVerificationStatus.TRUSTED_VERIFIED,
                        verificationProofId = verificationOutcome.verificationProofId,
                        updatedAtMillis = nowMillis
                    )
                    rewardDao.upsert(activeRecord)
                    onClaimConsumed(rewardId)
                    RewardClaimResult.Activated(activeRecord)
                }

                is RewardClaimVerificationOutcome.Rejected -> {
                    val rejectedRecord = existing.copy(
                        status = RewardLifecycleStatus.PENDING_VERIFICATION,
                        claimedAtMillis = nowMillis,
                        activatedAtMillis = null,
                        expiresAtMillis = null,
                        verificationStatus = RewardVerificationStatus.REJECTED,
                        verificationProofId = null,
                        updatedAtMillis = nowMillis
                    )
                    rewardDao.upsert(rejectedRecord)
                    onClaimConsumed(rewardId)
                    RewardClaimResult.Rejected(rewardId, verificationOutcome.reason)
                }
            }
        }
    }

    // --- Brain Dump Inbox ---

    fun observeInboxItems(): Flow<List<InboxItemEntity>> = inboxDao.observeAllItems()
        .map { list -> list.map(fieldProtector::unprotectInboxItem) }
        .flowOn(Dispatchers.Default)

    fun observeInboxCount(): Flow<Int> = inboxDao.observeCount()

    suspend fun getAllInboxItems(): List<InboxItemEntity> =
        inboxDao.getAllItems().map(fieldProtector::unprotectInboxItem)

    private suspend fun insertInboxProtected(item: InboxItemEntity): Long {
        if (!fieldProtector.isEncryptionEnabled) {
            return inboxDao.insert(item)
        }
        return db.withTransaction {
            val newId = inboxDao.insert(item.copy(content = "", note = ""))
            inboxDao.update(fieldProtector.protectInboxItem(item.copy(id = newId)))
            newId
        }
    }

    suspend fun saveInboxItem(item: InboxItemEntity): Long {
        val cleanContent = InboxEngine.sanitizeText(item.content, InboxEngine.MAX_ITEM_CHARS)
        if (cleanContent.isBlank()) return -1L
        val cleanNote = InboxEngine.sanitizeText(item.note, InboxEngine.MAX_NOTE_CHARS)
        val cleanSourceLabel = InboxEngine.sanitizeText(item.sourceLabel, 80)
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            content = cleanContent,
            note = cleanNote,
            sourceLabel = cleanSourceLabel,
            updatedAtMillis = now
        )
        return if (normalized.id == 0L) {
            insertInboxProtected(normalized.copy(createdAtMillis = item.createdAtMillis.takeIf { it > 0L } ?: now))
        } else {
            val existingRaw = inboxDao.getItem(normalized.id)
            inboxDao.update(fieldProtector.protectInboxItem(normalized, existingRaw = existingRaw))
            normalized.id
        }
    }

    suspend fun addInboxItemsBatch(items: List<InboxItemEntity>): List<Long> {
        if (items.isEmpty()) return emptyList()
        return db.withTransaction {
            items.mapNotNull { raw ->
                val clean = InboxEngine.sanitizeText(raw.content, InboxEngine.MAX_ITEM_CHARS)
                if (clean.isBlank()) null
                else insertInboxProtected(raw.copy(id = 0L, content = clean))
            }
        }
    }

    suspend fun toggleInboxPin(itemId: Long) {
        val raw = inboxDao.getItem(itemId) ?: return
        inboxDao.update(raw.copy(isPinned = !raw.isPinned, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteInboxItem(itemId: Long): InboxItemEntity? {
        val existing = inboxDao.getItem(itemId)?.let(fieldProtector::unprotectInboxItem) ?: return null
        inboxDao.deleteById(itemId)
        return existing
    }

    suspend fun deleteInboxItems(itemIds: List<Long>): List<InboxItemEntity> {
        if (itemIds.isEmpty()) return emptyList()
        return db.withTransaction {
            val snapshots = itemIds.distinct().mapNotNull { id ->
                inboxDao.getItem(id)?.let(fieldProtector::unprotectInboxItem)
            }
            if (snapshots.isNotEmpty()) {
                inboxDao.deleteByIds(snapshots.map { it.id })
            }
            snapshots
        }
    }

    suspend fun restoreInboxItems(items: List<InboxItemEntity>) {
        if (items.isEmpty()) return
        db.withTransaction {
            items.forEach { item ->
                if (fieldProtector.isEncryptionEnabled) {
                    val insertedId = inboxDao.insert(item.copy(content = "", note = ""))
                    inboxDao.update(fieldProtector.protectInboxItem(item.copy(id = insertedId)))
                } else {
                    inboxDao.insert(item)
                }
            }
        }
    }

    suspend fun bulkSetInboxKind(itemIds: List<Long>, kind: InboxItemKind): List<InboxItemEntity> {
        if (itemIds.isEmpty()) return emptyList()
        return db.withTransaction {
            val previous = mutableListOf<InboxItemEntity>()
            val now = System.currentTimeMillis()
            itemIds.distinct().forEach { id ->
                val raw = inboxDao.getItem(id) ?: return@forEach
                val unprotected = fieldProtector.unprotectInboxItem(raw)
                previous += unprotected
                inboxDao.update(
                    fieldProtector.protectInboxItem(
                        unprotected.copy(itemKind = kind, updatedAtMillis = now),
                        existingRaw = raw
                    )
                )
            }
            previous
        }
    }

    suspend fun convertInboxItemsToTasks(
        items: List<InboxItemEntity>,
        targetDateIso: String,
        category: String = "Planning",
        isTopThree: Boolean = false,
        removeInboxSource: Boolean = true
    ): InboxConversionUndoSnapshot {
        if (items.isEmpty()) return InboxConversionUndoSnapshot()
        return db.withTransaction {
            val baseOrder = habitDao.getActiveHabits().size
            val createdIds = mutableListOf<Long>()
            val removedSnapshots = mutableListOf<InboxItemEntity>()
            items.forEachIndexed { idx, item ->
                val title = InboxEngine.sanitizeText(item.content.lines().firstOrNull().orEmpty(), 240)
                    .ifBlank { InboxEngine.sanitizeText(item.content, 240) }
                if (title.isBlank()) return@forEachIndexed
                val extraNotes = buildString {
                    val tail = item.content.lines().drop(1).joinToString("\n").trim()
                    if (tail.isNotEmpty()) append(tail)
                    if (item.note.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(item.note.trim())
                    }
                }
                val newHabitId = insertHabitProtected(
                    HabitEntity(
                        name = title,
                        description = extraNotes,
                        category = category.ifBlank { "Planning" },
                        iconKey = "check",
                        colorKey = "ACCENT",
                        type = HabitType.BOOLEAN,
                        scheduleType = ScheduleType.ONCE,
                        startDateIso = targetDateIso,
                        isTopThree = isTopThree,
                        notes = extraNotes,
                        sortOrder = baseOrder + idx
                    )
                )
                createdIds += newHabitId
                if (removeInboxSource && item.id > 0L) {
                    val live = inboxDao.getItem(item.id)?.let(fieldProtector::unprotectInboxItem)
                    if (live != null) {
                        removedSnapshots += live
                        inboxDao.deleteById(live.id)
                    }
                }
            }
            InboxConversionUndoSnapshot(
                restoredInboxItems = removedSnapshots,
                createdHabitIds = createdIds
            )
        }
    }

    suspend fun convertInboxItemToHabit(
        item: InboxItemEntity,
        scheduleType: ScheduleType = ScheduleType.DAILY,
        scheduleDaysMask: Int = 0b1111111,
        category: String = "Discipline",
        removeInboxSource: Boolean = true
    ): InboxConversionUndoSnapshot {
        val title = InboxEngine.sanitizeText(item.content.lines().firstOrNull().orEmpty(), 200)
            .ifBlank { InboxEngine.sanitizeText(item.content, 200) }
        if (title.isBlank()) return InboxConversionUndoSnapshot()
        return db.withTransaction {
            val baseOrder = habitDao.getActiveHabits().size
            val todayIso = clock.today().toString()
            val extraNotes = buildString {
                val tail = item.content.lines().drop(1).joinToString("\n").trim()
                if (tail.isNotEmpty()) append(tail)
                if (item.note.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(item.note.trim())
                }
            }
            // Habits converted from Inbox NEVER invent artificial completions
            val createdId = insertHabitProtected(
                HabitEntity(
                    name = title,
                    description = extraNotes,
                    category = category.ifBlank { "Discipline" },
                    iconKey = "check",
                    colorKey = "ACCENT",
                    type = HabitType.BOOLEAN,
                    scheduleType = scheduleType,
                    scheduleDaysMask = scheduleDaysMask,
                    startDateIso = todayIso,
                    notes = extraNotes,
                    sortOrder = baseOrder
                )
            )
            val removed = if (removeInboxSource && item.id > 0L) {
                inboxDao.getItem(item.id)?.let(fieldProtector::unprotectInboxItem)?.also {
                    inboxDao.deleteById(it.id)
                }
            } else null
            InboxConversionUndoSnapshot(
                restoredInboxItems = listOfNotNull(removed),
                createdHabitIds = listOf(createdId)
            )
        }
    }

    suspend fun convertInboxItemsToJournal(
        items: List<InboxItemEntity>,
        dateIso: String = clock.today().toString(),
        removeInboxSource: Boolean = true
    ): InboxConversionUndoSnapshot {
        if (items.isEmpty()) return InboxConversionUndoSnapshot()
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val combinedText = items.joinToString("\n\n") { item ->
                buildString {
                    append(item.content.trim())
                    if (item.note.isNotBlank()) append("\n${item.note.trim()}")
                }
            }.trim()
            if (combinedText.isBlank()) return@withTransaction InboxConversionUndoSnapshot()

            // Create a dedicated new journal entry for the day so existing journal entries are NEVER silently overwritten
            val firstLine = items.first().content.lines().firstOrNull().orEmpty().trim()
            val title = if (items.size == 1 && firstLine.length <= 64) firstLine else "Captured Thoughts"
            val entryId = insertJournalProtected(
                JournalEntryEntity(
                    dateIso = dateIso,
                    title = title,
                    content = combinedText,
                    style = JournalStyle.PERSONAL_THOUGHTS,
                    tagsCsv = "inbox",
                    isDailyDebrief = false,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            val removed = if (removeInboxSource) {
                items.mapNotNull { item ->
                    if (item.id > 0L) {
                        inboxDao.getItem(item.id)?.let(fieldProtector::unprotectInboxItem)?.also {
                            inboxDao.deleteById(it.id)
                        }
                    } else null
                }
            } else emptyList()
            InboxConversionUndoSnapshot(
                restoredInboxItems = removed,
                createdJournalId = entryId
            )
        }
    }

    suspend fun undoInboxConversion(snapshot: InboxConversionUndoSnapshot) {
        db.withTransaction {
            snapshot.createdHabitIds.forEach { habitId ->
                habitDao.deleteById(habitId)
            }
            snapshot.createdJournalId?.let { jId ->
                journalDao.delete(jId)
            }
            snapshot.previousJournalSnapshot?.let { prevJ ->
                journalDao.upsert(fieldProtector.protectJournalEntry(prevJ))
            }
            snapshot.updatedPreviousInboxItems.forEach { prevItem ->
                val raw = inboxDao.getItem(prevItem.id)
                inboxDao.update(fieldProtector.protectInboxItem(prevItem, existingRaw = raw))
            }
            snapshot.restoredInboxItems.forEach { item ->
                if (fieldProtector.isEncryptionEnabled) {
                    val insertedId = inboxDao.insert(item.copy(content = "", note = ""))
                    inboxDao.update(fieldProtector.protectInboxItem(item.copy(id = insertedId)))
                } else {
                    inboxDao.insert(item)
                }
            }
        }
    }

    // --- Student Timetable (Isolated from Habit Stats / Scores / Ranks) ---

    fun observeTimetableBatches(): Flow<List<TimetableBatchEntity>> = timetableDao.observeBatches()
        .map { list -> list.map(fieldProtector::unprotectTimetableBatch) }
        .flowOn(Dispatchers.Default)

    fun observeTimetableEntries(): Flow<List<TimetableEntryEntity>> = timetableDao.observeAllEntries()
        .map { list -> list.map(fieldProtector::unprotectTimetableEntry) }
        .flowOn(Dispatchers.Default)

    fun observeTimetableOverrides(): Flow<List<TimetableOccurrenceOverrideEntity>> = timetableDao.observeAllOverrides()
        .map { list -> list.map(fieldProtector::unprotectTimetableOverride) }
        .flowOn(Dispatchers.Default)

    suspend fun importTimetableBatch(
        batch: TimetableBatchEntity,
        entries: List<TimetableEntryEntity>
    ): TimetableImportOutcome {
        return db.withTransaction {
            val batchId = if (fieldProtector.isEncryptionEnabled) {
                val id = timetableDao.insertBatch(batch.copy(id = 0L, name = ""))
                timetableDao.updateBatch(fieldProtector.protectTimetableBatch(batch.copy(id = id)))
                id
            } else {
                timetableDao.insertBatch(batch.copy(id = 0L))
            }
            val entryIds = entries.mapNotNull { entry ->
                if (entry.subject.isBlank() || entry.endMinutes <= entry.startMinutes) return@mapNotNull null
                val scoped = entry.copy(id = 0L, batchId = batchId)
                if (fieldProtector.isEncryptionEnabled) {
                    val eid = timetableDao.insertEntry(scoped.copy(subject = "", room = "", instructor = "", notes = ""))
                    timetableDao.updateEntry(fieldProtector.protectTimetableEntry(scoped.copy(id = eid)))
                    eid
                } else {
                    timetableDao.insertEntry(scoped)
                }
            }
            val stored = timetableDao.getEntriesForBatch(batchId)
            TimetableImportOutcome(
                batchId = batchId,
                entryIds = entryIds,
                conflicts = `in`.evorez.executing.domain.engine.TimetableConflictDetector.detect(stored)
            )
        }
    }

    suspend fun replaceTimetableBatch(
        batchId: Long,
        name: String,
        startDateIso: String,
        endDateIso: String?,
        entries: List<TimetableEntryEntity>
    ): TimetableImportOutcome {
        return db.withTransaction {
            val rawExisting = timetableDao.getBatch(batchId) ?: return@withTransaction TimetableImportOutcome(0L, emptyList())
            val existing = fieldProtector.unprotectTimetableBatch(rawExisting)
            val now = System.currentTimeMillis()
            val updatedBatch = existing.copy(
                name = name.trim().ifBlank { existing.name },
                sourceType = TimetableInputSource.MANUAL,
                startDateIso = startDateIso,
                endDateIso = endDateIso,
                updatedAtMillis = now
            )
            timetableDao.updateBatch(
                if (fieldProtector.isEncryptionEnabled) {
                    fieldProtector.protectTimetableBatch(updatedBatch, existingRaw = rawExisting)
                } else {
                    updatedBatch
                }
            )
            val oldEntries = timetableDao.getEntriesForBatch(batchId)
            oldEntries.forEach { timetableDao.deleteEntry(it.id) }
            val entryIds = entries.mapNotNull { entry ->
                if (entry.subject.isBlank() || entry.endMinutes <= entry.startMinutes) return@mapNotNull null
                val scoped = entry.copy(
                    id = 0L,
                    batchId = batchId,
                    effectiveFromDateIso = entry.effectiveFromDateIso.ifBlank { startDateIso },
                    effectiveUntilDateIso = entry.effectiveUntilDateIso ?: endDateIso,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                if (fieldProtector.isEncryptionEnabled) {
                    val eid = timetableDao.insertEntry(scoped.copy(subject = "", room = "", instructor = "", notes = ""))
                    timetableDao.updateEntry(fieldProtector.protectTimetableEntry(scoped.copy(id = eid)))
                    eid
                } else {
                    timetableDao.insertEntry(scoped)
                }
            }
            val stored = timetableDao.getEntriesForBatch(batchId)
            TimetableImportOutcome(
                batchId = batchId,
                entryIds = entryIds,
                conflicts = `in`.evorez.executing.domain.engine.TimetableConflictDetector.detect(stored)
            )
        }
    }

    suspend fun setTimetableBatchPaused(batchId: Long, paused: Boolean) {
        val existing = timetableDao.getBatch(batchId) ?: return
        timetableDao.updateBatch(existing.copy(isPaused = paused, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun setTimetableBatchArchived(batchId: Long, archived: Boolean) {
        val existing = timetableDao.getBatch(batchId) ?: return
        timetableDao.updateBatch(existing.copy(isArchived = archived, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteTimetableBatch(batchId: Long) {
        timetableDao.deleteBatch(batchId)
    }

    suspend fun setTimetableEntryPaused(entryId: Long, paused: Boolean) {
        val existing = timetableDao.getEntry(entryId) ?: return
        timetableDao.updateEntry(existing.copy(isPaused = paused, updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun skipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
        val existing = timetableDao.getOverride(entryId, dateIso)
        val now = System.currentTimeMillis()
        val ov = (existing?.let(fieldProtector::unprotectTimetableOverride)
            ?: TimetableOccurrenceOverrideEntity(entryId = entryId, dateIso = dateIso))
            .copy(isSkipped = true, updatedAtMillis = now)
        timetableDao.upsertOverride(fieldProtector.protectTimetableOverride(ov, existingRaw = existing))
    }

    suspend fun unskipTimetableOccurrenceForDate(entryId: Long, dateIso: String) {
        val existing = timetableDao.getOverride(entryId, dateIso) ?: return
        val unp = fieldProtector.unprotectTimetableOverride(existing)
        if (unp.overrideSubject == null && unp.overrideRoom == null && unp.overrideInstructor == null &&
            unp.overrideStartMinutes == null && unp.overrideEndMinutes == null
        ) {
            timetableDao.deleteOverride(entryId, dateIso)
        } else {
            timetableDao.upsertOverride(
                fieldProtector.protectTimetableOverride(
                    unp.copy(isSkipped = false, updatedAtMillis = System.currentTimeMillis()),
                    existingRaw = existing
                )
            )
        }
    }

    suspend fun editTimetableSingleOccurrence(
        entryId: Long,
        dateIso: String,
        subject: String,
        room: String,
        instructor: String,
        startMinutes: Int,
        endMinutes: Int
    ) {
        val safeStart = startMinutes.coerceIn(0, 1438)
        val safeEnd = endMinutes.coerceIn(safeStart + 5, 1440)
        val existing = timetableDao.getOverride(entryId, dateIso)
        val ov = TimetableOccurrenceOverrideEntity(
            id = existing?.id ?: 0L,
            entryId = entryId,
            dateIso = dateIso,
            isSkipped = false,
            overrideSubject = subject.trim(),
            overrideRoom = room.trim(),
            overrideInstructor = instructor.trim(),
            overrideStartMinutes = safeStart,
            overrideEndMinutes = safeEnd,
            updatedAtMillis = System.currentTimeMillis()
        )
        timetableDao.upsertOverride(fieldProtector.protectTimetableOverride(ov, existingRaw = existing))
    }

    suspend fun editTimetableFutureOccurrences(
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
        val raw = timetableDao.getEntry(entryId) ?: return
        val existing = fieldProtector.unprotectTimetableEntry(raw)
        val safeStart = startMinutes.coerceIn(0, 1438)
        val safeEnd = endMinutes.coerceIn(safeStart + 5, 1440)
        val now = System.currentTimeMillis()

        db.withTransaction {
            if (fromDateIso <= existing.effectiveFromDateIso) {
                val updated = existing.copy(
                    subject = subject.trim(),
                    room = room.trim(),
                    instructor = instructor.trim(),
                    startMinutes = safeStart,
                    endMinutes = safeEnd,
                    reminderEnabled = reminderEnabled,
                    reminderOffsetMinutes = reminderOffsetMinutes.coerceIn(0, 120),
                    updatedAtMillis = now
                )
                timetableDao.updateEntry(fieldProtector.protectTimetableEntry(updated, existingRaw = raw))
            } else {
                val yesterdayIso = runCatching { LocalDate.parse(fromDateIso).minusDays(1).toString() }.getOrDefault(existing.effectiveFromDateIso)
                timetableDao.updateEntry(
                    raw.copy(
                        effectiveUntilDateIso = yesterdayIso,
                        updatedAtMillis = now
                    )
                )
                val replacement = existing.copy(
                    id = 0L,
                    subject = subject.trim(),
                    room = room.trim(),
                    instructor = instructor.trim(),
                    startMinutes = safeStart,
                    endMinutes = safeEnd,
                    effectiveFromDateIso = fromDateIso,
                    reminderEnabled = reminderEnabled,
                    reminderOffsetMinutes = reminderOffsetMinutes.coerceIn(0, 120),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                if (fieldProtector.isEncryptionEnabled) {
                    val newId = timetableDao.insertEntry(replacement.copy(subject = "", room = "", instructor = "", notes = ""))
                    timetableDao.updateEntry(fieldProtector.protectTimetableEntry(replacement.copy(id = newId)))
                } else {
                    timetableDao.insertEntry(replacement)
                }
            }
        }
    }

    // --- Voice Journal Attachments ---
    fun observeAllVoiceAttachments(): Flow<List<VoiceJournalAttachmentEntity>> =
        voiceJournalDao.observeAllAttachments()
            .map { list -> list.map(fieldProtector::unprotectVoiceAttachment) }
            .flowOn(Dispatchers.Default)

    suspend fun getVoiceAttachmentsForJournal(journalEntryId: Long): List<VoiceJournalAttachmentEntity> =
        voiceJournalDao.getForEntry(journalEntryId)
            .map(fieldProtector::unprotectVoiceAttachment)

    suspend fun getAllVoiceAttachments(): List<VoiceJournalAttachmentEntity> =
        voiceJournalDao.getAllAttachments()
            .map(fieldProtector::unprotectVoiceAttachment)

    suspend fun addVoiceAttachment(attachment: VoiceJournalAttachmentEntity): Long {
        return if (!fieldProtector.isEncryptionEnabled) {
            voiceJournalDao.upsert(attachment)
        } else {
            db.withTransaction {
                val newId = voiceJournalDao.upsert(attachment.copy(title = ""))
                voiceJournalDao.update(fieldProtector.protectVoiceAttachment(attachment.copy(id = newId)))
                newId
            }
        }
    }

    suspend fun updateVoiceAttachment(attachment: VoiceJournalAttachmentEntity) {
        val existingRaw = voiceJournalDao.getAttachment(attachment.id)
        voiceJournalDao.update(fieldProtector.protectVoiceAttachment(attachment, existingRaw = existingRaw))
    }

    suspend fun deleteVoiceAttachment(id: Long) = voiceJournalDao.deleteById(id)

    // --- Commitment Challenges ---
    fun observeAllCommitments(): Flow<List<CommitmentChallengeEntity>> =
        commitmentChallengeDao.observeAllChallenges()
            .map { list -> list.map(fieldProtector::unprotectCommitmentChallenge) }
            .flowOn(Dispatchers.Default)

    suspend fun getAllCommitments(): List<CommitmentChallengeEntity> =
        commitmentChallengeDao.getAllChallenges()
            .map(fieldProtector::unprotectCommitmentChallenge)

    suspend fun saveCommitment(challenge: CommitmentChallengeEntity): Long {
        return if (challenge.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                commitmentChallengeDao.upsert(challenge)
            } else {
                db.withTransaction {
                    val newId = commitmentChallengeDao.upsert(challenge.copy(commitmentText = ""))
                    commitmentChallengeDao.update(fieldProtector.protectCommitmentChallenge(challenge.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = commitmentChallengeDao.getChallenge(challenge.id)
            commitmentChallengeDao.update(fieldProtector.protectCommitmentChallenge(challenge, existingRaw = existingRaw))
            challenge.id
        }
    }

    suspend fun insertNewCommitments(challenges: List<CommitmentChallengeEntity>) {
        if (challenges.isEmpty()) return
        db.withTransaction {
            challenges.forEach { c ->
                val existing = commitmentChallengeDao.getForHabitAndDate(c.habitId, c.missedDateIso)
                if (existing == null) {
                    if (!fieldProtector.isEncryptionEnabled) {
                        commitmentChallengeDao.insertIgnore(c)
                    } else {
                        val newId = commitmentChallengeDao.insertIgnore(c.copy(commitmentText = ""))
                        if (newId > 0L) {
                            commitmentChallengeDao.update(fieldProtector.protectCommitmentChallenge(c.copy(id = newId)))
                        }
                    }
                }
            }
        }
    }

    // --- Guided Programs ---
    fun observeAllProgramEnrollments(): Flow<List<GuidedProgramEnrollmentEntity>> =
        guidedProgramDao.observeAllEnrollments()

    suspend fun upsertProgramEnrollment(enrollment: GuidedProgramEnrollmentEntity): Long =
        guidedProgramDao.upsert(enrollment)

    // --- Variable Reward Ledger ---
    fun observeAllRewardLedgerEntries(): Flow<List<RewardLedgerEntryEntity>> =
        rewardLedgerDao.observeAllEntries()

    suspend fun getAllRewardLedgerEntries(): List<RewardLedgerEntryEntity> =
        rewardLedgerDao.getAllEntries()

    suspend fun insertRewardLedgerEntry(entry: RewardLedgerEntryEntity): Long =
        rewardLedgerDao.insertIgnore(entry)

    suspend fun upsertRewardLedgerEntry(entry: RewardLedgerEntryEntity) =
        rewardLedgerDao.upsert(entry)

    suspend fun revokeRewardLedgerByKey(ledgerKey: String) =
        rewardLedgerDao.setRevoked(ledgerKey, true, clock.nowMillis())

    // --- EXECUTING Library (User Reading State, Highlights, Bookmarks, Sessions & Applied Actions) ---
    fun observeBookReadingStates(): Flow<List<BookReadingStateEntity>> =
        libraryDao.observeAllReadingStates()

    fun observeBookHighlights(): Flow<List<BookHighlightEntity>> =
        libraryDao.observeAllHighlights()
            .map { list -> list.map(fieldProtector::unprotectBookHighlight) }
            .flowOn(Dispatchers.Default)

    fun observeBookBookmarks(): Flow<List<BookBookmarkEntity>> =
        libraryDao.observeAllBookmarks()
            .map { list -> list.map(fieldProtector::unprotectBookBookmark) }
            .flowOn(Dispatchers.Default)

    fun observeBookReadingSessions(): Flow<List<BookReadingSessionEntity>> =
        libraryDao.observeAllReadingSessions()

    fun observeBookAppliedActions(): Flow<List<BookAppliedActionEntity>> =
        libraryDao.observeAllAppliedActions()

    suspend fun toggleBookFavourite(bookId: String) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId)).copy(
                isFavourite = !(existing?.isFavourite ?: false),
                updatedAtMillis = now
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun markBookOpened(bookId: String, contentVersion: Int, defaultDepth: String) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId, readingDepth = defaultDepth)).copy(
                lastOpenedAtMillis = now,
                lastContentVersion = contentVersion,
                updatedAtMillis = now
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun setBookReadingDepth(bookId: String, depthName: String) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId)).copy(
                readingDepth = depthName,
                updatedAtMillis = now
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun saveBookAnchor(
        bookId: String,
        sectionId: String,
        paragraphIndex: Int,
        charOffset: Int,
        progressPercent: Float,
        contentVersion: Int,
        readingDepth: String
    ) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId)).copy(
                lastOpenedAtMillis = now,
                readingDepth = readingDepth,
                anchorSectionId = sectionId,
                anchorParagraphIndex = paragraphIndex.coerceAtLeast(0),
                anchorCharOffset = charOffset.coerceAtLeast(0),
                progressPercent = progressPercent.coerceIn(0f, 100f),
                lastContentVersion = contentVersion,
                updatedAtMillis = now
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun setBookCompletedExplicit(bookId: String, completed: Boolean) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId)).copy(
                isCompleted = completed,
                completedAtMillis = if (completed) now else null,
                progressPercent = if (completed) 100f else (existing?.progressPercent ?: 0f),
                updatedAtMillis = now
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun markBookUnread(bookId: String) = libraryDao.markUnread(bookId)

    suspend fun clearReadingHistory() = libraryDao.clearReadingHistory()

    suspend fun saveBookHighlight(highlight: BookHighlightEntity): Long {
        return if (highlight.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                libraryDao.upsertHighlight(highlight)
            } else {
                db.withTransaction {
                    val newId = libraryDao.upsertHighlight(highlight.copy(selectedText = "", note = ""))
                    libraryDao.updateHighlight(fieldProtector.protectBookHighlight(highlight.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = libraryDao.getHighlight(highlight.id)
            libraryDao.updateHighlight(fieldProtector.protectBookHighlight(highlight, existingRaw = existingRaw))
            highlight.id
        }
    }

    suspend fun deleteBookHighlight(id: Long) = libraryDao.deleteHighlight(id)

    suspend fun saveBookBookmark(bookmark: BookBookmarkEntity): Long {
        return if (bookmark.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                libraryDao.upsertBookmark(bookmark)
            } else {
                db.withTransaction {
                    val newId = libraryDao.upsertBookmark(bookmark.copy(title = "", previewSnippet = ""))
                    libraryDao.updateBookmark(fieldProtector.protectBookBookmark(bookmark.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = libraryDao.getBookmark(bookmark.id)
            libraryDao.updateBookmark(fieldProtector.protectBookBookmark(bookmark, existingRaw = existingRaw))
            bookmark.id
        }
    }

    suspend fun deleteBookBookmark(id: Long) = libraryDao.deleteBookmark(id)

    suspend fun recordReadingSession(
        bookId: String,
        dateIso: String,
        durationSeconds: Long,
        startedAtMillis: Long,
        endedAtMillis: Long
    ) {
        if (durationSeconds <= 0L) return
        db.withTransaction {
            libraryDao.insertReadingSession(
                BookReadingSessionEntity(
                    bookId = bookId,
                    dateIso = dateIso,
                    durationSeconds = durationSeconds,
                    startedAtMillis = startedAtMillis,
                    endedAtMillis = endedAtMillis
                )
            )
            val existing = libraryDao.getReadingState(bookId)
            val next = (existing ?: BookReadingStateEntity(bookId = bookId)).copy(
                totalReadingSeconds = (existing?.totalReadingSeconds ?: 0L) + durationSeconds,
                updatedAtMillis = endedAtMillis
            )
            libraryDao.upsertReadingState(next)
        }
    }

    suspend fun findAppliedLesson(bookId: String, lessonKey: String): BookAppliedActionEntity? =
        libraryDao.findAppliedAction(bookId, lessonKey)

    suspend fun recordAppliedLesson(action: BookAppliedActionEntity): Long =
        libraryDao.insertAppliedActionIgnore(action)

    // --- P1-B10.2A Digital Diary & Stationery ---

    fun observeAllDiaryNotebooks(): Flow<List<DiaryNotebookEntity>> =
        diaryDao.observeAllNotebooks()
            .map { list -> list.map(fieldProtector::unprotectDiaryNotebook) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryEntryMeta(): Flow<List<DiaryEntryMetaEntity>> =
        diaryDao.observeAllEntryMeta()
            .map { list -> list.map(fieldProtector::unprotectDiaryEntryMeta) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryAttachments(): Flow<List<DiaryAttachmentEntity>> =
        diaryDao.observeAllAttachments()
            .map { list -> list.map(fieldProtector::unprotectDiaryAttachment) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryDecorations(): Flow<List<DiaryDecorationEntity>> =
        diaryDao.observeAllDecorations()
            .map { list -> list.map(fieldProtector::unprotectDiaryDecoration) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiarySketches(): Flow<List<DiarySketchEntity>> =
        diaryDao.observeAllSketches()
            .map { list -> list.map(fieldProtector::unprotectDiarySketch) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryBookmarks(): Flow<List<DiaryBookmarkEntity>> =
        diaryDao.observeAllBookmarks()
            .map { list -> list.map(fieldProtector::unprotectDiaryBookmark) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryTemplates(): Flow<List<DiaryTemplateEntity>> =
        diaryDao.observeAllTemplates()
            .map { list -> list.map(fieldProtector::unprotectDiaryTemplate) }
            .flowOn(Dispatchers.Default)

    fun observeAllDiaryDrafts(): Flow<List<DiaryDraftEntity>> =
        diaryDao.observeAllDrafts()
            .map { list -> list.map(fieldProtector::unprotectDiaryDraft) }
            .flowOn(Dispatchers.Default)

    suspend fun ensureDefaultDiaryNotebook(): DiaryNotebookEntity = diaryDefaultNotebookMutex.withLock {
        db.withTransaction {
            val existing = diaryDao.getAllNotebooks()
            val bySlug = existing.firstOrNull { it.slug == `in`.evorez.executing.domain.model.DiaryDefaultNotebookPreset.MY_DIARY.slug }
            val chosen = bySlug ?: existing.firstOrNull()
            if (chosen != null) {
                return@withTransaction fieldProtector.unprotectDiaryNotebook(chosen)
            }
            val now = clock.nowMillis()
            val preset = `in`.evorez.executing.domain.model.DiaryDefaultNotebookPreset.MY_DIARY
            val entity = DiaryNotebookEntity(
                slug = preset.slug,
                title = preset.title,
                subtitle = preset.subtitle,
                coverId = preset.coverId,
                ribbonColorHex = `in`.evorez.executing.domain.model.DiaryCoverCatalog.findById(preset.coverId).defaultRibbonHex,
                lastActivityAtMillis = now,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val id = saveDiaryNotebook(entity)
            entity.copy(id = id)
        }
    }

    suspend fun saveDiaryNotebook(notebook: DiaryNotebookEntity): Long {
        val now = clock.nowMillis()
        val updated = notebook.copy(updatedAtMillis = now)
        return if (updated.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                diaryDao.upsertNotebook(updated)
            } else {
                db.withTransaction {
                    val newId = diaryDao.upsertNotebook(updated.copy(title = "", subtitle = ""))
                    diaryDao.updateNotebook(fieldProtector.protectDiaryNotebook(updated.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = diaryDao.getNotebook(updated.id)
            diaryDao.upsertNotebook(fieldProtector.protectDiaryNotebook(updated, existingRaw = existingRaw))
        }
    }

    suspend fun deleteDiaryNotebook(
        notebookId: Long,
        moveEntriesToNotebookId: Long? = null
    ) {
        val now = clock.nowMillis()
        db.withTransaction {
            val metas = diaryDao.getAllEntryMeta().filter { it.notebookId == notebookId }
            if (moveEntriesToNotebookId != null && moveEntriesToNotebookId != notebookId) {
                diaryDao.reassignEntriesNotebook(notebookId, moveEntriesToNotebookId, now)
            } else {
                metas.forEach { m ->
                    journalDao.delete(m.journalEntryId)
                }
            }
            diaryDao.deleteNotebook(notebookId)
        }
    }

    suspend fun saveDiaryEntryWithMeta(
        entry: JournalEntryEntity,
        meta: DiaryEntryMetaEntity
    ): Long {
        val now = clock.nowMillis()
        return db.withTransaction {
            val savedId = saveJournalEntry(entry)
            val resolvedMeta = meta.copy(
                journalEntryId = savedId,
                updatedAtMillis = now
            )
            val existingMetaRaw = diaryDao.getEntryMeta(savedId)
            diaryDao.upsertEntryMeta(fieldProtector.protectDiaryEntryMeta(resolvedMeta, existingRaw = existingMetaRaw))
            val notebook = diaryDao.getNotebook(resolvedMeta.notebookId)
            if (notebook != null) {
                diaryDao.updateNotebook(
                    notebook.copy(
                        lastOpenedEntryId = savedId,
                        lastActivityAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }
            savedId
        }
    }

    suspend fun saveDiaryEntryMeta(meta: DiaryEntryMetaEntity) {
        val updated = meta.copy(updatedAtMillis = clock.nowMillis())
        val existingRaw = diaryDao.getEntryMeta(updated.journalEntryId)
        diaryDao.upsertEntryMeta(fieldProtector.protectDiaryEntryMeta(updated, existingRaw = existingRaw))
    }

    suspend fun moveDiaryEntryToNotebook(entryId: Long, targetNotebookId: Long) {
        val now = clock.nowMillis()
        db.withTransaction {
            val existing = diaryDao.getEntryMeta(entryId)?.let(fieldProtector::unprotectDiaryEntryMeta)
                ?: DiaryEntryMetaEntity(journalEntryId = entryId, notebookId = targetNotebookId)
            saveDiaryEntryMeta(existing.copy(notebookId = targetNotebookId, updatedAtMillis = now))
            val targetNb = diaryDao.getNotebook(targetNotebookId)
            if (targetNb != null) {
                diaryDao.updateNotebook(targetNb.copy(lastActivityAtMillis = now, updatedAtMillis = now))
            }
        }
    }

    suspend fun saveDiaryAttachment(attachment: DiaryAttachmentEntity): Long {
        val now = clock.nowMillis()
        val updated = attachment.copy(updatedAtMillis = now)
        return if (updated.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                diaryDao.upsertAttachment(updated)
            } else {
                db.withTransaction {
                    val newId = diaryDao.upsertAttachment(updated.copy(caption = ""))
                    diaryDao.updateAttachment(fieldProtector.protectDiaryAttachment(updated.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = diaryDao.getAttachment(updated.id)
            diaryDao.upsertAttachment(fieldProtector.protectDiaryAttachment(updated, existingRaw = existingRaw))
        }
    }

    suspend fun deleteDiaryAttachment(id: Long) = diaryDao.deleteAttachment(id)

    suspend fun saveDiaryDecoration(decoration: DiaryDecorationEntity): Long {
        val now = clock.nowMillis()
        val updated = decoration.copy(updatedAtMillis = now)
        return if (updated.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                diaryDao.upsertDecoration(updated)
            } else {
                db.withTransaction {
                    val newId = diaryDao.upsertDecoration(updated.copy(textContent = ""))
                    diaryDao.updateDecoration(fieldProtector.protectDiaryDecoration(updated.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = diaryDao.getDecoration(updated.id)
            diaryDao.upsertDecoration(fieldProtector.protectDiaryDecoration(updated, existingRaw = existingRaw))
        }
    }

    suspend fun deleteDiaryDecoration(id: Long) = diaryDao.deleteDecoration(id)

    suspend fun saveDiarySketch(sketch: DiarySketchEntity): Long {
        val now = clock.nowMillis()
        val updated = sketch.copy(updatedAtMillis = now)
        return if (updated.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                diaryDao.upsertSketch(updated)
            } else {
                db.withTransaction {
                    val newId = diaryDao.upsertSketch(updated.copy(title = "", strokesJson = "[]"))
                    diaryDao.updateSketch(fieldProtector.protectDiarySketch(updated.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = diaryDao.getSketch(updated.id)
            diaryDao.upsertSketch(fieldProtector.protectDiarySketch(updated, existingRaw = existingRaw))
        }
    }

    suspend fun deleteDiarySketch(id: Long) = diaryDao.deleteSketch(id)

    suspend fun saveDiaryBookmark(bookmark: DiaryBookmarkEntity): Long {
        return if (bookmark.id == 0L) {
            if (!fieldProtector.isEncryptionEnabled) {
                diaryDao.upsertBookmark(bookmark)
            } else {
                db.withTransaction {
                    val newId = diaryDao.upsertBookmark(bookmark.copy(label = ""))
                    diaryDao.updateBookmark(fieldProtector.protectDiaryBookmark(bookmark.copy(id = newId)))
                    newId
                }
            }
        } else {
            val existingRaw = diaryDao.getBookmark(bookmark.id)
            diaryDao.upsertBookmark(fieldProtector.protectDiaryBookmark(bookmark, existingRaw = existingRaw))
        }
    }

    suspend fun deleteDiaryBookmark(id: Long) = diaryDao.deleteBookmark(id)

    suspend fun saveDiaryTemplate(template: DiaryTemplateEntity) {
        val updated = template.copy(updatedAtMillis = clock.nowMillis())
        diaryDao.upsertTemplate(fieldProtector.protectDiaryTemplate(updated))
    }

    suspend fun deleteDiaryTemplate(id: String) = diaryDao.deleteTemplate(id)

    suspend fun saveDiaryDraft(draft: DiaryDraftEntity) {
        val updated = draft.copy(updatedAtMillis = clock.nowMillis())
        diaryDao.upsertDraft(fieldProtector.protectDiaryDraft(updated))
    }

    suspend fun deleteDiaryDraft(draftKey: String) = diaryDao.deleteDraft(draftKey)
}

package `in`.evorez.executing.data.repository

import androidx.room.withTransaction
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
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
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.data.templates.TemplateHabitItem
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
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
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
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
    private val rewardTransactionMutex = Mutex()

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
            val newId = habitDao.insert(habit.copy(notes = "", description = ""))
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
        targetDateIso: String = clock.today().toString()
    ): Int {
        return db.withTransaction {
            val existingHabits = habitDao.getActiveHabits()
            val existingByName = existingHabits.associateBy { it.name.trim().lowercase() }
            var order = existingHabits.size
            val routineHabitIds = mutableListOf<Long>()
            var importedCount = 0

            template.habits
                .filter { it.name in selectedHabitNames }
                .forEach { item ->
                    val existing = existingByName[item.name.trim().lowercase()]
                    if (existing != null) {
                        routineHabitIds += existing.id
                    } else {
                        val hid = insertHabitProtected(
                            HabitEntity(
                                name = item.name,
                                description = item.description,
                                category = item.category,
                                iconKey = item.iconKey,
                                type = item.type,
                                targetValue = item.targetValue,
                                unit = item.unit,
                                scheduleType = item.scheduleType,
                                scheduleDaysMask = item.scheduleDaysMask,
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
                .filter { it.startTimeMinutes != null && HabitScheduleEngine.isScheduledOn(it, LocalDate.parse(targetDateIso)) }
                .map { blockDedupKey(it.name, it.startTimeMinutes!!) }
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
                .filter { it.startTimeMinutes != null && HabitScheduleEngine.isScheduledOn(it, LocalDate.parse(targetDateIso)) }
                .map { blockDedupKey(it.name, it.startTimeMinutes!!) }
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
        featureConfig: EntitlementFeatureConfig = EntitlementFeatureConfig(),
        entitlementAuthority: EntitlementAuthority = ProductionEntitlementAuthority
    ): List<RewardRecordEntity> = rewardTransactionMutex.withLock {
        val nowMillis = clock.nowMillis()
        db.withTransaction {
            val current = rewardDao.getAllRewards()
            val entitlementState: EntitlementState = EntitlementResolver.resolve(
                rewardRecords = current,
                billingSnapshot = billingSnapshot,
                featureConfig = featureConfig,
                authority = entitlementAuthority,
                nowMillis = nowMillis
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
        featureConfig: EntitlementFeatureConfig = EntitlementFeatureConfig(),
        entitlementAuthority: EntitlementAuthority = ProductionEntitlementAuthority,
        verificationProvider: RewardVerificationProvider = ProductionRewardVerificationProvider,
        onClaimConsumed: suspend (String) -> Unit = {}
    ): RewardClaimResult = rewardTransactionMutex.withLock {
        val definition = RewardRegistry.findById(rewardId)
            ?: return@withLock RewardClaimResult.Rejected(rewardId, "Unknown reward ID")
        if (definition.autoUnlock) {
            return@withLock RewardClaimResult.AutoUnlockedNotManuallyClaimable(rewardId)
        }
        val requestedTier = definition.entitlementTier
            ?: return@withLock RewardClaimResult.Rejected(rewardId, "Reward has no entitlement tier")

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

            val currentEntitlement = EntitlementResolver.resolve(
                rewardRecords = allRecords,
                billingSnapshot = billingSnapshot,
                featureConfig = featureConfig,
                authority = entitlementAuthority,
                nowMillis = nowMillis
            )
            if (EntitlementResolver.shouldPreserveUnactivatedReward(requestedTier, currentEntitlement)) {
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

            val verificationOutcome = verificationProvider.verifyRewardClaim(
                RewardClaimVerificationRequest(
                    rewardId = rewardId,
                    milestoneId = definition.milestoneId,
                    requestedTier = requestedTier,
                    durationDays = definition.durationDays,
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
                    val expiresAt = activatedAt + (definition.durationDays.toLong() * EntitlementResolver.MILLIS_PER_DAY)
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
}

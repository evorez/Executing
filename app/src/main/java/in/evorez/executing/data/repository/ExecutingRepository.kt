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
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.engine.DisciplineRankingState
import `in`.evorez.executing.domain.engine.EntitlementAuthority
import `in`.evorez.executing.domain.engine.EntitlementFeatureConfig
import `in`.evorez.executing.domain.engine.EntitlementResolver
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.ExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.PlayBillingEntitlementSnapshot
import `in`.evorez.executing.domain.engine.ProductionEntitlementAuthority
import `in`.evorez.executing.domain.engine.ProductionRewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardClaimResult
import `in`.evorez.executing.domain.engine.RewardClaimVerificationOutcome
import `in`.evorez.executing.domain.engine.RewardClaimVerificationRequest
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.RewardVerificationProvider
import `in`.evorez.executing.domain.engine.RewardsEngine
import `in`.evorez.executing.domain.engine.SystemExecutingClock
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

data class HabitMutationOutcome(
    val applied: Boolean,
    val previousLog: HabitLogEntity? = null,
    val blockReason: HabitScheduleEngine.CompletionDateBlockReason = HabitScheduleEngine.CompletionDateBlockReason.ALLOWED
)

class ExecutingRepository(
    private val db: ExecutingDatabase,
    private val clock: ExecutingClock = SystemExecutingClock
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
    fun observeArchivedHabits(): Flow<List<HabitEntity>> = habitDao.observeArchivedHabits()
    fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAllHabits()
    fun observeHabit(id: Long): Flow<HabitEntity?> = habitDao.observeHabit(id)
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForDate(dateIso)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForHabit(habitId)
    fun observeAllLogs(): Flow<List<HabitLogEntity>> = habitLogDao.observeAllLogs()

    suspend fun saveHabit(habit: HabitEntity): Long {
        val normalizedReminder = normalizeHabitForSave(habit)
        return if (normalizedReminder.id == 0L) {
            val nextOrder = habitDao.getActiveHabits().size
            habitDao.insert(normalizedReminder.copy(sortOrder = nextOrder))
        } else {
            habitDao.update(normalizedReminder)
            normalizedReminder.id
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
        habitDao.update(habit.copy(isTopThree = !habit.isTopThree))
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
        return habitDao.insert(
            habit.copy(
                id = 0,
                name = "${habit.name} (Copy)",
                sortOrder = nextOrder,
                createdAtMillis = System.currentTimeMillis()
            )
        )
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
     * at the repository layer. Returns [HabitMutationOutcome] with the previous log for Undo.
     */
    suspend fun toggleHabitCompletionGuarded(
        habit: HabitEntity,
        dateIso: String,
        highestObservedDate: LocalDate? = null
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val prev = db.withTransaction {
            val existing = habitLogDao.getLog(habit.id, dateIso)
            val isCurrentlyDone = existing?.state == HabitDayState.COMPLETED
            val nextState = if (isCurrentlyDone) HabitDayState.PENDING else HabitDayState.COMPLETED
            val nextValue = if (isCurrentlyDone) 0.0 else habit.targetValue.coerceAtLeast(1.0)
            if (nextState == HabitDayState.PENDING) {
                habitLogDao.deleteForHabitOnDate(habit.id, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = nextState,
                        recordedValue = nextValue,
                        note = existing?.note.orEmpty(),
                        updatedAtMillis = clock.nowMillis()
                    )
                )
            }
            existing
        }
        return HabitMutationOutcome(applied = true, previousLog = prev)
    }

    suspend fun toggleHabitCompletion(
        habit: HabitEntity,
        dateIso: String
    ): HabitLogEntity? = toggleHabitCompletionGuarded(habit, dateIso).previousLog

    suspend fun logHabitValueGuarded(
        habit: HabitEntity,
        dateIso: String,
        value: Double,
        note: String = "",
        highestObservedDate: LocalDate? = null
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val sanitized = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val prev = db.withTransaction {
            val existing = habitLogDao.getLog(habit.id, dateIso)
            val state = HabitScheduleEngine.evaluateLogState(habit, sanitized)
            if (state == HabitDayState.PENDING && note.isBlank()) {
                habitLogDao.deleteForHabitOnDate(habit.id, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = sanitized,
                        note = note.ifBlank { existing?.note.orEmpty() },
                        updatedAtMillis = clock.nowMillis()
                    )
                )
            }
            existing
        }
        return HabitMutationOutcome(applied = true, previousLog = prev)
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
        highestObservedDate: LocalDate? = null
    ): HabitMutationOutcome {
        val eligibility = HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate)
        if (!eligibility.allowed) {
            return HabitMutationOutcome(applied = false, blockReason = eligibility.reason)
        }
        val sanitized = if (value.isFinite()) value.coerceAtLeast(0.0) else 0.0
        val prev = db.withTransaction {
            val existing = habitLogDao.getLog(habitId, dateIso)
            if (state == HabitDayState.PENDING) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habitId,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = sanitized,
                        note = existing?.note.orEmpty(),
                        updatedAtMillis = clock.nowMillis()
                    )
                )
            }
            existing
        }
        return HabitMutationOutcome(applied = true, previousLog = prev)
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
        highestObservedDate: LocalDate? = null
    ): Boolean {
        if (!HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed) {
            return false
        }
        db.withTransaction {
            if (previous == null) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(previous)
            }
        }
        return true
    }

    suspend fun addFocusProgressToHabit(
        habitId: Long,
        dateIso: String,
        minutesCompleted: Int,
        highestObservedDate: LocalDate? = null
    ): Boolean {
        if (minutesCompleted <= 0) return false
        if (!HabitScheduleEngine.checkCompletionEligibility(dateIso, clock.today(), highestObservedDate).allowed) {
            return false
        }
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
    fun observeGoal(id: Long): Flow<GoalWithMilestones?> = goalDao.observeGoalWithMilestones(id)

    suspend fun saveGoal(goal: GoalEntity, milestoneTitles: List<String>? = null): Long {
        return db.withTransaction {
            val gid = if (goal.id == 0L) goalDao.insertGoal(goal) else {
                goalDao.updateGoal(goal)
                goal.id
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
    fun observeUnfinishedPastTasks(todayIso: String): Flow<List<TaskEntity>> = taskDao.observeUnfinishedPastTasks(todayIso)
    fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun saveTask(task: TaskEntity): Long = taskDao.insert(task)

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
        val next = !task.isCompleted
        taskDao.update(
            task.copy(
                isCompleted = next,
                completedAtMillis = if (next) clock.nowMillis() else null
            )
        )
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
    fun observeBlocksBetween(startIso: String, endIso: String): Flow<List<PlannerBlockEntity>> =
        plannerDao.observeBlocksBetween(startIso, endIso)
    fun observeAllBlocks(): Flow<List<PlannerBlockEntity>> = plannerDao.observeAllBlocks()

    suspend fun savePlannerBlock(block: PlannerBlockEntity): Long = plannerDao.insert(block)
    suspend fun deletePlannerBlock(id: Long) = plannerDao.delete(id)

    // --- Journal & Daily Debrief ---
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>> = journalDao.observeAllEntries()
    fun observeJournalForDate(dateIso: String): Flow<List<JournalEntryEntity>> = journalDao.observeEntriesForDate(dateIso)

    suspend fun saveJournalEntry(entry: JournalEntryEntity): Long {
        return journalDao.upsert(entry.copy(updatedAtMillis = System.currentTimeMillis()))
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
        return journalDao.upsert(
            JournalEntryEntity(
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
        )
    }

    suspend fun deleteJournalEntry(id: Long) = journalDao.delete(id)

    // --- Trackers ---
    fun observeAllTrackers(): Flow<List<PersonalTrackerEntity>> = trackerDao.observeAllTrackers()
    fun observeEnabledTrackers(): Flow<List<PersonalTrackerEntity>> = trackerDao.observeEnabledTrackers()
    fun observeTrackerLogsForDate(dateIso: String): Flow<List<TrackerLogEntity>> = trackerDao.observeLogsForDate(dateIso)
    fun observeAllTrackerLogs(): Flow<List<TrackerLogEntity>> = trackerDao.observeAllTrackerLogs()

    suspend fun setTrackerEnabled(tracker: PersonalTrackerEntity, enabled: Boolean) {
        trackerDao.updateTracker(tracker.copy(isEnabled = enabled))
    }

    suspend fun saveCustomTracker(tracker: PersonalTrackerEntity): Long = trackerDao.upsertTracker(tracker)
    suspend fun deleteCustomTracker(id: Long) = trackerDao.deleteCustomTracker(id)

    suspend fun logTrackerValue(trackerId: Long, dateIso: String, value: Double, note: String = "") {
        val existing = trackerDao.getLog(trackerId, dateIso)
        trackerDao.upsertLog(
            TrackerLogEntity(
                id = existing?.id ?: 0,
                trackerId = trackerId,
                dateIso = dateIso,
                value = value,
                note = note.ifBlank { existing?.note.orEmpty() },
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTrackerLog(trackerId: Long, dateIso: String) {
        trackerDao.deleteLog(trackerId, dateIso)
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
                        val hid = habitDao.insert(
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
    suspend fun getReview(periodKey: String, reviewType: String): ReviewRecordEntity? =
        reviewDao.getReview(periodKey, reviewType)
    suspend fun saveReview(review: ReviewRecordEntity): Long = reviewDao.upsert(review)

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

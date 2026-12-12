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
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.RoutineWithHabits
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.templates.StarterTemplate
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class ExecutingRepository(private val db: ExecutingDatabase) {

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

    // --- Habits ---
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActiveHabits()
    fun observeArchivedHabits(): Flow<List<HabitEntity>> = habitDao.observeArchivedHabits()
    fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAllHabits()
    fun observeHabit(id: Long): Flow<HabitEntity?> = habitDao.observeHabit(id)
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForDate(dateIso)
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> = habitLogDao.observeLogsForHabit(habitId)
    fun observeAllLogs(): Flow<List<HabitLogEntity>> = habitLogDao.observeAllLogs()

    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) {
            val nextOrder = habitDao.getActiveHabits().size
            habitDao.insert(habit.copy(sortOrder = nextOrder))
        } else {
            habitDao.update(habit)
            habit.id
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
     * Toggles a boolean/avoidance habit or logs an exact state.
     * Returns previous HabitLogEntity (nullable) so callers can offer instant Undo!
     */
    suspend fun toggleHabitCompletion(
        habit: HabitEntity,
        dateIso: String
    ): HabitLogEntity? {
        return db.withTransaction {
            val prev = habitLogDao.getLog(habit.id, dateIso)
            val isCurrentlyDone = prev?.state == HabitDayState.COMPLETED
            val nextState = if (isCurrentlyDone) HabitDayState.PENDING else HabitDayState.COMPLETED
            val nextValue = if (isCurrentlyDone) 0.0 else habit.targetValue.coerceAtLeast(1.0)
            if (nextState == HabitDayState.PENDING) {
                habitLogDao.deleteForHabitOnDate(habit.id, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = prev?.id ?: 0,
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = nextState,
                        recordedValue = nextValue,
                        note = prev?.note.orEmpty(),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            prev
        }
    }

    suspend fun logHabitValue(
        habit: HabitEntity,
        dateIso: String,
        value: Double,
        note: String = ""
    ): HabitLogEntity? {
        return db.withTransaction {
            val prev = habitLogDao.getLog(habit.id, dateIso)
            val safeValue = value.coerceAtLeast(0.0)
            val state = HabitScheduleEngine.evaluateLogState(habit, safeValue)
            if (state == HabitDayState.PENDING && note.isBlank()) {
                habitLogDao.deleteForHabitOnDate(habit.id, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = prev?.id ?: 0,
                        habitId = habit.id,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = safeValue,
                        note = note.ifBlank { prev?.note.orEmpty() },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            prev
        }
    }

    suspend fun setHabitExplicitState(
        habitId: Long,
        dateIso: String,
        state: HabitDayState,
        value: Double = 0.0
    ): HabitLogEntity? {
        return db.withTransaction {
            val prev = habitLogDao.getLog(habitId, dateIso)
            if (state == HabitDayState.PENDING) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(
                    HabitLogEntity(
                        id = prev?.id ?: 0,
                        habitId = habitId,
                        dateIso = dateIso,
                        state = state,
                        recordedValue = value,
                        note = prev?.note.orEmpty(),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            prev
        }
    }

    suspend fun restoreHabitLog(habitId: Long, dateIso: String, previous: HabitLogEntity?) {
        db.withTransaction {
            if (previous == null) {
                habitLogDao.deleteForHabitOnDate(habitId, dateIso)
            } else {
                habitLogDao.upsert(previous)
            }
        }
    }

    suspend fun addFocusProgressToHabit(habitId: Long, dateIso: String, minutesCompleted: Int) {
        if (minutesCompleted <= 0) return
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
                            note = existing?.note.orEmpty()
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
                            note = existing?.note.orEmpty()
                        )
                    )
                }
                HabitType.NUMERICAL, HabitType.AVOIDANCE -> Unit
            }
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
    suspend fun toggleTask(task: TaskEntity) {
        val next = !task.isCompleted
        taskDao.update(
            task.copy(
                isCompleted = next,
                completedAtMillis = if (next) System.currentTimeMillis() else null
            )
        )
    }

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
        targetDateIso: String = LocalDate.now().toString()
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

            val existingBlocks = plannerDao.getBlocksForDate(targetDateIso)
                .map { blockDedupKey(it.title, it.startMinutes) }
                .toMutableSet()
            template.timeBlocks
                .filter { it.title in selectedBlockTitles }
                .forEach { b ->
                    val key = blockDedupKey(b.title, b.startMinutes)
                    if (existingBlocks.add(key)) {
                        plannerDao.insert(
                            PlannerBlockEntity(
                                title = b.title,
                                category = b.category,
                                dateIso = targetDateIso,
                                startMinutes = b.startMinutes,
                                endMinutes = b.endMinutes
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
            val existingBlocks = plannerDao.getBlocksForDate(targetDateIso)
                .map { blockDedupKey(it.title, it.startMinutes) }
                .toMutableSet()
            var addedCount = 0
            template.timeBlocks.forEach { b ->
                val key = blockDedupKey(b.title, b.startMinutes)
                if (existingBlocks.add(key)) {
                    plannerDao.insert(
                        PlannerBlockEntity(
                            title = b.title,
                            category = b.category,
                            dateIso = targetDateIso,
                            startMinutes = b.startMinutes,
                            endMinutes = b.endMinutes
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
}

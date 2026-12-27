package `in`.evorez.executing.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY id DESC")
    fun observeArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeHabit(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabit(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE (reminderEnabled = 1 OR reminderMode != 'NONE') AND isArchived = 0")
    suspend fun getHabitsWithReminders(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE linkedTrackerId = :trackerId AND isArchived = 0")
    suspend fun getHabitsLinkedToTracker(trackerId: Long): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(habit: HabitEntity): Long

    @Transaction
    suspend fun insert(habit: HabitEntity): Long {
        if (habit.id > 0L && getHabit(habit.id) != null) {
            update(habit)
            return habit.id
        }
        val inserted = insertIgnore(habit)
        if (inserted != -1L) return inserted
        update(habit)
        return habit.id
    }

    @Transaction
    suspend fun insertAll(habits: List<HabitEntity>): List<Long> = habits.map { insert(it) }

    @Update
    suspend fun update(habit: HabitEntity)

    @Query("UPDATE habits SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE habits SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Delete
    suspend fun delete(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HabitLogDao {
    @Query("SELECT * FROM habit_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE dateIso BETWEEN :startIso AND :endIso")
    fun observeLogsBetween(startIso: String, endIso: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY dateIso DESC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY dateIso DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE dateIso = :dateIso")
    suspend fun getLogsForDate(dateIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE dateIso >= :fromIso")
    suspend fun getLogsFromDate(fromIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateIso >= :fromIso")
    suspend fun getLogsForHabitFromDate(habitId: Long, fromIso: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLog(habitId: Long, dateIso: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogIgnore(log: HabitLogEntity): Long

    @Update
    suspend fun updateLog(log: HabitLogEntity)

    @Transaction
    suspend fun upsert(log: HabitLogEntity): Long {
        val existing = if (log.id > 0L) getLog(log.habitId, log.dateIso) ?: return insertLogIgnore(log) else getLog(log.habitId, log.dateIso)
        return if (existing != null) {
            updateLog(log.copy(id = existing.id))
            existing.id
        } else {
            val inserted = insertLogIgnore(log)
            if (inserted != -1L) inserted else {
                val fallback = getLog(log.habitId, log.dateIso)
                if (fallback != null) {
                    updateLog(log.copy(id = fallback.id))
                    fallback.id
                } else -1L
            }
        }
    }

    @Transaction
    suspend fun insertAll(logs: List<HabitLogEntity>) {
        logs.forEach { upsert(it) }
    }

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteForHabitOnDate(habitId: Long, dateIso: String)

    @Query("SELECT COUNT(*) FROM habit_logs WHERE habitId = :habitId")
    suspend fun countLogsForHabit(habitId: Long): Int
}

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    fun observeRoutinesWithHabits(): Flow<List<RoutineWithHabits>>

    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_habit_cross_ref ORDER BY routineId ASC, orderIndex ASC")
    fun observeCrossRefs(): Flow<List<RoutineHabitCrossRef>>

    @Query("SELECT * FROM routine_habit_cross_ref ORDER BY routineId ASC, orderIndex ASC")
    suspend fun getAllCrossRefs(): List<RoutineHabitCrossRef>

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutine(id: Long): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoutineIgnore(routine: RoutineEntity): Long

    @Transaction
    suspend fun insertRoutine(routine: RoutineEntity): Long {
        if (routine.id > 0L && getRoutine(routine.id) != null) {
            updateRoutine(routine)
            return routine.id
        }
        val inserted = insertRoutineIgnore(routine)
        if (inserted != -1L) return inserted
        updateRoutine(routine)
        return routine.id
    }

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRef(ref: RoutineHabitCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(refs: List<RoutineHabitCrossRef>)

    @Query("DELETE FROM routine_habit_cross_ref WHERE routineId = :routineId")
    suspend fun clearRoutineHabits(routineId: Long)

    @Transaction
    suspend fun replaceRoutineHabits(routineId: Long, habitIds: List<Long>) {
        clearRoutineHabits(routineId)
        insertCrossRefs(habitIds.distinct().mapIndexed { idx, hid ->
            RoutineHabitCrossRef(routineId = routineId, habitId = hid, orderIndex = idx)
        })
    }

    @Transaction
    suspend fun replaceRoutineSteps(routineId: Long, steps: List<RoutineHabitCrossRef>) {
        clearRoutineHabits(routineId)
        insertCrossRefs(steps.distinctBy { it.habitId }.mapIndexed { idx, ref ->
            ref.copy(routineId = routineId, orderIndex = idx)
        })
    }
}

@Dao
interface GoalDao {
    @Transaction
    @Query("SELECT * FROM goals WHERE isArchived = 0 ORDER BY isCompleted ASC, id DESC")
    fun observeActiveGoalsWithMilestones(): Flow<List<GoalWithMilestones>>

    @Transaction
    @Query("SELECT * FROM goals WHERE id = :id")
    fun observeGoalWithMilestones(id: Long): Flow<GoalWithMilestones?>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoals(): List<GoalEntity>

    @Query("SELECT * FROM milestones ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoal(id: Long): GoalEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGoalIgnore(goal: GoalEntity): Long

    @Transaction
    suspend fun insertGoal(goal: GoalEntity): Long {
        if (goal.id > 0L && getGoal(goal.id) != null) {
            updateGoal(goal)
            return goal.id
        }
        val inserted = insertGoalIgnore(goal)
        if (inserted != -1L) return inserted
        updateGoal(goal)
        return goal.id
    }

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: MilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<MilestoneEntity>)

    @Update
    suspend fun updateMilestone(milestone: MilestoneEntity)

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestone(id: Long)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dateIso = :dateIso ORDER BY isTopThree DESC, priorityOrder ASC, id ASC")
    fun observeTasksForDate(dateIso: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dateIso < :todayIso AND isCompleted = 0 ORDER BY dateIso DESC, priorityOrder ASC")
    fun observeUnfinishedPastTasks(todayIso: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY dateIso DESC, id DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE dateIso = :dateIso ORDER BY isTopThree DESC, priorityOrder ASC, id ASC")
    suspend fun getTasksForDate(dateIso: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTask(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(task: TaskEntity): Long

    @Transaction
    suspend fun insert(task: TaskEntity): Long {
        if (task.id > 0L && getTask(task.id) != null) {
            update(task)
            return task.id
        }
        val inserted = insertIgnore(task)
        if (inserted != -1L) return inserted
        update(task)
        return task.id
    }

    @Transaction
    suspend fun insertAll(tasks: List<TaskEntity>) {
        tasks.forEach { insert(it) }
    }

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PlannerBlockDao {
    @Query("SELECT * FROM planner_blocks WHERE dateIso = :dateIso ORDER BY startMinutes ASC")
    fun observeBlocksForDate(dateIso: String): Flow<List<PlannerBlockEntity>>

    @Query("SELECT * FROM planner_blocks WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC, startMinutes ASC")
    fun observeBlocksBetween(startIso: String, endIso: String): Flow<List<PlannerBlockEntity>>

    @Query("SELECT * FROM planner_blocks ORDER BY dateIso DESC, startMinutes ASC")
    fun observeAllBlocks(): Flow<List<PlannerBlockEntity>>

    @Query("SELECT * FROM planner_blocks")
    suspend fun getAllBlocks(): List<PlannerBlockEntity>

    @Query("SELECT * FROM planner_blocks WHERE dateIso = :dateIso ORDER BY startMinutes ASC")
    suspend fun getBlocksForDate(dateIso: String): List<PlannerBlockEntity>

    @Query("SELECT * FROM planner_blocks WHERE reminderEnabled = 1 AND dateIso >= :fromIso")
    suspend fun getUpcomingReminderBlocks(fromIso: String): List<PlannerBlockEntity>

    @Query("SELECT * FROM planner_blocks WHERE id = :id LIMIT 1")
    suspend fun getBlock(id: Long): PlannerBlockEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(block: PlannerBlockEntity): Long

    @Transaction
    suspend fun insert(block: PlannerBlockEntity): Long {
        if (block.id > 0L && getBlock(block.id) != null) {
            update(block)
            return block.id
        }
        val inserted = insertIgnore(block)
        if (inserted != -1L) return inserted
        update(block)
        return block.id
    }

    @Transaction
    suspend fun insertAll(blocks: List<PlannerBlockEntity>) {
        blocks.forEach { insert(it) }
    }

    @Update
    suspend fun update(block: PlannerBlockEntity)

    @Query("DELETE FROM planner_blocks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC, updatedAtMillis DESC")
    fun observeAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateIso = :dateIso ORDER BY updatedAtMillis DESC")
    fun observeEntriesForDate(dateIso: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateIso = :dateIso AND isDailyDebrief = 1 LIMIT 1")
    suspend fun getDebriefForDate(dateIso: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    suspend fun getEntry(id: Long): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries")
    suspend fun getAllEntries(): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE dateIso = :dateIso ORDER BY updatedAtMillis DESC")
    suspend fun getEntriesForDate(dateIso: String): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntryIgnore(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: JournalEntryEntity)

    @Transaction
    suspend fun upsert(entry: JournalEntryEntity): Long {
        if (entry.id > 0L && getEntry(entry.id) != null) {
            updateEntry(entry)
            return entry.id
        }
        val inserted = insertEntryIgnore(entry)
        if (inserted != -1L) return inserted
        updateEntry(entry)
        return entry.id
    }

    @Transaction
    suspend fun insertAll(entries: List<JournalEntryEntity>) {
        entries.forEach { upsert(it) }
    }

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface PersonalTrackerDao {
    @Query("SELECT * FROM personal_trackers ORDER BY sortOrder ASC, id ASC")
    fun observeAllTrackers(): Flow<List<PersonalTrackerEntity>>

    @Query("SELECT * FROM personal_trackers WHERE isEnabled = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeEnabledTrackers(): Flow<List<PersonalTrackerEntity>>

    @Query("SELECT * FROM personal_trackers")
    suspend fun getAllTrackers(): List<PersonalTrackerEntity>

    @Query("SELECT * FROM personal_trackers WHERE id = :id LIMIT 1")
    suspend fun getTracker(id: Long): PersonalTrackerEntity?

    @Query("SELECT * FROM personal_trackers WHERE key = :key LIMIT 1")
    suspend fun getTrackerByKey(key: String): PersonalTrackerEntity?

    @Query("SELECT * FROM tracker_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<TrackerLogEntity>>

    @Query("SELECT * FROM tracker_logs ORDER BY dateIso DESC")
    fun observeAllTrackerLogs(): Flow<List<TrackerLogEntity>>

    @Query("SELECT * FROM tracker_logs")
    suspend fun getAllTrackerLogs(): List<TrackerLogEntity>

    @Query("SELECT * FROM tracker_logs WHERE dateIso = :dateIso")
    suspend fun getLogsForDate(dateIso: String): List<TrackerLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrackerIgnore(tracker: PersonalTrackerEntity): Long

    @Transaction
    suspend fun upsertTracker(tracker: PersonalTrackerEntity): Long {
        val existingById = if (tracker.id > 0L) getTracker(tracker.id) else null
        val existing = existingById ?: getTrackerByKey(tracker.key)
        if (existing != null) {
            updateTracker(tracker.copy(id = existing.id))
            return existing.id
        }
        val inserted = insertTrackerIgnore(tracker)
        if (inserted != -1L) return inserted
        val fallback = getTrackerByKey(tracker.key)
        return if (fallback != null) {
            updateTracker(tracker.copy(id = fallback.id))
            fallback.id
        } else -1L
    }

    @Update
    suspend fun updateTracker(tracker: PersonalTrackerEntity)

    @Query("DELETE FROM personal_trackers WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomTracker(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogIgnore(log: TrackerLogEntity): Long

    @Update
    suspend fun updateLog(log: TrackerLogEntity)

    @Transaction
    suspend fun upsertLog(log: TrackerLogEntity): Long {
        val existing = getLog(log.trackerId, log.dateIso)
        return if (existing != null) {
            updateLog(log.copy(id = existing.id))
            existing.id
        } else {
            val inserted = insertLogIgnore(log)
            if (inserted != -1L) inserted else {
                val fallback = getLog(log.trackerId, log.dateIso)
                if (fallback != null) {
                    updateLog(log.copy(id = fallback.id))
                    fallback.id
                } else -1L
            }
        }
    }

    @Transaction
    suspend fun insertLogs(logs: List<TrackerLogEntity>) {
        logs.forEach { upsertLog(it) }
    }

    @Query("SELECT * FROM tracker_logs WHERE trackerId = :trackerId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLog(trackerId: Long, dateIso: String): TrackerLogEntity?

    @Query("DELETE FROM tracker_logs WHERE trackerId = :trackerId AND dateIso = :dateIso")
    suspend fun deleteLog(trackerId: Long, dateIso: String)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE dateIso = :dateIso ORDER BY startedAtMillis DESC")
    fun observeSessionsForDate(dateIso: String): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE startedAtMillis = :startedAtMillis AND phase = :phase")
    suspend fun countByStartAndPhase(startedAtMillis: Long, phase: `in`.evorez.executing.domain.model.FocusSessionPhase): Int

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CustomTemplateDao {
    @Query("SELECT * FROM custom_templates ORDER BY id DESC")
    fun observeTemplates(): Flow<List<CustomTemplateEntity>>

    @Query("SELECT * FROM custom_templates")
    suspend fun getAllTemplates(): List<CustomTemplateEntity>

    @Query("SELECT * FROM custom_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplate(id: Long): CustomTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: CustomTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<CustomTemplateEntity>)

    @Query("DELETE FROM custom_templates WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ReviewRecordDao {
    @Query("SELECT * FROM review_records ORDER BY periodKey DESC")
    fun observeAllReviews(): Flow<List<ReviewRecordEntity>>

    @Query("SELECT * FROM review_records WHERE periodKey = :periodKey AND reviewType = :reviewType LIMIT 1")
    suspend fun getReview(periodKey: String, reviewType: String): ReviewRecordEntity?

    @Query("SELECT * FROM review_records")
    suspend fun getAllReviews(): List<ReviewRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: ReviewRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<ReviewRecordEntity>)
}

@Dao
interface RewardDao {
    @Query("SELECT * FROM reward_records ORDER BY rewardId ASC")
    fun observeAllRewards(): Flow<List<RewardRecordEntity>>

    @Query("SELECT * FROM reward_records ORDER BY rewardId ASC")
    suspend fun getAllRewards(): List<RewardRecordEntity>

    @Query("SELECT * FROM reward_records WHERE rewardId = :rewardId LIMIT 1")
    suspend fun getReward(rewardId: String): RewardRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reward: RewardRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rewards: List<RewardRecordEntity>)
}

@Dao
interface InboxDao {
    @Query("SELECT * FROM inbox_items ORDER BY isPinned DESC, createdAtMillis DESC, id DESC")
    fun observeAllItems(): Flow<List<InboxItemEntity>>

    @Query("SELECT COUNT(*) FROM inbox_items")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM inbox_items ORDER BY isPinned DESC, createdAtMillis DESC, id DESC")
    suspend fun getAllItems(): List<InboxItemEntity>

    @Query("SELECT * FROM inbox_items WHERE id = :id LIMIT 1")
    suspend fun getItem(id: Long): InboxItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: InboxItemEntity): Long

    @Transaction
    suspend fun insert(item: InboxItemEntity): Long {
        if (item.id > 0L && getItem(item.id) != null) {
            update(item)
            return item.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        update(item)
        return item.id
    }

    @Transaction
    suspend fun insertAll(items: List<InboxItemEntity>): List<Long> = items.map { insert(it) }

    @Update
    suspend fun update(item: InboxItemEntity)

    @Query("DELETE FROM inbox_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM inbox_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetable_batches ORDER BY isArchived ASC, createdAtMillis DESC, id DESC")
    fun observeBatches(): Flow<List<TimetableBatchEntity>>

    @Query("SELECT * FROM timetable_batches ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllBatches(): List<TimetableBatchEntity>

    @Query("SELECT * FROM timetable_batches WHERE id = :id LIMIT 1")
    suspend fun getBatch(id: Long): TimetableBatchEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBatchIgnore(batch: TimetableBatchEntity): Long

    @Transaction
    suspend fun insertBatch(batch: TimetableBatchEntity): Long {
        if (batch.id > 0L && getBatch(batch.id) != null) {
            updateBatch(batch)
            return batch.id
        }
        val inserted = insertBatchIgnore(batch)
        if (inserted != -1L) return inserted
        updateBatch(batch)
        return batch.id
    }

    @Update
    suspend fun updateBatch(batch: TimetableBatchEntity)

    @Query("DELETE FROM timetable_batches WHERE id = :batchId")
    suspend fun deleteBatch(batchId: Long)

    @Query("SELECT * FROM timetable_entries ORDER BY dayOfWeek ASC, startMinutes ASC, id ASC")
    fun observeAllEntries(): Flow<List<TimetableEntryEntity>>

    @Query("SELECT * FROM timetable_entries WHERE batchId = :batchId ORDER BY dayOfWeek ASC, startMinutes ASC, id ASC")
    suspend fun getEntriesForBatch(batchId: Long): List<TimetableEntryEntity>

    @Query("SELECT * FROM timetable_entries ORDER BY dayOfWeek ASC, startMinutes ASC, id ASC")
    suspend fun getAllEntries(): List<TimetableEntryEntity>

    @Query("SELECT * FROM timetable_entries WHERE id = :id LIMIT 1")
    suspend fun getEntry(id: Long): TimetableEntryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntryIgnore(entry: TimetableEntryEntity): Long

    @Transaction
    suspend fun insertEntry(entry: TimetableEntryEntity): Long {
        if (entry.id > 0L && getEntry(entry.id) != null) {
            updateEntry(entry)
            return entry.id
        }
        val inserted = insertEntryIgnore(entry)
        if (inserted != -1L) return inserted
        updateEntry(entry)
        return entry.id
    }

    @Transaction
    suspend fun insertAllEntries(entries: List<TimetableEntryEntity>): List<Long> =
        entries.map { insertEntry(it) }

    @Update
    suspend fun updateEntry(entry: TimetableEntryEntity)

    @Query("DELETE FROM timetable_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: Long)

    @Query("SELECT * FROM timetable_occurrence_overrides ORDER BY dateIso ASC, id ASC")
    fun observeAllOverrides(): Flow<List<TimetableOccurrenceOverrideEntity>>

    @Query("SELECT * FROM timetable_occurrence_overrides ORDER BY dateIso ASC, id ASC")
    suspend fun getAllOverrides(): List<TimetableOccurrenceOverrideEntity>

    @Query("SELECT * FROM timetable_occurrence_overrides WHERE entryId = :entryId AND dateIso = :dateIso LIMIT 1")
    suspend fun getOverride(entryId: Long, dateIso: String): TimetableOccurrenceOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOverrideIgnore(ov: TimetableOccurrenceOverrideEntity): Long

    @Update
    suspend fun updateOverride(ov: TimetableOccurrenceOverrideEntity)

    @Transaction
    suspend fun upsertOverride(ov: TimetableOccurrenceOverrideEntity): Long {
        val existing = getOverride(ov.entryId, ov.dateIso)
        return if (existing != null) {
            updateOverride(ov.copy(id = existing.id))
            existing.id
        } else {
            val inserted = insertOverrideIgnore(ov)
            if (inserted != -1L) inserted else {
                val fallback = getOverride(ov.entryId, ov.dateIso)
                if (fallback != null) {
                    updateOverride(ov.copy(id = fallback.id))
                    fallback.id
                } else -1L
            }
        }
    }

    @Query("DELETE FROM timetable_occurrence_overrides WHERE entryId = :entryId AND dateIso = :dateIso")
    suspend fun deleteOverride(entryId: Long, dateIso: String)
}

@Dao
interface VoiceJournalDao {
    @Query("SELECT * FROM voice_journal_attachments ORDER BY createdAtMillis DESC, id DESC")
    fun observeAllAttachments(): Flow<List<VoiceJournalAttachmentEntity>>

    @Query("SELECT * FROM voice_journal_attachments WHERE journalEntryId = :journalEntryId ORDER BY createdAtMillis ASC, id ASC")
    fun observeForEntry(journalEntryId: Long): Flow<List<VoiceJournalAttachmentEntity>>

    @Query("SELECT * FROM voice_journal_attachments WHERE journalEntryId = :journalEntryId ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getForEntry(journalEntryId: Long): List<VoiceJournalAttachmentEntity>

    @Query("SELECT * FROM voice_journal_attachments ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllAttachments(): List<VoiceJournalAttachmentEntity>

    @Query("SELECT * FROM voice_journal_attachments WHERE id = :id LIMIT 1")
    suspend fun getAttachment(id: Long): VoiceJournalAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: VoiceJournalAttachmentEntity): Long

    @Update
    suspend fun update(item: VoiceJournalAttachmentEntity)

    @Transaction
    suspend fun upsert(item: VoiceJournalAttachmentEntity): Long {
        if (item.id > 0L && getAttachment(item.id) != null) {
            update(item)
            return item.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        update(item)
        return item.id
    }

    @Transaction
    suspend fun insertAll(items: List<VoiceJournalAttachmentEntity>) {
        items.forEach { upsert(it) }
    }

    @Query("DELETE FROM voice_journal_attachments WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CommitmentChallengeDao {
    @Query("SELECT * FROM commitment_challenges ORDER BY triggeredAtMillis DESC, id DESC")
    fun observeAllChallenges(): Flow<List<CommitmentChallengeEntity>>

    @Query("SELECT * FROM commitment_challenges ORDER BY triggeredAtMillis DESC, id DESC")
    suspend fun getAllChallenges(): List<CommitmentChallengeEntity>

    @Query("SELECT * FROM commitment_challenges WHERE habitId = :habitId AND missedDateIso = :missedDateIso LIMIT 1")
    suspend fun getForHabitAndDate(habitId: Long, missedDateIso: String): CommitmentChallengeEntity?

    @Query("SELECT * FROM commitment_challenges WHERE id = :id LIMIT 1")
    suspend fun getChallenge(id: Long): CommitmentChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: CommitmentChallengeEntity): Long

    @Update
    suspend fun update(item: CommitmentChallengeEntity)

    @Transaction
    suspend fun upsert(item: CommitmentChallengeEntity): Long {
        val existingById = if (item.id > 0L) getChallenge(item.id) else null
        val existing = existingById ?: getForHabitAndDate(item.habitId, item.missedDateIso)
        if (existing != null) {
            update(item.copy(id = existing.id))
            return existing.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        val fallback = getForHabitAndDate(item.habitId, item.missedDateIso)
        return if (fallback != null) {
            update(item.copy(id = fallback.id))
            fallback.id
        } else -1L
    }

    @Transaction
    suspend fun insertAll(items: List<CommitmentChallengeEntity>) {
        items.forEach { upsert(it) }
    }

    @Query("DELETE FROM commitment_challenges WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GuidedProgramDao {
    @Query("SELECT * FROM guided_program_enrollments ORDER BY startedAtMillis DESC, id DESC")
    fun observeAllEnrollments(): Flow<List<GuidedProgramEnrollmentEntity>>

    @Query("SELECT * FROM guided_program_enrollments ORDER BY startedAtMillis DESC, id DESC")
    suspend fun getAllEnrollments(): List<GuidedProgramEnrollmentEntity>

    @Query("SELECT * FROM guided_program_enrollments WHERE id = :id LIMIT 1")
    suspend fun getEnrollment(id: Long): GuidedProgramEnrollmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: GuidedProgramEnrollmentEntity): Long

    @Update
    suspend fun update(item: GuidedProgramEnrollmentEntity)

    @Transaction
    suspend fun upsert(item: GuidedProgramEnrollmentEntity): Long {
        if (item.id > 0L && getEnrollment(item.id) != null) {
            update(item)
            return item.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        update(item)
        return item.id
    }

    @Transaction
    suspend fun insertAll(items: List<GuidedProgramEnrollmentEntity>) {
        items.forEach { upsert(it) }
    }

    @Query("DELETE FROM guided_program_enrollments WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RewardLedgerDao {
    @Query("SELECT * FROM reward_ledger ORDER BY createdAtMillis DESC")
    fun observeAllEntries(): Flow<List<RewardLedgerEntryEntity>>

    @Query("SELECT * FROM reward_ledger ORDER BY createdAtMillis DESC")
    suspend fun getAllEntries(): List<RewardLedgerEntryEntity>

    @Query("SELECT * FROM reward_ledger WHERE ledgerKey = :ledgerKey LIMIT 1")
    suspend fun getEntry(ledgerKey: String): RewardLedgerEntryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entry: RewardLedgerEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: RewardLedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<RewardLedgerEntryEntity>)

    @Query("UPDATE reward_ledger SET isRevoked = :revoked, updatedAtMillis = :updatedAtMillis WHERE ledgerKey = :ledgerKey")
    suspend fun setRevoked(ledgerKey: String, revoked: Boolean, updatedAtMillis: Long)
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM book_reading_states ORDER BY lastOpenedAtMillis DESC")
    fun observeAllReadingStates(): Flow<List<BookReadingStateEntity>>

    @Query("SELECT * FROM book_reading_states")
    suspend fun getAllReadingStates(): List<BookReadingStateEntity>

    @Query("SELECT * FROM book_reading_states WHERE bookId = :bookId LIMIT 1")
    suspend fun getReadingState(bookId: String): BookReadingStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingState(state: BookReadingStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReadingStates(states: List<BookReadingStateEntity>)

    @Query("UPDATE book_reading_states SET lastOpenedAtMillis = NULL, anchorSectionId = '', anchorParagraphIndex = 0, anchorCharOffset = 0, progressPercent = 0.0, isCompleted = 0, completedAtMillis = NULL WHERE bookId = :bookId")
    suspend fun markUnread(bookId: String)

    @Query("UPDATE book_reading_states SET lastOpenedAtMillis = NULL")
    suspend fun clearReadingHistory()

    @Query("SELECT * FROM book_highlights ORDER BY createdAtMillis DESC")
    fun observeAllHighlights(): Flow<List<BookHighlightEntity>>

    @Query("SELECT * FROM book_highlights WHERE bookId = :bookId ORDER BY createdAtMillis DESC")
    fun observeHighlightsForBook(bookId: String): Flow<List<BookHighlightEntity>>

    @Query("SELECT * FROM book_highlights")
    suspend fun getAllHighlights(): List<BookHighlightEntity>

    @Query("SELECT * FROM book_highlights WHERE id = :id LIMIT 1")
    suspend fun getHighlight(id: Long): BookHighlightEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHighlightIgnore(item: BookHighlightEntity): Long

    @Update
    suspend fun updateHighlight(item: BookHighlightEntity)

    @Transaction
    suspend fun upsertHighlight(item: BookHighlightEntity): Long {
        if (item.id > 0L && getHighlight(item.id) != null) {
            updateHighlight(item)
            return item.id
        }
        val inserted = insertHighlightIgnore(item)
        if (inserted != -1L) return inserted
        updateHighlight(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllHighlights(items: List<BookHighlightEntity>) {
        items.forEach { upsertHighlight(it) }
    }

    @Query("DELETE FROM book_highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Long)

    @Query("SELECT * FROM book_bookmarks ORDER BY createdAtMillis DESC")
    fun observeAllBookmarks(): Flow<List<BookBookmarkEntity>>

    @Query("SELECT * FROM book_bookmarks WHERE bookId = :bookId ORDER BY createdAtMillis DESC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookBookmarkEntity>>

    @Query("SELECT * FROM book_bookmarks")
    suspend fun getAllBookmarks(): List<BookBookmarkEntity>

    @Query("SELECT * FROM book_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: Long): BookBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmarkIgnore(item: BookBookmarkEntity): Long

    @Update
    suspend fun updateBookmark(item: BookBookmarkEntity)

    @Transaction
    suspend fun upsertBookmark(item: BookBookmarkEntity): Long {
        if (item.id > 0L && getBookmark(item.id) != null) {
            updateBookmark(item)
            return item.id
        }
        val inserted = insertBookmarkIgnore(item)
        if (inserted != -1L) return inserted
        updateBookmark(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllBookmarks(items: List<BookBookmarkEntity>) {
        items.forEach { upsertBookmark(it) }
    }

    @Query("DELETE FROM book_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM book_reading_sessions ORDER BY startedAtMillis DESC")
    fun observeAllReadingSessions(): Flow<List<BookReadingSessionEntity>>

    @Query("SELECT * FROM book_reading_sessions")
    suspend fun getAllReadingSessions(): List<BookReadingSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingSession(session: BookReadingSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReadingSessions(sessions: List<BookReadingSessionEntity>)

    @Query("DELETE FROM book_reading_sessions")
    suspend fun clearReadingSessions()

    @Query("SELECT * FROM book_applied_actions ORDER BY createdAtMillis DESC")
    fun observeAllAppliedActions(): Flow<List<BookAppliedActionEntity>>

    @Query("SELECT * FROM book_applied_actions")
    suspend fun getAllAppliedActions(): List<BookAppliedActionEntity>

    @Query("SELECT * FROM book_applied_actions WHERE bookId = :bookId AND lessonKey = :lessonKey LIMIT 1")
    suspend fun findAppliedAction(bookId: String, lessonKey: String): BookAppliedActionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAppliedActionIgnore(action: BookAppliedActionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAppliedActions(actions: List<BookAppliedActionEntity>)
}

@Dao
interface DiaryDao {
    // --- Notebooks ---
    @Query("SELECT * FROM diary_notebooks ORDER BY isPinned DESC, sortOrder ASC, lastActivityAtMillis DESC")
    fun observeAllNotebooks(): Flow<List<DiaryNotebookEntity>>

    @Query("SELECT * FROM diary_notebooks")
    suspend fun getAllNotebooks(): List<DiaryNotebookEntity>

    @Query("SELECT * FROM diary_notebooks WHERE id = :id LIMIT 1")
    suspend fun getNotebook(id: Long): DiaryNotebookEntity?

    @Query("SELECT * FROM diary_notebooks WHERE slug = :slug LIMIT 1")
    suspend fun getNotebookBySlug(slug: String): DiaryNotebookEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotebookIgnore(notebook: DiaryNotebookEntity): Long

    @Update
    suspend fun updateNotebook(notebook: DiaryNotebookEntity)

    @Transaction
    suspend fun upsertNotebook(notebook: DiaryNotebookEntity): Long {
        if (notebook.id > 0L && getNotebook(notebook.id) != null) {
            updateNotebook(notebook)
            return notebook.id
        }
        val inserted = insertNotebookIgnore(notebook)
        if (inserted != -1L) return inserted
        updateNotebook(notebook)
        return notebook.id
    }

    @Transaction
    suspend fun insertAllNotebooks(items: List<DiaryNotebookEntity>) {
        items.forEach { upsertNotebook(it) }
    }

    @Query("DELETE FROM diary_notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: Long)

    // --- Entry Metadata ---
    @Query("SELECT * FROM diary_entry_meta")
    fun observeAllEntryMeta(): Flow<List<DiaryEntryMetaEntity>>

    @Query("SELECT * FROM diary_entry_meta")
    suspend fun getAllEntryMeta(): List<DiaryEntryMetaEntity>

    @Query("SELECT * FROM diary_entry_meta WHERE journalEntryId = :entryId LIMIT 1")
    suspend fun getEntryMeta(entryId: Long): DiaryEntryMetaEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntryMetaIgnore(meta: DiaryEntryMetaEntity): Long

    @Update
    suspend fun updateEntryMeta(meta: DiaryEntryMetaEntity)

    @Transaction
    suspend fun upsertEntryMeta(meta: DiaryEntryMetaEntity) {
        if (getEntryMeta(meta.journalEntryId) != null) {
            updateEntryMeta(meta)
        } else {
            val inserted = insertEntryMetaIgnore(meta)
            if (inserted == -1L) updateEntryMeta(meta)
        }
    }

    @Transaction
    suspend fun insertAllEntryMeta(items: List<DiaryEntryMetaEntity>) {
        items.forEach { upsertEntryMeta(it) }
    }

    @Query("UPDATE diary_entry_meta SET notebookId = :targetNotebookId, updatedAtMillis = :nowMillis WHERE notebookId = :sourceNotebookId")
    suspend fun reassignEntriesNotebook(sourceNotebookId: Long, targetNotebookId: Long, nowMillis: Long)

    // --- Photo / Polaroid Attachments ---
    @Query("SELECT * FROM diary_attachments ORDER BY sortOrder ASC, createdAtMillis ASC")
    fun observeAllAttachments(): Flow<List<DiaryAttachmentEntity>>

    @Query("SELECT * FROM diary_attachments")
    suspend fun getAllAttachments(): List<DiaryAttachmentEntity>

    @Query("SELECT * FROM diary_attachments WHERE journalEntryId = :entryId ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getAttachmentsForEntry(entryId: Long): List<DiaryAttachmentEntity>

    @Query("SELECT * FROM diary_attachments WHERE id = :id LIMIT 1")
    suspend fun getAttachment(id: Long): DiaryAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttachmentIgnore(item: DiaryAttachmentEntity): Long

    @Update
    suspend fun updateAttachment(item: DiaryAttachmentEntity)

    @Transaction
    suspend fun upsertAttachment(item: DiaryAttachmentEntity): Long {
        if (item.id > 0L && getAttachment(item.id) != null) {
            updateAttachment(item)
            return item.id
        }
        val inserted = insertAttachmentIgnore(item)
        if (inserted != -1L) return inserted
        updateAttachment(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllAttachments(items: List<DiaryAttachmentEntity>) {
        items.forEach { upsertAttachment(it) }
    }

    @Query("DELETE FROM diary_attachments WHERE id = :id")
    suspend fun deleteAttachment(id: Long)

    // --- Stickers & Stationery Decorations ---
    @Query("SELECT * FROM diary_decorations ORDER BY zIndex ASC, id ASC")
    fun observeAllDecorations(): Flow<List<DiaryDecorationEntity>>

    @Query("SELECT * FROM diary_decorations")
    suspend fun getAllDecorations(): List<DiaryDecorationEntity>

    @Query("SELECT * FROM diary_decorations WHERE id = :id LIMIT 1")
    suspend fun getDecoration(id: Long): DiaryDecorationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDecorationIgnore(item: DiaryDecorationEntity): Long

    @Update
    suspend fun updateDecoration(item: DiaryDecorationEntity)

    @Transaction
    suspend fun upsertDecoration(item: DiaryDecorationEntity): Long {
        if (item.id > 0L && getDecoration(item.id) != null) {
            updateDecoration(item)
            return item.id
        }
        val inserted = insertDecorationIgnore(item)
        if (inserted != -1L) return inserted
        updateDecoration(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllDecorations(items: List<DiaryDecorationEntity>) {
        items.forEach { upsertDecoration(it) }
    }

    @Query("DELETE FROM diary_decorations WHERE id = :id")
    suspend fun deleteDecoration(id: Long)

    // --- Sketches ---
    @Query("SELECT * FROM diary_sketches ORDER BY pageIndex ASC, id ASC")
    fun observeAllSketches(): Flow<List<DiarySketchEntity>>

    @Query("SELECT * FROM diary_sketches")
    suspend fun getAllSketches(): List<DiarySketchEntity>

    @Query("SELECT * FROM diary_sketches WHERE id = :id LIMIT 1")
    suspend fun getSketch(id: Long): DiarySketchEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSketchIgnore(item: DiarySketchEntity): Long

    @Update
    suspend fun updateSketch(item: DiarySketchEntity)

    @Transaction
    suspend fun upsertSketch(item: DiarySketchEntity): Long {
        if (item.id > 0L && getSketch(item.id) != null) {
            updateSketch(item)
            return item.id
        }
        val inserted = insertSketchIgnore(item)
        if (inserted != -1L) return inserted
        updateSketch(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllSketches(items: List<DiarySketchEntity>) {
        items.forEach { upsertSketch(it) }
    }

    @Query("DELETE FROM diary_sketches WHERE id = :id")
    suspend fun deleteSketch(id: Long)

    // --- Bookmarks ---
    @Query("SELECT * FROM diary_bookmarks ORDER BY createdAtMillis DESC")
    fun observeAllBookmarks(): Flow<List<DiaryBookmarkEntity>>

    @Query("SELECT * FROM diary_bookmarks")
    suspend fun getAllBookmarks(): List<DiaryBookmarkEntity>

    @Query("SELECT * FROM diary_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: Long): DiaryBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmarkIgnore(item: DiaryBookmarkEntity): Long

    @Update
    suspend fun updateBookmark(item: DiaryBookmarkEntity)

    @Transaction
    suspend fun upsertBookmark(item: DiaryBookmarkEntity): Long {
        if (item.id > 0L && getBookmark(item.id) != null) {
            updateBookmark(item)
            return item.id
        }
        val inserted = insertBookmarkIgnore(item)
        if (inserted != -1L) return inserted
        updateBookmark(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllBookmarks(items: List<DiaryBookmarkEntity>) {
        items.forEach { upsertBookmark(it) }
    }

    @Query("DELETE FROM diary_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // --- Custom Templates ---
    @Query("SELECT * FROM diary_templates ORDER BY name ASC")
    fun observeAllTemplates(): Flow<List<DiaryTemplateEntity>>

    @Query("SELECT * FROM diary_templates")
    suspend fun getAllTemplates(): List<DiaryTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: DiaryTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTemplates(items: List<DiaryTemplateEntity>)

    @Query("DELETE FROM diary_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    // --- Recoverable Drafts ---
    @Query("SELECT * FROM diary_drafts ORDER BY updatedAtMillis DESC")
    fun observeAllDrafts(): Flow<List<DiaryDraftEntity>>

    @Query("SELECT * FROM diary_drafts")
    suspend fun getAllDrafts(): List<DiaryDraftEntity>

    @Query("SELECT * FROM diary_drafts WHERE draftKey = :key LIMIT 1")
    suspend fun getDraft(key: String): DiaryDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: DiaryDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDrafts(items: List<DiaryDraftEntity>)

    @Query("DELETE FROM diary_drafts WHERE draftKey = :key")
    suspend fun deleteDraft(key: String)
}



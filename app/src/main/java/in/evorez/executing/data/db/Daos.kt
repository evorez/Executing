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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: HabitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(habits: List<HabitEntity>): List<Long>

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

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLog(habitId: Long, dateIso: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: HabitLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteForHabitOnDate(habitId: Long, dateIso: String)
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity): Long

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: PlannerBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<PlannerBlockEntity>)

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<JournalEntryEntity>)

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

    @Query("SELECT * FROM tracker_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<TrackerLogEntity>>

    @Query("SELECT * FROM tracker_logs ORDER BY dateIso DESC")
    fun observeAllTrackerLogs(): Flow<List<TrackerLogEntity>>

    @Query("SELECT * FROM tracker_logs")
    suspend fun getAllTrackerLogs(): List<TrackerLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrackerIgnore(tracker: PersonalTrackerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracker(tracker: PersonalTrackerEntity): Long

    @Update
    suspend fun updateTracker(tracker: PersonalTrackerEntity)

    @Query("DELETE FROM personal_trackers WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomTracker(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: TrackerLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<TrackerLogEntity>)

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

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CustomTemplateDao {
    @Query("SELECT * FROM custom_templates ORDER BY id DESC")
    fun observeTemplates(): Flow<List<CustomTemplateEntity>>

    @Query("SELECT * FROM custom_templates")
    suspend fun getAllTemplates(): List<CustomTemplateEntity>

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

package Com.Evorez.executing.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import Com.Evorez.executing.core.BackupPayload
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ExecutingDao {
    // Habits and month logs
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    abstract fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    abstract suspend fun habitOnce(id: Long): HabitEntity?

    @Query("SELECT COUNT(*) FROM habits")
    abstract suspend fun habitCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM habits")
    abstract suspend fun maxHabitSortOrder(): Int

    @Upsert abstract suspend fun upsertHabit(habit: HabitEntity)
    @Upsert abstract suspend fun upsertHabits(habits: List<HabitEntity>)
    @Delete abstract suspend fun deleteHabit(habit: HabitEntity)

    @Query("UPDATE habits SET sortOrder = :sortOrder WHERE id = :id")
    abstract suspend fun updateHabitSortOrder(id: Long, sortOrder: Int)

    @Query("UPDATE habits SET isArchived = :archived, archivedAtEpochDay = :atDay WHERE id = :id")
    abstract suspend fun setHabitArchived(id: Long, archived: Boolean, atDay: Long?)

    @Query("SELECT * FROM habit_logs WHERE epochDay BETWEEN :start AND :end ORDER BY epochDay, habitId")
    abstract fun observeHabitLogs(start: Long, end: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    abstract suspend fun habitLogOnce(habitId: Long, epochDay: Long): HabitLogEntity?

    @Upsert abstract suspend fun upsertHabitLog(log: HabitLogEntity)
    @Upsert abstract suspend fun upsertHabitLogs(logs: List<HabitLogEntity>)
    @Delete abstract suspend fun deleteHabitLog(log: HabitLogEntity)

    // Time blocks and templates
    @Query("SELECT * FROM daily_time_blocks WHERE epochDay = :epochDay ORDER BY sortOrder, id")
    abstract fun observeTimeBlocks(epochDay: Long): Flow<List<DailyTimeBlockEntity>>

    @Query("SELECT * FROM daily_time_blocks WHERE epochDay = :epochDay ORDER BY sortOrder, id")
    abstract suspend fun timeBlocksOnce(epochDay: Long): List<DailyTimeBlockEntity>

    @Upsert abstract suspend fun upsertTimeBlock(block: DailyTimeBlockEntity)
    @Upsert abstract suspend fun upsertTimeBlocks(blocks: List<DailyTimeBlockEntity>)
    @Delete abstract suspend fun deleteTimeBlock(block: DailyTimeBlockEntity)

    @Query("DELETE FROM daily_time_blocks WHERE epochDay = :epochDay")
    abstract suspend fun deleteTimeBlocksForDay(epochDay: Long)

    @Query("SELECT * FROM time_block_templates WHERE isWeekend = :isWeekend ORDER BY sortOrder, id")
    abstract fun observeTemplates(isWeekend: Boolean): Flow<List<TimeBlockTemplateEntity>>

    @Query("SELECT * FROM time_block_templates WHERE isWeekend = :isWeekend ORDER BY sortOrder, id")
    abstract suspend fun templatesOnce(isWeekend: Boolean): List<TimeBlockTemplateEntity>

    @Upsert abstract suspend fun upsertTemplate(template: TimeBlockTemplateEntity)
    @Upsert abstract suspend fun upsertTemplates(templates: List<TimeBlockTemplateEntity>)
    @Delete abstract suspend fun deleteTemplate(template: TimeBlockTemplateEntity)

    @Query("DELETE FROM time_block_templates WHERE isWeekend = :isWeekend")
    abstract suspend fun deleteTemplates(isWeekend: Boolean)

    // Tasks
    @Query("SELECT * FROM daily_tasks WHERE epochDay = :epochDay ORDER BY slotType, sortOrder, id")
    abstract fun observeTasks(epochDay: Long): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE epochDay BETWEEN :start AND :end ORDER BY epochDay, sortOrder, id")
    abstract fun observeTasksInRange(start: Long, end: Long): Flow<List<DailyTaskEntity>>

    @Query("SELECT * FROM daily_tasks WHERE epochDay = :epochDay ORDER BY slotType, sortOrder, id")
    abstract suspend fun tasksOnce(epochDay: Long): List<DailyTaskEntity>

    @Query("SELECT * FROM daily_tasks WHERE epochDay = :epochDay AND slotType = :slot LIMIT 1")
    abstract suspend fun taskForSlot(epochDay: Long, slot: String): DailyTaskEntity?

    @Upsert abstract suspend fun upsertTask(task: DailyTaskEntity)
    @Upsert abstract suspend fun upsertTasks(tasks: List<DailyTaskEntity>)
    @Delete abstract suspend fun deleteTask(task: DailyTaskEntity)

    // Notes / check-ins
    @Query("SELECT * FROM daily_notes WHERE epochDay = :epochDay LIMIT 1")
    abstract fun observeNote(epochDay: Long): Flow<DailyNoteEntity?>

    @Query("SELECT * FROM daily_notes WHERE epochDay = :epochDay LIMIT 1")
    abstract suspend fun noteOnce(epochDay: Long): DailyNoteEntity?

    @Query("SELECT * FROM daily_notes WHERE epochDay BETWEEN :start AND :end ORDER BY epochDay")
    abstract fun observeNotesInRange(start: Long, end: Long): Flow<List<DailyNoteEntity>>

    @Upsert abstract suspend fun upsertNote(note: DailyNoteEntity)
    @Upsert abstract suspend fun upsertNotes(notes: List<DailyNoteEntity>)

    // Weekly reviews
    @Query("SELECT * FROM weekly_reviews WHERE isoYear = :isoYear AND isoWeek = :isoWeek LIMIT 1")
    abstract fun observeWeeklyReview(isoYear: Int, isoWeek: Int): Flow<WeeklyReviewEntity?>

    @Query("SELECT * FROM weekly_reviews WHERE isoYear = :isoYear AND isoWeek = :isoWeek LIMIT 1")
    abstract suspend fun weeklyReviewOnce(isoYear: Int, isoWeek: Int): WeeklyReviewEntity?

    @Upsert abstract suspend fun upsertWeeklyReview(review: WeeklyReviewEntity)
    @Upsert abstract suspend fun upsertWeeklyReviews(reviews: List<WeeklyReviewEntity>)

    // Goals
    @Query("SELECT * FROM goals ORDER BY scope, sortOrder, id")
    abstract fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM goals")
    abstract suspend fun maxGoalSortOrder(): Int

    @Upsert abstract suspend fun upsertGoal(goal: GoalEntity)
    @Upsert abstract suspend fun upsertGoals(goals: List<GoalEntity>)
    @Delete abstract suspend fun deleteGoal(goal: GoalEntity)

    @Query("UPDATE goals SET sortOrder = :sortOrder WHERE id = :id")
    abstract suspend fun updateGoalSortOrder(id: Long, sortOrder: Int)

    // Backup / restore
    @Query("SELECT * FROM habits ORDER BY id") abstract suspend fun allHabits(): List<HabitEntity>
    @Query("SELECT * FROM habit_logs ORDER BY habitId, epochDay") abstract suspend fun allHabitLogs(): List<HabitLogEntity>
    @Query("SELECT * FROM time_block_templates ORDER BY isWeekend, sortOrder, id") abstract suspend fun allTemplates(): List<TimeBlockTemplateEntity>
    @Query("SELECT * FROM daily_time_blocks ORDER BY epochDay, sortOrder, id") abstract suspend fun allTimeBlocks(): List<DailyTimeBlockEntity>
    @Query("SELECT * FROM daily_tasks ORDER BY epochDay, sortOrder, id") abstract suspend fun allTasks(): List<DailyTaskEntity>
    @Query("SELECT * FROM daily_notes ORDER BY epochDay") abstract suspend fun allNotes(): List<DailyNoteEntity>
    @Query("SELECT * FROM weekly_reviews ORDER BY isoYear, isoWeek") abstract suspend fun allWeeklyReviews(): List<WeeklyReviewEntity>
    @Query("SELECT * FROM goals ORDER BY id") abstract suspend fun allGoals(): List<GoalEntity>

    @Query("DELETE FROM habit_logs") abstract suspend fun deleteHabitLogs()
    @Query("DELETE FROM habits") abstract suspend fun deleteHabits()
    @Query("DELETE FROM daily_time_blocks") abstract suspend fun deleteTimeBlocks()
    @Query("DELETE FROM daily_tasks") abstract suspend fun deleteTasks()
    @Query("DELETE FROM daily_notes") abstract suspend fun deleteNotes()
    @Query("DELETE FROM time_block_templates") abstract suspend fun deleteAllTemplates()
    @Query("DELETE FROM weekly_reviews") abstract suspend fun deleteWeeklyReviews()
    @Query("DELETE FROM goals") abstract suspend fun deleteGoals()

    @Transaction
    open suspend fun deleteEverything() {
        deleteHabitLogs()
        deleteHabits()
        deleteTimeBlocks()
        deleteTasks()
        deleteNotes()
        deleteAllTemplates()
        deleteWeeklyReviews()
        deleteGoals()
    }

    @Transaction
    open suspend fun replaceAll(payload: BackupPayload) {
        deleteEverything()
        upsertHabits(payload.habits)
        upsertHabitLogs(payload.habitLogs)
        upsertTemplates(payload.timeBlockTemplates)
        upsertTimeBlocks(payload.dailyTimeBlocks)
        upsertTasks(payload.dailyTasks)
        upsertNotes(payload.dailyNotes)
        upsertWeeklyReviews(payload.weeklyReviews)
        upsertGoals(payload.goals)
    }
}

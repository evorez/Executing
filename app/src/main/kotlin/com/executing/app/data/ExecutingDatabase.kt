package com.executing.app.data

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        TimeBlockTemplateEntity::class,
        DailyTimeBlockEntity::class,
        DailyTaskEntity::class,
        DailyNoteEntity::class,
        WeeklyReviewEntity::class,
        GoalEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ExecutingDatabase : RoomDatabase() {
    abstract fun dao(): ExecutingDao

    companion object {
        fun create(context: Context): ExecutingDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ExecutingDatabase::class.java,
                "executing_ledger.db",
            ).fallbackToDestructiveMigration().build()
    }
}

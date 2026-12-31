package `in`.evorez.executing.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/** Fixture database. Version 7 exists; the migration path stops at 6. */
@Database(
    entities = [TaskEntity::class, HabitEntity::class],
    version = 7,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
}

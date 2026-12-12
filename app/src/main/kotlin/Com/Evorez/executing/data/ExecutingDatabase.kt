package Com.Evorez.executing.data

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
            createForTest(context, "executing_ledger.db")

        internal fun createForTest(context: Context, name: String): ExecutingDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                ExecutingDatabase::class.java,
                name,
            )
                // Never trade the user's ledger for a fresh database. A future schema
                // change must ship an explicit Migration; an unhandled upgrade now fails
                // closed instead of silently deleting every habit and check-in.
                .build()
    }
}

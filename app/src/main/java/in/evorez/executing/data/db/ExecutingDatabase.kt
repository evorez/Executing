package `in`.evorez.executing.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        GoalEntity::class,
        MilestoneEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        RoutineEntity::class,
        RoutineHabitCrossRef::class,
        TaskEntity::class,
        PlannerBlockEntity::class,
        JournalEntryEntity::class,
        PersonalTrackerEntity::class,
        TrackerLogEntity::class,
        FocusSessionEntity::class,
        CustomTemplateEntity::class,
        ReviewRecordEntity::class,
        RewardRecordEntity::class
    ],
    version = ExecutingDatabase.CURRENT_VERSION,
    exportSchema = true
)
@TypeConverters(ExecutingTypeConverters::class)
abstract class ExecutingDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun routineDao(): RoutineDao
    abstract fun goalDao(): GoalDao
    abstract fun taskDao(): TaskDao
    abstract fun plannerBlockDao(): PlannerBlockDao
    abstract fun journalDao(): JournalDao
    abstract fun personalTrackerDao(): PersonalTrackerDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun customTemplateDao(): CustomTemplateDao
    abstract fun reviewRecordDao(): ReviewRecordDao
    abstract fun rewardDao(): RewardDao

    companion object {
        /** Legacy, pre-account database name (kept for migration compatibility). */
        const val DATABASE_NAME = `in`.evorez.executing.data.workspace.AccountWorkspaceNaming.LEGACY_DATABASE_NAME
        const val CURRENT_VERSION = 4

        /**
         * Sprint 1: one database instance per authenticated account.
         *
         * Account workspaces are physically separate SQLite files (see
         * [in.evorez.executing.data.workspace.AccountWorkspaceNaming]); this map only caches the
         * open Room instances. Signing out closes and evicts the active instance so another
         * account can never observe a stale connection.
         */
        private val INSTANCES = java.util.concurrent.ConcurrentHashMap<String, ExecutingDatabase>()

        @Volatile
        private var LOCKED_SANDBOX: ExecutingDatabase? = null

        fun getInstance(context: Context): ExecutingDatabase = getInstance(context, DATABASE_NAME)

        fun getInstance(context: Context, databaseName: String): ExecutingDatabase {
            val appContext = context.applicationContext
            INSTANCES[databaseName]?.let { return it }
            return synchronized(this) {
                INSTANCES[databaseName] ?: buildDatabase(appContext, databaseName).also {
                    INSTANCES[databaseName] = it
                }
            }
        }

        /**
         * Empty in-memory workspace used while no account is authenticated. It guarantees that
         * signed-out code paths (widgets, receivers, boot recovery) can run without opening any
         * file-backed private data and without crashing.
         */
        fun lockedSandbox(context: Context): ExecutingDatabase {
            LOCKED_SANDBOX?.let { return it }
            return synchronized(this) {
                LOCKED_SANDBOX ?: Room.inMemoryDatabaseBuilder(
                    context.applicationContext,
                    ExecutingDatabase::class.java
                )
                    .addCallback(seedCallback())
                    .build()
                    .also { LOCKED_SANDBOX = it }
            }
        }

        /** Closes and evicts the database file for [databaseName], releasing its connection. */
        fun closeInstance(databaseName: String) {
            synchronized(this) {
                INSTANCES.remove(databaseName)?.let { instance ->
                    runCatching { instance.close() }
                }
            }
        }

        fun closeAllInstances() {
            synchronized(this) {
                INSTANCES.values.forEach { instance -> runCatching { instance.close() } }
                INSTANCES.clear()
            }
        }

        private fun buildDatabase(context: Context, databaseName: String): ExecutingDatabase {
            val holder = arrayOfNulls<ExecutingDatabase>(1)
            val database = Room.databaseBuilder(
                context,
                ExecutingDatabase::class.java,
                databaseName
            )
                // Never use fallbackToDestructiveMigration(); add explicit Migration objects in DatabaseMigrations.
                .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        val opened = holder[0] ?: return
                        CoroutineScope(Dispatchers.IO).launch {
                            runCatching { seedBuiltInTrackers(opened.personalTrackerDao()) }
                        }
                    }
                })
                .build()
            holder[0] = database
            return database
        }

        private fun seedCallback(): Callback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                val opened = LOCKED_SANDBOX ?: return
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching { seedBuiltInTrackers(opened.personalTrackerDao()) }
                }
            }
        }

        suspend fun seedBuiltInTrackers(dao: PersonalTrackerDao) {
            val defaults = listOf(
                PersonalTrackerEntity(
                    key = "mood",
                    name = "Mood",
                    unit = "/ 5",
                    dailyTarget = 4.0,
                    minScale = 1.0,
                    maxScale = 5.0,
                    step = 1.0,
                    isBuiltIn = true,
                    isEnabled = true,
                    sortOrder = 0
                ),
                PersonalTrackerEntity(
                    key = "sleep",
                    name = "Sleep Duration",
                    unit = "hrs",
                    dailyTarget = 7.5,
                    minScale = 0.0,
                    maxScale = 14.0,
                    step = 0.5,
                    isBuiltIn = true,
                    isEnabled = true,
                    sortOrder = 1
                ),
                PersonalTrackerEntity(
                    key = "water",
                    name = "Water Intake",
                    unit = "L",
                    dailyTarget = 2.5,
                    minScale = 0.0,
                    maxScale = 6.0,
                    step = 0.25,
                    isBuiltIn = true,
                    isEnabled = true,
                    sortOrder = 2
                ),
                PersonalTrackerEntity(
                    key = "energy",
                    name = "Energy Level",
                    unit = "/ 5",
                    dailyTarget = 4.0,
                    minScale = 1.0,
                    maxScale = 5.0,
                    step = 1.0,
                    isBuiltIn = true,
                    isEnabled = true,
                    sortOrder = 3
                ),
                PersonalTrackerEntity(
                    key = "screen_time",
                    name = "Screen Time",
                    unit = "hrs",
                    dailyTarget = 3.0,
                    minScale = 0.0,
                    maxScale = 16.0,
                    step = 0.5,
                    isBuiltIn = true,
                    isEnabled = false,
                    sortOrder = 4
                )
            )
            defaults.forEach { dao.insertTrackerIgnore(it) }
        }
    }
}

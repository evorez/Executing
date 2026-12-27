package `in`.evorez.executing.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import `in`.evorez.executing.data.workspace.AccountWorkspace
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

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
        RewardRecordEntity::class,
        InboxItemEntity::class,
        TimetableBatchEntity::class,
        TimetableEntryEntity::class,
        TimetableOccurrenceOverrideEntity::class,
        VoiceJournalAttachmentEntity::class,
        CommitmentChallengeEntity::class,
        GuidedProgramEnrollmentEntity::class,
        RewardLedgerEntryEntity::class,
        BookReadingStateEntity::class,
        BookHighlightEntity::class,
        BookBookmarkEntity::class,
        BookReadingSessionEntity::class,
        BookAppliedActionEntity::class,
        DiaryNotebookEntity::class,
        DiaryEntryMetaEntity::class,
        DiaryAttachmentEntity::class,
        DiaryDecorationEntity::class,
        DiarySketchEntity::class,
        DiaryBookmarkEntity::class,
        DiaryTemplateEntity::class,
        DiaryDraftEntity::class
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
    abstract fun inboxDao(): InboxDao
    abstract fun timetableDao(): TimetableDao
    abstract fun voiceJournalDao(): VoiceJournalDao
    abstract fun commitmentChallengeDao(): CommitmentChallengeDao
    abstract fun guidedProgramDao(): GuidedProgramDao
    abstract fun rewardLedgerDao(): RewardLedgerDao
    abstract fun libraryDao(): LibraryDao
    abstract fun diaryDao(): DiaryDao

    companion object {
        const val DATABASE_NAME = "executing.db"
        const val CURRENT_VERSION = 10

        /**
         * Sprint 1: one Room instance per workspace file.
         *
         * The active file is resolved from [AccountWorkspace] (the signed-in account's isolated
         * workspace, the legacy workspace, or the locked sandbox while signed out). Instances are
         * cached per file so a background worker can never accidentally be handed another
         * account's database.
         */
        private val instances = java.util.concurrent.ConcurrentHashMap<String, ExecutingDatabase>()

        /** Name of the workspace file that would be opened for [context] right now. */
        fun activeDatabaseName(context: Context): String = AccountWorkspace.databaseName(context)

        fun getInstance(context: Context): ExecutingDatabase {
            val name = AccountWorkspace.databaseName(context)
            instances[name]?.let { return it }
            return synchronized(instances) {
                instances[name] ?: buildDatabase(context.applicationContext, name)
                    .also { instances[name] = it }
            }
        }

        /**
         * Closes every open workspace. Required before switching account workspaces, so that no
         * stale handle (with the previous account's records) survives the transition.
         */
        fun closeAllInstances() {
            synchronized(instances) {
                instances.values.forEach { database -> runCatching { database.close() } }
                instances.clear()
            }
        }

        private fun buildDatabase(context: Context, name: String): ExecutingDatabase {
            snapshotBeforeSchemaUpgrade(context, name)
            return Room.databaseBuilder(
                context,
                ExecutingDatabase::class.java,
                name
            )
                // Never use fallbackToDestructiveMigration(); add explicit Migration objects in DatabaseMigrations.
                .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        seedBuiltInTrackersSync(db)
                        ensureDefaultDiaryNotebookSync(db)
                    }
                })
                .build()
        }

        /**
         * Sprint 1 safety net: keep a one-time copy of the database file before Room opens (and
         * therefore migrates) it. If a migration ever fails, the user's records still exist on disk
         * in `<db>.pre_v10_snapshot` instead of being lost. Best effort: never blocks startup and
         * never overwrites an existing snapshot.
         */
        private fun snapshotBeforeSchemaUpgrade(context: Context, name: String) {
            runCatching {
                val dbFile = context.getDatabasePath(name)
                if (!dbFile.exists() || dbFile.length() == 0L) return
                val snapshot = File(dbFile.absolutePath + ".pre_v10_snapshot")
                if (snapshot.exists()) return
                val version = SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).use { it.version }
                if (version < CURRENT_VERSION) {
                    dbFile.copyTo(snapshot, overwrite = false)
                    val wal = File(dbFile.absolutePath + "-wal")
                    if (wal.exists()) {
                        runCatching { wal.copyTo(File(snapshot.absolutePath + "-wal"), overwrite = true) }
                    }
                }
            }
        }

        private fun ensureDefaultDiaryNotebookSync(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            db.execSQL(
                """
                INSERT INTO diary_notebooks (
                    id, slug, title, subtitle, coverId, customCoverPath, customCoverConfigJson,
                    appearanceJson, ribbonColorHex, isFavorite, isPinned, sortOrder, isArchived,
                    isTrashed, trashedAtMillis, isLocked, autoRelockMinutes, lastOpenedEntryId,
                    lastOpenedCharOffset, lastActivityAtMillis, createdAtMillis, updatedAtMillis
                )
                SELECT 1, 'my_diary', 'My Diary', 'Personal daily reflections & memories',
                    'cover_01_classic_black_leather', '', '{}', '{}', -6349522,
                    0, 0, 0, 0, 0, NULL, 0, 5, NULL, 0, ?, ?, ?
                WHERE NOT EXISTS (SELECT 1 FROM diary_notebooks)
                """.trimIndent(),
                arrayOf<Any>(now, now, now)
            )
        }

        private fun seedBuiltInTrackersSync(db: SupportSQLiteDatabase) {
            val sql = """
                INSERT OR IGNORE INTO personal_trackers
                (key, name, unit, dailyTarget, minScale, maxScale, step, isBuiltIn, isEnabled, sortOrder)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
            builtInTrackerDefaults().forEach { t ->
                db.execSQL(
                    sql,
                    arrayOf<Any?>(
                        t.key,
                        t.name,
                        t.unit,
                        t.dailyTarget,
                        t.minScale,
                        t.maxScale,
                        t.step,
                        if (t.isBuiltIn) 1 else 0,
                        if (t.isEnabled) 1 else 0,
                        t.sortOrder
                    )
                )
            }
        }

        private fun builtInTrackerDefaults(): List<PersonalTrackerEntity> = listOf(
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

        suspend fun seedBuiltInTrackers(dao: PersonalTrackerDao) {
            builtInTrackerDefaults().forEach { dao.insertTrackerIgnore(it) }
        }
    }
}

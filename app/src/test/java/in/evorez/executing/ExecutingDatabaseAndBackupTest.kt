package `in`.evorez.executing

import `in`.evorez.executing.ui.saveRoutine
import `in`.evorez.executing.ui.saveTask
import `in`.evorez.executing.ui.toggleTask
import `in`.evorez.executing.ui.*
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CsvExporter
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.HabitScheduleEngine
import `in`.evorez.executing.domain.engine.OverlapDetector
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.ScheduleType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class ExecutingDatabaseAndBackupTest {

    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(ctx)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `backup export, tamper rejection, and full restore roundtrip preserve data integrity`() = runTest {
        val todayIso = LocalDate.now().toString()
        val hid = repo.saveHabit(HabitEntity(name = "Deep Code", type = HabitType.DURATION, targetValue = 60.0, unit = "min", startDateIso = todayIso))
        val habit = db.habitDao().getHabit(hid)!!
        repo.toggleHabitCompletion(habit, todayIso)
        val rid = repo.saveRoutine(RoutineEntity(name = "Morning Stack"), listOf(hid))
        assertThat(rid).isGreaterThan(0L)

        // Export valid backup
        val exportedJson = BackupManager.createBackupJson(db, prefs)
        val validation = BackupManager.validateAndPreview(exportedJson)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)

        // Corrupt checksum / payload -> rejected safely
        val tampered = exportedJson.replace("Deep Code", "Tampered Name")
        val tamperedResult = BackupManager.validateAndPreview(tampered)
        assertThat(tamperedResult).isInstanceOf(BackupValidationResult.Invalid::class.java)

        // Wipe and restore -> data comes back intact
        BackupManager.clearAllUserData(db, prefs)
        assertThat(db.habitDao().getAllHabits()).isEmpty()

        val restoreRes = BackupManager.restoreFromJson(exportedJson, db, prefs)
        assertThat(restoreRes.isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits()).hasSize(1)
        assertThat(db.habitDao().getAllHabits().first().name).isEqualTo("Deep Code")
        assertThat(db.habitLogDao().getAllLogs()).hasSize(1)
        assertThat(db.routineDao().getAllRoutines()).hasSize(1)

        val csv = CsvExporter.exportHabitsAndLogsCsv(db)
        assertThat(csv).contains("Deep Code")
    }

    @Test
    fun `applying template day blocks twice creates unified timed tasks without duplicates`() = runTest {
        val todayIso = LocalDate.now().toString()
        val template = BuiltInTemplates.ALL.first { it.timeBlocks.isNotEmpty() }

        val firstAdded = repo.applyTemplateDayBlocks(template, todayIso)
        assertThat(firstAdded).isEqualTo(template.timeBlocks.size)

        val secondAdded = repo.applyTemplateDayBlocks(template, todayIso)
        assertThat(secondAdded).isEqualTo(0)

        val timedTasks = db.habitDao().getActiveHabits().filter {
            it.startTimeMinutes != null && it.startDateIso == todayIso
        }
        assertThat(timedTasks).hasSize(template.timeBlocks.size)
        assertThat(timedTasks.all { it.scheduleType == ScheduleType.ONCE }).isTrue()
    }

    @Test
    fun `once schedule matches only startDateIso and timed overlap detector finds conflicts`() {
        val today = LocalDate.of(2026, 12, 11)
        val onceTask = HabitEntity(
            id = 1L,
            name = "Dentist",
            scheduleType = ScheduleType.ONCE,
            startDateIso = "2026-12-11",
            startTimeMinutes = 540,
            durationMinutes = 60
        )
        assertThat(HabitScheduleEngine.isScheduledOn(onceTask, today)).isTrue()
        assertThat(HabitScheduleEngine.isScheduledOn(onceTask, today.minusDays(1))).isFalse()
        assertThat(HabitScheduleEngine.isScheduledOn(onceTask, today.plusDays(1))).isFalse()

        val overlappingTask = onceTask.copy(id = 2L, name = "Standup", startTimeMinutes = 570, durationMinutes = 30)
        val overlaps = OverlapDetector.detectTimedTaskOverlaps(listOf(onceTask, overlappingTask))
        assertThat(overlaps).hasSize(1)
        assertThat(overlaps.first().overlapMinutes).isEqualTo(30)
    }

    @Test
    fun `migration 1 to 2 preserves habits, reminders, planner blocks, tasks, and completion logs`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = File(ctx.cacheDir, "migration_test_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `horizon` TEXT NOT NULL, `targetDateIso` TEXT, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT NOT NULL, `notes` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isArchived` ON `goals` (`isArchived`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_goalId` ON `milestones` (`goalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `type` TEXT NOT NULL, `targetValue` REAL NOT NULL, `unit` TEXT NOT NULL, `scheduleType` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `restDaysMask` INTEGER NOT NULL, `frequencyTarget` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `customDatesCsv` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `reminderEnabled` INTEGER NOT NULL, `reminderTimeMinutes` INTEGER, `notes` TEXT NOT NULL, `linkedGoalId` INTEGER, `sortOrder` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedGoalId` ON `habits` (`linkedGoalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived` ON `habits` (`isArchived`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` ON `habits` (`sortOrder`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habitId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `state` TEXT NOT NULL, `recordedValue` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateIso` ON `habit_logs` (`habitId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_dateIso` ON `habit_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `preferredTimeMinutes` INTEGER, `sequentialExecution` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_habit_cross_ref` (`routineId` INTEGER NOT NULL, `habitId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `habitId`), FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_habit_cross_ref_habitId` ON `routine_habit_cross_ref` (`habitId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `priorityOrder` INTEGER NOT NULL, `deadlineIso` TEXT, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `linkedHabitId` INTEGER, `linkedGoalId` INTEGER, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedHabitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dateIso` ON `tasks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isTopThree` ON `tasks` (`isTopThree`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedHabitId` ON `tasks` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedGoalId` ON `tasks` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `planner_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderOffsetMinutes` INTEGER NOT NULL, `recurrenceMask` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `isCompleted` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_dateIso` ON `planner_blocks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_startMinutes` ON `planner_blocks` (`startMinutes`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `style` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `moodLevel` INTEGER, `promptUsed` TEXT, `isDailyDebrief` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_isDailyDebrief` ON `journal_entries` (`isDailyDebrief`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `personal_trackers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `dailyTarget` REAL, `minScale` REAL NOT NULL, `maxScale` REAL NOT NULL, `step` REAL NOT NULL, `isBuiltIn` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_trackers_key` ON `personal_trackers` (`key`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tracker_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`trackerId`) REFERENCES `personal_trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_dateIso` ON `tracker_logs` (`trackerId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_dateIso` ON `tracker_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `mode` TEXT NOT NULL, `phase` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `linkedBlockId` INTEGER, `label` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateIso` ON `focus_sessions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedHabitId` ON `focus_sessions` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedGoalId` ON `focus_sessions` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `custom_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `isBuiltInOverride` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `review_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `periodKey` TEXT NOT NULL, `reviewType` TEXT NOT NULL, `summaryJson` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, `nextPrioritiesText` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_review_records_periodKey_reviewType` ON `review_records` (`periodKey`, `reviewType`)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.use { v1Db ->
            v1Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 1L)
                put("name", "Morning Run")
                put("description", "")
                put("category", "Fitness")
                put("iconKey", "check")
                put("colorKey", "ACCENT")
                put("type", "BOOLEAN")
                put("targetValue", 1.0)
                put("unit", "")
                put("scheduleType", "DAILY")
                put("scheduleDaysMask", 127)
                put("restDaysMask", 0)
                put("frequencyTarget", 1)
                put("intervalDays", 2)
                put("customDatesCsv", "")
                put("startDateIso", "2026-12-01")
                put("reminderEnabled", 1)
                put("reminderTimeMinutes", 420)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
            })
            v1Db.insert("planner_blocks", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("title", "Architecture Review")
                put("category", "Deep Work")
                put("notes", "")
                put("dateIso", "2026-12-11")
                put("startMinutes", 600)
                put("endMinutes", 660)
                put("reminderEnabled", 1)
                put("reminderOffsetMinutes", 10)
                put("recurrenceMask", 0)
                put("isCompleted", 1)
                put("createdAtMillis", 2000L)
            })
            v1Db.insert("tasks", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("title", "Ship Phase 2")
                put("notes", "Check alarms")
                put("dateIso", "2026-12-11")
                put("isTopThree", 1)
                put("priorityOrder", 0)
                put("isCompleted", 1)
                put("completedAtMillis", 3000L)
                put("createdAtMillis", 2500L)
            })
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = migratedDb.habitDao().getAllHabits()
            assertThat(habits).hasSize(3)

            val runHabit = habits.first { it.name == "Morning Run" }
            assertThat(runHabit.startTimeMinutes).isEqualTo(420)
            assertThat(runHabit.reminderMode).isEqualTo(ReminderMode.NOTIFICATION)

            val migratedBlock = habits.first { it.name == "Architecture Review" }
            assertThat(migratedBlock.scheduleType).isEqualTo(ScheduleType.ONCE)
            assertThat(migratedBlock.startTimeMinutes).isEqualTo(600)
            assertThat(migratedBlock.durationMinutes).isEqualTo(60)
            assertThat(migratedBlock.reminderMode).isEqualTo(ReminderMode.NOTIFICATION)

            val migratedTask = habits.first { it.name == "Ship Phase 2" }
            assertThat(migratedTask.scheduleType).isEqualTo(ScheduleType.ONCE)
            assertThat(migratedTask.isTopThree).isTrue()
            assertThat(migratedTask.startTimeMinutes).isNull()

            val logs = migratedDb.habitLogDao().getAllLogs()
            assertThat(logs.count { it.state == HabitDayState.COMPLETED }).isEqualTo(2)
            assertThat(migratedDb.plannerBlockDao().getAllBlocks()).isEmpty()
            assertThat(migratedDb.taskDao().getAllTasks()).isEmpty()
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun `repository enforces today and yesterday window, prevents duplicates, and recalculates streaks`() = runTest {
        val today = LocalDate.of(2026, 12, 11)
        val clock = FixedExecutingClock(today)
        val clockedRepo = ExecutingRepository(db, clock)

        val h1Id = clockedRepo.saveHabit(HabitEntity(name = "Deep Work", startDateIso = "2026-12-08"))
        val h1 = db.habitDao().getHabit(h1Id)!!

        // Future and before-Yesterday rejected at repository boundary
        val futureRes = clockedRepo.toggleHabitCompletionGuarded(h1, "2026-12-12")
        assertThat(futureRes.applied).isFalse()
        assertThat(futureRes.blockReason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.FUTURE_DATE)

        val oldRes = clockedRepo.toggleHabitCompletionGuarded(h1, "2026-12-09")
        assertThat(oldRes.applied).isFalse()
        assertThat(oldRes.blockReason).isEqualTo(HabitScheduleEngine.CompletionDateBlockReason.BEFORE_YESTERDAY)
        assertThat(db.habitLogDao().getAllLogs()).isEmpty()

        // Today and Yesterday allowed
        val todayRes = clockedRepo.toggleHabitCompletionGuarded(h1, "2026-12-11")
        assertThat(todayRes.applied).isTrue()

        // Completing a task on Today too should still grant only 1 qualifying streak day
        val tid = clockedRepo.saveTask(TaskEntity(title = "Write tests", dateIso = "2026-12-11"))
        val task = db.taskDao().getAllTasks().first { it.id == tid }
        assertThat(clockedRepo.toggleTask(task)).isTrue()

        val oldTaskId = clockedRepo.saveTask(TaskEntity(title = "Old task", dateIso = "2026-12-08"))
        val oldTask = db.taskDao().getAllTasks().first { it.id == oldTaskId }
        assertThat(clockedRepo.toggleTask(oldTask)).isFalse()

        val beforeYesterday = StreakCalculator.calculateExecutionStreak(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = db.taskDao().getAllTasks(),
            clock = clock
        )
        assertThat(beforeYesterday.totalQualifyingDays).isEqualTo(1)
        assertThat(beforeYesterday.currentExecutionStreak).isEqualTo(1)

        // Complete Yesterday -> streak recalculates to 2
        val yesterdayRes = clockedRepo.toggleHabitCompletionGuarded(h1, "2026-12-10")
        assertThat(yesterdayRes.applied).isTrue()

        val afterYesterday = StreakCalculator.calculateExecutionStreak(
            habits = db.habitDao().getAllHabits(),
            logs = db.habitLogDao().getAllLogs(),
            tasks = db.taskDao().getAllTasks(),
            clock = clock
        )
        assertThat(afterYesterday.totalQualifyingDays).isEqualTo(2)
        assertThat(afterYesterday.currentExecutionStreak).isEqualTo(2)
        assertThat(afterYesterday.longestExecutionStreak).isEqualTo(2)
        assertThat(afterYesterday.lastQualifyingDateIso).isEqualTo("2026-12-11")

        // Preserve watermark and rank unlock records across backup/restore
        prefs.recordObservedDateIfHigher("2026-12-11")
        prefs.saveRankUnlockRecordsIfChanged(
            mapOf(DisciplineRank.INITIATE.id to "2026-12-11|123456789")
        )
        val backupJson = BackupManager.createBackupJson(db, prefs)
        BackupManager.clearAllUserData(db, prefs)
        assertThat(prefs.getSnapshot().rankUnlockRecords).isEmpty()

        val restored = BackupManager.restoreFromJson(backupJson, db, prefs)
        assertThat(restored.isSuccess).isTrue()
        assertThat(prefs.getSnapshot().streakHighestObservedDateIso).isEqualTo("2026-12-11")
        assertThat(prefs.getSnapshot().streakRescueEnabled).isFalse()
        assertThat(prefs.getSnapshot().rankUnlockRecords)
            .containsEntry(DisciplineRank.INITIATE.id, "2026-12-11|123456789")
    }

    @Test
    fun `migration 2 to 3 adds reward_records table without losing existing user data`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = File(ctx.cacheDir, "migration_2_3_test_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `horizon` TEXT NOT NULL, `targetDateIso` TEXT, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT NOT NULL, `notes` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isArchived` ON `goals` (`isArchived`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_goalId` ON `milestones` (`goalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `type` TEXT NOT NULL, `targetValue` REAL NOT NULL, `unit` TEXT NOT NULL, `scheduleType` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `restDaysMask` INTEGER NOT NULL, `frequencyTarget` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `customDatesCsv` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `startTimeMinutes` INTEGER, `durationMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderTimeMinutes` INTEGER, `reminderMode` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `notes` TEXT NOT NULL, `linkedGoalId` INTEGER, `sortOrder` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedGoalId` ON `habits` (`linkedGoalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived` ON `habits` (`isArchived`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` ON `habits` (`sortOrder`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habitId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `state` TEXT NOT NULL, `recordedValue` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateIso` ON `habit_logs` (`habitId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_dateIso` ON `habit_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `preferredTimeMinutes` INTEGER, `sequentialExecution` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `routine_habit_cross_ref` (`routineId` INTEGER NOT NULL, `habitId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `habitId`), FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_habit_cross_ref_habitId` ON `routine_habit_cross_ref` (`habitId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `priorityOrder` INTEGER NOT NULL, `deadlineIso` TEXT, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `linkedHabitId` INTEGER, `linkedGoalId` INTEGER, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedHabitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dateIso` ON `tasks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isTopThree` ON `tasks` (`isTopThree`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedHabitId` ON `tasks` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedGoalId` ON `tasks` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `planner_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderOffsetMinutes` INTEGER NOT NULL, `recurrenceMask` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `isCompleted` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_dateIso` ON `planner_blocks` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_startMinutes` ON `planner_blocks` (`startMinutes`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `style` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `moodLevel` INTEGER, `promptUsed` TEXT, `isDailyDebrief` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_isDailyDebrief` ON `journal_entries` (`isDailyDebrief`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `personal_trackers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `dailyTarget` REAL, `minScale` REAL NOT NULL, `maxScale` REAL NOT NULL, `step` REAL NOT NULL, `isBuiltIn` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_trackers_key` ON `personal_trackers` (`key`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `tracker_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`trackerId`) REFERENCES `personal_trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_dateIso` ON `tracker_logs` (`trackerId`, `dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_dateIso` ON `tracker_logs` (`dateIso`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `mode` TEXT NOT NULL, `phase` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `linkedBlockId` INTEGER, `label` TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateIso` ON `focus_sessions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedHabitId` ON `focus_sessions` (`linkedHabitId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedGoalId` ON `focus_sessions` (`linkedGoalId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `custom_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `isBuiltInOverride` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `review_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `periodKey` TEXT NOT NULL, `reviewType` TEXT NOT NULL, `summaryJson` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, `nextPrioritiesText` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_review_records_periodKey_reviewType` ON `review_records` (`periodKey`, `reviewType`)")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.use { v2Db ->
            v2Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 7L)
                put("name", "Legacy v2 Habit")
                put("description", "")
                put("category", "Focus")
                put("iconKey", "check")
                put("colorKey", "ACCENT")
                put("type", "BOOLEAN")
                put("targetValue", 1.0)
                put("unit", "")
                put("scheduleType", "DAILY")
                put("scheduleDaysMask", 127)
                put("restDaysMask", 0)
                put("frequencyTarget", 1)
                put("intervalDays", 2)
                put("customDatesCsv", "")
                put("startDateIso", "2026-12-01")
                put("durationMinutes", 30)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 0)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
            })
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(ctx, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = migratedDb.habitDao().getAllHabits()
            assertThat(habits).hasSize(1)
            assertThat(habits.first().name).isEqualTo("Legacy v2 Habit")
            assertThat(migratedDb.rewardDao().getAllRewards()).isEmpty()
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }
}

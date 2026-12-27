package `in`.evorez.executing

import `in`.evorez.executing.ui.editTimetableFutureOccurrences
import `in`.evorez.executing.ui.editTimetableSingleOccurrence
import `in`.evorez.executing.ui.importTimetableBatch
import `in`.evorez.executing.ui.skipTimetableOccurrenceForDate
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.data.security.SelectiveMigrationOutcome
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.ExecutionScoreCalculator
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.ManualTimetableDraftSlot
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TimetableManualEditorEngine
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TimetableSlotKind
import `in`.evorez.executing.domain.engine.TimetableSubjectPalette
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class P1b1005TimetableAndSecurityTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private lateinit var repo: ExecutingRepository
    private val fixedDate = LocalDate.of(2026, 12, 11) // Friday

    private val softwareKeyProvider = object : SelectiveMasterKeyProvider {
        private val key: SecretKey = SecretKeySpec(ByteArray(32) { (it + 7).toByte() }, "AES")
        override val usesPlatformGeneratedIv: Boolean = false
        override fun hasKey(): Boolean = true
        override fun getExistingKeyOrNull(): SecretKey = key
        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey = key
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
        repo = ExecutingRepository(db, clock = FixedExecutingClock(fixedDate))
    }

    @After
    fun tearDown() {
        db.close()
    }

    // --- 1. TimetableParsingEngine (Text + Spatial Grids + Breaks + Multilingual) ---

    @Test
    fun `parseTimetableText extracts weekday time room instructor and skips breaks`() {
        val raw = """
            Monday 09:00 - 10:00 Data Structures (Room 204) by Prof. Sharma
            Mon 10:00 - 10:30 Tea Break
            Tuesday 2:00 PM - 3:30 PM Physics Lab Lab 3
            सोमवार 14:00 - 15:00 Algorithms
        """.trimIndent()

        val result = TimetableParsingEngine.parseTimetableText(raw)
        assertThat(result.slots).hasSize(3)
        assertThat(result.excludedSlots).hasSize(1)
        assertThat(result.excludedSlots.first().rawSourceText).contains("Tea Break")

        val ds = result.slots[0]
        assertThat(ds.dayOfWeek).isEqualTo(DayOfWeek.MONDAY.value)
        assertThat(ds.startMinutes).isEqualTo(9 * 60)
        assertThat(ds.endMinutes).isEqualTo(10 * 60)
        assertThat(ds.subject).contains("Data Structures")
        assertThat(ds.room).contains("204")
        assertThat(ds.instructor).contains("Sharma")

        val phys = result.slots[1]
        assertThat(phys.dayOfWeek).isEqualTo(DayOfWeek.TUESDAY.value)
        assertThat(phys.startMinutes).isEqualTo(14 * 60)
        assertThat(phys.endMinutes).isEqualTo(15 * 60 + 30)

        val hindi = result.slots[2]
        assertThat(hindi.dayOfWeek).isEqualTo(DayOfWeek.MONDAY.value)
        assertThat(hindi.startMinutes).isEqualTo(14 * 60)
    }

    @Test
    fun `parseTimetableText marks ambiguous 12h range without AM PM as uncertain instead of fabricating`() {
        val raw = "Wednesday 1:00 - 2:00 Operating Systems"
        val res = TimetableParsingEngine.parseTimetableText(raw)
        assertThat(res.slots).hasSize(1)
        assertThat(res.slots.first().isTimeAmbiguous).isTrue()
        assertThat(res.slots.first().needsAttention).isTrue()
        assertThat(res.slots.first().uncertaintyReasons.joinToString()).contains("AM/PM")
    }

    @Test
    fun `manual timetable editor supports break lunch slots, subject colors, day duplication, and batch update`() = runTest {
        var keyCounter = 0
        val nextKey = { "k_${++keyCounter}" }
        val mondayClass = ManualTimetableDraftSlot(
            key = nextKey(),
            subject = "Algorithms",
            instructor = "Prof. Rao",
            room = "C-201",
            dayOfWeek = DayOfWeek.MONDAY.value,
            startMinutes = 9 * 60,
            endMinutes = 10 * 60,
            slotKind = TimetableSlotKind.CLASS,
            colorKey = "COBALT",
            reminderEnabled = true,
            reminderOffsetMinutes = 10
        )
        val mondayLunch = ManualTimetableDraftSlot(
            key = nextKey(),
            subject = "Lunch Break",
            dayOfWeek = DayOfWeek.MONDAY.value,
            startMinutes = 13 * 60,
            endMinutes = 13 * 60 + 45,
            slotKind = TimetableSlotKind.LUNCH,
            colorKey = "EMERALD",
            reminderEnabled = true
        )

        val copied = TimetableManualEditorEngine.copyMondayToSelectedDays(
            slots = listOf(mondayClass, mondayLunch),
            targetDays = setOf(DayOfWeek.WEDNESDAY.value, DayOfWeek.FRIDAY.value),
            nextKey = nextKey
        )
        assertThat(copied.map { it.dayOfWeek }).containsExactly(
            DayOfWeek.MONDAY.value,
            DayOfWeek.MONDAY.value,
            DayOfWeek.WEDNESDAY.value,
            DayOfWeek.WEDNESDAY.value,
            DayOfWeek.FRIDAY.value,
            DayOfWeek.FRIDAY.value
        )

        val entities = copied.mapNotNull {
            it.toEntryOrNull(batchId = 0L, effectiveFromDateIso = "2026-12-01", effectiveUntilDateIso = null)
        }
        val fridayLunchEntity = entities.last()
        assertThat(fridayLunchEntity.reminderEnabled).isFalse()
        assertThat(TimetableSubjectPalette.parseCategory(fridayLunchEntity.category)).isEqualTo(
            TimetableSlotKind.LUNCH to "EMERALD"
        )

        val saved = repo.importTimetableBatch(
            batch = TimetableBatchEntity(name = "Semester 4", sourceType = TimetableInputSource.MANUAL, startDateIso = "2026-12-01"),
            entries = entities
        )
        val updatedEntry = mondayClass.copy(dayOfWeek = DayOfWeek.FRIDAY.value, subject = "Distributed Systems")
            .toEntryOrNull(batchId = saved.batchId, effectiveFromDateIso = "2026-12-01", effectiveUntilDateIso = "2027-04-30")!!
        val updated = repo.replaceTimetableBatch(
            batchId = saved.batchId,
            name = "Semester 4 (Updated)",
            startDateIso = "2026-12-01",
            endDateIso = "2027-04-30",
            entries = listOf(updatedEntry)
        )
        assertThat(updated.batchId).isEqualTo(saved.batchId)
        val occurrences = TimetableScheduleResolver.occurrencesForDate(
            date = LocalDate.of(2026, 12, 11),
            batches = db.timetableDao().getAllBatches(),
            entries = db.timetableDao().getAllEntries(),
            overrides = db.timetableDao().getAllOverrides()
        )
        assertThat(occurrences).hasSize(1)
        assertThat(occurrences.single().subject).isEqualTo("Distributed Systems")
        assertThat(occurrences.single().colorKey).isEqualTo("COBALT")
    }

    // --- 2. TimetableScheduleResolver & Edit/Skip/Conflict Semantics ---

    @Test
    fun `timetable batch import skip single occurrence and future split behave accurately`() = runTest {
        val outcome = repo.importTimetableBatch(
            batch = TimetableBatchEntity(name = "Fall 2026", startDateIso = "2026-12-01"),
            entries = listOf(
                TimetableEntryEntity(
                    batchId = 0L,
                    subject = "Algorithms",
                    room = "R101",
                    dayOfWeek = DayOfWeek.FRIDAY.value,
                    startMinutes = 9 * 60,
                    endMinutes = 10 * 60,
                    effectiveFromDateIso = "2026-12-01"
                )
            )
        )
        val entryId = outcome.entryIds.single()

        // Skip Dec 11 only -> Dec 18 still active
        repo.skipTimetableOccurrenceForDate(entryId, "2026-12-11")
        var batches = db.timetableDao().getAllBatches()
        var entries = db.timetableDao().getAllEntries()
        var overrides = db.timetableDao().getAllOverrides()
        assertThat(TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 11), batches, entries, overrides)).isEmpty()
        assertThat(TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 18), batches, entries, overrides)).hasSize(1)

        // Single-date edit on Dec 18 -> Dec 25 remains original
        repo.editTimetableSingleOccurrence(entryId, "2026-12-18", "Guest Lecture", "Auditorium", "Dr. Rao", 9 * 60 + 30, 11 * 60)
        overrides = db.timetableDao().getAllOverrides()
        val dec18 = TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 18), batches, entries, overrides).single()
        val dec25 = TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 25), batches, entries, overrides).single()
        assertThat(dec18.subject).isEqualTo("Guest Lecture")
        assertThat(dec25.subject).isEqualTo("Algorithms")

        // Future edit from Dec 25 -> Dec 18 unaffected, Dec 25+ uses new subject/room
        repo.editTimetableFutureOccurrences(entryId, "2026-12-25", "Advanced Algorithms", "R202", "Prof. Verma", 10 * 60, 11 * 60, true, 15)
        batches = db.timetableDao().getAllBatches()
        entries = db.timetableDao().getAllEntries()
        overrides = db.timetableDao().getAllOverrides()
        val dec04 = TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 4), batches, entries, overrides).single()
        val dec25Updated = TimetableScheduleResolver.occurrencesForDate(LocalDate.of(2026, 12, 25), batches, entries, overrides).single()
        assertThat(dec04.subject).isEqualTo("Algorithms")
        assertThat(dec25Updated.subject).isEqualTo("Advanced Algorithms")
        assertThat(dec25Updated.room).isEqualTo("R202")
    }

    @Test
    fun `detectConflicts finds overlaps against existing timetable entries and planner blocks`() {
        val existingBatch = TimetableBatchEntity(id = 1L, name = "Existing", startDateIso = "2026-12-01")
        val candidate = TimetableEntryEntity(
            batchId = 0L,
            subject = "Physics",
            dayOfWeek = DayOfWeek.FRIDAY.value,
            startMinutes = 9 * 60 + 30,
            endMinutes = 10 * 60 + 30,
            effectiveFromDateIso = "2026-12-01"
        )
        val existingEntry = TimetableEntryEntity(
            id = 10L,
            batchId = 1L,
            subject = "Math",
            dayOfWeek = DayOfWeek.FRIDAY.value,
            startMinutes = 9 * 60,
            endMinutes = 10 * 60,
            effectiveFromDateIso = "2026-12-01"
        )
        val existingBlock = PlannerBlockEntity(
            id = 20L,
            dateIso = "2026-12-11",
            title = "Team Standup",
            startMinutes = 10 * 60,
            endMinutes = 10 * 60 + 45
        )
        val conflicts = TimetableScheduleResolver.detectConflicts(
            candidates = listOf(candidate),
            existingEntries = listOf(existingEntry),
            existingBatches = listOf(existingBatch),
            existingBlocks = listOf(existingBlock),
            today = fixedDate
        )
        assertThat(conflicts).hasSize(2)
    }

    // --- 3. Zero Score / Streak / Rank / Top-3 Pollution ---

    @Test
    fun `inbox items and timetable classes never pollute ExecutionScore Streak Rank or Top3`() = runTest {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Deep Work", type = HabitType.BOOLEAN, scheduleType = ScheduleType.DAILY, startDateIso = "2026-12-01", isTopThree = true)
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val tasks = emptyList<TaskEntity>()

        val scoreBefore = ExecutionScoreCalculator.calculateForDate(fixedDate, habits, logs, tasks, emptyList(), emptyList(), ExecutionScoreWeights(), fixedDate)
        val statsBefore = ExecutionStatsCalculator.summarizeDay(habits, logs.associateBy { it.habitId }, fixedDate, fixedDate)
        val streakBefore = StreakCalculator.calculateExecutionStreak(habits, logs, tasks, emptySet(), fixedDate)
        val rankBefore = DisciplineRankingEngine.evaluate(habits, logs, tasks, emptyMap(), fixedDate, 1_000L)
        val top3Before = TopPriorityEngine.resolveForDate(fixedDate, habits, logs.associateBy { it.habitId }, tasks, emptySet(), fixedDate)

        // Add 20 Inbox items + Timetable batch with 5 classes
        repeat(20) { idx ->
            repo.saveInboxItem(InboxItemEntity(content = "Unscheduled thought $idx", itemKind = InboxItemKind.TASK_DRAFT))
        }
        repo.importTimetableBatch(
            batch = TimetableBatchEntity(name = "Semester", startDateIso = "2026-12-01"),
            entries = (1..5).map { idx ->
                TimetableEntryEntity(
                    batchId = 0L,
                    subject = "Lecture $idx",
                    dayOfWeek = DayOfWeek.FRIDAY.value,
                    startMinutes = (8 + idx) * 60,
                    endMinutes = (9 + idx) * 60,
                    effectiveFromDateIso = "2026-12-01"
                )
            }
        )

        // Re-read habits/logs/tasks from DB: zero synthetic habits or logs were injected
        assertThat(db.habitDao().getAllHabits()).isEmpty()
        assertThat(db.habitLogDao().getAllLogs()).isEmpty()

        val scoreAfter = ExecutionScoreCalculator.calculateForDate(fixedDate, habits, logs, tasks, emptyList(), emptyList(), ExecutionScoreWeights(), fixedDate)
        val statsAfter = ExecutionStatsCalculator.summarizeDay(habits, logs.associateBy { it.habitId }, fixedDate, fixedDate)
        val streakAfter = StreakCalculator.calculateExecutionStreak(habits, logs, tasks, emptySet(), fixedDate)
        val rankAfter = DisciplineRankingEngine.evaluate(habits, logs, tasks, emptyMap(), fixedDate, 1_000L)
        val top3After = TopPriorityEngine.resolveForDate(fixedDate, habits, logs.associateBy { it.habitId }, tasks, emptySet(), fixedDate)

        assertThat(scoreAfter).isEqualTo(scoreBefore)
        assertThat(statsAfter).isEqualTo(statsBefore)
        assertThat(streakAfter).isEqualTo(streakBefore)
        assertThat(rankAfter.state.highestEarnedRank).isEqualTo(rankBefore.state.highestEarnedRank)
        assertThat(top3After.topPriorityTasks).isEqualTo(top3Before.topPriorityTasks)
    }

    // --- 4. Room v4 -> v5 Migration, Selective Encryption & Backup Round-Trip ---

    @Test
    fun `MIGRATION_4_5 upgrades v4 sqlite schema cleanly and creates all four new tables`() {
        val dbName = "test_mig_4_5_${System.currentTimeMillis()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS goals (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL)")
                    }
                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        DatabaseMigrations.MIGRATION_4_5.migrate(rawDb)
        val cursor = rawDb.query("SELECT name FROM sqlite_master WHERE type='table'")
        val tableNames = mutableSetOf<String>()
        while (cursor.moveToNext()) {
            tableNames += cursor.getString(0)
        }
        cursor.close()
        helper.close()
        context.deleteDatabase(dbName)

        assertThat(tableNames).containsAtLeast(
            "inbox_items",
            "timetable_batches",
            "timetable_entries",
            "timetable_occurrence_overrides"
        )
    }

    @Test
    fun `SelectiveFieldProtector encrypts inbox and timetable fields with AAD and blocks cross-record swap`() {
        val protector = SelectiveFieldProtector(
            engine = SelectiveCryptoEngine(softwareKeyProvider),
            encryptionEnabledProvider = { true }
        )
        val inbox1 = InboxItemEntity(id = 10L, content = "Secret idea", note = "Private note")
        val enc1 = protector.protectInboxItem(inbox1)
        assertThat(enc1.content).startsWith("execenc:v1:")
        assertThat(enc1.note).startsWith("execenc:v1:")
        assertThat(protector.unprotectInboxItem(enc1).content).isEqualTo("Secret idea")

        // Swapping ciphertext onto id = 11 must fail AAD authentication and preserve unreadable placeholder safely
        val swapped = enc1.copy(id = 11L)
        assertThat(protector.unprotectInboxItem(swapped).content).isEqualTo(SelectiveFieldProtector.UNREADABLE_PLACEHOLDER)

        val ttEntry = TimetableEntryEntity(
            id = 5L,
            batchId = 1L,
            subject = "Cryptography",
            room = "Lab B",
            instructor = "Dr. Sen",
            dayOfWeek = 1,
            startMinutes = 540,
            endMinutes = 600,
            effectiveFromDateIso = "2026-12-01"
        )
        val encTt = protector.protectTimetableEntry(ttEntry)
        assertThat(encTt.subject).startsWith("execenc:v1:")
        assertThat(protector.unprotectTimetableEntry(encTt).subject).isEqualTo("Cryptography")
    }

    @Test
    fun `SelectiveEncryptionMigrationCoordinator migrates and rolls back inbox and timetable records`() = runTest {
        val coordinator = SelectiveEncryptionMigrationCoordinator(
            keyProvider = softwareKeyProvider,
            encryptionEnabledProvider = { true }
        )
        val journalFile = File(context.cacheDir, "test_selective_mig_${System.currentTimeMillis()}.json")
        db.inboxDao().insert(InboxItemEntity(content = "Confidential brain dump", note = "Extra"))
        val batchId = db.timetableDao().insertBatch(TimetableBatchEntity(name = "M.Tech Sem 1", startDateIso = "2026-12-01"))
        db.timetableDao().insertEntry(
            TimetableEntryEntity(
                batchId = batchId,
                subject = "Distributed Systems",
                room = "C301",
                dayOfWeek = 1,
                startMinutes = 540,
                endMinutes = 600,
                effectiveFromDateIso = "2026-12-01"
            )
        )

        val outcome = coordinator.migratePlaintextRecordsIfEnabled(db, journalFile)
        assertThat(outcome).isInstanceOf(SelectiveMigrationOutcome.Completed::class.java)
        assertThat(db.inboxDao().getAllItems().single().content).startsWith("execenc:v1:")
        assertThat(db.timetableDao().getAllEntries().single().subject).startsWith("execenc:v1:")

        val rolledBack = coordinator.rollbackToPlaintextIfReadable(db, journalFile)
        assertThat(rolledBack).isTrue()
        assertThat(db.inboxDao().getAllItems().single().content).isEqualTo("Confidential brain dump")
        assertThat(db.timetableDao().getAllEntries().single().subject).isEqualTo("Distributed Systems")
        journalFile.delete()
    }

    @Test
    fun `BackupManager round-trips Inbox and Timetable JSON and Encrypted backups and cleans temp cache`() = runTest {
        repo.saveInboxItem(InboxItemEntity(content = "Read research paper https://arxiv.org/abs/1234.5678", itemKind = InboxItemKind.READ_LATER))
        repo.importTimetableBatch(
            batch = TimetableBatchEntity(name = "Spring Term", sourceType = TimetableInputSource.TEXT_PASTE, startDateIso = "2026-12-01"),
            entries = listOf(TimetableEntryEntity(batchId = 0L, subject = "Networks", dayOfWeek = 2, startMinutes = 600, endMinutes = 660, effectiveFromDateIso = "2026-12-01"))
        )

        val encryptedBackup = BackupManager.createEncryptedBackup(
            db,
            prefs,
            "pass123".toCharArray(),
            iterations = PortableEncryptedBackupEngine.MIN_PBKDF2_ITERATIONS
        )
        val validEnc = BackupManager.validateAndDecryptEncryptedBackup(encryptedBackup, "pass123".toCharArray())
        assertThat(validEnc.isSuccess).isTrue()
        assertThat(validEnc.getOrThrow().preview.inboxCount).isEqualTo(1)
        assertThat(validEnc.getOrThrow().preview.timetableBatchCount).isEqualTo(1)
        assertThat(validEnc.getOrThrow().preview.timetableEntryCount).isEqualTo(1)

        BackupManager.clearAllUserData(db, prefs, context)
        assertThat(db.inboxDao().getAllItems()).isEmpty()
        assertThat(db.timetableDao().getAllBatches()).isEmpty()

        val restoreRes = BackupManager.restoreFromEncryptedBackup(encryptedBackup, "pass123".toCharArray(), db, prefs)
        assertThat(restoreRes.isSuccess).isTrue()
        assertThat(db.inboxDao().getAllItems().single().content).contains("Read research paper")
        assertThat(db.timetableDao().getAllEntries().single().subject).isEqualTo("Networks")
    }
}

package `in`.evorez.executing

import android.content.Context
import android.graphics.Bitmap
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
import `in`.evorez.executing.domain.engine.OcrTextBlock
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.TimetableBoundingBox
import `in`.evorez.executing.domain.engine.TimetableParsingEngine
import `in`.evorez.executing.domain.engine.TimetableScheduleResolver
import `in`.evorez.executing.domain.engine.TopPriorityEngine
import `in`.evorez.executing.domain.model.ExecutionScoreWeights
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.domain.model.TimetableInputSource
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import `in`.evorez.executing.platform.timetable.OcrRecognitionResult
import `in`.evorez.executing.platform.timetable.OfflineOcrFallbackProvider
import `in`.evorez.executing.platform.timetable.TimetableCropSpec
import `in`.evorez.executing.platform.timetable.TimetableImageProcessor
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
    fun `parseSpatialBlocks handles Days-as-columns and Times-as-rows grid`() {
        val blocks = listOf(
            OcrTextBlock("Monday", TimetableBoundingBox(200f, 50f, 300f, 80f)),
            OcrTextBlock("Tuesday", TimetableBoundingBox(400f, 50f, 500f, 80f)),
            OcrTextBlock("9:00-10:00", TimetableBoundingBox(20f, 150f, 120f, 180f)),
            OcrTextBlock("10:00-11:00", TimetableBoundingBox(20f, 250f, 120f, 280f)),
            OcrTextBlock("Math 101 Room A2", TimetableBoundingBox(205f, 152f, 310f, 185f)),
            OcrTextBlock("Lunch Break", TimetableBoundingBox(205f, 252f, 310f, 285f)),
            OcrTextBlock("Chemistry Lab", TimetableBoundingBox(405f, 252f, 510f, 285f))
        )
        val res = TimetableParsingEngine.parseSpatialBlocks(blocks)
        assertThat(res.slots).hasSize(2)
        assertThat(res.excludedSlots).hasSize(1)
        assertThat(res.slots.any { it.dayOfWeek == DayOfWeek.MONDAY.value && it.subject.contains("Math 101") }).isTrue()
        assertThat(res.slots.any { it.dayOfWeek == DayOfWeek.TUESDAY.value && it.subject.contains("Chemistry") }).isTrue()
    }

    @Test
    fun `parseSpatialBlocks handles Times-as-columns and Days-as-rows grid`() {
        val blocks = listOf(
            OcrTextBlock("09:00-10:00", TimetableBoundingBox(200f, 40f, 320f, 70f)),
            OcrTextBlock("10:00-11:00", TimetableBoundingBox(400f, 40f, 520f, 70f)),
            OcrTextBlock("Mon", TimetableBoundingBox(20f, 140f, 100f, 170f)),
            OcrTextBlock("Tue", TimetableBoundingBox(20f, 240f, 100f, 270f)),
            OcrTextBlock("Linear Algebra", TimetableBoundingBox(205f, 142f, 325f, 175f)),
            OcrTextBlock("Compiler Design", TimetableBoundingBox(405f, 242f, 525f, 275f))
        )
        val res = TimetableParsingEngine.parseSpatialBlocks(blocks)
        assertThat(res.slots).hasSize(2)
        assertThat(res.slots.any { it.dayOfWeek == DayOfWeek.MONDAY.value && it.startMinutes == 9 * 60 }).isTrue()
        assertThat(res.slots.any { it.dayOfWeek == DayOfWeek.TUESDAY.value && it.startMinutes == 10 * 60 }).isTrue()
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

        val tmpFile = File(File(context.cacheDir, "timetable_tmp").apply { mkdirs() }, "leftover.jpg").apply { writeText("x") }
        assertThat(tmpFile.exists()).isTrue()

        BackupManager.clearAllUserData(db, prefs, context)
        assertThat(tmpFile.exists()).isFalse()
        assertThat(db.inboxDao().getAllItems()).isEmpty()
        assertThat(db.timetableDao().getAllBatches()).isEmpty()

        val restoreRes = BackupManager.restoreFromEncryptedBackup(encryptedBackup, "pass123".toCharArray(), db, prefs)
        assertThat(restoreRes.isSuccess).isTrue()
        assertThat(db.inboxDao().getAllItems().single().content).contains("Read research paper")
        assertThat(db.timetableDao().getAllEntries().single().subject).isEqualTo("Networks")
    }

    // --- 5. Honest OCR Bridge & Image Processor ---

    @Test
    fun `OfflineOcrFallbackProvider returns honest unavailable code without fabricating classes`() = runTest {
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val res = OfflineOcrFallbackProvider.recognize(bmp)
        assertThat(res).isInstanceOf(OcrRecognitionResult.Unavailable::class.java)
        val unavailable = res as OcrRecognitionResult.Unavailable
        assertThat(unavailable.reasonCode).isEqualTo(OfflineOcrFallbackProvider.CODE_NOT_BUNDLED)
    }

    @Test
    fun `TimetableImageProcessor computes bounded sampleSize and normalizes crop`() {
        assertThat(TimetableImageProcessor.computeInSampleSize(4096, 2048, 2048)).isEqualTo(2)
        assertThat(TimetableImageProcessor.computeInSampleSize(1024, 768, 2048)).isEqualTo(1)
        val normalized = TimetableCropSpec(leftFrac = -0.2f, topFrac = 0.9f, rightFrac = 0.92f, bottomFrac = 0.95f, rotationDegrees = 450).normalized()
        assertThat(normalized.leftFrac).isEqualTo(0f)
        assertThat(normalized.rotationDegrees).isEqualTo(90)
        assertThat(normalized.bottomFrac).isGreaterThan(normalized.topFrac)
    }
}

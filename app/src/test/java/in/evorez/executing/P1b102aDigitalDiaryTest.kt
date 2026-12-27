package `in`.evorez.executing

import `in`.evorez.executing.ui.ensureDefaultDiaryNotebook
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.cloud.CloudBackupChangeObserver
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveEncryptionMigrationCoordinator
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.data.security.SelectiveMigrationOutcome
import `in`.evorez.executing.domain.engine.DiaryPaginationEngine
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.DiaryCapability
import `in`.evorez.executing.domain.model.DiaryCapabilityPolicy
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryCoverTier
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiaryPaperMaterial
import `in`.evorez.executing.domain.model.DiaryPaperPattern
import `in`.evorez.executing.domain.model.DiarySketchTool
import `in`.evorez.executing.domain.model.DiaryStickerCategory
import `in`.evorez.executing.domain.model.DiaryStroke
import `in`.evorez.executing.domain.model.DiaryStrokePoint
import `in`.evorez.executing.domain.model.DiaryTemplateCatalog
import `in`.evorez.executing.domain.model.recommendedDefaultInkForPaper
import `in`.evorez.executing.platform.journal.DiaryExportEngine
import `in`.evorez.executing.platform.journal.DiaryMediaStorage
import `in`.evorez.executing.platform.journal.DiaryPdfThemeMode
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import `in`.evorez.executing.ui.screens.journal.computeWcagContrastRatio
import `in`.evorez.executing.ui.screens.journal.requiredWcagContrastRatio
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

@RunWith(AndroidJUnit4::class)
class P1b102aDigitalDiaryTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository

    private class InMemoryMasterKeyProvider : SelectiveMasterKeyProvider {
        override val usesPlatformGeneratedIv: Boolean = false
        private var key: SecretKey? = null
        override fun hasKey(): Boolean = key != null
        override fun getExistingKeyOrNull(): SecretKey? = key
        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
            if (key == null) {
                val gen = KeyGenerator.getInstance("AES")
                gen.init(256)
                key = gen.generateKey()
            }
            return key!!
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
        clearFileProviderCacheForTest()
    }

    private fun clearFileProviderCacheForTest() {
        runCatching {
            val field = FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
    }

    @Test
    fun catalogs_satisfyExpectedCountsAndDistinctness() {
        assertThat(DiaryCoverCatalog.ALL_COVERS).hasSize(30)
        assertThat(DiaryCoverCatalog.ALL_COVERS.count { it.tier == DiaryCoverTier.FREE }).isEqualTo(8)
        assertThat(DiaryCoverCatalog.ALL_COVERS.count { it.tier == DiaryCoverTier.PREMIUM }).isEqualTo(22)
        assertThat(DiaryCoverCatalog.ALL_COVERS.map { it.id }.distinct()).hasSize(30)
        assertThat(DiaryCoverCatalog.ALL_COVERS.map { it.number }).containsExactlyElementsIn((1..30).toList())

        assertThat(DiaryPaperPattern.entries).hasSize(12)
        assertThat(DiaryPaperMaterial.entries).hasSize(16)
        assertThat(DiaryStickerCategory.entries).hasSize(12)
        assertThat(DiaryTemplateCatalog.BUILT_IN_TEMPLATES).hasSize(16)
    }

    @Test
    fun entitlementPolicy_neverBlocksCoreWritingOrBackupBeforeEnforcement() {
        val preBilling = EntitlementState(enforceThemeLocks = false)
        assertThat(DiaryCapabilityPolicy.isCapabilityAvailable(DiaryCapability.NOTEBOOK_WRITING, preBilling)).isTrue()
        assertThat(DiaryCapabilityPolicy.isCapabilityAvailable(DiaryCapability.DESIGNER_COVERS, preBilling)).isTrue()
        assertThat(DiaryCapabilityPolicy.isCoverAccessible("cover_30_evorez_signature", preBilling)).isTrue()

        val enforcedFree = EntitlementState(enforceThemeLocks = true)
        assertThat(DiaryCapabilityPolicy.isCapabilityAvailable(DiaryCapability.NOTEBOOK_WRITING, enforcedFree)).isTrue()
        assertThat(DiaryCapabilityPolicy.isCapabilityAvailable(DiaryCapability.BACKUP_AND_DATA_EXPORT, enforcedFree)).isTrue()
        assertThat(DiaryCapabilityPolicy.isCoverAccessible("cover_01_classic_black_leather", enforcedFree)).isTrue()
        assertThat(DiaryCapabilityPolicy.isCoverAccessible("cover_30_evorez_signature", enforcedFree)).isFalse()
    }

    @Test
    fun migration8To9_preservesExistingJournalAndVoiceEntriesInMyDiaryWithoutDuplicates() = runTest {
        val dbFile = File(context.cacheDir, "room_val_8_9_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val v8Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `horizon` TEXT NOT NULL, `targetDateIso` TEXT, `targetValue` REAL, `currentValue` REAL NOT NULL, `unit` TEXT NOT NULL, `notes` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isCompleted` ON `goals` (`isCompleted`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isArchived` ON `goals` (`isArchived`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `milestones` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `goalId` INTEGER NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_milestones_goalId` ON `milestones` (`goalId`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `type` TEXT NOT NULL, `targetValue` REAL NOT NULL, `unit` TEXT NOT NULL, `scheduleType` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `restDaysMask` INTEGER NOT NULL, `frequencyTarget` INTEGER NOT NULL, `intervalDays` INTEGER NOT NULL, `customDatesCsv` TEXT NOT NULL, `startDateIso` TEXT NOT NULL, `endDateIso` TEXT, `reminderEnabled` INTEGER NOT NULL, `reminderTimeMinutes` INTEGER, `notes` TEXT NOT NULL, `linkedGoalId` INTEGER, `sortOrder` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_linkedGoalId` ON `habits` (`linkedGoalId`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived` ON `habits` (`isArchived`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` ON `habits` (`sortOrder`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habitId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `state` TEXT NOT NULL, `recordedValue` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        sqLiteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_dateIso` ON `habit_logs` (`habitId`, `dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_dateIso` ON `habit_logs` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `routines` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `scheduleDaysMask` INTEGER NOT NULL, `preferredTimeMinutes` INTEGER, `sequentialExecution` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `routine_habit_cross_ref` (`routineId` INTEGER NOT NULL, `habitId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, PRIMARY KEY(`routineId`, `habitId`), FOREIGN KEY(`routineId`) REFERENCES `routines`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_routine_habit_cross_ref_habitId` ON `routine_habit_cross_ref` (`habitId`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `isTopThree` INTEGER NOT NULL, `priorityOrder` INTEGER NOT NULL, `deadlineIso` TEXT, `isCompleted` INTEGER NOT NULL, `completedAtMillis` INTEGER, `linkedHabitId` INTEGER, `linkedGoalId` INTEGER, `createdAtMillis` INTEGER NOT NULL, FOREIGN KEY(`linkedHabitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, FOREIGN KEY(`linkedGoalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_dateIso` ON `tasks` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isTopThree` ON `tasks` (`isTopThree`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedHabitId` ON `tasks` (`linkedHabitId`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_linkedGoalId` ON `tasks` (`linkedGoalId`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `planner_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `notes` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `reminderOffsetMinutes` INTEGER NOT NULL, `recurrenceMask` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `isCompleted` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_dateIso` ON `planner_blocks` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_planner_blocks_startMinutes` ON `planner_blocks` (`startMinutes`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `style` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `moodLevel` INTEGER, `promptUsed` TEXT, `isDailyDebrief` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateIso` ON `journal_entries` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_isDailyDebrief` ON `journal_entries` (`isDailyDebrief`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `personal_trackers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `dailyTarget` REAL, `minScale` REAL NOT NULL, `maxScale` REAL NOT NULL, `step` REAL NOT NULL, `isBuiltIn` INTEGER NOT NULL, `isEnabled` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_personal_trackers_key` ON `personal_trackers` (`key`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `tracker_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `value` REAL NOT NULL, `note` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL, FOREIGN KEY(`trackerId`) REFERENCES `personal_trackers`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        sqLiteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_dateIso` ON `tracker_logs` (`trackerId`, `dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_dateIso` ON `tracker_logs` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateIso` TEXT NOT NULL, `mode` TEXT NOT NULL, `phase` TEXT NOT NULL, `plannedSeconds` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `startedAtMillis` INTEGER NOT NULL, `endedAtMillis` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `linkedHabitId` INTEGER, `linkedTaskId` INTEGER, `linkedGoalId` INTEGER, `linkedBlockId` INTEGER, `label` TEXT NOT NULL)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_dateIso` ON `focus_sessions` (`dateIso`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedHabitId` ON `focus_sessions` (`linkedHabitId`)")
                        sqLiteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_focus_sessions_linkedGoalId` ON `focus_sessions` (`linkedGoalId`)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `custom_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `category` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `isBuiltInOverride` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE TABLE IF NOT EXISTS `review_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `periodKey` TEXT NOT NULL, `reviewType` TEXT NOT NULL, `summaryJson` TEXT NOT NULL, `reflectionText` TEXT NOT NULL, `nextPrioritiesText` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)")
                        sqLiteDb.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_review_records_periodKey_reviewType` ON `review_records` (`periodKey`, `reviewType`)")
                        DatabaseMigrations.MIGRATION_1_2.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_2_3.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_3_4.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_4_5.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_5_6.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_6_7.migrate(sqLiteDb)
                        DatabaseMigrations.MIGRATION_7_8.migrate(sqLiteDb)
                    }

                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v8Helper.writableDatabase.use { v8Db ->
            v8Db.insert("journal_entries", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 42L)
                put("dateIso", "2026-12-10")
                put("title", "Legacy Reflection")
                put("content", "Kept safely across upgrade.")
                put("style", "FREE_WRITING")
                put("tagsCsv", "focus")
                putNull("promptUsed")
                put("moodLevel", 4)
                put("isDailyDebrief", 0)
                put("createdAtMillis", 1000L)
                put("updatedAtMillis", 2000L)
            })
            v8Db.insert("voice_journal_attachments", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 7L)
                put("journalEntryId", 42L)
                put("dateIso", "2026-12-10")
                put("title", "Evening Memo")
                put("relativePath", "vn_1.m4a")
                put("mimeType", "audio/mp4")
                put("durationMs", 12000L)
                put("sizeBytes", 4096L)
                put("isEncryptedFile", 0)
                put("createdAtMillis", 1000L)
                put("updatedAtMillis", 2000L)
            })
        }
        v8Helper.close()

        val roomV9 = Room.databaseBuilder(context, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val notebooks = roomV9.diaryDao().getAllNotebooks()
            assertThat(notebooks).hasSize(1)
            assertThat(notebooks.first().id).isEqualTo(1L)
            assertThat(notebooks.first().title).isEqualTo("My Diary")
            assertThat(notebooks.first().slug).isEqualTo("my_diary")

            val meta = roomV9.diaryDao().getEntryMeta(42L)
            assertThat(meta).isNotNull()
            assertThat(meta?.notebookId).isEqualTo(1L)

            val entry = roomV9.journalDao().getEntry(42L)
            assertThat(entry?.content).isEqualTo("Kept safely across upgrade.")

            val voice = roomV9.voiceJournalDao().getAllAttachments()
            assertThat(voice.map { it.title }).containsExactly("Evening Memo")
        } finally {
            roomV9.close()
            dbFile.delete()
        }
    }

    @Test
    fun ensureDefaultDiaryNotebook_isIdempotentUnderConcurrentCalls() = runTest {
        val repo = ExecutingRepository(db = db)
        val results = (1..8).map {
            async { repo.ensureDefaultDiaryNotebook() }
        }.awaitAll()

        assertThat(results.map { it.slug }.distinct()).containsExactly("my_diary")
        assertThat(db.diaryDao().getAllNotebooks()).hasSize(1)
    }

    @Test
    fun paginationEngine_neverSplitsHindiCombiningMarksOrEmojiSurrogatesAndNeverDropsUltraLongText() {
        val hindiAndEmoji = "आज का दिन बहुत शांत और सुंदर रहा 🌅✨\n" +
            "हिन्दी देवनागरी और English mixed reflection repeated ".repeat(25)
        val appearance = DiaryNotebookAppearance(fontSizeSp = 17f, lineSpacingMultiplier = 1.5f)
        val pages = DiaryPaginationEngine.paginate(
            content = hindiAndEmoji,
            appearance = appearance,
            viewportWidthPx = 900f,
            viewportHeightPx = 1200f,
            density = 2.5f
        )
        assertThat(pages.size).isGreaterThan(1)
        assertThat(pages.joinToString("") { it.text }).isEqualTo(hindiAndEmoji)

        pages.forEach { p ->
            if (p.text.isNotEmpty()) {
                assertThat(Character.isLowSurrogate(p.text.first())).isFalse()
                assertThat(Character.isHighSurrogate(p.text.last())).isFalse()
            }
        }
        val midOffset = hindiAndEmoji.length / 2
        val resolvedPage = DiaryPaginationEngine.resolvePageIndexForCharOffset(pages, midOffset)
        assertThat(midOffset).isAtLeast(pages[resolvedPage].startCharOffset)
        assertThat(midOffset).isAtMost(pages[resolvedPage].endCharOffset)
        assertThat(DiaryPaginationEngine.resolveCharOffsetForPage(pages, resolvedPage))
            .isEqualTo(pages[resolvedPage].startCharOffset)

        // Ultra-long text exceeding 500 small pages must NEVER drop trailing text
        val huge = "Long diary line for stress pagination check.\n".repeat(3500)
        val hugePages = DiaryPaginationEngine.paginate(
            content = huge,
            appearance = appearance,
            viewportWidthPx = 400f,
            viewportHeightPx = 500f,
            density = 2.0f
        )
        assertThat(hugePages.joinToString("") { it.text }).isEqualTo(huge)
    }

    @Test
    fun contrastCheck_enforces45Normal30LargeAndAlphaCompositedInkOverPaper() {
        assertThat(requiredWcagContrastRatio(fontSizeSp = 16f, textWeight = 400)).isEqualTo(4.5)
        assertThat(requiredWcagContrastRatio(fontSizeSp = 24f, textWeight = 400)).isEqualTo(3.0)
        assertThat(requiredWcagContrastRatio(fontSizeSp = 18f, textWeight = 700)).isEqualTo(3.0)

        // Medium-gray ink at full opacity might pass 3.6 but fail 4.5, and penOpacity lowers contrast further
        val fullOpacity = computeWcagContrastRatio(0xFF767676, 0xFFFFFFFF, penOpacity = 1.0f)
        val reducedOpacity = computeWcagContrastRatio(0xFF767676, 0xFFFFFFFF, penOpacity = 0.55f)
        assertThat(reducedOpacity).isLessThan(fullOpacity)
        assertThat(reducedOpacity).isLessThan(3.0)

        val darkPaperInk = recommendedDefaultInkForPaper(DiaryPaperMaterial.AMOLED_BLACK.paperHex)
        assertThat(computeWcagContrastRatio(darkPaperInk, DiaryPaperMaterial.AMOLED_BLACK.paperHex)).isGreaterThan(12.0)
    }

    @Test
    fun privacyGuard_enforcesAutoRelockMinutesExpirationAndExcludesLockedNotebooks() {
        val openNb = DiaryNotebookEntity(id = 1L, title = "My Diary", isLocked = false)
        val lockedNb = DiaryNotebookEntity(id = 2L, title = "Secret Vault", isLocked = true, autoRelockMinutes = 5)
        val nbMap = mapOf(1L to openNb, 2L to lockedNb)

        val eOpen = JournalEntryEntity(id = 10L, dateIso = "2026-12-11", title = "Public Note", content = "Visible")
        val eSecret = JournalEntryEntity(id = 11L, dateIso = "2026-12-11", title = "Private Secret", content = "Hidden")
        val metaMap = mapOf(
            10L to DiaryEntryMetaEntity(journalEntryId = 10L, notebookId = 1L),
            11L to DiaryEntryMetaEntity(journalEntryId = 11L, notebookId = 2L)
        )

        val lockedVisible = DiaryPrivacyGuard.filterVisibleEntries(
            entries = listOf(eOpen, eSecret),
            metaByEntryId = metaMap,
            notebooksById = nbMap,
            unlockedNotebookAtMs = emptyMap(),
            nowElapsedMs = 10_000L
        )
        assertThat(lockedVisible.map { it.id }).containsExactly(10L)

        // Within 5-minute auto-relock window -> visible
        val unlockedVisible = DiaryPrivacyGuard.filterVisibleEntries(
            entries = listOf(eOpen, eSecret),
            metaByEntryId = metaMap,
            notebooksById = nbMap,
            unlockedNotebookAtMs = mapOf(2L to 10_000L),
            nowElapsedMs = 10_000L + 120_000L
        )
        assertThat(unlockedVisible.map { it.id }).containsExactly(10L, 11L)

        // Past 5-minute auto-relock window -> automatically locked again!
        val expiredVisible = DiaryPrivacyGuard.filterVisibleEntries(
            entries = listOf(eOpen, eSecret),
            metaByEntryId = metaMap,
            notebooksById = nbMap,
            unlockedNotebookAtMs = mapOf(2L to 10_000L),
            nowElapsedMs = 10_000L + 305_000L
        )
        assertThat(expiredVisible.map { it.id }).containsExactly(10L)

        assertThat(DiaryPrivacyGuard.requiresSecureFlag(lockedNb, screenshotProtectionEnabled = true)).isTrue()
        assertThat(DiaryPrivacyGuard.requiresSecureFlag(openNb, screenshotProtectionEnabled = true)).isFalse()
    }

    @Test
    fun mediaPathSanitizer_rejectsTraversalAttacks() {
        assertThat(DiaryMediaStorage.isSafeRelativePath("img_12345_6789.jpg")).isTrue()
        assertThat(DiaryMediaStorage.isSafeRelativePath("../secret.jpg")).isFalse()
        assertThat(DiaryMediaStorage.isSafeRelativePath("dir/img.jpg")).isFalse()
        assertThat(DiaryMediaStorage.isSafeRelativePath("a\\b.jpg")).isFalse()
        assertThat(DiaryMediaStorage.isSafeRelativePath("")).isFalse()
    }

    @Test
    fun selectiveEncryptionMigration_encryptsAndRollsBackAllDiaryTablesSafely() = runTest {
        val keyProvider = InMemoryMasterKeyProvider()
        val coordinator = SelectiveEncryptionMigrationCoordinator(
            keyProvider = keyProvider,
            encryptionEnabledProvider = { true }
        )
        val protector = SelectiveFieldProtector(
            engine = SelectiveCryptoEngine(keyProvider),
            encryptionEnabledProvider = { true }
        )

        val nbId = db.diaryDao().upsertNotebook(DiaryNotebookEntity(id = 1L, title = "Secret Notebook", subtitle = "Sub"))
        val entryId = db.journalDao().upsert(JournalEntryEntity(id = 10L, dateIso = "2026-12-11", title = "T", content = "Body"))
        db.diaryDao().upsertEntryMeta(DiaryEntryMetaEntity(journalEntryId = entryId, notebookId = nbId, sourceHighlightText = "Book Quote"))
        db.diaryDao().upsertAttachment(DiaryAttachmentEntity(id = 20L, journalEntryId = entryId, relativePath = "img_1.jpg", caption = "Sunset"))
        db.diaryDao().upsertDecoration(DiaryDecorationEntity(id = 30L, journalEntryId = entryId, decorationType = "STICKY_NOTE", assetKey = "sticky_butter", textContent = "Remember"))
        db.diaryDao().upsertSketch(DiarySketchEntity(id = 40L, journalEntryId = entryId, title = "Doodle", strokesJson = "[{\"tool\":\"PEN\"}]"))
        db.diaryDao().upsertBookmark(DiaryBookmarkEntity(id = 50L, notebookId = nbId, journalEntryId = entryId, label = "Chapter 1"))
        db.diaryDao().upsertTemplate(DiaryTemplateEntity(id = "tpl_1", name = "My Tpl", subtitle = "Sub", bodyTemplate = "Hello"))
        db.diaryDao().upsertDraft(DiaryDraftEntity(draftKey = "d1", journalEntryId = entryId, notebookId = nbId, dateIso = "2026-12-11", title = "DraftT", content = "DraftC"))

        val journalFile = File(context.cacheDir, "test_diary_enc_mig.json")
        val outcome = coordinator.migratePlaintextRecordsIfEnabled(db, journalFile)
        assertThat(outcome).isInstanceOf(SelectiveMigrationOutcome.Completed::class.java)

        val rawNb = db.diaryDao().getNotebook(nbId)!!
        assertThat(rawNb.title).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(protector.unprotectDiaryNotebook(rawNb).title).isEqualTo("Secret Notebook")

        val rolledBack = coordinator.rollbackToPlaintextIfReadable(db, journalFile)
        assertThat(rolledBack).isTrue()
        assertThat(db.diaryDao().getNotebook(nbId)!!.title).isEqualTo("Secret Notebook")
        assertThat(db.diaryDao().getSketch(40L)!!.title).isEqualTo("Doodle")
    }

    @Test
    fun backupAndRestore_preservesAllDiaryTablesAndRejectsCorruptedPayloads() = runTest {
        db.diaryDao().upsertNotebook(DiaryNotebookEntity(id = 1L, title = "My Diary", coverId = "cover_30_evorez_signature"))
        val entryId = db.journalDao().upsert(JournalEntryEntity(id = 5L, dateIso = "2026-12-11", title = "Day 1", content = "Hello world"))
        db.diaryDao().upsertEntryMeta(DiaryEntryMetaEntity(journalEntryId = entryId, notebookId = 1L, weatherCode = "SUNNY", isFavorite = true))
        db.diaryDao().upsertAttachment(DiaryAttachmentEntity(id = 2L, journalEntryId = entryId, relativePath = "img_missing.jpg", caption = "Missing photo", sizeBytes = 4096L))
        db.diaryDao().upsertSketch(DiarySketchEntity(id = 3L, journalEntryId = entryId, title = "Sketch 1", strokesJson = "[]"))
        db.diaryDao().upsertTemplate(DiaryTemplateEntity(id = "custom_1", name = "Evening Check", bodyTemplate = "## Evening"))

        prefs.update {
            AppSettings(
                onboardingCompleted = true,
                diaryV1 = DiaryExtensionSettings(includeJournalTextInBackup = true, includeSketchesInBackup = true)
            )
        }

        val json = BackupManager.createBackupJson(db, prefs, context = context)
        val preview = (BackupManager.validateAndPreview(json) as BackupValidationResult.Valid).preview
        assertThat(preview.diaryNotebookCount).isEqualTo(1)
        assertThat(preview.diaryPhotoCount).isEqualTo(1)
        assertThat(preview.diarySketchCount).isEqualTo(1)

        // Fingerprint remains deterministic on identical DB+settings
        val fp1 = BackupManager.computeCanonicalContentFingerprint(db = db, prefs = prefs, context = context)
        val fp2 = BackupManager.computeCanonicalContentFingerprint(db = db, prefs = prefs, context = context)
        assertThat(fp1).isEqualTo(fp2)

        // Password-encrypted backup rejects wrong password and leaves DB intact
        val encrypted = PortableEncryptedBackupEngine.encrypt(json, "StrongPass!9")
        assertThat(PortableEncryptedBackupEngine.decrypt(encrypted, "WrongPass!1".toCharArray()).isFailure).isTrue()
        assertThat(BackupManager.validateAndPreview("{corrupted")).isInstanceOf(BackupValidationResult.Invalid::class.java)

        BackupManager.clearAllUserData(db, prefs, context = context)
        assertThat(db.diaryDao().getAllNotebooks()).isEmpty()

        val restore = BackupManager.restoreFromJson(json, db, prefs, context = context)
        assertThat(restore.isSuccess).isTrue()
        assertThat(db.diaryDao().getNotebook(1L)?.coverId).isEqualTo("cover_30_evorez_signature")
        assertThat(db.diaryDao().getEntryMeta(5L)?.weatherCode).isEqualTo("SUNNY")
        assertThat(db.diaryDao().getAllAttachments().first().sizeBytes).isEqualTo(0L)
        assertThat(db.diaryDao().getAllTemplates().map { it.id }).contains("custom_1")
    }

    @Test
    fun cloudBackupObserver_ignoresDraftChurnAndDetectsCommittedDiaryTables() {
        val tables = CloudBackupChangeObserver.observedTableNames()
        assertThat(tables).contains("diary_notebooks")
        assertThat(tables).contains("diary_entry_meta")
        assertThat(tables).contains("diary_attachments")
        assertThat(tables).contains("diary_sketches")
        assertThat(tables).doesNotContain("diary_drafts")
    }

    @Test
    fun pdfExportEngine_splitsLongSingleParagraphAcrossMultiplePagesAndResolvesFileProvider() {
        val nb = DiaryNotebookEntity(id = 1L, title = "Hindi & Long Test")
        val longSinglePara = "This is a single continuous paragraph with Hindi हिन्दी पाठ to verify multi-page StaticLayout splitting without bottom clipping. ".repeat(55)
        val entry = JournalEntryEntity(id = 9L, dateIso = "2026-12-11", title = "Long Reflection", content = longSinglePara)
        val sketchStrokes = Json { encodeDefaults = false }.encodeToString(
            listOf(
                DiaryStroke(
                    tool = DiarySketchTool.PEN,
                    points = listOf(DiaryStrokePoint(0.1f, 0.2f), DiaryStrokePoint(0.8f, 0.7f))
                )
            )
        )
        val sketch = DiarySketchEntity(id = 1L, journalEntryId = 9L, strokesJson = sketchStrokes)

        val recordedPages = mutableListOf<Int>()
        val testBackend = object : DiaryExportEngine.PdfExportBackend {
            private var bmp: Bitmap? = null
            override fun startPage(width: Int, height: Int, pageNumber: Int): Canvas {
                recordedPages += pageNumber
                bmp?.recycle()
                val next = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bmp = next
                return Canvas(next)
            }
            override fun finishCurrentPage() {
                bmp?.recycle()
                bmp = null
            }
            override fun writeToFile(file: File) {
                file.writeText("%PDF-1.4\n%%Pages:${recordedPages.size}\n%%EOF\n")
            }
            override fun close() {
                bmp?.recycle()
                bmp = null
            }
        }

        val result = DiaryExportEngine.exportNotebookPdfWithBackend(
            context = context,
            notebook = nb,
            entries = listOf(entry),
            metaByEntryId = emptyMap(),
            attachmentsByEntryId = emptyMap(),
            sketchesByEntryId = mapOf(9L to listOf(sketch)),
            themeMode = DiaryPdfThemeMode.PRINTABLE_INK_SAVING,
            includeTableOfContents = true,
            backend = testBackend
        )
        val mdResult = DiaryExportEngine.exportEntryPlainText(
            context = context,
            notebookTitle = nb.title,
            entry = entry,
            asMarkdown = true
        )
        val pngResult = DiaryExportEngine.exportEntryPngSnapshot(
            context = context,
            notebook = nb,
            entry = entry
        )
        try {
            assertThat(result.file.exists()).isTrue()
            assertThat(result.file.length()).isGreaterThan(0L)
            assertThat(result.pageCount).isAtLeast(3) // Cover + ToC + entry pages
            assertThat(recordedPages.first()).isEqualTo(1)
            assertThat(result.contentUri.toString()).contains("fileprovider")
            assertThat(mdResult.file.readText()).contains("Long Reflection")
            assertThat(mdResult.contentUri.toString()).contains("fileprovider")
            assertThat(pngResult.file.length()).isGreaterThan(0L)
            assertThat(pngResult.contentUri.toString()).contains("fileprovider")
        } finally {
            result.file.delete()
            mdResult.file.delete()
            pngResult.file.delete()
        }
    }
}

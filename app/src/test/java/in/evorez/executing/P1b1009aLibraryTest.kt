package `in`.evorez.executing

import `in`.evorez.executing.ui.saveBookAnchor
import `in`.evorez.executing.ui.saveBookBookmark
import `in`.evorez.executing.ui.saveBookHighlight
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.backup.BackupEnvelope
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardGenerator
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.domain.engine.ActiveReadingSessionTracker
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.LibraryCapabilityKey
import `in`.evorez.executing.domain.engine.LibraryCapabilityPolicy
import `in`.evorez.executing.domain.engine.LibraryRightsRegistry
import `in`.evorez.executing.domain.engine.LibraryStatsEngine
import `in`.evorez.executing.domain.engine.PaginationSpec
import `in`.evorez.executing.domain.model.BookCategory
import `in`.evorez.executing.domain.model.LibrarySortOrder
import `in`.evorez.executing.domain.model.ReaderFontFamilyOption
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.ui.navigation.PrimaryTab
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b1009aLibraryTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private lateinit var prefs: PreferencesRepository
    private lateinit var catalogRepo: LibraryCatalogRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db)
        prefs = PreferencesRepository(context)
        catalogRepo = LibraryCatalogRepository(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun catalogRepository_loadsAllThirtyBooks_evictsLruBeyondTwo_andRejectsUnsafeIds() = runTest {
        val catalog = catalogRepo.getCatalog()
        assertThat(catalog).hasSize(30)
        assertThat(catalog.map { it.id }.toSet()).hasSize(30)
        assertThat(catalog.all { it.title.isNotBlank() && it.author.isNotBlank() }).isTrue()

        // Path traversal / invalid IDs must fail safely
        assertThat(catalogRepo.getBook("../catalog")).isNull()
        assertThat(catalogRepo.getBook("atomic_habits/../../etc")).isNull()
        assertThat(catalogRepo.getBook("nonexistent_book")).isNull()

        // Valid load & bounded LRU cache (max 2)
        val b1 = catalogRepo.getBook("atomic_habits")
        val b2 = catalogRepo.getBook("deep_work")
        val b3 = catalogRepo.getBook("meditations")
        assertThat(b1).isNotNull()
        assertThat(b2).isNotNull()
        assertThat(b3).isNotNull()
        assertThat(b1!!.sections.size).isAtLeast(15)
        assertThat(b1.sections.count { it.sectionType == `in`.evorez.executing.domain.model.BookSectionType.BOOK_SUMMARY }).isAtLeast(5)
        assertThat(b1.sevenDayPlan).hasSize(7)
        assertThat(b1.applyActions).isNotEmpty()
        assertThat(catalogRepo.cachedBookCount()).isAtMost(2)

        catalogRepo.clearBookCache()
        assertThat(catalogRepo.cachedBookCount()).isEqualTo(0)
    }

    @Test
    fun catalogRepository_filterAndSort_supportsSearchCategoryFavouritesCompleted() = runTest {
        val catalog = catalogRepo.getCatalog()
        val states = mapOf(
            "atomic_habits" to BookReadingStateEntity(
                bookId = "atomic_habits",
                isFavourite = true,
                isCompleted = true,
                lastOpenedAtMillis = 3000L,
                progressPercent = 1.0f
            ),
            "deep_work" to BookReadingStateEntity(
                bookId = "deep_work",
                isFavourite = false,
                isCompleted = false,
                lastOpenedAtMillis = 5000L,
                progressPercent = 0.45f
            )
        )

        val favOnly = LibraryCatalogRepository.filterAndSort(
            catalog = catalog,
            statesByBookId = states,
            query = "",
            category = null,
            sortOrder = LibrarySortOrder.RECENTLY_OPENED,
            favouritesOnly = true
        )
        assertThat(favOnly.map { it.id }).containsExactly("atomic_habits")

        val completedOnly = LibraryCatalogRepository.filterAndSort(
            catalog = catalog,
            statesByBookId = states,
            query = "",
            category = null,
            sortOrder = LibrarySortOrder.RECENTLY_OPENED,
            completedOnly = true
        )
        assertThat(completedOnly.map { it.id }).containsExactly("atomic_habits")

        val focusSearch = LibraryCatalogRepository.filterAndSort(
            catalog = catalog,
            statesByBookId = states,
            query = "Newport",
            category = BookCategory.PRODUCTIVITY_AND_FOCUS,
            sortOrder = LibrarySortOrder.TITLE_ASC
        )
        assertThat(focusSearch.map { it.id }).containsExactly("deep_work")

        val byProgress = LibraryCatalogRepository.filterAndSort(
            catalog = catalog,
            statesByBookId = states,
            query = "",
            category = null,
            sortOrder = LibrarySortOrder.PROGRESS_DESC
        )
        assertThat(byProgress.take(2).map { it.id }).containsExactly("atomic_habits", "deep_work").inOrder()
    }

    @Test
    fun rightsRegistryAndCapabilityPolicy_coverAllTenBooks_withZeroDarkPatterns() = runTest {
        val catalog = catalogRepo.getCatalog()
        catalog.forEach { item ->
            val record = LibraryRightsRegistry.RECORDS[item.id]
            assertThat(record).isNotNull()
            assertThat(record!!.bookId).isEqualTo(item.id)
            assertThat(record.rightsReviewStatus).isEqualTo(item.rightsStatus)
            assertThat(record.editionOrTranslationNote).isNotEmpty()
        }
        LibraryCapabilityKey.entries.forEach { cap ->
            assertThat(
                LibraryCapabilityPolicy.isCapabilityAllowed(
                    capability = cap,
                    entitlementState = EntitlementState(enforceThemeLocks = true)
                )
            ).isTrue()
        }
    }

    @Test
    fun paginationEngine_producesWordSafePages_stableAnchors_andValidatesHighlights() = runTest {
        val book = catalogRepo.getBook("atomic_habits")!!
        val compactSpec = PaginationSpec(
            viewportWidthPx = 960f,
            viewportHeightPx = 1560f,
            density = 3f,
            fontSizeSp = 21f,
            lineSpacingMultiplier = 1.65f,
            paragraphSpacingDp = 16f,
            horizontalMarginDp = 24f,
            fontFamily = ReaderFontFamilyOption.SERIF
        )
        val roomySpec = compactSpec.copy(
            viewportWidthPx = 1230f,
            viewportHeightPx = 2280f,
            fontSizeSp = 16f
        )

        val compactPages = BookPaginationEngine.paginate(book, ReadingDepth.STANDARD, compactSpec)
        val roomyPages = BookPaginationEngine.paginate(book, ReadingDepth.STANDARD, roomySpec)
        assertThat(compactPages.size).isGreaterThan(roomyPages.size)
        assertThat(compactPages.first().pageIndex).isEqualTo(0)

        // Verify anchor survival across font/viewport resize
        val midPage = compactPages[compactPages.size / 2]
        val anchor = BookPaginationEngine.anchorForPage(midPage)
        assertThat(anchor.sectionId).isNotEmpty()
        val resolvedIdx = BookPaginationEngine.resolvePageIndexForAnchor(roomyPages, anchor)
        assertThat(resolvedIdx).isIn(0 until roomyPages.size)

        // Verify highlight validation against section text
        val targetSec = book.sections.first { it.paragraphs.isNotEmpty() }
        val para = targetSec.paragraphs.first()
        val sampleEnd = minOf(18, para.length)
        val validHighlight = BookHighlightEntity(
            bookId = book.id,
            contentVersion = book.contentVersion,
            sectionId = targetSec.id,
            paragraphIndex = 0,
            startOffset = 0,
            endOffset = sampleEnd,
            selectedText = para.substring(0, sampleEnd)
        )
        assertThat(BookPaginationEngine.resolveHighlightValid(validHighlight, book)).isTrue()

        val mismatchTextHighlight = validHighlight.copy(selectedText = "completely altered snippet")
        assertThat(BookPaginationEngine.resolveHighlightValid(mismatchTextHighlight, book)).isFalse()

        // Contrast ratio math
        val bwRatio = BookPaginationEngine.calculateContrastRatio(0xFF000000L, 0xFFFFFFFFL)
        assertThat(bwRatio).isWithin(0.1f).of(21.0f)
    }

    @Test
    fun activeReadingTrackerAndStatsEngine_enforceForegroundUnlockedNonIdleRules() {
        val tracker = ActiveReadingSessionTracker(bookId = "meditations", idleTimeoutMs = 90_000L)
        val t = 1_000_000L
        tracker.onInteraction(t)

        // Backgrounded -> blocked
        tracker.updateEnvironment(resumed = false, appLocked = false, screenInteractive = true, nowMillis = t)
        assertThat(tracker.tickOneSecond(t + 1_000L)).isFalse()

        // App locked -> blocked
        tracker.updateEnvironment(resumed = true, appLocked = true, screenInteractive = true, nowMillis = t + 2_000L)
        assertThat(tracker.tickOneSecond(t + 3_000L)).isFalse()

        // Screen off -> blocked
        tracker.updateEnvironment(resumed = true, appLocked = false, screenInteractive = false, nowMillis = t + 4_000L)
        assertThat(tracker.tickOneSecond(t + 5_000L)).isFalse()

        // Eligible -> ticks cleanly
        tracker.updateEnvironment(resumed = true, appLocked = false, screenInteractive = true, nowMillis = t + 6_000L)
        tracker.onInteraction(t + 6_000L)
        repeat(65) { step ->
            assertThat(tracker.tickOneSecond(t + 7_000L + step * 1_000L)).isTrue()
        }

        // Idle timeout exceeded -> stops ticking
        assertThat(tracker.tickOneSecond(t + 200_000L)).isFalse()

        val flushed = tracker.flushPendingSession(t + 200_000L)
        assertThat(flushed).isNotNull()
        assertThat(flushed!!.second).isEqualTo(65L)
        assertThat(tracker.flushPendingSession(t + 201_000L)).isNull()

        val today = LocalDate.of(2026, 12, 11)
        val summary = LibraryStatsEngine.summarize(
            states = listOf(
                BookReadingStateEntity(bookId = "meditations", isCompleted = true, lastOpenedAtMillis = 100L),
                BookReadingStateEntity(bookId = "atomic_habits", isCompleted = false, progressPercent = 0.3f, lastOpenedAtMillis = 200L)
            ),
            sessions = listOf(
                BookReadingSessionEntity(bookId = "meditations", dateIso = today.toString(), durationSeconds = 300L, startedAtMillis = 1L, endedAtMillis = 300_001L),
                BookReadingSessionEntity(bookId = "atomic_habits", dateIso = "2026-12-10", durationSeconds = 600L, startedAtMillis = 1L, endedAtMillis = 600_001L)
            ),
            highlights = listOf(
                BookHighlightEntity(bookId = "meditations", sectionId = "s01", selectedText = "Focus on control.", note = "Morning rule")
            ),
            appliedActions = listOf(
                BookAppliedActionEntity(bookId = "meditations", sectionId = "s12", lessonKey = "med_1", actionType = "HABIT", titleSnapshot = "Evening reflection")
            ),
            dailyGoalMinutes = 10,
            today = today
        )
        assertThat(summary.booksStarted).isEqualTo(2)
        assertThat(summary.booksCompleted).isEqualTo(1)
        assertThat(summary.todayReadingMinutes).isEqualTo(5)
        assertThat(summary.totalReadingMinutes).isEqualTo(15)
        assertThat(summary.activeReadingDays).isEqualTo(2)
        assertThat(summary.savedHighlightsCount).isEqualTo(1)
        assertThat(summary.personalNotesCount).isEqualTo(1)
        assertThat(summary.lessonsAppliedCount).isEqualTo(1)
        assertThat(summary.dailyGoalProgressFraction).isWithin(0.01f).of(0.5f)
    }

    @Test
    fun knowledgeCardGenerator_rendersValidPngsAcrossAllFormats_andGuardsPersonalReflections() {
        val guarded = KnowledgeCardData(
            kind = KnowledgeCardKind.PERSONAL_REFLECTION,
            bookTitle = "Atomic Habits",
            bookAuthor = "James Clear",
            categoryLabel = "Habits",
            primaryText = "Every action you take is a vote for the type of person you wish to become.",
            personalReflectionText = "PRIVATE JOURNAL NOTE SHOULD STAY HIDDEN",
            includePersonalReflection = false,
            progressPercent = 85
        )
        assertThat(guarded.resolvedBodyText()).doesNotContain("PRIVATE JOURNAL NOTE")

        FlexCardFormat.entries.forEach { format ->
            val file = File(context.cacheDir, "test_card_${format.name.lowercase()}.png")
            if (file.exists()) file.delete()
            FileOutputStream(file).use { out ->
                KnowledgeCardGenerator.writePngToOutputStream(guarded, format, out)
            }
            assertThat(file.exists()).isTrue()
            val bytes = file.readBytes()
            assertThat(bytes.size).isGreaterThan(1_000)
            // PNG magic header 89 50 4E 47
            assertThat(bytes[0]).isEqualTo(0x89.toByte())
            assertThat(bytes[1]).isEqualTo(0x50.toByte())
            assertThat(bytes[2]).isEqualTo(0x4E.toByte())
            assertThat(bytes[3]).isEqualTo(0x47.toByte())
            file.delete()
        }
    }

    @Test
    fun roomMigration7To8_preservesAllV7RowsAndCreatesFiveLibraryTables() = runTest {
        val dbFile = File(context.cacheDir, "room_val_7_8_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val v7Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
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
                    }

                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v7Helper.writableDatabase.use { v7Db ->
            v7Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 99L)
                put("name", "Read 15 Min")
                put("description", "")
                put("category", "Growth")
                put("iconKey", "book")
                put("colorKey", "ACCENT")
                put("type", "BOOLEAN")
                put("targetValue", 1.0)
                put("unit", "")
                put("scheduleType", "DAILY")
                put("scheduleDaysMask", 127)
                put("restDaysMask", 0)
                put("frequencyTarget", 1)
                put("intervalDays", 1)
                put("customDatesCsv", "")
                put("startDateIso", "2026-12-01")
                put("durationMinutes", 15)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 1)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
                put("emoji", "📖")
            })
        }
        v7Helper.close()

        val roomV8 = Room.databaseBuilder(context, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            assertThat(roomV8.habitDao().getAllHabits().map { it.name }).containsExactly("Read 15 Min")
            roomV8.libraryDao().upsertReadingState(BookReadingStateEntity(bookId = "atomic_habits", isFavourite = true, progressPercent = 0.5f))
            assertThat(roomV8.libraryDao().getReadingState("atomic_habits")?.isFavourite).isTrue()

            // Unique (bookId, lessonKey) ignores duplicate insert cleanly
            val firstId = roomV8.libraryDao().insertAppliedActionIgnore(
                BookAppliedActionEntity(bookId = "atomic_habits", sectionId = "s12", lessonKey = "key_1", actionType = "HABIT", titleSnapshot = "Two-Minute Start")
            )
            val dupId = roomV8.libraryDao().insertAppliedActionIgnore(
                BookAppliedActionEntity(bookId = "atomic_habits", sectionId = "s12", lessonKey = "key_1", actionType = "HABIT", titleSnapshot = "Duplicate")
            )
            assertThat(firstId).isGreaterThan(0L)
            assertThat(dupId).isEqualTo(-1L)
        } finally {
            roomV8.close()
            dbFile.delete()
        }
    }

    @Test
    fun backupRoundtrip_preservesLibraryDataAndReaderPreferences_andHandlesLegacyBackups() = runTest {
        repo.toggleBookFavourite("deep_work")
        repo.saveBookAnchor("deep_work", "s04", 2, 10, 42f, 2, ReadingDepth.DEEPER.name)
        repo.saveBookHighlight(
            BookHighlightEntity(
                bookId = "deep_work",
                sectionId = "s04",
                paragraphIndex = 0,
                startOffset = 0,
                endOffset = 12,
                selectedText = "Clarity of thought",
                note = "Protect morning blocks",
                colorKey = "BLUE"
            )
        )
        repo.saveBookBookmark(
            BookBookmarkEntity(
                bookId = "deep_work",
                sectionId = "s04",
                paragraphIndex = 1,
                title = "Focus Ritual",
                previewSnippet = "Define shutdown cue."
            )
        )
        repo.recordReadingSession("deep_work", "2026-12-11", 420L, 1000L, 421_000L)
        repo.recordAppliedLesson(
            BookAppliedActionEntity(
                bookId = "deep_work",
                sectionId = "s12",
                lessonKey = "dw_block",
                actionType = "FOCUS",
                titleSnapshot = "Deep Work Block"
            )
        )
        prefs.update {
            it.withReaderPreferences(
                ReaderPreferencesState(
                    themeId = ReaderThemeId.OBSIDIAN,
                    fontFamily = ReaderFontFamilyOption.MONO,
                    fontSizeSp = 20f,
                    brightnessOverride = 0.85f,
                    dailyGoalMinutes = 25
                )
            )
        }

        val json = BackupManager.createBackupJson(db, prefs)
        val validation = BackupManager.validateAndPreview(json)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)
        val valid = validation as BackupValidationResult.Valid
        val preview = valid.preview
        assertThat(preview.bookReadingStateCount).isEqualTo(1)
        assertThat(preview.bookHighlightCount).isEqualTo(1)
        assertThat(preview.bookBookmarkCount).isEqualTo(1)
        assertThat(valid.envelope.data.bookReadingSessions).hasSize(1)
        assertThat(valid.envelope.data.bookAppliedActions).hasSize(1)

        // Wipe and restore into clean database + preferences
        val restoredDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoreRes = BackupManager.restoreFromJson(json, restoredDb, prefs)
            assertThat(restoreRes.isSuccess).isTrue()
            assertThat(restoredDb.libraryDao().getReadingState("deep_work")?.isFavourite).isTrue()
            assertThat(restoredDb.libraryDao().getAllHighlights().single().note).isEqualTo("Protect morning blocks")
            assertThat(restoredDb.libraryDao().getAllBookmarks().single().title).isEqualTo("Focus Ritual")
            assertThat(restoredDb.libraryDao().getAllReadingSessions().single().durationSeconds).isEqualTo(420L)
            assertThat(restoredDb.libraryDao().getAllAppliedActions().single().lessonKey).isEqualTo("dw_block")

            // Device-bound brightnessOverride must reset safely to -1f on restore while preserving theme & goal
            val restoredPrefs = prefs.getSnapshot().toReaderPreferencesState()
            assertThat(restoredPrefs.themeId).isEqualTo(ReaderThemeId.OBSIDIAN)
            assertThat(restoredPrefs.fontFamily).isEqualTo(ReaderFontFamilyOption.MONO)
            assertThat(restoredPrefs.brightnessOverride).isEqualTo(-1f)
            assertThat(restoredPrefs.dailyGoalMinutes).isEqualTo(25)
        } finally {
            restoredDb.close()
        }

        // Backward compatibility: pre-Library v2 backup body defaults cleanly to empty lists
        val legacyV2Envelope = BackupEnvelope(checksumSha256 = "legacy-test-sha", data = BackupDataBody())
        assertThat(legacyV2Envelope.data.bookReadingStates).isEmpty()
        assertThat(legacyV2Envelope.data.bookHighlights).isEmpty()
    }

    @Test
    fun guidedProgramEngine_buildsSevenDayBookChallengeWithoutCatalogDuplication() = runTest {
        val book = catalogRepo.getBook("meditations")!!
        val def = GuidedProgramEngine.toGuidedProgramDefinition(book)
        assertThat(def.id).isEqualTo("book_challenge_meditations")
        assertThat(GuidedProgramEngine.isBookChallengeProgramId(def.id)).isTrue()
        assertThat(def.defaultDurationDays).isEqualTo(7)
        assertThat(def.stages.single().dailyPrompts).hasSize(7)
    }

    @Test
    fun navigationManifestAndSixEditions_preserveInvariantsAndWireLibraryEntry() {
        assertThat(PrimaryTab.entries).hasSize(3)
        val root = resolveRepoRoot()

        val manifest = File(root, "app/src/main/AndroidManifest.xml").readText()
        assertThat(manifest).contains("android.permission.INTERNET")
        assertThat(manifest).doesNotContain("com.google.android.gms.permission.AD_ID")
        assertThat(manifest).doesNotContain("android.permission.WRITE_SETTINGS")

        listOf(
            "app/src/main/java/in/evorez/executing/ui/screens/settings/SettingsScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/home/HomeScreen.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/aura/AuraVisuals.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/lumina/LuminaScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/mochi/MochiScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/neon/NeonScreens.kt",
            "app/src/main/java/in/evorez/executing/ui/screens/vertex/VertexScreens.kt"
        ).forEach { rel ->
            val src = File(root, rel).readText()
            assertThat(src).contains("EXECUTING Library")
            assertThat(src).contains("openLibrary")
        }
    }

    private fun resolveRepoRoot(): File {
        var cur = File(System.getProperty("user.dir") ?: ".")
        repeat(5) {
            if (File(cur, "app/src/main/AndroidManifest.xml").exists()) return cur
            cur = cur.parentFile ?: return cur
        }
        return File(".")
    }
}

package `in`.evorez.executing

import `in`.evorez.executing.ui.saveBookBookmark
import `in`.evorez.executing.ui.saveBookHighlight
import `in`.evorez.executing.ui.*
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper
import `in`.evorez.executing.data.templates.BuiltInTemplates
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.LibraryRightsRegistry
import `in`.evorez.executing.domain.engine.MeasuredTextLayout
import `in`.evorez.executing.domain.engine.OnboardingEngine
import `in`.evorez.executing.domain.engine.PaginationSpec
import `in`.evorez.executing.domain.engine.ProgramCompletionBadges
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.BookCategory
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.BookCoverSpec
import `in`.evorez.executing.domain.model.BookSection
import `in`.evorez.executing.domain.model.BookSectionType
import `in`.evorez.executing.domain.model.CustomReaderTheme
import `in`.evorez.executing.domain.model.ReaderFontFamilyOption
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ReaderThemeId
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.domain.model.RightsReviewStatus
import `in`.evorez.executing.ui.screens.library.BookReaderThemeResolver
import `in`.evorez.executing.ui.screens.library.BookTextSelectionUtils
import `in`.evorez.executing.ui.screens.onboarding.OnboardingV2Catalog
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b1009bLibraryAndProgramsTest {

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
    fun allThirtyBooks_meetEditorialWordCounts_uniqueMotifs_andPaginationMinimums() = runTest {
        val catalog = catalogRepo.getCatalog()
        assertThat(catalog).hasSize(30)
        assertThat(catalog.map { it.coverSpec.motifKey }.toSet()).hasSize(30)

        // Balanced 6 books across every single category
        BookCategory.entries.forEach { cat ->
            assertThat(catalog.count { it.category == cat }).isEqualTo(6)
        }

        val standardPhoneSpec = PaginationSpec(
            viewportWidthPx = 1080f,
            viewportHeightPx = 1860f,
            density = 3f,
            fontSizeSp = 18f,
            lineSpacingMultiplier = 1.55f,
            paragraphSpacingDp = 14f,
            horizontalMarginDp = 22f,
            fontFamily = ReaderFontFamilyOption.SERIF
        )

        val forbiddenPlaceholders = listOf("lorem ipsum", "todo:", "placeholder text", "[insert")

        catalog.forEach { item ->
            val book = catalogRepo.getBook(item.id)
            assertThat(book).isNotNull()
            val content = book!!
            assertThat(content.contentVersion).isAtLeast(2)
            assertThat(LibraryRightsRegistry.RECORDS).containsKey(content.id)

            // Summary-only word count >= 1,250w across BOOK_SUMMARY sections
            val summaryParagraphs = content.sections
                .filter { it.sectionType == BookSectionType.BOOK_SUMMARY }
                .flatMap { it.paragraphs }
            val summaryWords = summaryParagraphs.sumOf { p ->
                p.trim().split(Regex("\\s+")).count { it.isNotBlank() }
            }
            assertThat(summaryWords).isAtLeast(1250)

            // Zero duplicate paragraphs inside a book
            val normalizedParagraphs = content.sections.flatMap { it.paragraphs }.map { it.trim().lowercase() }
            assertThat(normalizedParagraphs.toSet().size).isEqualTo(normalizedParagraphs.size)

            // Zero placeholders
            val joinedLower = normalizedParagraphs.joinToString("\n")
            forbiddenPlaceholders.forEach { marker ->
                assertThat(joinedLower).doesNotContain(marker)
            }

            // Required structural sections
            assertThat(content.sections.count { it.sectionType == BookSectionType.BOOK_SUMMARY }).isAtLeast(5)
            assertThat(content.learningOutcomes.size).isAtLeast(5)
            assertThat(content.sevenDayPlan).hasSize(7)
            assertThat(content.applyActions).isNotEmpty()
            assertThat(content.furtherReading).isNotEmpty()

            // Verify paginated summary produces >= 5 pages at standard viewport
            val pages = BookPaginationEngine.paginate(content, ReadingDepth.STANDARD, standardPhoneSpec)
            assertThat(pages.size).isAtLeast(5)

            // Bounded 2-book LRU cache invariant holds across full 30-book scan
            assertThat(catalogRepo.cachedBookCount()).isAtMost(LibraryCatalogRepository.MAX_CACHED_BOOKS)
        }
    }

    @Test
    fun readerThemeResolver_fixesGlowAndLightForestPaperAndDarkPineContrast_andCustomThemeFields() {
        val glow = BookReaderThemeResolver.resolve(ReaderPreferencesState(themeId = ReaderThemeId.GLOW))
        assertThat(glow.isDark).isTrue()
        assertThat(glow.pageBackground.value).isEqualTo(androidx.compose.ui.graphics.Color(0xFF000000L).value)
        assertThat(glow.glowIntensity).isGreaterThan(0.5f)
        assertThat(glow.contrastRatio).isAtLeast(15f)

        val forest = BookReaderThemeResolver.resolve(ReaderPreferencesState(themeId = ReaderThemeId.FOREST))
        assertThat(forest.isDark).isFalse()
        assertThat(forest.contrastRatio).isAtLeast(7f)

        val pine = BookReaderThemeResolver.resolve(ReaderPreferencesState(themeId = ReaderThemeId.PINE))
        assertThat(pine.isDark).isTrue()
        assertThat(pine.contrastRatio).isAtLeast(10f)

        val custom = BookReaderThemeResolver.resolve(
            ReaderPreferencesState(
                themeId = ReaderThemeId.CUSTOM,
                customTheme = CustomReaderTheme(
                    paperBgHex = 0xFF10131AL,
                    textHex = 0xFFF1F5F9L,
                    headingHex = 0xFF38BDF8L,
                    accentHex = 0xFF38BDF8L,
                    highlightHex = 0xFF0EA5E9L,
                    glowHex = 0xFF7DD3FCL,
                    glowIntensity = 0.65f,
                    paperTextureIntensity = 0.25f
                )
            )
        )
        assertThat(custom.headingColor.value).isEqualTo(androidx.compose.ui.graphics.Color(0xFF38BDF8L).value)
        assertThat(custom.glowIntensity).isWithin(0.01f).of(0.65f)
        assertThat(custom.customHighlightColor?.value).isEqualTo(androidx.compose.ui.graphics.Color(0xFF0EA5E9L).value)
    }

    @Test
    fun bookTextSelectionUtils_supportsSingleWordAndMultiWordSnapWithoutCrossOver() {
        val paragraph = "Systems compound quietly when small choices repeat daily."

        // Single-word selection inside "compound"
        val compoundIndex = paragraph.indexOf("compound") + 3
        val (wStart, wEnd) = BookTextSelectionUtils.wordBoundsAtOffset(paragraph, compoundIndex)
        assertThat(BookTextSelectionUtils.extractExcerpt(paragraph, wStart, wEnd)).isEqualTo("compound")

        // Drag end handle forward to "when" -> partial sentence "compound quietly when"
        val whenIndex = paragraph.indexOf("when") + 2
        val snappedEnd = BookTextSelectionUtils.snapEndOffsetToWord(paragraph, whenIndex, wStart)
        val multiExcerpt = BookTextSelectionUtils.extractExcerpt(paragraph, wStart, snappedEnd)
        assertThat(multiExcerpt).isEqualTo("compound quietly when")
        assertThat(BookTextSelectionUtils.countSelectedWords(multiExcerpt)).isEqualTo(3)

        // Dragging start handle past end must clamp cleanly and never invert
        val clampedStart = BookTextSelectionUtils.snapStartOffsetToWord(paragraph, paragraph.lastIndex, snappedEnd)
        assertThat(clampedStart).isLessThan(snappedEnd)
    }

    @Test
    fun fourNewPersonaPacks_integrateIntoTemplatesOnboardingAndRepositoryWithColorAndHabitLinking() = runTest {
        val newPackIds = listOf("entrepreneur", "professional", "mindfulness", "self_improvement")
        assertThat(BuiltInTemplates.PERSONA_PACKS.map { it.id }).containsAtLeastElementsIn(newPackIds)

        // Onboarding Step 3 keeps 6 primary cards & exposes 4 extended persona packs
        assertThat(OnboardingV2Catalog.personaGoals).hasSize(6)
        assertThat(OnboardingV2Catalog.extendedPersonaGoals.map { it.id }).containsExactlyElementsIn(newPackIds)

        newPackIds.forEach { packId ->
            assertThat(OnboardingEngine.starterDraftsForPersonaPack(packId)).isNotEmpty()
            assertThat(OnboardingV2Catalog.starterDraftsForSelectedPersonas(setOf(packId))).isNotEmpty()
        }

        // Insert existing habit, then import Entrepreneur linking one item explicitly & creating another with custom color
        val existingHabitId = repo.saveHabit(
            `in`.evorez.executing.data.db.HabitEntity(
                name = "Morning Strategic Reading",
                category = "Learning",
                startDateIso = "2026-12-11"
            )
        )
        val pack = BuiltInTemplates.ENTREPRENEUR_PACK
        val customized = pack.copy(
            habits = pack.habits.mapIndexed { idx, item ->
                if (idx == 0) item.copy(colorKey = "VIOLET") else item
            }
        )
        val linkTargetName = customized.habits[3].name
        val chosenNames = setOf(customized.habits[0].name, linkTargetName)

        val importedCount = repo.importTemplateSelection(
            template = customized,
            selectedHabitNames = chosenNames,
            selectedBlockTitles = emptySet(),
            importRoutine = true,
            targetDateIso = "2026-12-11",
            linkedHabitIdsByItemName = mapOf(linkTargetName to existingHabitId)
        )
        // 1 newly created habit + 1 routine (linked habit reused without duplicate!)
        assertThat(importedCount).isEqualTo(2)
        val activeHabits = db.habitDao().getActiveHabits()
        assertThat(activeHabits).hasSize(2)
        assertThat(activeHabits.first { it.name == customized.habits[0].name }.colorKey).isEqualTo("VIOLET")
    }

    @Test
    fun digitalDetoxAndExecutor90_deliverDistinctMissionsAndRecoveryCheckpoints() {
        val detox = GuidedProgramCatalog.byId("digital_detox")!!
        assertThat(detox.defaultDurationDays).isEqualTo(21)
        assertThat(detox.stages).hasSize(3)
        assertThat(detox.isRecoveryDay(7)).isTrue()
        assertThat(detox.isRecoveryDay(14)).isTrue()
        assertThat(detox.isRecoveryDay(21)).isTrue()
        val detoxOutputs = (1..21).map { detox.activityForDay(it, 100) }
        assertThat(detoxOutputs.toSet().size).isEqualTo(21)

        val exec90 = GuidedProgramCatalog.byId("executor_90")!!
        assertThat(exec90.defaultDurationDays).isEqualTo(90)
        assertThat(exec90.stageLabelPrefix).isEqualTo("Phase")
        assertThat(exec90.stages).hasSize(6)
        assertThat(exec90.stages.all { it.stageDays == 15 }).isTrue()
        listOf(15, 30, 45, 60, 75, 90).forEach { recoveryDay ->
            assertThat(exec90.isRecoveryDay(recoveryDay)).isTrue()
        }
        val execOutputs = (1..90).map { exec90.activityForDay(it, 100) }
        assertThat(execOutputs.toSet().size).isEqualTo(90)

        var enrollment = GuidedProgramEngine.startEnrollment(exec90, durationDays = 90, startDateIso = "2026-09-01")
        val today = LocalDate.of(2026, 12, 11)
        for (d in 1..90) {
            enrollment = GuidedProgramEngine.markDayCompleted(enrollment, dayIndex = d, today = today)
        }
        val summary = GuidedProgramEngine.summarize(enrollment, today)
        assertThat(summary.isCompleted).isTrue()
        assertThat(enrollment.status).isEqualTo(GuidedProgramEngine.STATUS_COMPLETED)
        assertThat(summary.recoveryDaysCount).isEqualTo(6)
        assertThat(summary.completedDaysCount).isEqualTo(84)
    }

    @Test
    fun programCompletionBadges_areXpNeutralIdempotentAndSurviveBackupRoundTrip() = runTest {
        val detox = GuidedProgramCatalog.byId("digital_detox")!!
        val enrolled = GuidedProgramEngine.startEnrollment(detox, durationDays = 21, startDateIso = "2026-11-20")
        val enrolledId = repo.upsertProgramEnrollment(enrolled)

        // Idempotent reward_ledger write with xpDelta == 0
        PersonalGrowthSyncHelper.recordProgramCompletionReward(repo, "digital_detox", enrolledId, "2026-12-11", 1000L)
        PersonalGrowthSyncHelper.recordProgramCompletionReward(repo, "digital_detox", enrolledId, "2026-12-11", 2000L)
        PersonalGrowthSyncHelper.recordProgramCompletionReward(repo, "book_challenge_atomic_habits", 77L, "2026-12-11", 3000L)

        val entries = repo.getAllRewardLedgerEntries()
        assertThat(entries).hasSize(2)
        assertThat(entries.all { it.xpDelta == 0 }).isTrue()
        assertThat(entries.all { it.sourceType == VariableRewardEngine.SOURCE_PROGRAM_COMPLETION }).isTrue()

        val resolvedBadges = ProgramCompletionBadges.resolveAllBadges(entries)
        assertThat(resolvedBadges.first { it.spec.programId == "digital_detox" }.isUnlocked).isTrue()
        assertThat(resolvedBadges.first { it.spec.programId == "executor_90" }.isUnlocked).isFalse()
        assertThat(resolvedBadges.any { it.spec.programId == "book_challenge_atomic_habits" && it.isUnlocked }).isTrue()

        // Backup round-trip preserves program enrollment, badges, highlights & preferences without duplicating bundled books
        repo.saveBookHighlight(
            BookHighlightEntity(
                bookId = "ikigai",
                sectionId = "s01",
                paragraphIndex = 0,
                startOffset = 0,
                endOffset = 10,
                selectedText = "Purposeful",
                note = "Badge roundtrip",
                colorKey = "GOLD"
            )
        )
        repo.saveBookBookmark(
            BookBookmarkEntity(
                bookId = "ikigai",
                sectionId = "s01",
                paragraphIndex = 0,
                title = "Opening",
                previewSnippet = "Purposeful mornings"
            )
        )
        prefs.update { it.withReaderPreferences(ReaderPreferencesState(themeId = ReaderThemeId.GLOW)) }

        val backupJson = BackupManager.createBackupJson(db, prefs)
        assertThat(backupJson).doesNotContain("sevenDayPlan") // Bundled book JSONs must NEVER be duplicated in backups
        val validation = BackupManager.validateAndPreview(backupJson)
        assertThat(validation).isInstanceOf(BackupValidationResult.Valid::class.java)

        val restoredDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val res = BackupManager.restoreFromJson(backupJson, restoredDb, prefs)
            assertThat(res.isSuccess).isTrue()
            assertThat(restoredDb.rewardLedgerDao().getAllEntries()).hasSize(2)
            assertThat(restoredDb.libraryDao().getAllHighlights().single().bookId).isEqualTo("ikigai")
            assertThat(prefs.getSnapshot().toReaderPreferencesState().themeId).isEqualTo(ReaderThemeId.GLOW)
        } finally {
            restoredDb.close()
        }
    }

    @Test
    fun paginationEngine_handlesTinyViewportHugeFontLongWordAndMeasureLayoutWithoutLoop() {
        val longToken = "supercalifragilisticexpialidocious".repeat(3)
        val content = BookContent(
            id = "edge_book",
            contentVersion = 2,
            title = "Edge Pagination Book Title That Wraps",
            author = "Tester",
            category = BookCategory.DISCIPLINE_AND_HABITS,
            publicationYear = "2026",
            overview = "Edge test",
            learningOutcomes = listOf("Edge wrap verification"),
            coverSpec = BookCoverSpec("M", 0xFF111111L, 0xFF222222L, 0xFF333333L, 0xFFFFFFFFL),
            rightsStatus = RightsReviewStatus.PUBLIC_DOMAIN_VERIFIED,
            sections = listOf(
                BookSection(
                    id = "s01",
                    sectionType = BookSectionType.BOOK_SUMMARY,
                    title = "01. Extremely Long Section Heading That Wraps Cleanly",
                    minDepth = ReadingDepth.QUICK,
                    paragraphs = listOf(
                        "Prefix $longToken suffix words continue cleanly here.",
                        "Second paragraph with emoji \uD83D\uDE80 and accents café résumé naïve."
                    )
                )
            )
        )
        val tinyHugeSpec = PaginationSpec(
            viewportWidthPx = 180f,
            viewportHeightPx = 220f,
            density = 1.5f,
            fontSizeSp = 30f,
            lineSpacingMultiplier = 2.0f,
            paragraphSpacingDp = 16f,
            horizontalMarginDp = 16f,
            fontFamily = ReaderFontFamilyOption.SERIF
        )

        val fallbackPages = BookPaginationEngine.paginate(content, ReadingDepth.QUICK, tinyHugeSpec)
        assertThat(fallbackPages).isNotEmpty()
        val reconstructedFallback = fallbackPages.flatMap { it.slices }.filter { !it.isSectionHeading }
            .joinToString(" ") { it.text }
        assertThat(reconstructedFallback.replace(" ", "")).contains(longToken)
        assertThat(reconstructedFallback).contains("naïve")

        val layoutPages = BookPaginationEngine.paginate(
            content = content,
            depth = ReadingDepth.QUICK,
            spec = tinyHugeSpec,
            measureLayout = { text, isHeading, _, maxHeightPx ->
                val linePx = if (isHeading) 48f else 42f
                val lines = ((text.length / 8) + 1).coerceAtLeast(1)
                val fitLines = (maxHeightPx / linePx).toInt().coerceAtLeast(0)
                val fitChars = (fitLines * 8).coerceIn(0, text.length)
                MeasuredTextLayout(
                    totalHeightPx = lines * linePx,
                    lineCount = lines,
                    fittingCharEnd = fitChars
                )
            }
        )
        assertThat(layoutPages).isNotEmpty()
        val reconstructedLayout = layoutPages.flatMap { it.slices }.filter { !it.isSectionHeading }
            .joinToString(" ") { it.text }
        assertThat(reconstructedLayout.replace(" ", "")).contains(longToken)
    }

    @Test
    fun roomMigration5To8_preservesExistingRowsAcrossV5V6V7V8Chain() = runTest {
        val dbFile = File(context.cacheDir, "room_val_5_8_${System.currentTimeMillis()}.db")
        if (dbFile.exists()) dbFile.delete()

        val v5Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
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
                    }

                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v5Helper.writableDatabase.use { v5Db ->
            v5Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 501L)
                put("name", "Legacy v5 Habit")
                put("description", "Preserved across 5->6->7->8")
                put("category", "Focus")
                put("iconKey", "bolt")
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
                put("startDateIso", "2026-10-01")
                put("durationMinutes", 20)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 1)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
            })
        }
        v5Helper.close()

        val roomV8 = Room.databaseBuilder(context, ExecutingDatabase::class.java, dbFile.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = roomV8.habitDao().getActiveHabits()
            assertThat(habits.map { it.name }).contains("Legacy v5 Habit")
            roomV8.libraryDao().insertAppliedActionIgnore(
                BookAppliedActionEntity(
                    bookId = "atomic_habits",
                    sectionId = "s04_summary",
                    lessonKey = "two_min",
                    actionType = "HABIT",
                    targetEntityId = 501L,
                    titleSnapshot = "Legacy v5 Habit"
                )
            )
            assertThat(roomV8.libraryDao().getAllAppliedActions()).hasSize(1)
        } finally {
            roomV8.close()
            dbFile.delete()
        }
    }

    @Test
    fun encryptedPortableBackup_preservesLibraryAndProgramsRoundTrip() = runTest {
        val detox = GuidedProgramCatalog.byId("digital_detox")!!
        val enrolled = GuidedProgramEngine.startEnrollment(detox, durationDays = 21, startDateIso = "2026-12-01")
        val enrolledId = repo.upsertProgramEnrollment(enrolled)
        PersonalGrowthSyncHelper.recordProgramCompletionReward(repo, "digital_detox", enrolledId, "2026-12-11", 5000L)
        repo.saveBookHighlight(
            BookHighlightEntity(
                bookId = "deep_work",
                sectionId = "s04_summary",
                paragraphIndex = 0,
                startOffset = 0,
                endOffset = 9,
                selectedText = "Deep work",
                note = "Encrypted note",
                colorKey = "BLUE"
            )
        )
        repo.recordAppliedLesson(
            BookAppliedActionEntity(
                bookId = "deep_work",
                sectionId = "s12_apply",
                lessonKey = "deep_block",
                actionType = "FOCUS",
                titleSnapshot = "90m Deep Block"
            )
        )
        prefs.update { it.withReaderPreferences(ReaderPreferencesState(themeId = ReaderThemeId.FOREST)) }

        val pw = "StrongAuditPass#2026".toCharArray()
        val encrypted = BackupManager.createEncryptedBackup(db, prefs, pw, iterations = 100_000)
        assertThat(encrypted).isNotEmpty()
        assertThat(encrypted).doesNotContain("Deep work")

        val previewRes = BackupManager.validateAndDecryptEncryptedBackup(encrypted, "StrongAuditPass#2026".toCharArray())
        assertThat(previewRes.isSuccess).isTrue()
        assertThat(previewRes.getOrThrow().preview.isEncryptedPortable).isTrue()

        val targetDb = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val restoreRes = BackupManager.restoreFromEncryptedBackup(
                rawEnvelopeText = encrypted,
                passwordChars = "StrongAuditPass#2026".toCharArray(),
                db = targetDb,
                prefs = prefs
            )
            assertThat(restoreRes.isSuccess).isTrue()
            assertThat(targetDb.libraryDao().getAllHighlights().single().note).isEqualTo("Encrypted note")
            assertThat(targetDb.libraryDao().getAllAppliedActions().single().lessonKey).isEqualTo("deep_block")
            assertThat(targetDb.guidedProgramDao().getAllEnrollments()).hasSize(1)
            assertThat(targetDb.rewardLedgerDao().getAllEntries()).hasSize(1)
            assertThat(prefs.getSnapshot().toReaderPreferencesState().themeId).isEqualTo(ReaderThemeId.FOREST)
        } finally {
            targetDb.close()
        }
    }
}

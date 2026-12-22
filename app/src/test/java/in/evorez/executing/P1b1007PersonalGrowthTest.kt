package `in`.evorez.executing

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
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.BossCatalog
import `in`.evorez.executing.domain.engine.BossFightEngine
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.ExecutionStatsCalculator
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.GuidedProgramCatalog
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.MarkdownExportDataset
import `in`.evorez.executing.domain.engine.MarkdownExportEngine
import `in`.evorez.executing.domain.engine.MarkdownExportOptions
import `in`.evorez.executing.domain.engine.StreakCalculator
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.CardDensity
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.display.LauncherIconManager
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.display.LauncherIconVariant
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import `in`.evorez.executing.ui.theme.ExecutingDensityTokens
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b1007PersonalGrowthTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var repo: ExecutingRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ExecutingRepository(db, clock = FixedExecutingClock(fixedDate))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomMigration6To7_preservesExistingRowsAndCreatesV7TablesAndColumns() {
        val dbFile = context.getDatabasePath("migration_6_to_7_test.db")
        if (dbFile.exists()) dbFile.delete()

        val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `habits` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `name` TEXT NOT NULL,
                                `description` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `type` TEXT NOT NULL,
                                `targetValue` REAL NOT NULL,
                                `unit` TEXT NOT NULL,
                                `scheduleType` TEXT NOT NULL,
                                `customDaysMask` INTEGER NOT NULL,
                                `timesPerWeek` INTEGER NOT NULL,
                                `startDateIso` TEXT NOT NULL,
                                `endDateIso` TEXT,
                                `reminderTimeMinutes` INTEGER,
                                `startTimeMinutes` INTEGER,
                                `durationMinutes` INTEGER NOT NULL,
                                `colorHex` TEXT NOT NULL,
                                `iconKey` TEXT NOT NULL,
                                `isTopThree` INTEGER NOT NULL,
                                `isArchived` INTEGER NOT NULL,
                                `notes` TEXT NOT NULL,
                                `goalId` INTEGER,
                                `sortOrder` INTEGER NOT NULL,
                                `createdAtMillis` INTEGER NOT NULL,
                                `reminderSoundId` TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `journal_entries` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `dateIso` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `content` TEXT NOT NULL,
                                `moodLevel` INTEGER NOT NULL,
                                `energyLevel` INTEGER NOT NULL,
                                `tagsCsv` TEXT NOT NULL,
                                `promptUsed` TEXT,
                                `isDebrief` INTEGER NOT NULL,
                                `winsText` TEXT NOT NULL,
                                `strugglesText` TEXT NOT NULL,
                                `lessonsText` TEXT NOT NULL,
                                `improvementsText` TEXT NOT NULL,
                                `updatedAtMillis` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        val habitValues = ContentValues().apply {
                            put("id", 1L)
                            put("name", "Deep Work")
                            put("description", "Morning block")
                            put("category", "Focus")
                            put("type", "BOOLEAN")
                            put("targetValue", 1.0)
                            put("unit", "")
                            put("scheduleType", "DAILY")
                            put("customDaysMask", 127)
                            put("timesPerWeek", 7)
                            put("startDateIso", "2026-12-01")
                            put("durationMinutes", 30)
                            put("colorHex", "#FFFFFF")
                            put("iconKey", "focus")
                            put("isTopThree", 0)
                            put("isArchived", 0)
                            put("notes", "")
                            put("sortOrder", 0)
                            put("createdAtMillis", 1000L)
                            put("reminderSoundId", "default")
                        }
                        db.insert("habits", SQLiteDatabase.CONFLICT_REPLACE, habitValues)

                        val journalValues = ContentValues().apply {
                            put("id", 7L)
                            put("dateIso", "2026-12-11")
                            put("title", "Evening Note")
                            put("content", "Kept steady focus.")
                            put("moodLevel", 4)
                            put("energyLevel", 4)
                            put("tagsCsv", "focus")
                            put("isDebrief", 0)
                            put("winsText", "")
                            put("strugglesText", "")
                            put("lessonsText", "")
                            put("improvementsText", "")
                            put("updatedAtMillis", 2000L)
                        }
                        db.insert("journal_entries", SQLiteDatabase.CONFLICT_REPLACE, journalValues)
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v6Helper.writableDatabase.use { sqlDb ->
            DatabaseMigrations.MIGRATION_6_7.migrate(sqlDb)

            sqlDb.query("SELECT streakProtectionEnabled, commitmentEnabled, commitmentText, commitmentDeadlineDays FROM habits WHERE id = 1").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getInt(0)).isEqualTo(1)
                assertThat(c.getInt(1)).isEqualTo(0)
                assertThat(c.getString(2)).isEqualTo("")
                assertThat(c.getInt(3)).isEqualTo(1)
            }

            sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('voice_journal_attachments','commitment_challenges','guided_program_enrollments','reward_ledger')").use { c ->
                val found = mutableSetOf<String>()
                while (c.moveToNext()) found += c.getString(0)
                assertThat(found).containsExactly(
                    "voice_journal_attachments",
                    "commitment_challenges",
                    "guided_program_enrollments",
                    "reward_ledger"
                )
            }
        }
        v6Helper.close()
        dbFile.delete()
    }

    @Test
    fun journalDaoUpsert_preservesVoiceJournalAttachmentForeignKeyChildren() = runTest {
        val entryId = db.journalDao().upsert(
            JournalEntryEntity(
                dateIso = "2026-12-11",
                title = "Initial",
                content = "First draft",
                updatedAtMillis = 1000L
            )
        )
        val attId = db.voiceJournalDao().upsert(
            VoiceJournalAttachmentEntity(
                journalEntryId = entryId,
                dateIso = "2026-12-11",
                title = "Morning thought",
                relativePath = "sample.m4a",
                durationMs = 4500L,
                sizeBytes = 12345L,
                isEncryptedFile = false,
                createdAtMillis = 1100L
            )
        )

        // Updating entry via JournalDao.upsert must NOT wipe voice attachment via CASCADE
        db.journalDao().upsert(
            JournalEntryEntity(
                id = entryId,
                dateIso = "2026-12-11",
                title = "Edited Title",
                content = "Updated draft",
                updatedAtMillis = 2000L
            )
        )

        val remaining = db.voiceJournalDao().getForEntry(entryId)
        assertThat(remaining).hasSize(1)
        assertThat(remaining.first().id).isEqualTo(attId)
        assertThat(remaining.first().title).isEqualTo("Morning thought")
    }

    @Test
    fun markdownExportEngine_generatesObsidianFrontmatterLinksAndPlaintextNoCiphertext() {
        val habits = listOf(
            HabitEntity(
                id = 1L,
                name = "Read 20 pages",
                category = "Learning",
                startDateIso = "2026-12-01"
            )
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val dataset = MarkdownExportDataset(
            habits = habits,
            logs = logs,
            tasks = emptyList(),
            focusSessions = listOf(
                FocusSessionEntity(
                    id = 1L,
                    dateIso = "2026-12-11",
                    mode = FocusModeType.POMODORO,
                    plannedSeconds = 1500,
                    elapsedSeconds = 1500,
                    startedAtMillis = 1796980000000L,
                    endedAtMillis = 1796981500000L,
                    completed = true
                )
            ),
            journalEntries = listOf(
                JournalEntryEntity(
                    id = 10L,
                    dateIso = "2026-12-11",
                    title = "Clarity: Focus & Peace",
                    content = "Finished deep reading session.",
                    tagsCsv = "focus, reading",
                    updatedAtMillis = 5000L
                )
            ),
            voiceAttachments = listOf(
                VoiceJournalAttachmentEntity(
                    id = 3L,
                    journalEntryId = 10L,
                    dateIso = "2026-12-11",
                    title = "Reflection clip",
                    relativePath = "clip.m4a",
                    durationMs = 15000L,
                    sizeBytes = 20000L,
                    isEncryptedFile = false,
                    createdAtMillis = 5100L
                )
            ),
            reviews = emptyList(),
            executionStreak = StreakCalculator.calculateExecutionStreak(
                habits = habits,
                logs = logs,
                tasks = emptyList(),
                today = fixedDate
            )
        )

        val docs = MarkdownExportEngine.generateDocuments(
            scope = MarkdownExportScope.ALL_JOURNALS,
            dataset = dataset,
            options = MarkdownExportOptions(
                includeFrontmatter = true,
                includeAudioLinks = true
            ),
            targetDate = fixedDate,
            rangeStart = fixedDate.minusDays(6),
            rangeEnd = fixedDate
        )

        assertThat(docs).isNotEmpty()
        val journalDoc = docs.firstOrNull { it.relativePath.contains("Journal/") }
        assertThat(journalDoc).isNotNull()
        assertThat(journalDoc!!.content).contains("---")
        assertThat(journalDoc.content).contains("[[Attachments/")
        assertThat(journalDoc.content).contains("#focus")
        assertThat(docs.none { it.content.contains(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1) }).isTrue()
    }

    @Test
    fun bossFightAndVariableRewards_authoritativeDamageUndoAndDailyXpCap() {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Train", startDateIso = "2026-12-01", scheduleType = ScheduleType.DAILY),
            HabitEntity(id = 2L, name = "Write", startDateIso = "2026-12-01", scheduleType = ScheduleType.DAILY)
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 2L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val res = BossFightEngine.reconcileWeek(
            habits = habits,
            logs = logs,
            existingState = null,
            existingCollection = emptyList(),
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = fixedDate
        )
        assertThat(BossCatalog.ALL_BOSSES).hasSize(12)
        assertThat(res.currentState.totalDamage).isEqualTo(BossFightEngine.DAMAGE_PER_HABIT_COMPLETION * 2)

        // Undoing a log removes its boss damage
        val afterUndo = BossFightEngine.reconcileWeek(
            habits = habits,
            logs = logs.take(1),
            existingState = res.currentState,
            existingCollection = res.collection,
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = fixedDate
        )
        assertThat(afterUndo.currentState.totalDamage).isEqualTo(BossFightEngine.DAMAGE_PER_HABIT_COMPLETION)

        // Variable rewards honor daily XP cap & deduplicate same habit/date
        val existingEntries = listOf(
            RewardLedgerEntryEntity(
                ledgerKey = "habit_99_2026-12-11",
                dateIso = "2026-12-11",
                sourceType = "VARIABLE_BONUS",
                xpDelta = 45,
                rarityTier = "RARE",
                createdAtMillis = 1000L
            )
        )
        val remainingToday = VariableRewardEngine.todayGrantedVariableXp(existingEntries, "2026-12-11")
        assertThat(remainingToday).isEqualTo(45)

        // Find a habitId that deterministically triggers a roll < 90 on 2026-12-11
        var outcomeXp = -1
        for (candidateId in 1L..50L) {
            val out = VariableRewardEngine.evaluateForHabitCompletion(
                habitId = candidateId,
                dateIso = "2026-12-11",
                existingEntries = existingEntries,
                unlockedAchievements = emptySet(),
                unlockedCosmetics = emptySet(),
                dailyXpCap = 50,
                nowMillis = 2000L
            )
            if (out != null) {
                outcomeXp = out.ledgerEntry.xpDelta
                // Re-evaluating with same entry persisted must deduplicate
                val duplicate = VariableRewardEngine.evaluateForHabitCompletion(
                    habitId = candidateId,
                    dateIso = "2026-12-11",
                    existingEntries = existingEntries + out.ledgerEntry,
                    unlockedAchievements = emptySet(),
                    unlockedCosmetics = emptySet(),
                    dailyXpCap = 50,
                    nowMillis = 3000L
                )
                assertThat(duplicate).isNull()
                break
            }
        }
        assertThat(outcomeXp).isIn(0..5)
    }

    @Test
    fun streakFreezeAndCommitments_tokenProtectionAndResetChallengeFlow() {
        val habits = listOf(
            HabitEntity(
                id = 1L,
                name = "Meditate",
                startDateIso = "2026-12-01",
                scheduleType = ScheduleType.DAILY,
                streakProtectionEnabled = true,
                commitmentEnabled = true,
                commitmentText = "Do 2 calm breaths",
                commitmentDeadlineDays = 2
            )
        )
        // 8 genuine completed days (Dec 1..8) -> earns 1 freeze token; missed Dec 9 has prior momentum and auto-freezes, leaving Dec 10 unprotected
        val logs = (1..8).map { day ->
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-0$day", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        val freezeEval = StreakFreezeEngine.reconcile(
            habits = habits,
            logs = logs,
            tasks = emptyList(),
            existingProtectedIsos = emptySet(),
            existingHistory = emptyList(),
            currentTokens = 0,
            earnedMilestones = 0,
            freezeEnabled = true,
            autoFreezeEnabled = true,
            today = fixedDate
        )
        assertThat(freezeEval.earnedMilestones).isEqualTo(1)
        assertThat(freezeEval.protectedDateIsos).contains("2026-12-09")

        // When Dec 9 is protected, CommitmentEngine skips Dec 9 and creates supportive reset for unprotected Dec 10
        val challenges = CommitmentEngine.evaluateNewCommitments(
            habits = habits,
            logs = logs,
            existingChallenges = emptyList(),
            protectedDateIsos = freezeEval.protectedDateIsos,
            commitmentsGlobalEnabled = true,
            today = fixedDate,
            protectedDatesByHabit = freezeEval.protectedDatesByHabit
        )
        assertThat(challenges).hasSize(1)
        assertThat(challenges.first().missedDateIso).isEqualTo("2026-12-10")
        val done = CommitmentEngine.completeChallenge(challenges.first(), nowMillis = 9999L)
        assertThat(done.status).isEqualTo(CommitmentEngine.STATUS_COMPLETED)
    }

    @Test
    fun guidedProgramsCatalogAndEngine_supports30And66DayFlowsWithoutOverwriting() {
        assertThat(GuidedProgramCatalog.ALL_PROGRAMS).hasSize(10)
        val first = GuidedProgramCatalog.ALL_PROGRAMS.first()
        assertThat(first.supportedDurations).containsAtLeast(30, 66)

        val enrolled = GuidedProgramEngine.startEnrollment(
            program = first,
            durationDays = 30,
            startDateIso = "2026-12-11",
            linkedHabitIds = listOf(1L, 2L),
            targetScalePercent = 75
        )
        val day1 = GuidedProgramEngine.markDayCompleted(enrolled, dayIndex = 1, today = fixedDate)
        val day7 = GuidedProgramEngine.markDayCompleted(day1, dayIndex = 7, today = fixedDate)
        val summary = GuidedProgramEngine.summarize(day7, fixedDate)
        assertThat(summary.completedDaysCount).isEqualTo(1)
        assertThat(summary.recoveryDaysCount).isEqualTo(1)
        assertThat(GuidedProgramEngine.parseIntCsv(day7.recoveryDaysCsv)).contains(7)

        val paused = GuidedProgramEngine.pause(day7, today = fixedDate)
        assertThat(paused.status).isEqualTo(GuidedProgramEngine.STATUS_PAUSED)
        val resumed = GuidedProgramEngine.resume(paused, today = fixedDate)
        assertThat(resumed.status).isEqualTo(GuidedProgramEngine.STATUS_ACTIVE)
    }

    @Test
    fun densityTokensAndLauncherIconManager_defaultsAndEditionResolutionAreSafe() {
        assertThat(AppSettings().cardDensity).isEqualTo(CardDensity.COMFORTABLE)
        val compact = ExecutingDensityTokens.forDensity(CardDensity.COMPACT)
        val comfortable = ExecutingDensityTokens.forDensity(CardDensity.COMFORTABLE)
        val spacious = ExecutingDensityTokens.forDensity(CardDensity.SPACIOUS)
        assertThat(compact.cardPadding).isLessThan(comfortable.cardPadding)
        assertThat(comfortable.cardPadding).isLessThan(spacious.cardPadding)

        assertThat(LauncherIconManager.resolveEffectiveVariant("MATCH_EDITION", AppEdition.NEON))
            .isEqualTo(LauncherIconVariant.SAPPHIRE)
        assertThat(LauncherIconManager.resolveEffectiveVariant("MONOCHROME", AppEdition.CLASSIC))
            .isEqualTo(LauncherIconVariant.MONOCHROME)
        assertThat(LauncherIconVariant.concreteAliases()).hasSize(9)
    }

    @Test
    fun backupManagerV7Roundtrip_preservesNewEntitiesAndSettings() = runTest {
        val prefs = PreferencesRepository(context)
        prefs.update {
            it.copy(
                cardDensity = CardDensity.SPACIOUS,
                launcherIconKey = "EMERALD",
                bossDifficulty = BossDifficulty.HEROIC.name,
                streakFreezeEnabled = true,
                streakFreezeTokens = 2,
                markdownIncludeFrontmatter = true
            )
        }
        val habitId = db.habitDao().insert(
            HabitEntity(
                id = 1L,
                name = "Meditate",
                startDateIso = "2026-12-01"
            )
        )
        val entryId = db.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "V7", content = "Roundtrip", updatedAtMillis = 100L)
        )
        db.voiceJournalDao().upsert(
            VoiceJournalAttachmentEntity(
                journalEntryId = entryId,
                dateIso = "2026-12-11",
                title = "Voice memo",
                relativePath = "missing.m4a",
                durationMs = 2000L,
                sizeBytes = 1024L,
                isEncryptedFile = false,
                createdAtMillis = 110L
            )
        )
        db.commitmentChallengeDao().upsert(
            CommitmentChallengeEntity(
                habitId = habitId,
                habitNameSnapshot = "Meditate",
                missedDateIso = "2026-12-10",
                commitmentText = "5 min reset",
                deadlineDateIso = "2026-12-12",
                triggeredAtMillis = 120L,
                updatedAtMillis = 120L
            )
        )
        db.guidedProgramDao().upsert(
            GuidedProgramEnrollmentEntity(
                programId = GuidedProgramCatalog.ALL_PROGRAMS.first().id,
                startDateIso = "2026-12-01",
                durationDays = 30,
                startedAtMillis = 130L,
                updatedAtMillis = 130L
            )
        )
        db.rewardLedgerDao().upsert(
            RewardLedgerEntryEntity(
                ledgerKey = "habit_1_2026-12-11",
                dateIso = "2026-12-11",
                sourceType = "VARIABLE_BONUS",
                xpDelta = 15,
                rarityTier = "COMMON",
                createdAtMillis = 140L
            )
        )

        val json = BackupManager.createBackupJson(db, prefs, includeVoiceAudio = false, context = context)
        BackupManager.clearAllUserData(db, prefs, context)

        val restoreResult = BackupManager.restoreFromJson(
            rawJson = json,
            db = db,
            prefs = prefs,
            journalFile = File(context.filesDir, "p1b1007_restore_journal.json"),
            context = context
        )
        assertThat(restoreResult.isSuccess).isTrue()

        val restoredSettings = prefs.settingsFlow.first()
        assertThat(restoredSettings.cardDensity).isEqualTo(CardDensity.SPACIOUS)
        assertThat(restoredSettings.launcherIconKey).isEqualTo("EMERALD")
        assertThat(restoredSettings.bossDifficulty).isEqualTo(BossDifficulty.HEROIC.name)
        assertThat(restoredSettings.streakFreezeTokens).isEqualTo(2)

        assertThat(db.voiceJournalDao().getAllAttachments()).hasSize(1)
        assertThat(db.commitmentChallengeDao().getAllChallenges()).hasSize(1)
        assertThat(db.guidedProgramDao().getAllEnrollments()).hasSize(1)
        assertThat(db.rewardLedgerDao().getAllEntries()).hasSize(1)
    }

    @Test
    fun streakCalculator_bridgesRescuedDatesOnlyWhenProtectedWithoutInflatingRate() {
        val protectedHabit = HabitEntity(
            id = 1L,
            name = "Read",
            startDateIso = "2026-12-01",
            scheduleType = ScheduleType.DAILY,
            streakProtectionEnabled = true
        )
        val unprotectedHabit = protectedHabit.copy(id = 2L, streakProtectionEnabled = false)
        // Completed Dec 8, 9, missed Dec 10 (rescued), completed Dec 11
        val logsProtected = listOf(8, 9, 11).map { day ->
            val iso = "2026-12-${day.toString().padStart(2, '0')}"
            HabitLogEntity(habitId = 1L, dateIso = iso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        val logsUnprotected = logsProtected.map { it.copy(habitId = 2L) }
        val rescued = setOf("2026-12-10")

        val protectedStats = StreakCalculator.calculate(protectedHabit, logsProtected, fixedDate, rescued)
        val unprotectedStats = StreakCalculator.calculate(unprotectedHabit, logsUnprotected, fixedDate, rescued)
        val completionStats = ExecutionStatsCalculator.computeHabitStats(protectedHabit, logsProtected, fixedDate, rescued)

        assertThat(protectedStats.currentStreak).isEqualTo(3) // Dec 8, 9 + (rescued Dec 10 bridged) + Dec 11
        assertThat(protectedStats.longestStreak).isEqualTo(3)
        assertThat(unprotectedStats.currentStreak).isEqualTo(1)
        assertThat(completionStats.totalCompleted).isEqualTo(3) // Freeze never fabricates a completed day
    }

    @Test
    fun markdownExportEngine_exportsWeeklyMonthlyPeriodKeysAndUnicodeTitles() {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Focus", startDateIso = "2026-12-01")
        )
        val dataset = MarkdownExportDataset(
            habits = habits,
            logs = emptyList(),
            tasks = emptyList(),
            focusSessions = emptyList(),
            journalEntries = listOf(
                JournalEntryEntity(
                    id = 5L,
                    dateIso = "2026-12-11",
                    title = "ध्यान और शांति · Focus",
                    content = "Unicode note",
                    updatedAtMillis = 1000L
                )
            ),
            voiceAttachments = emptyList(),
            reviews = listOf(
                ReviewRecordEntity(
                    id = 1L,
                    periodKey = "2026-W50",
                    reviewType = "WEEKLY",
                    summaryJson = "{}",
                    reflectionText = "Strong week",
                    nextPrioritiesText = "Keep mornings calm"
                ),
                ReviewRecordEntity(
                    id = 2L,
                    periodKey = "2026-12",
                    reviewType = "MONTHLY",
                    summaryJson = "{}",
                    reflectionText = "Steady month",
                    nextPrioritiesText = "Deep focus"
                )
            ),
            executionStreak = StreakCalculator.calculateExecutionStreak(habits, emptyList(), emptyList(), today = fixedDate)
        )

        val weeklyDocs = MarkdownExportEngine.generateDocuments(
            scope = MarkdownExportScope.WEEKLY_REVIEW,
            dataset = dataset,
            options = MarkdownExportOptions(includeFrontmatter = true, includeAudioLinks = true),
            targetDate = fixedDate,
            rangeStart = fixedDate.minusDays(6),
            rangeEnd = fixedDate
        )
        val monthlyDocs = MarkdownExportEngine.generateDocuments(
            scope = MarkdownExportScope.MONTHLY_REVIEW,
            dataset = dataset,
            options = MarkdownExportOptions(includeFrontmatter = true, includeAudioLinks = true),
            targetDate = fixedDate,
            rangeStart = LocalDate.of(2026, 12, 1),
            rangeEnd = fixedDate
        )

        val journalDocs = MarkdownExportEngine.generateDocuments(
            scope = MarkdownExportScope.ALL_JOURNALS,
            dataset = dataset,
            options = MarkdownExportOptions(includeFrontmatter = true, includeAudioLinks = true),
            targetDate = fixedDate,
            rangeStart = fixedDate.minusDays(6),
            rangeEnd = fixedDate
        )

        assertThat(weeklyDocs.any { it.relativePath == "Weekly/2026-12-07_to_2026-12-13.md" && it.content.contains("Strong week") }).isTrue()
        assertThat(monthlyDocs.any { it.relativePath == "Monthly/2026-12.md" && it.content.contains("Steady month") }).isTrue()
        assertThat(journalDocs.any { it.relativePath.contains("ध्यान") }).isTrue()
    }

    @Test
    fun guidedProgramsCatalogAndEngine_all8ProgramsSupport30And66With10StagesAndPauseResumeShift() {
        assertThat(GuidedProgramCatalog.ALL_PROGRAMS).hasSize(10)
        val standardPrograms = GuidedProgramCatalog.ALL_PROGRAMS.filter { it.id !in setOf("digital_detox", "executor_90") }
        assertThat(standardPrograms).hasSize(8)
        for (program in standardPrograms) {
            assertThat(program.supportedDurations).containsExactly(30, 66)
            assertThat(program.stages).hasSize(10)
        }
        val detox = GuidedProgramCatalog.byId("digital_detox")!!
        assertThat(detox.supportedDurations).containsExactly(21)
        assertThat(detox.stages).hasSize(3)
        assertThat(detox.stages.sumOf { it.stageDays }).isEqualTo(21)

        val executor90 = GuidedProgramCatalog.byId("executor_90")!!
        assertThat(executor90.supportedDurations).containsExactly(90)
        assertThat(executor90.stages).hasSize(6)
        assertThat(executor90.stages.sumOf { it.stageDays }).isEqualTo(90)
        assertThat(executor90.stageForDay(16).weekNumber).isEqualTo(2)
        assertThat(executor90.isRecoveryDay(15)).isTrue()
        assertThat(executor90.isRecoveryDay(16)).isFalse()

        // Future start clarity + pause/resume forward shift
        val futureStart = GuidedProgramEngine.startEnrollment(
            program = GuidedProgramCatalog.ALL_PROGRAMS.first(),
            durationDays = 66,
            startDateIso = fixedDate.plusDays(3).toString(),
            linkedHabitIds = emptyList(),
            targetScalePercent = 100
        )
        assertThat(GuidedProgramEngine.summarize(futureStart, fixedDate).daysUntilStart).isEqualTo(3)

        val enrolledDec1 = GuidedProgramEngine.startEnrollment(
            program = GuidedProgramCatalog.ALL_PROGRAMS.first(),
            durationDays = 66,
            startDateIso = "2026-12-01",
            linkedHabitIds = emptyList(),
            targetScalePercent = 100
        )
        val pausedAtDec6Millis = LocalDate.of(2026, 12, 6)
            .atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val paused = GuidedProgramEngine.pause(
            enrolledDec1,
            today = LocalDate.of(2026, 12, 6),
            nowMillis = pausedAtDec6Millis
        )
        assertThat(paused.currentDayIndex).isEqualTo(6)

        // Resuming 5 days later (Dec 11) shifts startDateIso forward by 5 days so Day remains 6
        val resumed = GuidedProgramEngine.resume(paused, today = fixedDate)
        assertThat(resumed.startDateIso).isEqualTo("2026-12-06")
        assertThat(GuidedProgramEngine.resolveScheduledDayIndex(resumed, fixedDate)).isEqualTo(6)
    }

    @Test
    fun voiceStorageAndBackupManager_audioAssetRoundtripAndMetadataOnlyWarning() = runTest {
        val prefs = PreferencesRepository(context)
        val tempKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val testKeyProvider = object : SelectiveMasterKeyProvider {
            override val usesPlatformGeneratedIv: Boolean = false
            override fun hasKey(): Boolean = true
            override fun getExistingKeyOrNull(): SecretKey = tempKey
            override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey = tempKey
        }
        assertThat(VoiceJournalStorage.isSafeRelativePath("../evil.m4a")).isFalse()
        assertThat(VoiceJournalStorage.isSafeRelativePath("sub/clip.m4a")).isFalse()
        assertThat(VoiceJournalStorage.isSafeRelativePath("good_clip-1.m4a")).isTrue()

        val tempRec = VoiceJournalStorage.createTempRecordingFile(context)
        tempRec.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
        val committed = VoiceJournalStorage.commitTempRecording(
            context = context,
            tempFile = tempRec,
            encryptAtRest = true,
            keyProvider = testKeyProvider
        )
        assertThat(committed).isNotNull()
        val (relPath, isEncrypted) = committed!!
        assertThat(isEncrypted).isTrue()

        val entryId = db.journalDao().upsert(
            JournalEntryEntity(dateIso = "2026-12-11", title = "Audio", content = "Clip", updatedAtMillis = 100L)
        )
        val att = VoiceJournalAttachmentEntity(
            journalEntryId = entryId,
            dateIso = "2026-12-11",
            title = "Test clip",
            relativePath = relPath,
            durationMs = 1500L,
            sizeBytes = 8L,
            isEncryptedFile = true,
            createdAtMillis = 120L
        )
        db.voiceJournalDao().upsert(att)
        val decrypted = VoiceJournalStorage.readAudioBytes(context, att, testKeyProvider)
        assertThat(decrypted).isEqualTo(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))

        // Metadata-only backup produces preview warning when attachments exist without audio blobs
        val metaOnlyJson = BackupManager.createBackupJson(db, prefs, includeVoiceAudio = false, context = context)
        val preview = BackupManager.validateAndPreview(metaOnlyJson)
        assertThat(preview).isInstanceOf(BackupValidationResult.Valid::class.java)
        val validPreview = (preview as BackupValidationResult.Valid).preview
        assertThat(validPreview.voiceAttachmentCount).isEqualTo(1)
        assertThat(validPreview.voiceAudioClipCount).isEqualTo(0)
        assertThat(validPreview.warnings.any { it.contains("Voice note metadata", ignoreCase = true) }).isTrue()
    }

    @Test
    fun personalGrowthSyncHelper_reconcilesFreezeBossCommitmentsAndLinkedProgramCheckIn() = runTest {
        val prefs = PreferencesRepository(context)
        prefs.update {
            it.copy(
                streakFreezeEnabled = true,
                autoStreakFreezeEnabled = true,
                bossFightEnabled = true,
                commitmentsGlobalEnabled = true
            )
        }
        val habitId = db.habitDao().insert(
            HabitEntity(
                name = "Deep Focus",
                startDateIso = "2026-12-01",
                scheduleType = ScheduleType.DAILY,
                streakProtectionEnabled = true,
                commitmentEnabled = true,
                commitmentText = "Do 5 mins"
            )
        )
        // 9 completed days (Dec 1..9), missed Dec 10, completed Dec 11
        for (day in 1..9) {
            db.habitLogDao().upsert(
                HabitLogEntity(
                    habitId = habitId,
                    dateIso = "2026-12-0$day",
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0
                )
            )
        }
        db.habitLogDao().upsert(
            HabitLogEntity(habitId = habitId, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )

        val enrollment = GuidedProgramEngine.startEnrollment(
            program = GuidedProgramCatalog.ALL_PROGRAMS.first(),
            durationDays = 30,
            startDateIso = "2026-12-11",
            linkedHabitIds = listOf(habitId),
            targetScalePercent = 100
        )
        db.guidedProgramDao().upsert(enrollment)

        PersonalGrowthSyncHelper.onHabitChangedExternally(
            context = context,
            db = db,
            prefs = prefs,
            habitId = habitId,
            dateIso = "2026-12-11",
            completedNow = true,
            today = fixedDate,
            nowMillis = 5000L
        )

        val updatedEnrollments = db.guidedProgramDao().getAllEnrollments()
        assertThat(GuidedProgramEngine.parseIntCsv(updatedEnrollments.first().completedDaysCsv)).contains(1)

        val summary = PersonalGrowthSyncHelper.reconcile(
            context = null,
            db = db,
            prefs = prefs,
            repo = repo,
            today = fixedDate,
            nowMillis = 6000L,
            sendCommitmentNotification = false
        )
        assertThat(summary.bossResult.currentState.totalDamage).isGreaterThan(0)
        assertThat(summary.freezeEval.protectedDateIsos).contains("2026-12-10")
        assertThat(summary.freezeEval.protectedDatesByHabit[habitId]).contains("2026-12-10")
    }

    @Test
    fun streakFreeze_perHabitIsolation_habitAFreezeDoesNotProtectHabitB() {
        val habitA = HabitEntity(
            id = 1L,
            name = "Meditate",
            startDateIso = "2026-12-01",
            scheduleType = ScheduleType.DAILY,
            streakProtectionEnabled = true
        )
        val habitB = HabitEntity(
            id = 2L,
            name = "Journal",
            startDateIso = "2026-12-01",
            scheduleType = ScheduleType.DAILY,
            streakProtectionEnabled = true
        )
        // Habit A completed Dec 8, 9, 11 (missed Dec 10).
        // Habit B completed Dec 9, 11 (missed Dec 10, no Dec 8).
        val logsA = listOf("2026-12-08", "2026-12-09", "2026-12-11").map { iso ->
            HabitLogEntity(habitId = 1L, dateIso = iso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        val logsB = listOf("2026-12-09", "2026-12-11").map { iso ->
            HabitLogEntity(habitId = 2L, dateIso = iso, state = HabitDayState.COMPLETED, recordedValue = 1.0)
        }
        val allLogs = logsA + logsB

        // First: manual freeze applied strictly to Habit A on Dec 10
        val manualEval = StreakFreezeEngine.reconcile(
            habits = listOf(habitA, habitB),
            logs = allLogs,
            tasks = emptyList(),
            existingProtectedIsos = emptySet(),
            existingHistory = emptyList(),
            currentTokens = 1,
            earnedMilestones = 1,
            freezeEnabled = true,
            autoFreezeEnabled = false,
            today = fixedDate
        )
        val applied = StreakFreezeEngine.applyManualFreeze(
            targetDateIso = "2026-12-10",
            currentTokens = manualEval.tokens,
            existingProtectedIsos = manualEval.protectedDateIsos,
            existingHistory = manualEval.history,
            eligibleDates = manualEval.eligibleManualRecoveryDates,
            targetHabitId = 1L,
            eligibleItems = manualEval.eligibleManualRecoveryItems,
            nowMillis = 10_000L
        )
        assertThat(applied).isNotNull()
        val (tokensAfter, protectedAfter, historyAfter) = applied!!
        assertThat(tokensAfter).isEqualTo(0)

        val settings = AppSettings(
            streakFreezeEnabled = true,
            streakFreezeTokens = tokensAfter,
            streakRescuedDateIsos = protectedAfter,
            streakProtectionHistoryJson = StreakFreezeEngine.encodeHistory(historyAfter)
        )

        // Habit A is protected on Dec 10 -> streak 3 (Dec 8, 9 + bridged 10 + 11)
        val statsA = StreakCalculator.calculate(habitA, logsA, fixedDate, settings)
        // Habit B was NOT frozen -> must NOT inherit Habit A's Dec 10 freeze -> streak stays 1 (Dec 11 only)
        val statsB = StreakCalculator.calculate(habitB, logsB, fixedDate, settings)

        assertThat(statsA.currentStreak).isEqualTo(3)
        assertThat(statsB.currentStreak).isEqualTo(1)
        assertThat(StreakFreezeEngine.protectedDatesForHabit(1L, historyAfter, protectedAfter)).contains("2026-12-10")
        assertThat(StreakFreezeEngine.protectedDatesForHabit(2L, historyAfter, protectedAfter)).doesNotContain("2026-12-10")
        // Duplicate manual freeze on Habit A for Dec 10 is rejected even if tokens are added
        val duplicateA = StreakFreezeEngine.applyManualFreeze(
            targetDateIso = "2026-12-10",
            currentTokens = 2,
            existingProtectedIsos = protectedAfter,
            existingHistory = historyAfter,
            eligibleDates = listOf("2026-12-10"),
            targetHabitId = 1L,
            eligibleItems = listOf(
                `in`.evorez.executing.domain.engine.StreakFreezeRecoveryCandidate(1L, "Meditate", "2026-12-10")
            )
        )
        assertThat(duplicateA).isNull()
    }

    @Test
    fun roomMigration6To7_passesRealRoomSchemaValidationAndPreservesAllV6Rows() = runTest {
        val v6File = File(context.cacheDir, "room_val_6_7_${System.currentTimeMillis()}.db")
        val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(v6File.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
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
                    }

                    override fun onUpgrade(sqLiteDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v6Helper.writableDatabase.use { v6Db ->
            v6Db.insert("habits", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 42L)
                put("name", "Deep Focus")
                put("description", "")
                put("category", "Work")
                put("iconKey", "focus")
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
                put("durationMinutes", 45)
                put("reminderEnabled", 0)
                put("reminderMode", "NONE")
                put("isTopThree", 1)
                put("notes", "")
                put("sortOrder", 0)
                put("isArchived", 0)
                put("createdAtMillis", 1000L)
                put("emoji", "🎯")
            })
            v6Db.insert("journal_entries", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                put("id", 77L)
                put("dateIso", "2026-12-10")
                put("title", "V6 Note")
                put("content", "Retained across v7 upgrade")
                put("style", "FREE_WRITING")
                put("tagsCsv", "focus")
                put("isDailyDebrief", 0)
                put("updatedAtMillis", 2000L)
                put("createdAtMillis", 1500L)
            })
        }
        v6Helper.close()

        val roomV7FromV6 = Room.databaseBuilder(context, ExecutingDatabase::class.java, v6File.absolutePath)
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val habits = roomV7FromV6.habitDao().getAllHabits()
            assertThat(habits.map { it.id to it.name }).containsExactly(42L to "Deep Focus")
            assertThat(habits.first().streakProtectionEnabled).isTrue()
            assertThat(habits.first().commitmentEnabled).isFalse()
            assertThat(habits.first().commitmentDeadlineDays).isEqualTo(1)
            val entries = roomV7FromV6.journalDao().getAllEntries()
            assertThat(entries.map { it.id to it.title }).containsExactly(77L to "V6 Note")
            assertThat(roomV7FromV6.voiceJournalDao().getForEntry(77L)).isEmpty()
            assertThat(roomV7FromV6.commitmentChallengeDao().getAllChallenges()).isEmpty()
            assertThat(roomV7FromV6.guidedProgramDao().getAllEnrollments()).isEmpty()
            assertThat(roomV7FromV6.rewardLedgerDao().getAllEntries()).isEmpty()
        } finally {
            roomV7FromV6.close()
            v6File.delete()
        }
    }
}

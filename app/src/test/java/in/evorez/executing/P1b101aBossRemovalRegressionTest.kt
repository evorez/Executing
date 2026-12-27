package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.ExecutionFlexCardData
import `in`.evorez.executing.data.backup.ExecutionFlexCardGenerator
import `in`.evorez.executing.data.backup.FlexCardCategory
import `in`.evorez.executing.data.backup.FlexCardFormat
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import `in`.evorez.executing.data.db.DatabaseMigrations
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.GamificationExtensionSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.repository.PersonalGrowthSyncHelper
import `in`.evorez.executing.domain.engine.AlternativeRewardCatalog
import `in`.evorez.executing.domain.engine.DisciplineRank
import `in`.evorez.executing.domain.engine.DisciplineRankingEngine
import `in`.evorez.executing.domain.engine.FixedExecutingClock
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.ProgramCompletionBadges
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.engine.StreakFreezeEngine
import `in`.evorez.executing.domain.engine.StreakRecoveryChallengeEngine
import `in`.evorez.executing.domain.engine.TemporaryEditionPassEngine
import `in`.evorez.executing.domain.engine.VariableRewardEngine
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.CosmeticCategory
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.ui.components.discovery.FeatureDiscoveryId
import `in`.evorez.executing.ui.navigation.Routes
import `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthState
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class P1b101aBossRemovalRegressionTest {

    private lateinit var context: Context
    private lateinit var db: ExecutingDatabase
    private lateinit var prefs: PreferencesRepository
    private val fixedDate = LocalDate.of(2026, 12, 11)
    private val fixedClock = FixedExecutingClock(fixedDate)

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
    }

    @Test
    fun `historical boss-containing plaintext and encrypted backups restore cleanly and exclude obsolete boss fields on re-export`() = runTest {
        db.habitDao().insert(
            HabitEntity(id = 1L, name = "Deep Work", startDateIso = "2026-12-01", scheduleType = ScheduleType.DAILY)
        )
        db.habitLogDao().upsert(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        // Legitimate historical BOSS_VICTORY XP row + active VARIABLE_BONUS row
        db.rewardLedgerDao().upsert(
            RewardLedgerEntryEntity(
                ledgerKey = "boss_victory_2026-11-30",
                dateIso = "2026-12-05",
                sourceType = "BOSS_VICTORY",
                xpDelta = 40,
                rarityTier = "EPIC",
                createdAtMillis = 1000L,
                updatedAtMillis = 1000L
            )
        )
        db.rewardLedgerDao().upsert(
            RewardLedgerEntryEntity(
                ledgerKey = VariableRewardEngine.ledgerKeyForHabitDate(1L, "2026-12-11"),
                dateIso = "2026-12-11",
                sourceType = VariableRewardEngine.SOURCE_VARIABLE_BONUS,
                xpDelta = 15,
                rarityTier = "RARE",
                createdAtMillis = 2000L,
                updatedAtMillis = 2000L
            )
        )
        prefs.replaceAll(
            AppSettings(
                onboardingCompleted = true,
                gamificationV2 = GamificationExtensionSettings(
                    unlockedAlternativeCosmeticIds = setOf(
                        AlternativeRewardCatalog.COS_ENV_COSMIC_ABYSS,
                        AlternativeRewardCatalog.COS_ENV_GOLDEN_SANCTUARY
                    )
                )
            )
        )

        val baseBackup = BackupManager.createBackupJson(db, prefs, context = context)
        val legacyJson = injectLegacyBossFieldsAndRehash(baseBackup)

        // Plaintext historical backup validates and restores cleanly
        assertThat(BackupManager.validateAndPreview(legacyJson, fixedDate))
            .isInstanceOf(BackupValidationResult.Valid::class.java)

        BackupManager.clearAllUserData(db, prefs, context)
        val plainRestore = BackupManager.restoreFromJson(legacyJson, db, prefs, context = context)
        assertThat(plainRestore.isSuccess).isTrue()

        // Historical ledger entries & genuine XP (40 + 15 = 55) are preserved intact
        val restoredLedger = db.rewardLedgerDao().getAllEntries()
        assertThat(restoredLedger).hasSize(2)
        assertThat(VariableRewardEngine.totalActiveLedgerXp(restoredLedger)).isEqualTo(55)

        // Alternative cosmetics remain resolvable cleanly without Boss category
        val restoredPrefs = prefs.getSnapshot()
        assertThat(restoredPrefs.unlockedAlternativeCosmeticIds)
            .containsExactly(
                AlternativeRewardCatalog.COS_ENV_COSMIC_ABYSS,
                AlternativeRewardCatalog.COS_ENV_GOLDEN_SANCTUARY
            )

        // Encrypted historical backup containing Boss fields also decrypts and restores cleanly
        val legacyEncrypted = PortableEncryptedBackupEngine.encrypt(
            plaintextJson = legacyJson,
            passwordChars = "LegacyBossPass!2026".toCharArray(),
            iterations = PortableEncryptedBackupEngine.MIN_PBKDF2_ITERATIONS
        )
        BackupManager.clearAllUserData(db, prefs, context)
        val encRestore = BackupManager.restoreFromEncryptedBackup(
            rawEnvelopeText = legacyEncrypted,
            passwordChars = "LegacyBossPass!2026".toCharArray(),
            db = db,
            prefs = prefs,
            context = context
        )
        assertThat(encRestore.isSuccess).isTrue()
        assertThat(db.habitDao().getAllHabits().map { it.name }).containsExactly("Deep Work")

        // New backups never emit obsolete Boss runtime fields
        val newExport = BackupManager.createBackupJson(db, prefs, context = context)
        assertThat(newExport).doesNotContain("bossFightEnabled")
        assertThat(newExport).doesNotContain("bossWeeklyStateJson")
        assertThat(newExport).doesNotContain("bossCollectionJson")
        assertThat(newExport).doesNotContain("bossUnlockedTrophyIds")
        assertThat(newExport).doesNotContain("bossAutoAttackOnFocusEnabled")
    }

    @Test
    fun `no new boss rewards or background boss processing occur during PersonalGrowthSyncHelper reconcile`() = runTest {
        db.habitDao().insert(
            HabitEntity(id = 1L, name = "Focus Work", startDateIso = "2026-12-01", scheduleType = ScheduleType.DAILY)
        )
        for (offset in 0L..6L) {
            db.habitLogDao().upsert(
                HabitLogEntity(
                    habitId = 1L,
                    dateIso = fixedDate.minusDays(offset).toString(),
                    state = HabitDayState.COMPLETED,
                    recordedValue = 1.0
                )
            )
        }
        db.focusSessionDao().insert(
            FocusSessionEntity(
                dateIso = fixedDate.toString(),
                mode = FocusModeType.POMODORO,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = 2_700,
                elapsedSeconds = 2_700,
                startedAtMillis = fixedClock.nowMillis() - 3_000_000L,
                endedAtMillis = fixedClock.nowMillis(),
                completed = true,
                linkedHabitId = 1L
            )
        )

        PersonalGrowthSyncHelper.reconcile(
            context = context,
            db = db,
            prefs = prefs,
            repo = ExecutingRepository(db),
            today = fixedDate,
            nowMillis = fixedClock.nowMillis(),
            sendCommitmentNotification = false
        )

        val entries = db.rewardLedgerDao().getAllEntries()
        assertThat(entries.none { it.sourceType == "BOSS_VICTORY" || it.ledgerKey.startsWith("boss_victory_") }).isTrue()
    }

    @Test
    fun `genuine discipline ranks, variable rewards, streak recovery, program badges, and edition passes remain intact`() {
        val habits = listOf(
            HabitEntity(id = 1L, name = "Read", startDateIso = "2026-11-01", scheduleType = ScheduleType.DAILY, streakProtectionEnabled = true)
        )
        // 30 consecutive genuine days -> Disciplined rank (Rank II)
        val logs = (0L..29L).map { offset ->
            HabitLogEntity(
                habitId = 1L,
                dateIso = fixedDate.minusDays(offset).toString(),
                state = HabitDayState.COMPLETED,
                recordedValue = 1.0
            )
        }
        val rankEval = DisciplineRankingEngine.evaluate(habits = habits, logs = logs, clock = fixedClock)
        assertThat(rankEval.state.highestEarnedRank).isEqualTo(DisciplineRank.DISCIPLINED)

        // Variable rewards still roll cleanly & deduplicate
        var varOutcomeFound = false
        for (hid in 1L..50L) {
            val out = VariableRewardEngine.evaluateForHabitCompletion(
                habitId = hid,
                dateIso = fixedDate.toString(),
                existingEntries = emptyList(),
                unlockedAchievements = emptySet(),
                unlockedCosmetics = emptySet(),
                dailyXpCap = 50,
                nowMillis = fixedClock.nowMillis()
            )
            if (out != null) {
                varOutcomeFound = true
                assertThat(out.ledgerEntry.sourceType).isEqualTo(VariableRewardEngine.SOURCE_VARIABLE_BONUS)
                break
            }
        }
        assertThat(varOutcomeFound).isTrue()

        // Streak recovery challenge + freeze still grant rescue recovery
        val missDate = fixedDate.minusDays(2).toString()
        val challenges = StreakRecoveryChallengeEngine.createOptInChallenge(
            existing = emptyList(),
            habitId = 1L,
            habitName = "Read",
            missedDateIso = missDate,
            customTitle = "Complete 2 consecutive scheduled check-ins",
            targetSteps = 2,
            nowMillis = fixedClock.nowMillis()
        )
        assertThat(challenges).hasSize(1)
        assertThat(challenges!!.first().missedDateIso).isEqualTo(missDate)
        val logsWithMiss = logs.filterNot { it.dateIso == missDate }
        val freezeEval = StreakFreezeEngine.reconcile(
            habits = habits,
            logs = logsWithMiss,
            tasks = emptyList(),
            existingProtectedIsos = emptySet(),
            existingHistory = emptyList(),
            currentTokens = 2,
            earnedMilestones = 4,
            freezeEnabled = true,
            autoFreezeEnabled = true,
            maxTokens = 3,
            earnIntervalDays = 7,
            recoveryWindowHours = 48,
            today = fixedDate,
            highestObservedDate = fixedDate,
            nowMillis = fixedClock.nowMillis()
        )
        assertThat(freezeEval.protectedDateIsos).contains(missDate)
        assertThat(freezeEval.tokens).isEqualTo(1)

        // Program & Book Challenge completion badges resolve accurately
        val bookProgramId = "${GuidedProgramEngine.BOOK_CHALLENGE_PREFIX}atomic_habits"
        val ledger = listOf(
            VariableRewardEngine.createProgramCompletionEntry("study_reset", 1L, fixedDate.toString(), fixedClock.nowMillis()),
            VariableRewardEngine.createProgramCompletionEntry(bookProgramId, 2L, fixedDate.toString(), fixedClock.nowMillis())
        )
        val badges = ProgramCompletionBadges.resolveAllBadges(ledger)
        assertThat(badges.first { it.spec.programId == "study_reset" }.isUnlocked).isTrue()
        assertThat(badges.any { it.spec.programId == bookProgramId && it.isUnlocked }).isTrue()

        // Temporary edition pass & alternative cosmetics work without BOSS_ENVIRONMENT
        val luminaPassDef = RewardRegistry.ALL_REWARDS.first { it.rewardId == RewardRegistry.REWARD_7D_LUMINA_24H }
        val pass = TemporaryEditionPassEngine.activatePass(luminaPassDef, AppEdition.CLASSIC, nowMillis = fixedClock.nowMillis())
        assertThat(pass?.grantedEdition).isEqualTo(AppEdition.LUMINA)
        assertThat(CosmeticCategory.entries.map { it.name }).doesNotContain("BOSS_ENVIRONMENT")
        assertThat(CosmeticCategory.entries).hasSize(4)
        assertThat(AlternativeRewardCatalog.findById(AlternativeRewardCatalog.COS_ENV_COSMIC_ABYSS)?.category)
            .isEqualTo(CosmeticCategory.AURA)
        assertThat(AlternativeRewardCatalog.findById(AlternativeRewardCatalog.COS_ENV_GOLDEN_SANCTUARY)?.category)
            .isEqualTo(CosmeticCategory.PROFILE_FRAME)
    }

    @Test
    fun `obsolete boss routes, discovery cards, flex card categories, and home strip state are removed`() {
        assertThat(FlexCardCategory.entries.map { it.name }).doesNotContain("BOSS_VICTORY")
        assertThat(FeatureDiscoveryId.entries.map { it.storageKey }).doesNotContain("weekly_boss")

        val routeValues = Routes::class.java.declaredFields
            .filter { it.type == String::class.java }
            .mapNotNull { runCatching { it.get(Routes) as? String }.getOrNull() }
        assertThat(routeValues.none { it.contains("boss", ignoreCase = true) }).isTrue()

        // HomePersonalGrowthState & ExecutionFlexCardGenerator function cleanly without Boss fields
        val emptyGrowth = HomePersonalGrowthState()
        assertThat(emptyGrowth.activeCommitments).isEmpty()
        assertThat(emptyGrowth.lastVariableRewardOutcome).isNull()

        val bmp = ExecutionFlexCardGenerator.renderBitmap(
            data = ExecutionFlexCardData(category = FlexCardCategory.STREAK_MILESTONE, currentStreakDays = 21),
            format = FlexCardFormat.SQUARE,
            scaleDivisor = 2
        )
        assertThat(bmp.width).isEqualTo(FlexCardFormat.SQUARE.widthPx / 2)
    }

    @Test
    fun `room database version and non-destructive migration list remain intact`() {
        assertThat(DatabaseMigrations.ALL_MIGRATIONS.size).isAtLeast(9)
        // v10 adds the accountId scoping column to every table; still no destructive fallback.
        assertThat(db.openHelper.readableDatabase.version).isEqualTo(10)
    }

    private fun injectLegacyBossFieldsAndRehash(rawJson: String): String {
        val compact = Json { prettyPrint = false; encodeDefaults = true }
        val root = Json.parseToJsonElement(rawJson).jsonObject
        val dataObj = root["data"]!!.jsonObject
        val settingsObj = dataObj["settings"]!!.jsonObject
        val gamV2Obj = settingsObj["gamificationV2"]!!.jsonObject

        val upgradedGamV2 = buildJsonObject {
            gamV2Obj.forEach { (k, v) -> put(k, v) }
            put("bossAutoAttackOnFocusEnabled", JsonPrimitive(true))
            put("bossCriticalHitsEnabled", JsonPrimitive(true))
            put("bossUnlockedTrophyIds", JsonArray(listOf(JsonPrimitive("trophy_boss_01"))))
        }
        val upgradedSettings = buildJsonObject {
            settingsObj.forEach { (k, v) ->
                if (k == "gamificationV2") put(k, upgradedGamV2) else put(k, v)
            }
            put("bossFightEnabled", JsonPrimitive(true))
            put("bossShowOnHome", JsonPrimitive(true))
            put("bossDifficulty", JsonPrimitive("HEROIC"))
            put("bossWeeklyStateJson", JsonPrimitive("""{"weekStartIso":"2026-12-07","bossId":"boss_1"}"""))
            put("bossCollectionJson", JsonPrimitive("""[{"weekStartIso":"2026-11-30","bossId":"boss_1","defeated":true}]"""))
            put("bossPersonalBestDamage", JsonPrimitive(140))
            put("bossDefeatedCount", JsonPrimitive(3))
        }
        val upgradedData = buildJsonObject {
            dataObj.forEach { (k, v) ->
                if (k == "settings") put(k, upgradedSettings) else put(k, v)
            }
        }
        val dataJsonStr = compact.encodeToString(JsonObject.serializer(), upgradedData)
        val shaHex = MessageDigest.getInstance("SHA-256")
            .digest(dataJsonStr.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        val upgradedRoot = buildJsonObject {
            root.forEach { (k, v) ->
                when (k) {
                    "checksumSha256" -> put(k, JsonPrimitive(shaHex))
                    "data" -> put(k, upgradedData)
                    else -> put(k, v)
                }
            }
        }
        return compact.encodeToString(JsonObject.serializer(), upgradedRoot)
    }
}

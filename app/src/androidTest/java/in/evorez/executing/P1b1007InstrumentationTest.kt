package `in`.evorez.executing

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.BossFightEngine
import `in`.evorez.executing.domain.engine.CommitmentEngine
import `in`.evorez.executing.domain.engine.VariableRewardCatalog
import `in`.evorez.executing.domain.engine.VariableRewardOutcome
import `in`.evorez.executing.domain.engine.VariableRewardRarity
import `in`.evorez.executing.domain.model.AppEdition
import `in`.evorez.executing.domain.model.BossDifficulty
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.export.MarkdownSafWriteOutcome
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import `in`.evorez.executing.ui.screens.habits.HabitDetailScreen
import `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthState
import `in`.evorez.executing.ui.screens.rewards.HomePersonalGrowthStrip
import `in`.evorez.executing.ui.screens.settings.MarkdownExportSheet
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class P1b1007InstrumentationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun tearDownKeystore() {
        runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(SelectiveEncryptionConfig.KEY_ALIAS_V1)) {
                ks.deleteEntry(SelectiveEncryptionConfig.KEY_ALIAS_V1)
            }
        }
    }

    @Test
    fun androidKeystoreVoiceAudio_encryptDecryptAndBackupV7Roundtrip() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(context)
        try {
            val tempRec = VoiceJournalStorage.createTempRecordingFile(context)
            val payload = ByteArray(64) { (it * 3 + 7).toByte() }
            tempRec.writeBytes(payload)

            val committed = VoiceJournalStorage.commitTempRecording(
                context = context,
                tempFile = tempRec,
                encryptAtRest = true,
                keyProvider = AndroidKeyStoreMasterKeyProvider
            )
            assertThat(committed).isNotNull()
            val (relPath, isEncrypted) = committed!!
            assertThat(isEncrypted).isTrue()

            val entryId = db.journalDao().upsert(
                JournalEntryEntity(
                    dateIso = "2026-12-11",
                    title = "Instrumented Audio",
                    content = "Keystore encrypted clip",
                    updatedAtMillis = 1000L
                )
            )
            val att = VoiceJournalAttachmentEntity(
                journalEntryId = entryId,
                dateIso = "2026-12-11",
                title = "Memo",
                relativePath = relPath,
                durationMs = 2400L,
                sizeBytes = payload.size.toLong(),
                isEncryptedFile = true,
                createdAtMillis = 1100L
            )
            db.voiceJournalDao().upsert(att)

            val backupJson = BackupManager.createBackupJson(
                db = db,
                prefs = prefs,
                includeVoiceAudio = true,
                context = context
            )
            val restoredFile = VoiceJournalStorage.resolveAudioFile(context, relPath)
            restoredFile?.delete()
            BackupManager.clearAllUserData(db, prefs, context)

            val result = BackupManager.restoreFromJson(
                rawJson = backupJson,
                db = db,
                prefs = prefs,
                journalFile = File(context.filesDir, "p1b1007_instr_restore.json"),
                context = context
            )
            assertThat(result.isSuccess).isTrue()

            val restoredAtts = db.voiceJournalDao().getAllAttachments()
            assertThat(restoredAtts).hasSize(1)
            val readBack = VoiceJournalStorage.readAudioBytes(
                context = context,
                attachment = restoredAtts.first(),
                keyProvider = AndroidKeyStoreMasterKeyProvider
            )
            assertThat(readBack).isEqualTo(payload)
        } finally {
            db.close()
        }
    }

    @Test
    fun homePersonalGrowthStrip_rendersAndDispatchesAcrossAllSixEditions() {
        val boss = BossFightEngine.reconcileWeek(
            habits = emptyList(),
            logs = emptyList(),
            existingState = null,
            existingCollection = emptyList(),
            difficulty = BossDifficulty.STANDARD,
            firstDayOfWeek = DayOfWeek.MONDAY,
            today = LocalDate.of(2026, 12, 11)
        ).currentState
        val challenge = CommitmentChallengeEntity(
            id = 4L,
            habitId = 1L,
            habitNameSnapshot = "Read",
            missedDateIso = "2026-12-10",
            commitmentText = "Read 5 pages",
            deadlineDateIso = "2026-12-12",
            triggeredAtMillis = 1000L,
            updatedAtMillis = 1000L
        )
        val bonus = VariableRewardOutcome(
            ledgerEntry = `in`.evorez.executing.data.db.RewardLedgerEntryEntity(
                ledgerKey = "habit_1_2026-12-11",
                dateIso = "2026-12-11",
                sourceType = "VARIABLE_BONUS",
                xpDelta = 12,
                rarityTier = "RARE",
                createdAtMillis = 1000L
            ),
            rarity = VariableRewardRarity.RARE,
            bonusXp = 12,
            quote = null,
            unlockedAchievement = VariableRewardCatalog.ACHIEVEMENTS.first(),
            unlockedCosmetic = null,
            cappedByDailyLimit = false
        )

        for (edition in AppEdition.entries) {
            var completedClicked = false
            composeRule.setContent {
                val settings = AppSettings(
                    appEdition = edition,
                    bossFightEnabled = true,
                    bossShowOnHome = true
                )
                ExecutingTheme(settings = settings) {
                    HomePersonalGrowthStrip(
                        settings = settings,
                        state = HomePersonalGrowthState(
                            bossState = boss,
                            activeCommitments = listOf(challenge),
                            lastVariableRewardOutcome = bonus,
                            onCompleteCommitment = { completedClicked = true }
                        )
                    )
                }
            }
            composeRule.onNodeWithText("RARE BONUS · +12 XP").assertIsDisplayed()
            composeRule.onNodeWithText("RESET STEP").assertIsDisplayed()
            composeRule.onNodeWithText("Done").performClick()
            assertThat(completedClicked).isTrue()
        }
    }

    @Test
    fun habitDetailScreen_showsStreakFreezeProtectionAndCommitmentHistory() {
        val today = LocalDate.of(2026, 12, 11)
        val habit = HabitEntity(
            id = 1L,
            name = "Morning Run",
            startDateIso = "2026-12-01",
            scheduleType = ScheduleType.DAILY,
            streakProtectionEnabled = true,
            commitmentEnabled = true,
            commitmentText = "Walk 10 min"
        )
        val logs = listOf(
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-09", state = HabitDayState.COMPLETED, recordedValue = 1.0),
            HabitLogEntity(habitId = 1L, dateIso = "2026-12-11", state = HabitDayState.COMPLETED, recordedValue = 1.0)
        )
        val historyChallenge = CommitmentChallengeEntity(
            id = 9L,
            habitId = 1L,
            habitNameSnapshot = "Morning Run",
            missedDateIso = "2026-12-05",
            commitmentText = "Walk 10 min",
            deadlineDateIso = "2026-12-06",
            status = CommitmentEngine.STATUS_COMPLETED,
            triggeredAtMillis = 1000L,
            resolvedAtMillis = 2000L,
            updatedAtMillis = 2000L
        )
        val settings = AppSettings(
            streakFreezeEnabled = true,
            streakRescuedDateIsos = setOf("2026-12-10")
        )

        composeRule.setContent {
            ExecutingTheme(settings = settings) {
                HabitDetailScreen(
                    habit = habit,
                    logs = logs,
                    goals = emptyList(),
                    onBack = {},
                    onToggleDate = { _, _ -> },
                    onLogValueDate = { _, _, _ -> },
                    onSetExplicitState = { _, _, _ -> },
                    onSaveHabit = {},
                    onArchive = { _, _ -> },
                    onDelete = {},
                    commitments = listOf(historyChallenge)
                )
            }
        }

        composeRule.onNodeWithText("Protected by Streak Freeze (1 day)").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("COMMITMENT HISTORY"))
        composeRule.onNodeWithText("COMMITMENT HISTORY").assertIsDisplayed()
    }

    @Test
    fun markdownExportSheet_displaysAppLockPlaintextWarningAndApproximateCopy() {
        val settings = AppSettings(
            appLockEnabled = true,
            markdownAutoExportEnabled = true,
            markdownExportUri = ""
        )
        composeRule.setContent {
            ExecutingTheme(settings = settings) {
                MarkdownExportSheet(
                    settings = settings,
                    initialScope = MarkdownExportScope.DAILY_EXECUTION,
                    onDismiss = {},
                    onUpdateSettings = {},
                    onRunFolderExport = { _, _, _, _, _ ->
                        MarkdownSafWriteOutcome.Success(
                            writtenCount = 1,
                            skippedUnchangedCount = 0,
                            preservedExternalEditCount = 0,
                            copiedAudioCount = 0,
                            updatedManifestJson = "{}"
                        )
                    },
                    onGenerateSingleMarkdown = { _, _, _, _ -> "test.md" to "# Test" }
                )
            }
        }
        composeRule.onNodeWithText("timing may adjust for battery optimization", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("exported .md files are readable plaintext", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Link Folder").performClick()
        composeRule.onNodeWithText("Plaintext Markdown Notice").assertIsDisplayed()
    }
}

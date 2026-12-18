package `in`.evorez.executing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.repository.ExecutingRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore

/**
 * Real Android device/emulator instrumented test verifying portable encrypted backups
 * alongside Android Keystore encrypted PendingRestoreJournal persistence.
 */
@RunWith(AndroidJUnit4::class)
class PortableBackupInstrumentedTest {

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
    fun portableBackupAndEncryptedRestoreJournalWithRealAndroidKeystore() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ExecutingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(context)
        val journalFile = File(context.noBackupFilesDir, "instr_pending_restore.json").apply { delete() }

        try {
            val keystoreEngine = SelectiveCryptoEngine(keyProvider = AndroidKeyStoreMasterKeyProvider)
            val protector = SelectiveFieldProtector(
                engine = keystoreEngine,
                encryptionEnabledProvider = { true }
            )

            val repo = ExecutingRepository(db, fieldProtector = protector)
            repo.saveJournalEntry(
                JournalEntryEntity(
                    dateIso = "2026-12-11",
                    title = "Device A Secret",
                    content = "Private on-device journal entry",
                    style = JournalStyle.FREE_WRITING,
                    createdAtMillis = 4242L
                )
            )

            val pwd = "Android-Device-Test-Pass-2026!".toCharArray()
            val encryptedPortable = BackupManager.createEncryptedBackup(
                db = db,
                prefs = prefs,
                passwordChars = pwd.copyOf(),
                fieldProtector = protector
            )
            assertThat(encryptedPortable).doesNotContain("Private on-device journal entry")
            assertThat(encryptedPortable).doesNotContain(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

            // Simulate destination device with fresh Keystore key & interrupted restore journal on disk
            tearDownKeystore()
            val freshKeystoreEngine = SelectiveCryptoEngine(keyProvider = AndroidKeyStoreMasterKeyProvider)
            val destProtector = SelectiveFieldProtector(
                engine = freshKeystoreEngine,
                encryptionEnabledProvider = { true }
            )

            var diskJournalSnapshot = ""
            val interrupted = BackupManager.restoreFromEncryptedBackup(
                rawEnvelopeText = encryptedPortable,
                passwordChars = pwd,
                db = db,
                prefs = prefs,
                journalFile = journalFile,
                fieldProtector = destProtector,
                journalCryptoEngine = freshKeystoreEngine,
                onAfterDbCommit = {
                    diskJournalSnapshot = journalFile.readText()
                    throw IllegalStateException("Simulated interrupt")
                }
            )
            assertThat(interrupted.isFailure).isTrue()
            assertThat(diskJournalSnapshot).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
            assertThat(diskJournalSnapshot).doesNotContain("Private on-device journal entry")

            assertThat(
                BackupManager.recoverPendingRestoreIfNeeded(
                    db = db,
                    prefs = prefs,
                    journalFile = journalFile,
                    context = context,
                    journalCryptoEngine = freshKeystoreEngine
                )
            ).isTrue()
            assertThat(journalFile.exists()).isFalse()

            // Wrong password rejection on real Android device leaves DB intact
            val wrongRes = BackupManager.restoreFromEncryptedBackup(
                rawEnvelopeText = encryptedPortable,
                passwordChars = "Wrong-Device-Password".toCharArray(),
                db = db,
                prefs = prefs,
                fieldProtector = destProtector,
                journalCryptoEngine = freshKeystoreEngine
            )
            assertThat(wrongRes.isFailure).isTrue()
            assertThat(db.journalDao().getAllEntries().single().content).contains(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)

            // Real Android hardware/emulator PBKDF2-HMAC-SHA256 benchmark (210k vs 600k)
            val json = BackupManager.createBackupJson(db, prefs, fieldProtector = destProtector)
            val t210 = kotlin.system.measureTimeMillis {
                `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine.encrypt(json, "InstrBenchPass!2026".toCharArray(), 210_000)
            }
            val t600 = kotlin.system.measureTimeMillis {
                `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine.encrypt(json, "InstrBenchPass!2026".toCharArray(), 600_000)
            }
            println("PBKDF2_BENCHMARK_ANDROID: 210k=${t210}ms, 600k=${t600}ms")
        } finally {
            journalFile.delete()
            db.close()
        }
    }
}

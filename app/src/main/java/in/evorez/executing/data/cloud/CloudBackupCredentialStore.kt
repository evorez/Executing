package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.core.AppLog

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.MissingSelectiveKeyException
import `in`.evorez.executing.platform.security.SelectiveCryptoContext
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Hardware-backed Android Keystore wrapper for the user's Mode B cloud backup password when
 * they explicitly opt into unattended automatic encrypted cloud backups on this device.
 *
 * SECURITY:
 * - Never writes plaintext passwords to disk, preferences, Room, or logs.
 * - Fails closed on real Android runtimes if Android Keystore is unavailable.
 * - Scoped by [accountKey] so switching Google accounts never leaks another account's credential.
 */
object CloudBackupCredentialStore {

    private const val CRED_DIR = "cloud_credentials"
    private const val KEY_ALIAS = "in.evorez.executing.cloud_backup_pwd_wrap.v1"

    private fun contextFor(accountKey: String): SelectiveCryptoContext =
        SelectiveCryptoContext("cloud_backup_pwd", accountKey.take(32), "v1")

    private fun credentialFile(context: Context, accountKey: String): File {
        val safeKey = accountKey.take(32).filter { it.isLetterOrDigit() }
        return File(File(context.noBackupFilesDir, CRED_DIR), "pwd_$safeKey.enc")
    }

    fun hasWrappedPassword(context: Context, accountKey: String): Boolean {
        if (accountKey.isBlank()) return false
        return credentialFile(context, accountKey).exists()
    }

    fun saveWrappedPassword(
        context: Context,
        accountKey: String,
        passwordChars: CharArray,
        cryptoEngine: SelectiveCryptoEngine? = defaultCryptoEngineOrNull()
    ): Result<Unit> {
        return try {
            if (accountKey.isBlank() || passwordChars.isEmpty()) {
                return Result.failure(IllegalArgumentException("Account or password is empty."))
            }
            val engine = cryptoEngine ?: return Result.failure(
                IllegalStateException("Android Keystore is unavailable on this device for unattended password storage.")
            )
            val passwordString = String(passwordChars)
            val wrapped = engine.encryptUserPlaintext(passwordString, contextFor(accountKey))
            val file = credentialFile(context, accountKey)
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            FileOutputStream(tmp).use { fos ->
                fos.write(wrapped.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            passwordChars.fill('\u0000')
        }
    }

    fun loadUnwrappedPassword(
        context: Context,
        accountKey: String,
        cryptoEngine: SelectiveCryptoEngine? = defaultCryptoEngineOrNull()
    ): CharArray? {
        if (accountKey.isBlank()) return null
        val file = credentialFile(context, accountKey)
        if (!file.exists()) return null
        val engine = cryptoEngine ?: return null
        val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: run {
            AppLog.warn("CloudBackupCredentialStore", "stored password unreadable for this account - " +
                "the next backup will ask for it again")
            return null
        }
        return when (val dec = engine.decrypt(raw, contextFor(accountKey))) {
            is DecryptResult.Plaintext -> dec.value.toCharArray()
            is DecryptResult.Failed -> null
        }
    }

    fun clearForAccount(context: Context, accountKey: String) {
        if (accountKey.isBlank()) return
        runCatching { credentialFile(context, accountKey).delete() }
    }

    fun clearAll(context: Context) {
        runCatching { File(context.noBackupFilesDir, CRED_DIR).deleteRecursively() }
    }

    private object CloudPasswordKeyProvider : SelectiveMasterKeyProvider {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_SIZE_BITS = 256

        override val usesPlatformGeneratedIv: Boolean = true

        override fun hasKey(): Boolean = runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.containsAlias(KEY_ALIAS)
        }.getOrDefault(false)

        override fun getExistingKeyOrNull(): SecretKey? {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!ks.containsAlias(KEY_ALIAS)) return null
            return ks.getKey(KEY_ALIAS, null) as? SecretKey
        }

        @Synchronized
        override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
            val existing = getExistingKeyOrNull()
            if (existing != null) return existing
            if (hasExistingEncryptedData) throw MissingSelectiveKeyException()
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGenerator.init(spec)
            return keyGenerator.generateKey()
        }
    }

    private fun defaultCryptoEngineOrNull(): SelectiveCryptoEngine? =
        if (BackupManager.isRealAndroidRuntime()) {
            SelectiveCryptoEngine(keyProvider = CloudPasswordKeyProvider)
        } else {
            BackupManager.defaultJournalCryptoEngineOrNull()
        }
}

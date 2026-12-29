package `in`.evorez.executing.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class PortableEncryptedBackupEnvelope(
    val app: String = "EXECUTING",
    val vendor: String = "EVOREZ LABS",
    val format: String = PortableEncryptedBackupEngine.FORMAT_ID,
    val formatVersion: Int = PortableEncryptedBackupEngine.CURRENT_FORMAT_VERSION,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val cipher: String = PortableEncryptedBackupEngine.CIPHER_AES_256_GCM,
    val kdf: String = PortableEncryptedBackupEngine.KDF_PBKDF2_HMAC_SHA256,
    val kdfIterations: Int = PortableEncryptedBackupEngine.DEFAULT_PBKDF2_ITERATIONS,
    val kdfSaltBase64: String,
    val ivBase64: String,
    val gcmTagBits: Int = PortableEncryptedBackupEngine.REQUIRED_TAG_BITS,
    val ciphertextBase64: String
)

enum class PasswordStrengthTier(val label: String) {
    WEAK("Weak"),
    FAIR("Fair"),
    STRONG("Strong"),
    VERY_STRONG("Very strong")
}

data class PasswordStrengthAssessment(
    val tier: PasswordStrengthTier,
    val label: String,
    val meetsMinimum: Boolean,
    val guidance: String
)

object PasswordStrengthAdvisor {
    const val MIN_PASSWORD_LENGTH = 8
    const val RECOMMENDED_PASSWORD_LENGTH = 12

    /**
     * The one rule that decides whether a backup may be created (owner decision, 2026-12-24):
     * any non-empty password is accepted — `12345` and `abcd` included. Strength is advice, and the
     * warning the user sees must never turn into a block. Both password dialogs ask this function
     * instead of testing `isNotEmpty()` themselves, so the rule lives in one place and is testable.
     */
    fun acceptsForBackup(passwordChars: CharArray): Boolean = passwordChars.isNotEmpty()

    fun evaluate(passwordChars: CharArray): PasswordStrengthAssessment {
        val len = passwordChars.size
        if (len == 0) {
            return PasswordStrengthAssessment(
                tier = PasswordStrengthTier.WEAK,
                label = "Required",
                meetsMinimum = false,
                guidance = "Enter any non-empty password (or choose Unencrypted Backup)."
            )
        }
        if (len < MIN_PASSWORD_LENGTH) {
            // Weak, never blocking: the owner rule is that any non-empty password may be used.
            // Reporting meetsMinimum = false here made a 4-character password look unusable even
            // though acceptsForBackup() would take it.
            return PasswordStrengthAssessment(
                tier = PasswordStrengthTier.WEAK,
                label = PasswordStrengthTier.WEAK.label,
                meetsMinimum = true,
                guidance = "Short password ($len chars). $RECOMMENDED_PASSWORD_LENGTH+ characters recommended, though any non-empty password is accepted."
            )
        }
        val hasLower = passwordChars.any { it.isLowerCase() }
        val hasUpper = passwordChars.any { it.isUpperCase() }
        val hasDigit = passwordChars.any { it.isDigit() }
        val hasSymbolOrUnicode = passwordChars.any { !it.isLetterOrDigit() || it.code > 127 }
        val classes = listOf(hasLower, hasUpper, hasDigit, hasSymbolOrUnicode).count { it }
        val distinctChars = HashSet<Char>(len).apply {
            for (c in passwordChars) add(c)
        }.size

        return when {
            distinctChars < 4 -> PasswordStrengthAssessment(
                tier = PasswordStrengthTier.WEAK,
                label = PasswordStrengthTier.WEAK.label,
                meetsMinimum = true,
                guidance = "Avoid repeated characters. Mix words, numbers, or symbols."
            )
            len >= 16 && classes >= 3 && distinctChars >= 8 -> PasswordStrengthAssessment(
                tier = PasswordStrengthTier.VERY_STRONG,
                label = PasswordStrengthTier.VERY_STRONG.label,
                meetsMinimum = true,
                guidance = "Very strong passphrase. Evorez cannot recover forgotten passwords."
            )
            len >= RECOMMENDED_PASSWORD_LENGTH && classes >= 3 -> PasswordStrengthAssessment(
                tier = PasswordStrengthTier.STRONG,
                label = PasswordStrengthTier.STRONG.label,
                meetsMinimum = true,
                guidance = "Strong passphrase. Remember: Evorez cannot recover forgotten passwords."
            )
            len >= 10 && classes >= 2 -> PasswordStrengthAssessment(
                tier = PasswordStrengthTier.FAIR,
                label = PasswordStrengthTier.FAIR.label,
                meetsMinimum = true,
                guidance = "Good length. Adding symbols or making it $RECOMMENDED_PASSWORD_LENGTH+ characters strengthens protection."
            )
            else -> PasswordStrengthAssessment(
                tier = PasswordStrengthTier.WEAK,
                label = PasswordStrengthTier.WEAK.label,
                meetsMinimum = true,
                guidance = "Use $RECOMMENDED_PASSWORD_LENGTH+ characters mixing uppercase, lowercase, numbers, or symbols."
            )
        }
    }

    fun evaluate(password: String): PasswordStrengthAssessment {
        val chars = password.toCharArray()
        return try {
            evaluate(chars)
        } finally {
            chars.fill('\u0000')
        }
    }
}

data class PortableDecryptedBackup(
    val plaintextJson: String,
    val envelope: PortableEncryptedBackupEnvelope
)

/**
 * Portable password-based backup encryption engine using established Android JCA APIs:
 * - Key derivation: PBKDF2WithHmacSHA256 (210,000 default iterations, >= 16-byte CSPRNG salt)
 * - Authenticated encryption: AES-256-GCM (fresh 12-byte CSPRNG IV, 128-bit GCM tag)
 * - Associated data (AAD): binds all non-secret header metadata to prevent metadata tampering
 *
 * Independent from device-bound Android Keystore keys and application signing keys.
 */
object PortableEncryptedBackupEngine {

    const val FORMAT_ID = "EXECUTING_PORTABLE_BACKUP"
    const val CURRENT_FORMAT_VERSION = 1
    const val CIPHER_AES_256_GCM = "AES/GCM/NoPadding"
    const val KDF_PBKDF2_HMAC_SHA256 = "PBKDF2WithHmacSHA256"

    /**
     * OWASP-recommended modern PBKDF2-HMAC-SHA256 work factor (benchmarked in P0-H).
     */
    const val DEFAULT_PBKDF2_ITERATIONS = 210_000
    const val MIN_PBKDF2_ITERATIONS = 100_000
    const val MAX_PBKDF2_ITERATIONS = 1_000_000

    const val MIN_SALT_BYTES = 16
    const val DEFAULT_SALT_BYTES = 24
    const val MAX_SALT_BYTES = 64
    const val REQUIRED_IV_BYTES = 12
    const val REQUIRED_TAG_BITS = 128
    const val AES_KEY_BITS = 256

    /**
     * Accounts for Base64 expansion (~33.4%) + 16-byte GCM tag + JSON header over a 25 MiB plaintext backup.
     */
    const val MAX_ENCRYPTED_BACKUP_FILE_BYTES: Long = 36L * 1024L * 1024L

    private val secureRandom = SecureRandom()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
    }
    private val compactJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun isPortableEncryptedBackup(rawText: String): Boolean {
        val trimmed = rawText.trimStart()
        if (!trimmed.startsWith("{")) return false
        val headerHint = trimmed.take(4096)
        if (headerHint.contains("\"$FORMAT_ID\"")) {
            // swallow-ok: sniffing helper: an unparseable header falls through to the explicit 'not an encrypted backup' answer
            val obj = runCatching { json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
            if (obj != null) {
                return obj["format"]?.jsonPrimitive?.contentOrNull == FORMAT_ID
            }
            return true
        }
        // swallow-ok: a header that will not parse is answered with a plain `false` to the caller
        val obj = runCatching { json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull() ?: return false
        return obj["format"]?.jsonPrimitive?.contentOrNull == FORMAT_ID
    }

    fun encrypt(
        plaintextJson: String,
        passwordChars: CharArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
        createdAtMillis: Long = System.currentTimeMillis()
    ): String {
        require(passwordChars.isNotEmpty()) {
            "Backup password cannot be empty."
        }
        require(iterations in MIN_PBKDF2_ITERATIONS..MAX_PBKDF2_ITERATIONS) {
            "Unsupported KDF iteration count: $iterations"
        }

        val plaintextBytes = plaintextJson.toByteArray(Charsets.UTF_8)
        require(plaintextBytes.size.toLong() <= BackupManager.MAX_BACKUP_BYTES) {
            "Backup payload exceeds the ${BackupManager.MAX_BACKUP_BYTES / (1024L * 1024L)} MB safety limit."
        }

        val salt = ByteArray(DEFAULT_SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(REQUIRED_IV_BYTES).also { secureRandom.nextBytes(it) }

        val encoder = Base64.getEncoder()
        val saltB64 = encoder.encodeToString(salt)
        val ivB64 = encoder.encodeToString(iv)

        val aad = buildHeaderAad(
            app = "EXECUTING",
            vendor = "EVOREZ LABS",
            format = FORMAT_ID,
            formatVersion = CURRENT_FORMAT_VERSION,
            createdAtMillis = createdAtMillis,
            cipher = CIPHER_AES_256_GCM,
            kdf = KDF_PBKDF2_HMAC_SHA256,
            kdfIterations = iterations,
            gcmTagBits = REQUIRED_TAG_BITS,
            kdfSaltBase64 = saltB64,
            ivBase64 = ivB64
        )

        val keyBytes = deriveAes256KeyBytes(passwordChars, salt, iterations)
        return try {
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_AES_256_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(REQUIRED_TAG_BITS, iv))
            cipher.updateAAD(aad)
            val ciphertext = cipher.doFinal(plaintextBytes)

            val envelope = PortableEncryptedBackupEnvelope(
                createdAtMillis = createdAtMillis,
                kdfIterations = iterations,
                kdfSaltBase64 = saltB64,
                ivBase64 = ivB64,
                ciphertextBase64 = encoder.encodeToString(ciphertext)
            )
            val pretty = json.encodeToString(envelope)
            if (pretty.toByteArray(Charsets.UTF_8).size.toLong() <= MAX_ENCRYPTED_BACKUP_FILE_BYTES) {
                pretty
            } else {
                compactJson.encodeToString(envelope)
            }
        } finally {
            keyBytes.fill(0)
            plaintextBytes.fill(0)
        }
    }

    fun encrypt(
        plaintextJson: String,
        password: String,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
        createdAtMillis: Long = System.currentTimeMillis()
    ): String {
        val chars = password.toCharArray()
        return try {
            encrypt(plaintextJson, chars, iterations, createdAtMillis)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun decrypt(
        rawEnvelopeText: String,
        passwordChars: CharArray
    ): Result<PortableDecryptedBackup> {
        if (rawEnvelopeText.isBlank()) {
            return Result.failure(IllegalArgumentException("The selected backup file is empty."))
        }
        if (rawEnvelopeText.length.toLong() > MAX_ENCRYPTED_BACKUP_FILE_BYTES) {
            return Result.failure(
                IllegalArgumentException(
                    "Encrypted backup file exceeds the ${MAX_ENCRYPTED_BACKUP_FILE_BYTES / (1024L * 1024L)} MB safety limit."
                )
            )
        }
        if (passwordChars.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your backup password to decrypt this file."))
        }

        // swallow-ok: the null branch returns Result.failure('Invalid backup file format.') to the caller
        val rootObj = runCatching { json.parseToJsonElement(rawEnvelopeText) as? JsonObject }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid backup file format."))

        if (rootObj["format"]?.jsonPrimitive?.contentOrNull != FORMAT_ID) {
            return Result.failure(IllegalArgumentException("The selected file is not an encrypted EXECUTING backup."))
        }

        // Strict pre-KDF validation of header metadata to reject unsupported or DoS parameters early.
        // swallow-ok: the null branch returns Result.failure with an explicit 'header is malformed'
        val envelope = runCatching {
            json.decodeFromJsonElement(PortableEncryptedBackupEnvelope.serializer(), rootObj)
        }.getOrNull() ?: return Result.failure(
            IllegalArgumentException("Encrypted backup header is malformed or missing required fields.")
        )

        if (envelope.app != "EXECUTING" ||
            envelope.formatVersion != CURRENT_FORMAT_VERSION ||
            envelope.cipher != CIPHER_AES_256_GCM ||
            envelope.kdf != KDF_PBKDF2_HMAC_SHA256 ||
            envelope.gcmTagBits != REQUIRED_TAG_BITS
        ) {
            return Result.failure(
                IllegalArgumentException("Unsupported encrypted backup version or cryptographic parameters.")
            )
        }

        if (envelope.kdfIterations !in MIN_PBKDF2_ITERATIONS..MAX_PBKDF2_ITERATIONS) {
            return Result.failure(
                IllegalArgumentException(
                    "Backup KDF iteration parameter (${envelope.kdfIterations}) is outside the supported safety range."
                )
            )
        }

        val decoder = Base64.getDecoder()
        // swallow-ok: a bad salt/iv/ciphertext is collected and rejected below with a clear message before any decryption
        val salt = runCatching { decoder.decode(envelope.kdfSaltBase64) }.getOrNull()
        // swallow-ok: same rejection path as the salt check
        val iv = runCatching { decoder.decode(envelope.ivBase64) }.getOrNull()
        // swallow-ok: same rejection path as the salt check
        val ciphertext = runCatching { decoder.decode(envelope.ciphertextBase64) }.getOrNull()
        if (salt == null || iv == null || ciphertext == null ||
            salt.size !in MIN_SALT_BYTES..MAX_SALT_BYTES ||
            iv.size != REQUIRED_IV_BYTES ||
            ciphertext.size <= REQUIRED_TAG_BITS / 8
        ) {
            return Result.failure(
                IllegalArgumentException("Encrypted backup metadata (salt, IV, or payload) is invalid or truncated.")
            )
        }

        val aad = buildHeaderAad(
            app = envelope.app,
            vendor = envelope.vendor,
            format = envelope.format,
            formatVersion = envelope.formatVersion,
            createdAtMillis = envelope.createdAtMillis,
            cipher = envelope.cipher,
            kdf = envelope.kdf,
            kdfIterations = envelope.kdfIterations,
            gcmTagBits = envelope.gcmTagBits,
            kdfSaltBase64 = envelope.kdfSaltBase64,
            ivBase64 = envelope.ivBase64
        )

        val keyBytes = deriveAes256KeyBytes(passwordChars, salt, envelope.kdfIterations)
        return try {
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(CIPHER_AES_256_GCM)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(REQUIRED_TAG_BITS, iv))
            cipher.updateAAD(aad)
            val plainBytes = cipher.doFinal(ciphertext)
            if (plainBytes.size.toLong() > BackupManager.MAX_BACKUP_BYTES) {
                plainBytes.fill(0)
                return Result.failure(
                    IllegalArgumentException(
                        "Decrypted backup exceeds the ${BackupManager.MAX_BACKUP_BYTES / (1024L * 1024L)} MB safety limit."
                    )
                )
            }
            val plainText = String(plainBytes, Charsets.UTF_8)
            plainBytes.fill(0)
            Result.success(PortableDecryptedBackup(plaintextJson = plainText, envelope = envelope))
        } catch (_: AEADBadTagException) {
            Result.failure(
                IllegalArgumentException(
                    "Incorrect password or the backup file has been modified/corrupted. Existing data was left untouched."
                )
            )
        } catch (_: Throwable) {
            Result.failure(
                IllegalArgumentException("Unable to decrypt backup file. Check your password and file integrity.")
            )
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveAes256KeyBytes(
        passwordChars: CharArray,
        salt: ByteArray,
        iterations: Int
    ): ByteArray {
        val factory = SecretKeyFactory.getInstance(KDF_PBKDF2_HMAC_SHA256)
        val spec = PBEKeySpec(passwordChars, salt, iterations, AES_KEY_BITS)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun buildHeaderAad(
        app: String,
        vendor: String,
        format: String,
        formatVersion: Int,
        createdAtMillis: Long,
        cipher: String,
        kdf: String,
        kdfIterations: Int,
        gcmTagBits: Int,
        kdfSaltBase64: String,
        ivBase64: String
    ): ByteArray {
        return "$app|$vendor|$format|v$formatVersion|$createdAtMillis|$cipher|$kdf|$kdfIterations|$gcmTagBits|$kdfSaltBase64|$ivBase64"
            .toByteArray(Charsets.UTF_8)
    }
}

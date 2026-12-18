package `in`.evorez.executing.data.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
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
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val cipher: String = PortableEncryptedBackupEngine.CIPHER_AES_256_GCM,
    val kdf: String = PortableEncryptedBackupEngine.KDF_PBKDF2_HMAC_SHA256,
    val kdfIterations: Int = PortableEncryptedBackupEngine.DEFAULT_KDF_ITERATIONS,
    val saltBase64: String,
    val ivBase64: String,
    val tagLengthBits: Int = PortableEncryptedBackupEngine.REQUIRED_TAG_BITS,
    val ciphertextBase64: String
)

enum class PasswordStrengthLevel(val label: String) {
    TOO_SHORT("Too short"),
    WEAK("Weak"),
    FAIR("Fair"),
    STRONG("Strong")
}

data class PasswordStrengthEvaluation(
    val level: PasswordStrengthLevel,
    val meetsMinimum: Boolean,
    val guidance: String
)

object PasswordStrengthAdvisor {
    const val MIN_PASSWORD_LENGTH = 8
    const val RECOMMENDED_PASSWORD_LENGTH = 12

    fun evaluate(password: String): PasswordStrengthEvaluation {
        val len = password.length
        if (len < MIN_PASSWORD_LENGTH) {
            return PasswordStrengthEvaluation(
                level = PasswordStrengthLevel.TOO_SHORT,
                meetsMinimum = false,
                guidance = "Use at least $MIN_PASSWORD_LENGTH characters ($RECOMMENDED_PASSWORD_LENGTH+ recommended)."
            )
        }
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbolOrUnicode = password.any { !it.isLetterOrDigit() || it.code > 127 }
        val classes = listOf(hasLower, hasUpper, hasDigit, hasSymbolOrUnicode).count { it }
        val distinctChars = password.toSet().size

        return when {
            distinctChars < 4 -> PasswordStrengthEvaluation(
                level = PasswordStrengthLevel.WEAK,
                meetsMinimum = true,
                guidance = "Avoid repeated characters. Mix words, numbers, or symbols."
            )
            len >= RECOMMENDED_PASSWORD_LENGTH && classes >= 3 -> PasswordStrengthEvaluation(
                level = PasswordStrengthLevel.STRONG,
                meetsMinimum = true,
                guidance = "Strong passphrase. Remember: Evorez cannot recover forgotten passwords."
            )
            len >= 10 && classes >= 2 -> PasswordStrengthEvaluation(
                level = PasswordStrengthLevel.FAIR,
                meetsMinimum = true,
                guidance = "Good length. Adding symbols or making it $RECOMMENDED_PASSWORD_LENGTH+ characters strengthens protection."
            )
            else -> PasswordStrengthEvaluation(
                level = PasswordStrengthLevel.WEAK,
                meetsMinimum = true,
                guidance = "Use $RECOMMENDED_PASSWORD_LENGTH+ characters mixing uppercase, lowercase, numbers, or symbols."
            )
        }
    }
}

sealed interface PortableBackupDecryptResult {
    data class Success(
        val plaintextJson: String,
        val exportedAtMillis: Long,
        val formatVersion: Int
    ) : PortableBackupDecryptResult

    data class Failure(
        val reason: PortableDecryptFailureReason,
        val userMessage: String
    ) : PortableBackupDecryptResult
}

enum class PortableDecryptFailureReason {
    NOT_ENCRYPTED_BACKUP,
    UNSUPPORTED_VERSION_OR_ALGORITHM,
    EXCESSIVE_OR_INVALID_PARAMETERS,
    WRONG_PASSWORD_OR_TAMPERED,
    OVERSIZED_PAYLOAD
}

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
     * OWASP-recommended modern PBKDF2-HMAC-SHA256 work factor (benchmark on low-end devices in P0-H).
     */
    const val DEFAULT_KDF_ITERATIONS = 210_000
    const val MIN_KDF_ITERATIONS = 100_000
    const val MAX_KDF_ITERATIONS = 1_000_000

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

    fun isEncryptedBackupEnvelope(rawText: String): Boolean {
        val trimmed = rawText.trimStart()
        if (!trimmed.startsWith("{")) return false
        val obj = runCatching { json.parseToJsonElement(trimmed) as? JsonObject }.getOrNull() ?: return false
        return obj["format"]?.jsonPrimitive?.contentOrNull == FORMAT_ID
    }

    fun encryptBackupJson(
        plaintextJson: String,
        passwordChars: CharArray,
        iterations: Int = DEFAULT_KDF_ITERATIONS,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        require(passwordChars.size >= PasswordStrengthAdvisor.MIN_PASSWORD_LENGTH) {
            "Backup password must be at least ${PasswordStrengthAdvisor.MIN_PASSWORD_LENGTH} characters."
        }
        require(iterations in MIN_KDF_ITERATIONS..MAX_KDF_ITERATIONS) {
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
            exportedAtMillis = exportedAtMillis,
            cipher = CIPHER_AES_256_GCM,
            kdf = KDF_PBKDF2_HMAC_SHA256,
            kdfIterations = iterations,
            tagLengthBits = REQUIRED_TAG_BITS,
            saltBase64 = saltB64,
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
                exportedAtMillis = exportedAtMillis,
                kdfIterations = iterations,
                saltBase64 = saltB64,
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

    fun encryptBackupJson(
        plaintextJson: String,
        password: String,
        iterations: Int = DEFAULT_KDF_ITERATIONS,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val chars = password.toCharArray()
        return try {
            encryptBackupJson(plaintextJson, chars, iterations, exportedAtMillis)
        } finally {
            chars.fill('\u0000')
        }
    }

    fun decryptBackupJson(
        rawEnvelopeText: String,
        passwordChars: CharArray
    ): PortableBackupDecryptResult {
        if (rawEnvelopeText.isBlank()) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.NOT_ENCRYPTED_BACKUP,
                "The selected backup file is empty."
            )
        }
        if (rawEnvelopeText.length.toLong() > MAX_ENCRYPTED_BACKUP_FILE_BYTES) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.OVERSIZED_PAYLOAD,
                "Encrypted backup file exceeds the ${MAX_ENCRYPTED_BACKUP_FILE_BYTES / (1024L * 1024L)} MB safety limit."
            )
        }
        if (passwordChars.isEmpty()) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.WRONG_PASSWORD_OR_TAMPERED,
                "Enter your backup password to decrypt this file."
            )
        }

        val rootObj = runCatching { json.parseToJsonElement(rawEnvelopeText) as? JsonObject }.getOrNull()
            ?: return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.NOT_ENCRYPTED_BACKUP,
                "Invalid backup file format."
            )

        if (rootObj["format"]?.jsonPrimitive?.contentOrNull != FORMAT_ID) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.NOT_ENCRYPTED_BACKUP,
                "The selected file is not an encrypted EXECUTING backup."
            )
        }

        // Strict pre-KDF validation of header metadata to reject unsupported or DoS parameters early.
        val envelope = runCatching {
            json.decodeFromJsonElement(PortableEncryptedBackupEnvelope.serializer(), rootObj)
        }.getOrNull() ?: return PortableBackupDecryptResult.Failure(
            PortableDecryptFailureReason.EXCESSIVE_OR_INVALID_PARAMETERS,
            "Encrypted backup header is malformed or missing required fields."
        )

        if (envelope.app != "EXECUTING" ||
            envelope.formatVersion != CURRENT_FORMAT_VERSION ||
            envelope.cipher != CIPHER_AES_256_GCM ||
            envelope.kdf != KDF_PBKDF2_HMAC_SHA256 ||
            envelope.tagLengthBits != REQUIRED_TAG_BITS
        ) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.UNSUPPORTED_VERSION_OR_ALGORITHM,
                "Unsupported encrypted backup version or cryptographic parameters."
            )
        }

        if (envelope.kdfIterations !in MIN_KDF_ITERATIONS..MAX_KDF_ITERATIONS) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.EXCESSIVE_OR_INVALID_PARAMETERS,
                "Backup KDF iteration parameter (${envelope.kdfIterations}) is outside the supported safety range."
            )
        }

        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(envelope.saltBase64) }.getOrNull()
        val iv = runCatching { decoder.decode(envelope.ivBase64) }.getOrNull()
        val ciphertext = runCatching { decoder.decode(envelope.ciphertextBase64) }.getOrNull()
        if (salt == null || iv == null || ciphertext == null ||
            salt.size !in MIN_SALT_BYTES..MAX_SALT_BYTES ||
            iv.size != REQUIRED_IV_BYTES ||
            ciphertext.size <= REQUIRED_TAG_BITS / 8
        ) {
            return PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.EXCESSIVE_OR_INVALID_PARAMETERS,
                "Encrypted backup metadata (salt, IV, or payload) is invalid or truncated."
            )
        }

        val aad = buildHeaderAad(
            app = envelope.app,
            vendor = envelope.vendor,
            format = envelope.format,
            formatVersion = envelope.formatVersion,
            exportedAtMillis = envelope.exportedAtMillis,
            cipher = envelope.cipher,
            kdf = envelope.kdf,
            kdfIterations = envelope.kdfIterations,
            tagLengthBits = envelope.tagLengthBits,
            saltBase64 = envelope.saltBase64,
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
                return PortableBackupDecryptResult.Failure(
                    PortableDecryptFailureReason.OVERSIZED_PAYLOAD,
                    "Decrypted backup exceeds the ${BackupManager.MAX_BACKUP_BYTES / (1024L * 1024L)} MB safety limit."
                )
            }
            val plainText = String(plainBytes, Charsets.UTF_8)
            plainBytes.fill(0)
            PortableBackupDecryptResult.Success(
                plaintextJson = plainText,
                exportedAtMillis = envelope.exportedAtMillis,
                formatVersion = envelope.formatVersion
            )
        } catch (_: AEADBadTagException) {
            PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.WRONG_PASSWORD_OR_TAMPERED,
                "Incorrect password or the backup file has been modified/corrupted. Existing data was left untouched."
            )
        } catch (_: Throwable) {
            PortableBackupDecryptResult.Failure(
                PortableDecryptFailureReason.WRONG_PASSWORD_OR_TAMPERED,
                "Unable to decrypt backup file. Check your password and file integrity."
            )
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decryptBackupJson(
        rawEnvelopeText: String,
        password: String
    ): PortableBackupDecryptResult {
        val chars = password.toCharArray()
        return try {
            decryptBackupJson(rawEnvelopeText, chars)
        } finally {
            chars.fill('\u0000')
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
        exportedAtMillis: Long,
        cipher: String,
        kdf: String,
        kdfIterations: Int,
        tagLengthBits: Int,
        saltBase64: String,
        ivBase64: String
    ): ByteArray {
        return "$app|$vendor|$format|v$formatVersion|$exportedAtMillis|$cipher|$kdf|$kdfIterations|$tagLengthBits|$saltBase64|$ivBase64"
            .toByteArray(Charsets.UTF_8)
    }
}

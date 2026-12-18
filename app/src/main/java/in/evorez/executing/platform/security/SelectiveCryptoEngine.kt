package `in`.evorez.executing.platform.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Internal rollout gate for selective encryption.
 *
 * CRITICAL (P0-F): Remains disabled (`false`) until portable encrypted backup & recovery
 * support is implemented and verified in P0-G so live user records are never locked behind
 * a device-bound key before cross-device recovery exists.
 */
object SelectiveEncryptionConfig {
    const val ENABLE_SELECTIVE_ENCRYPTION: Boolean = false
    const val FORMAT_VERSION: Int = 1
    const val KEY_ALIAS_V1: String = "in.evorez.executing.selective_data_key.v1"
}

data class SelectiveCryptoContext(
    val table: String,
    val field: String,
    val recordKey: String = ""
) {
    fun toAadBytes(version: Int = SelectiveEncryptionConfig.FORMAT_VERSION): ByteArray {
        val base = "in.evorez.executing|enc|v$version|$table|$field"
        return if (recordKey.isNotEmpty()) {
            "$base|$recordKey".toByteArray(Charsets.UTF_8)
        } else {
            base.toByteArray(Charsets.UTF_8)
        }
    }
}

enum class DecryptFailureReason {
    MISSING_KEY,
    AUTH_OR_CORRUPT_CIPHERTEXT,
    UNSUPPORTED_VERSION,
    INVALID_FORMAT
}

sealed interface DecryptResult {
    data class Plaintext(
        val value: String,
        val wasEncrypted: Boolean
    ) : DecryptResult

    data class Failed(
        val reason: DecryptFailureReason,
        val rawPayload: String,
        val cause: Throwable? = null
    ) : DecryptResult
}

class MissingSelectiveKeyException(
    message: String = "Selective encryption key is missing from Android Keystore; refusing to regenerate over encrypted data."
) : IllegalStateException(message)

interface SelectiveMasterKeyProvider {
    val usesPlatformGeneratedIv: Boolean
    fun hasKey(): Boolean
    fun getExistingKeyOrNull(): SecretKey?

    /**
     * Returns the existing key, or creates one ONLY when [hasExistingEncryptedData] is false.
     * Never automatically regenerates a missing key over encrypted user records.
     */
    @Throws(MissingSelectiveKeyException::class)
    fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey
}

object AndroidKeyStoreMasterKeyProvider : SelectiveMasterKeyProvider {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_SIZE_BITS = 256

    override val usesPlatformGeneratedIv: Boolean = true

    override fun hasKey(): Boolean {
        return runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.containsAlias(SelectiveEncryptionConfig.KEY_ALIAS_V1)
        }.getOrDefault(false)
    }

    override fun getExistingKeyOrNull(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (!ks.containsAlias(SelectiveEncryptionConfig.KEY_ALIAS_V1)) return null
        return ks.getKey(SelectiveEncryptionConfig.KEY_ALIAS_V1, null) as? SecretKey
    }

    @Synchronized
    override fun getOrCreateKey(hasExistingEncryptedData: Boolean): SecretKey {
        val existing = getExistingKeyOrNull()
        if (existing != null) return existing
        if (hasExistingEncryptedData) {
            throw MissingSelectiveKeyException()
        }
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            SelectiveEncryptionConfig.KEY_ALIAS_V1,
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

/**
 * Versioned AES-256-GCM authenticated encryption engine with unique IVs and context-bound AAD.
 *
 * Envelope format: `execenc:v1:<base64UrlNoPad(iv)>:<base64UrlNoPad(ciphertextWith128BitGcmTag)>`
 */
class SelectiveCryptoEngine(
    private val keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider,
    private val secureRandom: SecureRandom = SecureRandom()
) {

    companion object {
        const val ENVELOPE_PREFIX_ANY = "execenc:v"
        const val ENVELOPE_PREFIX_V1 = "execenc:v1:"
        const val ESCAPED_PLAINTEXT_PREFIX = "execplain:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val GCM_IV_LENGTH_BYTES = 12
        private val ENVELOPE_STRUCTURE_REGEX = Regex("^execenc:v\\d+:[A-Za-z0-9_-]+:[A-Za-z0-9_-]+$")

        fun isEncryptedPayload(value: String?): Boolean {
            return value != null && value.startsWith(ENVELOPE_PREFIX_ANY)
        }

        fun looksLikeEnvelopeStructure(value: String?): Boolean {
            return value != null && ENVELOPE_STRUCTURE_REGEX.matches(value)
        }
    }

    private val urlEncoder: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
    private val urlDecoder: Base64.Decoder = Base64.getUrlDecoder()

    fun hasMasterKey(): Boolean = keyProvider.hasKey()

    fun encryptUserPlaintext(
        plaintext: String,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean = false
    ): String {
        val payload = if (
            plaintext.startsWith(ENVELOPE_PREFIX_ANY) ||
            plaintext.startsWith(ESCAPED_PLAINTEXT_PREFIX)
        ) {
            ESCAPED_PLAINTEXT_PREFIX + plaintext
        } else {
            plaintext
        }
        return encryptRaw(payload, context, hasExistingEncryptedData)
    }

    fun encrypt(
        plaintext: String,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean = false
    ): String {
        // Never double-encrypt an already-enveloped payload.
        if (isEncryptedPayload(plaintext)) return plaintext
        return encryptRaw(plaintext, context, hasExistingEncryptedData)
    }

    private fun encryptRaw(
        plaintext: String,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean = false
    ): String {
        val key = keyProvider.getOrCreateKey(hasExistingEncryptedData = hasExistingEncryptedData)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv: ByteArray
        if (keyProvider.usesPlatformGeneratedIv) {
            cipher.init(Cipher.ENCRYPT_MODE, key)
            iv = cipher.iv
                ?: throw IllegalStateException("Platform Keystore cipher did not generate an IV.")
        } else {
            iv = ByteArray(GCM_IV_LENGTH_BYTES)
            secureRandom.nextBytes(iv)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        }
        require(iv.size == GCM_IV_LENGTH_BYTES) { "Unexpected GCM IV length: ${iv.size}" }

        cipher.updateAAD(context.toAadBytes(SelectiveEncryptionConfig.FORMAT_VERSION))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        return buildString(ENVELOPE_PREFIX_V1.length + 24 + ciphertext.size * 2) {
            append(ENVELOPE_PREFIX_V1)
            append(urlEncoder.encodeToString(iv))
            append(':')
            append(urlEncoder.encodeToString(ciphertext))
        }
    }

    fun decrypt(
        payload: String,
        context: SelectiveCryptoContext
    ): DecryptResult {
        if (!isEncryptedPayload(payload)) {
            return DecryptResult.Plaintext(value = payload, wasEncrypted = false)
        }
        if (!payload.startsWith(ENVELOPE_PREFIX_V1)) {
            return DecryptResult.Failed(
                reason = DecryptFailureReason.UNSUPPORTED_VERSION,
                rawPayload = payload
            )
        }

        val remainder = payload.substring(ENVELOPE_PREFIX_V1.length)
        val sepIndex = remainder.indexOf(':')
        if (sepIndex <= 0 || sepIndex >= remainder.length - 1 || remainder.indexOf(':', sepIndex + 1) != -1) {
            return DecryptResult.Failed(
                reason = DecryptFailureReason.INVALID_FORMAT,
                rawPayload = payload
            )
        }

        val ivBytes = runCatching { urlDecoder.decode(remainder.substring(0, sepIndex)) }.getOrNull()
        val cipherBytes = runCatching { urlDecoder.decode(remainder.substring(sepIndex + 1)) }.getOrNull()
        if (ivBytes == null || cipherBytes == null ||
            ivBytes.size != GCM_IV_LENGTH_BYTES ||
            cipherBytes.size <= GCM_TAG_LENGTH_BITS / 8
        ) {
            return DecryptResult.Failed(
                reason = DecryptFailureReason.INVALID_FORMAT,
                rawPayload = payload
            )
        }

        val key = runCatching { keyProvider.getExistingKeyOrNull() }.getOrElse { err ->
            return DecryptResult.Failed(
                reason = DecryptFailureReason.MISSING_KEY,
                rawPayload = payload,
                cause = err
            )
        } ?: return DecryptResult.Failed(
            reason = DecryptFailureReason.MISSING_KEY,
            rawPayload = payload
        )

        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, ivBytes))
            cipher.updateAAD(context.toAadBytes(SelectiveEncryptionConfig.FORMAT_VERSION))
            val plainBytes = cipher.doFinal(cipherBytes)
            val plainText = String(plainBytes, Charsets.UTF_8)
            val unescaped = if (plainText.startsWith(ESCAPED_PLAINTEXT_PREFIX)) {
                plainText.substring(ESCAPED_PLAINTEXT_PREFIX.length)
            } else {
                plainText
            }
            DecryptResult.Plaintext(
                value = unescaped,
                wasEncrypted = true
            )
        } catch (badTag: AEADBadTagException) {
            DecryptResult.Failed(
                reason = DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT,
                rawPayload = payload,
                cause = badTag
            )
        } catch (t: Throwable) {
            DecryptResult.Failed(
                reason = DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT,
                rawPayload = payload,
                cause = t
            )
        }
    }
}

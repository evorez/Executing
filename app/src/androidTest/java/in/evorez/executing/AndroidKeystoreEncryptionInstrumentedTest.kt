package `in`.evorez.executing

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import `in`.evorez.executing.platform.security.DecryptFailureReason
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.MissingSelectiveKeyException
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import java.util.Base64

/**
 * Real Android Keystore instrumented verification tests.
 * Must be executed on an Android device or emulator (`connectedDebugAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
class AndroidKeystoreEncryptionInstrumentedTest {

    @After
    fun cleanUpKeystoreAlias() {
        runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(SelectiveEncryptionConfig.KEY_ALIAS_V1)) {
                ks.deleteEntry(SelectiveEncryptionConfig.KEY_ALIAS_V1)
            }
        }
    }

    @Test
    fun androidKeystoreAes256GcmRoundtripUniqueIvsAndTamperRejection() {
        cleanUpKeystoreAlias()
        val engine = SelectiveCryptoEngine(keyProvider = AndroidKeyStoreMasterKeyProvider)
        val ctx = SelectiveFieldProtector.CTX_JOURNAL_CONTENT
        val sample = "Keystore test: صباح الخير · ध्यान · 日本語 · 🔐"

        val enc1 = engine.encrypt(sample, ctx, hasExistingEncryptedData = false)
        val enc2 = engine.encrypt(sample, ctx, hasExistingEncryptedData = true)

        assertThat(enc1).startsWith(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1)
        assertThat(enc1).isNotEqualTo(enc2)

        assertThat(engine.decrypt(enc1, ctx))
            .isEqualTo(DecryptResult.Plaintext(sample, wasEncrypted = true))
        assertThat(engine.decrypt(enc2, ctx))
            .isEqualTo(DecryptResult.Plaintext(sample, wasEncrypted = true))

        // Tamper with authenticated ciphertext -> AEADBadTagException
        val parts = enc1.removePrefix(SelectiveCryptoEngine.ENVELOPE_PREFIX_V1).split(':')
        val bytes = Base64.getUrlDecoder().decode(parts[1])
        bytes[0] = (bytes[0].toInt() xor 0x01).toByte()
        val tampered = SelectiveCryptoEngine.ENVELOPE_PREFIX_V1 +
            parts[0] + ":" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        val tamperedRes = engine.decrypt(tampered, ctx)
        assertThat(tamperedRes).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((tamperedRes as DecryptResult.Failed).reason)
            .isEqualTo(DecryptFailureReason.AUTH_OR_CORRUPT_CIPHERTEXT)

        // Deleting key prevents regeneration over encrypted data
        cleanUpKeystoreAlias()
        val missingRes = engine.decrypt(enc1, ctx)
        assertThat(missingRes).isInstanceOf(DecryptResult.Failed::class.java)
        assertThat((missingRes as DecryptResult.Failed).reason)
            .isEqualTo(DecryptFailureReason.MISSING_KEY)

        var threw = false
        try {
            AndroidKeyStoreMasterKeyProvider.getOrCreateKey(hasExistingEncryptedData = true)
        } catch (_: MissingSelectiveKeyException) {
            threw = true
        }
        assertThat(threw).isTrue()
        assertThat(AndroidKeyStoreMasterKeyProvider.hasKey()).isFalse()
    }
}

package Com.Evorez.executing.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH = 256
    private const val SALT_BYTES = 16

    fun isValidPin(pin: String): Boolean = pin.length == 4 && pin.all(Char::isDigit)

    fun newCredentials(pin: String): Pair<String, String> {
        require(isValidPin(pin)) { "PIN must contain exactly four digits." }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        return encode(salt) to hash(pin, salt)
    }

    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (!isValidPin(pin) || salt.isBlank() || expectedHash.isBlank()) return false
        return runCatching {
            val actual = hash(pin, decode(salt)).toByteArray(Charsets.UTF_8)
            val expected = expectedHash.toByteArray(Charsets.UTF_8)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return encode(factory.generateSecret(spec).encoded).also { spec.clearPassword() }
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)
}

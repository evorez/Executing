package `in`.evorez.executing

import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.backup.PasswordStrengthTier
import `in`.evorez.executing.data.backup.PortableEncryptedBackupEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Owner rule, 2026-12-24: a backup password may be anything non-empty. Every password gets a
 * strength warning, none of them get a wall. This file is the proof, and it is deliberately blunt —
 * the round-trip test actually encrypts with the password `1` and decrypts it again, because "the
 * button was enabled" is not the same as "the file opens".
 */
class PasswordFreedomTest {

    // JVM-minimum KDF work keeps the round trip fast while staying inside the engine's allowed range.
    private val iterations = PortableEncryptedBackupEngine.MIN_PBKDF2_ITERATIONS

    @Test
    fun `only the empty password is refused`() {
        assertFalse(PasswordStrengthAdvisor.acceptsForBackup(CharArray(0)))
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("1".toCharArray()))
    }

    @Test
    fun `weak passwords the owner named are accepted`() {
        // the two examples written into the roadmap row
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("12345".toCharArray()))
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("abcd".toCharArray()))
    }

    @Test
    fun `a short password is weak but never blocked`() {
        val assessment = PasswordStrengthAdvisor.evaluate("abcd".toCharArray())
        assertEquals(PasswordStrengthTier.WEAK, assessment.tier)
        assertTrue("a short password must still be allowed through", assessment.meetsMinimum)
        assertTrue(assessment.guidance.contains("accepted"))
    }

    @Test
    fun `one character is enough to be accepted`() {
        val assessment = PasswordStrengthAdvisor.evaluate("x".toCharArray())
        assertTrue(assessment.meetsMinimum)
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("x".toCharArray()))
    }

    @Test
    fun `unicode and emoji passwords are accepted, not silently stripped`() {
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("पासवर्ड".toCharArray()))
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup("\uD83D\uDD10\uD83D\uDD11".toCharArray()))
    }

    @Test
    fun `a space is non-empty and is therefore accepted`() {
        // deliberate: the rule is "non-empty", so the app must not invent a trimming rule of its own
        assertTrue(PasswordStrengthAdvisor.acceptsForBackup(" ".toCharArray()))
    }

    @Test
    fun `the engine really encrypts and decrypts with a one character password`() {
        val password = "1".toCharArray()
        val payload = """{"format":"EXECUTING","note":"one character"}"""
        val envelope = PortableEncryptedBackupEngine.encrypt(
            plaintextJson = payload,
            passwordChars = password,
            iterations = iterations
        )
        val opened = PortableEncryptedBackupEngine.decrypt(envelope, "1".toCharArray())
        assertTrue("decrypt failed: ${opened.exceptionOrNull()?.message}", opened.isSuccess)
        assertEquals(payload, opened.getOrThrow().plaintextJson)
    }

    @Test
    fun `an empty password is refused by the engine itself`() {
        val failed = runCatching {
            PortableEncryptedBackupEngine.encrypt(
                plaintextJson = "{}",
                passwordChars = CharArray(0),
                iterations = iterations
            )
        }
        assertTrue(failed.isFailure)
    }
}

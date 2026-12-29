package `in`.evorez.executing

import `in`.evorez.executing.data.cloud.GoogleAuthConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Separate OAuth configuration per build variant.
 *
 * The precedence rule is the whole feature: a variant's `GOOGLE_WEB_CLIENT_ID` wins, and an empty
 * one falls back to the packaged string exactly as before. `isValidWebClientId` is the gate that
 * turns a placeholder into the "not configured" diagnostic instead of a silent sign-in failure, so
 * every placeholder shape it must refuse is pinned here.
 *
 * Written, not run: this workspace has no JDK.
 */
class GoogleAuthClientIdTest {

    @Test
    fun `variant value wins over the packaged one`() {
        assertEquals(
            "999-variant.apps.googleusercontent.com",
            GoogleAuthConfig.resolveWebClientId(
                "999-variant.apps.googleusercontent.com",
                "123-packaged.apps.googleusercontent.com"
            )
        )
    }

    @Test
    fun `blank variant falls back to the packaged value`() {
        assertEquals(
            "123-packaged.apps.googleusercontent.com",
            GoogleAuthConfig.resolveWebClientId("", "123-packaged.apps.googleusercontent.com")
        )
    }

    @Test
    fun `missing variant falls back to the packaged value`() {
        assertEquals(
            "123-packaged.apps.googleusercontent.com",
            GoogleAuthConfig.resolveWebClientId(null, "123-packaged.apps.googleusercontent.com")
        )
    }

    @Test
    fun `whitespace is not an id`() {
        assertEquals("", GoogleAuthConfig.resolveWebClientId("   ", null))
    }

    @Test
    fun `both empty is empty, never null`() {
        assertEquals("", GoogleAuthConfig.resolveWebClientId(null, null))
    }

    @Test
    fun `surrounding whitespace is trimmed from both sources`() {
        assertEquals(
            "999-variant.apps.googleusercontent.com",
            GoogleAuthConfig.resolveWebClientId(" 999-variant.apps.googleusercontent.com ", null)
        )
        assertEquals(
            "123-packaged.apps.googleusercontent.com",
            GoogleAuthConfig.resolveWebClientId(null, " 123-packaged.apps.googleusercontent.com ")
        )
    }

    @Test
    fun `a real client id is accepted`() {
        assertTrue(GoogleAuthConfig.isValidWebClientId("1234567890-abcdefghijklmnop.apps.googleusercontent.com"))
    }

    @Test
    fun `empty and null are refused`() {
        assertFalse(GoogleAuthConfig.isValidWebClientId(null))
        assertFalse(GoogleAuthConfig.isValidWebClientId(""))
        assertFalse(GoogleAuthConfig.isValidWebClientId("   "))
    }

    @Test
    fun `placeholders are refused, not sent to Google`() {
        assertFalse(GoogleAuthConfig.isValidWebClientId("YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"))
        assertFalse(GoogleAuthConfig.isValidWebClientId("REPLACE_ME.apps.googleusercontent.com"))
        assertFalse(GoogleAuthConfig.isValidWebClientId("123456789012-example.apps.googleusercontent.com"))
    }

    @Test
    fun `wrong suffix is refused`() {
        assertFalse(GoogleAuthConfig.isValidWebClientId("1234567890-abcdef.apps.googleusercontent.co"))
        assertFalse(GoogleAuthConfig.isValidWebClientId("1234567890-abcdef"))
    }

    @Test
    fun `an id that is only the suffix is refused`() {
        assertFalse(GoogleAuthConfig.isValidWebClientId(".apps.googleusercontent.com"))
    }
}

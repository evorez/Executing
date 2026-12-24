package `in`.evorez.executing.auth

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Sprint 1 — stable account identity.
 *
 * Ownership must key on the Google "sub" claim, never on a display name or an e-mail string.
 * These tests pin the parser's behaviour, including the fail-closed cases.
 */
class GoogleIdTokenClaimsTest {

    private fun token(payloadJson: String, signature: String = "sig"): String {
        val header = """{"alg":"RS256","kid":"k1"}"""
        return base64Url(header) + "." + base64Url(payloadJson) + "." + signature
    }

    private fun base64Url(value: String): String =
        java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(Charsets.UTF_8))

    @Test
    fun `parses the stable subject and profile hints`() {
        val identity = GoogleIdTokenClaims.parseIdentity(
            token(
                """{"sub":"105292453563874058472","email":"owner@evorez.in","email_verified":"true","name":"Owner","picture":"https://example.com/p.png"}"""
            )
        )

        assertThat(identity).isNotNull()
        requireNotNull(identity)
        assertThat(identity.accountId).isEqualTo("105292453563874058472")
        assertThat(identity.email).isEqualTo("owner@evorez.in")
        assertThat(identity.displayName).isEqualTo("Owner")
        assertThat(identity.avatarUrl).isEqualTo("https://example.com/p.png")
    }

    @Test
    fun `missing subject is rejected because ownership would be undefined`() {
        val identity = GoogleIdTokenClaims.parseIdentity(
            token("""{"email":"someone@example.com","name":"Someone"}""")
        )
        assertThat(identity).isNull()
    }

    @Test
    fun `an unverified email claim is rejected`() {
        val identity = GoogleIdTokenClaims.parseIdentity(
            token("""{"sub":"abc","email":"x@example.com","email_verified":"false"}""")
        )
        assertThat(identity).isNull()
    }

    @Test
    fun `malformed tokens fail closed`() {
        assertThat(GoogleIdTokenClaims.parseIdentity("not-a-jwt")).isNull()
        assertThat(GoogleIdTokenClaims.parseIdentity("a.b")).isNull()
        assertThat(GoogleIdTokenClaims.parseIdentity("")).isNull()
        assertThat(GoogleIdTokenClaims.parseIdentity("a.!!!.c")).isNull()
    }

    @Test
    fun `padded and unpadded payload segments both decode`() {
        val payload = """{"sub":"abc","email":"x@example.com"}"""
        val padded = java.util.Base64.getUrlEncoder().encodeToString(payload.toByteArray(Charsets.UTF_8))
        val identity = GoogleIdTokenClaims.parseIdentity("h.$padded.s")
        assertThat(identity?.accountId).isEqualTo("abc")
    }
}

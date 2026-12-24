package `in`.evorez.executing.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Minimal, dependency-free reader for the claims of a Google ID token.
 *
 * The app never trusts the token for authorisation decisions beyond establishing *which*
 * account is present; it is passed straight from Google Play services through Credential
 * Manager inside the app process. The signature is verified by Google Play services before
 * the credential is handed to us, and the token is never persisted.
 */
object GoogleIdTokenClaims {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Returns the parsed identity, or null when the token is malformed. */
    fun parseIdentity(idToken: String): AccountIdentity? {
        val payload = decodePayload(idToken) ?: return null
        val root = runCatching { json.parseToJsonElement(payload).jsonObject }.getOrNull() ?: return null
        val subject = root["sub"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val email = root["email"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val name = root["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: root["given_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val picture = root["picture"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val emailVerified = root["email_verified"]?.jsonPrimitive?.contentOrNull
        if (emailVerified != null && emailVerified.equals("false", ignoreCase = true)) {
            return null
        }
        return AccountIdentity(
            accountId = subject,
            email = email,
            displayName = name,
            avatarUrl = picture
        )
    }

    /** Decoded, still-unparsed JWT payload segment. Exposed for unit tests. */
    fun decodePayload(idToken: String): String? {
        val segments = idToken.split('.')
        if (segments.size < 2) return null
        val bytes = decodeBase64Url(segments[1]) ?: return null
        if (bytes.isEmpty()) return null
        return runCatching { String(bytes, Charsets.UTF_8) }.getOrNull()
    }

    private fun decodeBase64Url(value: String): ByteArray? {
        if (value.isBlank()) return null
        val normalised = value.replace('-', '+').replace('_', '/')
        val padding = when (normalised.length % 4) {
            2 -> "=="
            3 -> "="
            0 -> ""
            else -> return null
        }
        return runCatching {
            java.util.Base64.getDecoder().decode(normalised + padding)
        }.getOrNull()
    }
}

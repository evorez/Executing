package `in`.evorez.executing.data.cloud

import android.content.Context
import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.R
import java.security.MessageDigest

object GoogleAuthConfig {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val WEB_CLIENT_ID_SUFFIX = ".apps.googleusercontent.com"

    fun isDevUnconfiguredBypassAllowed(): Boolean = BuildConfig.DEBUG

    fun webClientId(context: Context): String =
        runCatching { context.getString(R.string.executing_google_web_client_id).trim() }.getOrDefault("")

    fun isConfigured(context: Context): Boolean = isValidWebClientId(webClientId(context))

    fun isValidWebClientId(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        if (trimmed.contains("YOUR_", ignoreCase = true) ||
            trimmed.contains("REPLACE", ignoreCase = true) ||
            trimmed.contains("EXAMPLE", ignoreCase = true) ||
            trimmed.startsWith("123456789012-")
        ) {
            return false
        }
        return trimmed.endsWith(WEB_CLIENT_ID_SUFFIX) && trimmed.length > WEB_CLIENT_ID_SUFFIX.length + 6
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

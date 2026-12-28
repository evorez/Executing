package `in`.evorez.executing.data.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.R
import java.security.MessageDigest

enum class PlayServicesStatus(val label: String) {
    AVAILABLE("Available"),
    UPDATE_REQUIRED("Update required"),
    UNAVAILABLE("Unavailable")
}

enum class AuthDiagnosticCode(val code: String, val summary: String) {
    OK("AUTH_OK", "Authentication succeeded"),
    NOT_CONFIGURED("OAUTH_NOT_CONFIGURED", "OAuth Web Client ID is missing or invalid"),
    PLAY_SERVICES_UNAVAILABLE("GMS_UNAVAILABLE", "Google Play Services is missing or disabled"),
    PLAY_SERVICES_UPDATE_REQUIRED("GMS_UPDATE_REQUIRED", "Google Play Services requires an update"),
    INVALID_ACTIVITY_CONTEXT("INVALID_ACTIVITY", "Active screen window required for sign-in prompt"),
    USER_CANCELLED("USER_CANCELLED", "Sign-in prompt dismissed or cancelled before token issuance"),
    GMS_CONFIGURATION_OR_SHA_MISMATCH("GMS_CONFIG_OR_TEST_USER", "Credential Manager aborted after chooser (check package/SHA-1 registration or OAuth test users)"),
    GMS_RATE_LIMITED_OR_COOLDOWN("GMS_COOLDOWN", "Sign-in prompt temporarily rate-limited by Google Play Services"),
    NO_ACCOUNTS_AVAILABLE("NO_GOOGLE_ACCOUNT", "No eligible Google account available on device"),
    PROVIDER_UNAVAILABLE("PROVIDER_UNAVAILABLE", "Credential Manager provider unavailable on device"),
    NETWORK_ERROR("NETWORK_ERROR", "Network connection error during authentication"),
    INTERRUPTED("INTERRUPTED", "Authentication flow interrupted"),
    TOKEN_PARSE_FAILED("TOKEN_PARSE_FAILED", "Google ID token payload could not be parsed"),
    UNKNOWN_ERROR("UNKNOWN_ERROR", "Unexpected authentication failure")
}

data class AuthDiagnosticSnapshot(
    val code: AuthDiagnosticCode,
    val detail: String,
    val packageName: String = BuildConfig.APPLICATION_ID,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val playServicesStatus: PlayServicesStatus = PlayServicesStatus.AVAILABLE,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    /**
     * Strictly non-PII diagnostic summary safe for support copy/paste.
     * Never contains email addresses, display names, tokens, or account keys.
     */
    fun toCopyableNonPiiSummary(): String = buildString {
        appendLine("EXECUTING Sign-In Diagnostics (No PII)")
        appendLine("Code: ${code.code}")
        appendLine("Package: $packageName")
        appendLine("Version: $appVersion")
        appendLine("Play Services: ${playServicesStatus.label}")
        appendLine("Detail: $detail")
    }.trim()
}

interface PlayServicesAvailabilityChecker {
    fun check(context: Context): PlayServicesStatus
}

object AndroidPlayServicesAvailabilityChecker : PlayServicesAvailabilityChecker {
    override fun check(context: Context): PlayServicesStatus {
        val code = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context.applicationContext)
        }.getOrDefault(ConnectionResult.SERVICE_INVALID)
        return when (code) {
            ConnectionResult.SUCCESS -> PlayServicesStatus.AVAILABLE
            ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> PlayServicesStatus.UPDATE_REQUIRED
            else -> PlayServicesStatus.UNAVAILABLE
        }
    }
}

tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

object GoogleAuthConfig {
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val WEB_CLIENT_ID_SUFFIX = ".apps.googleusercontent.com"

    fun isDevUnconfiguredBypassAllowed(): Boolean = BuildConfig.DEBUG

    fun activePackageId(): String = BuildConfig.APPLICATION_ID

    /**
     * The Web Client ID this build should use.
     *
     * A variant can carry its own id through `buildConfigField GOOGLE_WEB_CLIENT_ID`
     * (`-PexecutingWebClientIdDev=...` for debug/qa); when that is blank the packaged
     * `executing_google_web_client_id` string wins, which is what every build did before the
     * property existed. Kept as a pure function so the precedence is testable without a Context.
     */
    fun resolveWebClientId(buildValue: String?, packagedValue: String?): String {
        val fromBuild = buildValue?.trim().orEmpty()
        if (fromBuild.isNotEmpty()) return fromBuild
        return packagedValue?.trim().orEmpty()
    }

    fun webClientId(context: Context): String = resolveWebClientId(
        BuildConfig.GOOGLE_WEB_CLIENT_ID,
        runCatching { context.getString(R.string.executing_google_web_client_id) }.getOrNull()
    )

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

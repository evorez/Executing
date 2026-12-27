package `in`.evorez.executing.data.cloud

import android.content.ActivityNotFoundException
import android.content.Context
import android.os.TransactionTooLargeException
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import `in`.evorez.executing.domain.model.GoogleAccountProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.security.SecureRandom

sealed class GoogleSignInOutcome {
    data class Success(val profile: GoogleAccountProfile) : GoogleSignInOutcome()
    data object Cancelled : GoogleSignInOutcome()
    data class NoAccountsAvailable(
        val message: String,
        val diagnosticCode: AuthDiagnosticCode? = null
    ) : GoogleSignInOutcome()
    data class NotConfigured(val message: String) : GoogleSignInOutcome()
    data class ProviderUnavailable(
        val message: String,
        val diagnosticCode: AuthDiagnosticCode? = null
    ) : GoogleSignInOutcome()
    data class Failed(
        val message: String,
        val isRetryable: Boolean = true,
        val diagnosticCode: AuthDiagnosticCode? = null
    ) : GoogleSignInOutcome()
}

interface GoogleAuthClient {
    fun isConfigured(context: Context): Boolean
    suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome
    suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome
    suspend fun signOut(context: Context)
    fun lastDiagnostic(): AuthDiagnosticSnapshot? = null
}

object GoogleIdJwtDecoder {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Decodes public profile claims (`sub`, `email`, `name`, `given_name`, `picture`) locally
     * from a Google ID token JWT payload. Never logs or persists the token itself.
     */
    fun extractProfile(
        idToken: String,
        fallbackId: String,
        fallbackDisplayName: String?,
        fallbackGivenName: String?,
        fallbackPictureUrl: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): GoogleAccountProfile? {
        val claims = decodeJwtPayload(idToken)
        val sub = claims?.get("sub")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val email = claims?.get("email")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            .ifBlank { fallbackId.trim() }
        if (email.isBlank() && sub.isBlank()) return null

        val stableSubject = sub.ifBlank { email.lowercase() }
        val accountKey = GoogleAuthConfig.sha256Hex("google_sub:$stableSubject")
        val displayName = claims?.get("name")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            .ifBlank { fallbackDisplayName.orEmpty().trim() }
        val givenName = claims?.get("given_name")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            .ifBlank { fallbackGivenName.orEmpty().trim() }
        val pictureUrl = claims?.get("picture")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            .ifBlank { fallbackPictureUrl.orEmpty().trim() }

        return GoogleAccountProfile(
            accountKey = accountKey,
            email = email,
            displayName = displayName,
            givenName = givenName,
            photoUrl = pictureUrl,
            cachedPhotoPath = "",
            signedInAtMillis = nowMillis
        )
    }

    private fun decodeJwtPayload(jwt: String): JsonObject? {
        val parts = jwt.split('.')
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            json.parseToJsonElement(String(payloadBytes, Charsets.UTF_8)) as? JsonObject
        }.getOrNull()
    }
}

/**
 * Classifies Credential Manager cancellation vs GMS-wrapped configuration/cooldown/network
 * failures without leaking PII. Pure helper for direct unit testing.
 */
internal object GoogleCredentialErrorClassifier {
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val jwtRegex = Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)?")

    fun sanitizeNonPiiDetail(rawMessage: String?, maxLength: Int = 160): String {
        val cleaned = rawMessage.orEmpty()
            .replace(emailRegex, "<redacted>")
            .replace(jwtRegex, "<token>")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return ""
        return if (cleaned.length <= maxLength) cleaned else cleaned.take(maxLength - 3) + "..."
    }

    fun classifyCancellation(rawType: String?, rawMessage: String?): GoogleSignInOutcome {
        val msg = rawMessage.orEmpty().trim()
        val lower = "${rawType.orEmpty()} $msg".lowercase()

        val isBlockedCooldown = lower.contains("cooldown") ||
            lower.contains("too many") ||
            lower.contains("temporarily blocked") ||
            lower.contains("backoff") ||
            lower.contains("28432") ||
            (lower.contains("28436") && (lower.contains("blocked") || lower.contains("cancel")))

        if (isBlockedCooldown) {
            return GoogleSignInOutcome.Failed(
                message = "Google Sign-In prompt was temporarily rate-limited by Play Services. Please wait a moment and tap Sign in with Google again.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.GMS_RATE_LIMITED_OR_COOLDOWN
            )
        }

        val isTechnicalFailure = lower.contains("28444") ||
            lower.contains("28436") ||
            lower.contains("10:") ||
            lower.contains("developer_error") ||
            lower.contains("developer console") ||
            lower.contains("sha") ||
            lower.contains("signature") ||
            lower.contains("mismatch") ||
            lower.contains("reauth") ||
            lower.contains("cannot find") ||
            lower.contains("client id") ||
            lower.contains("not configured") ||
            lower.contains("access_denied") ||
            lower.contains("unverified") ||
            lower.contains("test user") ||
            lower.contains("internal error") ||
            lower.contains("8:")

        if (isTechnicalFailure) {
            return GoogleSignInOutcome.Failed(
                message = "Google Sign-In could not verify this app configuration or account access. Check Play Services and Google Cloud OAuth SHA-1 / Test Users for ${GoogleAuthConfig.activePackageId()}.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH
            )
        }

        if (lower.contains("network") || lower.contains("timeout") || lower.contains("7:")) {
            return GoogleSignInOutcome.Failed(
                message = "Network connection required to complete Google Sign-In.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.NETWORK_ERROR
            )
        }

        if (lower.contains("play services") || lower.contains("service_missing") || lower.contains("service_version") || lower.contains("service_disabled")) {
            return GoogleSignInOutcome.ProviderUnavailable(
                message = "Google Play Services needs to be installed or updated to complete Google Sign-In.",
                diagnosticCode = AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED
            )
        }

        return GoogleSignInOutcome.Cancelled
    }

    fun classifyGenericCredentialException(rawType: String?, rawMessage: String?): GoogleSignInOutcome {
        val typeAndMsg = "${rawType.orEmpty()} ${rawMessage.orEmpty()}".lowercase()
        return when {
            typeAndMsg.contains("network") || typeAndMsg.contains("timeout") || typeAndMsg.contains("7:") ->
                GoogleSignInOutcome.Failed(
                    message = "Network connection required to complete Google Sign-In.",
                    isRetryable = true,
                    diagnosticCode = AuthDiagnosticCode.NETWORK_ERROR
                )
            typeAndMsg.contains("play services") || typeAndMsg.contains("service_missing") ||
                typeAndMsg.contains("service_version") || typeAndMsg.contains("service_disabled") ->
                GoogleSignInOutcome.ProviderUnavailable(
                    message = "Google Play Services needs to be updated to complete Google Sign-In.",
                    diagnosticCode = AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED
                )
            typeAndMsg.contains("28444") || typeAndMsg.contains("28436") || typeAndMsg.contains("10:") ||
                typeAndMsg.contains("developer") || typeAndMsg.contains("sha") || typeAndMsg.contains("mismatch") ->
                GoogleSignInOutcome.Failed(
                    message = "Google Sign-In could not verify this build's OAuth configuration (${GoogleAuthConfig.activePackageId()}).",
                    isRetryable = true,
                    diagnosticCode = AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH
                )
            else ->
                GoogleSignInOutcome.Failed(
                    message = "Google Sign-In could not be completed. Please try again.",
                    isRetryable = true,
                    diagnosticCode = AuthDiagnosticCode.UNKNOWN_ERROR
                )
        }
    }
}

class AndroidGoogleAuthClient(
    private val playServicesChecker: PlayServicesAvailabilityChecker = AndroidPlayServicesAvailabilityChecker
) : GoogleAuthClient {

    @Volatile
    private var latestDiagnostic: AuthDiagnosticSnapshot? = null

    override fun isConfigured(context: Context): Boolean = GoogleAuthConfig.isConfigured(context)

    override fun lastDiagnostic(): AuthDiagnosticSnapshot? = latestDiagnostic

    override suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome {
        val preflight = runPreflightChecks(activityContext)
        if (preflight != null) return preflight

        val webClientId = GoogleAuthConfig.webClientId(activityContext)
        val uiContext = activityContext.findActivityOrNull() ?: activityContext
        val credentialManager = CredentialManager.create(uiContext)

        // 1. Try previously authorized Google account first (returning-user convenience)
        val authorizedRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .setNonce(generateHashedNonce())
                    .build()
            )
            .build()
        val firstTry = executeCredentialRequest(credentialManager, uiContext, authorizedRequest)
        if (firstTry !is GoogleSignInOutcome.NoAccountsAvailable) {
            return firstTry
        }

        // 2. Fallback to any Google account on device
        val allAccountsRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setNonce(generateHashedNonce())
                    .build()
            )
            .build()
        val secondTry = executeCredentialRequest(credentialManager, uiContext, allAccountsRequest)
        if (secondTry !is GoogleSignInOutcome.NoAccountsAvailable) {
            return secondTry
        }

        // 3. Explicit Sign in with Google bottom sheet button flow
        return signInWithChooser(uiContext)
    }

    override suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome {
        val preflight = runPreflightChecks(activityContext)
        if (preflight != null) return preflight

        val webClientId = GoogleAuthConfig.webClientId(activityContext)
        val uiContext = activityContext.findActivityOrNull() ?: activityContext
        val credentialManager = CredentialManager.create(uiContext)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetSignInWithGoogleOption.Builder(webClientId)
                    .setNonce(generateHashedNonce())
                    .build()
            )
            .build()
        return executeCredentialRequest(credentialManager, uiContext, request)
    }

    override suspend fun signOut(context: Context) {
        runCatching {
            CredentialManager.create(context.applicationContext).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun runPreflightChecks(activityContext: Context): GoogleSignInOutcome? {
        val webClientId = GoogleAuthConfig.webClientId(activityContext)
        if (!GoogleAuthConfig.isValidWebClientId(webClientId)) {
            val ps = playServicesChecker.check(activityContext)
            recordDiagnostic(AuthDiagnosticCode.NOT_CONFIGURED, "Invalid or empty executing_google_web_client_id", ps)
            return GoogleSignInOutcome.NotConfigured(
                "Google Sign-In is not configured for this build yet. See GOOGLE_AUTH_SETUP.md."
            )
        }
        val psStatus = playServicesChecker.check(activityContext)
        when (psStatus) {
            PlayServicesStatus.UNAVAILABLE -> {
                recordDiagnostic(AuthDiagnosticCode.PLAY_SERVICES_UNAVAILABLE, "Google Play Services unavailable/disabled", psStatus)
                return GoogleSignInOutcome.ProviderUnavailable(
                    "Google Play Services is unavailable or disabled on this device. Install or enable Google Play Services to sign in.",
                    diagnosticCode = AuthDiagnosticCode.PLAY_SERVICES_UNAVAILABLE
                )
            }
            PlayServicesStatus.UPDATE_REQUIRED -> {
                recordDiagnostic(AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED, "Google Play Services update required", psStatus)
                return GoogleSignInOutcome.ProviderUnavailable(
                    "Google Play Services needs to be updated before signing in with Google.",
                    diagnosticCode = AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED
                )
            }
            PlayServicesStatus.AVAILABLE -> Unit
        }
        if (activityContext.findActivityOrNull() == null) {
            recordDiagnostic(AuthDiagnosticCode.INVALID_ACTIVITY_CONTEXT, "Context is not an Activity", psStatus)
            return GoogleSignInOutcome.Failed(
                "Unable to open Google Sign-In prompt from this window. Please try again from the active screen.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.INVALID_ACTIVITY_CONTEXT
            )
        }
        return null
    }

    private suspend fun executeCredentialRequest(
        credentialManager: CredentialManager,
        activityContext: Context,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
        val psStatus = playServicesChecker.check(activityContext)
        return try {
            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val profile = GoogleIdJwtDecoder.extractProfile(
                    idToken = googleCred.idToken,
                    fallbackId = googleCred.id,
                    fallbackDisplayName = googleCred.displayName,
                    fallbackGivenName = googleCred.givenName,
                    fallbackPictureUrl = googleCred.profilePictureUri?.toString()
                )
                if (profile != null) {
                    recordDiagnostic(AuthDiagnosticCode.OK, "ID token credential verified locally", psStatus)
                    GoogleSignInOutcome.Success(profile)
                } else {
                    recordDiagnostic(AuthDiagnosticCode.TOKEN_PARSE_FAILED, "JWT missing email/sub claims", psStatus)
                    GoogleSignInOutcome.Failed(
                        "Google returned an incomplete account profile.",
                        diagnosticCode = AuthDiagnosticCode.TOKEN_PARSE_FAILED
                    )
                }
            } else {
                recordDiagnostic(AuthDiagnosticCode.UNKNOWN_ERROR, "Unsupported credential type: ${credential.type}", psStatus)
                GoogleSignInOutcome.Failed(
                    "Unsupported credential type returned by Google Play Services.",
                    diagnosticCode = AuthDiagnosticCode.UNKNOWN_ERROR
                )
            }
        } catch (e: GetCredentialCancellationException) {
            val classified = GoogleCredentialErrorClassifier.classifyCancellation(e.type, e.message)
            val code = when (classified) {
                is GoogleSignInOutcome.Failed -> classified.diagnosticCode ?: AuthDiagnosticCode.USER_CANCELLED
                is GoogleSignInOutcome.ProviderUnavailable -> classified.diagnosticCode ?: AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED
                else -> AuthDiagnosticCode.USER_CANCELLED
            }
            val safeMsg = GoogleCredentialErrorClassifier.sanitizeNonPiiDetail(e.message)
            val detail = if (safeMsg.isNotEmpty()) {
                "GetCredentialCancellationException (${e.type}): $safeMsg"
            } else {
                "GetCredentialCancellationException (${e.type})"
            }
            recordDiagnostic(code, detail, psStatus)
            classified
        } catch (_: NoCredentialException) {
            recordDiagnostic(AuthDiagnosticCode.NO_ACCOUNTS_AVAILABLE, "NoCredentialException", psStatus)
            GoogleSignInOutcome.NoAccountsAvailable(
                "No Google account was available on this device. Add a Google account in device settings and try again.",
                diagnosticCode = AuthDiagnosticCode.NO_ACCOUNTS_AVAILABLE
            )
        } catch (e: GetCredentialProviderConfigurationException) {
            val safeMsg = GoogleCredentialErrorClassifier.sanitizeNonPiiDetail(e.message)
            val detail = if (safeMsg.isNotEmpty()) {
                "ProviderConfigException (${e.type}): $safeMsg"
            } else {
                "ProviderConfigException (${e.type})"
            }
            recordDiagnostic(AuthDiagnosticCode.PROVIDER_UNAVAILABLE, detail, psStatus)
            GoogleSignInOutcome.ProviderUnavailable(
                "Google Credential Manager provider is unavailable on this device. Check Google Play Services.",
                diagnosticCode = AuthDiagnosticCode.PROVIDER_UNAVAILABLE
            )
        } catch (e: GetCredentialUnsupportedException) {
            recordDiagnostic(AuthDiagnosticCode.PROVIDER_UNAVAILABLE, "UnsupportedException (${e.type})", psStatus)
            GoogleSignInOutcome.ProviderUnavailable(
                "Google Sign-In is unavailable on this device. Please install or update Google Play Services.",
                diagnosticCode = AuthDiagnosticCode.PROVIDER_UNAVAILABLE
            )
        } catch (_: GetCredentialInterruptedException) {
            recordDiagnostic(AuthDiagnosticCode.INTERRUPTED, "GetCredentialInterruptedException", psStatus)
            GoogleSignInOutcome.Failed(
                "Google Sign-In was interrupted. Please check your connection and try again.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.INTERRUPTED
            )
        } catch (_: GoogleIdTokenParsingException) {
            recordDiagnostic(AuthDiagnosticCode.TOKEN_PARSE_FAILED, "GoogleIdTokenParsingException", psStatus)
            GoogleSignInOutcome.Failed(
                "Could not parse Google Sign-In response. Please update Google Play Services and try again.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.TOKEN_PARSE_FAILED
            )
        } catch (e: GetCredentialCustomException) {
            val classified = GoogleCredentialErrorClassifier.classifyGenericCredentialException(e.type, e.message)
            val code = (classified as? GoogleSignInOutcome.Failed)?.diagnosticCode ?: AuthDiagnosticCode.UNKNOWN_ERROR
            val safeMsg = GoogleCredentialErrorClassifier.sanitizeNonPiiDetail(e.message)
            val detail = if (safeMsg.isNotEmpty()) {
                "CustomException (${e.type}): $safeMsg"
            } else {
                "CustomException (${e.type})"
            }
            recordDiagnostic(code, detail, psStatus)
            classified
        } catch (e: GetCredentialException) {
            val classified = GoogleCredentialErrorClassifier.classifyGenericCredentialException(e.type, e.message)
            val code = when (classified) {
                is GoogleSignInOutcome.Failed -> classified.diagnosticCode ?: AuthDiagnosticCode.UNKNOWN_ERROR
                is GoogleSignInOutcome.ProviderUnavailable -> classified.diagnosticCode ?: AuthDiagnosticCode.PLAY_SERVICES_UPDATE_REQUIRED
                else -> AuthDiagnosticCode.UNKNOWN_ERROR
            }
            val safeMsg = GoogleCredentialErrorClassifier.sanitizeNonPiiDetail(e.message)
            val detail = if (safeMsg.isNotEmpty()) {
                "GetCredentialException (${e.type}): $safeMsg"
            } else {
                "GetCredentialException (${e.type})"
            }
            recordDiagnostic(code, detail, psStatus)
            classified
        } catch (_: TransactionTooLargeException) {
            // Known Android 14+ Credential Manager bug on GetGoogleIdOption with many accounts -> retry via chooser if needed
            recordDiagnostic(AuthDiagnosticCode.PROVIDER_UNAVAILABLE, "TransactionTooLargeException", psStatus)
            GoogleSignInOutcome.NoAccountsAvailable(
                "Too many accounts for One Tap; switching to Google Account chooser.",
                diagnosticCode = AuthDiagnosticCode.PROVIDER_UNAVAILABLE
            )
        } catch (_: ActivityNotFoundException) {
            recordDiagnostic(AuthDiagnosticCode.PROVIDER_UNAVAILABLE, "ActivityNotFoundException", psStatus)
            GoogleSignInOutcome.ProviderUnavailable(
                "No Google Sign-In handler was found on this device. Please check Google Play Services.",
                diagnosticCode = AuthDiagnosticCode.PROVIDER_UNAVAILABLE
            )
        } catch (_: SecurityException) {
            recordDiagnostic(AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH, "SecurityException", psStatus)
            GoogleSignInOutcome.Failed(
                "Google Sign-In was blocked by system security policy for ${GoogleAuthConfig.activePackageId()}.",
                isRetryable = true,
                diagnosticCode = AuthDiagnosticCode.GMS_CONFIGURATION_OR_SHA_MISMATCH
            )
        } catch (t: Throwable) {
            recordDiagnostic(AuthDiagnosticCode.UNKNOWN_ERROR, t::class.java.simpleName, psStatus)
            GoogleSignInOutcome.Failed(
                "Google Sign-In failed unexpectedly. Please try again.",
                diagnosticCode = AuthDiagnosticCode.UNKNOWN_ERROR
            )
        }
    }

    private fun recordDiagnostic(
        code: AuthDiagnosticCode,
        detail: String,
        playServicesStatus: PlayServicesStatus
    ) {
        latestDiagnostic = AuthDiagnosticSnapshot(
            code = code,
            detail = detail,
            playServicesStatus = playServicesStatus
        )
    }

    private fun generateHashedNonce(): String {
        val raw = ByteArray(24)
        SecureRandom().nextBytes(raw)
        val rawHex = raw.joinToString("") { "%02x".format(it) }
        return GoogleAuthConfig.sha256Hex(rawHex)
    }
}

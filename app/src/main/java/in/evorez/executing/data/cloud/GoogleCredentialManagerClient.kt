package `in`.evorez.executing.data.cloud

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import `in`.evorez.executing.domain.model.GoogleAccountProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.security.SecureRandom

sealed class GoogleSignInOutcome {
    data class Success(val profile: GoogleAccountProfile) : GoogleSignInOutcome()
    data object Cancelled : GoogleSignInOutcome()
    data class NoAccountsAvailable(val message: String) : GoogleSignInOutcome()
    data class NotConfigured(val message: String) : GoogleSignInOutcome()
    data class ProviderUnavailable(val message: String) : GoogleSignInOutcome()
    data class Failed(val message: String, val isRetryable: Boolean = true) : GoogleSignInOutcome()
}

interface GoogleAuthClient {
    fun isConfigured(context: Context): Boolean
    suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome
    suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome
    suspend fun signOut(context: Context)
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

class AndroidGoogleAuthClient : GoogleAuthClient {

    override fun isConfigured(context: Context): Boolean = GoogleAuthConfig.isConfigured(context)

    override suspend fun signInWithAuthorizedFallback(activityContext: Context): GoogleSignInOutcome {
        val webClientId = GoogleAuthConfig.webClientId(activityContext)
        if (!GoogleAuthConfig.isValidWebClientId(webClientId)) {
            return GoogleSignInOutcome.NotConfigured(
                "Google Sign-In is not configured for this build yet. See GOOGLE_AUTH_SETUP.md."
            )
        }
        val credentialManager = CredentialManager.create(activityContext)
        // 1. Try previously authorized Google account first (fast returning-user experience)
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
        val firstTry = executeCredentialRequest(credentialManager, activityContext, authorizedRequest)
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
        val secondTry = executeCredentialRequest(credentialManager, activityContext, allAccountsRequest)
        if (secondTry !is GoogleSignInOutcome.NoAccountsAvailable) {
            return secondTry
        }

        // 3. Explicit Sign in with Google bottom sheet button flow
        return signInWithChooser(activityContext)
    }

    override suspend fun signInWithChooser(activityContext: Context): GoogleSignInOutcome {
        val webClientId = GoogleAuthConfig.webClientId(activityContext)
        if (!GoogleAuthConfig.isValidWebClientId(webClientId)) {
            return GoogleSignInOutcome.NotConfigured(
                "Google Sign-In is not configured for this build yet. See GOOGLE_AUTH_SETUP.md."
            )
        }
        val credentialManager = CredentialManager.create(activityContext)
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetSignInWithGoogleOption.Builder(webClientId)
                    .setNonce(generateHashedNonce())
                    .build()
            )
            .build()
        return executeCredentialRequest(credentialManager, activityContext, request)
    }

    override suspend fun signOut(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun executeCredentialRequest(
        credentialManager: CredentialManager,
        activityContext: Context,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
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
                    GoogleSignInOutcome.Success(profile)
                } else {
                    GoogleSignInOutcome.Failed("Google returned an incomplete account profile.")
                }
            } else {
                GoogleSignInOutcome.Failed("Unsupported credential type returned by Google Play Services.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.NoAccountsAvailable(
                "No Google account was available on this device. Add a Google account in device settings and try again."
            )
        } catch (_: GetCredentialProviderConfigurationException) {
            GoogleSignInOutcome.ProviderUnavailable(
                "Google Credential Manager provider is unavailable on this device. Check Google Play Services."
            )
        } catch (_: GetCredentialUnsupportedException) {
            GoogleSignInOutcome.ProviderUnavailable(
                "Google Sign-In is unavailable on this device. Please install or update Google Play Services."
            )
        } catch (_: GetCredentialInterruptedException) {
            GoogleSignInOutcome.Failed(
                "Google Sign-In was interrupted. Please check your connection and try again.",
                isRetryable = true
            )
        } catch (e: GetCredentialException) {
            val typeAndMsg = "${e.type} ${e.message.orEmpty()}".lowercase()
            val safeReason = when {
                typeAndMsg.contains("network") || typeAndMsg.contains("timeout") ->
                    "Network connection required to complete Google Sign-In."
                typeAndMsg.contains("play services") || typeAndMsg.contains("service_missing") || typeAndMsg.contains("service_version") ->
                    "Google Play Services needs to be updated to complete Google Sign-In."
                else -> "Google Sign-In could not be completed. Please try again."
            }
            GoogleSignInOutcome.Failed(safeReason, isRetryable = true)
        } catch (_: Throwable) {
            GoogleSignInOutcome.Failed("Google Sign-In failed unexpectedly. Please try again.")
        }
    }

    private fun generateHashedNonce(): String {
        val raw = ByteArray(24)
        SecureRandom().nextBytes(raw)
        val rawHex = raw.joinToString("") { "%02x".format(it) }
        return GoogleAuthConfig.sha256Hex(rawHex)
    }
}

package `in`.evorez.executing.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Resolved identity of the person who just authenticated.
 * [accountId] is the Google "sub" claim and is the only value used for data ownership.
 */
data class AccountIdentity(
    val accountId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null
)

/** Result of one Google authentication attempt. */
sealed interface GoogleAuthOutcome {
    data class Success(val identity: AccountIdentity) : GoogleAuthOutcome
    data object Cancelled : GoogleAuthOutcome
    data class Failed(val reason: AuthErrorReason, val message: String) : GoogleAuthOutcome
}

/**
 * Thin abstraction over Google authentication so the state machine stays unit-testable and
 * so a build without an OAuth client id can never fall back to a guest session.
 */
interface GoogleAuthGateway {
    val isConfigured: Boolean
    suspend fun signIn(activity: Activity): GoogleAuthOutcome
}

/**
 * Production gateway: Credential Manager with a Google ID token.
 *
 * Deliberately uses the system Google account chooser (Android's own picker). The app never
 * renders its own account switcher and never lists Google accounts itself.
 */
class CredentialManagerGoogleAuthGateway(
    private val serverClientId: String
) : GoogleAuthGateway {

    override val isConfigured: Boolean get() = serverClientId.isNotBlank()

    override suspend fun signIn(activity: Activity): GoogleAuthOutcome {
        if (!isConfigured) {
            return GoogleAuthOutcome.Failed(
                reason = AuthErrorReason.NOT_CONFIGURED,
                message = "Google Sign-In is not configured for this build."
            )
        }
        return try {
            val credentialManager = CredentialManager.create(activity.applicationContext)
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(
                    GetGoogleIdOption.Builder()
                        // false => the chooser also offers "Add another account", which is the
                        // only supported way to reach a different Google account.
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(serverClientId)
                        .build()
                )
                .build()
            val result = credentialManager.getCredential(context = activity, request = request)
            val credential = result.credential
            if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                return GoogleAuthOutcome.Failed(
                    reason = AuthErrorReason.INVALID_CREDENTIAL,
                    message = "Google returned an unexpected credential type."
                )
            }
            val googleCredential = try {
                GoogleIdTokenCredential.createFrom(credential.data)
            } catch (parsing: GoogleIdTokenParsingException) {
                return GoogleAuthOutcome.Failed(
                    reason = AuthErrorReason.INVALID_CREDENTIAL,
                    message = "Google credential could not be read."
                )
            }
            val claims = GoogleIdTokenClaims.parseIdentity(googleCredential.idToken)
                ?: return GoogleAuthOutcome.Failed(
                    reason = AuthErrorReason.INVALID_CREDENTIAL,
                    message = "Google credential did not contain a usable identity."
                )
            GoogleAuthOutcome.Success(
                claims.copy(
                    displayName = claims.displayName.takeIf { it.isNotBlank() }
                        ?: googleCredential.displayName.orEmpty(),
                    avatarUrl = claims.avatarUrl ?: googleCredential.profilePictureUri?.toString()
                )
            )
        } catch (cancelled: GetCredentialCancellationException) {
            GoogleAuthOutcome.Cancelled
        } catch (noCredential: NoCredentialException) {
            GoogleAuthOutcome.Failed(
                reason = AuthErrorReason.NO_ACCOUNT,
                message = "No Google account is available on this device. Add one in Android Settings and try again."
            )
        } catch (credentialError: GetCredentialException) {
            Log.w(TAG, "Credential Manager failed: ${credentialError.type}", credentialError)
            GoogleAuthOutcome.Failed(
                reason = classify(credentialError),
                message = "Google Sign-In could not be completed. Check your connection and try again."
            )
        } catch (error: Throwable) {
            Log.w(TAG, "Unexpected Google Sign-In failure", error)
            GoogleAuthOutcome.Failed(
                reason = AuthErrorReason.UNKNOWN,
                message = "Google Sign-In failed unexpectedly."
            )
        }
    }

    private fun classify(error: GetCredentialException): AuthErrorReason {
        val type = error.type.orEmpty().lowercase()
        return when {
            type.contains("no_credential") -> AuthErrorReason.NO_ACCOUNT
            type.contains("provider_configuration") -> AuthErrorReason.NOT_CONFIGURED
            type.contains("interrupt") || type.contains("timeout") -> AuthErrorReason.NETWORK
            type.contains("play") -> AuthErrorReason.PLAY_SERVICES
            else -> AuthErrorReason.UNKNOWN
        }
    }

    private companion object {
        const val TAG = "ExecutingAuth"
    }
}

/**
 * Used when no OAuth client id is compiled into the build. Fails closed: it can never produce
 * a session, so an unconfigured build stays on the sign-in screen instead of silently
 * degrading to guest mode.
 */
class UnconfiguredGoogleAuthGateway(
    private val diagnostic: String = "Google Sign-In is not configured for this build."
) : GoogleAuthGateway {
    override val isConfigured: Boolean = false

    override suspend fun signIn(activity: Activity): GoogleAuthOutcome =
        GoogleAuthOutcome.Failed(AuthErrorReason.NOT_CONFIGURED, diagnostic)
}

/** Chooses the gateway for the running build. */
object GoogleAuthProvider {
    fun createGateway(webClientId: String): GoogleAuthGateway =
        if (webClientId.isBlank()) UnconfiguredGoogleAuthGateway() else CredentialManagerGoogleAuthGateway(webClientId)
}

/** Kept for source compatibility with call sites that only need the context. */
fun Context.newGoogleAuthGateway(webClientId: String): GoogleAuthGateway =
    GoogleAuthProvider.createGateway(webClientId)

package `in`.evorez.executing.auth

/**
 * Sprint 1 — Account architecture.
 *
 * A [AccountSession] is the single source of truth for "who is using Executing right now".
 * It intentionally stores only non-secret identity data: the app never persists OAuth
 * access tokens, refresh tokens or ID tokens. The Google account chooser is the authority
 * and the local session is a pointer to a workspace, not a credential store.
 *
 * [accountId] is the stable Google subject identifier ("sub" claim). Display names and
 * e-mail strings are never used for ownership decisions because both can change over time.
 */
data class AccountSession(
    val accountId: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val signedInAtMillis: Long,
    val lastValidatedAtMillis: Long
) {
    init {
        require(accountId.isNotBlank()) { "accountId must not be blank" }
    }

    val displayLabel: String
        get() = displayName.takeIf { it.isNotBlank() } ?: email.takeIf { it.isNotBlank() } ?: "Google account"
}

/** Machine readable reason codes surfaced on the sign-in screen and in reports. */
enum class AuthErrorReason {
    /** User dismissed the Android Google account chooser. Never treated as an error. */
    CANCELLED,

    /** No Google OAuth web client id was configured for this build. */
    NOT_CONFIGURED,

    /** Transport level failure (airplane mode, DNS, captive portal). */
    NETWORK,

    /** Google Play services missing or too old to serve Credential Manager. */
    PLAY_SERVICES,

    /** The device has no Google account signed in. */
    NO_ACCOUNT,

    /** The returned credential was malformed or unverifiable. */
    INVALID_CREDENTIAL,

    /** Attempt to authenticate a second account while one session is active. */
    ACCOUNT_CONFLICT,

    /** Confirmed revocation (not a transient failure). */
    REVOKED,

    UNKNOWN
}

/**
 * Central authentication state. Exactly one of these is active at any time; the UI is a pure
 * function of this value, which is what prevents dashboard flashing and duplicate redirects.
 *
 * Application authentication and Google Drive authorisation are deliberately separate
 * concerns: [Authenticated] says nothing about whether Drive backup is connected.
 */
sealed interface AuthState {

    /** Process start: a persisted session has not been read yet. */
    data object Initializing : AuthState

    /** No session. The sign-in screen is mandatory; there is no guest state. */
    data object SignedOut : AuthState

    /** Credential Manager / Google account chooser is on screen. */
    data class SigningIn(val startedAtMillis: Long) : AuthState

    /** A local session exists and its workspace may be opened. Works fully offline. */
    data class Authenticated(val session: AccountSession, val epoch: Long) : AuthState

    /**
     * The session exists but must be refreshed before further cloud work.
     * Local-only features keep working; nothing is deleted.
     */
    data class ReauthenticationRequired(
        val session: AccountSession?,
        val reason: AuthErrorReason
    ) : AuthState

    /** Teardown in progress. The UI must not show private content in this state. */
    data class SigningOut(val session: AccountSession?) : AuthState

    /** Sign-in failed. The user stays on the sign-in screen and can retry. */
    data class AuthenticationError(
        val reason: AuthErrorReason,
        val message: String,
        val epoch: Long
    ) : AuthState
}

/** Convenience accessors used by the gate, widgets and reports. */
val AuthState.sessionOrNull: AccountSession?
    get() = when (this) {
        is AuthState.Authenticated -> session
        is AuthState.ReauthenticationRequired -> session
        is AuthState.SigningOut -> session
        else -> null
    }

/** True only when the app shell may be rendered. */
val AuthState.allowsPrivateUi: Boolean
    get() = this is AuthState.Authenticated

/** True while the sign-in screen must be the only reachable screen. */
val AuthState.requiresSignIn: Boolean
    get() = this is AuthState.SignedOut ||
        this is AuthState.SigningIn ||
        this is AuthState.AuthenticationError

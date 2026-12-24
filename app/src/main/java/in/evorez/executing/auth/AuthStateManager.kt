package `in`.evorez.executing.auth

import android.app.Activity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The single authoritative authentication state manager.
 *
 * Responsibilities
 *  - Owns the one and only [AuthState] stream consumed by the UI, widgets and workers.
 *  - Persists / clears the local session (non-secret identity metadata only).
 *  - Enforces the "one active account" invariant: a second identity can only be reached by
 *    fully signing out first; there is no in-app account switcher and no guest state.
 *  - Issues a monotonically increasing [epoch] so asynchronous work started for one account
 *    can detect that the session changed underneath it and abandon the write.
 *
 * Offline-first: [initialize] resolves a persisted session without any network call, so an
 * authenticated user can use the app without connectivity. Only a first login (or a login
 * after an explicit sign-out) requires Google authentication.
 */
class AuthStateManager(
    private val gateway: GoogleAuthGateway,
    private val storage: SessionStorage,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    private val stateMachineLock = Mutex()

    private val _state = MutableStateFlow<AuthState>(AuthState.Initializing)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    /** Increments on every session transition. Captured by background work as a guard. */
    @Volatile
    private var epochCounter: Long = 0L

    val currentEpoch: Long get() = epochCounter

    val currentSession: AccountSession? get() = _state.value.sessionOrNull

    val isAuthenticated: Boolean get() = _state.value is AuthState.Authenticated

    val isConfigured: Boolean get() = gateway.isConfigured

    /**
     * Resolves the persisted session. Never performs a network request and never signs the
     * user out because the device is offline.
     */
    suspend fun initialize() {
        stateMachineLock.withLock {
            if (_state.value !is AuthState.Initializing) return
            val persisted = runCatching { storage.read() }.getOrNull()
            if (persisted == null) {
                epochCounter += 1
                _state.value = AuthState.SignedOut
            } else {
                epochCounter += 1
                _state.value = AuthState.Authenticated(persisted, epochCounter)
            }
        }
    }

    /**
     * Starts a Google authentication attempt. The caller supplies an [Activity] because the
     * Google account chooser is an Activity-scoped system UI.
     */
    suspend fun signIn(activity: Activity): AuthState = signInWith { gateway.signIn(activity) }

    /**
     * Testable core of [signIn]: identical behaviour with an injected authenticator, so the
     * state machine can be verified without an Activity or Play services.
     */
    suspend fun signInWith(authenticator: suspend () -> GoogleAuthOutcome): AuthState {
        if (currentSession != null) {
            // Already authenticated: the UI must never offer an account switch without a
            // preceding full sign-out. Fail closed instead of silently replacing the account.
            return _state.value
        }
        return stateMachineLock.withLock {
            _state.value = AuthState.SigningIn(clock())
            val outcome = runCatching { authenticator() }.getOrElse { error ->
                GoogleAuthOutcome.Failed(
                    reason = AuthErrorReason.UNKNOWN,
                    message = error.message ?: "Google Sign-In failed."
                )
            }
            when (outcome) {
                is GoogleAuthOutcome.Success -> applyAuthenticatedIdentity(outcome.identity)
                GoogleAuthOutcome.Cancelled -> {
                    epochCounter += 1
                    _state.value = AuthState.SignedOut
                }
                is GoogleAuthOutcome.Failed -> {
                    epochCounter += 1
                    _state.value = AuthState.AuthenticationError(
                        reason = outcome.reason,
                        message = outcome.message,
                        epoch = epochCounter
                    )
                }
            }
            _state.value
        }
    }

    /**
     * Persists a freshly authenticated identity and publishes [AuthState.Authenticated].
     * Exposed for tests and for the (future) silent re-validation path.
     */
    suspend fun acceptIdentity(identity: AccountIdentity): AuthState = stateMachineLock.withLock {
        applyAuthenticatedIdentity(identity)
    }

    private suspend fun applyAuthenticatedIdentity(identity: AccountIdentity): AuthState {
        if (identity.accountId.isBlank()) {
            epochCounter += 1
            _state.value = AuthState.AuthenticationError(
                reason = AuthErrorReason.INVALID_CREDENTIAL,
                message = "Google did not return a stable account identifier.",
                epoch = epochCounter
            )
            return _state.value
        }
        val existing = currentSession
        if (existing != null && existing.accountId != identity.accountId) {
            // One active account only. The existing authenticated session is left untouched:
            // reaching this branch means a caller ignored the sign-out requirement, and
            // silently swapping accounts would expose the wrong workspace.
            return _state.value
        }
        val now = clock()
        val session = AccountSession(
            accountId = identity.accountId,
            email = identity.email,
            displayName = identity.displayName,
            avatarUrl = identity.avatarUrl,
            signedInAtMillis = now,
            lastValidatedAtMillis = now
        )
        runCatching { storage.write(session) }
        epochCounter += 1
        val authenticated = AuthState.Authenticated(session, epochCounter)
        _state.value = authenticated
        return authenticated
    }

    /**
     * First half of a complete sign-out: invalidates the session immediately so no screen,
     * worker or widget can read private data while teardown continues.
     * Returns the session that was active, if any.
     */
    suspend fun beginSignOut(): AccountSession? = stateMachineLock.withLock {
        val session = currentSession
        epochCounter += 1
        _state.value = if (session == null) AuthState.SignedOut else AuthState.SigningOut(session)
        session
    }

    /** Second half of a complete sign-out: erases the persisted session for good. */
    suspend fun completeSignOut() {
        stateMachineLock.withLock {
            runCatching { storage.clear() }
            epochCounter += 1
            _state.value = AuthState.SignedOut
        }
    }

    /** Convenience used when teardown needs to be atomic from the caller's point of view. */
    suspend fun signOutCompletely() {
        beginSignOut()
        completeSignOut()
    }

    /**
     * Marks the session as needing re-authentication. Local data stays available; only cloud
     * operations are paused. Used when Google confirms the credential is no longer valid.
     */
    fun requireReauthentication(reason: AuthErrorReason = AuthErrorReason.REVOKED) {
        val session = _state.value as? AuthState.Authenticated ?: return
        epochCounter += 1
        _state.value = AuthState.ReauthenticationRequired(session, reason)
    }

    /** Clears a failed state so the sign-in screen becomes interactive again. */
    fun dismissAuthenticationError() {
        if (_state.value is AuthState.AuthenticationError) {
            _state.value = AuthState.SignedOut
        }
    }

    /**
     * Guard for asynchronous work: true while the caller's captured [epoch] is still the
     * live session generation. Any account-scoped worker must check this before committing.
     */
    fun isEpochCurrent(epoch: Long): Boolean =
        epoch == epochCounter && _state.value is AuthState.Authenticated
}

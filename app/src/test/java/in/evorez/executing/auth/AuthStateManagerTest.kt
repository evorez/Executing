package `in`.evorez.executing.auth

import android.app.Activity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Sprint 1 — authentication state machine regression tests.
 *
 * These tests cover requirements 01–08 and 28 of the mandated regression list at the state
 * machine level (the UI-level assertions live in the instrumentation suite):
 *  01 fresh install requires Google login
 *  02 login cannot be skipped
 *  03 login cancellation remains on the login screen
 *  05 restart preserves authentication
 *  06 logout returns to login
 *  08 restart after logout remains signed out
 *  (11) returning account retrieves its own session
 */
class AuthStateManagerTest {

    private class FakeSessionStorage(
        var stored: AccountSession? = null,
        val legacyChoices: MutableMap<String, LegacyAdoptionChoice> = mutableMapOf()
    ) : SessionStorage {
        var clearCount = 0
        override suspend fun read(): AccountSession? = stored
        override suspend fun write(session: AccountSession) {
            stored = session
        }

        override suspend fun clear() {
            stored = null
            clearCount += 1
        }

        override suspend fun readLegacyAdoptionChoice(accountId: String): LegacyAdoptionChoice? =
            legacyChoices[accountId]

        override suspend fun writeLegacyAdoptionChoice(accountId: String, choice: LegacyAdoptionChoice) {
            legacyChoices[accountId] = choice
        }
    }

    private class FakeGateway(
        private val configured: Boolean = true,
        private val outcome: GoogleAuthOutcome = GoogleAuthOutcome.Failed(
            AuthErrorReason.UNKNOWN,
            "not used"
        )
    ) : GoogleAuthGateway {
        override val isConfigured: Boolean = configured
        override suspend fun signIn(activity: Activity): GoogleAuthOutcome = outcome
    }

    private val accountA = AccountIdentity(
        accountId = "google-sub-A",
        email = "a@example.com",
        displayName = "Account A"
    )
    private val accountB = AccountIdentity(
        accountId = "google-sub-B",
        email = "b@example.com",
        displayName = "Account B"
    )

    private fun newManager(
        storage: FakeSessionStorage = FakeSessionStorage(),
        gateway: GoogleAuthGateway = FakeGateway(),
        clock: () -> Long = { 1_700_000_000_000L }
    ) = AuthStateManager(gateway, storage, clock)

    @Test
    fun `fresh install resolves to signed out and has no guest state`() = runTest {
        val manager = newManager()
        assertThat(manager.state.value).isEqualTo(AuthState.Initializing)

        manager.initialize()

        assertThat(manager.state.value).isEqualTo(AuthState.SignedOut)
        assertThat(manager.isAuthenticated).isFalse()
        assertThat(manager.currentSession).isNull()
    }

    @Test
    fun `successful sign in persists the session and becomes authenticated`() = runTest {
        val storage = FakeSessionStorage()
        val manager = newManager(storage)

        manager.initialize()
        manager.signInWith { GoogleAuthOutcome.Success(accountA) }

        val state = manager.state.value
        assertThat(state).isInstanceOf(AuthState.Authenticated::class.java)
        assertThat((state as AuthState.Authenticated).session.accountId).isEqualTo("google-sub-A")
        assertThat(storage.stored?.accountId).isEqualTo("google-sub-A")
        // No tokens are ever persisted: identity metadata only.
        assertThat(storage.stored?.email).isEqualTo("a@example.com")
    }

    @Test
    fun `cancelling the Google chooser stays on the sign in screen`() = runTest {
        val manager = newManager()
        manager.initialize()

        manager.signInWith { GoogleAuthOutcome.Cancelled }

        assertThat(manager.state.value).isEqualTo(AuthState.SignedOut)
        assertThat(manager.isAuthenticated).isFalse()
    }

    @Test
    fun `a failed sign in surfaces an error and never authenticates`() = runTest {
        val manager = newManager()
        manager.initialize()

        manager.signInWith {
            GoogleAuthOutcome.Failed(AuthErrorReason.NETWORK, "No connection")
        }

        val state = manager.state.value
        assertThat(state).isInstanceOf(AuthState.AuthenticationError::class.java)
        assertThat((state as AuthState.AuthenticationError).reason).isEqualTo(AuthErrorReason.NETWORK)
        assertThat(manager.isAuthenticated).isFalse()

        manager.dismissAuthenticationError()
        assertThat(manager.state.value).isEqualTo(AuthState.SignedOut)
    }

    @Test
    fun `unconfigured build can never authenticate`() = runTest {
        val manager = newManager(
            gateway = FakeGateway(
                configured = false,
                outcome = GoogleAuthOutcome.Failed(
                    AuthErrorReason.NOT_CONFIGURED,
                    "Google Sign-In is not configured for this build."
                )
            )
        )
        manager.initialize()

        manager.signInWith {
            GoogleAuthOutcome.Failed(
                AuthErrorReason.NOT_CONFIGURED,
                "Google Sign-In is not configured for this build."
            )
        }

        val state = manager.state.value
        assertThat(state).isInstanceOf(AuthState.AuthenticationError::class.java)
        assertThat((state as AuthState.AuthenticationError).reason)
            .isEqualTo(AuthErrorReason.NOT_CONFIGURED)
        assertThat(manager.isAuthenticated).isFalse()
        assertThat(manager.isConfigured).isFalse()
    }

    @Test
    fun `restart preserves an existing session without any network call`() = runTest {
        val storage = FakeSessionStorage()
        val first = newManager(storage)
        first.initialize()
        first.signInWith { GoogleAuthOutcome.Success(accountA) }

        // Simulate a process restart: a brand new manager over the same storage.
        val second = newManager(storage)
        second.initialize()

        val state = second.state.value
        assertThat(state).isInstanceOf(AuthState.Authenticated::class.java)
        assertThat((state as AuthState.Authenticated).session.accountId).isEqualTo("google-sub-A")
    }

    @Test
    fun `sign out clears the session and a restart stays signed out`() = runTest {
        val storage = FakeSessionStorage()
        val manager = newManager(storage)
        manager.initialize()
        manager.signInWith { GoogleAuthOutcome.Success(accountA) }

        val epochDuringSession = manager.currentEpoch
        manager.signOutCompletely()

        assertThat(manager.state.value).isEqualTo(AuthState.SignedOut)
        assertThat(storage.stored).isNull()
        assertThat(storage.clearCount).isEqualTo(1)
        assertThat(manager.isEpochCurrent(epochDuringSession)).isFalse()

        // Restart must not silently sign the user back in.
        val restarted = newManager(storage)
        restarted.initialize()
        assertThat(restarted.state.value).isEqualTo(AuthState.SignedOut)
    }

    @Test
    fun `begin sign out invalidates the session before teardown completes`() = runTest {
        val manager = newManager()
        manager.initialize()
        manager.signInWith { GoogleAuthOutcome.Success(accountA) }

        val session = manager.beginSignOut()

        assertThat(session?.accountId).isEqualTo("google-sub-A")
        assertThat(manager.state.value).isInstanceOf(AuthState.SigningOut::class.java)
        assertThat(manager.isAuthenticated).isFalse()

        manager.completeSignOut()
        assertThat(manager.state.value).isEqualTo(AuthState.SignedOut)
    }

    @Test
    fun `a second account cannot take over an active session`() = runTest {
        val storage = FakeSessionStorage()
        val manager = newManager(storage)
        manager.initialize()
        manager.signInWith { GoogleAuthOutcome.Success(accountA) }

        manager.acceptIdentity(accountB)

        val state = manager.state.value
        assertThat(state).isInstanceOf(AuthState.Authenticated::class.java)
        assertThat((state as AuthState.Authenticated).session.accountId).isEqualTo("google-sub-A")
        assertThat(storage.stored?.accountId).isEqualTo("google-sub-A")

        // Only an explicit sign out frees the slot for Account B.
        manager.signOutCompletely()
        manager.signInWith { GoogleAuthOutcome.Success(accountB) }
        val afterSwitch = manager.state.value
        assertThat(afterSwitch).isInstanceOf(AuthState.Authenticated::class.java)
        assertThat((afterSwitch as AuthState.Authenticated).session.accountId).isEqualTo("google-sub-B")
    }

    @Test
    fun `epoch advances on every transition so stale work can be abandoned`() = runTest {
        val manager = newManager()
        manager.initialize()
        val afterInit = manager.currentEpoch

        manager.signInWith { GoogleAuthOutcome.Success(accountA) }
        val afterSignIn = manager.currentEpoch
        assertThat(afterSignIn).isGreaterThan(afterInit)

        manager.requireReauthentication()
        assertThat(manager.currentEpoch).isGreaterThan(afterSignIn)
        assertThat(manager.state.value).isInstanceOf(AuthState.ReauthenticationRequired::class.java)
        // Local data stays reachable: the session is still known.
        assertThat(manager.currentSession?.accountId).isEqualTo("google-sub-A")
    }

    @Test
    fun `revocation requires reauthentication without deleting the session`() = runTest {
        val storage = FakeSessionStorage()
        val manager = newManager(storage)
        manager.initialize()
        manager.signInWith { GoogleAuthOutcome.Success(accountA) }

        manager.requireReauthentication(AuthErrorReason.REVOKED)

        val state = manager.state.value as AuthState.ReauthenticationRequired
        assertThat(state.reason).isEqualTo(AuthErrorReason.REVOKED)
        assertThat(state.session?.accountId).isEqualTo("google-sub-A")
        assertThat(storage.stored?.accountId).isEqualTo("google-sub-A")
    }
}

# Authentication Architecture

## Components

| File | Responsibility |
| --- | --- |
| `auth/AuthModels.kt` | `AccountSession`, `AuthState` (7 states), `AuthErrorReason`, gate helpers. |
| `auth/AuthStateManager.kt` | The single authoritative state machine + epoch guard. |
| `auth/GoogleAuthGateway.kt` | Interface, Credential Manager implementation, fail-closed `UnconfiguredGoogleAuthGateway`. |
| `auth/GoogleIdTokenClaims.kt` | Pure JWT-claims reader (unit tested). |
| `auth/SessionStorage.kt` | `executing_session` DataStore: identity metadata only, plus per-account legacy decision. |
| `auth/SignOutCoordinator.kt` | Complete sign-out teardown. |
| `auth/SessionProcessRestarter.kt` | Controlled restart on session transitions. |
| `ui/screens/auth/AuthGateScreens.kt` | Splash, mandatory sign-in screen, sign-out confirmation. |
| `MainActivity.kt` | The gate: nothing authenticated is composed before `Authenticated && workspaceReady`. |

## States

```
Initializing -> SignedOut -> SigningIn -> Authenticated
                    ^            |              |
                    |            v              v
                    +-- AuthenticationError   ReauthenticationRequired
                                 |
                              SigningOut -> SignedOut
```

* **Initializing** – persisted session not read yet (splash, no content).
* **SignedOut** – sign-in screen only. There is no guest branch anywhere.
* **SigningIn** – Android Google account chooser is up.
* **Authenticated** – local session valid; the account workspace may open. Works offline.
* **ReauthenticationRequired** – credential revoked/expired: local use continues, cloud paused.
* **SigningOut** – teardown; no private content may render.
* **AuthenticationError** – sign-in failed; user stays on the gate and can retry.

## Invariants

1. **One account.** `signIn` refuses to run while a session exists; `acceptIdentity` ignores a
   different subject id and leaves the current session untouched. A second account is reachable
   only through a complete sign-out. No in-app account switcher exists.
2. **No tokens on disk.** Only `accountId` (Google `sub`), email, display name, avatar URL and
   timestamps are persisted. Nothing else can be replayed.
3. **Offline-first.** `initialize()` performs zero network calls. Only a first login or a login
   after sign-out needs connectivity. Temporary network failures never sign a user out; only a
   confirmed revocation moves the state to `ReauthenticationRequired`.
4. **Epoch guard.** Every transition increments `currentEpoch`. Background work captures the
   epoch and must call `isEpochCurrent(epoch)` before writing, so a delayed upload can never
   commit into another account's workspace.
5. **Drive is separate.** Authentication state says nothing about Google Drive authorisation;
   a failed Drive connection never blocks the local account.

## Startup behaviour

Fresh install: splash → authentication check → sign-in → (workspace opens) → existing backup
detection/restore or onboarding → dashboard.

Existing user: splash → validate local session → workspace opens → dashboard (no network).

Signed-out: splash → sign-in screen.

The gate is enforced in `MainActivity` *before* the ViewModel is constructed, which is what makes
"never briefly display the dashboard" structural rather than timing-dependent.

## Session transitions

Sign-in and sign-out both end with `SessionProcessRestarter.restart()`. Rationale: ViewModels,
Compose state, cached flows and widget caches are bound to the repository of the account that was
open when they were created. Reusing them across a session change is the classic stale-workspace
bug; a restart is the strongest guarantee that no in-memory private state survives sign-out.

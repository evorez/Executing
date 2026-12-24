# Logout Behaviour Report

There is exactly **one** sign-out action: Settings → ACCOUNT → **Sign Out**
(`SettingsSignOutRow` → `SignOutConfirmationDialog`). There is no "switch account" button and no
logout on the login screen.

## Confirmation dialog

> **Sign out of Executing?** — Your local data remains protected on this device and is restored
> when you sign back in with the same Google account. You will need to sign in again to access it.
> **Cancel** / **Sign Out**

## Teardown order (`SignOutCoordinator.signOut`)

| Step | Action | Requirement |
| --- | --- | --- |
| 1 | `authStateManager.beginSignOut()` → state `SigningOut`, epoch bumped | Session invalidated *before* any teardown, so nothing can read data mid-logout |
| 2 | `ReminderScheduler.cancelAll()` | Account-specific scheduled workers/alarms cancelled |
| 3 | `NotificationManagerCompat.cancelAll()` | Private notifications cleared |
| 4 | `LauncherWidgetVisualRenderer.clearBitmapCache()` | Cached personal imagery dropped |
| 5 | `workspace.closeActiveWorkspace()` | Account DB closed and evicted from the instance map |
| 6 | `WidgetRefresher.refreshAll()` | Widgets re-render on the locked sandbox ⇒ no private content |
| 7 | `authStateManager.completeSignOut()` → persist-clear → `SignedOut` | Restart stays signed out; no silent re-login |
| 8 | `SessionProcessRestarter.restart()` | Navigation back stack, in-memory state and ViewModels are destroyed |

## Guarantees

* Android Back cannot return to the dashboard (the shell is not composed; the process restarts).
* The signed-out state survives process death and device reboot (DataStore cleared).
* Google accounts are **not** removed from the device; permissions are **not** revoked.
* Local data and Drive backups are **not** deleted — sign out ≠ delete account.
* App Lock (biometric) is independent and still applies after the next sign-in.

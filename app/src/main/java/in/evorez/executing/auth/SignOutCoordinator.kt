package `in`.evorez.executing.auth

import android.content.Context
import android.util.Log
import `in`.evorez.executing.data.workspace.AccountWorkspaceManager
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.core.app.NotificationManagerCompat

/**
 * Complete application sign-out.
 *
 * The order matters and is deliberately fail-safe: the session is invalidated *first* so that
 * nothing on screen, in a widget, in a notification or in a background worker can read private
 * data while teardown is still running.
 *
 * This intentionally does **not**:
 *  - remove the Google account from Android,
 *  - revoke Google account permissions,
 *  - delete local workspace files or Drive backups.
 * Sign out and delete account stay separate operations.
 */
object SignOutCoordinator {

    suspend fun signOut(
        context: Context,
        authStateManager: AuthStateManager,
        workspaceManager: AccountWorkspaceManager
    ) {
        val appContext = context.applicationContext

        // 1. Invalidate the session immediately (also bumps the epoch, so in-flight account
        //    scoped coroutines that captured the old epoch will abandon their writes).
        authStateManager.beginSignOut()

        withContext(Dispatchers.IO) {
            // 2. Stop account-specific background work safely.
            runCatching { ReminderScheduler.cancelAll(appContext) }
                .onFailure { Log.w(TAG, "Unable to cancel scheduled reminders during sign-out", it) }

            // 3. Cancel private notifications.
            runCatching { NotificationManagerCompat.from(appContext).cancelAll() }
                .onFailure { Log.w(TAG, "Unable to clear notifications during sign-out", it) }

            // 4. Drop cached personal imagery used by widgets and profile surfaces.
            runCatching { LauncherWidgetVisualRenderer.clearBitmapCache() }

            // 5. Close the account database so the next account cannot inherit the connection.
            runCatching { workspaceManager.closeActiveWorkspace() }
                .onFailure { Log.w(TAG, "Unable to close workspace during sign-out", it) }

            // 6. Re-render widgets; with the workspace closed they only show the signed-out
            //    placeholder and never private content.
            runCatching { WidgetRefresher.refreshAll(appContext) }
                .onFailure { Log.w(TAG, "Unable to refresh widgets during sign-out", it) }
        }

        // 7. Erase the persisted session. A restart therefore stays signed out and the app can
        //    never silently sign the user back in.
        authStateManager.completeSignOut()
    }

    private const val TAG = "ExecutingSignOut"
}

package `in`.evorez.executing.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import `in`.evorez.executing.MainActivity

/**
 * Controlled process restart used for session transitions.
 *
 * Why a restart instead of in-place navigation:
 *  - ViewModels, clipboard state, Compose state and every cached flow are bound to the
 *    repository of the account that was open when they were created. Reusing them across a
 *    sign-in or sign-out is exactly the stale-workspace bug we must not ship.
 *  - A restart is the strongest possible guarantee that no in-memory private state survives
 *    sign-out, which the sprint's logout requirements demand.
 *
 * The restart always lands on the authentication gate, which then reads the persisted session
 * (signed out => sign-in screen; signed in => the account's own workspace).
 */
object SessionProcessRestarter {

    private const val EXIT_DELAY_MILLIS = 200L

    fun restart(context: Context) {
        val appContext = context.applicationContext
        val relaunch = Intent(appContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        runCatching { appContext.startActivity(relaunch) }
        (context as? Activity)?.finishAffinity()
        Handler(Looper.getMainLooper()).postDelayed(
            { Runtime.getRuntime().exit(0) },
            EXIT_DELAY_MILLIS
        )
    }
}

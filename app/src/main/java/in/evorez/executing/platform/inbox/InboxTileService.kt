package `in`.evorez.executing.platform.inbox

import `in`.evorez.executing.core.BackgroundWork

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile ("QUICK CAPTURE") for one-tap capture into Brain Dump Inbox.
 * Respects lockscreen & notification privacy settings by never displaying raw item text on the tile.
 */
class InboxTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + BackgroundWork.exceptionHandler)

    override fun onTileAdded() {
        super.onTileAdded()
        syncTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to", "quick_capture")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                906,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching { startActivityAndCollapse(pi) }
        } else {
            launchLegacyActivityAndCollapse(intent)
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launchLegacyActivityAndCollapse(intent: Intent) {
        runCatching { startActivityAndCollapse(intent) }
    }

    private fun syncTile() {
        scope.launch {
            val tile = qsTile ?: return@launch
            if (!SessionWorkspaceBinder.isBound(applicationContext)) {
                tile.label = "QUICK CAPTURE"
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Locked · sign in to unlock"
                }
                runCatching { tile.updateTile() }
                return@launch
            }
            val prefs = PreferencesRepository(applicationContext).getSnapshot()
            val count = runCatching {
                ExecutingDatabase.getInstance(applicationContext).inboxDao().getAllItems().size
            }.getOrDefault(0)
            tile.label = "QUICK CAPTURE"
            tile.state = if (count > 0) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val private = prefs.hideNotificationContent || prefs.appLockEnabled
                tile.subtitle = when {
                    private && count > 0 -> "Inbox active · Tap to capture"
                    count > 0 -> "$count in Inbox · Tap to add"
                    else -> "Brain Dump · Tap to add"
                }
            }
            runCatching { tile.updateTile() }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(context.applicationContext, ComponentName(context, InboxTileService::class.java))
            }
        }
    }
}

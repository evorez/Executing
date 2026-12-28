package `in`.evorez.executing.platform.focus

import `in`.evorez.executing.core.BackgroundWork

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import `in`.evorez.executing.MainActivity
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusProfilesCatalog
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Android Quick Settings Tile ("EXECUTING FOCUS") allowing instant one-tap Focus start/pause/resume
 * from anywhere on the device with debounced rapid-tap safety, lockscreen unlock-and-run,
 * default-profile resolution, and compliant FGS fallback handling.
 */
class FocusTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + BackgroundWork.exceptionHandler)
    private val clickInFlight = AtomicBoolean(false)

    override fun onTileAdded() {
        super.onTileAdded()
        syncTileState()
    }

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            FocusSessionCoordinator.recoverOnStart(applicationContext)
            syncTileStateNow()
        }
    }

    override fun onClick() {
        super.onClick()
        // P5: the Quick Settings tile is a Premium surface. A Free workspace gets the in-app Focus
        // page (with the honest upsell) instead of a tile that silently does nothing.
        if (!`in`.evorez.executing.domain.entitlement.FocusPremiumPolicy.canUseQuickTile()) {
            runCatching {
                startActivityAndCollapseCompat(focusActivityIntent())
            }
            return
        }
        if (!clickInFlight.compareAndSet(false, true)) return
        val action: () -> Unit = {
            scope.launch {
                try {
                    FocusSessionCoordinator.toggleFromTile(applicationContext)
                    syncTileStateNow()
                } finally {
                    clickInFlight.set(false)
                }
            }
        }
        if (isLocked) {
            runCatching { unlockAndRun(action) }.onFailure { clickInFlight.set(false) }
        } else {
            action()
        }
    }

    private fun syncTileState() {
        scope.launch { syncTileStateNow() }
    }

    private suspend fun syncTileStateNow() {
        val tile = qsTile ?: return
        val prefs = PreferencesRepository(applicationContext)
        val s = prefs.getSnapshot()
        val profiles = FocusStoreCodec.decodeProfiles(s.focusProfilesJson)
        val displayProfile = if (s.activeFocusRunning || s.activeFocusAccumulatedMs > 0L) {
            FocusProtectionRuntime.activeProfileFor(s)
        } else {
            FocusProfilesCatalog.resolveProfile(profiles, s.focusDefaultProfileId)
        }
        if (!`in`.evorez.executing.domain.entitlement.FocusPremiumPolicy.canUseQuickTile()) {
            tile.label = "EXECUTING FOCUS"
            tile.state = Tile.STATE_UNAVAILABLE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Executing Pro · Tap to upgrade"
            }
            runCatching { tile.updateTile() }
            return
        }
        tile.label = "EXECUTING FOCUS"
        val caps = FocusCapabilities.snapshot(applicationContext, s.focusShortFormGuardEnabled, s)
        val hasProtectionConfigured = displayProfile.blockedPackages.isNotEmpty() ||
            FocusStoreCodec.decodeAppLimits(s.focusAppLimitsJson).any { it.enabled && !it.paused }
        if (s.activeFocusRunning) {
            val mode = runCatching { FocusModeType.valueOf(s.activeFocusMode) }.getOrDefault(FocusModeType.POMODORO)
            val elapsed = FocusTimerEngine.computeResilientElapsedMillis(
                isRunning = true,
                startEpochMs = s.activeFocusStartEpochMs,
                startElapsedRealtimeMs = s.activeFocusElapsedRealtimeMs,
                accumulatedMs = s.activeFocusAccumulatedMs,
                nowEpochMs = System.currentTimeMillis(),
                nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
            )
            val sec = FocusTimerEngine.computeRemainingSeconds(mode, s.activeFocusPlannedSeconds, elapsed)
            val timeStr = FocusTimerEngine.formatMmSs(sec)
            tile.state = Tile.STATE_ACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val guardSuffix = if (hasProtectionConfigured) {
                    when (caps.protectionReadiness) {
                        FocusProtectionReadiness.ACTIVE_PROTECTION -> " · Guard"
                        FocusProtectionReadiness.REMINDER_ONLY -> " · Reminder"
                        FocusProtectionReadiness.INTERRUPTED,
                        FocusProtectionReadiness.PERMISSION_REQUIRED -> " · Setup needed"
                        FocusProtectionReadiness.UNSUPPORTED,
                        FocusProtectionReadiness.DISABLED -> ""
                    }
                } else {
                    ""
                }
                tile.subtitle = "${displayProfile.name} · $timeStr$guardSuffix"
            }
        } else {
            tile.state = Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = when {
                    s.activeFocusAccumulatedMs > 0L -> "Paused · Tap to resume"
                    hasProtectionConfigured && caps.protectionReadiness in setOf(
                        FocusProtectionReadiness.PERMISSION_REQUIRED,
                        FocusProtectionReadiness.INTERRUPTED
                    ) -> "Setup needed · ${displayProfile.name}"
                    else -> "${displayProfile.name} · ${displayProfile.durationMinutes}m"
                }
            }
        }
        runCatching { tile.updateTile() }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun focusActivityIntent(): Intent =
        Intent(this, MainActivity::class.java).apply {
            putExtra("navigate_to", "focus")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

    private fun startActivityAndCollapseCompat(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    907,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        } else {
            // TileService#startActivityAndCollapse(Intent) is deprecated and lint-erroring; a tile
            // tap is an explicit user interaction, so a plain start is allowed and never blocked by
            // the background-activity-start rules.
            runCatching { startActivity(intent) }
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(context.applicationContext, ComponentName(context, FocusTileService::class.java))
            }
        }

        fun openFocusActivityIntent(context: Context): PendingIntent {
            val i = Intent(context, MainActivity::class.java).apply {
                putExtra("navigate_to", "focus")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            return PendingIntent.getActivity(
                context,
                905,
                i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

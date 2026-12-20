package `in`.evorez.executing.platform.focus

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
import `in`.evorez.executing.domain.engine.FocusTimerEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.FocusSessionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Quick Settings Tile ("EXECUTING FOCUS") allowing instant one-tap Focus start/pause
 * from anywhere on the device.
 */
class FocusTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val action: () -> Unit = {
            scope.launch {
                val prefs = PreferencesRepository(applicationContext)
                val cur = prefs.getSnapshot()
                if (cur.activeFocusRunning) {
                    val elapsed = FocusTimerEngine.computeResilientElapsedMillis(
                        isRunning = true,
                        startEpochMs = cur.activeFocusStartEpochMs,
                        startElapsedRealtimeMs = cur.activeFocusElapsedRealtimeMs,
                        accumulatedMs = cur.activeFocusAccumulatedMs,
                        nowEpochMs = System.currentTimeMillis(),
                        nowElapsedRealtimeMs = SystemClock.elapsedRealtime()
                    )
                    prefs.update {
                        it.copy(
                            activeFocusRunning = false,
                            activeFocusStartEpochMs = 0L,
                            activeFocusElapsedRealtimeMs = 0L,
                            activeFocusAccumulatedMs = elapsed
                        )
                    }
                    FocusForegroundService.stop(applicationContext)
                } else {
                    val profile = FocusProtectionRuntime.activeProfileFor(cur)
                    val nowEpoch = System.currentTimeMillis()
                    val nowMono = SystemClock.elapsedRealtime()
                    val plannedSec = if (cur.activeFocusAccumulatedMs > 0L && cur.activeFocusPlannedSeconds > 0) {
                        cur.activeFocusPlannedSeconds
                    } else if (profile.mode == FocusModeType.STOPWATCH) {
                        0
                    } else {
                        profile.durationMinutes * 60
                    }
                    prefs.update {
                        val anchor = if (it.activeFocusAccumulatedMs <= 0L || it.activeFocusSessionAnchorMs <= 0L) {
                            nowEpoch
                        } else {
                            it.activeFocusSessionAnchorMs
                        }
                        it.copy(
                            activeFocusRunning = true,
                            activeFocusMode = if (it.activeFocusAccumulatedMs > 0L) it.activeFocusMode else profile.mode.name,
                            activeFocusPhase = if (it.activeFocusAccumulatedMs > 0L) it.activeFocusPhase else FocusSessionPhase.WORK.name,
                            activeFocusStartEpochMs = nowEpoch,
                            activeFocusElapsedRealtimeMs = nowMono,
                            activeFocusSessionAnchorMs = anchor,
                            activeFocusPlannedSeconds = plannedSec,
                            activeFocusProfileId = profile.id,
                            activeFocusBlockerMode = profile.blockerMode.name,
                            activeFocusAmbientSound = profile.ambientSound.name,
                            activeFocusAmbientVolume = profile.ambientVolume,
                            activeFocusLabel = it.activeFocusLabel.ifBlank { profile.name }
                        )
                    }
                    FocusForegroundService.start(applicationContext)
                }
                syncTileState()
            }
        }
        if (isLocked) {
            unlockAndRun(action)
        } else {
            action()
        }
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        scope.launch {
            val prefs = PreferencesRepository(applicationContext)
            val s = prefs.getSnapshot()
            val profile = FocusProtectionRuntime.activeProfileFor(s)
            tile.label = "EXECUTING FOCUS"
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
                    tile.subtitle = "${profile.name} · $timeStr"
                }
            } else {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = if (s.activeFocusAccumulatedMs > 0L) {
                        "Paused · Tap to resume"
                    } else {
                        "${profile.name} · ${profile.durationMinutes}m"
                    }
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestListeningState(context.applicationContext, ComponentName(context, FocusTileService::class.java))
                }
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

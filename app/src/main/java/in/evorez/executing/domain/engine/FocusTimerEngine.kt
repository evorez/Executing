package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.FocusModeType

object FocusTimerEngine {

    /**
     * Computes exact elapsed milliseconds using persisted start timestamp + accumulated ms,
     * immune to frame drops, rotation, app minimize, or process death.
     */
    fun computeElapsedMillis(
        isRunning: Boolean,
        startEpochMs: Long,
        accumulatedMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long {
        if (!isRunning || startEpochMs <= 0L) return accumulatedMs.coerceAtLeast(0L)
        val delta = (nowEpochMs - startEpochMs).coerceAtLeast(0L)
        return (accumulatedMs + delta).coerceAtLeast(0L)
    }

    fun computeRemainingSeconds(
        mode: FocusModeType,
        plannedSeconds: Int,
        elapsedMillis: Long
    ): Int {
        if (mode == FocusModeType.STOPWATCH) {
            return (elapsedMillis / 1000L).toInt()
        }
        val elapsedSec = (elapsedMillis / 1000L).toInt()
        return (plannedSeconds - elapsedSec).coerceAtLeast(0)
    }

    fun isCountdownFinished(
        mode: FocusModeType,
        plannedSeconds: Int,
        elapsedMillis: Long
    ): Boolean {
        if (mode == FocusModeType.STOPWATCH || plannedSeconds <= 0) return false
        return (elapsedMillis / 1000L) >= plannedSeconds
    }

    fun formatMmSs(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            "%02d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }
}

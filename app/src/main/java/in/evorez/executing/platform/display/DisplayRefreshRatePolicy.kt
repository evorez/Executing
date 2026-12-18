package `in`.evorez.executing.platform.display

/**
 * Pure, deterministic display refresh-rate selection policy.
 *
 * Selects the highest supported same-resolution refresh rate (60/90/120/144Hz+, no artificial
 * 120Hz cap) during normal operation when enabled by user preferences and system health,
 * and steps down to a power-efficient standard rate under battery saver, thermal throttling,
 * Lite Mode, Reduced Motion, or explicit user opt-out.
 */
object DisplayRefreshRatePolicy {

    // Matches android.os.PowerManager.THERMAL_STATUS_MODERATE (API 29+)
    const val THERMAL_STATUS_MODERATE = 2

    data class RefreshRateCandidate(
        val modeId: Int,
        val physicalWidth: Int,
        val physicalHeight: Int,
        val refreshRateHz: Float
    )

    data class RefreshRateEnvironment(
        val highRefreshRatePreferred: Boolean = true,
        val liteMode: Boolean = false,
        val reducedMotion: Boolean = false,
        val isPowerSaveMode: Boolean = false,
        val thermalStatus: Int = 0
    )

    enum class RefreshRateReason {
        HIGHEST_SAME_RES,
        POWER_SAVE_MODE,
        THERMAL_THROTTLED,
        USER_DISABLED,
        LITE_MODE,
        REDUCED_MOTION,
        NO_CANDIDATES
    }

    data class RefreshRateDecision(
        val allowHighRefresh: Boolean,
        val selectedMode: RefreshRateCandidate?,
        val reason: RefreshRateReason
    )

    fun evaluate(
        currentWidth: Int,
        currentHeight: Int,
        supportedModes: List<RefreshRateCandidate>,
        environment: RefreshRateEnvironment
    ): RefreshRateDecision {
        if (supportedModes.isEmpty()) {
            return RefreshRateDecision(
                allowHighRefresh = false,
                selectedMode = null,
                reason = RefreshRateReason.NO_CANDIDATES
            )
        }

        val sameResModes = supportedModes.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }.ifEmpty { supportedModes }

        val blockReason = when {
            environment.isPowerSaveMode -> RefreshRateReason.POWER_SAVE_MODE
            environment.thermalStatus >= THERMAL_STATUS_MODERATE -> RefreshRateReason.THERMAL_THROTTLED
            !environment.highRefreshRatePreferred -> RefreshRateReason.USER_DISABLED
            environment.liteMode -> RefreshRateReason.LITE_MODE
            environment.reducedMotion -> RefreshRateReason.REDUCED_MOTION
            else -> null
        }

        if (blockReason != null) {
            // Step down to a standard ~60Hz same-resolution mode (avoid forcing 90/120/144Hz+)
            val standardMode = sameResModes
                .filter { it.refreshRateHz >= 59f }
                .minByOrNull { it.refreshRateHz }
                ?: sameResModes.minByOrNull { it.refreshRateHz }
            return RefreshRateDecision(
                allowHighRefresh = false,
                selectedMode = standardMode,
                reason = blockReason
            )
        }

        val highestMode = sameResModes.maxByOrNull { it.refreshRateHz }
        return RefreshRateDecision(
            allowHighRefresh = true,
            selectedMode = highestMode,
            reason = RefreshRateReason.HIGHEST_SAME_RES
        )
    }
}

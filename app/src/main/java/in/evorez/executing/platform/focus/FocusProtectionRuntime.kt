package `in`.evorez.executing.platform.focus

import android.content.Context
import android.content.Intent
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusSessionPhase
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates runtime distraction protection decisions (essential exclusions, active profile rules,
 * temporary intentional-opening allowances, and shield launch throttling).
 */
object FocusProtectionRuntime {

    private val temporaryAllowUntilMs = ConcurrentHashMap<String, Long>()
    private val lastShieldLaunchAtMs = ConcurrentHashMap<String, Long>()

    fun grantIntentionalAllowance(packageName: String, durationMinutes: Int, nowMs: Long = System.currentTimeMillis()) {
        if (packageName.isBlank()) return
        val expiresAt = nowMs + durationMinutes.coerceIn(1, 60) * 60_000L
        temporaryAllowUntilMs[packageName] = expiresAt
    }

    fun isTemporarilyAllowed(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = temporaryAllowUntilMs[packageName] ?: return false
        if (nowMs < until) return true
        temporaryAllowUntilMs.remove(packageName)
        return false
    }

    fun clearAllowances() {
        temporaryAllowUntilMs.clear()
        lastShieldLaunchAtMs.clear()
    }

    fun activeProfileFor(settings: AppSettings): FocusProfile {
        val profiles = FocusStoreCodec.decodeProfiles(settings.focusProfilesJson)
        return profiles.firstOrNull { it.id == settings.activeFocusProfileId }
            ?: profiles.first()
    }

    fun shouldBlockPackage(
        settings: AppSettings,
        packageName: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.activeFocusRunning) return false
        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        if (phase != FocusSessionPhase.WORK) return false
        if (FocusEssentialApps.isEssentialPackage(packageName)) return false
        val mode = effectiveBlockerMode(settings)
        if (mode != FocusBlockerMode.STRICT && isTemporarilyAllowed(packageName, nowMs)) return false
        val profile = activeProfileFor(settings)
        return packageName in profile.blockedPackages
    }

    fun effectiveBlockerMode(settings: AppSettings): FocusBlockerMode {
        return runCatching { FocusBlockerMode.valueOf(settings.activeFocusBlockerMode) }
            .getOrElse { activeProfileFor(settings).blockerMode }
    }

    fun launchShieldIfNeeded(
        context: Context,
        packageName: String,
        reason: String = "blocked",
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (packageName.isBlank()) return
        val key = "$packageName|$reason"
        val last = lastShieldLaunchAtMs[key] ?: 0L
        if (nowMs - last < 2_500L) return
        lastShieldLaunchAtMs[key] = nowMs

        val intent = Intent(context, FocusShieldActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            putExtra(FocusShieldActivity.EXTRA_BLOCKED_PACKAGE, packageName)
            putExtra(FocusShieldActivity.EXTRA_REASON, reason)
        }
        runCatching { context.startActivity(intent) }
    }

    fun buildInterruptionEvent(
        packageName: String,
        appLabel: String,
        actionTaken: String,
        note: String = ""
    ): FocusInterruptionEvent = FocusInterruptionEvent(
        timestampMillis = System.currentTimeMillis(),
        packageName = packageName,
        appLabel = appLabel,
        actionTaken = actionTaken,
        note = note
    )
}

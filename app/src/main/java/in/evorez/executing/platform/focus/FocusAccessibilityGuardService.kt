package `in`.evorez.executing.platform.focus

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.model.FocusSessionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Optional, explicitly user-consented Accessibility Guard for real-time distraction blocking
 * and experimental short-form feed detection during active Focus WORK sessions.
 *
 * Privacy guarantees:
 * - Never inspects password fields, keystrokes, notifications, or personal journal text.
 * - Inactive outside active Focus WORK sessions or when the user disables it.
 */
class FocusAccessibilityGuardService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settingsJob: Job? = null

    @Volatile
    private var latestSettings: AppSettings? = null

    @Volatile
    private var lastShortFormTriggerMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val prefs = PreferencesRepository(applicationContext)
        settingsJob?.cancel()
        settingsJob = scope.launch {
            prefs.settingsFlow.collect { latestSettings = it }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val evt = event ?: return
        val pkg = evt.packageName?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val settings = latestSettings ?: return
        if (!settings.activeFocusRunning) return
        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        if (phase != FocusSessionPhase.WORK) return

        // 1. Direct App Blocker
        if (FocusProtectionRuntime.shouldBlockPackage(settings, pkg)) {
            scope.launch {
                val appLabel = FocusCapabilities.resolveAppLabel(applicationContext, pkg)
                val prefs = PreferencesRepository(applicationContext)
                val ev = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, "blocked")
                prefs.update { s ->
                    s.copy(focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev))
                }
            }
            FocusProtectionRuntime.launchShieldIfNeeded(applicationContext, pkg, reason = "blocked")
            return
        }

        // 2. Experimental Opt-In Short-Form Feed Guard (view-id / feed container check only)
        val profile = FocusProtectionRuntime.activeProfileFor(settings)
        val shortFormActive = settings.focusShortFormGuardEnabled || profile.shortFormGuardEnabled
        if (shortFormActive &&
            pkg in FocusEssentialApps.SHORT_FORM_VIDEO_PACKAGES &&
            !FocusProtectionRuntime.isTemporarilyAllowed("$pkg#shortform")
        ) {
            val now = System.currentTimeMillis()
            if (now - lastShortFormTriggerMs < 3_000L) return
            val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
            val detected = containsKnownShortFormContainerId(root, depth = 0)
            if (detected) {
                lastShortFormTriggerMs = now
                scope.launch {
                    val appLabel = FocusCapabilities.resolveAppLabel(applicationContext, pkg)
                    val prefs = PreferencesRepository(applicationContext)
                    val ev = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, "short_form_guard")
                    prefs.update { s ->
                        s.copy(focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev))
                    }
                }
                FocusProtectionRuntime.launchShieldIfNeeded(applicationContext, pkg, reason = "short_form_guard")
            }
        }
    }

    private fun containsKnownShortFormContainerId(node: AccessibilityNodeInfo?, depth: Int): Boolean {
        if (node == null || depth > 5) return false
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        if (viewId.isNotEmpty() && SHORT_FORM_VIEW_ID_TOKENS.any { it in viewId }) {
            return true
        }
        val count = node.childCount.coerceAtMost(10)
        for (i in 0 until count) {
            val child = runCatching { node.getChild(i) }.getOrNull()
            if (containsKnownShortFormContainerId(child, depth + 1)) {
                return true
            }
        }
        return false
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        settingsJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private val SHORT_FORM_VIEW_ID_TOKENS = listOf(
            "reel_viewer",
            "shorts_player",
            "shorts_container",
            "clips_viewer",
            "reels_container",
            "tiktok_feed"
        )
    }
}

package `in`.evorez.executing.platform.focus

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.model.FocusInterventionDecision
import `in`.evorez.executing.domain.model.FocusInterventionKind
import `in`.evorez.executing.domain.model.FocusSessionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

enum class ShortFormInspectResult {
    SHORT_FORM_DETECTED,
    SAFE_NON_SHORT_FORM,
    UNVERIFIED_UI
}

/**
 * Optional, explicitly user-consented Accessibility Guard for voluntary distraction intervention
 * (blocked apps, daily limits/openings/cooldowns, and experimental short-form feed detection).
 *
 * Privacy guarantees:
 * - Inspects ONLY window package names and view resource IDs (`viewIdResourceName`).
 * - NEVER reads typed text, message content, passwords, notifications, or screenshots.
 * - NEVER automates unrelated interactions.
 * - Inactive outside user-configured protection rules or when disabled.
 */
class FocusAccessibilityGuardService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settingsJob: Job? = null

    @Volatile
    private var latestSettings: AppSettings? = null

    @Volatile
    private var lastShortFormTriggerMs: Long = 0L

    @Volatile
    private var lastContentInspectMs: Long = 0L

    @Volatile
    private var lastObservedWindowPackage: String = ""

    @Volatile
    private var lastNonEssentialPackage: String = ""

    @Volatile
    private var lastNonEssentialEnteredAtMs: Long = 0L

    @Volatile
    private var lastNonEssentialExitedAtMs: Long = 0L

    @Volatile
    private var lastLiveLimitCheckAtMs: Long = 0L

    @Volatile
    private var lastUsageStatsRefreshAtMs: Long = 0L

    @Volatile
    private var lastInterventionAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val prefs = PreferencesRepository(applicationContext)
        scope.launch {
            prefs.update { s ->
                if (s.focusAccessibilityGuardEnabled) s else s.copy(focusAccessibilityGuardEnabled = true)
            }
        }
        settingsJob?.cancel()
        settingsJob = scope.launch {
            prefs.settingsFlow.collect { latestSettings = it }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val evt = event ?: return
        val pkg = evt.packageName?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return
        val settings = latestSettings ?: return
        val isWindowChange = evt.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val todayIso = today.toString()

        if (!settings.focusProtectionEnabled) {
            if (isWindowChange) {
                lastObservedWindowPackage = pkg
                lastNonEssentialPackage = ""
                lastNonEssentialEnteredAtMs = 0L
            }
            return
        }

        if (FocusEssentialApps.isEssentialPackage(pkg)) {
            if (isWindowChange && pkg != lastObservedWindowPackage) {
                val prevNonEssential = lastNonEssentialPackage
                val prevEnteredAt = lastNonEssentialEnteredAtMs
                lastObservedWindowPackage = pkg
                // Keep transient notification-shade bounces from clearing active session state,
                // while Shield / Launcher / Settings transitions cleanly end the foreground span.
                if (pkg != "com.android.systemui" && prevNonEssential.isNotEmpty()) {
                    FocusProtectionRuntime.recordForegroundExit(prevNonEssential, now)
                    lastNonEssentialPackage = ""
                    lastNonEssentialEnteredAtMs = 0L
                    lastNonEssentialExitedAtMs = now
                    if (prevEnteredAt > 0L && now > prevEnteredAt) {
                        scope.launch {
                            val prefs = PreferencesRepository(applicationContext)
                            val prevLabel = FocusCapabilities.resolveAppLabel(applicationContext, prevNonEssential)
                            prefs.update { s ->
                                val hist = FocusStoreCodec.decodeUsageHistory(s.focusDailyUsageHistoryJson)
                                val baseLog = hist.firstOrNull { it.dateIso == todayIso }
                                val updated = FocusUsageEngine.recordLiveForegroundDuration(
                                    currentLog = baseLog,
                                    packageName = prevNonEssential,
                                    appLabel = prevLabel,
                                    enteredAtMillis = prevEnteredAt,
                                    exitedAtMillis = now,
                                    today = today
                                )
                                s.copy(focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(s.focusDailyUsageHistoryJson, updated))
                            }
                        }
                    }
                }
            }
            return
        }

        // 1. Track foreground transitions, live usage & real-time app/limit interventions
        if (isWindowChange && pkg != lastObservedWindowPackage) {
            val prevNonEssential = lastNonEssentialPackage
            val prevEnteredAt = lastNonEssentialEnteredAtMs
            lastObservedWindowPackage = pkg

            val isDistinctAppOpen = pkg != prevNonEssential || (now - lastNonEssentialExitedAtMs) > 3_000L
            if (prevNonEssential.isNotEmpty() && prevNonEssential != pkg) {
                FocusProtectionRuntime.recordForegroundExit(prevNonEssential, now)
                lastNonEssentialExitedAtMs = now
            }
            if (isDistinctAppOpen) {
                lastNonEssentialPackage = pkg
                lastNonEssentialEnteredAtMs = now
            }

            val appLabel = FocusCapabilities.resolveAppLabel(applicationContext, pkg)
            val usageHistory = FocusStoreCodec.decodeUsageHistory(settings.focusDailyUsageHistoryJson)
            var currentTodayLog = usageHistory.firstOrNull { it.dateIso == todayIso }
            if (prevNonEssential.isNotEmpty() && prevNonEssential != pkg && prevEnteredAt > 0L && now > prevEnteredAt) {
                val prevLabel = FocusCapabilities.resolveAppLabel(applicationContext, prevNonEssential)
                currentTodayLog = FocusUsageEngine.recordLiveForegroundDuration(
                    currentLog = currentTodayLog,
                    packageName = prevNonEssential,
                    appLabel = prevLabel,
                    enteredAtMillis = prevEnteredAt,
                    exitedAtMillis = now,
                    today = today
                )
            }

            val limits = FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
            val ruleForPkg = limits.firstOrNull { it.packageName == pkg && it.enabled && !it.paused }
            if (ruleForPkg != null &&
                FocusCapabilities.hasUsageStatsPermission(applicationContext) &&
                now - lastUsageStatsRefreshAtMs >= 15_000L
            ) {
                lastUsageStatsRefreshAtMs = now
                val systemDaily = FocusCapabilities.queryDailyUsageFromSystem(applicationContext, today)
                if (systemDaily != null) {
                    val existingMap = currentTodayLog?.entries.orEmpty().associateBy { it.packageName }
                    val merged = systemDaily.entries.map { sys ->
                        val prev = existingMap[sys.packageName]
                        if (prev != null) {
                            sys.copy(
                                usedMillis = maxOf(sys.usedMillis, prev.usedMillis),
                                openCount = maxOf(sys.openCount, prev.openCount),
                                lastOpenedEpochMs = maxOf(sys.lastOpenedEpochMs, prev.lastOpenedEpochMs)
                            )
                        } else {
                            sys
                        }
                    }
                    val mergedFull = merged + existingMap.values.filter { ex -> merged.none { it.packageName == ex.packageName } }
                    currentTodayLog = `in`.evorez.executing.domain.model.FocusDailyUsageLog(
                        dateIso = todayIso,
                        entries = mergedFull.sortedByDescending { it.usedMillis },
                        warnedPackages = currentTodayLog?.warnedPackages.orEmpty()
                    )
                }
            }

            val (updatedLog, openCounted) = if (isDistinctAppOpen) {
                FocusUsageEngine.recordLiveOpenEvent(
                    currentLog = currentTodayLog,
                    packageName = pkg,
                    appLabel = appLabel,
                    nowMillis = now,
                    today = today
                )
            } else {
                (currentTodayLog ?: `in`.evorez.executing.domain.model.FocusDailyUsageLog(dateIso = todayIso)) to false
            }

            val decision = FocusProtectionRuntime.evaluateInterventionForSession(
                settings = settings,
                packageName = pkg,
                nowMs = now,
                nowDateTime = LocalDateTime.now(),
                todayUsageLog = updatedLog
            )

            if (decision.kind != FocusInterventionKind.ALLOW) {
                if (now - lastInterventionAtMs >= 2_500L) {
                    lastInterventionAtMs = now
                    val actionKey = when (decision.kind) {
                        FocusInterventionKind.LIMIT_TIME_REACHED -> "limit_reached"
                        FocusInterventionKind.LIMIT_OPENINGS_REACHED -> "limit_openings"
                        FocusInterventionKind.COOLDOWN_ACTIVE -> "cooldown"
                        else -> "blocked"
                    }
                    scope.launch {
                        val prefs = PreferencesRepository(applicationContext)
                        val ev = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, actionKey, decision.reasonCode)
                        prefs.update { s ->
                            s.copy(
                                focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev),
                                focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(s.focusDailyUsageHistoryJson, updatedLog)
                            )
                        }
                    }
                    FocusProtectionRuntime.dispatchIntervention(
                        context = applicationContext,
                        settings = settings,
                        decision = decision,
                        allowShieldActivityLaunch = true,
                        nowMs = now
                    )
                }
                return
            } else if (openCounted || (prevNonEssential.isNotEmpty() && prevNonEssential != pkg)) {
                // Record deduplicated opening & check approaching-limit warning
                scope.launch {
                    val prefs = PreferencesRepository(applicationContext)
                    val usageEntry = updatedLog.entries.firstOrNull { it.packageName == pkg }
                    var finalLog = updatedLog
                    var warningEvent: `in`.evorez.executing.domain.model.FocusInterruptionEvent? = null
                    if (ruleForPkg != null &&
                        settings.focusLimitWarningEnabled &&
                        FocusUsageEngine.shouldEmitApproachingLimitWarning(ruleForPkg, usageEntry, updatedLog.warnedPackages, today)
                    ) {
                        val limitMin = ruleForPkg.limitMinutesFor(today.dayOfWeek)
                        val usedMin = ((usageEntry?.usedMillis ?: 0L) / 60_000L).toInt()
                        val remaining = (limitMin - usedMin).coerceAtLeast(1)
                        if (FocusProtectionRuntime.postApproachingLimitWarningNotification(applicationContext, settings, pkg, appLabel, remaining)) {
                            finalLog = updatedLog.copy(warnedPackages = updatedLog.warnedPackages + pkg)
                            warningEvent = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, "limit_warning", "${remaining}m left")
                        }
                    }
                    prefs.update { s ->
                        s.copy(
                            focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(s.focusDailyUsageHistoryJson, finalLog),
                            focusInterruptionsJson = warningEvent?.let {
                                FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, it)
                            } ?: s.focusInterruptionsJson
                        )
                    }
                }
            }
        } else if (!isWindowChange &&
            pkg == lastNonEssentialPackage &&
            lastNonEssentialEnteredAtMs > 0L &&
            now - lastLiveLimitCheckAtMs >= 5_000L
        ) {
            // Real-time in-app limit check while staying inside a limited app (never waits 15m for WorkManager)
            lastLiveLimitCheckAtMs = now
            val limits = FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
            val ruleForPkg = limits.firstOrNull { it.packageName == pkg && it.enabled && !it.paused }
            if (ruleForPkg != null) {
                val appLabel = FocusCapabilities.resolveAppLabel(applicationContext, pkg)
                val usageHistory = FocusStoreCodec.decodeUsageHistory(settings.focusDailyUsageHistoryJson)
                val baseLog = usageHistory.firstOrNull { it.dateIso == todayIso }
                val liveLog = FocusUsageEngine.recordLiveForegroundDuration(
                    currentLog = baseLog,
                    packageName = pkg,
                    appLabel = appLabel,
                    enteredAtMillis = lastNonEssentialEnteredAtMs,
                    exitedAtMillis = now,
                    today = today
                )
                val decision = FocusProtectionRuntime.evaluateInterventionForSession(
                    settings = settings,
                    packageName = pkg,
                    nowMs = now,
                    nowDateTime = LocalDateTime.now(),
                    todayUsageLog = liveLog
                )
                if (decision.kind != FocusInterventionKind.ALLOW && now - lastInterventionAtMs >= 2_500L) {
                    lastInterventionAtMs = now
                    lastNonEssentialEnteredAtMs = now
                    scope.launch {
                        val prefs = PreferencesRepository(applicationContext)
                        val ev = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, "limit_reached", decision.reasonCode)
                        prefs.update { s ->
                            s.copy(
                                focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev),
                                focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(s.focusDailyUsageHistoryJson, liveLog)
                            )
                        }
                    }
                    FocusProtectionRuntime.dispatchIntervention(
                        context = applicationContext,
                        settings = settings,
                        decision = decision,
                        allowShieldActivityLaunch = true,
                        nowMs = now
                    )
                    return
                }
            }
        }

        // 2. Experimental Opt-In Short-Form Feed Guard (view-id resource check only; never reads text/messages)
        val profile = FocusProtectionRuntime.activeProfileFor(settings)
        if (!FocusProtectionRuntime.shouldCheckShortFormForPackage(settings, profile, pkg)) return
        if (FocusProtectionRuntime.isTemporarilyAllowed("$pkg#shortform", now)) return
        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        if (settings.activeFocusRunning && phase != FocusSessionPhase.WORK) return

        // Throttle tree inspection to minimize battery & CPU overhead
        if (!isWindowChange && now - lastContentInspectMs < 900L) return
        lastContentInspectMs = now
        if (now - lastShortFormTriggerMs < 3_000L) return

        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
        val viewIds = collectShallowViewIds(root, depth = 0)
        val result = ShortFormViewInspector.inspect(pkg, viewIds)
        when (result) {
            ShortFormInspectResult.SHORT_FORM_DETECTED -> {
                lastShortFormTriggerMs = now
                scope.launch {
                    val appLabel = FocusCapabilities.resolveAppLabel(applicationContext, pkg)
                    val prefs = PreferencesRepository(applicationContext)
                    val ev = FocusProtectionRuntime.buildInterruptionEvent(pkg, appLabel, "short_form_guard")
                    prefs.update { s ->
                        s.copy(
                            focusInterruptionsJson = FocusStoreCodec.appendInterruption(s.focusInterruptionsJson, ev),
                            focusUnverifiedShortFormPackages = s.focusUnverifiedShortFormPackages - pkg
                        )
                    }
                }
                val restriction = FocusStoreCodec.decodeAppRestrictions(settings.focusAppRestrictionsJson)
                    .firstOrNull { it.packageName == pkg }
                val decision = FocusInterventionDecision(
                    kind = FocusInterventionKind.SHORT_FORM_GUARD,
                    packageName = pkg,
                    reasonCode = "short_form_guard",
                    allowIntentionalOpen = restriction?.allowIntentionalOpening ?: true,
                    suggestedDelaySeconds = (restriction?.customDelaySeconds ?: settings.focusIntentionalDelaySeconds).coerceIn(0, 30),
                    suggestedAllowMinutes = (restriction?.customAllowMinutes ?: settings.focusIntentionalAllowMinutes).coerceIn(1, 60)
                )
                FocusProtectionRuntime.dispatchIntervention(
                    context = applicationContext,
                    settings = settings,
                    decision = decision,
                    allowShieldActivityLaunch = true,
                    nowMs = now
                )
            }
            ShortFormInspectResult.UNVERIFIED_UI -> {
                if (pkg !in settings.focusUnverifiedShortFormPackages) {
                    scope.launch {
                        val prefs = PreferencesRepository(applicationContext)
                        prefs.update { s ->
                            s.copy(focusUnverifiedShortFormPackages = (s.focusUnverifiedShortFormPackages + pkg).take(40).toSet())
                        }
                    }
                }
            }
            ShortFormInspectResult.SAFE_NON_SHORT_FORM -> Unit
        }
    }

    private fun collectShallowViewIds(node: AccessibilityNodeInfo?, depth: Int, out: MutableList<String> = mutableListOf()): List<String> {
        if (node == null || depth > 6 || out.size >= 48) return out
        val viewId = node.viewIdResourceName?.trim()?.lowercase()
        if (!viewId.isNullOrEmpty()) {
            out.add(viewId)
        }
        val count = node.childCount.coerceAtMost(12)
        for (i in 0 until count) {
            val child = runCatching { node.getChild(i) }.getOrNull()
            collectShallowViewIds(child, depth + 1, out)
        }
        return out
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        settingsJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}

/**
 * Pure view-ID classifier for experimental short-form detection.
 * Always prioritizes negative safety guards (messaging, search, standard watch player)
 * so ordinary videos and DMs are preserved.
 */
object ShortFormViewInspector {

    private val NEGATIVE_MESSAGING_AND_WATCH_TOKENS = listOf(
        "direct_inbox",
        "direct_thread",
        "message_list",
        "row_thread_composer",
        "composer_edit_text",
        "watch_player",
        "player_fragment_container",
        "inline_player",
        "live_chat",
        "search_edit_text",
        "story_viewer",
        "chat_message"
    )

    private val YOUTUBE_SHORTS_VIEW_TOKENS = listOf(
        "reel_recycler",
        "reel_player_page_container",
        "shorts_player",
        "shorts_container",
        "reel_watch_fragment",
        "reel_viewer"
    )

    private val INSTAGRAM_REELS_VIEW_TOKENS = listOf(
        "clips_viewer",
        "clips_media_viewer",
        "reels_viewer",
        "reel_viewer_root",
        "clips_video_container",
        "reels_container"
    )

    private val OTHER_SHORT_FORM_VIEW_TOKENS = listOf(
        "tiktok_feed",
        "spotlight_player",
        "fb_reels",
        "reels_viewer",
        "shorts_player",
        "clips_viewer"
    )

    fun inspect(packageName: String, rawViewIds: List<String>): ShortFormInspectResult {
        if (packageName !in FocusEssentialApps.SHORT_FORM_VIDEO_PACKAGES) {
            return ShortFormInspectResult.SAFE_NON_SHORT_FORM
        }
        val cleanIds = rawViewIds.map { it.lowercase() }.filter { it.isNotBlank() }
        if (cleanIds.isEmpty()) {
            return ShortFormInspectResult.UNVERIFIED_UI
        }
        if (cleanIds.any { id -> NEGATIVE_MESSAGING_AND_WATCH_TOKENS.any { token -> token in id } }) {
            return ShortFormInspectResult.SAFE_NON_SHORT_FORM
        }
        val positiveTokens = when (packageName) {
            "com.google.android.youtube" -> YOUTUBE_SHORTS_VIEW_TOKENS
            "com.instagram.android" -> INSTAGRAM_REELS_VIEW_TOKENS
            else -> OTHER_SHORT_FORM_VIEW_TOKENS
        }
        return if (cleanIds.any { id -> positiveTokens.any { token -> token in id } }) {
            ShortFormInspectResult.SHORT_FORM_DETECTED
        } else {
            ShortFormInspectResult.SAFE_NON_SHORT_FORM
        }
    }
}

package `in`.evorez.executing.platform.focus

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.model.FocusBlockerMode
import `in`.evorez.executing.domain.model.FocusDailyUsageLog
import `in`.evorez.executing.domain.model.FocusInterruptionEvent
import `in`.evorez.executing.domain.model.FocusInterventionDecision
import `in`.evorez.executing.domain.model.FocusInterventionKind
import `in`.evorez.executing.domain.model.FocusProfile
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.FocusTemporaryAllowance
import `in`.evorez.executing.platform.notifications.NotificationChannels
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates runtime distraction protection decisions:
 * - Essential system/safety exclusions (never blocked)
 * - User-selected allowlists (global & per-profile)
 * - Active Focus blocker modes (Gentle, Balanced, Strict)
 * - Per-app daily limits, opening caps & cooldowns
 * - Temporary intentional-opening allowances & expiration
 * - Compliant shield launch (Accessibility Guard) vs user-visible notification intervention (Usage-only)
 */
object FocusProtectionRuntime {

    private const val INTERVENTION_NOTIFICATION_BASE_ID = 9300
    private const val LIMIT_WARNING_NOTIFICATION_BASE_ID = 9600

    private val temporaryAllowances = ConcurrentHashMap<String, FocusTemporaryAllowance>()
    private val lastAllowanceGrantedAtMs = ConcurrentHashMap<String, Long>()
    private val lastForegroundExitAtMs = ConcurrentHashMap<String, Long>()
    private val lastShieldLaunchAtMs = ConcurrentHashMap<String, Long>()
    private val lastReminderNotifAtMs = ConcurrentHashMap<String, Long>()

    fun recordForegroundExit(packageName: String, nowMs: Long = System.currentTimeMillis()) {
        if (packageName.isBlank()) return
        lastForegroundExitAtMs[packageName] = nowMs
    }

    fun grantIntentionalAllowance(
        packageName: String,
        durationMinutes: Int,
        nowMs: Long = System.currentTimeMillis(),
        reason: String = ""
    ) {
        if (packageName.isBlank()) return
        val safeMinutes = durationMinutes.coerceIn(1, 60)
        val expiresAt = nowMs + safeMinutes * 60_000L
        temporaryAllowances[packageName] = FocusTemporaryAllowance(
            targetKey = packageName,
            grantedAtMs = nowMs,
            expiresAtMs = expiresAt,
            durationMinutes = safeMinutes,
            reason = reason
        )
        lastAllowanceGrantedAtMs[packageName] = nowMs
    }

    fun getTemporaryAllowance(
        packageName: String,
        nowMs: Long = System.currentTimeMillis()
    ): FocusTemporaryAllowance? {
        val grant = temporaryAllowances[packageName] ?: return null
        if (nowMs < grant.expiresAtMs) return grant
        temporaryAllowances.remove(packageName)
        return null
    }

    fun isTemporarilyAllowed(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        getTemporaryAllowance(packageName, nowMs) != null

    fun revokeTemporaryAllowance(packageName: String) {
        if (packageName.isBlank()) return
        temporaryAllowances.remove(packageName)
        temporaryAllowances.remove("$packageName#shortform")
    }

    fun clearAllowances() {
        temporaryAllowances.clear()
        lastAllowanceGrantedAtMs.clear()
        lastForegroundExitAtMs.clear()
        lastShieldLaunchAtMs.clear()
        lastReminderNotifAtMs.clear()
    }

    private fun resolveCooldownAnchorMs(
        packageName: String,
        usageLastOpenedMs: Long?,
        nowMs: Long
    ): Long? {
        val allowanceAnchor = lastAllowanceGrantedAtMs[packageName] ?: 0L
        val exitAnchor = lastForegroundExitAtMs[packageName] ?: 0L
        val priorOpenAnchor = usageLastOpenedMs?.takeIf { it in 1L until (nowMs - 3_000L) } ?: 0L
        return maxOf(allowanceAnchor, exitAnchor, priorOpenAnchor).takeIf { it > 0L }
    }

    fun activeProfileFor(settings: AppSettings): FocusProfile {
        val profiles = FocusStoreCodec.decodeProfiles(settings.focusProfilesJson)
        return profiles.firstOrNull { it.id == settings.activeFocusProfileId }
            ?: profiles.first()
    }

    fun isAppAllowlisted(
        settings: AppSettings,
        profile: FocusProfile,
        packageName: String
    ): Boolean {
        if (FocusEssentialApps.isEssentialPackage(packageName)) return true
        return packageName in settings.focusAllowedPackages || packageName in profile.allowedPackages
    }

    fun shouldBlockPackage(
        settings: AppSettings,
        packageName: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.focusProtectionEnabled) return false
        if (!settings.activeFocusRunning) return false
        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        if (phase != FocusSessionPhase.WORK) return false
        val profile = activeProfileFor(settings)
        if (isAppAllowlisted(settings, profile, packageName)) return false
        val restrictions = FocusStoreCodec.decodeAppRestrictions(settings.focusAppRestrictionsJson)
        val appConfig = restrictions.firstOrNull { it.packageName == packageName }
        if (appConfig?.shortFormOnly == true) return false
        val mode = effectiveBlockerMode(settings)
        if (mode != FocusBlockerMode.STRICT && isTemporarilyAllowed(packageName, nowMs)) return false
        return packageName in profile.blockedPackages
    }

    fun shouldCheckShortFormForPackage(
        settings: AppSettings,
        profile: FocusProfile,
        packageName: String
    ): Boolean {
        if (!settings.focusProtectionEnabled) return false
        if (packageName !in FocusEssentialApps.SHORT_FORM_VIDEO_PACKAGES) return false
        if (isAppAllowlisted(settings, profile, packageName)) return false

        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        if (settings.activeFocusRunning && phase != FocusSessionPhase.WORK) return false

        val enabledByFocusOrGlobal = settings.focusShortFormGuardEnabled ||
            (settings.activeFocusRunning && profile.shortFormGuardEnabled)
        if (!enabledByFocusOrGlobal) return false

        return when (packageName) {
            "com.google.android.youtube" -> settings.focusShortFormYouTubeEnabled
            "com.instagram.android" -> settings.focusShortFormInstagramEnabled
            else -> settings.focusShortFormOtherEnabled
        }
    }

    /**
     * P5 entitlement check wrapper. The Distraction Shield is a Premium capability; a Free workspace
     * must never be blocked, prompted, or interrupted. Kept outside [evaluatePackageIntervention] so
     * the pure decision logic stays testable without an entitlement fixture.
     */
    fun evaluateInterventionForSession(
        settings: AppSettings,
        packageName: String,
        nowMs: Long = System.currentTimeMillis(),
        nowDateTime: LocalDateTime = LocalDateTime.now(),
        todayUsageLog: FocusDailyUsageLog? = null
    ): FocusInterventionDecision {
        if (!`in`.evorez.executing.domain.entitlement.FocusPremiumPolicy.canUseDistractionShield()) {
            return FocusInterventionDecision(kind = FocusInterventionKind.ALLOW, packageName = packageName)
        }
        return evaluatePackageIntervention(
            settings = settings,
            packageName = packageName,
            nowMs = nowMs,
            nowDateTime = nowDateTime,
            todayUsageLog = todayUsageLog
        )
    }

    fun evaluatePackageIntervention(
        settings: AppSettings,
        packageName: String,
        nowMs: Long = System.currentTimeMillis(),
        nowDateTime: LocalDateTime = LocalDateTime.now(),
        todayUsageLog: FocusDailyUsageLog? = null
    ): FocusInterventionDecision {
        if (!settings.focusProtectionEnabled || packageName.isBlank()) {
            return FocusInterventionDecision(kind = FocusInterventionKind.ALLOW, packageName = packageName)
        }
        val profile = activeProfileFor(settings)
        if (isAppAllowlisted(settings, profile, packageName)) {
            return FocusInterventionDecision(kind = FocusInterventionKind.ALLOW, packageName = packageName)
        }

        val restrictions = FocusStoreCodec.decodeAppRestrictions(settings.focusAppRestrictionsJson)
        val appConfig = restrictions.firstOrNull { it.packageName == packageName }
        val limits = FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
        val limitRule = limits.firstOrNull { it.packageName == packageName }
        val usageEntry = todayUsageLog?.entries?.firstOrNull { it.packageName == packageName }
        val schedules = FocusStoreCodec.decodeSchedules(settings.focusSchedulesJson)

        val phase = runCatching { FocusSessionPhase.valueOf(settings.activeFocusPhase) }
            .getOrDefault(FocusSessionPhase.WORK)
        val blockerMode = effectiveBlockerMode(settings)
        val isFocusWork = settings.activeFocusRunning && phase == FocusSessionPhase.WORK

        val delaySec = (appConfig?.customDelaySeconds ?: settings.focusIntentionalDelaySeconds).coerceIn(0, 30)
        val allowMin = (appConfig?.customAllowMinutes ?: settings.focusIntentionalAllowMinutes).coerceIn(1, 60)

        // 1. Evaluate active Focus WORK app blocker first
        if (isFocusWork && packageName in profile.blockedPackages && appConfig?.shortFormOnly != true) {
            val tempAllowed = blockerMode != FocusBlockerMode.STRICT && isTemporarilyAllowed(packageName, nowMs)
            if (!tempAllowed) {
                val intentionalAllowedForApp = when (blockerMode) {
                    FocusBlockerMode.STRICT -> false
                    FocusBlockerMode.GENTLE -> appConfig?.allowIntentionalOpening ?: true
                    FocusBlockerMode.BALANCED -> {
                        val listOk = profile.intentionalOpeningPackages.isEmpty() ||
                            packageName in profile.intentionalOpeningPackages
                        listOk && (appConfig?.allowIntentionalOpening ?: true)
                    }
                }
                val limitDecision = FocusUsageEngine.evaluateLimitIntervention(
                    packageName = packageName,
                    rule = limitRule,
                    restrictionConfig = appConfig,
                    usageEntry = usageEntry,
                    lastAllowedAtMs = resolveCooldownAnchorMs(packageName, usageEntry?.lastOpenedEpochMs, nowMs),
                    nowEpochMs = nowMs,
                    nowDateTime = nowDateTime,
                    focusRunning = settings.activeFocusRunning,
                    focusLimitDuringFocus = settings.focusLimitDuringFocus,
                    focusLimitDuringSchedules = settings.focusLimitDuringSchedules,
                    focusLimitAllDayEnabled = settings.focusLimitAllDayEnabled,
                    schedules = schedules,
                    skippedScheduleKeys = settings.focusSkippedScheduleKeys,
                    globalCooldownSeconds = settings.focusOpenCooldownSeconds,
                    defaultDelaySeconds = settings.focusIntentionalDelaySeconds,
                    defaultAllowMinutes = settings.focusIntentionalAllowMinutes
                )
                val limitHardBlocksAllowance = limitDecision.kind == FocusInterventionKind.LIMIT_TIME_REACHED ||
                    limitDecision.kind == FocusInterventionKind.LIMIT_OPENINGS_REACHED ||
                    limitDecision.kind == FocusInterventionKind.COOLDOWN_ACTIVE
                return FocusInterventionDecision(
                    kind = FocusInterventionKind.BLOCK_FOCUS,
                    packageName = packageName,
                    reasonCode = if (limitHardBlocksAllowance) limitDecision.reasonCode else "blocked",
                    remainingMinutes = limitDecision.remainingMinutes,
                    openCountToday = usageEntry?.openCount ?: 0,
                    maxOpeningsToday = limitRule?.maxDailyOpenings?.takeIf { it > 0 },
                    cooldownRemainingSeconds = limitDecision.cooldownRemainingSeconds,
                    allowIntentionalOpen = intentionalAllowedForApp && !limitHardBlocksAllowance,
                    suggestedDelaySeconds = delaySec,
                    suggestedAllowMinutes = allowMin
                )
            }
        }

        // 2. Evaluate Daily Limits & Cooldowns (if not currently inside an active temporary allowance)
        if (isTemporarilyAllowed(packageName, nowMs)) {
            return FocusInterventionDecision(
                kind = FocusInterventionKind.ALLOW,
                packageName = packageName,
                allowIntentionalOpen = appConfig?.allowIntentionalOpening ?: true,
                suggestedDelaySeconds = delaySec,
                suggestedAllowMinutes = allowMin
            )
        }
        return FocusUsageEngine.evaluateLimitIntervention(
            packageName = packageName,
            rule = limitRule,
            restrictionConfig = appConfig,
            usageEntry = usageEntry,
            lastAllowedAtMs = resolveCooldownAnchorMs(packageName, usageEntry?.lastOpenedEpochMs, nowMs),
            nowEpochMs = nowMs,
            nowDateTime = nowDateTime,
            focusRunning = settings.activeFocusRunning,
            focusLimitDuringFocus = settings.focusLimitDuringFocus,
            focusLimitDuringSchedules = settings.focusLimitDuringSchedules,
            focusLimitAllDayEnabled = settings.focusLimitAllDayEnabled,
            schedules = schedules,
            skippedScheduleKeys = settings.focusSkippedScheduleKeys,
            globalCooldownSeconds = settings.focusOpenCooldownSeconds,
            defaultDelaySeconds = settings.focusIntentionalDelaySeconds,
            defaultAllowMinutes = settings.focusIntentionalAllowMinutes
        )
    }

    fun effectiveBlockerMode(settings: AppSettings): FocusBlockerMode {
        return runCatching { FocusBlockerMode.valueOf(settings.activeFocusBlockerMode) }
            .getOrElse { activeProfileFor(settings).blockerMode }
    }

    /**
     * Dispatches either the full-screen Shield (when called from a foreground-capable consented
     * context such as Accessibility Guard) or a compliant user-visible notification intervention
     * when running from background without Accessibility (never bypassing Android BAL restrictions).
     */
    fun dispatchIntervention(
        context: Context,
        settings: AppSettings,
        decision: FocusInterventionDecision,
        allowShieldActivityLaunch: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (decision.kind == FocusInterventionKind.ALLOW || decision.packageName.isBlank()) return
        if (!`in`.evorez.executing.domain.entitlement.FocusPremiumPolicy.canUseDistractionShield()) return
        val reason = when (decision.kind) {
            FocusInterventionKind.SHORT_FORM_GUARD -> "short_form_guard"
            FocusInterventionKind.LIMIT_TIME_REACHED -> "daily_limit"
            FocusInterventionKind.LIMIT_OPENINGS_REACHED -> "daily_openings"
            FocusInterventionKind.COOLDOWN_ACTIVE -> "cooldown"
            else -> decision.reasonCode.ifBlank { "blocked" }
        }
        if (allowShieldActivityLaunch) {
            launchShieldIfNeeded(
                context = context,
                packageName = decision.packageName,
                reason = reason,
                decision = decision,
                nowMs = nowMs
            )
        } else {
            postCompliantReminderNotification(
                context = context,
                settings = settings,
                decision = decision,
                reason = reason,
                nowMs = nowMs
            )
        }
    }

    fun launchShieldIfNeeded(
        context: Context,
        packageName: String,
        reason: String = "blocked",
        nowMs: Long = System.currentTimeMillis()
    ) {
        launchShieldIfNeeded(context, packageName, reason, decision = null, nowMs = nowMs)
    }

    fun launchShieldIfNeeded(
        context: Context,
        packageName: String,
        reason: String = "blocked",
        decision: FocusInterventionDecision? = null,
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
            if (decision != null) {
                putExtra(FocusShieldActivity.EXTRA_OPEN_COUNT, decision.openCountToday)
                putExtra(FocusShieldActivity.EXTRA_MAX_OPENS, decision.maxOpeningsToday ?: 0)
                putExtra(FocusShieldActivity.EXTRA_REMAINING_MINUTES, decision.remainingMinutes ?: -1)
                putExtra(FocusShieldActivity.EXTRA_COOLDOWN_SECONDS, decision.cooldownRemainingSeconds)
                putExtra(FocusShieldActivity.EXTRA_ALLOW_INTENTIONAL, decision.allowIntentionalOpen)
                putExtra(FocusShieldActivity.EXTRA_DELAY_SECONDS, decision.suggestedDelaySeconds)
                putExtra(FocusShieldActivity.EXTRA_ALLOW_MINUTES, decision.suggestedAllowMinutes)
            }
        }
        runCatching { context.startActivity(intent) }
    }

    fun postCompliantReminderNotification(
        context: Context,
        settings: AppSettings,
        decision: FocusInterventionDecision,
        reason: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!NotificationChannels.hasNotificationPermission(context)) return false
        val hasPostPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!hasPostPerm) return false

        val throttleKey = "${decision.packageName}|$reason"
        val last = lastReminderNotifAtMs[throttleKey] ?: 0L
        if (nowMs - last < 60_000L) return false
        lastReminderNotifAtMs[throttleKey] = nowMs

        val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
        val appLabel = FocusCapabilities.resolveAppLabel(context, decision.packageName)
        val title = if (hideDetails) {
            "Focus Guard Reminder"
        } else when (decision.kind) {
            FocusInterventionKind.LIMIT_TIME_REACHED -> "$appLabel daily limit reached"
            FocusInterventionKind.LIMIT_OPENINGS_REACHED -> "$appLabel opening limit reached"
            FocusInterventionKind.COOLDOWN_ACTIVE -> "$appLabel cooling down"
            else -> "Return to Focus"
        }
        val body = if (hideDetails) {
            "Tap to open EXECUTING Focus."
        } else when (decision.kind) {
            FocusInterventionKind.LIMIT_TIME_REACHED -> "Your daily allowance is complete. Tap to pause or review limits."
            FocusInterventionKind.LIMIT_OPENINGS_REACHED -> "${decision.openCountToday}/${decision.maxOpeningsToday ?: decision.openCountToday} opens used today."
            FocusInterventionKind.COOLDOWN_ACTIVE -> "Available again in ${decision.cooldownRemainingSeconds}s."
            else -> "$appLabel is paused in your active Focus profile. Tap to return to Focus."
        }

        return runCatching {
            NotificationChannels.ensureCreated(context)
            val shieldIntent = Intent(context, FocusShieldActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(FocusShieldActivity.EXTRA_BLOCKED_PACKAGE, decision.packageName)
                putExtra(FocusShieldActivity.EXTRA_REASON, reason)
                putExtra(FocusShieldActivity.EXTRA_OPEN_COUNT, decision.openCountToday)
                putExtra(FocusShieldActivity.EXTRA_MAX_OPENS, decision.maxOpeningsToday ?: 0)
                putExtra(FocusShieldActivity.EXTRA_REMAINING_MINUTES, decision.remainingMinutes ?: -1)
                putExtra(FocusShieldActivity.EXTRA_COOLDOWN_SECONDS, decision.cooldownRemainingSeconds)
                putExtra(FocusShieldActivity.EXTRA_ALLOW_INTENTIONAL, decision.allowIntentionalOpen)
                putExtra(FocusShieldActivity.EXTRA_DELAY_SECONDS, decision.suggestedDelaySeconds)
                putExtra(FocusShieldActivity.EXTRA_ALLOW_MINUTES, decision.suggestedAllowMinutes)
            }
            val notifId = INTERVENTION_NOTIFICATION_BASE_ID + (decision.packageName.hashCode() and 0x00FF)
            val shieldPi = PendingIntent.getActivity(
                context,
                notifId,
                shieldIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, NotificationChannels.FOCUS_ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_executing)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(shieldPi)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(if (hideDetails) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                .build()
            NotificationManagerCompat.from(context).notify(notifId, notif)
            true
        }.getOrDefault(false)
    }

    fun postApproachingLimitWarningNotification(
        context: Context,
        settings: AppSettings,
        packageName: String,
        appLabel: String,
        remainingMinutes: Int
    ): Boolean {
        if (!settings.focusLimitWarningEnabled || !NotificationChannels.hasNotificationPermission(context)) return false
        val hasPostPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!hasPostPerm) return false

        val hideDetails = settings.hideNotificationContent || settings.appLockEnabled
        val notifId = LIMIT_WARNING_NOTIFICATION_BASE_ID + (packageName.hashCode() and 0x00FF)
        return runCatching {
            NotificationChannels.ensureCreated(context)
            val openPi = FocusTileService.openFocusActivityIntent(context)
            val notif = NotificationCompat.Builder(context, NotificationChannels.FOCUS_ALERT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_executing)
                .setContentTitle(if (hideDetails) "App limit reminder" else "$appLabel limit approaching")
                .setContentText(if (hideDetails) "Open EXECUTING to review daily limits." else "${remainingMinutes.coerceAtLeast(1)}m remaining today.")
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(if (hideDetails) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
                .build()
            NotificationManagerCompat.from(context).notify(notifId, notif)
            true
        }.getOrDefault(false)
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

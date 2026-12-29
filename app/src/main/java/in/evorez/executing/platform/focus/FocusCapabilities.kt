package `in`.evorez.executing.platform.focus

import android.app.AppOpsManager
import android.app.StatusBarManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import `in`.evorez.executing.R
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.DailyUsageComputationResult
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import `in`.evorez.executing.domain.engine.UsageEventKind
import `in`.evorez.executing.domain.engine.UsageTimelineEvent
import `in`.evorez.executing.domain.model.FocusCapabilitySnapshot
import `in`.evorez.executing.domain.model.FocusCapabilityStatus
import `in`.evorez.executing.domain.model.FocusDailyUsageLog
import `in`.evorez.executing.domain.model.FocusInstalledAppInfo
import `in`.evorez.executing.domain.model.FocusProtectionReadiness
import `in`.evorez.executing.platform.notifications.NotificationChannels
import java.time.LocalDate
import java.time.ZoneId

object FocusCapabilities {

    private val iconCache = LruCache<String, ImageBitmap>(72)

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }.getOrDefault(AppOpsManager.MODE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }.getOrDefault(AppOpsManager.MODE_DEFAULT)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(context: Context): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    /**
     * The Focus Shield is an overlay window ("Display over other apps"), not an Accessibility
     * service. Owner decision 2026-12-24: the Accessibility grant is removed outright — it is the
     * most invasive permission on Android and breaks banking apps once granted.
     *
     * Capability trade-off, stated honestly: an overlay can cover a distracting app and offer the
     * way back, but the OS does not let a normal app force-close another app's process.
     */
    fun isShieldOverlayGranted(context: Context): Boolean = hasOverlayPermission(context)

    fun snapshot(
        context: Context,
        @Suppress("UNUSED_PARAMETER") shortFormOptIn: Boolean,
        settings: AppSettings? = null
    ): FocusCapabilitySnapshot {
        val usage = hasUsageStatsPermission(context)
        val shield = hasOverlayPermission(context)
        val notif = NotificationChannels.hasNotificationPermission(context)
        // Overlay ("Display over other apps") exists on every supported API level (minSdk 26).
        val supportsOverlayShield = true
        val supportsUsageStats = runCatching {
            context.getSystemService(Context.USAGE_STATS_SERVICE) != null
        }.getOrDefault(true)
        val supportsTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { context.getSystemService(StatusBarManager::class.java) != null }.getOrDefault(false)
        } else {
            true
        }

        val protectionEnabled = settings?.focusProtectionEnabled ?: true
        val profiles = settings?.let { FocusStoreCodec.decodeProfiles(it.focusProfilesJson) }.orEmpty()
        val activeProfile = profiles.firstOrNull { it.id == settings?.activeFocusProfileId }
        val limits = settings?.let { FocusStoreCodec.decodeAppLimits(it.focusAppLimitsJson) }.orEmpty()
        val hasConfiguredRules = (activeProfile?.blockedPackages?.isNotEmpty() == true) ||
            limits.any { it.enabled && !it.paused }
        val expectedShieldButMissing = settings?.focusShieldOverlayEnabled == true && !shield

        val (readiness, reason) = when {
            !protectionEnabled -> FocusProtectionReadiness.DISABLED to
                "Focus distraction protection is turned off by user."
            !supportsUsageStats -> FocusProtectionReadiness.UNSUPPORTED to
                "This device does not expose Usage Access, so foreground apps cannot be observed."
            expectedShieldButMissing && !usage -> FocusProtectionReadiness.INTERRUPTED to
                "Display over other apps was switched off. Grant it again to cover distracting apps."
            expectedShieldButMissing && usage -> FocusProtectionReadiness.INTERRUPTED to
                "Shield overlay is off; Usage Access reminder notifications are still running."
            shield && usage -> FocusProtectionReadiness.ACTIVE_PROTECTION to
                "Shield overlay is active. Distracting apps are covered with a way back to Focus."
            usage && notif -> FocusProtectionReadiness.REMINDER_ONLY to
                "Usage Access is granted but the overlay is not; you get reminder notifications only."
            usage && !notif -> FocusProtectionReadiness.PERMISSION_REQUIRED to
                "Grant Notifications or Display over other apps so interventions can be shown."
            hasConfiguredRules -> FocusProtectionReadiness.PERMISSION_REQUIRED to
                "Grant Usage Access + Display over other apps so the shield can work."
            else -> FocusProtectionReadiness.PERMISSION_REQUIRED to
                "Optional permissions are not yet granted."
        }

        val blockerStatus = when {
            !supportsUsageStats -> FocusCapabilityStatus.UNSUPPORTED
            shield -> FocusCapabilityStatus.ACTIVE
            else -> FocusCapabilityStatus.REQUIRES_PERMISSION
        }
        val intentionalStatus = blockerStatus
        // Short-form (Reels/Shorts) detection needed the Accessibility view tree; both the grant and
        // the feature are gone as of 2026-12-24.
        val shortFormStatus = FocusCapabilityStatus.UNSUPPORTED

        return FocusCapabilitySnapshot(
            hasUsageStatsPermission = usage,
            hasOverlayPermission = shield,
            isShieldOverlayGranted = shield,
            hasNotificationPermission = notif,
            supportsShieldOverlay = supportsOverlayShield,
            supportsUsageStats = supportsUsageStats,
            supportsQuickSettingsTile = supportsTile,
            appBlockerStatus = blockerStatus,
            intentionalOpeningStatus = intentionalStatus,
            shortFormFeedStatus = shortFormStatus,
            protectionReadiness = readiness,
            protectionReadinessReason = reason,
            canDisplayCompliantReminderNotification = notif
        )
    }

    fun queryLaunchableApps(context: Context): List<FocusInstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .asSequence()
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrNull()?.trim().orEmpty().ifEmpty { pkg }
                val essential = FocusEssentialApps.isEssentialPackage(pkg)
                if (essential) return@mapNotNull null
                FocusInstalledAppInfo(
                    packageName = pkg,
                    appLabel = label,
                    isSuggestedDistraction = FocusEssentialApps.isSuggestedDistraction(pkg, label),
                    isEssentialExcluded = false,
                    category = FocusUsageEngine.categorizePackage(pkg, label),
                    isBrowser = FocusEssentialApps.isBrowserPackage(pkg)
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<FocusInstalledAppInfo> { it.isSuggestedDistraction }
                    .thenBy { it.appLabel.lowercase() }
            )
            .toList()
    }

    fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
        if (packageName.isBlank()) return null
        iconCache.get(packageName)?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val width = drawable.intrinsicWidth.coerceIn(32, 96)
                val height = drawable.intrinsicHeight.coerceIn(32, 96)
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
                bmp
            }
            val img = bitmap.asImageBitmap()
            iconCache.put(packageName, img)
            img
        }.getOrNull()
    }

    fun resolveAppLabel(context: Context, packageName: String): String {
        if (packageName.isBlank()) return "App"
        val pm = context.packageManager
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info).toString().ifBlank { packageName }
        }.getOrDefault(packageName)
    }

    fun queryCurrentForegroundPackage(context: Context): String? {
        if (!hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = end - 12_000L
        val events = runCatching { usm.queryEvents(start, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumed && event.timeStamp >= latestTime && !event.packageName.isNullOrBlank()) {
                latestTime = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    /**
     * Queries local Android UsageEvents strictly after consent ([hasUsageStatsPermission]).
     * Returns null if permission is missing or revoked — never fabricates usage statistics.
     */
    fun queryDailyUsageFromSystem(
        context: Context,
        targetDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): DailyUsageComputationResult? {
        if (!hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val dayStartMs = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val nextDayStartMs = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryStart = (dayStartMs - 6 * 3_600_000L).coerceAtLeast(0L)
        val queryEnd = minOf(nextDayStartMs, nowMillis)
        if (queryEnd <= dayStartMs) {
            return DailyUsageComputationResult(dateIso = targetDate.toString(), entries = emptyList(), totalForegroundMillis = 0L)
        }
        val usageEvents = runCatching { usm.queryEvents(queryStart, queryEnd) }.getOrNull() ?: return null
        val rawEvent = UsageEvents.Event()
        val timeline = mutableListOf<UsageTimelineEvent>()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(rawEvent)
            val pkg = rawEvent.packageName.orEmpty()
            val kind = mapUsageEventKind(rawEvent.eventType) ?: continue
            timeline.add(
                UsageTimelineEvent(
                    packageName = pkg,
                    timestampMillis = rawEvent.timeStamp,
                    kind = kind,
                    className = rawEvent.className.orEmpty()
                )
            )
        }
        val labelCache = HashMap<String, String>()
        return FocusUsageEngine.computeDailyUsage(
            events = timeline,
            targetDate = targetDate,
            zoneId = zoneId,
            nowMillis = nowMillis,
            labelResolver = { pkg -> labelCache.getOrPut(pkg) { resolveAppLabel(context, pkg) } }
        )
    }

    private fun mapUsageEventKind(eventType: Int): UsageEventKind? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> return UsageEventKind.FOREGROUND_RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> return UsageEventKind.FOREGROUND_PAUSED
                UsageEvents.Event.DEVICE_SHUTDOWN -> return UsageEventKind.DEVICE_SHUTDOWN
                UsageEvents.Event.DEVICE_STARTUP -> return UsageEventKind.DEVICE_STARTUP
            }
        } else {
            @Suppress("DEPRECATION")
            when (eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> return UsageEventKind.FOREGROUND_RESUMED
                UsageEvents.Event.MOVE_TO_BACKGROUND -> return UsageEventKind.FOREGROUND_PAUSED
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            when (eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> return UsageEventKind.SCREEN_INTERACTIVE
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> return UsageEventKind.SCREEN_NON_INTERACTIVE
            }
        }
        return null
    }

    /**
     * Synchronizes today's real local Android usage stats into PreferencesDataStore if Usage Access
     * is granted. Preserves locally observed opening counts when higher or merges cleanly, and never
     * fabricates statistics when permission is revoked.
     */
    suspend fun syncTodayUsageToPreferences(
        context: Context,
        prefs: PreferencesRepository,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FocusDailyUsageLog? {
        val computed = queryDailyUsageFromSystem(context, today, zoneId) ?: return null
        val cur = prefs.getSnapshot()
        val existingToday = FocusStoreCodec.decodeUsageHistory(cur.focusDailyUsageHistoryJson)
            .firstOrNull { it.dateIso == computed.dateIso }
        val log = FocusDailyUsageLog(
            dateIso = computed.dateIso,
            entries = computed.entries,
            warnedPackages = existingToday?.warnedPackages ?: emptySet()
        )
        prefs.update { s ->
            s.copy(
                focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(
                    s.focusDailyUsageHistoryJson,
                    log
                )
            )
        }
        return log
    }

    fun openUsageAccessSettings(context: Context) {
        val specific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val generic = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(specific) }
            .recoverCatching { context.startActivity(generic) }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openShieldOverlaySettings(context: Context) {
        openOverlaySettings(context)
    }

    fun requestAddQuickSettingsTile(context: Context, onResult: (String) -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sbm = context.getSystemService(StatusBarManager::class.java)
            if (sbm != null) {
                runCatching {
                    sbm.requestAddTileService(
                        ComponentName(context, FocusTileService::class.java),
                        "EXECUTING FOCUS",
                        Icon.createWithResource(context, R.drawable.ic_stat_executing),
                        context.mainExecutor
                    ) { resultCode ->
                        val msg = when (resultCode) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                "EXECUTING FOCUS tile added to Quick Settings"
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                "EXECUTING FOCUS tile is already in Quick Settings"
                            else ->
                                "Swipe down Quick Settings -> Edit to pin EXECUTING FOCUS"
                        }
                        onResult(msg)
                    }
                    return
                }
            }
        }
        onResult("Swipe down twice from the status bar -> Edit -> drag EXECUTING FOCUS into Quick Settings.")
    }
}

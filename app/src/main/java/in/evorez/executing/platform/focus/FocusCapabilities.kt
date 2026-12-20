package `in`.evorez.executing.platform.focus

import android.app.AppOpsManager
import android.app.StatusBarManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import `in`.evorez.executing.R
import `in`.evorez.executing.domain.engine.FocusEssentialApps
import `in`.evorez.executing.domain.model.FocusCapabilitySnapshot
import `in`.evorez.executing.domain.model.FocusCapabilityStatus
import `in`.evorez.executing.domain.model.FocusInstalledAppInfo
import `in`.evorez.executing.platform.notifications.NotificationChannels

object FocusCapabilities {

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

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, FocusAccessibilityGuardService::class.java).flattenToString()
        val enabled = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun snapshot(context: Context, shortFormOptIn: Boolean): FocusCapabilitySnapshot {
        val usage = hasUsageStatsPermission(context)
        val overlay = hasOverlayPermission(context)
        val a11y = isAccessibilityServiceEnabled(context)
        val notif = NotificationChannels.hasNotificationPermission(context)
        val supportsA11y = runCatching {
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).resolveActivity(context.packageManager) != null
        }.getOrDefault(true)
        val supportsTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { context.getSystemService(StatusBarManager::class.java) != null }.getOrDefault(false)
        } else {
            true
        }

        val blockerStatus = when {
            a11y || usage -> FocusCapabilityStatus.ACTIVE
            else -> FocusCapabilityStatus.REQUIRES_PERMISSION
        }
        val intentionalStatus = if (a11y || usage) {
            FocusCapabilityStatus.ACTIVE
        } else {
            FocusCapabilityStatus.REQUIRES_PERMISSION
        }
        val shortFormStatus = when {
            !a11y -> FocusCapabilityStatus.REQUIRES_PERMISSION
            shortFormOptIn -> FocusCapabilityStatus.EXPERIMENTAL
            else -> FocusCapabilityStatus.EXPERIMENTAL
        }

        return FocusCapabilitySnapshot(
            hasUsageStatsPermission = usage,
            hasOverlayPermission = overlay,
            isAccessibilityServiceEnabled = a11y,
            hasNotificationPermission = notif,
            supportsAccessibility = supportsA11y,
            supportsQuickSettingsTile = supportsTile,
            appBlockerStatus = blockerStatus,
            intentionalOpeningStatus = intentionalStatus,
            shortFormFeedStatus = shortFormStatus,
            websiteProtectionStatus = FocusCapabilityStatus.POLICY_BOUNDED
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
                    isEssentialExcluded = false
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<FocusInstalledAppInfo> { it.isSuggestedDistraction }
                    .thenBy { it.appLabel.lowercase() }
            )
            .toList()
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
        val event = android.app.usage.UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResumed && event.timeStamp >= latestTime && !event.packageName.isNullOrBlank()) {
                latestTime = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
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

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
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

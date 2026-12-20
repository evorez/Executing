package `in`.evorez.executing.platform.focus

import android.content.Context
import android.os.PowerManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.FocusStoreCodec
import `in`.evorez.executing.domain.engine.FocusUsageEngine
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Battery-conscious periodic WorkManager sync (minimum 15-minute interval) that refreshes local
 * Android UsageStats snapshots and emits once-per-day approaching-limit notifications without
 * constant high-frequency polling outside active Focus sessions.
 */
class FocusUsageSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val settings = prefs.getSnapshot()
        if (!settings.focusProtectionEnabled) return Result.success()
        if (!FocusCapabilities.hasUsageStatsPermission(applicationContext)) return Result.success()

        val pm = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isInteractive == false) {
            return Result.success()
        }

        val today = LocalDate.now()
        val log = FocusCapabilities.syncTodayUsageToPreferences(applicationContext, prefs, today) ?: return Result.success()
        if (!settings.focusLimitWarningEnabled) return Result.success()

        val limits = FocusStoreCodec.decodeAppLimits(settings.focusAppLimitsJson)
        val newWarnings = mutableSetOf<String>()
        for (rule in limits) {
            val entry = log.entries.firstOrNull { it.packageName == rule.packageName }
            if (FocusUsageEngine.shouldEmitApproachingLimitWarning(rule, entry, log.warnedPackages + newWarnings, today)) {
                val limitMin = rule.limitMinutesFor(today.dayOfWeek)
                val usedMin = ((entry?.usedMillis ?: 0L) / 60_000L).toInt()
                val remaining = (limitMin - usedMin).coerceAtLeast(1)
                val appLabel = rule.appLabel.ifBlank { FocusCapabilities.resolveAppLabel(applicationContext, rule.packageName) }
                if (FocusProtectionRuntime.postApproachingLimitWarningNotification(
                        context = applicationContext,
                        settings = settings,
                        packageName = rule.packageName,
                        appLabel = appLabel,
                        remainingMinutes = remaining
                    )
                ) {
                    newWarnings.add(rule.packageName)
                }
            }
        }
        if (newWarnings.isNotEmpty()) {
            val updatedLog = log.copy(warnedPackages = log.warnedPackages + newWarnings)
            prefs.update { s ->
                s.copy(
                    focusDailyUsageHistoryJson = FocusStoreCodec.upsertDailyUsageLog(
                        s.focusDailyUsageHistoryJson,
                        updatedLog
                    )
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "executing_focus_usage_sync"

        fun syncSchedule(context: Context, enabled: Boolean) {
            val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
            if (!enabled) {
                runCatching { wm.cancelUniqueWork(WORK_NAME) }
                return
            }
            val request = PeriodicWorkRequestBuilder<FocusUsageSyncWorker>(15, TimeUnit.MINUTES).build()
            runCatching {
                wm.enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }
    }
}

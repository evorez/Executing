package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.core.AppLog

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import java.util.concurrent.TimeUnit

object CloudBackupScheduler {

    private const val TAG = "CloudBackupScheduler"

    private const val DEBOUNCE_DELAY_SECONDS = 60L
    private const val DAILY_INTERVAL_HOURS = 24L
    private const val DAILY_FLEX_HOURS = 4L

    fun dailyWorkName(accountKey: String): String =
        "executing_cloud_daily_${accountKey.take(24)}"

    fun debouncedWorkName(accountKey: String): String =
        "executing_cloud_debounced_${accountKey.take(24)}"

    fun immediateWorkName(accountKey: String): String =
        "executing_cloud_now_${accountKey.take(24)}"

    fun accountTag(accountKey: String): String =
        "executing_cloud_acct_${accountKey.take(24)}"

    fun buildConstraints(wifiOnly: Boolean, periodicBatteryFriendly: Boolean = false): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .apply { if (periodicBatteryFriendly) setRequiresBatteryNotLow(true) }
            .build()

    fun isEligibleForAutoBackup(settings: AppSettings): Boolean {
        val cloud = settings.cloudAccountV1
        if (!cloud.isSignedIn || !cloud.driveAuthorized || !cloud.autoCloudBackupEnabled) return false
        if (cloud.encryptionModeEnum() == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED &&
            !cloud.unattendedPasswordConsentGranted
        ) {
            return false
        }
        return true
    }

    fun reconcileSchedule(context: Context, settings: AppSettings) {
        val cloud = settings.cloudAccountV1
        val accountKey = cloud.signedInAccountKey.trim()
        // swallow-ok: the null branch logs 'automatic cloud backup is NOT scheduled' and returns
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: run {
            // Without WorkManager there is no schedule at all: the toggle would stay on and
            // nothing would ever run. That has to be visible in logcat, not inferred later.
            AppLog.warn(TAG, "WorkManager unavailable - automatic cloud backup is NOT scheduled")
            return
        }
        if (accountKey.isBlank() || !isEligibleForAutoBackup(settings) || !cloud.dailyScheduleEnabled) {
            if (accountKey.isNotBlank()) {
                wm.cancelUniqueWork(dailyWorkName(accountKey))
                if (!isEligibleForAutoBackup(settings)) {
                    wm.cancelUniqueWork(debouncedWorkName(accountKey))
                }
            }
            return
        }

        val input = Data.Builder()
            .putString(CloudBackupWorker.KEY_ACCOUNT_KEY, accountKey)
            .putBoolean(CloudBackupWorker.KEY_FORCE, false)
            .build()

        val request = PeriodicWorkRequestBuilder<CloudBackupWorker>(
            DAILY_INTERVAL_HOURS,
            TimeUnit.HOURS,
            DAILY_FLEX_HOURS,
            TimeUnit.HOURS
        )
            .setConstraints(buildConstraints(wifiOnly = cloud.wifiOnlyBackup, periodicBatteryFriendly = true))
            .setInputData(input)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .addTag(accountTag(accountKey))
            .build()

        wm.enqueueUniquePeriodicWork(
            dailyWorkName(accountKey),
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleDebouncedIfEligible(context: Context, settings: AppSettings) {
        if (!isEligibleForAutoBackup(settings) || !settings.cloudAccountV1.changeTriggeredBackupEnabled) return
        val cloud = settings.cloudAccountV1
        val accountKey = cloud.signedInAccountKey.trim()
        if (accountKey.isBlank()) return
        // swallow-ok: callers log the failure before returning (see reconcile/ensure schedule)
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: run {
            // Without WorkManager there is no schedule at all: the toggle would stay on and
            // nothing would ever run. That has to be visible in logcat, not inferred later.
            AppLog.warn(TAG, "WorkManager unavailable - automatic cloud backup is NOT scheduled")
            return
        }

        val input = Data.Builder()
            .putString(CloudBackupWorker.KEY_ACCOUNT_KEY, accountKey)
            .putBoolean(CloudBackupWorker.KEY_FORCE, false)
            .build()

        val request = OneTimeWorkRequestBuilder<CloudBackupWorker>()
            .setInitialDelay(DEBOUNCE_DELAY_SECONDS, TimeUnit.SECONDS)
            .setConstraints(buildConstraints(wifiOnly = cloud.wifiOnlyBackup))
            .setInputData(input)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .addTag(accountTag(accountKey))
            .build()

        wm.enqueueUniqueWork(
            debouncedWorkName(accountKey),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAllForAccount(context: Context, accountKey: String) {
        val clean = accountKey.trim()
        if (clean.isBlank()) return
        // swallow-ok: the null branch logs that automatic cloud backup is not scheduled and returns
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: run {
            // Without WorkManager there is no schedule at all: the toggle would stay on and
            // nothing would ever run. That has to be visible in logcat, not inferred later.
            AppLog.warn(TAG, "WorkManager unavailable - automatic cloud backup is NOT scheduled")
            return
        }
        wm.cancelAllWorkByTag(accountTag(clean))
        wm.cancelUniqueWork(dailyWorkName(clean))
        wm.cancelUniqueWork(debouncedWorkName(clean))
        wm.cancelUniqueWork(immediateWorkName(clean))
    }
}

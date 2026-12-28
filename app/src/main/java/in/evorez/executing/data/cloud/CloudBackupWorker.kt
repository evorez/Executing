package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.content.Context
import `in`.evorez.executing.R
import `in`.evorez.executing.core.AppLog
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupSyncStatus

class CloudBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val requestedAccountKey = inputData.getString(KEY_ACCOUNT_KEY).orEmpty().trim()
        val force = inputData.getBoolean(KEY_FORCE, false)
        if (requestedAccountKey.isBlank()) {
            return Result.success()
        }

        val prefs = PreferencesRepository(applicationContext)
        val settings = prefs.getSnapshot()
        val cloud = settings.cloudAccountV1
        if (!cloud.isSignedIn || cloud.signedInAccountKey != requestedAccountKey) {
            // Account changed or signed out — never upload into the wrong account!
            return Result.success()
        }
        if (!cloud.driveAuthorized || (!force && !cloud.autoCloudBackupEnabled)) {
            return Result.success()
        }
        // Sprint 1 (Option B): no bound workspace means signed out — abort before opening any
        // database, so a backup can never read another account's records.
        if (!SessionWorkspaceBinder.isBound(applicationContext)) {
            return Result.success()
        }

        val db = ExecutingDatabase.getInstance(applicationContext)
        val mode = cloud.encryptionModeEnum()
        var passwordChars: CharArray? = null
        if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
            if (!cloud.unattendedPasswordConsentGranted) {
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            lastCloudStatus = CloudBackupSyncStatus.PASSWORD_REQUIRED.name,
                            lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_password_prompt_required)
                        )
                    )
                }
                return Result.success()
            }
            passwordChars = CloudBackupCredentialStore.loadUnwrappedPassword(applicationContext, requestedAccountKey)
            if (passwordChars == null || passwordChars.isEmpty()) {
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            lastCloudStatus = CloudBackupSyncStatus.PASSWORD_REQUIRED.name,
                            lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_reenter_backup_password)
                        )
                    )
                }
                return Result.success()
            }
        }

        val authClient = AndroidDriveAuthorizationClient()
        val remoteClient = HttpGoogleDriveAppDataClient()

        return try {
            var accessToken = when (
                val auth = authClient.authorizeDriveAppData(
                    context = applicationContext,
                    email = cloud.signedInEmail,
                    accountKey = requestedAccountKey,
                    forceRefresh = false
                )
            ) {
                is DriveAuthOutcome.Authorized -> auth.accessToken
                is DriveAuthOutcome.NeedsConsent, DriveAuthOutcome.Cancelled -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                driveAuthorized = false,
                                lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                                lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_drive_consent_reauthorize)
                            )
                        )
                    }
                    return Result.success()
                }
                is DriveAuthOutcome.Failed -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = if (auth.isRetryable) CloudBackupSyncStatus.WAITING_NETWORK.name else CloudBackupSyncStatus.FAILED.name,
                                lastCloudStatusMessage = auth.message
                            )
                        )
                    }
                    return if (auth.isRetryable && runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
                }
            }

            when (val emailCheck = remoteClient.verifyAccountEmail(accessToken)) {
                is RemoteCloudResult.Success -> {
                    val actual = emailCheck.value?.trim().orEmpty()
                    if (actual.isNotBlank() && !actual.equals(cloud.signedInEmail.trim(), ignoreCase = true)) {
                        authClient.invalidateToken(requestedAccountKey)
                        prefs.update {
                            it.copy(
                                cloudAccountV1 = it.cloudAccountV1.copy(
                                    driveAuthorized = false,
                                    lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                                    lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_drive_wrong_account)
                                )
                            )
                        }
                        CloudBackupScheduler.cancelAllForAccount(applicationContext, requestedAccountKey)
                        return Result.success()
                    }
                }
                is RemoteCloudResult.Failure -> {
                    val error = emailCheck.error
                    // A dead grant is not a network problem: stop the schedule and ask for a
                    // reconnect instead of retrying a call that cannot succeed.
                    if (CloudFailurePolicy.requiresUserReauthorization(error)) {
                        pauseUntilReauthorized(prefs, requestedAccountKey)
                        return Result.success()
                    }
                    // This branch used to fall through and carry on with the upload, so an expired
                    // token, a dead network or a full Drive could still finish with the status
                    // reading SYNCED - a green light over a backup that never happened. Refuse the
                    // upload, record the real reason, and let WorkManager back off.
                    val retryable = error is RemoteCloudError.NetworkOrTransient
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = if (retryable) {
                                    CloudBackupSyncStatus.WAITING_NETWORK.name
                                } else {
                                    CloudBackupSyncStatus.FAILED.name
                                },
                                lastCloudStatusMessage = error.message
                            )
                        )
                    }
                    return if (retryable && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                        Result.retry()
                    } else {
                        Result.failure()
                    }
                }
            }

            prefs.update {
                it.copy(
                    cloudAccountV1 = it.cloudAccountV1.copy(
                        lastCloudStatus = CloudBackupSyncStatus.BACKING_UP.name,
                        lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_backing_up_to_google)
                    )
                )
            }

            val outcome = try {
                var first = CloudBackupCoordinator.performBackup(
                    db = db,
                    prefs = prefs,
                    remoteStorage = remoteClient,
                    accessToken = accessToken,
                    accountKey = requestedAccountKey,
                    mode = mode,
                    passwordChars = passwordChars?.copyOf(),
                    includeVoiceAudio = settings.voiceJournalIncludeInBackup,
                    force = force,
                    context = applicationContext
                )

                // Retry once on 401 by refreshing token silently
                if (first is CloudBackupOutcome.Failed && first.error is RemoteCloudError.Unauthorized) {
                    authClient.invalidateToken(requestedAccountKey)
                    val refreshed = authClient.authorizeDriveAppData(
                        context = applicationContext,
                        email = cloud.signedInEmail,
                        accountKey = requestedAccountKey,
                        forceRefresh = true
                    )
                    if (refreshed is DriveAuthOutcome.Authorized) {
                        accessToken = refreshed.accessToken
                        first = CloudBackupCoordinator.performBackup(
                                db = db,
                                prefs = prefs,
                                remoteStorage = remoteClient,
                                accessToken = accessToken,
                                accountKey = requestedAccountKey,
                                mode = mode,
                                passwordChars = passwordChars?.copyOf(),
                                includeVoiceAudio = settings.voiceJournalIncludeInBackup,
                                force = force,
                                context = applicationContext
                        )
                    }
                }

                first
            } catch (t: Throwable) {
                // Before this, any throw from payload creation or encryption escaped doWork with the
                // status still reading BACKING_UP, so the UI spun forever. A full disk also arrived
                // here - and a full disk is not worth five exponential retries.
                val diskFull = isStorageFull(t)
                AppLog.warn(
                    TAG,
                    "Cloud backup aborted before upload (diskFull=$diskFull): ${t.javaClass.simpleName}",
                    t
                )
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            lastCloudStatus = if (diskFull) {
                                CloudBackupSyncStatus.FAILED.name
                            } else {
                                CloudBackupSyncStatus.WAITING_NETWORK.name
                            },
                            lastCloudStatusMessage = applicationContext.getString(
                                if (diskFull) R.string.cloud_msg_storage_full
                                else R.string.cloud_msg_backup_interrupted
                            )
                        )
                    )
                }
                return if (diskFull) Result.failure()
                else if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry()
                else Result.failure()
            }

            when (outcome) {
                is CloudBackupOutcome.Uploaded -> Result.success()
                is CloudBackupOutcome.SkippedDuplicate -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = CloudBackupSyncStatus.SYNCED.name,
                                lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_already_up_to_date_drive)
                            )
                        )
                    }
                    Result.success()
                }
                CloudBackupOutcome.BlockedEmptyDatabase -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = CloudBackupSyncStatus.IDLE.name,
                                lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_empty_backup_skipped)
                            )
                        )
                    }
                    Result.success()
                }
                CloudBackupOutcome.PasswordRequiredForEncryptedMode -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = CloudBackupSyncStatus.PASSWORD_REQUIRED.name,
                                lastCloudStatusMessage = applicationContext.getString(R.string.cloud_msg_backup_password_required)
                            )
                        )
                    }
                    Result.success()
                }
                is CloudBackupOutcome.Failed -> {
                    when (val err = outcome.error) {
                        is RemoteCloudError.InsufficientDriveConsent -> {
                            CloudBackupScheduler.cancelAllForAccount(applicationContext, requestedAccountKey)
                            prefs.update {
                                it.copy(
                                    cloudAccountV1 = it.cloudAccountV1.copy(
                                        driveAuthorized = false,
                                        lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                                        lastCloudStatusMessage = err.message
                                    )
                                )
                            }
                            Result.success()
                        }
                        is RemoteCloudError.QuotaExceeded -> {
                            prefs.update {
                                it.copy(
                                    cloudAccountV1 = it.cloudAccountV1.copy(
                                        lastCloudStatus = CloudBackupSyncStatus.FAILED.name,
                                        lastCloudStatusMessage = err.message
                                    )
                                )
                            }
                            Result.failure()
                        }
                        is RemoteCloudError.NetworkOrTransient -> {
                            prefs.update {
                                it.copy(
                                    cloudAccountV1 = it.cloudAccountV1.copy(
                                        lastCloudStatus = CloudBackupSyncStatus.WAITING_NETWORK.name,
                                        lastCloudStatusMessage = err.message
                                    )
                                )
                            }
                            if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
                        }
                        is RemoteCloudError.Unauthorized -> {
                            // The token was already refreshed once above; a second 401 means the
                            // grant itself is gone. Stop the schedule and ask for a reconnect
                            // instead of retrying a call that cannot succeed.
                            pauseUntilReauthorized(prefs, requestedAccountKey)
                            Result.success()
                        }
                        is RemoteCloudError.NotFound, is RemoteCloudError.Rejected -> {
                            val msg = when (err) {
                                is RemoteCloudError.NotFound -> err.message
                                is RemoteCloudError.Rejected -> err.message
                                else -> "Cloud backup failed."
                            }
                            prefs.update {
                                it.copy(
                                    cloudAccountV1 = it.cloudAccountV1.copy(
                                        lastCloudStatus = CloudBackupSyncStatus.FAILED.name,
                                        lastCloudStatusMessage = msg
                                    )
                                )
                            }
                            Result.failure()
                        }
                    }
                }
            }
        } finally {
            passwordChars?.fill('\u0000')
        }
    }

    /**
     * Stop automated backups for this account and put the app in the honest state: Drive is not
     * connected, the reason is written where the UI reads it, and no worker is left scheduled to
     * fail again in the background. The local database is untouched.
     */
    private suspend fun pauseUntilReauthorized(prefs: PreferencesRepository, accountKey: String) {
        prefs.update {
            it.copy(
                cloudAccountV1 = it.cloudAccountV1.copy(
                    driveAuthorized = false,
                    lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                    lastCloudStatusMessage = applicationContext.getString(
                        R.string.cloud_msg_authorization_expired_reconnect
                    )
                )
            )
        }
        CloudBackupScheduler.cancelAllForAccount(applicationContext, accountKey)
    }

    companion object {
        const val KEY_ACCOUNT_KEY = "account_key"
        const val KEY_FORCE = "force_backup"
        private const val MAX_RETRY_ATTEMPTS = 5
        private const val TAG = "CloudBackupWorker"

        /**
         * True when the throwable chain says the phone ran out of space. Checked by message
         * because Android surfaces ENOSPC as a bare IOException from the storage layer.
         */
        private fun isStorageFull(t: Throwable): Boolean {
            var cur: Throwable? = t
            var depth = 0
            while (cur != null && depth < 8) {
                if (cur is java.io.IOException) {
                    val m = cur.message?.lowercase().orEmpty()
                    if (m.contains("enospc") || m.contains("no space left") || m.contains("disk full")) {
                        return true
                    }
                }
                cur = cur.cause
                depth++
            }
            return false
        }
    }
}

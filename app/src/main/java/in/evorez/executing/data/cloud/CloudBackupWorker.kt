package `in`.evorez.executing.data.cloud

import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import android.content.Context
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
                            lastCloudStatusMessage = "Password prompt required for encrypted cloud backup."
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
                            lastCloudStatusMessage = "Re-enter your encrypted backup password in Account & Cloud Backup."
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
                                lastCloudStatusMessage = "Google Drive consent needs to be re-authorized."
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
                                    lastCloudStatusMessage = "Google Drive permission belonged to a different Google account."
                                )
                            )
                        }
                        CloudBackupScheduler.cancelAllForAccount(applicationContext, requestedAccountKey)
                        return Result.success()
                    }
                }
                is RemoteCloudResult.Failure -> {
                    if (emailCheck.error is RemoteCloudError.InsufficientDriveConsent) {
                        CloudBackupScheduler.cancelAllForAccount(applicationContext, requestedAccountKey)
                        return Result.success()
                    }
                }
            }

            prefs.update {
                it.copy(
                    cloudAccountV1 = it.cloudAccountV1.copy(
                        lastCloudStatus = CloudBackupSyncStatus.BACKING_UP.name,
                        lastCloudStatusMessage = "Backing up to Google Drive..."
                    )
                )
            }

            var outcome = CloudBackupCoordinator.performBackup(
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
            if (outcome is CloudBackupOutcome.Failed && outcome.error is RemoteCloudError.Unauthorized) {
                authClient.invalidateToken(requestedAccountKey)
                val refreshed = authClient.authorizeDriveAppData(
                    context = applicationContext,
                    email = cloud.signedInEmail,
                    accountKey = requestedAccountKey,
                    forceRefresh = true
                )
                if (refreshed is DriveAuthOutcome.Authorized) {
                    accessToken = refreshed.accessToken
                    outcome = CloudBackupCoordinator.performBackup(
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

            when (outcome) {
                is CloudBackupOutcome.Uploaded -> Result.success()
                is CloudBackupOutcome.SkippedDuplicate -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                lastCloudStatus = CloudBackupSyncStatus.SYNCED.name,
                                lastCloudStatusMessage = "Already up to date on Google Drive."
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
                                lastCloudStatusMessage = "Skipped empty backup to protect existing cloud snapshots."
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
                                lastCloudStatusMessage = "Backup password required for encrypted backup."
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
                            prefs.update {
                                it.copy(
                                    cloudAccountV1 = it.cloudAccountV1.copy(
                                        lastCloudStatus = CloudBackupSyncStatus.FAILED.name,
                                        lastCloudStatusMessage = err.message
                                    )
                                )
                            }
                            if (runAttemptCount < 2) Result.retry() else Result.failure()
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

    companion object {
        const val KEY_ACCOUNT_KEY = "account_key"
        const val KEY_FORCE = "force_backup"
        private const val MAX_RETRY_ATTEMPTS = 5
    }
}

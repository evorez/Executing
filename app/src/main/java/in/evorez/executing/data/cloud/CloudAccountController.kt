package `in`.evorez.executing.data.cloud

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import `in`.evorez.executing.R
import `in`.evorez.executing.core.AppLog
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.db.ExecutingDatabase
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.domain.engine.AccountLinkConflictKind
import `in`.evorez.executing.domain.engine.AccountSwitchIsolationRequirement
import `in`.evorez.executing.domain.engine.AuthStartupPolicy
import `in`.evorez.executing.domain.engine.StartupDestination
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import `in`.evorez.executing.domain.model.CloudBackupSyncStatus
import `in`.evorez.executing.domain.model.GoogleAccountProfile
import `in`.evorez.executing.data.workspace.SessionWorkspaceBinder
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.widget.WidgetRefresher
import `in`.evorez.executing.platform.security.AppLockManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class CloudAccountFlowModal {
    data class DriveConsentRequired(
        val accountKey: String,
        val email: String,
        val pendingIntent: PendingIntent
    ) : CloudAccountFlowModal()

    data class PasswordPromptForRestore(
        val generation: CloudBackupGenerationSummary,
        val errorMessage: String? = null
    ) : CloudAccountFlowModal()

    data class PasswordPromptForBackup(
        val isSwitchToEncrypted: Boolean = false,
        val errorMessage: String? = null
    ) : CloudAccountFlowModal()

    data class ConflictPrompt(
        val accountKey: String,
        val generations: List<CloudBackupGenerationSummary>,
        val conflictKind: AccountLinkConflictKind
    ) : CloudAccountFlowModal()

    data class AutoRestoreCompleted(
        val preview: BackupPreview
    ) : CloudAccountFlowModal()
}

data class CloudAccountUiState(
    val isOAuthConfigured: Boolean = false,
    val allowUnconfiguredDevBypass: Boolean = GoogleAuthConfig.isDevUnconfiguredBypassAllowed(),
    val isBusy: Boolean = false,
    val busyLabel: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isRetryableError: Boolean = false,
    val consecutiveCancelCount: Int = 0,
    val lastDiagnostic: AuthDiagnosticSnapshot? = null,
    val discoveredGenerations: List<CloudBackupGenerationSummary> = emptyList(),
    val activeModal: CloudAccountFlowModal? = null,
    val pendingPostAuthNavigation: StartupDestination? = null
)

class CloudAccountController(
    private val appContext: Context,
    private val db: ExecutingDatabase,
    private val prefs: PreferencesRepository,
    private val scope: CoroutineScope,
    private val googleAuthClient: GoogleAuthClient = AndroidGoogleAuthClient(),
    private val driveAuthClient: DriveAuthorizationClient = AndroidDriveAuthorizationClient(),
    private val remoteStorage: CloudBackupRemoteStorage = HttpGoogleDriveAppDataClient(),
    private val onAfterDataMutated: suspend () -> Unit = {}
) {

    /**
     * Every fire-and-forget task in this controller goes through here.
     *
     * A plain `scope.launch(…)` on an injected scope has no exception handler: a throw escapes to
     * the thread's uncaught handler, which crashes the process on a device and is reported against
     * whichever test starts next in a JVM run. Cloud work talks to Play services, the network, the
     * database and DataStore — all of which can fail — so a failure has to land in the controller's
     * own state instead of escaping.
     */
    private fun launchSafely(block: suspend CoroutineScope.() -> Unit): Job =
        scope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Throwable) {
                AppLog.warn(TAG, "cloud account task failed", failure)
                _uiState.update { it.copy(isBusy = false, busyLabel = "") }
            }
        }

    private companion object {
        private const val TAG = "CloudAccountController"
    }

    private val _uiState = MutableStateFlow(
        CloudAccountUiState(isOAuthConfigured = googleAuthClient.isConfigured(appContext))
    )
    val uiState: StateFlow<CloudAccountUiState> = _uiState.asStateFlow()

    private val authGuardLock = Any()
    private var activeAuthJob: Job? = null
    private var lastConsentPurposeIsDiscovery: Boolean = true
    private var lastPendingBackupIncludeVoice: Boolean = false

    fun refreshConfigurationFlag() {
        _uiState.update {
            it.copy(
                isOAuthConfigured = googleAuthClient.isConfigured(appContext),
                allowUnconfiguredDevBypass = GoogleAuthConfig.isDevUnconfiguredBypassAllowed()
            )
        }
    }

    fun clearPendingNavigation() {
        _uiState.update { it.copy(pendingPostAuthNavigation = null) }
    }

    fun dismissModal() {
        _uiState.update { it.copy(activeModal = null) }
    }

    fun clearBannerMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null, isRetryableError = false) }
    }

    fun openSwitchToEncryptedPasswordModal() {
        _uiState.update {
            it.copy(
                activeModal = CloudAccountFlowModal.PasswordPromptForBackup(
                    isSwitchToEncrypted = true,
                    errorMessage = null
                )
            )
        }
    }

    fun signInWithGoogle(activityContext: Context, forceAccountChooser: Boolean = true) {
        synchronized(authGuardLock) {
            if (activeAuthJob?.isActive == true || _uiState.value.isBusy) return
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = appContext.getString(R.string.cloud_msg_signing_in_with_google),
                    statusMessage = null,
                    errorMessage = null,
                    isRetryableError = false
                )
            }
            activeAuthJob = launchSafely {
                AppLockManager.beginExternalAuthFlow()
                val outcome = try {
                    if (forceAccountChooser) {
                        googleAuthClient.signInWithChooser(activityContext)
                    } else {
                        googleAuthClient.signInWithAuthorizedFallback(activityContext)
                    }
                } finally {
                    AppLockManager.endExternalAuthFlow()
                }
                handleGoogleSignInOutcome(activityContext, outcome)
            }
        }
    }

    private suspend fun handleGoogleSignInOutcome(
        activityContext: Context,
        outcome: GoogleSignInOutcome
    ) {
        when (outcome) {
            is GoogleSignInOutcome.Success -> {
                val profile = outcome.profile
                val prevSettings = prefs.getSnapshot()
                val prevKey = prevSettings.cloudAccountV1.signedInAccountKey
                    .ifBlank { prevSettings.cloudAccountV1.lastBoundAccountKey }
                val isolation = AuthStartupPolicy.checkAccountSwitchIsolation(prevKey, profile.accountKey)
                if (isolation == AccountSwitchIsolationRequirement.DIFFERENT_ACCOUNT_REQUIRES_ISOLATION &&
                    prevKey.isNotBlank()
                ) {
                    CloudBackupScheduler.cancelAllForAccount(appContext, prevKey)
                    CloudBackupCredentialStore.clearForAccount(appContext, prevKey)
                    driveAuthClient.invalidateToken(prevKey)
                    ProfileAvatarDownloader.deleteForAccount(appContext, prevKey)
                }

                prefs.update { cur ->
                    val resetCloud = if (isolation == AccountSwitchIsolationRequirement.DIFFERENT_ACCOUNT_REQUIRES_ISOLATION) {
                        cur.cloudAccountV1.clearedAccountMetadata()
                    } else {
                        cur.cloudAccountV1
                    }
                    cur.copy(
                        cloudAccountV1 = resetCloud.copy(
                            signedInAccountKey = profile.accountKey,
                            signedInEmail = profile.email,
                            signedInDisplayName = profile.displayName,
                            signedInGivenName = profile.givenName,
                            signedInPhotoUrl = profile.photoUrl,
                            signedInAtMillis = profile.signedInAtMillis,
                            lastBoundAccountKey = profile.accountKey,
                            lastCloudStatus = CloudBackupSyncStatus.CHECKING.name,
                            lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_checking_google_drive_backups),
                            unconfiguredAuthBypassed = false
                        )
                    )
                }

                // Cache profile avatar asynchronously in noBackupFilesDir
                if (profile.photoUrl.isNotBlank()) {
                    launchSafely {
                        val cachedPath = ProfileAvatarDownloader.downloadAndCache(
                            context = appContext,
                            accountKey = profile.accountKey,
                            photoUrl = profile.photoUrl
                        )
                        if (!cachedPath.isNullOrBlank()) {
                            prefs.update { cur ->
                                if (cur.cloudAccountV1.signedInAccountKey == profile.accountKey) {
                                    cur.copy(cloudAccountV1 = cur.cloudAccountV1.copy(cachedPhotoPath = cachedPath))
                                } else cur
                            }
                        }
                    }
                }

                _uiState.update {
                    it.copy(
                        consecutiveCancelCount = 0,
                        lastDiagnostic = googleAuthClient.lastDiagnostic()
                    )
                }

                // Sprint 1 (Option B): bind this account's isolated workspace BEFORE any restore is
                // considered, so a restore can never target another account's database. A workspace
                // switch needs a fresh process (stale Room handles), and the discovery owed by this
                // sign-in is resumed from the persisted CHECKING status on the next launch.
                if (SessionWorkspaceBinder.bindAccount(appContext, profile.accountKey)) {
                    _uiState.update {
                        it.copy(isBusy = true, busyLabel = appContext.getString(R.string.cloud_msg_opening_your_private_workspace))
                    }
                    SessionWorkspaceBinder.restartProcess(appContext)
                    return
                }

                authorizeDriveAndDiscoverInternal(
                    context = activityContext,
                    profile = profile
                )
            }

            GoogleSignInOutcome.Cancelled -> {
                val diag = googleAuthClient.lastDiagnostic() ?: AuthDiagnosticSnapshot(
                    code = AuthDiagnosticCode.USER_CANCELLED,
                    detail = "Sign-in prompt dismissed or cancelled before token issuance"
                )
                _uiState.update { cur ->
                    val nextCancels = cur.consecutiveCancelCount + 1
                    cur.copy(
                        isBusy = false,
                        busyLabel = "",
                        consecutiveCancelCount = nextCancels,
                        lastDiagnostic = diag,
                        statusMessage = if (nextCancels >= 2) {
                            "Google Sign-In cancelled. If you already selected an account and it still closed, expand \"Trouble signing in?\" below to check Play Services and build configuration."
                        } else {
                            "Google Sign-In cancelled. Tap Sign in with Google whenever you're ready."
                        }
                    )
                }
            }

            is GoogleSignInOutcome.NotConfigured -> {
                val diag = googleAuthClient.lastDiagnostic() ?: AuthDiagnosticSnapshot(
                    code = AuthDiagnosticCode.NOT_CONFIGURED,
                    detail = outcome.message
                )
                _uiState.update {
                    it.copy(
                        isOAuthConfigured = false,
                        isBusy = false,
                        busyLabel = "",
                        lastDiagnostic = diag,
                        errorMessage = outcome.message,
                        isRetryableError = false
                    )
                }
            }

            is GoogleSignInOutcome.NoAccountsAvailable -> {
                val diag = googleAuthClient.lastDiagnostic() ?: AuthDiagnosticSnapshot(
                    code = outcome.diagnosticCode ?: AuthDiagnosticCode.NO_ACCOUNTS_AVAILABLE,
                    detail = outcome.message
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastDiagnostic = diag,
                        errorMessage = outcome.message,
                        isRetryableError = true
                    )
                }
            }

            is GoogleSignInOutcome.ProviderUnavailable -> {
                val diag = googleAuthClient.lastDiagnostic() ?: AuthDiagnosticSnapshot(
                    code = outcome.diagnosticCode ?: AuthDiagnosticCode.PROVIDER_UNAVAILABLE,
                    detail = outcome.message
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastDiagnostic = diag,
                        errorMessage = outcome.message,
                        isRetryableError = true
                    )
                }
            }

            is GoogleSignInOutcome.Failed -> {
                val diag = googleAuthClient.lastDiagnostic() ?: AuthDiagnosticSnapshot(
                    code = outcome.diagnosticCode ?: AuthDiagnosticCode.UNKNOWN_ERROR,
                    detail = outcome.message
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        lastDiagnostic = diag,
                        errorMessage = outcome.message,
                        isRetryableError = outcome.isRetryable
                    )
                }
            }
        }
    }

    fun bypassUnconfiguredAuthForDev() {
        if (!GoogleAuthConfig.isDevUnconfiguredBypassAllowed() || googleAuthClient.isConfigured(appContext)) return
        launchSafely {
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        unconfiguredAuthBypassed = true,
                        lastCloudStatus = CloudBackupSyncStatus.NOT_CONFIGURED.name,
                        lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_google_auth_not_configured)
                    )
                )
            }
            val snap = prefs.getSnapshot()
            val hasData = withContext(Dispatchers.IO) { BackupManager.hasPopulatedDatabase(db) }
            val dest = AuthStartupPolicy.resolveStartupDestination(snap, hasData)
            _uiState.update { it.copy(pendingPostAuthNavigation = dest) }
        }
    }

    fun continueLocalSignedInWithoutDrive() {
        launchSafely {
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        driveAuthorized = false,
                        autoCloudBackupEnabled = false,
                        lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                        lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_signed_in_locally_connect)
                    )
                )
            }
            val snap = prefs.getSnapshot()
            val hasData = withContext(Dispatchers.IO) { BackupManager.hasPopulatedDatabase(db) }
            // Sprint 1: never leave the sign-in gate while signed out. This entry point is only
            // offered to an already authenticated session, so the policy resolves HOME/ONBOARDING
            // for it; an unauthenticated caller is sent back to AUTH_GATE instead of the dashboard.
            val dest = AuthStartupPolicy.resolveStartupDestination(snap, hasData)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyLabel = "",
                    activeModal = null,
                    pendingPostAuthNavigation = dest
                )
            }
        }
    }

    fun requestDriveAuthorizationAndDiscover(context: Context = appContext) {
        synchronized(authGuardLock) {
            if (activeAuthJob?.isActive == true || _uiState.value.isBusy) return
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = appContext.getString(R.string.cloud_msg_connecting_google_drive_backup),
                    errorMessage = null,
                    statusMessage = null
                )
            }
            activeAuthJob = launchSafely {
                val profile = prefs.getSnapshot().cloudAccountV1.toProfileOrNull()
                if (profile == null) {
                    _uiState.update { it.copy(isBusy = false, busyLabel = "") }
                    return@launchSafely
                }
                authorizeDriveAndDiscoverInternal(context, profile)
            }
        }
    }

    private suspend fun authorizeDriveAndDiscoverInternal(
        context: Context,
        profile: GoogleAccountProfile
    ) {
        lastConsentPurposeIsDiscovery = true
        _uiState.update {
            it.copy(
                isBusy = true,
                busyLabel = appContext.getString(R.string.cloud_msg_connecting_google_drive_backup),
                errorMessage = null,
                statusMessage = null
            )
        }
        when (
            val auth = driveAuthClient.authorizeDriveAppData(
                context = context,
                email = profile.email,
                accountKey = profile.accountKey
            )
        ) {
            is DriveAuthOutcome.Authorized -> {
                val mismatchMsg = verifyTokenAccountMatchesProfile(profile, auth.accessToken)
                if (mismatchMsg != null) {
                    handleDriveAccountMismatch(profile.accountKey, mismatchMsg)
                } else {
                    runDiscoveryWithToken(profile, auth.accessToken)
                }
            }
            is DriveAuthOutcome.NeedsConsent -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        activeModal = CloudAccountFlowModal.DriveConsentRequired(
                            accountKey = profile.accountKey,
                            email = profile.email,
                            pendingIntent = auth.pendingIntent
                        )
                    )
                }
            }
            DriveAuthOutcome.Cancelled -> {
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            driveAuthorized = false,
                            lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                            lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_google_drive_backup_permission)
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        statusMessage = appContext.getString(R.string.cloud_msg_google_drive_backup_was)
                    )
                }
            }
            is DriveAuthOutcome.Failed -> {
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            lastCloudStatus = CloudBackupSyncStatus.FAILED.name,
                            lastCloudStatusMessage = auth.message
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = auth.message,
                        isRetryableError = auth.isRetryable
                    )
                }
            }
        }
    }

    fun handleDriveConsentResult(data: Intent?) {
        launchSafely {
            val snap = prefs.getSnapshot()
            val profile = snap.cloudAccountV1.toProfileOrNull() ?: return@launchSafely
            _uiState.update { it.copy(activeModal = null, isBusy = true, busyLabel = appContext.getString(R.string.cloud_msg_verifying_google_drive_access)) }
            when (val outcome = driveAuthClient.parseConsentActivityResult(appContext, profile.accountKey, data)) {
                is DriveAuthOutcome.Authorized -> {
                    val mismatchMsg = verifyTokenAccountMatchesProfile(profile, outcome.accessToken)
                    if (mismatchMsg != null) {
                        handleDriveAccountMismatch(profile.accountKey, mismatchMsg)
                        return@launchSafely
                    }
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                driveAuthorized = true,
                                lastCloudStatus = CloudBackupSyncStatus.IDLE.name,
                                lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_google_drive_appdatafolder_connected)
                            )
                        )
                    }
                    if (lastConsentPurposeIsDiscovery) {
                        runDiscoveryWithToken(profile, outcome.accessToken)
                    } else {
                        performBackupWithToken(
                            accountKey = profile.accountKey,
                            accessToken = outcome.accessToken,
                            passwordChars = null,
                            includeVoiceAudio = lastPendingBackupIncludeVoice,
                            force = true
                        )
                    }
                }
                DriveAuthOutcome.Cancelled -> {
                    prefs.update {
                        it.copy(
                            cloudAccountV1 = it.cloudAccountV1.copy(
                                driveAuthorized = false,
                                lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                                lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_google_drive_permission_was)
                            )
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            statusMessage = appContext.getString(R.string.cloud_msg_google_drive_permission_cancelled)
                        )
                    }
                }
                is DriveAuthOutcome.Failed -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            errorMessage = outcome.message,
                            isRetryableError = outcome.isRetryable
                        )
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            activeModal = CloudAccountFlowModal.DriveConsentRequired(
                                accountKey = profile.accountKey,
                                email = profile.email,
                                pendingIntent = outcome.pendingIntent
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun runDiscoveryWithToken(
        profile: GoogleAccountProfile,
        accessToken: String
    ) {
        _uiState.update { it.copy(isBusy = true, busyLabel = appContext.getString(R.string.cloud_msg_checking_for_existing_cloud)) }
        var discovery = CloudBackupCoordinator.discoverBackups(accessToken, profile.accountKey, remoteStorage)
        if (discovery is CloudDiscoveryOutcome.Failed && discovery.error is RemoteCloudError.Unauthorized) {
            driveAuthClient.invalidateToken(profile.accountKey)
            val refreshed = driveAuthClient.authorizeDriveAppData(
                context = appContext,
                email = profile.email,
                accountKey = profile.accountKey,
                forceRefresh = true
            )
            if (refreshed is DriveAuthOutcome.Authorized) {
                discovery = CloudBackupCoordinator.discoverBackups(refreshed.accessToken, profile.accountKey, remoteStorage)
            }
        }

        val snap = prefs.getSnapshot()
        val hasLocalData = withContext(Dispatchers.IO) { BackupManager.hasPopulatedDatabase(db) }
        val isFreshInstall = !snap.onboardingCompleted && !hasLocalData

        when (discovery) {
            is CloudDiscoveryOutcome.Failed -> {
                val decision = AuthStartupPolicy.resolvePostDiscoveryDecision(
                    hasPopulatedLocalData = hasLocalData,
                    discoverySucceeded = false,
                    remoteBackups = emptyList(),
                    isFreshInstallFlow = isFreshInstall
                )
                val msg = remoteErrorMessage(discovery.error)
                prefs.update { cur ->
                    cur.copy(
                        cloudAccountV1 = cur.cloudAccountV1.copy(
                            driveAuthorized = discovery.error !is RemoteCloudError.InsufficientDriveConsent,
                            lastCloudStatus = if (discovery.error is RemoteCloudError.NetworkOrTransient) {
                                CloudBackupSyncStatus.WAITING_NETWORK.name
                            } else {
                                CloudBackupSyncStatus.FAILED.name
                            },
                            lastCloudStatusMessage = msg
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = if (decision == AccountLinkConflictKind.RETRY_DISCOVERY_EMPTY_LOCAL) {
                            "$msg We could not verify whether cloud backups exist yet — retry before starting fresh."
                        } else {
                            msg
                        },
                        isRetryableError = true
                    )
                }
            }

            CloudDiscoveryOutcome.Empty -> {
                prefs.update { cur ->
                    cur.copy(
                        cloudAccountV1 = cur.cloudAccountV1.copy(
                            driveAuthorized = true,
                            autoCloudBackupEnabled = if (!hasLocalData) true else cur.cloudAccountV1.autoCloudBackupEnabled,
                            lastCloudStatus = CloudBackupSyncStatus.IDLE.name,
                            lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_no_prior_cloud_backup)
                        ).withGenerations(emptyList())
                    )
                }
                val decision = AuthStartupPolicy.resolvePostDiscoveryDecision(
                    hasPopulatedLocalData = hasLocalData,
                    discoverySucceeded = true,
                    remoteBackups = emptyList(),
                    isFreshInstallFlow = isFreshInstall
                )
                if (decision == AccountLinkConflictKind.PROCEED_EMPTY_NO_BACKUP) {
                    CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            discoveredGenerations = emptyList(),
                            pendingPostAuthNavigation = StartupDestination.ONBOARDING
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            discoveredGenerations = emptyList(),
                            activeModal = CloudAccountFlowModal.ConflictPrompt(
                                accountKey = profile.accountKey,
                                generations = emptyList(),
                                conflictKind = decision
                            )
                        )
                    }
                }
            }

            is CloudDiscoveryOutcome.Found -> {
                val gens = discovery.generations
                prefs.update { cur ->
                    cur.copy(
                        cloudAccountV1 = cur.cloudAccountV1.copy(
                            driveAuthorized = true,
                            lastCloudStatus = CloudBackupSyncStatus.IDLE.name,
                            lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_found_snapshots, gens.size)
                        ).withGenerations(gens)
                    )
                }
                val decision = AuthStartupPolicy.resolvePostDiscoveryDecision(
                    hasPopulatedLocalData = hasLocalData,
                    discoverySucceeded = true,
                    remoteBackups = gens,
                    isFreshInstallFlow = isFreshInstall
                )
                if (decision == AccountLinkConflictKind.AUTO_RESTORE_EMPTY_LOCAL) {
                    val latest = gens.first()
                    if (latest.encryptionMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                busyLabel = "",
                                discoveredGenerations = gens,
                                activeModal = CloudAccountFlowModal.PasswordPromptForRestore(latest)
                            )
                        }
                    } else {
                        performRestoreWithToken(
                            profile = profile,
                            accessToken = accessToken,
                            generation = latest,
                            passwordChars = null,
                            navigateHomeOnSuccess = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            discoveredGenerations = gens,
                            activeModal = CloudAccountFlowModal.ConflictPrompt(
                                accountKey = profile.accountKey,
                                generations = gens,
                                conflictKind = decision
                            )
                        )
                    }
                }
            }
        }
    }

    fun keepLocalAndSyncNow(context: Context = appContext) {
        launchSafely {
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        autoCloudBackupEnabled = true
                    )
                )
            }
            CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
            backupNow(context = context)
        }
    }

    fun backupNow(
        context: Context = appContext,
        passwordChars: CharArray? = null,
        includeVoiceAudio: Boolean? = null
    ) {
        launchSafely {
            val snap = prefs.getSnapshot()
            val profile = snap.cloudAccountV1.toProfileOrNull() ?: return@launchSafely
            val mode = snap.cloudAccountV1.encryptionModeEnum()
            val withVoice = includeVoiceAudio ?: snap.voiceJournalIncludeInBackup

            var resolvedPassword = passwordChars?.copyOf()
            if (mode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED && (resolvedPassword == null || resolvedPassword.isEmpty())) {
                resolvedPassword = if (snap.cloudAccountV1.unattendedPasswordConsentGranted) {
                    CloudBackupCredentialStore.loadUnwrappedPassword(appContext, profile.accountKey)
                } else null
                if (resolvedPassword == null || resolvedPassword.isEmpty()) {
                    _uiState.update {
                        it.copy(activeModal = CloudAccountFlowModal.PasswordPromptForBackup())
                    }
                    return@launchSafely
                }
            }

            lastConsentPurposeIsDiscovery = false
            lastPendingBackupIncludeVoice = withVoice
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = appContext.getString(R.string.cloud_msg_backing_up_to_google),
                    activeModal = null,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            when (val auth = driveAuthClient.authorizeDriveAppData(context, profile.email, profile.accountKey)) {
                is DriveAuthOutcome.Authorized -> {
                    val mismatchMsg = verifyTokenAccountMatchesProfile(profile, auth.accessToken)
                    if (mismatchMsg != null) {
                        resolvedPassword?.fill('\u0000')
                        handleDriveAccountMismatch(profile.accountKey, mismatchMsg)
                    } else {
                        performBackupWithToken(
                            accountKey = profile.accountKey,
                            accessToken = auth.accessToken,
                            passwordChars = resolvedPassword,
                            includeVoiceAudio = withVoice,
                            force = true
                        )
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    resolvedPassword?.fill('\u0000')
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            activeModal = CloudAccountFlowModal.DriveConsentRequired(
                                accountKey = profile.accountKey,
                                email = profile.email,
                                pendingIntent = auth.pendingIntent
                            )
                        )
                    }
                }
                DriveAuthOutcome.Cancelled -> {
                    resolvedPassword?.fill('\u0000')
                    _uiState.update { it.copy(isBusy = false, busyLabel = "", statusMessage = appContext.getString(R.string.cloud_msg_drive_authorization_cancelled)) }
                }
                is DriveAuthOutcome.Failed -> {
                    resolvedPassword?.fill('\u0000')
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            errorMessage = auth.message,
                            isRetryableError = auth.isRetryable
                        )
                    }
                }
            }
        }
    }

    private suspend fun performBackupWithToken(
        accountKey: String,
        accessToken: String,
        passwordChars: CharArray?,
        includeVoiceAudio: Boolean,
        force: Boolean
    ) {
        val snap = prefs.getSnapshot()
        val mode = snap.cloudAccountV1.encryptionModeEnum()
        val pwCopyForRetry = passwordChars?.copyOf()
        var outcome = CloudBackupCoordinator.performBackup(
            db = db,
            prefs = prefs,
            remoteStorage = remoteStorage,
            accessToken = accessToken,
            accountKey = accountKey,
            mode = mode,
            passwordChars = passwordChars,
            includeVoiceAudio = includeVoiceAudio,
            force = force,
            context = appContext
        )
        if (outcome is CloudBackupOutcome.Failed && outcome.error is RemoteCloudError.Unauthorized) {
            val email = snap.cloudAccountV1.signedInEmail
            driveAuthClient.invalidateToken(accountKey)
            val refreshed = if (email.isNotBlank()) {
                driveAuthClient.authorizeDriveAppData(
                    context = appContext,
                    email = email,
                    accountKey = accountKey,
                    forceRefresh = true
                )
            } else null
            if (refreshed is DriveAuthOutcome.Authorized) {
                outcome = CloudBackupCoordinator.performBackup(
                    db = db,
                    prefs = prefs,
                    remoteStorage = remoteStorage,
                    accessToken = refreshed.accessToken,
                    accountKey = accountKey,
                    mode = mode,
                    passwordChars = pwCopyForRetry,
                    includeVoiceAudio = includeVoiceAudio,
                    force = force,
                    context = appContext
                )
            } else {
                pwCopyForRetry?.fill('\u0000')
            }
        } else {
            pwCopyForRetry?.fill('\u0000')
        }
        when (outcome) {
            is CloudBackupOutcome.Uploaded -> {
                CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        discoveredGenerations = outcome.activeGenerations,
                        statusMessage = appContext.getString(R.string.cloud_msg_saved_verified, outcome.activeGenerations.size)
                    )
                }
            }
            is CloudBackupOutcome.SkippedDuplicate -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        statusMessage = appContext.getString(R.string.cloud_msg_cloud_backup_is_already)
                    )
                }
            }
            CloudBackupOutcome.BlockedEmptyDatabase -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = appContext.getString(R.string.cloud_msg_empty_db_protection_explained),
                        isRetryableError = false
                    )
                }
            }
            CloudBackupOutcome.PasswordRequiredForEncryptedMode -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        activeModal = CloudAccountFlowModal.PasswordPromptForBackup()
                    )
                }
            }
            is CloudBackupOutcome.Failed -> {
                val msg = remoteErrorMessage(outcome.error)
                prefs.update {
                    it.copy(
                        cloudAccountV1 = it.cloudAccountV1.copy(
                            lastCloudStatus = CloudBackupSyncStatus.FAILED.name,
                            lastCloudStatusMessage = msg
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = msg,
                        isRetryableError = outcome.error is RemoteCloudError.NetworkOrTransient ||
                            outcome.error is RemoteCloudError.Unauthorized
                    )
                }
            }
        }
    }

    fun restoreGeneration(
        generation: CloudBackupGenerationSummary,
        passwordChars: CharArray? = null,
        navigateHomeOnSuccess: Boolean = false
    ) {
        launchSafely {
            val snap = prefs.getSnapshot()
            val profile = snap.cloudAccountV1.toProfileOrNull() ?: return@launchSafely
            if (generation.encryptionMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED &&
                (passwordChars == null || passwordChars.isEmpty())
            ) {
                _uiState.update {
                    it.copy(activeModal = CloudAccountFlowModal.PasswordPromptForRestore(generation))
                }
                return@launchSafely
            }
            _uiState.update {
                it.copy(
                    isBusy = true,
                    busyLabel = appContext.getString(R.string.cloud_msg_restoring_cloud_backup),
                    activeModal = null,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            when (val auth = driveAuthClient.authorizeDriveAppData(appContext, profile.email, profile.accountKey)) {
                is DriveAuthOutcome.Authorized -> {
                    val mismatchMsg = verifyTokenAccountMatchesProfile(profile, auth.accessToken)
                    if (mismatchMsg != null) {
                        passwordChars?.fill('\u0000')
                        handleDriveAccountMismatch(profile.accountKey, mismatchMsg)
                    } else {
                        performRestoreWithToken(profile, auth.accessToken, generation, passwordChars, navigateHomeOnSuccess)
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    passwordChars?.fill('\u0000')
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            activeModal = CloudAccountFlowModal.DriveConsentRequired(
                                accountKey = profile.accountKey,
                                email = profile.email,
                                pendingIntent = auth.pendingIntent
                            )
                        )
                    }
                }
                DriveAuthOutcome.Cancelled -> {
                    passwordChars?.fill('\u0000')
                    _uiState.update { it.copy(isBusy = false, busyLabel = "", statusMessage = appContext.getString(R.string.cloud_msg_drive_authorization_cancelled)) }
                }
                is DriveAuthOutcome.Failed -> {
                    passwordChars?.fill('\u0000')
                    _uiState.update {
                        it.copy(isBusy = false, busyLabel = "", errorMessage = auth.message, isRetryableError = auth.isRetryable)
                    }
                }
            }
        }
    }

    private suspend fun performRestoreWithToken(
        profile: GoogleAccountProfile,
        accessToken: String,
        generation: CloudBackupGenerationSummary,
        passwordChars: CharArray?,
        navigateHomeOnSuccess: Boolean
    ) {
        val pwCopyForRetry = passwordChars?.copyOf()
        var outcome = CloudBackupCoordinator.restoreFromCloud(
            db = db,
            prefs = prefs,
            remoteStorage = remoteStorage,
            accessToken = accessToken,
            generation = generation,
            passwordChars = passwordChars,
            context = appContext
        )
        if (outcome is CloudRestoreOutcome.Failed && outcome.error is RemoteCloudError.Unauthorized) {
            driveAuthClient.invalidateToken(profile.accountKey)
            val refreshed = driveAuthClient.authorizeDriveAppData(
                context = appContext,
                email = profile.email,
                accountKey = profile.accountKey,
                forceRefresh = true
            )
            if (refreshed is DriveAuthOutcome.Authorized) {
                outcome = CloudBackupCoordinator.restoreFromCloud(
                    db = db,
                    prefs = prefs,
                    remoteStorage = remoteStorage,
                    accessToken = refreshed.accessToken,
                    generation = generation,
                    passwordChars = pwCopyForRetry,
                    context = appContext
                )
            } else {
                pwCopyForRetry?.fill('\u0000')
            }
        } else {
            pwCopyForRetry?.fill('\u0000')
        }
        when (outcome) {
            is CloudRestoreOutcome.Success -> {
                onAfterDataMutated()
                CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        activeModal = if (navigateHomeOnSuccess) CloudAccountFlowModal.AutoRestoreCompleted(outcome.preview) else null,
                        statusMessage = appContext.getString(
                            R.string.cloud_msg_restored_summary,
                            outcome.preview.habitCount,
                            outcome.preview.journalCount
                        ),
                        pendingPostAuthNavigation = if (navigateHomeOnSuccess) StartupDestination.HOME else null
                    )
                }
            }
            is CloudRestoreOutcome.PasswordRequired -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        activeModal = CloudAccountFlowModal.PasswordPromptForRestore(outcome.generation)
                    )
                }
            }
            is CloudRestoreOutcome.WrongPassword -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        activeModal = CloudAccountFlowModal.PasswordPromptForRestore(
                            generation = generation,
                            errorMessage = outcome.message
                        )
                    )
                }
            }
            is CloudRestoreOutcome.Corrupted -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = outcome.message,
                        isRetryableError = false
                    )
                }
            }
            is CloudRestoreOutcome.Failed -> {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyLabel = "",
                        errorMessage = remoteErrorMessage(outcome.error),
                        isRetryableError = outcome.error is RemoteCloudError.NetworkOrTransient
                    )
                }
            }
        }
    }

    fun enablePasswordProtectedMode(
        passwordChars: CharArray,
        rememberForAutomaticBackups: Boolean,
        runImmediateEncryptedBackup: Boolean = true
    ) {
        launchSafely {
            val snap = prefs.getSnapshot()
            val accountKey = snap.cloudAccountV1.signedInAccountKey
            if (accountKey.isBlank()) {
                passwordChars.fill('\u0000')
                return@launchSafely
            }
            if (passwordChars.isEmpty()) {
                _uiState.update {
                    it.copy(
                        activeModal = CloudAccountFlowModal.PasswordPromptForBackup(
                            isSwitchToEncrypted = true,
                            errorMessage = appContext.getString(R.string.cloud_msg_enter_a_non_empty)
                        )
                    )
                }
                return@launchSafely
            }

            if (rememberForAutomaticBackups) {
                val saveRes = withContext(Dispatchers.IO) {
                    CloudBackupCredentialStore.saveWrappedPassword(
                        context = appContext,
                        accountKey = accountKey,
                        passwordChars = passwordChars.copyOf()
                    )
                }
                if (saveRes.isFailure) {
                    passwordChars.fill('\u0000')
                    _uiState.update {
                        it.copy(
                            errorMessage = appContext.getString(R.string.cloud_msg_keystore_unavailable_explained)
                        )
                    }
                    return@launchSafely
                }
            } else {
                CloudBackupCredentialStore.clearForAccount(appContext, accountKey)
            }

            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        encryptionMode = CloudBackupEncryptionMode.PASSWORD_ENCRYPTED.name,
                        unattendedPasswordConsentGranted = rememberForAutomaticBackups,
                        lastCloudStatusMessage = if (rememberForAutomaticBackups) {
                            "Mode B active: password-encrypted cloud backups (Keystore-wrapped locally)."
                        } else {
                            "Mode B active: password-encrypted cloud backups (manual prompt each backup)."
                        }
                    )
                )
            }
            CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
            _uiState.update { it.copy(activeModal = null) }

            if (runImmediateEncryptedBackup && snap.cloudAccountV1.driveAuthorized) {
                backupNow(passwordChars = passwordChars)
            } else {
                passwordChars.fill('\u0000')
            }
        }
    }

    fun switchToStandardEncryptionMode() {
        launchSafely {
            val snap = prefs.getSnapshot()
            val accountKey = snap.cloudAccountV1.signedInAccountKey
            if (accountKey.isNotBlank()) {
                CloudBackupCredentialStore.clearForAccount(appContext, accountKey)
            }
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        encryptionMode = CloudBackupEncryptionMode.STANDARD.name,
                        unattendedPasswordConsentGranted = false,
                        lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_mode_a_active_standard)
                    )
                )
            }
            CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
            _uiState.update {
                it.copy(statusMessage = appContext.getString(R.string.cloud_msg_switched_to_standard_drive))
            }
        }
    }

    fun updateCloudBackupPreferences(
        autoEnabled: Boolean? = null,
        dailyEnabled: Boolean? = null,
        changeTriggeredEnabled: Boolean? = null,
        wifiOnly: Boolean? = null
    ) {
        launchSafely {
            prefs.update { cur ->
                val c = cur.cloudAccountV1
                cur.copy(
                    cloudAccountV1 = c.copy(
                        autoCloudBackupEnabled = autoEnabled ?: c.autoCloudBackupEnabled,
                        dailyScheduleEnabled = dailyEnabled ?: c.dailyScheduleEnabled,
                        changeTriggeredBackupEnabled = changeTriggeredEnabled ?: c.changeTriggeredBackupEnabled,
                        wifiOnlyBackup = wifiOnly ?: c.wifiOnlyBackup
                    )
                )
            }
            CloudBackupScheduler.reconcileSchedule(appContext, prefs.getSnapshot())
        }
    }

    fun disconnectDrive() {
        launchSafely {
            val snap = prefs.getSnapshot()
            val cloud = snap.cloudAccountV1
            if (cloud.signedInAccountKey.isNotBlank()) {
                CloudBackupScheduler.cancelAllForAccount(appContext, cloud.signedInAccountKey)
                driveAuthClient.disconnectAndRevoke(appContext, cloud.signedInAccountKey, cloud.signedInEmail)
            }
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.copy(
                        driveAuthorized = false,
                        autoCloudBackupEnabled = false,
                        lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                        lastCloudStatusMessage = appContext.getString(R.string.cloud_msg_google_drive_disconnected_local)
                    )
                )
            }
            _uiState.update {
                it.copy(statusMessage = appContext.getString(R.string.cloud_msg_google_drive_backup_disconnected))
            }
        }
    }

    fun deleteAllCloudBackups() {
        launchSafely {
            val snap = prefs.getSnapshot()
            val profile = snap.cloudAccountV1.toProfileOrNull() ?: return@launchSafely
            _uiState.update { it.copy(isBusy = true, busyLabel = appContext.getString(R.string.cloud_msg_deleting_cloud_backups), errorMessage = null) }
            when (val auth = driveAuthClient.authorizeDriveAppData(appContext, profile.email, profile.accountKey)) {
                is DriveAuthOutcome.Authorized -> {
                    val mismatchMsg = verifyTokenAccountMatchesProfile(profile, auth.accessToken)
                    if (mismatchMsg != null) {
                        handleDriveAccountMismatch(profile.accountKey, mismatchMsg)
                        return@launchSafely
                    }
                    var res = CloudBackupCoordinator.deleteAllCloudBackups(
                        prefs, remoteStorage, auth.accessToken, profile.accountKey, context = appContext
                    )
                    if (res is RemoteCloudResult.Failure && res.error is RemoteCloudError.Unauthorized) {
                        driveAuthClient.invalidateToken(profile.accountKey)
                        val refreshed = driveAuthClient.authorizeDriveAppData(
                            context = appContext,
                            email = profile.email,
                            accountKey = profile.accountKey,
                            forceRefresh = true
                        )
                        if (refreshed is DriveAuthOutcome.Authorized) {
                            res = CloudBackupCoordinator.deleteAllCloudBackups(
                            prefs, remoteStorage, refreshed.accessToken, profile.accountKey, context = appContext
                        )
                        }
                    }
                    when (res) {
                        is RemoteCloudResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    busyLabel = "",
                                    discoveredGenerations = emptyList(),
                                    statusMessage = appContext.getString(R.string.cloud_msg_deleted_snapshots, res.value)
                                )
                            }
                        }
                        is RemoteCloudResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isBusy = false,
                                    busyLabel = "",
                                    errorMessage = remoteErrorMessage(res.error),
                                    isRetryableError = res.error is RemoteCloudError.NetworkOrTransient
                                )
                            }
                        }
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyLabel = "",
                            activeModal = CloudAccountFlowModal.DriveConsentRequired(
                                accountKey = profile.accountKey,
                                email = profile.email,
                                pendingIntent = auth.pendingIntent
                            )
                        )
                    }
                }
                DriveAuthOutcome.Cancelled -> {
                    _uiState.update { it.copy(isBusy = false, busyLabel = "", statusMessage = appContext.getString(R.string.cloud_msg_cancelled)) }
                }
                is DriveAuthOutcome.Failed -> {
                    _uiState.update { it.copy(isBusy = false, busyLabel = "", errorMessage = auth.message) }
                }
            }
        }
    }

    /**
     * Sprint 1 — complete sign-out.
     *
     * Order matters: account-scoped background work is cancelled first, then credentials and
     * ephemeral profile data are cleared, then the account metadata, then private surfaces
     * (scheduled reminders, posted notifications, widget content, in-memory screen state).
     *
     * Deliberately NOT done here: removing the Google account from the device, revoking Google
     * permissions, deleting local records, or deleting Drive backups. Sign Out and Delete Account
     * remain separate operations.
     */
    fun signOut() {
        launchSafely {
            val snap = prefs.getSnapshot()
            val accountKey = snap.cloudAccountV1.signedInAccountKey
            if (accountKey.isNotBlank()) {
                CloudBackupScheduler.cancelAllForAccount(appContext, accountKey)
                CloudBackupCredentialStore.clearForAccount(appContext, accountKey)
                driveAuthClient.invalidateToken(accountKey)
                ProfileAvatarDownloader.deleteForAccount(appContext, accountKey)
            }
            googleAuthClient.signOut(appContext)
            prefs.update { cur ->
                cur.copy(
                    cloudAccountV1 = cur.cloudAccountV1.clearedAccountMetadata()
                )
            }
            // Private surfaces must not outlive the session: cancel scheduled/pending reminders and
            // any posted notification, then repaint widgets so no personal content stays visible.
            runCatching { ReminderScheduler.cancelAll(appContext) }
            runCatching { WidgetRefresher.refreshAll(appContext) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyLabel = "",
                    discoveredGenerations = emptyList(),
                    activeModal = null,
                    errorMessage = null,
                    isRetryableError = false,
                    pendingPostAuthNavigation = null,
                    statusMessage = appContext.getString(R.string.cloud_signed_out_message)
                )
            }
            // Sprint 1 (Option B): lock the workspace so nothing can read the signed-out account's
            // database, then relaunch into the sign-in gate (in-process: the Application drops its
            // database-bound singletons first). The account's database file stays on disk and is
            // not deleted.
            SessionWorkspaceBinder.lockDown(appContext)
            SessionWorkspaceBinder.restartProcess(appContext)
        }
    }

    fun deleteLocalDataOnly(alsoSignOut: Boolean = false) {
        launchSafely {
            _uiState.update { it.copy(isBusy = true, busyLabel = appContext.getString(R.string.cloud_msg_deleting_local_workspace)) }
            val snap = prefs.getSnapshot()
            val accountKey = snap.cloudAccountV1.signedInAccountKey
            if (alsoSignOut && accountKey.isNotBlank()) {
                CloudBackupScheduler.cancelAllForAccount(appContext, accountKey)
                CloudBackupCredentialStore.clearForAccount(appContext, accountKey)
                ProfileAvatarDownloader.deleteForAccount(appContext, accountKey)
                driveAuthClient.invalidateToken(accountKey)
                googleAuthClient.signOut(appContext)
            }
            withContext(Dispatchers.IO) {
                CloudBackupChangeObserver.runSuppressed {
                    BackupManager.clearAllUserData(
                        db = db,
                        prefs = prefs,
                        context = appContext,
                        journalFile = BackupManager.defaultRestoreJournalFile(appContext),
                        preserveCloudAccount = !alsoSignOut
                    )
                }
            }
            onAfterDataMutated()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyLabel = "",
                    activeModal = null,
                    statusMessage = if (alsoSignOut) {
                        appContext.getString(R.string.cloud_local_data_cleared_message)
                    } else {
                        "Local data cleared. Cloud backups in your Google Drive were left untouched."
                    }
                )
            }
        }
    }

    private suspend fun verifyTokenAccountMatchesProfile(
        profile: GoogleAccountProfile,
        accessToken: String
    ): String? {
        return when (val res = remoteStorage.verifyAccountEmail(accessToken)) {
            is RemoteCloudResult.Success -> {
                val actualEmail = res.value?.trim().orEmpty()
                if (actualEmail.isNotBlank() && !actualEmail.equals(profile.email.trim(), ignoreCase = true)) {
                    "Google Drive permission was granted for $actualEmail instead of ${profile.email}. Please authorize ${profile.email}."
                } else {
                    null
                }
            }
            is RemoteCloudResult.Failure -> remoteErrorMessage(res.error)
        }
    }

    private suspend fun handleDriveAccountMismatch(accountKey: String, message: String) {
        driveAuthClient.invalidateToken(accountKey)
        prefs.update { cur ->
            cur.copy(
                cloudAccountV1 = cur.cloudAccountV1.copy(
                    driveAuthorized = false,
                    lastCloudStatus = CloudBackupSyncStatus.DRIVE_NOT_CONNECTED.name,
                    lastCloudStatusMessage = message
                )
            )
        }
        _uiState.update {
            it.copy(
                isBusy = false,
                busyLabel = "",
                errorMessage = message,
                isRetryableError = true
            )
        }
    }

    private fun remoteErrorMessage(err: RemoteCloudError): String = when (err) {
        is RemoteCloudError.Unauthorized -> err.message
        is RemoteCloudError.InsufficientDriveConsent -> err.message
        is RemoteCloudError.QuotaExceeded -> err.message
        is RemoteCloudError.NotFound -> err.message
        is RemoteCloudError.NetworkOrTransient -> err.message
        is RemoteCloudError.Rejected -> err.message
    }
}

package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.BuildConfig
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary

enum class StartupDestination {
    AUTH_GATE,
    ONBOARDING,
    HOME
}

enum class AccountLinkConflictKind {
    /** Empty local install + remote backup(s) exist -> auto-restore cleanly (or ask password if encrypted). */
    AUTO_RESTORE_EMPTY_LOCAL,
    /** Empty local install + confirmed no remote backups -> proceed to onboarding. */
    PROCEED_EMPTY_NO_BACKUP,
    /** Populated local install + confirmed no remote backups -> prompt user before uploading local data. */
    CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD,
    /** Populated local install + remote backup(s) exist -> let user choose: Keep Local, Restore Cloud, or Replace Cloud. */
    RESOLVE_LOCAL_VS_CLOUD_CONFLICT,
    /** Populated local install + network/auth error during discovery -> keep local data safe, retry discovery later. */
    KEEP_LOCAL_ON_DISCOVERY_ERROR,
    /** Empty local install + network/auth error during discovery -> NEVER treat as empty cloud; ask user to retry or continue offline. */
    RETRY_DISCOVERY_EMPTY_LOCAL
}

enum class AccountSwitchIsolationRequirement {
    SAME_ACCOUNT,
    FIRST_ACCOUNT_BIND,
    DIFFERENT_ACCOUNT_REQUIRES_ISOLATION
}

object AuthStartupPolicy {

    /**
     * Resolves the initial navigation destination without ever locking out upgrading users who
     * already have completed onboarding or populated local Room data.
     */
    fun resolveStartupDestination(
        settings: AppSettings,
        hasPopulatedLocalData: Boolean,
        allowUnconfiguredDevBypass: Boolean = BuildConfig.DEBUG
    ): StartupDestination {
        if (settings.onboardingCompleted || hasPopulatedLocalData) {
            return StartupDestination.HOME
        }
        val cloud = settings.cloudAccountV1
        if (cloud.isSignedIn || (allowUnconfiguredDevBypass && cloud.unconfiguredAuthBypassed)) {
            return StartupDestination.ONBOARDING
        }
        return StartupDestination.AUTH_GATE
    }

    /**
     * Determines what action is safe after Google Drive discovery finishes for a newly signed-in
     * or switched account.
     *
     * Rules enforced:
     * - Network/auth failure is NEVER treated as "no backup exists".
     * - Populated local database is NEVER overwritten automatically.
     * - Existing local data is NEVER uploaded automatically to a newly selected account without consent.
     */
    fun resolvePostDiscoveryDecision(
        hasPopulatedLocalData: Boolean,
        discoverySucceeded: Boolean,
        remoteBackups: List<CloudBackupGenerationSummary>,
        isFreshInstallFlow: Boolean
    ): AccountLinkConflictKind {
        if (!discoverySucceeded) {
            return if (hasPopulatedLocalData) {
                AccountLinkConflictKind.KEEP_LOCAL_ON_DISCOVERY_ERROR
            } else {
                AccountLinkConflictKind.RETRY_DISCOVERY_EMPTY_LOCAL
            }
        }
        val hasRemote = remoteBackups.isNotEmpty()
        return when {
            !hasPopulatedLocalData && hasRemote -> AccountLinkConflictKind.AUTO_RESTORE_EMPTY_LOCAL
            !hasPopulatedLocalData && !hasRemote -> AccountLinkConflictKind.PROCEED_EMPTY_NO_BACKUP
            hasPopulatedLocalData && !hasRemote && !isFreshInstallFlow ->
                AccountLinkConflictKind.CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD
            hasPopulatedLocalData && !hasRemote ->
                AccountLinkConflictKind.CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD
            else -> AccountLinkConflictKind.RESOLVE_LOCAL_VS_CLOUD_CONFLICT
        }
    }

    /**
     * Checks whether signing in with [newAccountKey] differs from [lastBoundAccountKey] so
     * account-specific workers, cached generations, and wrapped passwords are isolated before proceeding.
     */
    fun checkAccountSwitchIsolation(
        lastBoundAccountKey: String,
        newAccountKey: String
    ): AccountSwitchIsolationRequirement {
        val prev = lastBoundAccountKey.trim()
        val next = newAccountKey.trim()
        if (next.isBlank() || prev.isBlank()) return AccountSwitchIsolationRequirement.FIRST_ACCOUNT_BIND
        return if (prev == next) {
            AccountSwitchIsolationRequirement.SAME_ACCOUNT
        } else {
            AccountSwitchIsolationRequirement.DIFFERENT_ACCOUNT_REQUIRES_ISOLATION
        }
    }
}

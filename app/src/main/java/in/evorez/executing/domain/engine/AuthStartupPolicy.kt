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
     * Resolves the initial navigation destination.
     *
     * Sprint 1 rule: Google Sign-In is mandatory and is the *first* gate. A signed-out install
     * never resolves to HOME or ONBOARDING, regardless of how much local data it already holds —
     * otherwise users could reach the dashboard without authenticating (previously the case here
     * because `onboardingCompleted || hasPopulatedLocalData` was checked before the account check).
     *
     * Existing local data is preserved while the user sits on the sign-in screen: it is only
     * *visibility* that is gated, never data deletion. After a successful sign-in the user is
     * routed to HOME (data already present) or ONBOARDING (fresh install).
     *
     * [allowUnconfiguredDevBypass] is honoured only by `unconfiguredAuthBypassed`, which is
     * settable exclusively from debug builds (`GoogleAuthConfig.isDevUnconfiguredBypassAllowed`)
     * and never in a release build.
     */
    fun resolveStartupDestination(
        settings: AppSettings,
        hasPopulatedLocalData: Boolean,
        allowUnconfiguredDevBypass: Boolean = BuildConfig.DEBUG
    ): StartupDestination {
        val cloud = settings.cloudAccountV1
        val authenticated = cloud.isSignedIn ||
            (allowUnconfiguredDevBypass && cloud.unconfiguredAuthBypassed)
        if (!authenticated) {
            return StartupDestination.AUTH_GATE
        }
        return if (settings.onboardingCompleted || hasPopulatedLocalData) {
            StartupDestination.HOME
        } else {
            StartupDestination.ONBOARDING
        }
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

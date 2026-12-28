package `in`.evorez.executing.data.cloud

/**
 * What a failed Drive call means for the account — decided once, in one place.
 *
 * Before this, each call site guessed: the email check treated an expired token as
 * "waiting for network" and retried five times, while the upload path let a 401 through as a plain
 * failure. Both left `driveAuthorized = true`, so the UI kept claiming Drive was connected and the
 * scheduler kept waking up to fail again. An expired grant is not a network problem; it is a
 * re-authentication problem, and the app has to say so.
 *
 * Kept pure (no Android, no Context) so the decision itself is unit-testable without an emulator.
 */
enum class CloudFailureAction {
    /** Transient — let WorkManager back off and try again. */
    RETRY,

    /** The grant is gone or was revoked — stop scheduling and ask the user to reconnect Drive. */
    REAUTHORIZE,

    /** A real, reportable failure: show the message, do not spin. */
    REPORT
}

object CloudFailurePolicy {

    fun actionFor(error: RemoteCloudError): CloudFailureAction = when (error) {
        is RemoteCloudError.Unauthorized -> CloudFailureAction.REAUTHORIZE
        is RemoteCloudError.InsufficientDriveConsent -> CloudFailureAction.REAUTHORIZE
        is RemoteCloudError.NetworkOrTransient -> CloudFailureAction.RETRY
        is RemoteCloudError.QuotaExceeded,
        is RemoteCloudError.NotFound,
        is RemoteCloudError.Rejected -> CloudFailureAction.REPORT
    }

    /**
     * True when the app must stop automated uploads until the user reconnects Drive.
     *
     * Deliberately not "retryable": a retry against a dead grant burns battery and, worse, keeps a
     * green-looking "connected" state in front of a backup that can never happen.
     */
    fun requiresUserReauthorization(error: RemoteCloudError): Boolean =
        actionFor(error) == CloudFailureAction.REAUTHORIZE
}

package `in`.evorez.executing.data.backup

/**
 * Sprint 1, section 09 — one accurate backup state.
 *
 * The screen recording showed contradictory status text during uploads (a snapshot backup being
 * described as a live "Synced" state while an upload was still in flight). [BackupStatus] is a
 * single finite state machine; every surface renders it through [BackupStatusLabels], so the
 * same state can never be described two different ways in two places.
 */
enum class BackupStatus {
    NOT_CONNECTED,
    CONNECTING,
    CHECKING_BACKUPS,
    READY,
    BACKUP_PENDING,
    BACKING_UP,
    BACKUP_COMPLETED,
    RESTORE_IN_PROGRESS,
    WAITING_FOR_NETWORK,
    AUTHORIZATION_REQUIRED,
    BACKUP_FAILED
}

sealed interface BackupEvent {
    data object ConnectRequested : BackupEvent
    data object Connected : BackupEvent
    data object CheckStarted : BackupEvent
    data object CheckFinished : BackupEvent
    data object BackupQueued : BackupEvent
    data object BackupStarted : BackupEvent
    data class BackupSucceeded(val atMillis: Long, val sizeBytes: Long) : BackupEvent
    data class BackupFailed(val message: String) : BackupEvent
    data object RestoreStarted : BackupEvent
    data object RestoreFinished : BackupEvent
    data object NetworkLost : BackupEvent
    data object AuthorizationExpired : BackupEvent
    data object AuthorizationRestored : BackupEvent
    data object Disconnected : BackupEvent
}

data class BackupUiState(
    val status: BackupStatus = BackupStatus.NOT_CONNECTED,
    val lastSuccessfulBackupAtMillis: Long? = null,
    val lastSuccessfulBackupSizeBytes: Long? = null,
    val errorMessage: String? = null
) {
    /** True while bytes are being uploaded. UI must never claim completion in this state. */
    val isUploadInProgress: Boolean get() = status == BackupStatus.BACKING_UP

    /** True when the last known snapshot is still the newest verified copy. */
    val hasVerifiedSnapshot: Boolean get() = lastSuccessfulBackupAtMillis != null
}

object BackupStatusReducer {

    fun reduce(current: BackupUiState, event: BackupEvent): BackupUiState = when (event) {
        BackupEvent.ConnectRequested -> current.copy(status = BackupStatus.CONNECTING, errorMessage = null)
        BackupEvent.Connected -> current.copy(status = BackupStatus.READY, errorMessage = null)
        BackupEvent.CheckStarted -> current.copy(status = BackupStatus.CHECKING_BACKUPS)
        BackupEvent.CheckFinished -> if (current.status == BackupStatus.CHECKING_BACKUPS) {
            current.copy(status = BackupStatus.READY)
        } else {
            current
        }
        BackupEvent.BackupQueued -> {
            if (current.status == BackupStatus.RESTORE_IN_PROGRESS) current
            else current.copy(status = BackupStatus.BACKUP_PENDING, errorMessage = null)
        }
        BackupEvent.BackupStarted -> {
            if (current.status == BackupStatus.RESTORE_IN_PROGRESS) current
            else current.copy(status = BackupStatus.BACKING_UP, errorMessage = null)
        }
        is BackupEvent.BackupSucceeded -> current.copy(
            status = BackupStatus.BACKUP_COMPLETED,
            lastSuccessfulBackupAtMillis = event.atMillis,
            lastSuccessfulBackupSizeBytes = event.sizeBytes,
            errorMessage = null
        )
        // A failed upload must never erase the last verified snapshot metadata.
        is BackupEvent.BackupFailed -> current.copy(
            status = BackupStatus.BACKUP_FAILED,
            errorMessage = event.message
        )
        BackupEvent.RestoreStarted -> current.copy(status = BackupStatus.RESTORE_IN_PROGRESS)
        BackupEvent.RestoreFinished -> current.copy(status = BackupStatus.READY)
        BackupEvent.NetworkLost -> when (current.status) {
            BackupStatus.BACKING_UP,
            BackupStatus.BACKUP_PENDING,
            BackupStatus.CONNECTING,
            BackupStatus.CHECKING_BACKUPS -> current.copy(status = BackupStatus.WAITING_FOR_NETWORK)
            else -> current
        }
        BackupEvent.AuthorizationExpired -> current.copy(status = BackupStatus.AUTHORIZATION_REQUIRED)
        BackupEvent.AuthorizationRestored -> if (current.status == BackupStatus.AUTHORIZATION_REQUIRED) {
            current.copy(status = BackupStatus.READY)
        } else {
            current
        }
        // Disconnecting keeps the last snapshot metadata: the backup itself still exists.
        BackupEvent.Disconnected -> current.copy(status = BackupStatus.NOT_CONNECTED)
    }
}

/**
 * User-facing wording for each state.
 *
 * Hard rules encoded here (and asserted by tests):
 *  - "Synced" / "Sync" is never used: Executing performs *snapshot* backups, not continuous
 *    live synchronisation.
 *  - While [BackupStatus.BACKING_UP] the only wording is "Backing up…" — never a completion
 *    or success phrase.
 *  - Snapshot metadata is described as "Last backup"/"Backed up", with timestamp and size.
 */
object BackupStatusLabels {

    const val SNAPSHOT_DESCRIPTION = "Snapshot backup"

    private val FORBIDDEN_LIVE_SYNC_WORDING = listOf("synced", "sync", "up to date", "live")

    fun primary(state: BackupUiState): String = when (state.status) {
        BackupStatus.NOT_CONNECTED -> "Not connected"
        BackupStatus.CONNECTING -> "Connecting…"
        BackupStatus.CHECKING_BACKUPS -> "Checking backups…"
        BackupStatus.READY -> "Ready"
        BackupStatus.BACKUP_PENDING -> "Backup pending"
        BackupStatus.BACKING_UP -> "Backing up…"
        BackupStatus.BACKUP_COMPLETED -> "Backed up"
        BackupStatus.RESTORE_IN_PROGRESS -> "Restore in progress"
        BackupStatus.WAITING_FOR_NETWORK -> "Waiting for network"
        BackupStatus.AUTHORIZATION_REQUIRED -> "Drive authorization required"
        BackupStatus.BACKUP_FAILED -> "Backup failed"
    }

    fun detail(state: BackupUiState, formatTimestamp: (Long) -> String): String {
        val stamp = state.lastSuccessfulBackupAtMillis
        return when {
            stamp == null -> "No backup snapshot yet"
            state.status == BackupStatus.BACKING_UP ->
                "Last backup: ${formatTimestamp(stamp)} • new snapshot uploading"
            else -> {
                val size = state.lastSuccessfulBackupSizeBytes
                if (size != null && size > 0) {
                    "Last backup: ${formatTimestamp(stamp)} • ${humanSize(size)}"
                } else {
                    "Last backup: ${formatTimestamp(stamp)}"
                }
            }
        }
    }

    fun error(state: BackupUiState): String? = state.errorMessage

    /** Guard used by tests and code review: this wording must never appear. */
    fun usesForbiddenLiveSyncWording(text: String): Boolean {
        val lower = text.lowercase()
        return FORBIDDEN_LIVE_SYNC_WORDING.any { lower.contains(it) }
    }

    fun humanSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

package `in`.evorez.executing.backup

import com.google.common.truth.Truth.assertThat
import `in`.evorez.executing.data.backup.BackupEvent
import `in`.evorez.executing.data.backup.BackupStatus
import `in`.evorez.executing.data.backup.BackupStatusLabels
import `in`.evorez.executing.data.backup.BackupStatusReducer
import `in`.evorez.executing.data.backup.BackupUiState
import org.junit.Test

/**
 * Sprint 1 — single accurate backup state (requirement 16).
 *
 * These tests encode the exact contradiction seen in the screen recording: a snapshot backup
 * must never be presented as a live "Synced" state, and completion text must never appear
 * while bytes are still uploading.
 */
class BackupStatusReducerTest {

    private fun stateAfter(vararg events: BackupEvent): BackupUiState =
        events.fold(BackupUiState()) { state, event -> BackupStatusReducer.reduce(state, event) }

    @Test
    fun `nothing is claimed before a connection exists`() {
        val state = BackupUiState()
        assertThat(state.status).isEqualTo(BackupStatus.NOT_CONNECTED)
        assertThat(BackupStatusLabels.primary(state)).isEqualTo("Not connected")
        assertThat(BackupStatusLabels.detail(state) { "x" }).isEqualTo("No backup snapshot yet")
    }

    @Test
    fun `connect and check resolve to ready`() {
        val connected = stateAfter(BackupEvent.ConnectRequested, BackupEvent.Connected)
        assertThat(connected.status).isEqualTo(BackupStatus.READY)

        val checked = stateAfter(BackupEvent.CheckStarted, BackupEvent.CheckFinished)
        assertThat(checked.status).isEqualTo(BackupStatus.READY)
    }

    @Test
    fun `an upload in progress never claims success`() {
        val uploading = stateAfter(
            BackupEvent.Connected,
            BackupEvent.BackupQueued,
            BackupEvent.BackupStarted
        )

        assertThat(uploading.status).isEqualTo(BackupStatus.BACKING_UP)
        assertThat(uploading.isUploadInProgress).isTrue()
        assertThat(BackupStatusLabels.primary(uploading)).isEqualTo("Backing up…")
        assertThat(BackupStatusLabels.usesForbiddenLiveSyncWording(BackupStatusLabels.primary(uploading)))
            .isFalse()
    }

    @Test
    fun `a verified upload reports a snapshot with timestamp and size`() {
        val done = stateAfter(
            BackupEvent.Connected,
            BackupEvent.BackupStarted,
            BackupEvent.BackupSucceeded(atMillis = 1_700_000_000_000L, sizeBytes = 2_048L)
        )

        assertThat(done.status).isEqualTo(BackupStatus.BACKUP_COMPLETED)
        assertThat(BackupStatusLabels.primary(done)).isEqualTo("Backed up")
        assertThat(done.lastSuccessfulBackupAtMillis).isEqualTo(1_700_000_000_000L)
        assertThat(done.lastSuccessfulBackupSizeBytes).isEqualTo(2_048L)
        assertThat(BackupStatusLabels.detail(done) { "01 Jan" }).contains("Last backup: 01 Jan")
        assertThat(BackupStatusLabels.detail(done) { "01 Jan" }).contains("2.0 KB")
    }

    @Test
    fun `a failed upload preserves the last verified snapshot`() {
        val failed = stateAfter(
            BackupEvent.Connected,
            BackupEvent.BackupSucceeded(1_600_000_000_000L, 100L),
            BackupEvent.BackupStarted,
            BackupEvent.BackupFailed("Storage full")
        )

        assertThat(failed.status).isEqualTo(BackupStatus.BACKUP_FAILED)
        assertThat(failed.lastSuccessfulBackupAtMillis).isEqualTo(1_600_000_000_000L)
        assertThat(BackupStatusLabels.error(failed)).isEqualTo("Storage full")
    }

    @Test
    fun `losing the network during an upload waits instead of failing`() {
        val waiting = stateAfter(
            BackupEvent.Connected,
            BackupEvent.BackupStarted,
            BackupEvent.NetworkLost
        )

        assertThat(waiting.status).isEqualTo(BackupStatus.WAITING_FOR_NETWORK)
        assertThat(BackupStatusLabels.primary(waiting)).isEqualTo("Waiting for network")
    }

    @Test
    fun `expired drive authorisation is its own state`() {
        val required = stateAfter(
            BackupEvent.Connected,
            BackupEvent.AuthorizationExpired
        )

        assertThat(required.status).isEqualTo(BackupStatus.AUTHORIZATION_REQUIRED)
        assertThat(BackupStatusReducer.reduce(required, BackupEvent.AuthorizationRestored).status)
            .isEqualTo(BackupStatus.READY)
    }

    @Test
    fun `restore blocks concurrent uploads`() {
        val restoring = stateAfter(
            BackupEvent.Connected,
            BackupEvent.RestoreStarted,
            BackupEvent.BackupStarted,
            BackupEvent.BackupQueued
        )

        assertThat(restoring.status).isEqualTo(BackupStatus.RESTORE_IN_PROGRESS)
        assertThat(BackupStatusReducer.reduce(restoring, BackupEvent.Disconnected).status)
            .isEqualTo(BackupStatus.NOT_CONNECTED)
    }

    @Test
    fun `no state is ever described as live synchronisation`() {
        val states = listOf(
            BackupUiState(),
            BackupUiState(status = BackupStatus.CONNECTING),
            BackupUiState(status = BackupStatus.CHECKING_BACKUPS),
            BackupUiState(status = BackupStatus.READY),
            BackupUiState(status = BackupStatus.BACKUP_PENDING),
            BackupUiState(status = BackupStatus.BACKING_UP),
            BackupUiState(status = BackupStatus.BACKUP_COMPLETED),
            BackupUiState(status = BackupStatus.RESTORE_IN_PROGRESS),
            BackupUiState(status = BackupStatus.WAITING_FOR_NETWORK),
            BackupUiState(status = BackupStatus.AUTHORIZATION_REQUIRED),
            BackupUiState(status = BackupStatus.BACKUP_FAILED)
        )
        states.forEach { state ->
            val label = BackupStatusLabels.primary(state)
            assertThat(BackupStatusLabels.usesForbiddenLiveSyncWording(label))
                .isFalse()
        }
    }
}

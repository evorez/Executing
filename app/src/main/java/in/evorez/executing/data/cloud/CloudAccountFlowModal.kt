package `in`.evorez.executing.data.cloud

import android.app.PendingIntent
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.domain.engine.AccountLinkConflictKind
import `in`.evorez.executing.domain.engine.StartupDestination
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary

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

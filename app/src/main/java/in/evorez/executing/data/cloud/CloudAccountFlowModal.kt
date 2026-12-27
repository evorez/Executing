package `in`.evorez.executing.data.cloud

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

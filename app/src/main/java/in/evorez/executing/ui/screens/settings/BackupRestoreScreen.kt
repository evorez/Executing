package `in`.evorez.executing.ui.screens.settings

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import `in`.evorez.executing.data.backup.AndroidBackupDocumentStorage
import `in`.evorez.executing.data.backup.BackupInputFormat
import `in`.evorez.executing.data.backup.BackupDiagnostics
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.RestoreMode
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CloudBackupWriter
import `in`.evorez.executing.data.backup.CloudWriteOutcome
import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.backup.PasswordStrengthTier
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.BackupFreshness
import `in`.evorez.executing.domain.engine.BackupStatus
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.permissions.VisualPermissionKind
import `in`.evorez.executing.ui.components.permissions.VisualPermissionPrimerSheet
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingConfirmDialog
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class EncryptedExportTarget {
    LOCAL_FILE,
    SHARE_ENCRYPTED,
    DRIVE_LINK_FILE,
    DRIVE_SYNC_NOW,
    DRIVE_LINK_FOLDER
}

private enum class PlaintextExportTarget {
    LOCAL_FILE,
    DRIVE_LINK_FILE,
    DRIVE_SYNC_NOW,
    DRIVE_LINK_FOLDER
}

@Composable
fun BackupRestoreScreen(
    habitCount: Int,
    logCount: Int,
    journalCount: Int,
    onBack: () -> Unit,
    onCreateEncryptedBackup: suspend (CharArray) -> String,
    onCreateBackupJson: suspend () -> String,
    onCreateCsv: suspend () -> String,
    onInspectBackupFormat: (String) -> BackupInputFormat = { BackupManager.inspectBackupFormat(it) },
    onValidateEncryptedBackup: suspend (String, CharArray) -> Result<BackupValidationResult.Valid>,
    onValidateBackup: (String) -> BackupValidationResult,
    onRestoreEncryptedBackup: suspend (String, CharArray, RestoreMode) -> Result<BackupPreview>,
    onRestoreBackup: suspend (String, RestoreMode) -> Result<BackupPreview>,
    onRecordLocalBackupSaved: suspend () -> Unit = {},
    onClearAllData: () -> Unit,
    settings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    onCreateEncryptedBackupWithVoice: (suspend (CharArray, Boolean) -> String)? = null,
    onCreateBackupJsonWithVoice: (suspend (Boolean) -> String)? = null,
    onOpenMarkdownExport: () -> Unit = {},
    onOpenAccountCloudBackup: () -> Unit = {},
    // Owner spec 2026-12-24: one switch governs automatic backup; the screen itself is exactly
    // two destinations (Drive / Local) so nothing else competes with them.
    onSetAutoBackup: (Boolean) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var includeVoiceAudioInBackup by remember { mutableStateOf(false) }

    suspend fun buildEncryptedPayload(pwdChars: CharArray): String =
        onCreateEncryptedBackupWithVoice?.invoke(pwdChars, includeVoiceAudioInBackup)
            ?: onCreateEncryptedBackup(pwdChars)

    suspend fun buildPlaintextPayload(): String =
        onCreateBackupJsonWithVoice?.invoke(includeVoiceAudioInBackup)
            ?: onCreateBackupJson()

    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var workingLabel by remember { mutableStateOf<String?>(null) }
    var cloudSyncFailed by remember { mutableStateOf(false) }
    var hasVerifiedDriveAccess by remember(settings.cloudSyncUri) { mutableStateOf<Boolean?>(null) }

    // Transient in-memory password buffers (zeroized immediately after use/dismissal; never persisted).
    var pendingExportTarget by remember { mutableStateOf<EncryptedExportTarget?>(null) }
    var pendingExportPasswordChars by remember { mutableStateOf<CharArray?>(null) }
    var pendingPlaintextWarningTarget by remember { mutableStateOf<PlaintextExportTarget?>(null) }
    var pendingFolderPrimerEncrypted by remember { mutableStateOf(false) }
    var pendingFolderPrimerPlaintext by remember { mutableStateOf(false) }

    var pendingEncryptedRestoreRaw by remember { mutableStateOf<String?>(null) }
    var decryptError by remember { mutableStateOf<String?>(null) }
    var isDecrypting by remember { mutableStateOf(false) }

    var pendingRestoreRaw by remember { mutableStateOf<String?>(null) }
    var pendingRestoreEncrypted by remember { mutableStateOf(false) }
    var pendingRestorePasswordChars by remember { mutableStateOf<CharArray?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    // Merge is the default: it cannot destroy anything, so it needs no typed confirmation.
    var restoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var replaceConfirmText by remember { mutableStateOf("") }
    var restorePhase by remember { mutableStateOf(RestorePhase.IDLE) }
    var showClearConfirm by remember { mutableStateOf(false) }
    // Advanced Drive tooling (folder linking, single-file export, plaintext) sits one tap away and
    // closed by default: the screen offers two destinations and one switch, nothing else competing.
    var advancedToolsOpen by remember { mutableStateOf(false) }

    fun wipeExportPassword() {
        pendingExportPasswordChars?.fill('\u0000')
        pendingExportPasswordChars = null
    }

    fun wipeRestorePassword() {
        pendingRestorePasswordChars?.fill('\u0000')
        pendingRestorePasswordChars = null
    }

    DisposableEffect(Unit) {
        onDispose {
            wipeExportPassword()
            wipeRestorePassword()
        }
    }

    LaunchedEffect(settings.cloudSyncUri, settings.lastCloudSyncAtMillis) {
        val uriStr = settings.cloudSyncUri
        if (uriStr.isBlank()) {
            hasVerifiedDriveAccess = null
            return@LaunchedEffect
        }
        hasVerifiedDriveAccess = withContext(Dispatchers.IO) {
            AndroidBackupDocumentStorage(context).verifyAccess(Uri.parse(uriStr))
        }
    }

    fun performEncryptedDriveFolderWrite(treeUri: Uri, passwordChars: CharArray) {
        scope.launch {
            isWorking = true
            workingLabel = "Encrypting & verifying Drive folder backup..."
            cloudSyncFailed = false
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val payloadBytes = buildEncryptedPayload(passwordChars).toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = treeUri,
                        payloadBytes = payloadBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> outcome
                    is CloudWriteOutcome.Failure -> throw outcome.cause
                }
            }.onSuccess { success ->
                val nowMs = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        cloudSyncEnabled = true,
                        cloudSyncUri = treeUri.toString(),
                        lastCloudSyncAtMillis = nowMs
                    )
                }
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = "Linked Drive folder & verified encrypted backup (${success.displayName ?: "backup"}) at $fmt."
            }.onFailure { err ->
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Encrypted folder backup failed (existing backups preserved): ${err.readableBackupMessage()}"
            }
            passwordChars.fill('\u0000')
            wipeExportPassword()
            workingLabel = null
            isWorking = false
        }
    }

    fun performPlaintextDriveFolderWrite(treeUri: Uri) {
        scope.launch {
            isWorking = true
            workingLabel = "Linking folder & writing unencrypted JSON backup..."
            cloudSyncFailed = false
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val jsonBytes = buildPlaintextPayload().toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = treeUri,
                        payloadBytes = jsonBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> outcome
                    is CloudWriteOutcome.Failure -> throw outcome.cause
                }
            }.onSuccess { success ->
                val nowMs = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        cloudSyncEnabled = true,
                        cloudSyncUri = treeUri.toString(),
                        lastCloudSyncAtMillis = nowMs
                    )
                }
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = "Linked backup folder & wrote unencrypted ${success.displayName ?: "backup"} at $fmt."
            }.onFailure { err ->
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Folder backup failed (existing backups preserved): ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val cloudFolderEncryptedLinker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        AppLockManager.clearSuppressRelock()
        val pwdChars = pendingExportPasswordChars
        pendingExportPasswordChars = null
        if (treeUri == null || pwdChars == null) {
            pwdChars?.fill('\u0000')
            statusIsError = false
            statusMsg = "Versioned Drive folder linking cancelled — existing sync state unchanged."
            return@rememberLauncherForActivityResult
        }
        performEncryptedDriveFolderWrite(treeUri, pwdChars)
    }

    val cloudFolderPlaintextLinker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        AppLockManager.clearSuppressRelock()
        if (treeUri == null) {
            statusIsError = false
            statusMsg = "Versioned Drive folder linking cancelled — existing sync state unchanged."
            return@rememberLauncherForActivityResult
        }
        performPlaintextDriveFolderWrite(treeUri)
    }

    val cloudSyncEncryptedSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        val pwdChars = pendingExportPasswordChars
        pendingExportPasswordChars = null
        if (uri == null || pwdChars == null) {
            pwdChars?.fill('\u0000')
            statusIsError = false
            statusMsg = "Encrypted Drive linking cancelled — existing sync state unchanged."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Encrypting & verifying Drive backup..."
            cloudSyncFailed = false
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val payloadBytes = buildEncryptedPayload(pwdChars).toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = uri,
                        payloadBytes = payloadBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> outcome
                    is CloudWriteOutcome.Failure -> throw outcome.cause
                }
                val nowMs = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        cloudSyncEnabled = true,
                        cloudSyncUri = uri.toString(),
                        lastCloudSyncAtMillis = nowMs
                    )
                }
                nowMs
            }.onSuccess { nowMs ->
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = "Encrypted Drive backup linked & verified at $fmt."
            }.onFailure { err ->
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Encrypted Drive export failed: ${err.readableBackupMessage()}"
            }
            pwdChars.fill('\u0000')
            workingLabel = null
            isWorking = false
        }
    }

    val cloudSyncPlaintextSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        if (uri == null) {
            statusIsError = false
            statusMsg = "Google Drive linking cancelled — existing sync state unchanged."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Linking & exporting unencrypted JSON to Drive..."
            cloudSyncFailed = false
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
                val payloadBytes = buildPlaintextPayload().toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = uri,
                        payloadBytes = payloadBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> outcome
                    is CloudWriteOutcome.Failure -> throw outcome.cause
                }
                val nowMs = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        cloudSyncEnabled = true,
                        cloudSyncUri = uri.toString(),
                        lastCloudSyncAtMillis = nowMs
                    )
                }
                nowMs
            }.onSuccess { nowMs ->
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = "Unencrypted Drive JSON backup linked & exported at $fmt."
            }.onFailure { err ->
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Google Drive export failed: ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    fun syncLinkedCloudEncrypted(passwordChars: CharArray) {
        val uriStr = settings.cloudSyncUri
        if (uriStr.isBlank()) {
            pendingExportPasswordChars = passwordChars
            launchSafPickerSafelyBackup(
                onError = { msg ->
                    wipeExportPassword()
                    statusIsError = true
                    statusMsg = msg
                }
            ) { cloudSyncEncryptedSaver.launch("executing_gdrive_sync.execbak") }
            return
        }
        scope.launch {
            isWorking = true
            workingLabel = "Encrypting & verifying Google Drive backup..."
            cloudSyncFailed = false
            runCatching {
                val uri = Uri.parse(uriStr)
                val payloadBytes = buildEncryptedPayload(passwordChars).toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = uri,
                        payloadBytes = payloadBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> {
                        val nowMs = System.currentTimeMillis()
                        onUpdateSettings { it.copy(cloudSyncEnabled = true, lastCloudSyncAtMillis = nowMs) }
                        nowMs to outcome
                    }
                    is CloudWriteOutcome.Failure -> {
                        val prefix = if (outcome.previousBackupPreserved) {
                            "Previous valid backup was preserved. "
                        } else {
                            ""
                        }
                        throw IOException("$prefix${outcome.cause.readableBackupMessage()}", outcome.cause)
                    }
                }
            }.onSuccess { (nowMs, outcome) ->
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = if (outcome.versioned && outcome.displayName != null) {
                    "Saved & verified encrypted Drive backup (${outcome.displayName}) at $fmt."
                } else {
                    "Encrypted backup exported & verified on Google Drive at $fmt."
                }
            }.onFailure { err ->
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Encrypted Drive export failed: ${err.readableBackupMessage()}"
            }
            passwordChars.fill('\u0000')
            wipeExportPassword()
            workingLabel = null
            isWorking = false
        }
    }

    fun syncLinkedCloudPlaintext() {
        val uriStr = settings.cloudSyncUri
        if (uriStr.isBlank()) {
            launchSafPickerSafelyBackup(
                onError = { msg -> statusIsError = true; statusMsg = msg }
            ) { cloudSyncPlaintextSaver.launch("executing_gdrive_sync.json") }
            return
        }
        scope.launch {
            isWorking = true
            workingLabel = "Exporting unencrypted JSON backup to Google Drive..."
            cloudSyncFailed = false
            runCatching {
                val uri = Uri.parse(uriStr)
                val jsonBytes = buildPlaintextPayload().toByteArray(Charsets.UTF_8)
                val outcome = withContext(Dispatchers.IO) {
                    CloudBackupWriter.writeBackupSafely(
                        storage = AndroidBackupDocumentStorage(context),
                        targetUri = uri,
                        payloadBytes = jsonBytes
                    )
                }
                when (outcome) {
                    is CloudWriteOutcome.Success -> {
                        val nowMs = System.currentTimeMillis()
                        onUpdateSettings { it.copy(cloudSyncEnabled = true, lastCloudSyncAtMillis = nowMs) }
                        nowMs to outcome
                    }
                    is CloudWriteOutcome.Failure -> {
                        val prefix = if (outcome.previousBackupPreserved) {
                            "Previous valid backup was preserved. "
                        } else {
                            ""
                        }
                        throw IOException("$prefix${outcome.cause.readableBackupMessage()}", outcome.cause)
                    }
                }
            }.onSuccess { (nowMs, outcome) ->
                val fmt = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(nowMs))
                statusIsError = false
                cloudSyncFailed = false
                statusMsg = if (outcome.versioned && outcome.displayName != null) {
                    "Saved unencrypted backup (${outcome.displayName}) at $fmt."
                } else {
                    "Unencrypted backup exported to Google Drive at $fmt."
                }
            }.onFailure { err ->
                statusIsError = true
                cloudSyncFailed = true
                statusMsg = "Google Drive export failed: ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val encryptedBackupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        val pwdChars = pendingExportPasswordChars
        pendingExportPasswordChars = null
        if (uri == null || pwdChars == null) {
            pwdChars?.fill('\u0000')
            statusIsError = false
            statusMsg = "Encrypted backup export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Deriving key & encrypting portable backup..."
            runCatching {
                val encryptedText = buildEncryptedPayload(pwdChars)
                val bytes = encryptedText.toByteArray(Charsets.UTF_8)
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for the selected destination.")
                    try {
                        out.use { stream ->
                            stream.write(bytes)
                            stream.flush()
                        }
                    } catch (writeErr: Throwable) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                        throw writeErr
                    }
                    val verified = context.contentResolver.openInputStream(uri)?.use { input ->
                        BackupManager.readBoundedBackupUtf8(input, BackupManager.MAX_ENCRYPTED_BACKUP_BYTES).getOrNull()
                    }
                    if (verified == null || verified != encryptedText) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                        throw IOException("Backup file could not be verified after writing.")
                    }
                }
                onRecordLocalBackupSaved()
            }.onSuccess {
                statusIsError = false
                statusMsg = "Encrypted backup (.execbak) saved and verified."
            }.onFailure { err ->
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                statusIsError = true
                statusMsg = "Encrypted backup failed: ${err.readableBackupMessage()}"
            }
            pwdChars.fill('\u0000')
            workingLabel = null
            isWorking = false
        }
    }

    val plaintextBackupSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        if (uri == null) {
            statusIsError = false
            statusMsg = "Unencrypted backup export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Generating unencrypted JSON backup..."
            runCatching {
                val jsonStr = buildPlaintextPayload()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for the selected destination.")
                    try {
                        out.use { stream ->
                            stream.write(jsonStr.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    } catch (writeErr: Throwable) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                        throw writeErr
                    }
                }
                onRecordLocalBackupSaved()
            }.onSuccess {
                statusIsError = false
                statusMsg = "Unencrypted JSON backup saved. Keep this file private."
            }.onFailure { err ->
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                statusIsError = true
                statusMsg = "Backup export failed: ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val csvSaver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        if (uri == null) {
            statusIsError = false
            statusMsg = "CSV export cancelled."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Exporting CSV..."
            runCatching {
                val csv = onCreateCsv()
                withContext(Dispatchers.IO) {
                    val out = context.contentResolver.openOutputStream(uri, "wt")
                        ?: context.contentResolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open output stream for the selected CSV file.")
                    try {
                        out.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        }
                    } catch (writeErr: Throwable) {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                        throw writeErr
                    }
                }
            }.onSuccess {
                statusIsError = false
                statusMsg = "CSV exported successfully."
            }.onFailure { err ->
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                statusIsError = true
                statusMsg = "CSV export failed: ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    val backupOpener = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        AppLockManager.clearSuppressRelock()
        if (uri == null) {
            statusIsError = false
            statusMsg = "Backup selection cancelled — existing data unchanged."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            isWorking = true
            workingLabel = "Inspecting backup file..."
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    val declaredSize = runCatching {
                        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                            val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (idx >= 0 && cursor.moveToFirst() && !cursor.isNull(idx)) cursor.getLong(idx) else null
                        }
                    }.getOrNull()
                    if (declaredSize != null && declaredSize > BackupManager.MAX_ENCRYPTED_BACKUP_BYTES) {
                        throw IllegalArgumentException(
                            "Backup file exceeds the ${BackupManager.MAX_ENCRYPTED_BACKUP_BYTES / (1024L * 1024L)} MB safety limit."
                        )
                    }
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IOException("Unable to open the selected backup file.")
                    input.use { stream ->
                        BackupManager.readBoundedBackupUtf8(stream, BackupManager.MAX_ENCRYPTED_BACKUP_BYTES).getOrThrow()
                    }
                }
                val format = withContext(Dispatchers.Default) {
                    onInspectBackupFormat(raw)
                }
                raw to format
            }.onSuccess { (raw, format) ->
                when (format) {
                    BackupInputFormat.ENCRYPTED_PORTABLE -> {
                        pendingEncryptedRestoreRaw = raw
                        decryptError = null
                        statusMsg = null
                        statusIsError = false
                    }
                    BackupInputFormat.PLAINTEXT_JSON -> {
                        when (val res = withContext(Dispatchers.Default) { onValidateBackup(raw) }) {
                            is BackupValidationResult.Valid -> {
                                wipeRestorePassword()
                                pendingRestoreRaw = raw
                                pendingRestoreEncrypted = false
                                pendingPreview = res.preview
                                statusMsg = null
                                statusIsError = false
                            }
                            is BackupValidationResult.Invalid -> {
                                statusIsError = true
                                statusMsg = res.reason
                            }
                        }
                    }
                    BackupInputFormat.UNKNOWN -> {
                        statusIsError = true
                        statusMsg = "Unrecognized backup format. Select an EXECUTING .execbak encrypted backup or legacy .json backup."
                    }
                }
            }.onFailure { err ->
                statusIsError = true
                statusMsg = "Could not read selected file: ${err.readableBackupMessage()}"
            }
            workingLabel = null
            isWorking = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(title = "Backup & Restore", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val cloud = settings.cloudAccountV1
                ExecutingCard(elevated = true) {
                    Text(
                        text = stringResource(R.string.ui_backup_opt_drive),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ui_backup_opt_drive_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    // Honest status: the label reports the last successful write and its age, never a
                    // signed-in account dressed up as a finished backup.
                    val backupStatus = remember(cloud.isSignedIn, settings.lastCloudSyncAtMillis) {
                        BackupStatus.describe(
                            signedIn = cloud.isSignedIn,
                            lastBackupAtMillis = settings.lastCloudSyncAtMillis,
                            nowMillis = BackupStatus.now()
                        )
                    }
                    Text(
                        text = when (backupStatus.freshness) {
                            BackupFreshness.NOT_CONNECTED -> stringResource(R.string.ui_backup_status_not_connected)
                            BackupFreshness.NEVER -> stringResource(R.string.ui_backup_status_never)
                            BackupFreshness.JUST_NOW -> stringResource(R.string.ui_backup_status_just_now)
                            BackupFreshness.HOURS_AGO ->
                                stringResource(R.string.ui_backup_status_hours, backupStatus.amount)
                            BackupFreshness.DAYS_AGO ->
                                stringResource(R.string.ui_backup_status_days, backupStatus.amount)
                            BackupFreshness.WEEKS_AGO ->
                                stringResource(R.string.ui_backup_status_weeks, backupStatus.amount)
                            BackupFreshness.MONTHS_AGO ->
                                stringResource(R.string.ui_backup_status_months, backupStatus.amount)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (backupStatus.freshness == BackupFreshness.NEVER ||
                            backupStatus.freshness == BackupFreshness.NOT_CONNECTED
                        ) colors.warning else colors.textSecondary
                    )
                    if (cloud.isSignedIn) {
                        Text(
                            text = "${cloud.signedInEmail} · ${if (cloud.autoCloudBackupEnabled) "Auto Backup On" else "Auto Backup Off"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenAccountCloudBackup,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(if (cloud.isSignedIn) "Manage Account & Cloud Backup" else "Open Account & Cloud Backup")
                    }
                }
            }

            item {
                val localStamp = remember(settings.lastLocalBackupAtMillis) {
                    if (settings.lastLocalBackupAtMillis > 0L) {
                        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
                            .format(Date(settings.lastLocalBackupAtMillis))
                    } else {
                        "Not created yet"
                    }
                }
                val driveStamp = remember(settings.lastCloudSyncAtMillis) {
                    if (settings.lastCloudSyncAtMillis > 0L) {
                        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
                            .format(Date(settings.lastCloudSyncAtMillis))
                    } else {
                        "Not synced yet"
                    }
                }
                ExecutingCard(elevated = true) {
                    Text(
                        text = stringResource(R.string.ui_backup_opt_local),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ui_backup_opt_local_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$habitCount tasks · $logCount logs · $journalCount journal entries",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Last local backup: $localStamp",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "Last Drive backup: $driveStamp",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            if (isWorking && workingLabel != null) {
                item {
                    ExecutingCard(elevated = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = workingLabel.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            if (statusMsg != null) {
                item {
                    ExecutingCard(accentBorder = statusIsError) {
                        Text(
                            text = statusMsg.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (statusIsError) colors.danger else colors.success
                        )
                    }
                }
            }

            item {
                val cloud = settings.cloudAccountV1
                ExecutingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ui_backup_auto_title),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (!cloud.isSignedIn) {
                                    "Sign in to Google Drive first; after that backups run on their own."
                                } else if (cloud.autoCloudBackupEnabled) {
                                    "On · snapshots are written automatically"
                                } else {
                                    "Off · backups happen only when you tap"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = cloud.autoCloudBackupEnabled,
                            enabled = cloud.isSignedIn,
                            onCheckedChange = { onSetAutoBackup(it) }
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { advancedToolsOpen = !advancedToolsOpen },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill)
                ) {
                    Text(
                        text = stringResource(
                            if (advancedToolsOpen) R.string.ui_backup_advanced_hide
                            else R.string.ui_backup_advanced_show
                        ),
                        color = colors.textSecondary
                    )
                }
            }

            if (advancedToolsOpen) {
            item {
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_encrypted_backup_recommended),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                            color = colors.accent
                        )
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = colors.accentSoft
                        ) {
                            Text(stringResource(R.string.ui_aes_256_gcm),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(stringResource(R.string.ui_protects_your_tasks_journal_entries_notes_goals_streaks_r),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(stringResource(R.string.ui_passwords_are_never_saved_or_recoverable_keep_your_backup),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warning
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ui_include_voice_recordings),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary
                            )
                            Text(stringResource(R.string.ui_optional_audio_bundle_capped_at_10_mb_off_by_default),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Switch(
                            checked = includeVoiceAudioInBackup,
                            onCheckedChange = { includeVoiceAudioInBackup = it }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { pendingExportTarget = EncryptedExportTarget.LOCAL_FILE },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.ui_create_encrypted_backup))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { pendingExportTarget = EncryptedExportTarget.SHARE_ENCRYPTED },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_share_encrypted_backup), color = colors.textPrimary) }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { pendingPlaintextWarningTarget = PlaintextExportTarget.LOCAL_FILE },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_unencrypted_backup), color = colors.textSecondary) }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            launchSafPickerSafelyBackup(
                                onError = { msg -> statusIsError = true; statusMsg = msg }
                            ) { csvSaver.launch("executing_records_${System.currentTimeMillis()}.csv") }
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_export_task_focus_csv), color = colors.textPrimary) }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenMarkdownExport,
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_markdown_obsidian_export), color = colors.accent) }
                }
            }
            }

            if (advancedToolsOpen) {
            item {
                val isDriveLinked = settings.cloudSyncUri.isNotBlank()
                val isSyncActive = settings.cloudSyncEnabled && isDriveLinked
                val accessLost = isDriveLinked && hasVerifiedDriveAccess == false
                val hasConfirmedBackup = isSyncActive && hasVerifiedDriveAccess == true && settings.lastCloudSyncAtMillis > 0L
                val badgeText = when {
                    isWorking -> "WORKING"
                    cloudSyncFailed -> "FAILED"
                    !isDriveLinked -> "UNLINKED"
                    accessLost -> "ACCESS LOST"
                    !isSyncActive -> "OFF"
                    hasVerifiedDriveAccess == null -> "CHECKING"
                    !hasConfirmedBackup -> "NOT BACKED UP"
                    else -> "LINKED"
                }
                val badgeBg = when {
                    cloudSyncFailed || accessLost -> colors.danger.copy(alpha = 0.14f)
                    hasConfirmedBackup -> colors.success.copy(alpha = 0.14f)
                    isSyncActive && hasVerifiedDriveAccess == true -> colors.accentSoft
                    else -> colors.surfaceMuted
                }
                val badgeFg = when {
                    cloudSyncFailed || accessLost -> colors.danger
                    hasConfirmedBackup -> colors.success
                    isSyncActive && hasVerifiedDriveAccess == true -> colors.accent
                    else -> colors.textSecondary
                }
                ExecutingCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_google_drive_saf_sync),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                            color = colors.accent
                        )
                        Surface(
                            shape = RoundedCornerShape(ExecutingRadii.pill),
                            color = badgeBg
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSwitchRow(
                        title = "Enable Linked Drive Export",
                        checked = isSyncActive
                    ) { enabled ->
                        if (enabled && !isDriveLinked) {
                            pendingExportTarget = EncryptedExportTarget.DRIVE_LINK_FOLDER
                        } else {
                            cloudSyncFailed = false
                            onUpdateSettings { it.copy(cloudSyncEnabled = enabled) }
                        }
                    }
                    Text(stringResource(R.string.ui_passwords_are_never_retained_for_background_sync_encrypte),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    when {
                        !isDriveLinked -> {
                            Text(stringResource(R.string.ui_no_google_drive_file_or_folder_linked_yet),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        accessLost -> {
                            Text(stringResource(R.string.ui_saved_drive_link_lost_permission_or_the_target_was_delete),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger
                            )
                        }
                        !isSyncActive -> {
                            Text(stringResource(R.string.ui_linked_drive_export_is_paused_turn_it_on_above_to_export),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        hasVerifiedDriveAccess == null -> {
                            Text(stringResource(R.string.ui_checking_drive_destination_access),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        settings.lastCloudSyncAtMillis > 0L -> {
                            val fmt = remember(settings.lastCloudSyncAtMillis) {
                                SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
                                    .format(Date(settings.lastCloudSyncAtMillis))
                            }
                            Text(
                                text = "Last verified Drive export: $fmt",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        else -> {
                            Text(stringResource(R.string.ui_drive_link_verified_but_no_backup_has_been_exported_yet),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            pendingExportTarget = when {
                                !isDriveLinked || accessLost -> EncryptedExportTarget.DRIVE_LINK_FOLDER
                                else -> EncryptedExportTarget.DRIVE_SYNC_NOW
                            }
                        },
                        enabled = !isWorking && (!isDriveLinked || accessLost || isSyncActive),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(
                            when {
                                !isDriveLinked -> "Link Encrypted Drive Folder & Export"
                                accessLost -> "Re-link Encrypted Drive Folder"
                                cloudSyncFailed -> "Retry Encrypted Drive Export"
                                else -> "Export Encrypted Backup to Drive"
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { pendingExportTarget = EncryptedExportTarget.DRIVE_LINK_FILE },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Text(
                            if (isDriveLinked) "Change Drive File Destination (.execbak)" else "Link Single Drive File (.execbak)",
                            color = colors.textPrimary
                        )
                    }
                    if (isDriveLinked && !accessLost && isSyncActive) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { pendingPlaintextWarningTarget = PlaintextExportTarget.DRIVE_SYNC_NOW },
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) { Text(stringResource(R.string.ui_unencrypted_backup_to_drive), color = colors.textSecondary) }
                    }
                }
            }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_restore_from_backup),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(stringResource(R.string.ui_supports_encrypted_execbak_backups_and_json_backups_files),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            launchSafPickerSafelyBackup(
                                onError = { msg -> statusIsError = true; statusMsg = msg }
                            ) { backupOpener.launch(arrayOf("*/*")) }
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_restore_backup_execbak_or_json), color = colors.textPrimary) }
                }
            }

            item {
                ExecutingCard {
                    Text(stringResource(R.string.ui_danger_zone),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                        color = colors.danger
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) { Text(stringResource(R.string.ui_delete_all_local_data), color = colors.danger) }
                }
            }
        }
    }

    val exportTargetSnapshot = pendingExportTarget
    if (exportTargetSnapshot != null) {
        val target = exportTargetSnapshot
        EncryptedBackupCreatePasswordDialog(
            onConfirm = { passwordChars ->
                pendingExportTarget = null
                when (target) {
                    EncryptedExportTarget.LOCAL_FILE -> {
                        wipeExportPassword()
                        pendingExportPasswordChars = passwordChars
                        launchSafPickerSafelyBackup(
                            onError = { msg ->
                                wipeExportPassword()
                                statusIsError = true
                                statusMsg = msg
                            }
                        ) { encryptedBackupSaver.launch("executing_backup_${System.currentTimeMillis()}.execbak") }
                    }
                    EncryptedExportTarget.DRIVE_LINK_FILE -> {
                        wipeExportPassword()
                        pendingExportPasswordChars = passwordChars
                        launchSafPickerSafelyBackup(
                            onError = { msg ->
                                wipeExportPassword()
                                statusIsError = true
                                statusMsg = msg
                            }
                        ) { cloudSyncEncryptedSaver.launch("executing_gdrive_sync.execbak") }
                    }
                    EncryptedExportTarget.DRIVE_LINK_FOLDER -> {
                        wipeExportPassword()
                        pendingExportPasswordChars = passwordChars
                        pendingFolderPrimerEncrypted = true
                    }
                    EncryptedExportTarget.DRIVE_SYNC_NOW -> {
                        syncLinkedCloudEncrypted(passwordChars)
                    }
                    EncryptedExportTarget.SHARE_ENCRYPTED -> {
                        scope.launch {
                            isWorking = true
                            workingLabel = "Preparing encrypted backup to share..."
                            try {
                                val payload = buildEncryptedPayload(passwordChars)
                                val shareUri = withContext(Dispatchers.IO) {
                                    val dir = File(context.cacheDir, "backups").apply { mkdirs() }
                                    dir.listFiles()?.forEach { old -> old.delete() }
                                    val file = File(dir, "executing_backup_${System.currentTimeMillis()}.execbak")
                                    file.writeText(payload, Charsets.UTF_8)
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    putExtra(Intent.EXTRA_SUBJECT, "EXECUTING Encrypted Backup")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                AppLockManager.suppressNextRelockForSystemActivity()
                                context.startActivity(Intent.createChooser(sendIntent, "Share Encrypted Backup"))
                                onRecordLocalBackupSaved()
                                statusIsError = false
                                statusMsg = "Encrypted backup ready to share."
                            } catch (err: Throwable) {
                                statusIsError = true
                                statusMsg = "Could not share backup: ${err.readableBackupMessage()}"
                            } finally {
                                passwordChars.fill('\u0000')
                                workingLabel = null
                                isWorking = false
                            }
                        }
                    }
                }
            },
            onDismiss = {
                pendingExportTarget = null
            }
        )
    }

    val plaintextTargetSnapshot = pendingPlaintextWarningTarget
    if (plaintextTargetSnapshot != null) {
        val target = plaintextTargetSnapshot
        val audioWarning = if (includeVoiceAudioInBackup) {
            "\n\nVoice recordings will also be embedded as unencrypted Base64 audio inside the JSON file."
        } else {
            ""
        }
        ExecutingConfirmDialog(
            title = "Create Unencrypted Backup?",
            message = "Unencrypted backups store your journal entries, personal notes, goals, and activity logs in readable plaintext. Anyone with access to the exported file or cloud folder can read your personal data.$audioWarning\n\nUse an encrypted .execbak backup whenever possible.",
            confirmLabel = "Create Unencrypted Backup",
            isDestructive = true,
            onConfirm = {
                pendingPlaintextWarningTarget = null
                when (target) {
                    PlaintextExportTarget.LOCAL_FILE -> {
                        launchSafPickerSafelyBackup(
                            onError = { msg -> statusIsError = true; statusMsg = msg }
                        ) { plaintextBackupSaver.launch("executing_backup_${System.currentTimeMillis()}.json") }
                    }
                    PlaintextExportTarget.DRIVE_LINK_FILE -> {
                        launchSafPickerSafelyBackup(
                            onError = { msg -> statusIsError = true; statusMsg = msg }
                        ) { cloudSyncPlaintextSaver.launch("executing_gdrive_sync.json") }
                    }
                    PlaintextExportTarget.DRIVE_LINK_FOLDER -> {
                        pendingFolderPrimerPlaintext = true
                    }
                    PlaintextExportTarget.DRIVE_SYNC_NOW -> {
                        syncLinkedCloudPlaintext()
                    }
                }
            },
            onDismiss = {
                pendingPlaintextWarningTarget = null
            }
        )
    }

    if (pendingFolderPrimerEncrypted || pendingFolderPrimerPlaintext) {
        val isEncryptedFolder = pendingFolderPrimerEncrypted
        VisualPermissionPrimerSheet(
            kind = VisualPermissionKind.BACKUP_DIRECTORY,
            onConfirmContinue = {
                pendingFolderPrimerEncrypted = false
                pendingFolderPrimerPlaintext = false
                if (isEncryptedFolder) {
                    launchSafPickerSafelyBackup(
                        onError = { msg ->
                            wipeExportPassword()
                            statusIsError = true
                            statusMsg = msg
                        }
                    ) { cloudFolderEncryptedLinker.launch(null) }
                } else {
                    launchSafPickerSafelyBackup(
                        onError = { msg -> statusIsError = true; statusMsg = msg }
                    ) { cloudFolderPlaintextLinker.launch(null) }
                }
            },
            onDecline = {
                pendingFolderPrimerEncrypted = false
                pendingFolderPrimerPlaintext = false
                if (isEncryptedFolder) wipeExportPassword()
            }
        )
    }

    val encryptedRestoreSnapshot = pendingEncryptedRestoreRaw
    if (encryptedRestoreSnapshot != null) {
        val encryptedRaw = encryptedRestoreSnapshot
        EncryptedBackupDecryptPasswordDialog(
            isBusy = isDecrypting,
            errorMessage = decryptError,
            onSubmit = { passwordChars ->
                scope.launch {
                    isDecrypting = true
                    decryptError = null
                    val validationResult = onValidateEncryptedBackup(encryptedRaw, passwordChars.copyOf())
                    if (validationResult.isSuccess) {
                        val valid = validationResult.getOrThrow()
                        wipeRestorePassword()
                        pendingRestorePasswordChars = passwordChars
                        pendingRestoreRaw = encryptedRaw
                        pendingRestoreEncrypted = true
                        pendingPreview = valid.preview
                        pendingEncryptedRestoreRaw = null
                    } else {
                        passwordChars.fill('\u0000')
                        decryptError = validationResult.exceptionOrNull()?.readableBackupMessage()
                            ?: "Incorrect password or damaged backup file. Existing data was left untouched."
                    }
                    isDecrypting = false
                }
            },
            onDismiss = {
                pendingEncryptedRestoreRaw = null
                decryptError = null
                isDecrypting = false
            }
        )
    }

    val previewSnapshot = pendingPreview
    val restoreRawSnapshot = pendingRestoreRaw
    if (previewSnapshot != null && restoreRawSnapshot != null) {
        val p = previewSnapshot
        RestorePreviewDialog(
            preview = p,
            accountLabel = settings.cloudAccountV1.signedInEmail.ifBlank {
                "the Google account currently signed in on this device"
            },
            mode = restoreMode,
            onModeChange = { restoreMode = it },
            replaceConfirmText = replaceConfirmText,
            onReplaceConfirmTextChange = { replaceConfirmText = it },
            onConfirm = {
                val raw = restoreRawSnapshot
                val wasEncrypted = pendingRestoreEncrypted
                val pwdChars = pendingRestorePasswordChars
                val chosenMode = restoreMode
                pendingPreview = null
                pendingRestoreRaw = null
                pendingRestoreEncrypted = false
                pendingRestorePasswordChars = null
                replaceConfirmText = ""
                scope.launch {
                    isWorking = true
                    restorePhase = RestorePhase.RESTORING
                    workingLabel = when {
                        wasEncrypted && chosenMode == RestoreMode.MERGE -> "Decrypting & merging backup..."
                        wasEncrypted -> "Decrypting & replacing data..."
                        chosenMode == RestoreMode.MERGE -> "Verifying & merging backup..."
                        else -> "Verifying & replacing data..."
                    }
                    val res = if (wasEncrypted && pwdChars != null) {
                        onRestoreEncryptedBackup(raw, pwdChars, chosenMode)
                    } else {
                        pwdChars?.fill('\u0000')
                        onRestoreBackup(raw, chosenMode)
                    }
                    if (res.isSuccess) {
                        restorePhase = RestorePhase.SUCCESS
                        statusIsError = false
                        val merged = if (chosenMode == RestoreMode.MERGE) {
                            "Backup merged successfully. Nothing that was already on this device was removed."
                        } else {
                            "Backup restored successfully. Previous local data was replaced."
                        }
                        // Anything the restore had to drop is said out loud, once. Silence here was the
                        // reason a lost voice clip could go unnoticed for weeks.
                        val dropped = BackupDiagnostics.drain()
                        statusMsg = if (dropped.isEmpty()) {
                            merged
                        } else {
                            merged + " " + context.getString(
                                R.string.ui_backup_restore_incomplete,
                                dropped.size
                            )
                        }
                    } else {
                        restorePhase = RestorePhase.FAILED
                        statusIsError = true
                        statusMsg = "Restore cancelled - your data was left exactly as it was. Reason: " +
                            (res.exceptionOrNull()?.readableBackupMessage() ?: "Unknown error")
                    }
                    workingLabel = null
                    isWorking = false
                }
            },
            onDismiss = {
                wipeRestorePassword()
                pendingPreview = null
                pendingRestoreRaw = null
                pendingRestoreEncrypted = false
                replaceConfirmText = ""
            }
        )
    }

    if (showClearConfirm) {
        ExecutingConfirmDialog(
            title = "Delete All Data?",
            message = "This permanently removes all tasks, logs, goals, planner blocks, journal entries, and focus history from this device.",
            confirmLabel = "Delete Everything",
            isDestructive = true,
            onConfirm = {
                onClearAllData()
                showClearConfirm = false
                statusIsError = false
                statusMsg = "Workspace cleared."
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun EncryptedBackupCreatePasswordDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val assessment = remember(password) {
        val chars = password.toCharArray()
        try {
            PasswordStrengthAdvisor.evaluate(chars)
        } finally {
            chars.fill('\u0000')
        }
    }
    // P1.3: a password under 8 characters gets an explicit warning but is still allowed.
    val isWeakLength = password.isNotEmpty() && password.length < 8
    val passwordsMatch = password.isNotEmpty() && password == confirmPassword
    val canSubmit = PasswordStrengthAdvisor.acceptsForBackup(password.toCharArray()) && passwordsMatch

    val tierColor = when (assessment.tier) {
        PasswordStrengthTier.WEAK -> colors.warning
        PasswordStrengthTier.FAIR -> colors.warning
        PasswordStrengthTier.STRONG -> colors.accent
        PasswordStrengthTier.VERY_STRONG -> colors.success
    }
    val tierFraction = when (assessment.tier) {
        PasswordStrengthTier.WEAK -> 0.25f
        PasswordStrengthTier.FAIR -> 0.55f
        PasswordStrengthTier.STRONG -> 0.8f
        PasswordStrengthTier.VERY_STRONG -> 1f
    }

    AlertDialog(
        onDismissRequest = {
            password = ""
            confirmPassword = ""
            onDismiss()
        },
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = {
            Text(stringResource(R.string.ui_encrypt_backup_with_password),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_this_password_protects_your_backup_with_aes_256_gcm_pbkdf),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.ui_backup_password)) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (password.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { tierFraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = tierColor,
                            trackColor = colors.surfaceMuted
                        )
                        Text(
                            text = if (assessment.tier == PasswordStrengthTier.WEAK) {
                                "Weak password warning (non-blocking): ${assessment.guidance}"
                            } else {
                                "${assessment.label}: ${assessment.guidance}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tierColor
                        )
                        if (isWeakLength) {
                            Text(
                                text = "Under 8 characters. This is allowed, but it is the weakest " +
                                    "protection for this file - consider a longer passphrase.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.warning
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(stringResource(R.string.ui_confirm_password)) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    ),
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                    Text(stringResource(R.string.ui_passwords_do_not_match),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.danger
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(stringResource(R.string.ui_if_you_forget_this_password_no_one_including_evorez_can_r),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warning
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chars = password.toCharArray()
                    password = ""
                    confirmPassword = ""
                    onConfirm(chars)
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(stringResource(R.string.ui_continue))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    password = ""
                    confirmPassword = ""
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

@Composable
internal fun EncryptedBackupDecryptPasswordDialog(
    isBusy: Boolean,
    errorMessage: String?,
    onSubmit: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {
            if (!isBusy) {
                password = ""
                onDismiss()
            }
        },
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = {
            Text(stringResource(R.string.ui_unlock_encrypted_backup),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_enter_the_password_used_when_this_backup_was_created_key),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.ui_backup_password)) },
                    singleLine = true,
                    enabled = !isBusy,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    ),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }, enabled = !isBusy) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent
                    )
                    Text(stringResource(R.string.ui_verifying_password_and_authenticating_backup),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chars = password.toCharArray()
                    password = ""
                    onSubmit(chars)
                },
                enabled = !isBusy && password.isNotEmpty(),
                shape = RoundedCornerShape(ExecutingRadii.pill),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(if (isBusy) "Verifying…" else "Decrypt & Preview")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    password = ""
                    onDismiss()
                },
                enabled = !isBusy
            ) {
                Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
            }
        }
    )
}

private fun launchSafPickerSafelyBackup(
    onError: (String) -> Unit,
    launchBlock: () -> Unit
) {
    AppLockManager.suppressNextRelockForSystemActivity()
    runCatching(launchBlock).onFailure { err ->
        AppLockManager.clearSuppressRelock()
        onError("Unable to open system picker: ${err.readableBackupMessage()}")
    }
}

/** Honest restore lifecycle for the UI; never a spinner that lies. */
internal enum class RestorePhase { IDLE, PARSING, PREVIEWING, RESTORING, SUCCESS, FAILED }

/**
 * P1.3 restore preview. Nothing is written until the user confirms here, and the destructive path
 * ("Replace all current data") additionally requires the word REPLACE to be typed.
 */
@Composable
private fun RestorePreviewDialog(
    preview: BackupPreview,
    accountLabel: String,
    mode: RestoreMode,
    onModeChange: (RestoreMode) -> Unit,
    replaceConfirmText: String,
    onReplaceConfirmTextChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val exportedText = remember(preview.exportedAtMillis) {
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(preview.exportedAtMillis))
    }
    val originVersion = preview.appVersionName.ifBlank { "unknown (older backup)" }
    val attachmentBytes = preview.diaryMediaBytes + preview.voiceAudioBytes
    val attachmentsText = when {
        attachmentBytes <= 0L -> "none"
        attachmentBytes < 1024L * 1024L -> "${attachmentBytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", attachmentBytes / (1024.0 * 1024.0))
    }
    val replaceArmed = replaceConfirmText.trim().equals("REPLACE", ignoreCase = true)
    val canConfirm = mode == RestoreMode.MERGE || replaceArmed

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(ExecutingRadii.lg),
        title = { Text(stringResource(R.string.ui_review_this_backup_before_restoring), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(horizontalAlignment = Alignment.Start) {
                Text("Created: $exportedText", style = MaterialTheme.typography.bodyMedium)
                Text("App version: $originVersion", style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (preview.isEncryptedPortable) {
                        "Format: encrypted (AES-256-GCM, ${preview.kdfIterations ?: 210_000} PBKDF2 rounds)"
                    } else {
                        "Format: unencrypted JSON (schema v${preview.schemaVersion})"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Text("Habits: ${preview.habitCount} · Logs: ${preview.habitLogCount}", style = MaterialTheme.typography.bodySmall)
                Text("Goals: ${preview.goalCount} · Priorities: ${preview.taskCount}", style = MaterialTheme.typography.bodySmall)
                Text("Journal: ${preview.journalCount} · Planner blocks: ${preview.blockCount}", style = MaterialTheme.typography.bodySmall)
                Text("Attachments: $attachmentsText", style = MaterialTheme.typography.bodySmall)
                if (preview.warnings.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    preview.warnings.forEach { warning ->
                        Text("· $warning", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Restores into: $accountLabel", style = MaterialTheme.typography.bodyMedium, color = colors.accent)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.ui_how_should_this_be_applied), style = MaterialTheme.typography.titleSmall)
                TextButton(
                    onClick = { onModeChange(RestoreMode.MERGE) },
                    enabled = mode != RestoreMode.MERGE
                ) {
                    Text(if (mode == RestoreMode.MERGE) "● Merge with existing data" else "○ Merge with existing data")
                }
                Text(
                    "Keeps everything already on this device and adds what is missing. Nothing is duplicated, " +
                        "and nothing is deleted. Safe to repeat.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { onModeChange(RestoreMode.REPLACE) },
                    enabled = mode != RestoreMode.REPLACE
                ) {
                    Text(if (mode == RestoreMode.REPLACE) "● Replace all current data" else "○ Replace all current data")
                }
                Text(
                    "Deletes every habit, task, journal entry, tracker and attachment currently in this " +
                        "account, then writes the backup. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warning
                )
                if (mode == RestoreMode.REPLACE) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = replaceConfirmText,
                        onValueChange = onReplaceConfirmTextChange,
                        singleLine = true,
                        label = { Text(stringResource(R.string.ui_type_replace_to_confirm)) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (mode == RestoreMode.REPLACE) colors.warning else colors.accent
                )
            ) {
                Text(if (mode == RestoreMode.MERGE) "Merge Backup" else "Replace Everything")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.a11y_cancel)) }
        }
    )
}

internal fun Throwable.readableBackupMessage(): String {
    return localizedMessage?.takeIf { it.isNotBlank() }
        ?: message?.takeIf { it.isNotBlank() }
        ?: this::class.java.simpleName
}

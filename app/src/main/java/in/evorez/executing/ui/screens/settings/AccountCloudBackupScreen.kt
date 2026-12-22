package `in`.evorez.executing.ui.screens.settings

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EnhancedEncryption
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountUiState
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.model.CloudBackupEncryptionMode
import `in`.evorez.executing.domain.model.CloudBackupGenerationSummary
import `in`.evorez.executing.domain.model.CloudBackupSyncStatus
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.screens.auth.OfficialGoogleSignInButton
import `in`.evorez.executing.ui.screens.auth.findActivityOrSelf
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountCloudBackupScreen(
    settings: AppSettings,
    controller: CloudAccountController,
    uiState: CloudAccountUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenManualBackups: () -> Unit,
    onBack: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val activityContext = context.findActivityOrSelf()
    val cloud = settings.cloudAccountV1
    val profile = cloud.toProfileOrNull()
    val generations = remember(uiState.discoveredGenerations, cloud.cachedGenerationsJson) {
        if (uiState.discoveredGenerations.isNotEmpty()) uiState.discoveredGenerations
        else cloud.parsedGenerations()
    }

    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDisconnectDriveConfirm by remember { mutableStateOf(false) }
    var showDeleteCloudConfirm by remember { mutableStateOf(false) }
    var showDeleteLocalConfirm by remember { mutableStateOf(false) }
    var deleteLocalAlsoSignOut by remember { mutableStateOf(false) }
    var pendingRestoreGen by remember { mutableStateOf<CloudBackupGenerationSummary?>(null) }

    var avatarBitmap by remember(cloud.cachedPhotoPath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(cloud.cachedPhotoPath) {
        avatarBitmap = withContext(Dispatchers.IO) {
            val path = cloud.cachedPhotoPath
            if (path.isBlank()) null
            else runCatching {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }.getOrNull()
        }
    }

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = { Text("Account & Cloud Backup", color = colors.textPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = safeInsets.start, end = safeInsets.end)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = safeInsets.bottom + 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isBusy) {
                ExecutingCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                        Text(uiState.busyLabel.ifBlank { "Syncing..." }, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }

            if (!uiState.statusMessage.isNullOrBlank()) {
                ExecutingCard {
                    Text(uiState.statusMessage, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = colors.danger.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(ExecutingRadii.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 1. Google Account Section
            ExecutingCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("GOOGLE ACCOUNT", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    if (profile != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = avatarBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Profile photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = profile.effectiveDisplayName.take(1).uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.accent
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.effectiveDisplayName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = !uiState.isBusy,
                                onClick = {
                                    AppLockManager.suppressNextRelockForSystemActivity()
                                    controller.signInWithGoogle(activityContext, forceAccountChooser = true)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Switch Account")
                            }
                            OutlinedButton(
                                enabled = !uiState.isBusy,
                                onClick = { showSignOutConfirm = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Sign Out")
                            }
                        }
                    } else {
                        Text(
                            "No Google account linked on this device. Sign in to enable private Google Drive appDataFolder backups and seamless device recovery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OfficialGoogleSignInButton(
                            enabled = !uiState.isBusy && uiState.isOAuthConfigured,
                            isDarkTheme = colors.isDark,
                            onClick = {
                                AppLockManager.suppressNextRelockForSystemActivity()
                                controller.signInWithGoogle(activityContext, forceAccountChooser = false)
                            }
                        )
                        if (!uiState.isOAuthConfigured) {
                            Text(
                                "OAuth Web Client ID is not configured in this build yet (see GOOGLE_AUTH_SETUP.md).",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }

            // 2. Cloud Backup Status & Actions
            if (profile != null) {
                val statusEnum = cloud.syncStatusEnum()
                val lastFormatted = remember(cloud.lastCloudBackupAtMillis) {
                    if (cloud.lastCloudBackupAtMillis > 0L) {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(Date(cloud.lastCloudBackupAtMillis))
                    } else "Never"
                }
                val sizeFormatted = remember(cloud.lastCloudBackupSizeBytes) {
                    formatCloudSize(cloud.lastCloudBackupSizeBytes)
                }

                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (cloud.driveAuthorized) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                    contentDescription = null,
                                    tint = if (cloud.driveAuthorized) colors.accent else colors.textTertiary
                                )
                                Text("GOOGLE DRIVE BACKUP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            Text(
                                text = cloudStatusLabel(statusEnum, cloud.driveAuthorized),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (statusEnum == CloudBackupSyncStatus.FAILED) colors.danger else colors.accent
                            )
                        }

                        Text(
                            text = "Last successful backup: $lastFormatted" + if (sizeFormatted.isNotEmpty()) " ($sizeFormatted)" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        if (cloud.lastCloudStatusMessage.isNotBlank()) {
                            Text(cloud.lastCloudStatusMessage, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }

                        if (!cloud.driveAuthorized) {
                            Button(
                                enabled = !uiState.isBusy,
                                onClick = { controller.requestDriveAuthorizationAndDiscover(activityContext) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) {
                                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connect Google Drive Backup")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    enabled = !uiState.isBusy,
                                    onClick = { controller.backupNow(activityContext) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                                ) {
                                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (statusEnum == CloudBackupSyncStatus.FAILED) "Retry Backup" else "Backup Now")
                                }
                                OutlinedButton(
                                    enabled = !uiState.isBusy,
                                    onClick = { controller.requestDriveAuthorizationAndDiscover(activityContext) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(ExecutingRadii.pill)
                                ) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Refresh List")
                                }
                            }
                        }
                    }
                }

                // 3. Automatic Backup Schedule & Constraints
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AUTOMATIC BACKUP", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        CloudToggleRow(
                            title = "Enable Automatic Cloud Backup",
                            subtitle = "Keeps the latest 3 verified snapshots in your hidden Drive appDataFolder (snapshot backup, not live sync).",
                            checked = cloud.autoCloudBackupEnabled,
                            enabled = cloud.driveAuthorized,
                            onCheckedChange = { controller.updateCloudBackupPreferences(autoEnabled = it) }
                        )
                        CloudToggleRow(
                            title = "Daily Scheduled Backup",
                            subtitle = "Runs once every 24h when network & battery constraints allow.",
                            checked = cloud.dailyScheduleEnabled,
                            enabled = cloud.driveAuthorized && cloud.autoCloudBackupEnabled,
                            onCheckedChange = { controller.updateCloudBackupPreferences(dailyEnabled = it) }
                        )
                        CloudToggleRow(
                            title = "Backup After Meaningful Changes",
                            subtitle = "Debounced update after edits to habits, tasks, goals, or journal.",
                            checked = cloud.changeTriggeredBackupEnabled,
                            enabled = cloud.driveAuthorized && cloud.autoCloudBackupEnabled,
                            onCheckedChange = { controller.updateCloudBackupPreferences(changeTriggeredEnabled = it) }
                        )
                        CloudToggleRow(
                            title = "Wi-Fi Only",
                            subtitle = "Wait for unmetered Wi-Fi before uploading snapshots.",
                            checked = cloud.wifiOnlyBackup,
                            enabled = cloud.driveAuthorized && cloud.autoCloudBackupEnabled,
                            onCheckedChange = { controller.updateCloudBackupPreferences(wifiOnly = it) }
                        )
                        CloudToggleRow(
                            title = "Include Voice Journal Audio",
                            subtitle = "Include voice recordings up to 10 MB total in cloud and manual backups.",
                            checked = settings.voiceJournalIncludeInBackup,
                            enabled = true,
                            onCheckedChange = { checked ->
                                onUpdateSettings {
                                    it.copy(
                                        voiceJournalIncludeInBackup = checked,
                                        diaryV1 = it.diaryV1.copy(includeVoiceInBackup = checked)
                                    )
                                }
                            }
                        )
                        val mediaSummary = remember(settings.diaryV1) {
                            `in`.evorez.executing.platform.journal.DiaryMediaStorage.summarizeStorage(context)
                        }
                        val mediaSizeKb = (mediaSummary.totalBytes / 1024L).coerceAtLeast(0L)
                        CloudToggleRow(
                            title = "Include Diary Journal Entries",
                            subtitle = "Include notebooks, written pages, metadata & bookmarks.",
                            checked = settings.diaryV1.includeJournalTextInBackup,
                            enabled = true,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(diaryV1 = it.diaryV1.copy(includeJournalTextInBackup = checked)) }
                            }
                        )
                        CloudToggleRow(
                            title = "Include Diary Photos (${mediaSummary.photoCount} • ${mediaSizeKb} KB)",
                            subtitle = "Include embedded notebook photos up to 24 MB total.",
                            checked = settings.diaryV1.includePhotosInBackup,
                            enabled = true,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(diaryV1 = it.diaryV1.copy(includePhotosInBackup = checked)) }
                            }
                        )
                        CloudToggleRow(
                            title = "Include Custom Notebook Covers (${mediaSummary.coverCount})",
                            subtitle = "Include user-chosen custom cover photos in backups.",
                            checked = settings.diaryV1.includeCustomCoversInBackup,
                            enabled = true,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(diaryV1 = it.diaryV1.copy(includeCustomCoversInBackup = checked)) }
                            }
                        )
                        CloudToggleRow(
                            title = "Include Diary Sketches",
                            subtitle = "Include vector handwriting & sketch stroke data.",
                            checked = settings.diaryV1.includeSketchesInBackup,
                            enabled = true,
                            onCheckedChange = { checked ->
                                onUpdateSettings { it.copy(diaryV1 = it.diaryV1.copy(includeSketchesInBackup = checked)) }
                            }
                        )
                    }
                }

                // 4. Encryption Mode (Mode A vs Mode B)
                val currentMode = cloud.encryptionModeEnum()
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.EnhancedEncryption, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text("CLOUD ENCRYPTION MODE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = currentMode == CloudBackupEncryptionMode.STANDARD,
                                onClick = {
                                    if (currentMode != CloudBackupEncryptionMode.STANDARD) {
                                        controller.switchToStandardEncryptionMode()
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode A · Standard Drive Backup", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    "Automatic seamless restore on new devices. Protected by your Google account & Drive appDataFolder permissions (no extra user-password encryption layer).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = currentMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED,
                                onClick = {
                                    if (currentMode != CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
                                        controller.clearBannerMessages()
                                        // Open PasswordPromptForBackup via modal
                                        onOpenPasswordSwitch(controller)
                                    }
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mode B · Password-Protected (AES-256-GCM)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(
                                    "Encrypted with your password before upload. Prompts on new devices. Switching replaces earlier unencrypted cloud snapshots after verification.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (currentMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
                            OutlinedButton(
                                enabled = !uiState.isBusy,
                                onClick = { onOpenPasswordSwitch(controller) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Update Cloud Backup Password / Auto-Backup Key")
                            }
                        }
                    }
                }

                // 5. Available Cloud Generations
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AVAILABLE CLOUD GENERATIONS (${generations.size}/3)", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        if (generations.isEmpty()) {
                            Text(
                                "No cloud snapshots recorded yet. Tap Backup Now above to create your first snapshot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        } else {
                            generations.forEach { gen ->
                                val stamp = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                    .format(Date(gen.displayTimestampMillis.coerceAtLeast(0L)))
                                val encLabel = if (gen.encryptionMode == CloudBackupEncryptionMode.PASSWORD_ENCRYPTED) {
                                    "Password-Encrypted"
                                } else {
                                    "Standard"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stamp, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text(
                                            "$encLabel · ${formatCloudSize(gen.sizeBytes)} · ${gen.habitCount} habits · ${gen.journalCount} journals",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        enabled = !uiState.isBusy && cloud.driveAuthorized,
                                        onClick = { pendingRestoreGen = gen },
                                        shape = RoundedCornerShape(ExecutingRadii.pill)
                                    ) {
                                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Restore")
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Disconnect / Delete Cloud
                ExecutingCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("DRIVE & CLOUD DATA CONTROLS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        if (cloud.driveAuthorized) {
                            OutlinedButton(
                                enabled = !uiState.isBusy,
                                onClick = { showDisconnectDriveConfirm = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill)
                            ) {
                                Text("Disconnect Google Drive Backup")
                            }
                        }
                        OutlinedButton(
                            enabled = !uiState.isBusy && cloud.driveAuthorized,
                            onClick = { showDeleteCloudConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Cloud Backups", color = colors.danger)
                        }
                    }
                }
            }

            // 7. Manual Backups & Local Wipe
            ExecutingCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LOCAL & MANUAL TOOLS", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    OutlinedButton(
                        onClick = onOpenManualBackups,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Manual Backups (.json, .execbak, CSV & SAF)")
                    }
                    OutlinedButton(
                        enabled = !uiState.isBusy,
                        onClick = {
                            deleteLocalAlsoSignOut = false
                            showDeleteLocalConfirm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(ExecutingRadii.pill)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Local Data Only", color = colors.danger)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Confirmations
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Sign Out of Google?", color = colors.textPrimary) },
            text = {
                Text(
                    "Automatic cloud backups will pause, but all local habits, journal entries, and settings on this device remain intact.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        controller.signOut()
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showDisconnectDriveConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectDriveConfirm = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Disconnect Google Drive?", color = colors.textPrimary) },
            text = {
                Text(
                    "Revokes Google Drive permission for Executing and pauses automatic cloud backups. Your local workspace and existing cloud snapshots remain untouched.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisconnectDriveConfirm = false
                        controller.disconnectDrive()
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Disconnect") }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDriveConfirm = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showDeleteCloudConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCloudConfirm = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Delete All Cloud Backups?", color = colors.danger) },
            text = {
                Text(
                    "Permanently removes all Executing backup snapshots stored in your Google Drive appDataFolder. Your local data on this device will NOT be deleted.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCloudConfirm = false
                        controller.deleteAllCloudBackups()
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = colors.onAccent)
                ) { Text("Delete Cloud Backups") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCloudConfirm = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    if (showDeleteLocalConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteLocalConfirm = false },
            containerColor = colors.surfaceElevated,
            title = { Text("Delete Local Data?", color = colors.danger) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Permanently deletes all local habits, tasks, goals, focus history, journal entries, voice recordings, and preferences on this device. Cloud snapshots in Google Drive are NOT deleted.",
                        color = colors.textSecondary
                    )
                    if (profile != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = deleteLocalAlsoSignOut,
                                onCheckedChange = { deleteLocalAlsoSignOut = it }
                            )
                            Text("Also sign out of Google account", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteLocalConfirm = false
                        controller.deleteLocalDataOnly(alsoSignOut = deleteLocalAlsoSignOut)
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = colors.onAccent)
                ) { Text("Delete Local Data") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteLocalConfirm = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }

    pendingRestoreGen?.let { gen ->
        val stamp = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(gen.displayTimestampMillis.coerceAtLeast(0L)))
        AlertDialog(
            onDismissRequest = { pendingRestoreGen = null },
            containerColor = colors.surfaceElevated,
            title = { Text("Restore Cloud Snapshot?", color = colors.textPrimary) },
            text = {
                Text(
                    "Restores the snapshot from $stamp (${gen.habitCount} habits, ${gen.journalCount} journal entries) with automatic rollback safety if interrupted.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = gen
                        pendingRestoreGen = null
                        controller.restoreGeneration(target)
                    },
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreGen = null }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

private fun onOpenPasswordSwitch(controller: CloudAccountController) {
    controller.openSwitchToEncryptedPasswordModal()
}

@Composable
private fun CloudToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = ExecutingTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

private fun cloudStatusLabel(status: CloudBackupSyncStatus, driveAuthorized: Boolean): String = when {
    !driveAuthorized -> "Not Connected"
    status == CloudBackupSyncStatus.SYNCED -> "Synced"
    status == CloudBackupSyncStatus.BACKING_UP -> "Backing Up"
    status == CloudBackupSyncStatus.RESTORING -> "Restoring"
    status == CloudBackupSyncStatus.CHECKING -> "Checking"
    status == CloudBackupSyncStatus.WAITING_NETWORK -> "Waiting for Network"
    status == CloudBackupSyncStatus.PASSWORD_REQUIRED -> "Password Required"
    status == CloudBackupSyncStatus.FAILED -> "Attention Needed"
    status == CloudBackupSyncStatus.NOT_CONFIGURED -> "Not Configured"
    else -> "Ready"
}

private fun formatCloudSize(sizeBytes: Long): String = when {
    sizeBytes <= 0L -> ""
    sizeBytes < 1024L -> "$sizeBytes B"
    sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
    else -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024f * 1024f))
}

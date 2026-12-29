package `in`.evorez.executing.ui.screens.auth

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.cloud.CloudAccountController
import `in`.evorez.executing.data.cloud.CloudAccountFlowModal
import `in`.evorez.executing.data.cloud.CloudAccountUiState
import `in`.evorez.executing.domain.engine.AccountLinkConflictKind
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun CloudAccountModalHost(
    controller: CloudAccountController,
    uiState: CloudAccountUiState
) {
    val colors = ExecutingTheme.colors

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        AppLockManager.endExternalAuthFlow()
        controller.handleDriveConsentResult(result.data)
    }

    val modal = uiState.activeModal ?: return

    LaunchedEffect(modal) {
        if (modal is CloudAccountFlowModal.DriveConsentRequired) {
            AppLockManager.beginExternalAuthFlow()
            runCatching {
                consentLauncher.launch(
                    IntentSenderRequest.Builder(modal.pendingIntent.intentSender).build()
                )
            }.onFailure {
                AppLockManager.endExternalAuthFlow()
                controller.dismissModal()
            }
        }
    }

    when (modal) {
        is CloudAccountFlowModal.DriveConsentRequired -> Unit

        is CloudAccountFlowModal.PasswordPromptForRestore -> {
            var password by remember(modal) { mutableStateOf("") }
            var showPwd by remember { mutableStateOf(false) }
            val dateFmt = remember(modal.generation.displayTimestampMillis) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(modal.generation.displayTimestampMillis.coerceAtLeast(0L)))
            }
            AlertDialog(
                onDismissRequest = { controller.dismissModal() },
                containerColor = colors.surfaceElevated,
                title = {
                    Text(stringResource(R.string.ui_decrypt_cloud_backup),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "This cloud backup ($dateFmt) is protected with a password. Enter your backup password to decrypt and restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(R.string.ui_backup_password)) },
                            singleLine = true,
                            visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showPwd = !showPwd }) {
                                    Icon(
                                        imageVector = if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.a11y_toggle_password_visibility)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!modal.errorMessage.isNullOrBlank()) {
                            Text(
                                text = modal.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger
                            )
                        }
                        Text(stringResource(R.string.ui_forgotten_passwords_cannot_be_recovered_by_google_or_evor),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = password.isNotEmpty(),
                        onClick = {
                            val chars = password.toCharArray()
                            password = ""
                            controller.restoreGeneration(
                                generation = modal.generation,
                                passwordChars = chars,
                                navigateHomeOnSuccess = true
                            )
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(stringResource(R.string.ui_decrypt_restore))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { controller.dismissModal() }) {
                        Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                    }
                }
            )
        }

        is CloudAccountFlowModal.PasswordPromptForBackup -> {
            var password by remember(modal) { mutableStateOf("") }
            var confirmPassword by remember(modal) { mutableStateOf("") }
            var showPwd by remember { mutableStateOf(false) }
            var rememberOnDevice by remember { mutableStateOf(true) }
            val advisory = remember(password) { PasswordStrengthAdvisor.evaluate(password.toCharArray()) }
            val mismatch = confirmPassword.isNotEmpty() && password != confirmPassword

            AlertDialog(
                onDismissRequest = { controller.dismissModal() },
                containerColor = colors.surfaceElevated,
                title = {
                    Text(
                        if (modal.isSwitchToEncrypted) "Enable Password-Protected Backup" else "Enter Backup Password",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.ui_your_backup_will_be_encrypted_locally_with_aes_256_gcm_be),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(R.string.ui_backup_password)) },
                            singleLine = true,
                            visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showPwd = !showPwd }) {
                                    Icon(
                                        imageVector = if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.a11y_toggle_password_visibility)
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(stringResource(R.string.ui_confirm_password)) },
                            singleLine = true,
                            visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (password.isNotEmpty()) {
                            Text(
                                text = "Strength: ${advisory.label} — ${advisory.guidance}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                        }
                        if (mismatch) {
                            Text(stringResource(R.string.ui_passwords_do_not_match),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger
                            )
                        }
                        if (!modal.errorMessage.isNullOrBlank()) {
                            Text(
                                text = modal.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Checkbox(
                                checked = rememberOnDevice,
                                onCheckedChange = { rememberOnDevice = it }
                            )
                            Text(stringResource(R.string.ui_store_wrapped_key_in_android_keystore_on_this_device_for),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(stringResource(R.string.ui_unrecoverable_notice_neither_google_nor_evorez_labs_can_r),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = PasswordStrengthAdvisor.acceptsForBackup(password.toCharArray()) &&
                            password == confirmPassword,
                        onClick = {
                            val chars = password.toCharArray()
                            password = ""
                            confirmPassword = ""
                            if (modal.isSwitchToEncrypted) {
                                controller.enablePasswordProtectedMode(
                                    passwordChars = chars,
                                    rememberForAutomaticBackups = rememberOnDevice,
                                    runImmediateEncryptedBackup = true
                                )
                            } else {
                                controller.backupNow(passwordChars = chars)
                            }
                        },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(stringResource(R.string.ui_encrypt_back_up))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { controller.dismissModal() }) {
                        Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                    }
                }
            )
        }

        is CloudAccountFlowModal.ConflictPrompt -> {
            val latest = modal.generations.firstOrNull()
            val latestTime = remember(latest?.displayTimestampMillis) {
                latest?.let {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(it.displayTimestampMillis.coerceAtLeast(0L)))
                }
            }
            AlertDialog(
                onDismissRequest = { controller.dismissModal() },
                containerColor = colors.surfaceElevated,
                title = {
                    Text(
                        when (modal.conflictKind) {
                            AccountLinkConflictKind.CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD ->
                                "Back Up Existing Local Data?"
                            else -> "Existing Data & Cloud Backup Detected"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            when (modal.conflictKind) {
                                AccountLinkConflictKind.CONFIRM_UPLOAD_LOCAL_TO_NEW_CLOUD ->
                                    "This device already has local Executing data and this Google account has no cloud backup yet. Choose whether to upload your local workspace now or keep it local-only."
                                else ->
                                    "Both this device and your Google Drive (${latestTime ?: "snapshot"}) contain Executing data. Nothing has been overwritten. Choose how you want to proceed:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (latest != null) {
                            Text(
                                text = "Cloud snapshot: ${latest.habitCount} habits, ${latest.journalCount} journal entries",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        if (latest != null) {
                            Button(
                                onClick = {
                                    controller.restoreGeneration(latest, navigateHomeOnSuccess = true)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(ExecutingRadii.pill),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                            ) {
                                Text(stringResource(R.string.ui_restore_cloud_backup_replaces_local))
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                controller.keepLocalAndSyncNow()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(ExecutingRadii.pill)
                        ) {
                            Text(
                                if (latest != null) "Keep Local & Replace Cloud Backup"
                                else "Upload Local Data to Google Drive"
                            )
                        }
                        TextButton(
                            onClick = { controller.continueLocalSignedInWithoutDrive() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.ui_keep_local_only_do_not_upload_or_restore), color = colors.textSecondary)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {}
            )
        }

        is CloudAccountFlowModal.AutoRestoreCompleted -> {
            AlertDialog(
                onDismissRequest = { controller.dismissModal() },
                containerColor = colors.surfaceElevated,
                title = {
                    Text(stringResource(R.string.ui_welcome_back), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                },
                text = {
                    Text(
                        "Restored ${modal.preview.habitCount} habits, ${modal.preview.journalCount} journal entries, goals, focus history, and your preferences from Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { controller.dismissModal() },
                        shape = RoundedCornerShape(ExecutingRadii.pill),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) {
                        Text(stringResource(R.string.ui_continue_to_dashboard))
                    }
                }
            )
        }
    }
}

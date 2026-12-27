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
import `in`.evorez.executing.data.backup.BackupManager
import `in`.evorez.executing.data.backup.BackupPreview
import `in`.evorez.executing.data.backup.RestoreMode
import `in`.evorez.executing.data.backup.BackupValidationResult
import `in`.evorez.executing.data.backup.CloudBackupWriter
import `in`.evorez.executing.data.backup.CloudWriteOutcome
import `in`.evorez.executing.data.backup.PasswordStrengthAdvisor
import `in`.evorez.executing.data.backup.PasswordStrengthTier
import `in`.evorez.executing.data.preferences.AppSettings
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

internal fun EncryptedBackupCreatePasswordDialog(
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
    val canSubmit = password.isNotEmpty() && passwordsMatch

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

internal fun launchSafPickerSafelyBackup(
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
internal fun RestorePreviewDialog(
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

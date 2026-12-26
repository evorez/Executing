package `in`.evorez.executing.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.domain.engine.formatTime12Hour
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.platform.export.MarkdownExportWorker
import `in`.evorez.executing.platform.export.MarkdownSafWriteOutcome
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTimePickerDialog
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MarkdownExportSheet(
    settings: AppSettings,
    initialScope: MarkdownExportScope = MarkdownExportScope.DAILY_EXECUTION,
    singleEntryId: Long? = null,
    onDismiss: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRunFolderExport: suspend (Uri, MarkdownExportScope, LocalDate, LocalDate, Long?) -> MarkdownSafWriteOutcome,
    onGenerateSingleMarkdown: suspend (MarkdownExportScope, LocalDate, LocalDate, Long?) -> Pair<String, String>?
) {
    val colors = ExecutingTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedScope by remember(initialScope) { mutableStateOf(initialScope) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    var showPrivacyWarning by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var rangeDays by remember { mutableStateOf(7) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onUpdateSettings {
                val updated = it.copy(markdownExportEnabled = true, markdownExportUri = treeUri.toString())
                MarkdownExportWorker.syncSchedule(context, updated)
                updated
            }
            statusMsg = "Vault folder linked — ready to export into EXECUTING/."
        }
    }

    val singleFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { destUri ->
        if (destUri != null) {
            isWorking = true
            scope.launch {
                val today = LocalDate.now()
                val generated = withContext(Dispatchers.IO) {
                    onGenerateSingleMarkdown(selectedScope, today.minusDays((rangeDays - 1L).coerceAtLeast(0L)), today, singleEntryId)
                }
                if (generated != null) {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            out.write(generated.second.toByteArray(Charsets.UTF_8))
                            out.flush()
                        }
                    }
                    statusMsg = "Saved ${generated.first}"
                } else {
                    statusMsg = "No matching records for this scope."
                }
                isWorking = false
            }
        }
    }

    ModalBottomSheet(shape = ExecutingIOS.sheetShape(),
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Markdown Export",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
            Text(
                text = "Obsidian-compatible UTF-8 notes organized into Daily, Journal, Weekly, Monthly & Attachments.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            Text("SCOPE", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MarkdownExportScope.entries.forEach { s ->
                    if (s != MarkdownExportScope.SINGLE_ENTRY || singleEntryId != null) {
                        ExecutingPillChip(
                            label = s.label,
                            selected = selectedScope == s,
                            onClick = { selectedScope = s }
                        )
                    }
                }
            }

            if (selectedScope == MarkdownExportScope.CUSTOM_RANGE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7, 14, 30).forEach { d ->
                        ExecutingPillChip(
                            label = "Last $d days",
                            selected = rangeDays == d,
                            onClick = { rangeDays = d }
                        )
                    }
                }
            }

            ExecutingCard(recessed = true, customPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("YAML Frontmatter", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(
                        checked = settings.markdownIncludeFrontmatter,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(markdownIncludeFrontmatter = v) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Include Voice Audio Links", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(
                        checked = settings.markdownIncludeAudioLinks,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(markdownIncludeAudioLinks = v) } }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Scheduled Export", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        Text(
                            text = if (settings.markdownAutoExportEnabled) {
                                "Scheduled once daily around ${formatTime12Hour(settings.markdownAutoExportTimeMinutes)} (timing may adjust for battery optimization)"
                            } else {
                                "Off"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                    Switch(
                        checked = settings.markdownAutoExportEnabled,
                        onCheckedChange = { enable ->
                            if (enable && settings.markdownExportUri.isBlank()) {
                                showPrivacyWarning = true
                            } else {
                                onUpdateSettings {
                                    val updated = it.copy(markdownAutoExportEnabled = enable)
                                    MarkdownExportWorker.syncSchedule(context, updated)
                                    updated
                                }
                            }
                        }
                    )
                }
                if (settings.markdownAutoExportEnabled) {
                    TextButton(onClick = { showTimePicker = true }) {
                        Text("Change Schedule Time (${formatTime12Hour(settings.markdownAutoExportTimeMinutes)})", color = colors.accent)
                    }
                }
                if (settings.appLockEnabled) {
                    Text(
                        text = "Note: App Lock protects in-app access; exported .md files are readable plaintext inside your chosen folder.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warning
                    )
                }
            }

            if (statusMsg != null) {
                Text(statusMsg!!, style = MaterialTheme.typography.bodySmall, color = colors.accent)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (settings.markdownExportUri.isBlank()) {
                            showPrivacyWarning = true
                        } else {
                            folderPickerLauncher.launch(null)
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        text = if (settings.markdownExportUri.isBlank()) "Link Folder" else "Change Folder",
                        color = colors.textPrimary
                    )
                }

                Button(
                    onClick = {
                        val uriStr = settings.markdownExportUri
                        if (uriStr.isBlank()) {
                            val today = LocalDate.now()
                            singleFileLauncher.launch("executing-${selectedScope.name.lowercase()}-${today}.md")
                        } else {
                            isWorking = true
                            scope.launch {
                                val today = LocalDate.now()
                                val treeUri = Uri.parse(uriStr)
                                val res = withContext(Dispatchers.IO) {
                                    onRunFolderExport(
                                        treeUri,
                                        selectedScope,
                                        today.minusDays((rangeDays - 1L).coerceAtLeast(0L)),
                                        today,
                                        singleEntryId
                                    )
                                }
                                statusMsg = when (res) {
                                    is MarkdownSafWriteOutcome.Success -> buildString {
                                        append("Exported ${res.writtenCount} file(s)")
                                        if (res.skippedUnchangedCount > 0) append(" · ${res.skippedUnchangedCount} unchanged")
                                        if (res.preservedExternalEditCount > 0) append(" · ${res.preservedExternalEditCount} external edit(s) preserved")
                                        if (res.copiedAudioCount > 0) append(" · ${res.copiedAudioCount} audio file(s)")
                                    }
                                    is MarkdownSafWriteOutcome.PermissionRevoked -> {
                                        onUpdateSettings { it.copy(markdownExportEnabled = false, markdownAutoExportEnabled = false) }
                                        res.message
                                    }
                                    is MarkdownSafWriteOutcome.Failure -> res.message
                                }
                                isWorking = false
                            }
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(ExecutingRadii.pill),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text(
                        text = if (settings.markdownExportUri.isBlank()) "Export .md File" else "Export to Folder",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (settings.markdownExportUri.isNotBlank()) {
                TextButton(
                    onClick = {
                        val today = LocalDate.now()
                        singleFileLauncher.launch("executing-${selectedScope.name.lowercase()}-${today}.md")
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save Single .md File Instead", color = colors.textSecondary)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showPrivacyWarning) {
        AlertDialog(
            onDismissRequest = { showPrivacyWarning = false },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.accent) },
            title = { Text("Plaintext Markdown Notice", color = colors.textPrimary) },
            text = {
                Text(
                    "Exported Markdown notes and linked audio files are saved unencrypted inside your chosen folder so external editors like Obsidian can read them. Choose a private folder and use Encrypted Backup for password-protected archives.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPrivacyWarning = false
                    folderPickerLauncher.launch(null)
                }) {
                    Text("Choose Folder", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyWarning = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showTimePicker) {
        ExecutingTimePickerDialog(
            initialMinutes = settings.markdownAutoExportTimeMinutes,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                val newMinutes = hour * 60 + minute
                showTimePicker = false
                onUpdateSettings {
                    val updated = it.copy(markdownAutoExportTimeMinutes = newMinutes)
                    MarkdownExportWorker.syncSchedule(context, updated)
                    updated
                }
            }
        )
    }
}

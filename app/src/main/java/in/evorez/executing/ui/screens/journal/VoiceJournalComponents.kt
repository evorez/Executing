package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.platform.haptics.LocalExecutingHaptics
import `in`.evorez.executing.platform.journal.VoiceJournalPlayer
import `in`.evorez.executing.platform.journal.VoiceJournalRecorder
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.journal.VoicePlaybackUiState
import `in`.evorez.executing.ui.components.permissions.VisualPermissionKind
import `in`.evorez.executing.ui.components.permissions.VisualPermissionPrimerSheet
import `in`.evorez.executing.platform.journal.VoiceRecorderPhase
import `in`.evorez.executing.platform.journal.VoiceRecorderUiState
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun VoiceJournalEditorSection(
    attachments: List<VoiceJournalAttachmentEntity>,
    totalVoiceStorageText: String,
    encryptAudioFiles: Boolean,
    modifier: Modifier = Modifier,
    onEnsureEntrySaved: suspend () -> Long,
    onSaveVoiceAttachment: suspend (journalEntryId: Long, tempFile: File, durationMs: Long, title: String) -> Long,
    onRenameVoiceAttachment: (id: Long, newTitle: String) -> Unit,
    onDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit,
    onUndoDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit
) {
    val context = LocalContext.current
    val colors = ExecutingTheme.colors
    val haptics = LocalExecutingHaptics.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isAppUnlocked by AppLockManager.isUnlocked.collectAsStateWithLifecycle()
    val isAppLocked = !isAppUnlocked

    val recorder = remember(context) { VoiceJournalRecorder(context) }
    val player = remember(context) { VoiceJournalPlayer(context) }

    var recState by remember { mutableStateOf(recorder.state) }
    var playState by remember { mutableStateOf(player.state) }
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var previewTitle by rememberSaveable { mutableStateOf("") }
    var savedPreviewPath by rememberSaveable { mutableStateOf<String?>(null) }
    var savedPreviewDurationMs by rememberSaveable { mutableLongStateOf(0L) }
    var isSavingRecording by remember { mutableStateOf(false) }
    var renamingAttachment by remember { mutableStateOf<VoiceJournalAttachmentEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var pendingUndoAttachment by remember { mutableStateOf<VoiceJournalAttachmentEntity?>(null) }
    var pendingExportAttachment by remember { mutableStateOf<VoiceJournalAttachmentEntity?>(null) }

    LaunchedEffect(recorder, player) {
        recorder.onStateChanged = { next ->
            recState = next
            if (next.phase == VoiceRecorderPhase.PREVIEW && next.tempFile != null) {
                savedPreviewPath = next.tempFile.absolutePath
                savedPreviewDurationMs = next.elapsedMs
            } else if (next.phase == VoiceRecorderPhase.IDLE) {
                savedPreviewPath = null
                savedPreviewDurationMs = 0L
            }
        }
        player.onStateChanged = { playState = it }
        // Restore preview state across configuration change / rotation
        val existingPath = savedPreviewPath
        if (recorder.state.phase == VoiceRecorderPhase.IDLE && !existingPath.isNullOrBlank()) {
            val file = File(existingPath)
            if (file.exists() && file.length() > 0L) {
                recorder.restorePreview(file, savedPreviewDurationMs)
            } else {
                savedPreviewPath = null
                savedPreviewDurationMs = 0L
            }
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            player.stop()
            recorder.startRecording()
        } else {
            permissionDeniedMsg = "Microphone permission is needed only while you record a voice note."
        }
    }

    val exportAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mp4")
    ) { destUri ->
        val att = pendingExportAttachment
        pendingExportAttachment = null
        if (destUri != null && att != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    VoiceJournalStorage.exportAttachmentToUri(context, att, destUri)
                }
                statusNotice = res.fold(
                    onSuccess = { "Exported ${att.title}.m4a" },
                    onFailure = { it.message ?: "Export failed." }
                )
            }
        }
    }

    // Meter & playback polling
    LaunchedEffect(recState.phase) {
        while (recState.phase == VoiceRecorderPhase.RECORDING) {
            recorder.pollMeter()
            delay(85L)
        }
    }
    LaunchedEffect(playState.isPlaying) {
        while (playState.isPlaying) {
            player.pollProgress()
            delay(120L)
        }
    }

    // Safely stop/finalize recording & pause playback when leaving screen, locking app, or backgrounding
    LaunchedEffect(isAppLocked) {
        if (isAppLocked) {
            player.stop()
            if (recState.phase == VoiceRecorderPhase.RECORDING || recState.phase == VoiceRecorderPhase.PAUSED) {
                recorder.stopForPreview("Recording stopped safely when app locked.")
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    player.pause()
                    if (recorder.state.phase == VoiceRecorderPhase.RECORDING ||
                        recorder.state.phase == VoiceRecorderPhase.PAUSED
                    ) {
                        recorder.stopForPreview("Recording finalized on exit — tap Save to keep.")
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    // Release MediaPlayer & wipe any decrypted temp file when screen stops/locks
                    player.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.stop()
            recorder.release()
        }
    }

    var showMicPrimer by remember { mutableStateOf(false) }

    val startRecordClick: () -> Unit = {
        haptics.buttonPress()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionDeniedMsg = null
            player.stop()
            previewTitle = "Voice Note ${attachments.size + 1}"
            recorder.startRecording()
        } else {
            showMicPrimer = true
        }
    }

    if (showMicPrimer) {
        VisualPermissionPrimerSheet(
            kind = VisualPermissionKind.MICROPHONE,
            onConfirmContinue = {
                showMicPrimer = false
                recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDecline = {
                showMicPrimer = false
                permissionDeniedMsg = "Microphone stays off. Text & mood journaling remain fully available."
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 230.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact header + Mic trigger + storage summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (recState.phase == VoiceRecorderPhase.RECORDING) colors.danger else colors.accentSoft,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            when (recState.phase) {
                                VoiceRecorderPhase.IDLE -> startRecordClick()
                                VoiceRecorderPhase.RECORDING, VoiceRecorderPhase.PAUSED -> {
                                    haptics.buttonPress()
                                    recorder.stopForPreview()
                                }
                                VoiceRecorderPhase.PREVIEW -> Unit
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (recState.phase == VoiceRecorderPhase.RECORDING) {
                                Icons.Outlined.Stop
                            } else {
                                Icons.Outlined.Mic
                            },
                            contentDescription = if (recState.phase == VoiceRecorderPhase.RECORDING) {
                                stringResource(R.string.a11y_stop_voice_recording)
                            } else {
                                stringResource(R.string.a11y_record_voice_note)
                            },
                            tint = if (recState.phase == VoiceRecorderPhase.RECORDING) colors.onAccent else colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = when (recState.phase) {
                            VoiceRecorderPhase.RECORDING -> "Recording..."
                            VoiceRecorderPhase.PAUSED -> "Recording Paused"
                            VoiceRecorderPhase.PREVIEW -> "Preview Voice Note"
                            VoiceRecorderPhase.IDLE -> if (attachments.isEmpty()) "Add Voice Note" else "Voice Notes (${attachments.size})"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    if (totalVoiceStorageText.isNotBlank() && attachments.isNotEmpty()) {
                        Text(
                            text = totalVoiceStorageText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            if (recState.phase == VoiceRecorderPhase.RECORDING || recState.phase == VoiceRecorderPhase.PAUSED) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = VoiceJournalStorage.formatDurationMs(recState.elapsedMs),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent
                    )
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            if (recState.phase == VoiceRecorderPhase.RECORDING) recorder.pause() else recorder.resume()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (recState.phase == VoiceRecorderPhase.RECORDING) {
                                Icons.Outlined.Pause
                            } else {
                                Icons.Outlined.PlayArrow
                            },
                            contentDescription = if (recState.phase == VoiceRecorderPhase.RECORDING) "Pause" else "Resume",
                            tint = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Live waveform during active / paused recording
        if (recState.phase == VoiceRecorderPhase.RECORDING || recState.phase == VoiceRecorderPhase.PAUSED) {
            ExecutingCard(recessed = true, customPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                VoiceWaveformStrip(
                    samples = recState.waveform,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                )
            }
        }

        // Preview card before committing
        val previewSnapshot = recState.tempFile
        if (recState.phase == VoiceRecorderPhase.PREVIEW && previewSnapshot != null) {
            val previewFile = previewSnapshot
            val isPreviewPlaying = playState.activeKey == "preview" && playState.isPlaying
            ExecutingCard(elevated = true, accentBorder = true, customPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { player.togglePreviewFile(previewFile, recState.elapsedMs) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                            tint = colors.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = previewTitle.ifBlank { "Voice Note" },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${VoiceJournalStorage.formatDurationMs(recState.elapsedMs)} · ${
                                if (encryptAudioFiles) "Encrypted locally" else "Private app storage"
                            }",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isSavingRecording) return@IconButton
                            player.stop()
                            recorder.discard()
                        },
                        enabled = !isSavingRecording,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.a11y_discard), tint = colors.textTertiary)
                    }
                    IconButton(
                        onClick = {
                            if (isSavingRecording) return@IconButton
                            isSavingRecording = true
                            val fileToCommit = previewFile
                            val dur = recState.elapsedMs
                            val titleToSave = previewTitle.trim().ifBlank { "Voice Note ${attachments.size + 1}" }
                            player.stop()
                            scope.launch {
                                try {
                                    val entryId = onEnsureEntrySaved()
                                    val savedId = onSaveVoiceAttachment(entryId, fileToCommit, dur, titleToSave)
                                    if (savedId > 0L) {
                                        recorder.discard()
                                        statusNotice = "Saved voice note."
                                    } else {
                                        statusNotice = "Unable to save voice note."
                                    }
                                } finally {
                                    isSavingRecording = false
                                }
                            }
                        },
                        enabled = !isSavingRecording,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.a11y_save_voice_note), tint = colors.accent)
                    }
                }
            }
        }

        // Permission rationale / settings shortcut if denied
        if (permissionDeniedMsg != null) {
            ExecutingCard(recessed = true, customPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = permissionDeniedMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(intent) }
                    }) {
                        Text(stringResource(R.string.a11y_settings), color = colors.accent)
                    }
                }
            }
        }

        // Status / Undo banner
        val notice = statusNotice ?: recState.statusNotice ?: playState.errorNotice
        if (notice != null) {
            Text(
                text = notice,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
        val undoSnapshot = pendingUndoAttachment
        if (undoSnapshot != null) {
            val deleted = undoSnapshot
            ExecutingCard(recessed = true, customPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Removed \"${deleted.title}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        onUndoDeleteVoiceAttachment(deleted)
                        pendingUndoAttachment = null
                    }) {
                        Text(stringResource(R.string.a11y_undo), color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Saved recordings list
        attachments.forEach { att ->
            val key = "att:${att.id}"
            val isActive = playState.activeKey == key
            val isPlaying = isActive && playState.isPlaying
            val totalMs = if (isActive && playState.durationMs > 0L) playState.durationMs else att.durationMs.coerceAtLeast(1L)
            val posMs = if (isActive) playState.positionMs.coerceIn(0L, totalMs) else 0L

            ExecutingCard(elevated = isActive, customPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptics.buttonPress()
                            player.toggleAttachment(att)
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = att.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${VoiceJournalStorage.formatDurationMs(if (isActive) posMs else att.durationMs)} / ${
                                VoiceJournalStorage.formatDurationMs(totalMs)
                            } · ${VoiceJournalStorage.formatBytesCompact(att.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textTertiary
                        )
                    }
                    ExecutingPillChip(
                        label = "${if (playState.speed == 1.0f) "1" else playState.speed.toString()}x",
                        selected = isActive && playState.speed != 1.0f,
                        onClick = { player.cycleSpeed() }
                    )
                    IconButton(
                        onClick = {
                            renamingAttachment = att
                            renameDraft = att.title
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.a11y_rename), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            pendingExportAttachment = att
                            val safeName = att.title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "voice_note" }
                            exportAudioLauncher.launch("${safeName}_${att.dateIso}.m4a")
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.IosShare, contentDescription = stringResource(R.string.a11y_export_audio), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (isActive) player.stop()
                            onDeleteVoiceAttachment(att)
                            pendingUndoAttachment = att
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_voice_note), tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                    }
                }
                if (isActive) {
                    Slider(
                        value = posMs.toFloat(),
                        onValueChange = { player.seekTo(it.toLong()) },
                        valueRange = 0f..totalMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                    )
                }
            }
        }
    }

    val renameSnapshot = renamingAttachment
    if (renameSnapshot != null) {
        val target = renameSnapshot
        AlertDialog(
            onDismissRequest = { renamingAttachment = null },
            title = { Text(stringResource(R.string.ui_rename_voice_note), color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(ExecutingRadii.sm),
                    colors = executingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameDraft.trim()
                    if (clean.isNotEmpty()) {
                        onRenameVoiceAttachment(target.id, clean)
                    }
                    renamingAttachment = null
                }) {
                    Text(stringResource(R.string.ui_save), color = colors.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingAttachment = null }) {
                    Text(stringResource(R.string.a11y_cancel), color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun VoiceWaveformStrip(
    samples: List<Float>,
    modifier: Modifier = Modifier
) {
    val colors = ExecutingTheme.colors
    val reduceMotion = ExecutingTheme.reduceMotion
    Canvas(modifier = modifier) {
        val barCount = 32
        val gap = 4.dp.toPx()
        val totalGaps = gap * (barCount - 1)
        val barWidth = ((size.width - totalGaps) / barCount).coerceAtLeast(2f)
        val startIdx = (samples.size - barCount).coerceAtLeast(0)
        for (i in 0 until barCount) {
            val sample = if (reduceMotion) {
                0.35f
            } else {
                val sampleIdx = startIdx + i - (barCount - samples.size).coerceAtLeast(0)
                if (sampleIdx in samples.indices) samples[sampleIdx] else 0.1f
            }
            val barH = (size.height * sample).coerceIn(4.dp.toPx(), size.height)
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = colors.accent.copy(alpha = if (sample > 0.15f) 0.9f else 0.35f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

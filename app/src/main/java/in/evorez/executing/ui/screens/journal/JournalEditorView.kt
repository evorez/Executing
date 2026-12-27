package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.model.JournalFontStyle
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.MoodEmojis
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingHairlineDivider
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.components.LocalExecutingBottomClearance
import `in`.evorez.executing.ui.components.executingTextFieldColors
import `in`.evorez.executing.ui.components.formatFriendlyDateIso
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingMotion
import `in`.evorez.executing.ui.theme.ExecutingRadii
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun JournalEditorView(
    initial: JournalEntryEntity,
    todayIso: String,
    yesterdayIso: String,
    journalFont: JournalFontStyle,
    onSelectJournalFont: (JournalFontStyle) -> Unit,
    onSaveImmediate: suspend (JournalEntryEntity) -> Long,
    onClose: () -> Unit,
    attachmentsForEntry: (Long) -> List<VoiceJournalAttachmentEntity> = { emptyList() },
    totalVoiceStorageText: String = "",
    encryptAudioFiles: Boolean = true,
    onSaveVoiceAttachment: suspend (journalEntryId: Long, dateIso: String, tempFile: java.io.File, durationMs: Long, title: String) -> Long = { _, _, _, _, _ -> -1L },
    onRenameVoiceAttachment: (Long, String) -> Unit = { _, _ -> },
    onDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit = {},
    onUndoDeleteVoiceAttachment: (VoiceJournalAttachmentEntity) -> Unit = {},
    onExportEntryMarkdown: ((Long?) -> Unit)? = null
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings
    var entryId by remember { mutableLongStateOf(initial.id) }
    var dateIso by remember { mutableStateOf(initial.dateIso) }
    var title by remember { mutableStateOf(initial.title) }
    var content by remember { mutableStateOf(initial.content) }
    var style by remember { mutableStateOf(initial.style) }
    var tags by remember { mutableStateOf(initial.tagsCsv) }
    var moodLevel by remember { mutableStateOf(initial.moodLevel) }
    var isPreviewMode by rememberSaveable(initial.id) { mutableStateOf(false) }
    var showEditorOptions by rememberSaveable { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf("Saved locally") }

    // Reliable debounced autosave (never silently discards user input)
    LaunchedEffect(dateIso, title, content, style, tags, moodLevel) {
        if (content.isBlank() && title.isBlank()) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(550L)
        runCatching {
            val savedId = onSaveImmediate(
                initial.copy(
                    id = entryId,
                    dateIso = dateIso,
                    title = title.trim(),
                    content = content,
                    style = style,
                    tagsCsv = tags.trim(),
                    moodLevel = moodLevel,
                    promptUsed = style.defaultPrompt
                )
            )
            entryId = savedId
        }.onSuccess {
            saveStatus = "Saved locally"
        }.onFailure {
            saveStatus = "Save error — retry"
        }
    }

    val resolvedFamily = remember(journalFont, settings.fontChoice) {
        ExecutingFonts.resolveJournal(journalFont, settings.fontChoice)
    }
    val editorTitleStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = resolvedFamily)
    val editorTextStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = resolvedFamily)

    val seamlessFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        cursorColor = colors.accent,
        focusedPlaceholderColor = colors.textTertiary,
        unfocusedPlaceholderColor = colors.textTertiary
    )

    val safeInsets = rememberSafeAreaInsets()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(
                start = safeInsets.start,
                end = safeInsets.end,
                bottom = safeInsets.effectiveBottomWithIme
            )
    ) {
        ExecutingTopBar(
            title = "Notebook",
            subtitle = "${formatFriendlyDateIso(dateIso)} · $saveStatus",
            onBack = onClose,
            actions = {
                if (onExportEntryMarkdown != null && entryId > 0L) {
                    IconButton(
                        onClick = { onExportEntryMarkdown(entryId) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.IosShare,
                            contentDescription = stringResource(R.string.a11y_export_entry_as_markdown),
                            tint = colors.textPrimary
                        )
                    }
                }
                TextButton(onClick = { isPreviewMode = !isPreviewMode }) {
                    Icon(
                        imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                        contentDescription = if (isPreviewMode) "Edit note" else "Preview note",
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (isPreviewMode) "Edit" else "Preview",
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExecutingPillChip(
                label = if (showEditorOptions) "${style.displayName} · ${journalFont.label} ▲" else "${style.displayName} · ${journalFont.label} ▾",
                selected = showEditorOptions,
                onClick = { showEditorOptions = !showEditorOptions }
            )
            Text(
                text = if (showEditorOptions) "Tap to focus" else "Formatting",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
                modifier = Modifier.clickable { showEditorOptions = !showEditorOptions }
            )
        }

        AnimatedVisibility(visible = showEditorOptions) {
            Column {
                if (dateIso == todayIso || dateIso == yesterdayIso) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.ui_date_2), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        ExecutingPillChip(
                            label = "Yesterday",
                            selected = dateIso == yesterdayIso,
                            onClick = { dateIso = yesterdayIso }
                        )
                        ExecutingPillChip(
                            label = "Today",
                            selected = dateIso == todayIso,
                            onClick = { dateIso = todayIso }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JournalStyle.entries.forEach { st ->
                        ExecutingPillChip(st.displayName, style == st, { style = st })
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_font), style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                    JournalFontStyle.entries.forEach { fontStyle ->
                        ExecutingPillChip(
                            label = fontStyle.label,
                            selected = journalFont == fontStyle,
                            onClick = { onSelectJournalFont(fontStyle) }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExecutingCard(recessed = true, customPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = style.defaultPrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            ExecutingCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                elevated = true,
                customPadding = PaddingValues(horizontal = if (isPreviewMode) 16.dp else 6.dp, vertical = if (isPreviewMode) 14.dp else 6.dp)
            ) {
                if (isPreviewMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title.ifBlank { "Untitled page" },
                            style = editorTitleStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (title.isBlank()) colors.textTertiary else colors.textPrimary
                        )
                        ExecutingHairlineDivider()
                        if (content.isBlank()) {
                            Text(stringResource(R.string.ui_nothing_written_yet_tap_edit_to_start_writing),
                                style = editorTextStyle,
                                color = colors.textTertiary
                            )
                        } else {
                            val lines = content.split("\n")
                            lines.forEachIndexed { lineIdx, rawLine ->
                                val trimmed = rawLine.trimStart()
                                when {
                                    trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                                        val checked = trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ")
                                        val itemText = trimmed.drop(6)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val updatedLines = lines.toMutableList()
                                                    updatedLines[lineIdx] = if (checked) {
                                                        rawLine.replaceFirst(Regex("- \\[[xX]\\] "), "- [ ] ")
                                                    } else {
                                                        rawLine.replaceFirst("- [ ] ", "- [x] ")
                                                    }
                                                    content = updatedLines.joinToString("\n")
                                                }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (checked) colors.accent else Color.Transparent)
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (checked) colors.accent else colors.border,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (checked) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = colors.onAccent,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = itemText,
                                                style = editorTextStyle.copy(
                                                    textDecoration = if (checked) TextDecoration.LineThrough else null
                                                ),
                                                color = if (checked) colors.textTertiary else colors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    trimmed.startsWith("# ") -> {
                                        Text(
                                            text = trimmed.drop(2),
                                            style = editorTitleStyle.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                    }
                                    trimmed.startsWith("## ") -> {
                                        Text(
                                            text = trimmed.drop(3),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = resolvedFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = colors.textPrimary
                                        )
                                    }
                                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("•", style = editorTextStyle, color = colors.accent)
                                            Text(
                                                text = trimmed.drop(2),
                                                style = editorTextStyle,
                                                color = colors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = rawLine,
                                            style = editorTextStyle,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text(stringResource(R.string.ui_untitled_page), style = editorTitleStyle) },
                        textStyle = editorTitleStyle,
                        singleLine = true,
                        colors = seamlessFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 12.dp))
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        placeholder = { Text(stringResource(R.string.ui_begin_writing), style = editorTextStyle) },
                        textStyle = editorTextStyle,
                        colors = seamlessFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            VoiceJournalEditorSection(
                attachments = attachmentsForEntry(entryId),
                totalVoiceStorageText = totalVoiceStorageText,
                encryptAudioFiles = encryptAudioFiles,
                onEnsureEntrySaved = {
                    if (entryId > 0L) {
                        entryId
                    } else {
                        val savedId = onSaveImmediate(
                            initial.copy(
                                id = entryId,
                                dateIso = dateIso,
                                title = title.trim().ifBlank { "Voice Note" },
                                content = content,
                                style = style,
                                tagsCsv = tags.trim(),
                                moodLevel = moodLevel,
                                promptUsed = style.defaultPrompt
                            )
                        )
                        entryId = savedId
                        savedId
                    }
                },
                onSaveVoiceAttachment = { eid, tempFile, durMs, voiceTitle ->
                    onSaveVoiceAttachment(eid, dateIso, tempFile, durMs, voiceTitle)
                },
                onRenameVoiceAttachment = onRenameVoiceAttachment,
                onDeleteVoiceAttachment = onDeleteVoiceAttachment,
                onUndoDeleteVoiceAttachment = onUndoDeleteVoiceAttachment
            )

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                placeholder = { Text(stringResource(R.string.ui_tags_comma_separated)) },
                singleLine = true,
                shape = RoundedCornerShape(ExecutingRadii.sm),
                colors = executingTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_mood), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoodEmojis.entries.forEach { (m, emoji) ->
                        ExecutingPillChip(
                            label = emoji,
                            selected = moodLevel == m,
                            onClick = { moodLevel = if (moodLevel == m) null else m }
                        )
                    }
                }
            }
        }
    }
}

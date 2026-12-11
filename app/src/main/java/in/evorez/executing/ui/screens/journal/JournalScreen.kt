package `in`.evorez.executing.ui.screens.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.ui.components.ExecutingCard
import `in`.evorez.executing.ui.components.ExecutingEmptyState
import `in`.evorez.executing.ui.components.ExecutingPillChip
import `in`.evorez.executing.ui.components.ExecutingTopBar
import `in`.evorez.executing.ui.theme.ExecutingFonts
import `in`.evorez.executing.ui.theme.ExecutingSpacing
import `in`.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    onBack: () -> Unit,
    onSaveEntryImmediate: suspend (JournalEntryEntity) -> Long,
    onDeleteEntry: (Long) -> Unit,
    onOpenDebrief: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings

    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    if (editingEntry != null) {
        JournalEditorView(
            initial = editingEntry!!,
            useNotebookFont = settings.notebookJournalTypography,
            onSaveImmediate = onSaveEntryImmediate,
            onClose = { editingEntry = null }
        )
        return
    }

    val filtered = remember(entries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) entries
        else entries.filter {
            it.title.lowercase().contains(q) ||
                it.content.lowercase().contains(q) ||
                it.tagsCsv.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Journal",
            subtitle = "Private local notebook",
            onBack = onBack,
            actions = {
                TextButton(onClick = onOpenDebrief) {
                    Text("Debrief", color = colors.accent)
                }
                IconButton(
                    onClick = {
                        editingEntry = JournalEntryEntity(
                            dateIso = LocalDate.now().toString(),
                            content = "",
                            style = JournalStyle.FREE_WRITING
                        )
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "New Journal Entry", tint = colors.accent)
                }
            }
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search entries or tags...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = ExecutingSpacing.navClearance),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    ExecutingEmptyState(
                        icon = Icons.Outlined.EditNote,
                        title = "A fresh page",
                        message = "All entries stay strictly on your device. Capture reflections, gratitude, or learning notes.",
                        actionLabel = "Write Entry",
                        onAction = {
                            editingEntry = JournalEntryEntity(
                                dateIso = LocalDate.now().toString(),
                                content = "",
                                style = JournalStyle.FREE_WRITING
                            )
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    ExecutingCard(onClick = { editingEntry = entry }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${entry.dateIso} · ${entry.style.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                            IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", tint = colors.textTertiary)
                            }
                        }
                        if (entry.title.isNotBlank()) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = entry.content,
                            style = if (settings.notebookJournalTypography) {
                                MaterialTheme.typography.bodyLarge.copy(fontFamily = ExecutingFonts.PatrickHandFamily)
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            color = colors.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.tagsCsv.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("#${entry.tagsCsv.replace(",", "  #")}", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalEditorView(
    initial: JournalEntryEntity,
    useNotebookFont: Boolean,
    onSaveImmediate: suspend (JournalEntryEntity) -> Long,
    onClose: () -> Unit
) {
    val colors = ExecutingTheme.colors
    var entryId by remember { mutableLongStateOf(initial.id) }
    var title by remember { mutableStateOf(initial.title) }
    var content by remember { mutableStateOf(initial.content) }
    var style by remember { mutableStateOf(initial.style) }
    var tags by remember { mutableStateOf(initial.tagsCsv) }
    var moodLevel by remember { mutableStateOf(initial.moodLevel) }
    var saveStatus by remember { mutableStateOf("Saved") }

    // Reliable debounced autosave (never silently discards user input)
    LaunchedEffect(title, content, style, tags, moodLevel) {
        if (content.isBlank() && title.isBlank()) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(550L)
        runCatching {
            val savedId = onSaveImmediate(
                initial.copy(
                    id = entryId,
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

    val editorTextStyle = if (useNotebookFont) {
        MaterialTheme.typography.bodyLarge.copy(fontFamily = ExecutingFonts.PatrickHandFamily)
    } else {
        MaterialTheme.typography.bodyLarge
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        ExecutingTopBar(
            title = "Notebook",
            subtitle = "${initial.dateIso} · $saveStatus",
            onBack = onClose
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JournalStyle.entries.forEach { st ->
                    ExecutingPillChip(st.displayName, style == st, { style = st })
                }
            }

            Text(
                text = "Prompt: ${style.defaultPrompt}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Title (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Begin writing...") },
                textStyle = editorTextStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    placeholder = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { m ->
                        ExecutingPillChip(
                            label = "$m",
                            selected = moodLevel == m,
                            onClick = { moodLevel = if (moodLevel == m) null else m }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

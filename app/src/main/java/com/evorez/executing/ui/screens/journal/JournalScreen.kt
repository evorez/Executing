package com.evorez.executing.ui.screens.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evorez.executing.data.db.JournalEntryEntity
import com.evorez.executing.domain.model.JournalFontStyle
import com.evorez.executing.domain.model.JournalStyle
import com.evorez.executing.ui.components.ExecutingCard
import com.evorez.executing.ui.components.ExecutingEmptyState
import com.evorez.executing.ui.components.ExecutingHairlineDivider
import com.evorez.executing.ui.components.ExecutingPillChip
import com.evorez.executing.ui.components.ExecutingTopBar
import com.evorez.executing.ui.components.LocalExecutingBottomClearance
import com.evorez.executing.ui.components.executingTextFieldColors
import com.evorez.executing.ui.components.formatFriendlyDateIso
import com.evorez.executing.ui.theme.ExecutingFonts
import com.evorez.executing.ui.theme.ExecutingMotion
import com.evorez.executing.ui.theme.ExecutingRadii
import com.evorez.executing.ui.theme.ExecutingTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun JournalScreen(
    entries: List<JournalEntryEntity>,
    onBack: () -> Unit,
    onSaveEntryImmediate: suspend (JournalEntryEntity) -> Long,
    onDeleteEntry: (Long) -> Unit,
    onOpenDebrief: () -> Unit,
    onUpdateJournalFont: (JournalFontStyle) -> Unit = {}
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings
    val reducedMotion = ExecutingTheme.reduceMotion
    val bottomClearance = LocalExecutingBottomClearance.current
    val journalFontFamily = remember(settings.journalFont, settings.fontChoice) {
        ExecutingFonts.resolveJournal(settings.journalFont, settings.fontChoice)
    }

    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    if (editingEntry != null) {
        JournalEditorView(
            initial = editingEntry!!,
            journalFont = settings.journalFont,
            onSelectJournalFont = onUpdateJournalFont,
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
                    Text("Debrief", color = colors.textPrimary)
                }
                IconButton(
                    onClick = {
                        editingEntry = JournalEntryEntity(
                            dateIso = LocalDate.now().toString(),
                            content = "",
                            style = JournalStyle.FREE_WRITING
                        )
                    },
                    modifier = Modifier.size(40.dp)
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
            shape = RoundedCornerShape(ExecutingRadii.sm),
            colors = executingTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Font", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            JournalFontStyle.entries.forEach { fontStyle ->
                ExecutingPillChip(
                    label = fontStyle.label,
                    selected = settings.journalFont == fontStyle,
                    onClick = { onUpdateJournalFont(fontStyle) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    ExecutingCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = ExecutingMotion.iosSpring(reducedMotion),
                            placementSpec = ExecutingMotion.iosSpring(reducedMotion),
                            fadeOutSpec = ExecutingMotion.iosSpring(reducedMotion)
                        ),
                        onClick = { editingEntry = entry },
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatFriendlyDateIso(entry.dateIso)} · ${entry.style.displayName}".uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textTertiary
                            )
                            IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (entry.title.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = journalFontFamily),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Text(
                            text = entry.content,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = journalFontFamily),
                            color = colors.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.tagsCsv.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "#${entry.tagsCsv.replace(",", "  #")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEditorView(
    initial: JournalEntryEntity,
    journalFont: JournalFontStyle,
    onSelectJournalFont: (JournalFontStyle) -> Unit,
    onSaveImmediate: suspend (JournalEntryEntity) -> Long,
    onClose: () -> Unit
) {
    val colors = ExecutingTheme.colors
    val settings = ExecutingTheme.settings
    var entryId by remember { mutableLongStateOf(initial.id) }
    var title by remember { mutableStateOf(initial.title) }
    var content by remember { mutableStateOf(initial.content) }
    var style by remember { mutableStateOf(initial.style) }
    var tags by remember { mutableStateOf(initial.tagsCsv) }
    var moodLevel by remember { mutableStateOf(initial.moodLevel) }
    var saveStatus by remember { mutableStateOf("Saved locally") }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    ) {
        ExecutingTopBar(
            title = "Notebook",
            subtitle = "${formatFriendlyDateIso(initial.dateIso)} · $saveStatus",
            onBack = onClose
        )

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
            Text("Font", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
            JournalFontStyle.entries.forEach { fontStyle ->
                ExecutingPillChip(
                    label = fontStyle.label,
                    selected = journalFont == fontStyle,
                    onClick = { onSelectJournalFont(fontStyle) }
                )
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
                customPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Untitled page", style = editorTitleStyle) },
                    textStyle = editorTitleStyle,
                    singleLine = true,
                    colors = seamlessFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                ExecutingHairlineDivider(modifier = Modifier.padding(horizontal = 12.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Begin writing...", style = editorTextStyle) },
                    textStyle = editorTextStyle,
                    colors = seamlessFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                placeholder = { Text("Tags (comma separated)") },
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
                Text("Mood", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { m ->
                        ExecutingPillChip(
                            label = "$m",
                            selected = moodLevel == m,
                            onClick = { moodLevel = if (moodLevel == m) null else m }
                        )
                    }
                }
            }
        }
    }
}

package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.domain.engine.EntitlementState
import `in`.evorez.executing.domain.model.DiaryCoverCatalog
import `in`.evorez.executing.domain.model.DiaryDefaultNotebookPreset
import `in`.evorez.executing.domain.model.DiaryExtensionSettings
import `in`.evorez.executing.domain.model.DiaryLibraryLayout
import `in`.evorez.executing.domain.model.DiaryNotebookAppearance
import `in`.evorez.executing.domain.model.DiarySortOrder
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.findFragmentActivity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class NotebookLibraryFilter(val label: String) {
    ACTIVE("Active"),
    FAVORITES("Favorites"),
    ARCHIVED("Archived"),
    TRASH("Recently Deleted")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryLibraryScreen(
    notebooks: List<DiaryNotebookEntity>,
    entries: List<JournalEntryEntity>,
    entryMetaList: List<DiaryEntryMetaEntity>,
    diarySettings: DiaryExtensionSettings,
    entitlementState: EntitlementState,
    encryptAtRest: Boolean,
    unlockedNotebookAtMs: Map<Long, Long>,
    todayIso: String,
    onOpenNotebook: (DiaryNotebookEntity) -> Unit,
    onQuickWriteToday: (DiaryNotebookEntity) -> Unit,
    onMarkNotebookUnlocked: (Long) -> Unit,
    onLockNotebookSession: (Long) -> Unit,
    onSaveNotebook: (DiaryNotebookEntity) -> Unit,
    onDuplicateNotebookStructure: (DiaryNotebookEntity) -> Unit = {},
    onTrashNotebook: (Long) -> Unit,
    onRestoreNotebook: (Long) -> Unit,
    onPermanentDeleteNotebook: (Long, Long?) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenMemoryEntry: (JournalEntryEntity, DiaryEntryMetaEntity?) -> Unit,
    onExportNotebookPdf: (DiaryNotebookEntity) -> Unit,
    onUpdateDiarySettings: ((DiaryExtensionSettings) -> DiaryExtensionSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val metaByEntryId = remember(entryMetaList) { entryMetaList.associateBy { it.journalEntryId } }
    var filter by remember { mutableStateOf(NotebookLibraryFilter.ACTIVE) }
    var notebookQuery by remember { mutableStateOf("") }
    var editingNotebook by remember { mutableStateOf<DiaryNotebookEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var deleteConfirmNotebook by remember { mutableStateOf<DiaryNotebookEntity?>(null) }

    val layout = remember(diarySettings.libraryLayout) {
        runCatching { DiaryLibraryLayout.valueOf(diarySettings.libraryLayout) }
            .getOrDefault(DiaryLibraryLayout.BOOKSHELF)
    }
    val sortOrder = remember(diarySettings.sortOrder) {
        runCatching { DiarySortOrder.valueOf(diarySettings.sortOrder) }
            .getOrDefault(DiarySortOrder.LAST_ACTIVITY)
    }

    val isUnlockedFn: (DiaryNotebookEntity) -> Boolean = remember(unlockedNotebookAtMs) {
        { nb -> DiaryPrivacyGuard.isNotebookCurrentlyUnlocked(nb, unlockedNotebookAtMs) }
    }

    val activeNotebooks = remember(notebooks) { notebooks.filter { !it.isTrashed && !it.isArchived } }
    val visibleNotebooks = remember(notebooks, filter, sortOrder, notebookQuery, unlockedNotebookAtMs) {
        val base = when (filter) {
            NotebookLibraryFilter.ACTIVE -> notebooks.filter { !it.isTrashed && !it.isArchived }
            NotebookLibraryFilter.FAVORITES -> notebooks.filter { !it.isTrashed && it.isFavorite }
            NotebookLibraryFilter.ARCHIVED -> notebooks.filter { !it.isTrashed && it.isArchived }
            NotebookLibraryFilter.TRASH -> notebooks.filter { it.isTrashed }
        }.filter { nb ->
            val q = notebookQuery.trim().lowercase()
            if (q.isEmpty()) true
            else if (nb.isLocked && !DiaryPrivacyGuard.isNotebookCurrentlyUnlocked(nb, unlockedNotebookAtMs)) {
                "private notebook".contains(q)
            } else {
                nb.title.lowercase().contains(q) || nb.subtitle.lowercase().contains(q)
            }
        }
        val sorted = when (sortOrder) {
            DiarySortOrder.LAST_ACTIVITY -> base.sortedByDescending { it.lastActivityAtMillis }
            DiarySortOrder.NAME -> base.sortedBy { it.title.lowercase() }
            DiarySortOrder.CREATED_AT -> base.sortedByDescending { it.createdAtMillis }
            DiarySortOrder.CUSTOM -> base.sortedWith(compareBy<DiaryNotebookEntity> { it.sortOrder }.thenBy { it.id })
        }
        sorted.sortedByDescending { it.isPinned }
    }

    // "On This Day" memory — STRICTLY excludes entries in trashed/archived or locked (currently locked) notebooks
    val onThisDayMemories = remember(entries, metaByEntryId, notebooks, unlockedNotebookAtMs, todayIso, diarySettings.memoriesEnabled) {
        if (!diarySettings.memoriesEnabled) return@remember emptyList()
        val today = runCatching { LocalDate.parse(todayIso) }.getOrNull() ?: return@remember emptyList()
        val nbMap = notebooks.associateBy { it.id }
        entries.filter { entry ->
            val meta = metaByEntryId[entry.id]
            if (!DiaryPrivacyGuard.isEntryExposedInSurface(entry, meta, nbMap, unlockedNotebookAtMs, includeArchived = true)) {
                return@filter false
            }
            val entryDate = runCatching { LocalDate.parse(entry.dateIso) }.getOrNull() ?: return@filter false
            entryDate.year < today.year && entryDate.month == today.month && entryDate.dayOfMonth == today.dayOfMonth
        }.sortedByDescending { it.dateIso }
    }

    val entryCountsByNotebook = remember(entries, metaByEntryId) {
        val map = mutableMapOf<Long, Int>()
        entries.forEach { entry ->
            val meta = metaByEntryId[entry.id]
            if (meta?.isTrashed == true) return@forEach
            val nbId = meta?.notebookId ?: 1L
            map[nbId] = (map[nbId] ?: 0) + 1
        }
        map
    }

    val openWithAuthIfNeeded: (DiaryNotebookEntity, () -> Unit) -> Unit = { nb, onSuccess ->
        if (!nb.isLocked || isUnlockedFn(nb)) {
            onSuccess()
        } else {
            val activity = context.findFragmentActivity()
            if (activity == null || !AppLockManager.isDeviceAuthAvailable(context)) {
                onShowMessage("Set up a biometric or device PIN screen lock in Android Settings to unlock this notebook.")
            } else {
                AppLockManager.authenticate(
                    activity = activity,
                    title = "Unlock Private Notebook",
                    subtitle = "Verify your identity to open this notebook",
                    onSuccess = {
                        onMarkNotebookUnlocked(nb.id)
                        onSuccess()
                    },
                    onError = { msg -> onShowMessage(msg) }
                )
            }
        }
    }

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (filter != NotebookLibraryFilter.TRASH) {
                FloatingActionButton(
                    onClick = { showCreateSheet = true },
                    modifier = Modifier.padding(bottom = safeInsets.bottom, end = safeInsets.end)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.a11y_new_notebook))
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safeInsets.top + 12.dp,
                bottom = safeInsets.bottom + 84.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header & Utility Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.ui_digital_diary),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activeNotebooks.size} ${if (activeNotebooks.size == 1) "notebook" else "notebooks"} • Private & Offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenCalendar) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = stringResource(R.string.a11y_journal_calendar))
                        }
                        IconButton(onClick = onOpenSearch) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.a11y_search_entries))
                        }
                        IconButton(onClick = onOpenTemplates) {
                            Icon(Icons.Rounded.HistoryEdu, contentDescription = stringResource(R.string.a11y_templates))
                        }
                        IconButton(
                            onClick = {
                                val nextLayout = if (layout == DiaryLibraryLayout.BOOKSHELF) {
                                    DiaryLibraryLayout.COMPACT_LIST
                                } else {
                                    DiaryLibraryLayout.BOOKSHELF
                                }
                                onUpdateDiarySettings { it.copy(libraryLayout = nextLayout.name) }
                            }
                        ) {
                            Icon(
                                imageVector = if (layout == DiaryLibraryLayout.BOOKSHELF) {
                                    Icons.Rounded.ViewList
                                } else {
                                    Icons.Rounded.GridView
                                },
                                contentDescription = stringResource(R.string.a11y_switch_view)
                            )
                        }
                    }
                }
            }

            // Quick Write Today Banner
            val primaryNb = activeNotebooks.firstOrNull { it.id == diarySettings.lastOpenedNotebookId }
                ?: activeNotebooks.firstOrNull()
            if (primaryNb != null && filter == NotebookLibraryFilter.ACTIVE) {
                item {
                    val primaryUnlocked = isUnlockedFn(primaryNb)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.ui_today_s_page),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (primaryNb.isLocked && !primaryUnlocked) {
                                        "Locked private notebook — tap to unlock & write"
                                    } else {
                                        "Write in \"${primaryNb.title}\""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    openWithAuthIfNeeded(primaryNb) {
                                        onQuickWriteToday(primaryNb)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.ui_write))
                            }
                        }
                    }
                }
            }

            // "On This Day" Memories Card (only unlocked, non-trashed entries)
            if (onThisDayMemories.isNotEmpty() && filter == NotebookLibraryFilter.ACTIVE) {
                val mem = onThisDayMemories.first()
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMemoryEntry(mem, metaByEntryId[mem.id]) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "On This Day • ${mem.dateIso}",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = mem.title.ifBlank { mem.content.lineSequence().firstOrNull().orEmpty() },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Filter, Search & Sort Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = notebookQuery,
                        onValueChange = { notebookQuery = it },
                        placeholder = { Text(stringResource(R.string.ui_filter_notebooks)) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NotebookLibraryFilter.entries, key = { it.name }) { f ->
                            FilterChip(
                                selected = filter == f,
                                onClick = { filter = f },
                                label = { Text(f.label) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = diarySettings.memoriesEnabled,
                                onClick = {
                                    onUpdateDiarySettings { it.copy(memoriesEnabled = !it.memoriesEnabled) }
                                },
                                label = { Text(if (diarySettings.memoriesEnabled) "Memories: On" else "Memories: Off") }
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(stringResource(R.string.ui_sort), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        items(DiarySortOrder.entries, key = { it.name }) { ord ->
                            FilterChip(
                                selected = sortOrder == ord,
                                onClick = { onUpdateDiarySettings { it.copy(sortOrder = ord.name) } },
                                label = { Text(ord.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            // Optional Starter Shelf Suggestions (never forced)
            if (notebooks.size <= 1 && filter == NotebookLibraryFilter.ACTIVE) {
                val existingSlugs = notebooks.map { it.slug }.toSet()
                val suggestions = DiaryDefaultNotebookPreset.entries.filter {
                    it != DiaryDefaultNotebookPreset.MY_DIARY && it.slug !in existingSlugs
                }
                if (suggestions.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_optional_starter_notebooks),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(suggestions, key = { it.slug }) { preset ->
                                    OutlinedButton(
                                        onClick = {
                                            val now = System.currentTimeMillis()
                                            val appJson = runCatching {
                                                Json { encodeDefaults = true }.encodeToString(
                                                    DiaryNotebookAppearance(
                                                        paperPattern = preset.paperPattern,
                                                        paperMaterial = preset.paperMaterial,
                                                        defaultTemplateId = preset.defaultTemplateId
                                                    )
                                                )
                                            }.getOrDefault("{}")
                                            onSaveNotebook(
                                                DiaryNotebookEntity(
                                                    slug = preset.slug,
                                                    title = preset.title,
                                                    subtitle = preset.subtitle,
                                                    coverId = preset.coverId,
                                                    appearanceJson = appJson,
                                                    ribbonColorHex = DiaryCoverCatalog.findById(preset.coverId).defaultRibbonHex,
                                                    lastActivityAtMillis = now,
                                                    createdAtMillis = now,
                                                    updatedAtMillis = now
                                                )
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(preset.title)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Empty filter state
            val reorderNotebook: (DiaryNotebookEntity, Int) -> Unit = { nb, delta ->
                val list = visibleNotebooks
                val idx = list.indexOfFirst { it.id == nb.id }
                val targetIdx = idx + delta
                if (idx >= 0 && targetIdx in list.indices) {
                    val reordered = list.toMutableList()
                    val moved = reordered.removeAt(idx)
                    reordered.add(targetIdx, moved)
                    reordered.forEachIndexed { orderIdx, item ->
                        if (item.sortOrder != orderIdx) {
                            onSaveNotebook(item.copy(sortOrder = orderIdx))
                        }
                    }
                    onUpdateDiarySettings { it.copy(sortOrder = DiarySortOrder.CUSTOM.name) }
                }
            }
            if (visibleNotebooks.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (filter) {
                                    NotebookLibraryFilter.TRASH -> "Recently Deleted is empty"
                                    NotebookLibraryFilter.ARCHIVED -> "No archived notebooks"
                                    NotebookLibraryFilter.FAVORITES -> "No favorite notebooks yet"
                                    NotebookLibraryFilter.ACTIVE -> "Create your first notebook"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            if (filter == NotebookLibraryFilter.ACTIVE) {
                                Button(onClick = { showCreateSheet = true }) {
                                    Text(stringResource(R.string.ui_create_notebook))
                                }
                            }
                        }
                    }
                }
            } else if (layout == DiaryLibraryLayout.BOOKSHELF) {
                val rows = visibleNotebooks.chunked(2)
                items(rows) { pair ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            pair.forEach { nb ->
                                Box(modifier = Modifier.weight(1f)) {
                                    BookshelfNotebookCard(
                                        notebook = nb,
                                        entryCount = entryCountsByNotebook[nb.id] ?: 0,
                                        isUnlocked = isUnlockedFn(nb),
                                        isTrash = filter == NotebookLibraryFilter.TRASH,
                                        onClick = {
                                            if (filter == NotebookLibraryFilter.TRASH) {
                                                openWithAuthIfNeeded(nb) { onRestoreNotebook(nb.id) }
                                            } else {
                                                openWithAuthIfNeeded(nb) { onOpenNotebook(nb) }
                                            }
                                        },
                                        onEdit = {
                                            openWithAuthIfNeeded(nb) { editingNotebook = nb }
                                        },
                                        onTogglePin = {
                                            openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isPinned = !nb.isPinned)) }
                                        },
                                        onToggleFavorite = {
                                            openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isFavorite = !nb.isFavorite)) }
                                        },
                                        onToggleArchive = {
                                            openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isArchived = !nb.isArchived)) }
                                        },
                                        onDuplicateStructure = {
                                            openWithAuthIfNeeded(nb) { onDuplicateNotebookStructure(nb) }
                                        },
                                        onMoveUp = if (visibleNotebooks.firstOrNull()?.id != nb.id) {
                                            { reorderNotebook(nb, -1) }
                                        } else null,
                                        onMoveDown = if (visibleNotebooks.lastOrNull()?.id != nb.id) {
                                            { reorderNotebook(nb, 1) }
                                        } else null,
                                        onLockNow = { onLockNotebookSession(nb.id) },
                                        onExportPdf = {
                                            openWithAuthIfNeeded(nb) { onExportNotebookPdf(nb) }
                                        },
                                        onTrash = {
                                            openWithAuthIfNeeded(nb) { onTrashNotebook(nb.id) }
                                        },
                                        onRestore = {
                                            openWithAuthIfNeeded(nb) { onRestoreNotebook(nb.id) }
                                        },
                                        onPermanentDelete = {
                                            openWithAuthIfNeeded(nb) { deleteConfirmNotebook = nb }
                                        }
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        // Realistic Shelf Ledge
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                                )
                        )
                    }
                }
            } else {
                items(visibleNotebooks, key = { it.id }) { nb ->
                    CompactNotebookRow(
                        notebook = nb,
                        entryCount = entryCountsByNotebook[nb.id] ?: 0,
                        isUnlocked = isUnlockedFn(nb),
                        isTrash = filter == NotebookLibraryFilter.TRASH,
                        onClick = {
                            if (filter == NotebookLibraryFilter.TRASH) {
                                openWithAuthIfNeeded(nb) { onRestoreNotebook(nb.id) }
                            } else {
                                openWithAuthIfNeeded(nb) { onOpenNotebook(nb) }
                            }
                        },
                        onEdit = {
                            openWithAuthIfNeeded(nb) { editingNotebook = nb }
                        },
                        onTogglePin = { openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isPinned = !nb.isPinned)) } },
                        onToggleFavorite = { openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isFavorite = !nb.isFavorite)) } },
                        onToggleArchive = { openWithAuthIfNeeded(nb) { onSaveNotebook(nb.copy(isArchived = !nb.isArchived)) } },
                        onDuplicateStructure = { openWithAuthIfNeeded(nb) { onDuplicateNotebookStructure(nb) } },
                        onMoveUp = if (visibleNotebooks.firstOrNull()?.id != nb.id) {
                            { reorderNotebook(nb, -1) }
                        } else null,
                        onMoveDown = if (visibleNotebooks.lastOrNull()?.id != nb.id) {
                            { reorderNotebook(nb, 1) }
                        } else null,
                        onLockNow = { onLockNotebookSession(nb.id) },
                        onExportPdf = { openWithAuthIfNeeded(nb) { onExportNotebookPdf(nb) } },
                        onTrash = { openWithAuthIfNeeded(nb) { onTrashNotebook(nb.id) } },
                        onRestore = { openWithAuthIfNeeded(nb) { onRestoreNotebook(nb.id) } },
                        onPermanentDelete = { openWithAuthIfNeeded(nb) { deleteConfirmNotebook = nb } }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showCreateSheet) {
        DiaryCoverEditorSheet(
            existingNotebook = null,
            entitlementState = entitlementState,
            encryptAtRest = encryptAtRest,
            onDismiss = { showCreateSheet = false },
            onSave = { nb ->
                onSaveNotebook(nb)
                showCreateSheet = false
            }
        )
    }

    val editTarget = editingNotebook
    if (editTarget != null) {
        DiaryCoverEditorSheet(
            existingNotebook = editTarget,
            entitlementState = entitlementState,
            encryptAtRest = encryptAtRest,
            onDismiss = { editingNotebook = null },
            onSave = { nb ->
                onSaveNotebook(nb)
                editingNotebook = null
            }
        )
    }

    val delTarget = deleteConfirmNotebook
    if (delTarget != null) {
        val fallbackNotebook = notebooks.firstOrNull { !it.isTrashed && it.id != delTarget.id }
        val safeTargetName = if (delTarget.isLocked && !isUnlockedFn(delTarget)) "Private Notebook" else delTarget.title
        val safeFallbackName = if (fallbackNotebook == null) {
            "another notebook"
        } else if (fallbackNotebook.isLocked && !isUnlockedFn(fallbackNotebook)) {
            "Private Notebook"
        } else {
            fallbackNotebook.title
        }
        AlertDialog(
            onDismissRequest = { deleteConfirmNotebook = null },
            title = { Text("Delete \"$safeTargetName\" Permanently?") },
            text = {
                Text(
                    "Choose whether to delete all pages inside this notebook permanently or move them to \"$safeFallbackName\" first."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPermanentDeleteNotebook(delTarget.id, null)
                        deleteConfirmNotebook = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.ui_delete_everything))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (fallbackNotebook != null) {
                        TextButton(
                            onClick = {
                                onPermanentDeleteNotebook(delTarget.id, fallbackNotebook.id)
                                deleteConfirmNotebook = null
                            }
                        ) {
                            Text(stringResource(R.string.ui_move_pages_delete))
                        }
                    }
                    TextButton(onClick = { deleteConfirmNotebook = null }) {
                        Text(stringResource(R.string.a11y_cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun BookshelfNotebookCard(
    notebook: DiaryNotebookEntity,
    entryCount: Int,
    isUnlocked: Boolean,
    isTrash: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateStructure: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val hideDetails = notebook.isLocked && !isUnlocked
    val formattedDate = remember(notebook.lastActivityAtMillis) {
        Instant.ofEpochMilli(notebook.lastActivityAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("MMM d"))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth(0.84f)) {
            DiaryCoverCanvas(
                title = notebook.title,
                subtitle = notebook.subtitle,
                coverId = notebook.coverId,
                customCoverPath = notebook.customCoverPath,
                customCoverConfig = parseCustomCoverConfig(notebook.customCoverConfigJson),
                ribbonColorHex = notebook.ribbonColorHex,
                isLocked = notebook.isLocked,
                isUnlocked = isUnlocked,
                isPinned = notebook.isPinned,
                isFavorite = notebook.isFavorite,
                modifier = Modifier.fillMaxWidth()
            )
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.a11y_notebook_actions),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                NotebookContextMenu(
                    expanded = menuExpanded,
                    notebook = notebook,
                    isUnlocked = isUnlocked,
                    isTrash = isTrash,
                    onDismiss = { menuExpanded = false },
                    onEdit = onEdit,
                    onTogglePin = onTogglePin,
                    onToggleFavorite = onToggleFavorite,
                    onToggleArchive = onToggleArchive,
                    onDuplicateStructure = onDuplicateStructure,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onLockNow = onLockNow,
                    onExportPdf = onExportPdf,
                    onTrash = onTrash,
                    onRestore = onRestore,
                    onPermanentDelete = onPermanentDelete
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hideDetails) "Private Notebook" else notebook.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (hideDetails) "Locked" else "$entryCount pages • $formattedDate",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CompactNotebookRow(
    notebook: DiaryNotebookEntity,
    entryCount: Int,
    isUnlocked: Boolean,
    isTrash: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateStructure: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val hideDetails = notebook.isLocked && !isUnlocked

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DiaryCoverCanvas(
                title = notebook.title,
                coverId = notebook.coverId,
                customCoverPath = notebook.customCoverPath,
                customCoverConfig = parseCustomCoverConfig(notebook.customCoverConfigJson),
                ribbonColorHex = notebook.ribbonColorHex,
                isLocked = notebook.isLocked,
                isUnlocked = isUnlocked,
                compactMode = true,
                modifier = Modifier.width(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hideDetails) "Private Notebook" else notebook.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hideDetails) {
                        "Tap to unlock"
                    } else {
                        "${notebook.subtitle.ifBlank { "Personal Notebook" }} • $entryCount pages"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (notebook.isLocked) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.a11y_notebook_actions))
                }
                NotebookContextMenu(
                    expanded = menuExpanded,
                    notebook = notebook,
                    isUnlocked = isUnlocked,
                    isTrash = isTrash,
                    onDismiss = { menuExpanded = false },
                    onEdit = onEdit,
                    onTogglePin = onTogglePin,
                    onToggleFavorite = onToggleFavorite,
                    onToggleArchive = onToggleArchive,
                    onDuplicateStructure = onDuplicateStructure,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onLockNow = onLockNow,
                    onExportPdf = onExportPdf,
                    onTrash = onTrash,
                    onRestore = onRestore,
                    onPermanentDelete = onPermanentDelete
                )
            }
        }
    }
}

@Composable
private fun NotebookContextMenu(
    expanded: Boolean,
    notebook: DiaryNotebookEntity,
    isUnlocked: Boolean,
    isTrash: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onDuplicateStructure: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onLockNow: () -> Unit,
    onExportPdf: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (isTrash) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_restore_notebook)) },
                leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onRestore()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_delete_permanently)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onPermanentDelete()
                }
            )
        } else {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_customize_cover_lock)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text(if (notebook.isPinned) "Unpin" else "Pin to Top") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                text = { Text(if (notebook.isFavorite) "Remove Favorite" else "Mark Favorite") },
                leadingIcon = {
                    Icon(
                        if (notebook.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null
                    )
                },
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                }
            )
            if (notebook.isLocked && isUnlocked) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_lock_now)) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onLockNow()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_export_notebook_pdf)) },
                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onExportPdf()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_duplicate_cover_paper)) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onDuplicateStructure()
                }
            )
            if (onMoveUp != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_earlier)) },
                    leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onMoveUp()
                    }
                )
            }
            if (onMoveDown != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_move_later)) },
                    leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                    onClick = {
                        onDismiss()
                        onMoveDown()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(if (notebook.isArchived) "Unarchive" else "Archive") },
                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onToggleArchive()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ui_move_to_recently_deleted)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onTrash()
                }
            )
        }
    }
}

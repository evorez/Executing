package `in`.evorez.executing.ui.screens.journal

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.model.DiaryTemplateCatalog
import `in`.evorez.executing.domain.model.DiaryWeatherOption
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.platform.journal.DiaryPrivacyGuard
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val MOOD_EMOJIS = mapOf(
    1 to "😔",
    2 to "😕",
    3 to "😌",
    4 to "🙂",
    5 to "✨"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryCalendarScreen(
    notebooks: List<DiaryNotebookEntity>,
    entries: List<JournalEntryEntity>,
    entryMetaList: List<DiaryEntryMetaEntity>,
    unlockedNotebookAtMs: Map<Long, Long>,
    todayIso: String,
    onBack: () -> Unit,
    onOpenEntry: (JournalEntryEntity, DiaryEntryMetaEntity?) -> Unit,
    onWriteForDate: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val notebooksById = remember(notebooks) { notebooks.associateBy { it.id } }
    val metaByEntryId = remember(entryMetaList) { entryMetaList.associateBy { it.journalEntryId } }

    // Strict privacy: locked notebooks never leak into calendar indicators or previews
    val visibleEntries = remember(entries, metaByEntryId, notebooksById, unlockedNotebookAtMs) {
        DiaryPrivacyGuard.filterVisibleEntries(
            entries = entries,
            metaByEntryId = metaByEntryId,
            notebooksById = notebooksById,
            unlockedNotebookAtMs = unlockedNotebookAtMs
        )
    }
    val entriesByDate = remember(visibleEntries) { visibleEntries.groupBy { it.dateIso } }

    var isYearMode by remember { mutableStateOf(false) }
    var activeMonth by remember {
        mutableStateOf(
            runCatching { YearMonth.from(LocalDate.parse(todayIso)) }.getOrElse { YearMonth.now() }
        )
    }
    var selectedDateIso by remember { mutableStateOf(todayIso) }

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = { Text(stringResource(R.string.a11y_journal_calendar)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val today = runCatching { LocalDate.parse(todayIso) }.getOrNull()
                            if (today != null) {
                                activeMonth = YearMonth.from(today)
                                selectedDateIso = todayIso
                            }
                            isYearMode = false
                        }
                    ) {
                        Text(stringResource(R.string.a11y_today))
                    }
                    TextButton(onClick = { isYearMode = !isYearMode }) {
                        Text(if (isYearMode) "Month" else "Year")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month / Year Navigation
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            activeMonth = if (isYearMode) activeMonth.minusYears(1) else activeMonth.minusMonths(1)
                        }
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = stringResource(R.string.a11y_previous))
                    }
                    Text(
                        text = if (isYearMode) {
                            "${activeMonth.year}"
                        } else {
                            "${activeMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${activeMonth.year}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            activeMonth = if (isYearMode) activeMonth.plusYears(1) else activeMonth.plusMonths(1)
                        }
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(R.string.a11y_next))
                    }
                }
            }

            if (isYearMode) {
                val months = (1..12).map { YearMonth.of(activeMonth.year, it) }
                items(months.chunked(3)) { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowMonths.forEach { ym ->
                            val prefix = ym.toString()
                            val count = visibleEntries.count { it.dateIso.startsWith(prefix) }
                            Surface(
                                color = if (ym == activeMonth) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        activeMonth = ym
                                        isYearMode = false
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "$count ${if (count == 1) "entry" else "entries"}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Month Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dow ->
                                Text(
                                    text = dow,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        val firstDay = activeMonth.atDay(1)
                        val leadingEmpty = firstDay.dayOfWeek.value - 1
                        val totalDays = activeMonth.lengthOfMonth()
                        val cells = List(leadingEmpty) { null } + (1..totalDays).map { activeMonth.atDay(it) }
                        cells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (i in 0 until 7) {
                                    val date = week.getOrNull(i)
                                    if (date == null) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val iso = date.toString()
                                        val dayEntries = entriesByDate[iso].orEmpty()
                                        val isSelected = selectedDateIso == iso
                                        val mood = dayEntries.firstOrNull { it.moodLevel != null }?.moodLevel
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        isSelected -> MaterialTheme.colorScheme.primary
                                                        dayEntries.isNotEmpty() -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                                    }
                                                )
                                                .clickable { selectedDateIso = iso },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "${date.dayOfMonth}",
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected || dayEntries.isNotEmpty()) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (mood != null) {
                                                    Text(MOOD_EMOJIS[mood] ?: "•", fontSize = 10.sp)
                                                } else if (dayEntries.isNotEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Entries
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Entries on $selectedDateIso",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(onClick = { onWriteForDate(selectedDateIso) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_write))
                    }
                }
            }

            val dayList = entriesByDate[selectedDateIso].orEmpty()
            if (dayList.isEmpty()) {
                item {
                    Text(stringResource(R.string.ui_no_entries_recorded_on_this_date),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(dayList, key = { it.id }) { entry ->
                    val meta = metaByEntryId[entry.id]
                    val nb = notebooksById[meta?.notebookId ?: 1L]
                    DiarySearchResultCard(
                        entry = entry,
                        meta = meta,
                        notebookTitle = nb?.title ?: "My Diary",
                        hasPhoto = false,
                        hasVoice = false,
                        hasSketch = false,
                        onClick = { onOpenEntry(entry, meta) }
                    )
                }
            }
        }
    }
}

private enum class DiarySearchDateRange(val label: String, val daysBack: Long?) {
    ALL("All Time", null),
    LAST_7("7 Days", 7L),
    LAST_30("30 Days", 30L),
    THIS_YEAR("This Year", 365L)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiarySearchScreen(
    notebooks: List<DiaryNotebookEntity>,
    entries: List<JournalEntryEntity>,
    entryMetaList: List<DiaryEntryMetaEntity>,
    attachments: List<DiaryAttachmentEntity>,
    voiceAttachments: List<VoiceJournalAttachmentEntity>,
    sketches: List<DiarySketchEntity>,
    unlockedNotebookAtMs: Map<Long, Long>,
    onBack: () -> Unit,
    onOpenEntry: (JournalEntryEntity, DiaryEntryMetaEntity?) -> Unit
) {
    BackHandler(onBack = onBack)
    val notebooksById = remember(notebooks) { notebooks.associateBy { it.id } }
    val metaByEntryId = remember(entryMetaList) { entryMetaList.associateBy { it.journalEntryId } }
    val photoEntryIds = remember(attachments) { attachments.map { it.journalEntryId }.toSet() }
    val voiceEntryIds = remember(voiceAttachments) { voiceAttachments.map { it.journalEntryId }.toSet() }
    val sketchEntryIds = remember(sketches) { sketches.map { it.journalEntryId }.toSet() }

    var query by remember { mutableStateOf("") }
    var selectedNotebookId by remember { mutableStateOf<Long?>(null) }
    var selectedMood by remember { mutableStateOf<Int?>(null) }
    var dateRange by remember { mutableStateOf(DiarySearchDateRange.ALL) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var onlyBookmarked by remember { mutableStateOf(false) }
    var onlyPhotos by remember { mutableStateOf(false) }
    var onlyVoice by remember { mutableStateOf(false) }
    var onlySketches by remember { mutableStateOf(false) }

    val visibleEntries = remember(entries, metaByEntryId, notebooksById, unlockedNotebookAtMs) {
        DiaryPrivacyGuard.filterVisibleEntries(
            entries = entries,
            metaByEntryId = metaByEntryId,
            notebooksById = notebooksById,
            unlockedNotebookAtMs = unlockedNotebookAtMs
        )
    }

    val filtered = remember(
        visibleEntries,
        query,
        selectedNotebookId,
        selectedMood,
        dateRange,
        onlyFavorites,
        onlyBookmarked,
        onlyPhotos,
        onlyVoice,
        onlySketches,
        photoEntryIds,
        voiceEntryIds,
        sketchEntryIds
    ) {
        val q = query.trim().lowercase()
        val cutoffIso = dateRange.daysBack?.let { days ->
            LocalDate.now().minusDays(days).toString()
        }
        visibleEntries.filter { entry ->
            val meta = metaByEntryId[entry.id]
            val nbId = meta?.notebookId ?: 1L
            if (cutoffIso != null && entry.dateIso < cutoffIso) return@filter false
            if (selectedNotebookId != null && nbId != selectedNotebookId) return@filter false
            if (selectedMood != null && entry.moodLevel != selectedMood) return@filter false
            if (onlyFavorites && meta?.isFavorite != true) return@filter false
            if (onlyBookmarked && meta?.isBookmarked != true) return@filter false
            if (onlyPhotos && entry.id !in photoEntryIds) return@filter false
            if (onlyVoice && entry.id !in voiceEntryIds) return@filter false
            if (onlySketches && entry.id !in sketchEntryIds) return@filter false
            if (q.isNotBlank()) {
                val hay = "${entry.title}\n${entry.content}\n${entry.tagsCsv}\n${entry.dateIso}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }.sortedByDescending { it.dateIso }
    }

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = { Text(stringResource(R.string.ui_search_diary)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = safeInsets.effectiveBottomWithIme + 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.ui_search_keyword_tag_or_date)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.a11y_clear))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedNotebookId == null,
                                onClick = { selectedNotebookId = null },
                                label = { Text(stringResource(R.string.ui_all_notebooks)) }
                            )
                        }
                        items(
                            notebooks.filter {
                                !it.isTrashed && DiaryPrivacyGuard.isNotebookCurrentlyUnlocked(it, unlockedNotebookAtMs)
                            },
                            key = { it.id }
                        ) { nb ->
                            FilterChip(
                                selected = selectedNotebookId == nb.id,
                                onClick = {
                                    selectedNotebookId = if (selectedNotebookId == nb.id) null else nb.id
                                },
                                label = { Text(nb.title) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DiarySearchDateRange.entries.forEach { range ->
                            FilterChip(
                                selected = dateRange == range,
                                onClick = { dateRange = range },
                                label = { Text(range.label) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = onlyFavorites, onClick = { onlyFavorites = !onlyFavorites }, label = { Text(stringResource(R.string.ui_favorites)) })
                        FilterChip(selected = onlyBookmarked, onClick = { onlyBookmarked = !onlyBookmarked }, label = { Text(stringResource(R.string.ui_bookmarked)) })
                        FilterChip(selected = onlyPhotos, onClick = { onlyPhotos = !onlyPhotos }, label = { Text(stringResource(R.string.ui_photos)) })
                        FilterChip(selected = onlyVoice, onClick = { onlyVoice = !onlyVoice }, label = { Text(stringResource(R.string.ui_voice)) })
                        FilterChip(selected = onlySketches, onClick = { onlySketches = !onlySketches }, label = { Text(stringResource(R.string.ui_sketches)) })
                        (1..5).forEach { lvl ->
                            FilterChip(
                                selected = selectedMood == lvl,
                                onClick = { selectedMood = if (selectedMood == lvl) null else lvl },
                                label = { Text(MOOD_EMOJIS[lvl] ?: "$lvl") }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${filtered.size} matching ${if (filtered.size == 1) "entry" else "entries"} (locked notebooks hidden)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(filtered, key = { it.id }) { entry ->
                val meta = metaByEntryId[entry.id]
                val nb = notebooksById[meta?.notebookId ?: 1L]
                DiarySearchResultCard(
                    entry = entry,
                    meta = meta,
                    notebookTitle = nb?.title ?: "My Diary",
                    hasPhoto = entry.id in photoEntryIds,
                    hasVoice = entry.id in voiceEntryIds,
                    hasSketch = entry.id in sketchEntryIds,
                    onClick = { onOpenEntry(entry, meta) }
                )
            }
        }
    }
}

@Composable
private fun DiarySearchResultCard(
    entry: JournalEntryEntity,
    meta: DiaryEntryMetaEntity?,
    notebookTitle: String,
    hasPhoto: Boolean,
    hasVoice: Boolean,
    hasSketch: Boolean,
    onClick: () -> Unit
) {
    val weather = DiaryWeatherOption.fromCode(meta?.weatherCode)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$notebookTitle • ${entry.dateIso}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (weather != DiaryWeatherOption.NONE) Text(weather.emoji, fontSize = 12.sp)
                    entry.moodLevel?.let { lvl -> Text(MOOD_EMOJIS[lvl].orEmpty(), fontSize = 12.sp) }
                    if (meta?.isFavorite == true) Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFF59E0B))
                    if (meta?.isBookmarked == true) Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(14.dp))
                    if (hasPhoto) Icon(Icons.Rounded.Photo, contentDescription = null, modifier = Modifier.size(14.dp))
                    if (hasVoice) Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(14.dp))
                    if (hasSketch) Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
            if (entry.title.isNotBlank()) {
                Text(
                    text = entry.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = entry.content.ifBlank { "(Empty page)" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryTemplatesScreen(
    customTemplates: List<DiaryTemplateEntity>,
    notebooks: List<DiaryNotebookEntity>,
    onBack: () -> Unit,
    onUseTemplateInNotebook: (notebookId: Long, templateId: String, title: String, body: String, style: JournalStyle) -> Unit,
    onSaveCustomTemplate: (DiaryTemplateEntity) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    var showCreateDialog by remember { mutableStateOf(false) }
    var previewTemplate by remember { mutableStateOf<Triple<String, String, JournalStyle>?>(null) }
    val defaultNotebookId = notebooks.firstOrNull { !it.isTrashed }?.id ?: 1L

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = { Text("Diary Templates (${DiaryTemplateCatalog.BUILT_IN_TEMPLATES.size + customTemplates.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                    }
                },
                actions = {
                    TextButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_custom))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = safeInsets.start, end = safeInsets.end),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = safeInsets.bottom + 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (customTemplates.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.ui_your_custom_templates), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }
                items(customTemplates, key = { it.id }) { tpl ->
                    val style = runCatching { JournalStyle.valueOf(tpl.defaultStyleName) }
                        .getOrDefault(JournalStyle.FREE_WRITING)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUseTemplateInNotebook(defaultNotebookId, tpl.id, tpl.name, tpl.bodyTemplate, style)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, fontWeight = FontWeight.SemiBold)
                                Text(tpl.subtitle.ifBlank { tpl.category }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteCustomTemplate(tpl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.a11y_delete_template))
                            }
                        }
                    }
                }
            }

            item {
                Text(stringResource(R.string.ui_built_in_stationery_templates_16), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            }
            items(DiaryTemplateCatalog.BUILT_IN_TEMPLATES, key = { it.id }) { tpl ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUseTemplateInNotebook(defaultNotebookId, tpl.id, tpl.name, tpl.bodyTemplate, tpl.defaultStyle)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tpl.name, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { previewTemplate = Triple(tpl.name, tpl.bodyTemplate, tpl.defaultStyle) }) {
                                    Text(stringResource(R.string.ui_preview), fontSize = 11.sp)
                                }
                                TextButton(
                                    onClick = {
                                        onSaveCustomTemplate(
                                            DiaryTemplateEntity(
                                                id = "custom_${System.currentTimeMillis()}",
                                                name = "${tpl.name} (Copy)",
                                                subtitle = tpl.subtitle,
                                                category = tpl.category,
                                                bodyTemplate = tpl.bodyTemplate,
                                                defaultStyleName = tpl.defaultStyle.name,
                                                isBuiltIn = false,
                                                isPremium = false
                                            )
                                        )
                                    }
                                ) {
                                    Text(stringResource(R.string.ui_duplicate), fontSize = 11.sp)
                                }
                            }
                        }
                        Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("## Reflection\n\n\n## Key Takeaway\n") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(R.string.ui_new_custom_template)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.ui_template_name)) }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text(stringResource(R.string.ui_subtitle)) }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(stringResource(R.string.ui_starter_structure)) }, minLines = 4)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSaveCustomTemplate(
                            DiaryTemplateEntity(
                                id = "custom_${System.currentTimeMillis()}",
                                name = name.trim(),
                                subtitle = subtitle.trim(),
                                category = "CUSTOM",
                                bodyTemplate = body,
                                isBuiltIn = false,
                                isPremium = false
                            )
                        )
                        showCreateDialog = false
                    }
                ) {
                    Text(stringResource(R.string.ui_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(R.string.a11y_cancel)) }
            }
        )
    }

    val preview = previewTemplate
    if (preview != null) {
        AlertDialog(
            onDismissRequest = { previewTemplate = null },
            title = { Text(preview.first) },
            text = { Text(preview.second, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        onUseTemplateInNotebook(defaultNotebookId, "preview", preview.first, preview.second, preview.third)
                        previewTemplate = null
                    }
                ) {
                    Text(stringResource(R.string.ui_use_template))
                }
            },
            dismissButton = {
                TextButton(onClick = { previewTemplate = null }) { Text(stringResource(R.string.a11y_close)) }
            }
        )
    }
}

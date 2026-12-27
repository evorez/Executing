package `in`.evorez.executing.ui.screens.library

import `in`.evorez.executing.ui.updateReaderPreferences
import `in`.evorez.executing.ui.clearLibraryReadingHistory
import `in`.evorez.executing.ui.loadLibraryCatalogIfNeeded
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import `in`.evorez.executing.ui.theme.ExecutingIOS
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.LibraryStatsEngine
import `in`.evorez.executing.domain.model.BookCatalogItem
import `in`.evorez.executing.domain.model.BookCategory
import `in`.evorez.executing.domain.model.LibrarySortOrder
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.ui.ExecutingViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryHomeScreen(
    viewModel: ExecutingViewModel,
    onBack: () -> Unit,
    onOpenBookDetails: (String) -> Unit,
    onOpenReader: (bookId: String, sectionId: String?, paragraphIndex: Int?, charOffset: Int?) -> Unit
) {
    val catalog by viewModel.bookCatalog.collectAsStateWithLifecycle()
    val readingStates by viewModel.bookReadingStates.collectAsStateWithLifecycle()
    val highlights by viewModel.bookHighlights.collectAsStateWithLifecycle()
    val readingSessions by viewModel.bookReadingSessions.collectAsStateWithLifecycle()
    val appliedActions by viewModel.bookAppliedActions.collectAsStateWithLifecycle()
    val enrollments by viewModel.programEnrollments.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadLibraryCatalogIfNeeded()
    }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOrderName by rememberSaveable { mutableStateOf(LibrarySortOrder.RECENTLY_OPENED.name) }
    var favouritesOnly by rememberSaveable { mutableStateOf(false) }
    var completedOnly by rememberSaveable { mutableStateOf(false) }
    var compactListView by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showInsightsSheet by remember { mutableStateOf(false) }

    var highlightsExpanded by rememberSaveable { mutableStateOf(false) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }

    val selectedCategory = remember(selectedCategoryName) {
        selectedCategoryName?.let { runCatching { BookCategory.valueOf(it) }.getOrNull() }
    }
    val sortOrder = remember(sortOrderName) {
        runCatching { LibrarySortOrder.valueOf(sortOrderName) }.getOrDefault(LibrarySortOrder.RECENTLY_OPENED)
    }

    val statesById = remember(readingStates) { readingStates.associateBy { it.bookId } }
    val readerPrefs = remember(settings) { settings.toReaderPreferencesState() }
    val statsSummary = remember(readingStates, readingSessions, highlights, appliedActions, readerPrefs.dailyGoalMinutes) {
        LibraryStatsEngine.summarize(
            states = readingStates,
            sessions = readingSessions,
            highlights = highlights,
            appliedActions = appliedActions,
            dailyGoalMinutes = readerPrefs.dailyGoalMinutes
        )
    }

    val continueReadingBooks = remember(catalog, statesById) {
        catalog.filter { book ->
            val st = statesById[book.id]
            st != null && !st.isCompleted && ((st.lastOpenedAtMillis ?: 0L) > 0L || st.progressPercent > 0f)
        }.sortedByDescending { statesById[it.id]?.lastOpenedAtMillis ?: 0L }
    }

    val completedBooks = remember(catalog, statesById) {
        catalog.filter { statesById[it.id]?.isCompleted == true }
            .sortedByDescending { statesById[it.id]?.completedAtMillis ?: 0L }
    }

    val historyBooks = remember(catalog, statesById) {
        catalog.filter { (statesById[it.id]?.lastOpenedAtMillis ?: 0L) > 0L }
            .sortedByDescending { statesById[it.id]?.lastOpenedAtMillis ?: 0L }
    }

    val activeBookChallenges = remember(enrollments) {
        enrollments.filter {
            GuidedProgramEngine.isBookChallengeProgramId(it.programId) &&
                it.status in setOf(GuidedProgramEngine.STATUS_ACTIVE, GuidedProgramEngine.STATUS_PAUSED)
        }
    }

    val filteredBooks = remember(catalog, statesById, searchQuery, selectedCategory, sortOrder, favouritesOnly, completedOnly) {
        LibraryCatalogRepository.filterAndSort(
            catalog = catalog,
            statesByBookId = statesById,
            query = searchQuery,
            category = selectedCategory,
            sortOrder = sortOrder,
            favouritesOnly = favouritesOnly,
            completedOnly = completedOnly
        )
    }

    val hasAnyFilterActive = searchQuery.isNotBlank() || selectedCategory != null || favouritesOnly || completedOnly

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = { Text(stringResource(R.string.ui_executing_library), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showInsightsSheet = true }) {
                        Icon(Icons.Filled.Insights, contentDescription = stringResource(R.string.a11y_reading_insights))
                    }
                    IconButton(onClick = { compactListView = !compactListView }) {
                        Icon(
                            imageVector = if (compactListView) Icons.Filled.GridView else Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = stringResource(R.string.a11y_toggle_layout)
                        )
                    }
                    IconButton(onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    }) {
                        Icon(
                            imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = stringResource(R.string.a11y_search)
                        )
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(R.string.a11y_sort))
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            LibrarySortOrder.entries.forEach { ord ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (ord == sortOrder) "✓ ${ord.label}" else ord.label,
                                            fontWeight = if (ord == sortOrder) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        sortOrderName = ord.name
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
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
            contentPadding = PaddingValues(bottom = safeInsets.bottom + 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Optional Search Bar
            if (searchOpen) {
                item(key = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(stringResource(R.string.ui_search_titles_authors_topics)) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.a11y_clear))
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                    )
                }
            }

            // Category & Quick Filters Strip
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null && !favouritesOnly && !completedOnly,
                        onClick = {
                            selectedCategoryName = null
                            favouritesOnly = false
                            completedOnly = false
                        },
                        label = { Text(stringResource(R.string.ui_all)) }
                    )
                    FilterChip(
                        selected = favouritesOnly,
                        onClick = { favouritesOnly = !favouritesOnly },
                        label = { Text(stringResource(R.string.ui_favourites)) }
                    )
                    if (completedBooks.isNotEmpty()) {
                        FilterChip(
                            selected = completedOnly,
                            onClick = { completedOnly = !completedOnly },
                            label = { Text("Completed (${completedBooks.size})") }
                        )
                    }
                    BookCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategoryName = if (selectedCategory == cat) null else cat.name
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            // Compact Reading Goal / Insights Strip (only lightweight pill)
            item(key = "insights_strip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clickable { showInsightsSheet = true }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Reading: ${statsSummary.todayReadingMinutes} / ${statsSummary.dailyGoalMinutes} min",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${statsSummary.booksStarted} started • ${statsSummary.booksCompleted} done",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { statsSummary.dailyGoalProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Continue Reading (hidden when empty or filtering)
            if (continueReadingBooks.isNotEmpty() && !hasAnyFilterActive) {
                item(key = "continue_reading") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.ui_continue_reading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(continueReadingBooks, key = { it.id }) { book ->
                                val st = statesById[book.id]
                                ContinueReadingCard(
                                    book = book,
                                    state = st,
                                    onContinue = { onOpenReader(book.id, null, null, null) },
                                    onOpenDetails = { onOpenBookDetails(book.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Active 7-Day Book Challenges (hidden when empty)
            if (activeBookChallenges.isNotEmpty() && !hasAnyFilterActive) {
                item(key = "active_challenges") {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.ui_active_7_day_challenges), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        activeBookChallenges.forEach { enr ->
                            val bid = enr.programId.removePrefix(GuidedProgramEngine.BOOK_CHALLENGE_PREFIX)
                            val bookItem = catalog.firstOrNull { it.id == bid }
                            val sum = GuidedProgramEngine.summarize(enr)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenBookDetails(bid) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bookItem?.title ?: bid, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Day ${sum.currentDayIndex} / 7 • ${enr.status}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("${(sum.progressFraction * 100).roundToInt()}%", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Discover / All Books
            item(key = "all_books_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasAnyFilterActive) "Matching Books (${filteredBooks.size})" else "Discover",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sortOrder.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (filteredBooks.isEmpty()) {
                item(key = "empty_filter") {
                    Text(stringResource(R.string.ui_no_books_match_your_current_filter),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            } else if (compactListView) {
                items(filteredBooks, key = { "list_${it.id}" }) { book ->
                    BookCompactListRow(
                        book = book,
                        state = statesById[book.id],
                        defaultDepth = readerPrefs.defaultDepth,
                        onOpenDetails = { onOpenBookDetails(book.id) },
                        onToggleFavourite = { viewModel.toggleBookFavourite(book.id) },
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }
            } else {
                val rows = filteredBooks.chunked(2)
                items(rows, key = { row -> "grid_${row.first().id}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { book ->
                            BookGridCard(
                                book = book,
                                state = statesById[book.id],
                                defaultDepth = readerPrefs.defaultDepth,
                                onOpenDetails = { onOpenBookDetails(book.id) },
                                onToggleFavourite = { viewModel.toggleBookFavourite(book.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Saved Highlights & Notes (hidden when empty)
            if (highlights.isNotEmpty() && !hasAnyFilterActive) {
                item(key = "saved_highlights") {
                    CollapsibleLibrarySection(
                        title = "Saved Highlights & Notes (${highlights.size})",
                        expanded = highlightsExpanded,
                        onToggle = { highlightsExpanded = !highlightsExpanded },
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        highlights.take(25).forEach { hl ->
                            val bTitle = catalog.firstOrNull { it.id == hl.bookId }?.title ?: hl.bookId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenReader(hl.bookId, hl.sectionId, hl.paragraphIndex, hl.startOffset)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(bTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text("\"${hl.selectedText}\"", style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    if (hl.note.isNotBlank()) {
                                        Text("Note: ${hl.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reading History (hidden when empty)
            if (historyBooks.isNotEmpty() && !hasAnyFilterActive) {
                item(key = "reading_history") {
                    CollapsibleLibrarySection(
                        title = "Reading History (${historyBooks.size})",
                        expanded = historyExpanded,
                        onToggle = { historyExpanded = !historyExpanded },
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        historyBooks.forEach { b ->
                            val st = statesById[b.id]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenBookDetails(b.id) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(b.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(
                                    if (st?.isCompleted == true) "Completed"
                                    else "${(st?.progressPercent ?: 0f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { viewModel.clearLibraryReadingHistory() }) {
                            Text(stringResource(R.string.ui_clear_reading_history), color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showInsightsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = { showInsightsSheet = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(stringResource(R.string.a11y_reading_insights), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.ui_active_reading_minutes_only_paused_automatically_on_backg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    InsightMetricPill("Books Started", "${statsSummary.booksStarted}")
                    InsightMetricPill("Completed", "${statsSummary.booksCompleted}")
                    InsightMetricPill("Active Reading", "${statsSummary.totalReadingMinutes} min")
                    InsightMetricPill("Active Days", "${statsSummary.activeReadingDays}")
                    InsightMetricPill("Highlights", "${statsSummary.savedHighlightsCount}")
                    InsightMetricPill("Notes", "${statsSummary.personalNotesCount}")
                    InsightMetricPill("Applied Lessons", "${statsSummary.lessonsAppliedCount}")
                }

                Text(
                    "Daily Reading Goal: ${statsSummary.dailyGoalMinutes} min/day",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        FilterChip(
                            selected = statsSummary.dailyGoalMinutes == mins,
                            onClick = {
                                viewModel.updateReaderPreferences { it.copy(dailyGoalMinutes = mins) }
                            },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Slider(
                    value = statsSummary.dailyGoalMinutes.toFloat(),
                    onValueChange = { v ->
                        viewModel.updateReaderPreferences { it.copy(dailyGoalMinutes = v.roundToInt().coerceIn(5, 120)) }
                    },
                    valueRange = 5f..60f
                )
            }
        }
    }
}

@Composable
internal fun ContinueReadingCard(
    book: BookCatalogItem,
    state: BookReadingStateEntity?,
    onContinue: () -> Unit,
    onOpenDetails: () -> Unit
) {
    val pct = (state?.progressPercent ?: 0f).coerceIn(0f, 100f)
    val depth = state?.readingDepth?.let { runCatching { ReadingDepth.valueOf(it) }.getOrNull() } ?: ReadingDepth.STANDARD
    val words = LibraryCatalogRepository.wordCountForDepth(book, depth)
    val leftMins = LibraryCatalogRepository.estimateRemainingMinutes(words, pct / 100f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(260.dp)
            .clickable(onClick = onOpenDetails)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArtwork(
                book = book,
                progressPercent = pct,
                isFavourite = state?.isFavourite == true,
                isCompleted = state?.isCompleted == true,
                compact = true,
                modifier = Modifier.width(68.dp),
                elevationDp = 4.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(book.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("${pct.roundToInt()}% • ${leftMins}m left", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Button(
                    onClick = onContinue,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(stringResource(R.string.ui_continue), fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
internal fun BookGridCard(
    book: BookCatalogItem,
    state: BookReadingStateEntity?,
    defaultDepth: ReadingDepth,
    onOpenDetails: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val depth = state?.readingDepth?.let { runCatching { ReadingDepth.valueOf(it) }.getOrNull() } ?: defaultDepth
    val mins = LibraryCatalogRepository.estimateReadingMinutes(LibraryCatalogRepository.wordCountForDepth(book, depth))

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDetails)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BookCoverArtwork(
            book = book,
            progressPercent = state?.progressPercent ?: 0f,
            isFavourite = state?.isFavourite == true,
            isCompleted = state?.isCompleted == true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${book.author} • ${mins}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavourite, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = if (state?.isFavourite == true) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = stringResource(R.string.a11y_favourite),
                    tint = if (state?.isFavourite == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun BookCompactListRow(
    book: BookCatalogItem,
    state: BookReadingStateEntity?,
    defaultDepth: ReadingDepth,
    onOpenDetails: () -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val depth = state?.readingDepth?.let { runCatching { ReadingDepth.valueOf(it) }.getOrNull() } ?: defaultDepth
    val mins = LibraryCatalogRepository.estimateReadingMinutes(LibraryCatalogRepository.wordCountForDepth(book, depth))
    val pct = (state?.progressPercent ?: 0f).roundToInt()

    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookCoverArtwork(
                book = book,
                progressPercent = state?.progressPercent ?: 0f,
                isFavourite = state?.isFavourite == true,
                isCompleted = state?.isCompleted == true,
                compact = true,
                modifier = Modifier.width(56.dp),
                elevationDp = 3.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${book.author} • ${book.category.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(
                    text = if (state?.isCompleted == true) "Completed • ${mins}m" else if (pct > 0) "$pct% read • ${mins}m" else "${mins} min read",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleFavourite) {
                Icon(
                    imageVector = if (state?.isFavourite == true) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = stringResource(R.string.a11y_favourite),
                    tint = if (state?.isFavourite == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun CollapsibleLibrarySection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun InsightMetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

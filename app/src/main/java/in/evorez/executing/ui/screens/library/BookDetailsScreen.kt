package `in`.evorez.executing.ui.screens.library

import `in`.evorez.executing.ui.applyBookLesson
import `in`.evorez.executing.ui.findAppliedLesson
import `in`.evorez.executing.ui.loadBookContent
import `in`.evorez.executing.ui.loadLibraryCatalogIfNeeded
import `in`.evorez.executing.ui.markBookUnread
import `in`.evorez.executing.ui.setBookCompletedExplicit
import `in`.evorez.executing.ui.setBookReadingDepth
import `in`.evorez.executing.ui.startBookSevenDayChallenge
import `in`.evorez.executing.ui.updateGuidedProgramEnrollment
import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.repository.LibraryCatalogRepository
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.engine.LibraryRightsRegistry
import `in`.evorez.executing.domain.model.BookApplyActionTemplate
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.ui.ExecutingViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailsScreen(
    bookId: String,
    viewModel: ExecutingViewModel,
    onBack: () -> Unit,
    onOpenReader: (bookId: String, sectionId: String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val catalog by viewModel.bookCatalog.collectAsStateWithLifecycle()
    val readingStates by viewModel.bookReadingStates.collectAsStateWithLifecycle()
    val highlights by viewModel.bookHighlights.collectAsStateWithLifecycle()
    val appliedActions by viewModel.bookAppliedActions.collectAsStateWithLifecycle()
    val enrollments by viewModel.programEnrollments.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadLibraryCatalogIfNeeded()
    }

    var bookContent by remember(bookId) { mutableStateOf<BookContent?>(null) }
    var isLoading by remember(bookId) { mutableStateOf(true) }

    LaunchedEffect(bookId) {
        isLoading = true
        bookContent = viewModel.loadBookContent(bookId)
        isLoading = false
    }

    val catalogItem = remember(catalog, bookId) { catalog.firstOrNull { it.id == bookId } }
    val readingState = remember(readingStates, bookId) { readingStates.firstOrNull { it.bookId == bookId } }
    val defaultDepth = remember(settings) { settings.toReaderPreferencesState().defaultDepth }
    val selectedDepth = remember(readingState, defaultDepth) {
        readingState?.readingDepth?.let { runCatching { ReadingDepth.valueOf(it) }.getOrNull() } ?: defaultDepth
    }

    val challengeProgramId = remember(bookId) { GuidedProgramEngine.bookChallengeProgramId(bookId) }
    val challengeEnrollment = remember(enrollments, challengeProgramId) {
        enrollments
            .filter { it.programId == challengeProgramId && it.status != GuidedProgramEngine.STATUS_LEFT }
            .maxByOrNull { it.updatedAtMillis }
    }

    var overviewExpanded by remember { mutableStateOf(false) }
    var showChallengeSetupSheet by remember { mutableStateOf(false) }
    var applySpecDraft by remember { mutableStateOf<Pair<BookApplyActionTemplate, BookAppliedActionEntity?>?>(null) }
    var showKnowledgeCard by remember { mutableStateOf(false) }

    val safeInsets = rememberSafeAreaInsets()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(left = safeInsets.start, top = safeInsets.top, right = safeInsets.end, bottom = 0.dp),
                title = {
                    Text(
                        text = catalogItem?.title ?: bookContent?.title ?: "Book Details",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleBookFavourite(bookId) }) {
                        Icon(
                            imageVector = if (readingState?.isFavourite == true) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = stringResource(R.string.a11y_favourite),
                            tint = if (readingState?.isFavourite == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showKnowledgeCard = true }) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.a11y_share_knowledge_card))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (isLoading && bookContent == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val book = bookContent
        if (book == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.ui_this_book_could_not_be_loaded))
                    Button(onClick = onBack) { Text(stringResource(R.string.ui_back_to_library)) }
                }
            }
            return@Scaffold
        }

        val sectionsForDepth = remember(book, selectedDepth) { book.sectionsForDepth(selectedDepth) }
        val wordCount = remember(catalogItem, selectedDepth, sectionsForDepth) {
            if (catalogItem != null) {
                LibraryCatalogRepository.wordCountForDepth(catalogItem, selectedDepth)
            } else {
                sectionsForDepth.sumOf { s ->
                    s.title.split(Regex("\\s+")).size + s.paragraphs.sumOf { it.split(Regex("\\s+")).size }
                }
            }
        }
        val totalMinutes = LibraryCatalogRepository.estimateReadingMinutes(wordCount)
        val progressPct = (readingState?.progressPercent ?: 0f).coerceIn(0f, 100f)
        val hasStarted = (readingState?.lastOpenedAtMillis ?: 0L) > 0L || progressPct > 0f
        val remainingMinutes = LibraryCatalogRepository.estimateRemainingMinutes(wordCount, progressPct / 100f)
        val bookApplied = remember(appliedActions, bookId) { appliedActions.filter { it.bookId == bookId } }
        val bookHighlights = remember(highlights, bookId) { highlights.filter { it.bookId == bookId } }
        val provenance = remember(bookId) { LibraryRightsRegistry.getRecord(bookId) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Hero Cover + Metadata + Primary Start/Continue CTA
            item(key = "hero") {
                val heroBookItem = catalogItem ?: book.toFallbackCatalogItem(wordCount)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    BookCoverArtwork(
                        book = heroBookItem,
                        progressPercent = progressPct,
                        isFavourite = readingState?.isFavourite == true,
                        isCompleted = readingState?.isCompleted == true,
                        modifier = Modifier.width(126.dp),
                        elevationDp = 8.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = book.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${book.author} • ${book.publicationYear}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = book.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$totalMinutes min • ${sectionsForDepth.size} sections",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (hasStarted && readingState?.isCompleted != true) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.ui_reading_progress), style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${progressPct.roundToInt()}% • ~$remainingMinutes min left",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onOpenReader(bookId, null) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (hasStarted) Icons.Filled.PlayArrow else Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                readingState?.isCompleted == true -> "Read Again"
                                hasStarted -> "Continue Reading"
                                else -> "Start Reading"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.setBookCompletedExplicit(bookId, !(readingState?.isCompleted == true))
                        }
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (readingState?.isCompleted == true) "Completed" else "Complete")
                    }
                }
                if (hasStarted) {
                    TextButton(onClick = { viewModel.markBookUnread(bookId) }) {
                        Text(stringResource(R.string.ui_reset_mark_unread), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 2. Reading Depth Selector
            item(key = "depth") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ui_reading_depth), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ReadingDepth.entries.forEach { depth ->
                            val words = catalogItem?.let { LibraryCatalogRepository.wordCountForDepth(it, depth) }
                                ?: wordCount
                            val mins = LibraryCatalogRepository.estimateReadingMinutes(words)
                            FilterChip(
                                selected = selectedDepth == depth,
                                onClick = { viewModel.setBookReadingDepth(bookId, depth) },
                                label = {
                                    Text("${depth.label.removeSuffix(" Read").removeSuffix(" Learning")} (~${mins}m)", fontSize = 12.sp)
                                }
                            )
                        }
                    }
                }
            }

            // 3. WHAT YOU'LL LEARN (3-5 distinct outcomes)
            if (book.learningOutcomes.isNotEmpty()) {
                item(key = "learn") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.ui_what_you_ll_learn), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            book.learningOutcomes.forEach { outcome ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                    Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(outcome, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Expandable Overview & Provenance
            item(key = "overview") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { overviewExpanded = !overviewExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.ui_overview_source_notes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Icon(
                                imageVector = if (overviewExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }
                        Text(
                            text = book.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (overviewExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedVisibility(visible = overviewExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = provenance?.editionOrTranslationNote ?: book.provenanceSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 5. 7-Day Practical Challenge Integration (GuidedProgramEngine)
            item(key = "challenge") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.ui_7_day_practical_challenge), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        if (challengeEnrollment == null) {
                            Text(
                                "Turn ${book.title} into a guided 7-day execution challenge with daily actions.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            book.sevenDayPlan.take(3).forEach { step ->
                                Text("Day ${step.day}: ${step.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showChallengeSetupSheet = true }) {
                                Text(stringResource(R.string.ui_start_7_day_challenge))
                            }
                        } else {
                            val summary = GuidedProgramEngine.summarize(challengeEnrollment)
                            val activeDaySpec = book.sevenDayPlan.firstOrNull { it.day == summary.currentDayIndex }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = if (summary.isCompleted) "Challenge Completed!"
                                    else "Day ${summary.currentDayIndex} of 7 • ${challengeEnrollment.status}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("${(summary.progressFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            }
                            LinearProgressIndicator(
                                progress = { summary.progressFraction },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                            if (activeDaySpec != null && !summary.isCompleted) {
                                Text(
                                    text = "${activeDaySpec.phaseLabel}: ${activeDaySpec.action}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!summary.isCompleted && challengeEnrollment.status == GuidedProgramEngine.STATUS_ACTIVE) {
                                    Button(
                                        onClick = {
                                            viewModel.updateGuidedProgramEnrollment(
                                                GuidedProgramEngine.markDayCompleted(challengeEnrollment, summary.currentDayIndex)
                                            )
                                        }
                                    ) { Text("Complete Day ${summary.currentDayIndex}") }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateGuidedProgramEnrollment(GuidedProgramEngine.pause(challengeEnrollment))
                                        }
                                    ) { Text(stringResource(R.string.a11y_pause)) }
                                } else if (challengeEnrollment.status == GuidedProgramEngine.STATUS_PAUSED) {
                                    Button(
                                        onClick = {
                                            viewModel.updateGuidedProgramEnrollment(GuidedProgramEngine.resume(challengeEnrollment))
                                        }
                                    ) { Text(stringResource(R.string.a11y_resume)) }
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.updateGuidedProgramEnrollment(GuidedProgramEngine.leavePreserveHistory(challengeEnrollment))
                                    }
                                ) { Text(stringResource(R.string.ui_leave)) }
                            }
                        }
                    }
                }
            }

            // 6. Read to Execute — Apply Actions
            if (book.applyActions.isNotEmpty()) {
                item(key = "apply_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.ui_read_to_execute), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        book.applyActions.forEach { spec ->
                            val already = bookApplied.firstOrNull { it.lessonKey == spec.lessonKey }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(spec.emoji, fontSize = 20.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(spec.suggestedName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "${spec.actionType.label} • ${spec.scheduleHint}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val dup = viewModel.findAppliedLesson(bookId, spec.lessonKey)
                                                applySpecDraft = spec to dup
                                            }
                                        }
                                    ) {
                                        Text(if (already != null) "Applied ✓" else "Apply", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Table of Contents (tappable section jumps)
            item(key = "toc") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "TABLE OF CONTENTS (${sectionsForDepth.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    sectionsForDepth.forEach { sec ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenReader(bookId, sec.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sec.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(stringResource(R.string.ui_read), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChallengeSetupSheet && bookContent != null) {
        val book = bookContent!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var habitTitle by remember { mutableStateOf("${book.title}: 7-Day Action") }
        var createHabit by remember { mutableStateOf(true) }
        var startToday by remember { mutableStateOf(true) }

        ModalBottomSheet(shape = ExecutingIOS.sheetShape(), onDismissRequest = { showChallengeSetupSheet = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.ui_start_7_day_practical_challenge), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Guided daily actions based on ${book.title}. You can pause, resume, or customize anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.ui_create_companion_daily_habit), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = createHabit, onCheckedChange = { createHabit = it })
                }
                if (createHabit) {
                    OutlinedTextField(
                        value = habitTitle,
                        onValueChange = { habitTitle = it },
                        label = { Text(stringResource(R.string.ui_companion_habit_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = startToday,
                        onClick = { startToday = true },
                        label = { Text(stringResource(R.string.ui_start_today)) }
                    )
                    FilterChip(
                        selected = !startToday,
                        onClick = { startToday = false },
                        label = { Text(stringResource(R.string.ui_start_tomorrow)) }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showChallengeSetupSheet = false }) { Text(stringResource(R.string.a11y_cancel)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val startDate = if (startToday) LocalDate.now() else LocalDate.now().plusDays(1)
                            viewModel.startBookSevenDayChallenge(
                                book = book,
                                startDateIso = startDate.toString(),
                                customAnchorHabitTitle = habitTitle,
                                createAnchorHabit = createHabit
                            )
                            showChallengeSetupSheet = false
                        }
                    ) { Text(stringResource(R.string.ui_begin_challenge)) }
                }
            }
        }
    }

    applySpecDraft?.let { (spec, dup) ->
        val book = bookContent ?: return@let
        ApplyLessonSheet(
            bookTitle = book.title,
            lessonKey = spec.lessonKey,
            initialType = spec.actionType,
            initialTitle = spec.suggestedName,
            initialNotes = spec.lessonSummary,
            initialMinutes = spec.suggestedMinutes,
            initialTargetValue = spec.targetValue,
            initialUnit = spec.unit,
            initialScheduleHint = spec.scheduleHint,
            existingDuplicate = dup,
            onConfirm = { actionType, title, notes, minutes, targetVal, unit, sched, allowDup ->
                scope.launch {
                    val res = viewModel.applyBookLesson(
                        bookId = bookId,
                        bookTitle = book.title,
                        lessonKey = spec.lessonKey,
                        sectionId = spec.sectionId,
                        actionType = actionType,
                        title = title,
                        notes = notes,
                        category = spec.category.ifBlank { book.category.label },
                        emoji = spec.emoji,
                        suggestedMinutes = minutes,
                        targetValue = targetVal,
                        unit = unit,
                        scheduleLabel = sched,
                        allowDuplicate = allowDup
                    )
                    if (res.isSuccess) {
                        applySpecDraft = null
                    }
                }
            },
            onDismiss = { applySpecDraft = null }
        )
    }

    if (showKnowledgeCard && bookContent != null) {
        val book = bookContent!!
        val firstNote = highlights.firstOrNull { it.bookId == bookId && it.note.isNotBlank() }?.note.orEmpty()
        KnowledgeCardSheet(
            initialData = KnowledgeCardData(
                kind = if (readingState?.isCompleted == true) KnowledgeCardKind.COMPLETED_SUMMARY else KnowledgeCardKind.TAKEAWAY,
                bookTitle = book.title,
                bookAuthor = book.author,
                categoryLabel = book.category.label,
                primaryText = book.takeaways.firstOrNull() ?: book.overview,
                personalReflectionText = firstNote,
                includePersonalReflection = false,
                readerTheme = settings.toReaderPreferencesState().themeId,
                readingMinutes = ((readingState?.totalReadingSeconds ?: 0L) / 60L).toInt(),
                progressPercent = (readingState?.progressPercent ?: 0f).roundToInt()
            ),
            availableTakeaways = book.takeaways,
            onDismiss = { showKnowledgeCard = false }
        )
    }
}

private fun BookContent.toFallbackCatalogItem(wordCount: Int) =
    `in`.evorez.executing.domain.model.BookCatalogItem(
        id = id,
        contentVersion = contentVersion,
        title = title,
        subtitle = subtitle,
        author = author,
        category = category,
        publicationYear = publicationYear,
        overview = overview,
        learningOutcomes = learningOutcomes,
        quickWordCount = wordCount,
        standardWordCount = wordCount,
        deeperWordCount = wordCount,
        coverSpec = coverSpec,
        rightsStatus = rightsStatus,
        isIntroFreeTierCandidate = false
    )

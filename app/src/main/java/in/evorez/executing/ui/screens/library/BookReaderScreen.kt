package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import `in`.evorez.executing.ui.components.rememberSafeAreaInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import `in`.evorez.executing.data.backup.KnowledgeCardData
import `in`.evorez.executing.data.backup.KnowledgeCardKind
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.engine.BookContentAnchor
import `in`.evorez.executing.domain.engine.BookPage
import `in`.evorez.executing.domain.engine.BookPageSlice
import `in`.evorez.executing.domain.engine.BookPaginationEngine
import `in`.evorez.executing.domain.engine.MeasuredTextLayout
import `in`.evorez.executing.domain.engine.PaginationSpec
import `in`.evorez.executing.domain.engine.ActiveReadingSessionTracker
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.ReadingDepth
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.ui.ExecutingViewModel
import `in`.evorez.executing.ui.theme.ExecutingFonts
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private data class ActiveSelectionTarget(
    val sectionId: String,
    val paragraphIndex: Int,
    val fullParagraphText: String,
    val initialStart: Int,
    val initialEnd: Int,
    val existingHighlight: BookHighlightEntity?
)

private data class ApplyDraftTarget(
    val lessonKey: String,
    val actionType: BookApplyActionType,
    val title: String,
    val notes: String,
    val minutes: Int,
    val targetValue: Double,
    val unit: String,
    val scheduleHint: String,
    val existingDuplicate: BookAppliedActionEntity?
)

@Composable
fun BookReaderScreen(
    bookId: String,
    initialSectionId: String? = null,
    initialParagraphIndex: Int? = null,
    initialCharOffset: Int? = null,
    viewModel: ExecutingViewModel,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val readingStates by viewModel.bookReadingStates.collectAsStateWithLifecycle()
    val allHighlights by viewModel.bookHighlights.collectAsStateWithLifecycle()
    val allBookmarks by viewModel.bookBookmarks.collectAsStateWithLifecycle()

    val readerPrefs = remember(settings) { settings.toReaderPreferencesState() }
    val theme = remember(readerPrefs) { BookReaderThemeResolver.resolve(readerPrefs) }
    val readingState = remember(readingStates, bookId) { readingStates.firstOrNull { it.bookId == bookId } }
    val activeDepth = remember(readingState, readerPrefs) {
        readingState?.readingDepth?.let { runCatching { ReadingDepth.valueOf(it) }.getOrNull() }
            ?: readerPrefs.defaultDepth
    }

    var bookContent by remember(bookId) { mutableStateOf<BookContent?>(null) }
    var isLoading by remember(bookId) { mutableStateOf(true) }

    LaunchedEffect(bookId) {
        isLoading = true
        val loaded = viewModel.loadBookContent(bookId)
        bookContent = loaded
        isLoading = false
        if (loaded != null) {
            viewModel.markBookOpened(bookId, loaded.contentVersion)
        }
    }

    // Window-level brightness override + Keep-Screen-Awake + Fullscreen bars (captured once, restored cleanly on exit!)
    val entryWindowState = remember(context) {
        val window = (context as? Activity)?.window
        val origBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val hadKeepAwake = ((window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        origBrightness to hadKeepAwake
    }

    LaunchedEffect(context, readerPrefs.brightnessOverride, readerPrefs.keepScreenAwake) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val lp = window.attributes
        lp.screenBrightness = if (readerPrefs.brightnessOverride >= 0f) {
            readerPrefs.brightnessOverride.coerceIn(0.05f, 1f)
        } else {
            entryWindowState.first
        }
        window.attributes = lp
        if (readerPrefs.keepScreenAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else if (!entryWindowState.second) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(context, view) {
        onDispose {
            val window = (context as? Activity)?.window ?: return@onDispose
            val lp = window.attributes
            lp.screenBrightness = entryWindowState.first
            window.attributes = lp
            if (entryWindowState.second) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Genuine active-only reading tracker (pauses on background, screen lock, app lock, inactivity)
    val sessionTracker = remember(bookId) { ActiveReadingSessionTracker(bookId = bookId) }
    var isLifecycleResumed by remember { mutableStateOf(true) }

    fun flushTracker() {
        val now = System.currentTimeMillis()
        val flushed = sessionTracker.flushPendingSession(now)
        if (flushed != null && flushed.second >= 2L) {
            viewModel.recordActiveReadingSession(
                bookId = bookId,
                durationSeconds = flushed.second,
                startedAtMillis = flushed.first,
                endedAtMillis = now
            )
        }
    }

    DisposableEffect(lifecycleOwner, bookId) {
        val obs = LifecycleEventObserver { _, event ->
            val now = System.currentTimeMillis()
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleResumed = true
                    sessionTracker.onInteraction(now)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isLifecycleResumed = false
                    flushTracker()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            flushTracker()
        }
    }

    LaunchedEffect(bookId, isLifecycleResumed) {
        if (!isLifecycleResumed) return@LaunchedEffect
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        sessionTracker.onInteraction(System.currentTimeMillis())
        while (isActive) {
            delay(1_000L)
            val now = System.currentTimeMillis()
            val screenOn = pm?.isInteractive ?: true
            val keyguardLocked = km?.isKeyguardLocked ?: false
            val appLocked = settings.appLockEnabled && !AppLockManager.isUnlocked.value
            sessionTracker.updateEnvironment(
                resumed = isLifecycleResumed,
                appLocked = appLocked || keyguardLocked,
                screenInteractive = screenOn,
                nowMillis = now
            )
            sessionTracker.tickOneSecond(now)
        }
    }

    val book = bookContent
    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.pageBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = theme.accent)
        }
        return
    }

    if (book == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.pageBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.ui_could_not_open_this_book), color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                Button(onClick = onBack) { Text(stringResource(R.string.ui_back_to_library)) }
            }
        }
        return
    }

    val bookHighlights = remember(allHighlights, bookId, book.contentVersion) {
        allHighlights
            .filter { it.bookId == bookId }
            .map { hl -> hl.copy(isAnchoredValid = BookPaginationEngine.resolveHighlightValid(hl, book)) }
    }
    val bookBookmarks = remember(allBookmarks, bookId) {
        allBookmarks.filter { it.bookId == bookId }
    }

    var showControls by remember { mutableStateOf(false) }

    // Fullscreen immersive reading bars toggle cleanly with controls visibility
    LaunchedEffect(showControls, context, view) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (showControls) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    var showAaSheet by remember { mutableStateOf(false) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var onPageSelection by remember { mutableStateOf<ActivePageSelectionState?>(null) }
    var selectionTarget by remember { mutableStateOf<ActiveSelectionTarget?>(null) }
    var applyDraft by remember { mutableStateOf<ApplyDraftTarget?>(null) }
    var showKnowledgeCard by remember { mutableStateOf(false) }
    var knowledgeCardInitialText by remember { mutableStateOf(book.takeaways.firstOrNull() ?: book.overview) }

    fun launchSystemLookup(excerpt: String) {
        AppLockManager.suppressNextRelockForSystemActivity()
        val query = excerpt.take(120)
        val processIntent = Intent(Intent.ACTION_PROCESS_TEXT).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_PROCESS_TEXT, query)
            putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        }
        val resolved = context.packageManager.queryIntentActivities(processIntent, 0)
        if (resolved.isNotEmpty()) {
            context.startActivity(Intent.createChooser(processIntent, "Lookup Selection"))
        } else {
            val fallback = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", query)
            }
            runCatching { context.startActivity(fallback) }.onFailure {
                clipboard.setText(AnnotatedString(query))
                Toast.makeText(context, "Copied for lookup", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchShareExcerpt(excerpt: String) {
        AppLockManager.suppressNextRelockForSystemActivity()
        val shareText = "\"$excerpt\"\n\n— Educational commentary on ${book.title} (${book.author}) via EXECUTING"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Excerpt"))
    }

    // Anchor tracked continuously so rotating screen or changing font size lands on exact same passage
    var currentAnchor by remember(bookId) {
        val anchor = if (!initialSectionId.isNullOrBlank()) {
            BookContentAnchor(
                sectionId = initialSectionId,
                paragraphIndex = initialParagraphIndex ?: 0,
                charOffset = initialCharOffset ?: 0
            )
        } else if (readingState != null && readingState.anchorSectionId.isNotBlank()) {
            BookContentAnchor(
                sectionId = readingState.anchorSectionId,
                paragraphIndex = readingState.anchorParagraphIndex,
                charOffset = readingState.anchorCharOffset
            )
        } else {
            val firstSec = book.sectionsForDepth(activeDepth).firstOrNull()?.id.orEmpty()
            BookContentAnchor(sectionId = firstSec, paragraphIndex = 0, charOffset = 0)
        }
        mutableStateOf(anchor)
    }

    val fontFamily = remember(readerPrefs.fontFamily) { BookReaderThemeResolver.fontFamilyFor(readerPrefs.fontFamily) }
    val fontWeight = remember(readerPrefs.fontWeight) { BookReaderThemeResolver.fontWeightFor(readerPrefs.fontWeight) }
    val textAlign = remember(readerPrefs.textAlign) { BookReaderThemeResolver.textAlignFor(readerPrefs.textAlign) }

    val layoutDirection = if (readerPrefs.directionRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.pageBackground)
        ) {
            // Subtle non-animated paper texture grain
            if (theme.paperTextureAlpha > 0.005f && !settings.liteMode) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rnd = Random(10997)
                    val grainColor = if (theme.isDark) Color.White else Color(0xFF4A3B2A)
                    val count = 160
                    for (i in 0 until count) {
                        val gx = rnd.nextFloat() * size.width
                        val gy = rnd.nextFloat() * size.height
                        drawCircle(
                            color = grainColor.copy(alpha = theme.paperTextureAlpha),
                            radius = if (i % 4 == 0) 1.6f else 1.0f,
                            center = Offset(gx, gy)
                        )
                    }
                }
            }

            val density = LocalDensity.current
            val textMeasurer = rememberTextMeasurer()
            val safeInsets = rememberSafeAreaInsets()

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = safeInsets.top,
                        bottom = safeInsets.bottom,
                        start = safeInsets.start,
                        end = safeInsets.end
                    )
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }

                val bodyMeasureStyle = remember(
                    fontFamily,
                    fontWeight,
                    textAlign,
                    readerPrefs.fontSizeSp,
                    readerPrefs.lineSpacingMultiplier
                ) {
                    TextStyle(
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        fontSize = readerPrefs.fontSizeSp.sp,
                        lineHeight = (readerPrefs.fontSizeSp * readerPrefs.lineSpacingMultiplier).sp,
                        textAlign = textAlign
                    )
                }

                val headingMeasureStyle = remember(readerPrefs.fontSizeSp) {
                    TextStyle(
                        fontFamily = ExecutingFonts.SourceSerif4Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = (readerPrefs.fontSizeSp + 3.5f).sp,
                        lineHeight = ((readerPrefs.fontSizeSp + 3.5f) * 1.25f).sp
                    )
                }

                val pages: List<BookPage> = remember(
                    book,
                    activeDepth,
                    widthPx,
                    heightPx,
                    density.density,
                    readerPrefs.fontSizeSp,
                    readerPrefs.lineSpacingMultiplier,
                    readerPrefs.paragraphSpacingDp,
                    readerPrefs.horizontalMarginDp,
                    readerPrefs.fontFamily,
                    bodyMeasureStyle,
                    headingMeasureStyle
                ) {
                    BookPaginationEngine.paginate(
                        content = book,
                        depth = activeDepth,
                        spec = PaginationSpec(
                            viewportWidthPx = widthPx,
                            viewportHeightPx = heightPx,
                            density = density.density,
                            fontSizeSp = readerPrefs.fontSizeSp,
                            lineSpacingMultiplier = readerPrefs.lineSpacingMultiplier,
                            paragraphSpacingDp = readerPrefs.paragraphSpacingDp,
                            horizontalMarginDp = readerPrefs.horizontalMarginDp,
                            fontFamily = readerPrefs.fontFamily
                        ),
                        measureLayout = { text, isHeading, maxWidthPx, maxHeightPx ->
                            val style = if (isHeading) headingMeasureStyle else bodyMeasureStyle
                            val widthInt = maxWidthPx.toInt().coerceAtLeast(60)
                            val result = textMeasurer.measure(
                                text = text,
                                style = style,
                                constraints = Constraints(maxWidth = widthInt)
                            )
                            var lastFitLine = -1
                            for (lineIdx in 0 until result.lineCount) {
                                if (result.getLineBottom(lineIdx) <= maxHeightPx + 0.5f) {
                                    lastFitLine = lineIdx
                                } else {
                                    break
                                }
                            }
                            val fittingCharEnd = if (lastFitLine >= 0) {
                                result.getLineEnd(lastFitLine, visibleEnd = true).coerceIn(0, text.length)
                            } else {
                                0
                            }
                            MeasuredTextLayout(
                                totalHeightPx = result.size.height.toFloat(),
                                lineCount = result.lineCount,
                                fittingCharEnd = fittingCharEnd
                            )
                        }
                    )
                }

                var currentPageIndex by remember { mutableIntStateOf(0) }
                var pendingAnchorSave by remember(bookId) { mutableStateOf<Pair<BookContentAnchor, Float>?>(null) }

                // Debounce DB writes on rapid page flips & flush immediately on dispose
                LaunchedEffect(pendingAnchorSave) {
                    val target = pendingAnchorSave ?: return@LaunchedEffect
                    delay(450L)
                    viewModel.saveBookAnchor(
                        bookId = bookId,
                        sectionId = target.first.sectionId,
                        paragraphIndex = target.first.paragraphIndex,
                        charOffset = target.first.charOffset,
                        progressPercent = target.second,
                        contentVersion = book.contentVersion,
                        depth = activeDepth
                    )
                    pendingAnchorSave = null
                }

                DisposableEffect(bookId, book.contentVersion, activeDepth) {
                    onDispose {
                        val target = pendingAnchorSave
                        if (target != null) {
                            viewModel.saveBookAnchor(
                                bookId = bookId,
                                sectionId = target.first.sectionId,
                                paragraphIndex = target.first.paragraphIndex,
                                charOffset = target.first.charOffset,
                                progressPercent = target.second,
                                contentVersion = book.contentVersion,
                                depth = activeDepth
                            )
                        }
                    }
                }

                // Re-resolve page index whenever pagination or explicit jump target changes
                LaunchedEffect(pages, currentAnchor) {
                    if (pages.isNotEmpty()) {
                        val resolvedIdx = BookPaginationEngine.resolvePageIndexForAnchor(pages, currentAnchor)
                            .coerceIn(0, pages.lastIndex)
                        currentPageIndex = resolvedIdx
                    }
                }

                val currentPage = pages.getOrNull(currentPageIndex)
                val progressPercent = if (pages.size <= 1) {
                    if (pages.isEmpty()) 0f else 100f
                } else {
                    ((currentPageIndex.toFloat() / (pages.size - 1).toFloat()) * 100f).coerceIn(0f, 100f)
                }

                fun navigateToPage(newIndex: Int) {
                    if (pages.isEmpty()) return
                    val clamped = newIndex.coerceIn(0, pages.lastIndex)
                    currentPageIndex = clamped
                    val page = pages[clamped]
                    val anchor = BookPaginationEngine.anchorForPage(page)
                    currentAnchor = anchor
                    val pct = if (pages.size <= 1) 100f else ((clamped.toFloat() / (pages.size - 1).toFloat()) * 100f)
                    pendingAnchorSave = anchor to pct
                }

                val currentPageAnchor = remember(currentPage) { BookPaginationEngine.anchorForPage(currentPage) }
                val existingPageBookmark = remember(bookBookmarks, currentPageAnchor) {
                    bookBookmarks.firstOrNull {
                        it.sectionId == currentPageAnchor.sectionId &&
                            it.paragraphIndex == currentPageAnchor.paragraphIndex
                    }
                }

                val textGlowShadow = remember(theme.glowColor, theme.glowIntensity) {
                    if (theme.glowIntensity > 0.01f) {
                        Shadow(
                            color = theme.glowColor.copy(alpha = 0.65f * theme.glowIntensity),
                            offset = Offset.Zero,
                            blurRadius = 10f * theme.glowIntensity
                        )
                    } else null
                }

                if (readerPrefs.verticalScrollMode) {
                    // Optional Vertical Scroll Mode
                    val verticalSections = remember(book, activeDepth) { book.sectionsForDepth(activeDepth) }
                    val listState = rememberLazyListState()

                    LaunchedEffect(currentAnchor.sectionId) {
                        val secIdx = verticalSections.indexOfFirst { it.id == currentAnchor.sectionId }
                        if (secIdx >= 0 && listState.firstVisibleItemIndex != secIdx) {
                            listState.scrollToItem(secIdx)
                        }
                    }

                    LaunchedEffect(listState, verticalSections) {
                        snapshotFlow { listState.firstVisibleItemIndex }
                            .collect { visibleIdx ->
                                val sec = verticalSections.getOrNull(visibleIdx) ?: return@collect
                                val anchor = BookContentAnchor(sec.id, 0, 0)
                                currentAnchor = anchor
                                val pct = if (verticalSections.size <= 1) 100f else {
                                    ((visibleIdx.toFloat() / (verticalSections.size - 1).toFloat()) * 100f).coerceIn(0f, 100f)
                                }
                                pendingAnchorSave = anchor to pct
                            }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(onPageSelection) {
                                detectTapGestures(
                                    onTap = {
                                        sessionTracker.onInteraction(System.currentTimeMillis())
                                        if (onPageSelection != null) {
                                            onPageSelection = null
                                        } else {
                                            showControls = !showControls
                                        }
                                    }
                                )
                            },
                        contentPadding = PaddingValues(
                            horizontal = readerPrefs.horizontalMarginDp.dp,
                            vertical = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(readerPrefs.paragraphSpacingDp.dp)
                    ) {
                        itemsIndexed(verticalSections, key = { _, sec -> sec.id }) { _, sec ->
                            Column(verticalArrangement = Arrangement.spacedBy(readerPrefs.paragraphSpacingDp.dp)) {
                                Text(
                                    text = sec.title,
                                    color = theme.headingColor,
                                    style = TextStyle(
                                        color = theme.headingColor,
                                        fontFamily = ExecutingFonts.SourceSerif4Family,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = (readerPrefs.fontSizeSp + 4f).sp,
                                        lineHeight = ((readerPrefs.fontSizeSp + 4f) * 1.25f).sp,
                                        shadow = textGlowShadow
                                    )
                                )
                                sec.paragraphs.forEachIndexed { pIdx, para ->
                                    val paraHighlights = bookHighlights.filter {
                                        it.isAnchoredValid && it.sectionId == sec.id && it.paragraphIndex == pIdx
                                    }
                                    SelectableReaderText(
                                        text = para,
                                        fullParagraphText = para,
                                        charStartInParagraph = 0,
                                        sectionId = sec.id,
                                        paragraphIndex = pIdx,
                                        highlights = paraHighlights,
                                        activeSelection = onPageSelection,
                                        style = TextStyle(
                                            color = theme.textPrimary,
                                            fontFamily = fontFamily,
                                            fontWeight = fontWeight,
                                            fontSize = readerPrefs.fontSizeSp.sp,
                                            lineHeight = (readerPrefs.fontSizeSp * readerPrefs.lineSpacingMultiplier).sp,
                                            textAlign = textAlign,
                                            shadow = textGlowShadow
                                        ),
                                        theme = theme,
                                        onLongPressWord = { startOff, endOff ->
                                            showControls = false
                                            val overlapHl = paraHighlights.firstOrNull {
                                                startOff < it.endOffset && endOff > it.startOffset
                                            }
                                            onPageSelection = ActivePageSelectionState(
                                                sectionId = sec.id,
                                                paragraphIndex = pIdx,
                                                fullParagraphText = para,
                                                startOffset = startOff,
                                                endOffset = endOff,
                                                existingHighlight = overlapHl
                                            )
                                        },
                                        onTapExistingHighlight = { hl ->
                                            showControls = false
                                            onPageSelection = ActivePageSelectionState(
                                                sectionId = sec.id,
                                                paragraphIndex = pIdx,
                                                fullParagraphText = para,
                                                startOffset = hl.startOffset,
                                                endOffset = hl.endOffset,
                                                existingHighlight = hl
                                            )
                                        },
                                        onDragStartHandle = { newStart ->
                                            onPageSelection = onPageSelection?.copy(startOffset = newStart)
                                        },
                                        onDragEndHandle = { newEnd ->
                                            onPageSelection = onPageSelection?.copy(endOffset = newEnd)
                                        },
                                        onUserInteraction = { sessionTracker.onInteraction(System.currentTimeMillis()) }
                                    )
                                }
                            }
                        }
                        item(key = "end_completion_card") {
                            EndOfBookActionsFooter(
                                book = book,
                                isCompleted = readingState?.isCompleted == true,
                                theme = theme,
                                onToggleComplete = {
                                    viewModel.setBookCompletedExplicit(bookId, !(readingState?.isCompleted == true))
                                },
                                onOpenKnowledgeCard = {
                                    knowledgeCardInitialText = book.takeaways.firstOrNull() ?: book.overview
                                    showKnowledgeCard = true
                                },
                                onOpenBookDetails = { onOpenDetails(bookId) }
                            )
                        }
                    }
                } else {
                    // Horizontal Physical Book Paged Mode
                    BookPageCurlCanvas(
                        currentPageIndex = currentPageIndex,
                        pageCount = pages.size.coerceAtLeast(1),
                        animationMode = readerPrefs.pageAnimation,
                        directionRtl = readerPrefs.directionRtl,
                        reduceMotion = settings.reducedMotion,
                        liteMode = settings.liteMode,
                        selectionActive = onPageSelection != null || selectionTarget != null,
                        theme = theme,
                        onPageChange = { nextIdx ->
                            onPageSelection = null
                            navigateToPage(nextIdx)
                        },
                        onCenterTap = {
                            if (onPageSelection != null) {
                                onPageSelection = null
                            } else {
                                showControls = !showControls
                            }
                        },
                        onUserInteraction = { sessionTracker.onInteraction(System.currentTimeMillis()) },
                        modifier = Modifier.fillMaxSize()
                    ) { pageIdx ->
                        val page = pages.getOrNull(pageIdx)
                        if (page != null) {
                            PhysicalBookPageContent(
                                book = book,
                                page = page,
                                totalPages = pages.size,
                                isLastPage = pageIdx == pages.lastIndex,
                                isCompleted = readingState?.isCompleted == true,
                                highlights = bookHighlights,
                                activeSelection = onPageSelection,
                                theme = theme,
                                textGlowShadow = textGlowShadow,
                                fontFamily = fontFamily,
                                fontWeight = fontWeight,
                                textAlign = textAlign,
                                fontSizeSp = readerPrefs.fontSizeSp,
                                lineSpacingMultiplier = readerPrefs.lineSpacingMultiplier,
                                paragraphSpacingDp = readerPrefs.paragraphSpacingDp,
                                horizontalMarginDp = readerPrefs.horizontalMarginDp,
                                onLongPressSliceWord = { slice, startOff, endOff ->
                                    showControls = false
                                    val sec = book.sections.firstOrNull { it.id == slice.sectionId }
                                    val fullPara = sec?.paragraphs?.getOrNull(slice.paragraphIndex) ?: slice.text
                                    val overlapHl = bookHighlights.firstOrNull {
                                        it.isAnchoredValid &&
                                            it.sectionId == slice.sectionId &&
                                            it.paragraphIndex == slice.paragraphIndex &&
                                            startOff < it.endOffset &&
                                            endOff > it.startOffset
                                    }
                                    onPageSelection = ActivePageSelectionState(
                                        sectionId = slice.sectionId,
                                        paragraphIndex = slice.paragraphIndex,
                                        fullParagraphText = fullPara,
                                        startOffset = startOff,
                                        endOffset = endOff,
                                        existingHighlight = overlapHl
                                    )
                                },
                                onTapHighlight = { slice, hl ->
                                    showControls = false
                                    val sec = book.sections.firstOrNull { it.id == slice.sectionId }
                                    val fullPara = sec?.paragraphs?.getOrNull(slice.paragraphIndex) ?: slice.text
                                    onPageSelection = ActivePageSelectionState(
                                        sectionId = slice.sectionId,
                                        paragraphIndex = slice.paragraphIndex,
                                        fullParagraphText = fullPara,
                                        startOffset = hl.startOffset,
                                        endOffset = hl.endOffset,
                                        existingHighlight = hl
                                    )
                                },
                                onDragSelectionStart = { newStart ->
                                    onPageSelection = onPageSelection?.copy(startOffset = newStart)
                                },
                                onDragSelectionEnd = { newEnd ->
                                    onPageSelection = onPageSelection?.copy(endOffset = newEnd)
                                },
                                onUserInteraction = { sessionTracker.onInteraction(System.currentTimeMillis()) },
                                onMarkCompleted = {
                                    viewModel.setBookCompletedExplicit(bookId, !(readingState?.isCompleted == true))
                                },
                                onOpenKnowledgeCard = {
                                    knowledgeCardInitialText = book.takeaways.firstOrNull() ?: book.overview
                                    showKnowledgeCard = true
                                },
                                onOpenBookDetails = { onOpenDetails(bookId) }
                            )
                        }
                    }
                }

                // Minimal Top Chrome Overlay (only when center-tapped)
                AnimatedVisibility(
                    visible = showControls,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Surface(
                        color = theme.chromeBackground,
                        tonalElevation = 2.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    flushTracker()
                                    onBack()
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back), tint = theme.chromeForeground)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        color = theme.chromeForeground,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${activeDepth.label} • ${progressPercent.roundToInt()}%",
                                        color = theme.textSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                IconButton(onClick = {
                                    if (existingPageBookmark != null) {
                                        viewModel.deleteBookBookmark(existingPageBookmark.id)
                                    } else {
                                        val snippet = currentPage?.slices?.firstOrNull { !it.isSectionHeading }?.text
                                            ?.take(110).orEmpty()
                                        viewModel.saveBookBookmark(
                                            BookBookmarkEntity(
                                                bookId = bookId,
                                                contentVersion = book.contentVersion,
                                                sectionId = currentPageAnchor.sectionId,
                                                paragraphIndex = currentPageAnchor.paragraphIndex,
                                                charOffset = currentPageAnchor.charOffset,
                                                title = currentPage?.sectionTitle ?: book.title,
                                                previewSnippet = snippet
                                            )
                                        )
                                    }
                                }) {
                                    Icon(
                                        imageVector = if (existingPageBookmark != null) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = stringResource(R.string.a11y_bookmark),
                                        tint = if (existingPageBookmark != null) theme.accent else theme.chromeForeground
                                    )
                                }
                                IconButton(onClick = { showTocSheet = true }) {
                                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.a11y_contents_notes), tint = theme.chromeForeground)
                                }
                                TextButton(onClick = { showAaSheet = true }) {
                                    Text(stringResource(R.string.ui_aa),
                                        color = theme.chromeForeground,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showMoreMenu = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.a11y_more), tint = theme.chromeForeground)
                                    }
                                    DropdownMenu(
                                        expanded = showMoreMenu,
                                        onDismissRequest = { showMoreMenu = false }
                                    ) {
                                        ReadingDepth.entries.forEach { d ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        if (d == activeDepth) "✓ ${d.label}" else d.label,
                                                        fontWeight = if (d == activeDepth) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    showMoreMenu = false
                                                    viewModel.setBookReadingDepth(bookId, d)
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ui_apply_a_lesson)) },
                                            onClick = {
                                                showMoreMenu = false
                                                val firstSpec = book.applyActions.firstOrNull()
                                                scope.launch {
                                                    val key = firstSpec?.lessonKey ?: "${bookId}_${currentPageAnchor.sectionId}"
                                                    val dup = viewModel.findAppliedLesson(bookId, key)
                                                    applyDraft = ApplyDraftTarget(
                                                        lessonKey = key,
                                                        actionType = firstSpec?.actionType ?: BookApplyActionType.HABIT,
                                                        title = firstSpec?.suggestedName ?: book.title,
                                                        notes = firstSpec?.lessonSummary ?: currentPage?.slices?.firstOrNull { !it.isSectionHeading }?.text.orEmpty(),
                                                        minutes = firstSpec?.suggestedMinutes ?: 10,
                                                        targetValue = firstSpec?.targetValue ?: 1.0,
                                                        unit = firstSpec?.unit ?: "",
                                                        scheduleHint = firstSpec?.scheduleHint ?: "Daily",
                                                        existingDuplicate = dup
                                                    )
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.a11y_share_knowledge_card)) },
                                            onClick = {
                                                showMoreMenu = false
                                                knowledgeCardInitialText = book.takeaways.firstOrNull() ?: book.overview
                                                showKnowledgeCard = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (readingState?.isCompleted == true) "Mark In Progress"
                                                    else "Mark Completed"
                                                )
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                viewModel.setBookCompletedExplicit(bookId, !(readingState?.isCompleted == true))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ui_book_details_7_day_plan)) },
                                            onClick = {
                                                showMoreMenu = false
                                                onOpenDetails(bookId)
                                            }
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = theme.divider)
                        }
                    }
                }

                // Minimal Bottom Scrubber Overlay (only when center-tapped and not vertical scroll)
                AnimatedVisibility(
                    visible = showControls && !readerPrefs.verticalScrollMode && pages.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        color = theme.chromeBackground,
                        tonalElevation = 2.dp,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = currentPage?.sectionTitle.orEmpty(),
                                    color = theme.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Page ${currentPageIndex + 1} / ${pages.size}",
                                    color = theme.chromeForeground,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (pages.size > 1) {
                                Slider(
                                    value = currentPageIndex.toFloat(),
                                    onValueChange = { v -> navigateToPage(v.roundToInt()) },
                                    valueRange = 0f..(pages.lastIndex.toFloat()),
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.accent,
                                        activeTrackColor = theme.accent
                                    )
                                )
                            }
                        }
                    }
                }

                // Floating On-Page Selection Pill Bar (Copy / Highlight / Note / Lookup / Apply / Share)
                AnimatedVisibility(
                    visible = onPageSelection != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    onPageSelection?.let { sel ->
                        FloatingSelectionActionBar(
                            selection = sel,
                            theme = theme,
                            onQuickHighlight = { colorOpt ->
                                val excerpt = sel.selectedExcerpt.ifBlank { sel.fullParagraphText }
                                val entity = (sel.existingHighlight ?: BookHighlightEntity(
                                    bookId = bookId,
                                    contentVersion = book.contentVersion,
                                    sectionId = sel.sectionId,
                                    paragraphIndex = sel.paragraphIndex,
                                    startOffset = sel.startOffset,
                                    endOffset = sel.endOffset,
                                    selectedText = excerpt
                                )).copy(
                                    startOffset = sel.startOffset,
                                    endOffset = sel.endOffset,
                                    selectedText = excerpt,
                                    colorKey = colorOpt.name,
                                    isAnchoredValid = true,
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                                viewModel.saveBookHighlight(entity)
                                onPageSelection = null
                            },
                            onOpenFullSheet = {
                                selectionTarget = ActiveSelectionTarget(
                                    sectionId = sel.sectionId,
                                    paragraphIndex = sel.paragraphIndex,
                                    fullParagraphText = sel.fullParagraphText,
                                    initialStart = sel.startOffset,
                                    initialEnd = sel.endOffset,
                                    existingHighlight = sel.existingHighlight
                                )
                                onPageSelection = null
                            },
                            onCopy = { excerpt ->
                                clipboard.setText(AnnotatedString(excerpt))
                                Toast.makeText(context, "Copied passage", Toast.LENGTH_SHORT).show()
                                onPageSelection = null
                            },
                            onLookup = { excerpt -> launchSystemLookup(excerpt) },
                            onApplyLesson = { excerpt ->
                                val key = "${bookId}_${sel.sectionId}_${sel.paragraphIndex}"
                                onPageSelection = null
                                scope.launch {
                                    val dup = viewModel.findAppliedLesson(bookId, key)
                                    applyDraft = ApplyDraftTarget(
                                        lessonKey = key,
                                        actionType = BookApplyActionType.HABIT,
                                        title = excerpt.take(56).trimEnd('.', ',', ';'),
                                        notes = excerpt,
                                        minutes = 10,
                                        targetValue = 1.0,
                                        unit = "",
                                        scheduleHint = "Daily",
                                        existingDuplicate = dup
                                    )
                                }
                            },
                            onShare = { excerpt -> launchShareExcerpt(excerpt) },
                            onDeleteExisting = { hlId ->
                                viewModel.deleteBookHighlight(hlId)
                                onPageSelection = null
                            },
                            onDismiss = { onPageSelection = null }
                        )
                    }
                }
            }
        }
    }

    // Sheets
    if (showAaSheet) {
        ReaderAaSettingsSheet(
            prefs = readerPrefs,
            reduceMotion = settings.reducedMotion,
            liteMode = settings.liteMode,
            onUpdatePrefs = { transform -> viewModel.updateReaderPreferences(transform) },
            onDismiss = { showAaSheet = false }
        )
    }

    if (showTocSheet) {
        val visibleSections = remember(book, activeDepth) { book.sectionsForDepth(activeDepth) }
        ReaderTocAndNotesSheet(
            sections = visibleSections,
            currentSectionId = currentAnchor.sectionId,
            bookmarks = bookBookmarks,
            highlights = bookHighlights,
            onSelectSection = { secId ->
                currentAnchor = BookContentAnchor(secId, 0, 0)
                showTocSheet = false
            },
            onSelectBookmark = { bm ->
                currentAnchor = BookContentAnchor(bm.sectionId, bm.paragraphIndex, bm.charOffset)
                showTocSheet = false
            },
            onDeleteBookmark = { id -> viewModel.deleteBookBookmark(id) },
            onSelectHighlight = { hl ->
                currentAnchor = BookContentAnchor(hl.sectionId, hl.paragraphIndex, hl.startOffset)
                showTocSheet = false
            },
            onDeleteHighlight = { id -> viewModel.deleteBookHighlight(id) },
            onDismiss = { showTocSheet = false }
        )
    }

    selectionTarget?.let { sel ->
        TextSelectionActionSheet(
            paragraphText = sel.fullParagraphText,
            initialStartOffset = sel.initialStart,
            initialEndOffset = sel.initialEnd,
            existingHighlight = sel.existingHighlight,
            canShareExcerpt = true,
            onSaveHighlight = { startOff, endOff, excerpt, color, note ->
                val entity = (sel.existingHighlight ?: BookHighlightEntity(
                    bookId = bookId,
                    contentVersion = book.contentVersion,
                    sectionId = sel.sectionId,
                    paragraphIndex = sel.paragraphIndex,
                    startOffset = startOff,
                    endOffset = endOff,
                    selectedText = excerpt
                )).copy(
                    startOffset = startOff,
                    endOffset = endOff,
                    selectedText = excerpt,
                    note = note,
                    colorKey = color.name,
                    isAnchoredValid = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
                viewModel.saveBookHighlight(entity)
            },
            onDeleteHighlight = { id -> viewModel.deleteBookHighlight(id) },
            onCopy = { excerpt ->
                clipboard.setText(AnnotatedString(excerpt))
                Toast.makeText(context, "Copied passage", Toast.LENGTH_SHORT).show()
            },
            onShareExcerpt = { excerpt -> launchShareExcerpt(excerpt) },
            onApplyLesson = { excerpt ->
                val key = "${bookId}_${sel.sectionId}_${sel.paragraphIndex}"
                selectionTarget = null
                scope.launch {
                    val dup = viewModel.findAppliedLesson(bookId, key)
                    applyDraft = ApplyDraftTarget(
                        lessonKey = key,
                        actionType = BookApplyActionType.HABIT,
                        title = excerpt.take(56).trimEnd('.', ',', ';'),
                        notes = excerpt,
                        minutes = 10,
                        targetValue = 1.0,
                        unit = "",
                        scheduleHint = "Daily",
                        existingDuplicate = dup
                    )
                }
            },
            onSystemLookup = { excerpt -> launchSystemLookup(excerpt) },
            onDismiss = { selectionTarget = null }
        )
    }

    applyDraft?.let { draft ->
        ApplyLessonSheet(
            bookTitle = book.title,
            lessonKey = draft.lessonKey,
            initialType = draft.actionType,
            initialTitle = draft.title,
            initialNotes = draft.notes,
            initialMinutes = draft.minutes,
            initialTargetValue = draft.targetValue,
            initialUnit = draft.unit,
            initialScheduleHint = draft.scheduleHint,
            existingDuplicate = draft.existingDuplicate,
            onConfirm = { actionType, title, notes, minutes, targetVal, unit, sched, allowDup ->
                scope.launch {
                    val res = viewModel.applyBookLesson(
                        bookId = bookId,
                        bookTitle = book.title,
                        lessonKey = draft.lessonKey,
                        actionType = actionType,
                        title = title,
                        notes = notes,
                        category = book.category.label,
                        emoji = "📖",
                        suggestedMinutes = minutes,
                        targetValue = targetVal,
                        unit = unit,
                        scheduleLabel = sched,
                        allowDuplicate = allowDup
                    )
                    if (res.isSuccess) {
                        applyDraft = null
                    }
                }
            },
            onDismiss = { applyDraft = null }
        )
    }

    if (showKnowledgeCard) {
        val firstNote = bookHighlights.firstOrNull { it.note.isNotBlank() }?.note.orEmpty()
        KnowledgeCardSheet(
            initialData = KnowledgeCardData(
                kind = if (readingState?.isCompleted == true) KnowledgeCardKind.COMPLETED_SUMMARY else KnowledgeCardKind.TAKEAWAY,
                bookTitle = book.title,
                bookAuthor = book.author,
                categoryLabel = book.category.label,
                primaryText = knowledgeCardInitialText,
                personalReflectionText = firstNote,
                includePersonalReflection = false,
                readerTheme = readerPrefs.themeId,
                readingMinutes = ((readingState?.totalReadingSeconds ?: 0L) / 60L).toInt(),
                progressPercent = (readingState?.progressPercent ?: 0f).roundToInt()
            ),
            availableTakeaways = book.takeaways,
            onDismiss = { showKnowledgeCard = false }
        )
    }
}

@Composable
private fun PhysicalBookPageContent(
    book: BookContent,
    page: BookPage,
    totalPages: Int,
    isLastPage: Boolean,
    isCompleted: Boolean,
    highlights: List<BookHighlightEntity>,
    activeSelection: ActivePageSelectionState?,
    theme: ResolvedReaderTheme,
    textGlowShadow: Shadow?,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontWeight: FontWeight,
    textAlign: androidx.compose.ui.text.style.TextAlign,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    paragraphSpacingDp: Float,
    horizontalMarginDp: Float,
    onLongPressSliceWord: (BookPageSlice, Int, Int) -> Unit,
    onTapHighlight: (BookPageSlice, BookHighlightEntity) -> Unit,
    onDragSelectionStart: (Int) -> Unit,
    onDragSelectionEnd: (Int) -> Unit,
    onUserInteraction: () -> Unit,
    onMarkCompleted: () -> Unit,
    onOpenKnowledgeCard: () -> Unit,
    onOpenBookDetails: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMarginDp.dp, vertical = 14.dp)
    ) {
        // Restrained running header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = page.sectionTitle,
                color = theme.textSecondary.copy(alpha = 0.72f),
                fontFamily = ExecutingFonts.InterFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Main paper body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(paragraphSpacingDp.dp)
        ) {
            page.slices.forEach { slice ->
                if (slice.isSectionHeading) {
                    Text(
                        text = slice.text,
                        style = TextStyle(
                            color = theme.headingColor,
                            fontFamily = ExecutingFonts.SourceSerif4Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = (fontSizeSp + 3.5f).sp,
                            lineHeight = ((fontSizeSp + 3.5f) * 1.25f).sp,
                            shadow = textGlowShadow
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                } else {
                    val sec = book.sections.firstOrNull { it.id == slice.sectionId }
                    val fullPara = sec?.paragraphs?.getOrNull(slice.paragraphIndex) ?: slice.text
                    val sliceHighlights = highlights.filter {
                        it.isAnchoredValid &&
                            it.sectionId == slice.sectionId &&
                            it.paragraphIndex == slice.paragraphIndex
                    }
                    SelectableReaderText(
                        text = slice.text,
                        fullParagraphText = fullPara,
                        charStartInParagraph = slice.charStart,
                        sectionId = slice.sectionId,
                        paragraphIndex = slice.paragraphIndex,
                        highlights = sliceHighlights,
                        activeSelection = activeSelection,
                        style = TextStyle(
                            color = theme.textPrimary,
                            fontFamily = fontFamily,
                            fontWeight = fontWeight,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                            textAlign = textAlign,
                            shadow = textGlowShadow
                        ),
                        theme = theme,
                        onLongPressWord = { startOff, endOff -> onLongPressSliceWord(slice, startOff, endOff) },
                        onTapExistingHighlight = { hl -> onTapHighlight(slice, hl) },
                        onDragStartHandle = onDragSelectionStart,
                        onDragEndHandle = onDragSelectionEnd,
                        onUserInteraction = onUserInteraction
                    )
                }
            }

            if (isLastPage) {
                Spacer(Modifier.height(8.dp))
                EndOfBookActionsFooter(
                    book = book,
                    isCompleted = isCompleted,
                    theme = theme,
                    onToggleComplete = onMarkCompleted,
                    onOpenKnowledgeCard = onOpenKnowledgeCard,
                    onOpenBookDetails = onOpenBookDetails
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Restrained running footer: page number + delicate progress bar
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = book.title,
                    color = theme.textSecondary.copy(alpha = 0.65f),
                    fontFamily = ExecutingFonts.InterFamily,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${page.pageIndex + 1} / ${totalPages.coerceAtLeast(1)}",
                    color = theme.textSecondary,
                    fontFamily = ExecutingFonts.InterFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            LinearProgressIndicator(
                progress = {
                    if (totalPages <= 1) 1f else ((page.pageIndex + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
                },
                color = theme.accent.copy(alpha = 0.78f),
                trackColor = theme.divider,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }
    }
}

@Composable
private fun EndOfBookActionsFooter(
    book: BookContent,
    isCompleted: Boolean,
    theme: ResolvedReaderTheme,
    onToggleComplete: () -> Unit,
    onOpenKnowledgeCard: () -> Unit,
    onOpenBookDetails: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.pageBackside.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isCompleted) "Completed: ${book.title}" else "End of Reading Selection",
                color = theme.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(stringResource(R.string.ui_turn_your_insights_into_action_or_mark_this_book_complete),
                color = theme.textSecondary,
                fontSize = 12.5.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onToggleComplete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCompleted) "Completed ✓" else "Mark Completed", fontSize = 12.sp)
                }
                TextButton(onClick = onOpenKnowledgeCard) {
                    Text(stringResource(R.string.ui_knowledge_card), color = theme.accent, fontSize = 12.sp)
                }
            }
            TextButton(onClick = onOpenBookDetails) {
                Text(stringResource(R.string.ui_open_7_day_plan_applied_actions), color = theme.accent, fontSize = 12.sp)
            }
        }
    }
}



package `in`.evorez.executing.ui.screens.library

import androidx.compose.ui.res.stringResource
import `in`.evorez.executing.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.model.HighlightColorOption
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure word-boundary & partial-sentence selection helpers used by on-page reader hit-testing
 * and unit-tested directly without requiring Android UI inflation.
 */
object BookTextSelectionUtils {

    private val WORD_REGEX = Regex("\\S+")

    fun wordSpans(paragraph: String): List<IntRange> =
        WORD_REGEX.findAll(paragraph).map { it.range }.toList()

    /**
     * Resolves the exact word [start, endExclusive) containing or nearest to [charOffset].
     */
    fun wordBoundsAtOffset(paragraph: String, charOffset: Int): Pair<Int, Int> {
        if (paragraph.isEmpty()) return 0 to 0
        val clamped = charOffset.coerceIn(0, paragraph.lastIndex)
        val spans = wordSpans(paragraph)
        if (spans.isEmpty()) return 0 to paragraph.length
        val exact = spans.firstOrNull { clamped in it }
        if (exact != null) return exact.first to (exact.last + 1)
        val nearest = spans.minByOrNull { span ->
            when {
                clamped < span.first -> span.first - clamped
                clamped > span.last -> clamped - span.last
                else -> 0
            }
        } ?: return 0 to paragraph.length
        return nearest.first to (nearest.last + 1)
    }

    /**
     * Snaps a dragged start handle position cleanly to the beginning of the word under [charOffset],
     * clamped strictly below [currentEndOffset].
     */
    fun snapStartOffsetToWord(paragraph: String, charOffset: Int, currentEndOffset: Int): Int {
        if (paragraph.isEmpty()) return 0
        val (wordStart, _) = wordBoundsAtOffset(paragraph, charOffset)
        val safeMax = (currentEndOffset - 1).coerceAtLeast(0)
        return wordStart.coerceIn(0, safeMax)
    }

    /**
     * Snaps a dragged end handle position cleanly to the end (exclusive) of the word under [charOffset],
     * clamped strictly above [currentStartOffset].
     */
    fun snapEndOffsetToWord(paragraph: String, charOffset: Int, currentStartOffset: Int): Int {
        if (paragraph.isEmpty()) return 0
        val (_, wordEnd) = wordBoundsAtOffset(paragraph, (charOffset - 1).coerceAtLeast(0))
        val safeMin = (currentStartOffset + 1).coerceAtMost(paragraph.length)
        return wordEnd.coerceIn(safeMin, paragraph.length)
    }

    fun extractExcerpt(paragraph: String, startOffset: Int, endOffset: Int): String {
        if (paragraph.isEmpty()) return ""
        val s = startOffset.coerceIn(0, paragraph.length)
        val e = endOffset.coerceIn(s, paragraph.length)
        return paragraph.substring(s, e).trim()
    }

    fun countSelectedWords(excerpt: String): Int =
        WORD_REGEX.findAll(excerpt).count()
}

data class ActivePageSelectionState(
    val sectionId: String,
    val paragraphIndex: Int,
    val fullParagraphText: String,
    val startOffset: Int,
    val endOffset: Int,
    val existingHighlight: BookHighlightEntity?
) {
    val selectedExcerpt: String
        get() = BookTextSelectionUtils.extractExcerpt(fullParagraphText, startOffset, endOffset)
}

@Composable
fun SelectableReaderText(
    text: String,
    fullParagraphText: String,
    charStartInParagraph: Int,
    sectionId: String,
    paragraphIndex: Int,
    highlights: List<BookHighlightEntity>,
    activeSelection: ActivePageSelectionState?,
    style: TextStyle,
    theme: ResolvedReaderTheme,
    onLongPressWord: (startOffset: Int, endOffset: Int) -> Unit,
    onTapExistingHighlight: (BookHighlightEntity) -> Unit,
    onDragStartHandle: (newStartOffset: Int) -> Unit,
    onDragEndHandle: (newEndOffset: Int) -> Unit,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text, style) { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current

    val isSelectedParagraph = activeSelection != null &&
        activeSelection.sectionId == sectionId &&
        activeSelection.paragraphIndex == paragraphIndex

    val sliceEndInParagraph = charStartInParagraph + text.length
    val selRelStart = if (isSelectedParagraph) {
        (activeSelection!!.startOffset - charStartInParagraph).coerceIn(0, text.length)
    } else 0
    val selRelEnd = if (isSelectedParagraph) {
        (activeSelection!!.endOffset - charStartInParagraph).coerceIn(selRelStart, text.length)
    } else 0
    val hasVisibleSelection = isSelectedParagraph && selRelEnd > selRelStart

    val annotated = remember(text, highlights, theme.isDark, theme.customHighlightColor, selRelStart, selRelEnd, hasVisibleSelection) {
        buildAnnotatedString {
            append(text)
            highlights.forEach { hl ->
                val relStart = (hl.startOffset - charStartInParagraph).coerceIn(0, text.length)
                val relEnd = (hl.endOffset - charStartInParagraph).coerceIn(relStart, text.length)
                if (relEnd > relStart) {
                    val fill = BookReaderThemeResolver.highlightFillColor(
                        HighlightColorOption.fromKey(hl.colorKey),
                        theme
                    )
                    addStyle(SpanStyle(background = fill), relStart, relEnd)
                }
            }
            if (hasVisibleSelection) {
                addStyle(
                    SpanStyle(
                        background = theme.accent.copy(alpha = if (theme.isDark) 0.42f else 0.28f)
                    ),
                    selRelStart,
                    selRelEnd
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Text(
            text = annotated,
            style = style,
            onTextLayout = { layoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(text, charStartInParagraph, highlights) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        val timeout = viewConfiguration.longPressTimeoutMillis
                        var movedPastSlop = false
                        var releasedUp: Offset? = null
                        var upChangeId: androidx.compose.ui.input.pointer.PointerId? = null

                        val result = withTimeoutOrNull(timeout) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    releasedUp = change.position
                                    upChangeId = change.id
                                    break
                                }
                                if (abs(change.position.x - down.position.x) > slop ||
                                    abs(change.position.y - down.position.y) > slop
                                ) {
                                    movedPastSlop = true
                                    break
                                }
                            }
                        }

                        if (result == null && !movedPastSlop) {
                            // Long press -> snap cleanly to exact touched word via TextLayoutResult
                            onUserInteraction()
                            val lr = layoutResult
                            val relChar = lr?.getOffsetForPosition(down.position)?.coerceIn(0, (text.length - 1).coerceAtLeast(0)) ?: 0
                            val absChar = charStartInParagraph + relChar
                            val (wStart, wEnd) = BookTextSelectionUtils.wordBoundsAtOffset(fullParagraphText, absChar)
                            onLongPressWord(wStart, wEnd)
                            // Consume any remaining pointer up so parent doesn't treat release as tap
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                ch.consume()
                                if (!ch.pressed) break
                            }
                        } else if (releasedUp != null && !movedPastSlop && highlights.isNotEmpty()) {
                            // Check if user tapped directly on an existing highlight
                            val lr = layoutResult
                            if (lr != null) {
                                val relChar = lr.getOffsetForPosition(releasedUp!!)
                                val absChar = charStartInParagraph + relChar
                                val tappedHl = highlights.firstOrNull {
                                    absChar in it.startOffset until it.endOffset
                                }
                                if (tappedHl != null) {
                                    onUserInteraction()
                                    onTapExistingHighlight(tappedHl)
                                }
                            }
                        }
                    }
                }
        )

        // Interactive draggable Start & End selection handles directly on the page
        val lr = layoutResult
        if (hasVisibleSelection && lr != null && text.isNotEmpty()) {
            val handleRadiusPx = with(density) { 10.dp.toPx() }
            val startIdx = selRelStart.coerceIn(0, text.lastIndex)
            val endIdx = (selRelEnd - 1).coerceIn(startIdx, text.lastIndex)
            val startBox = lr.getBoundingBox(startIdx)
            val endBox = lr.getBoundingBox(endIdx)

            // Start handle (positioned just below start character bottom-left)
            var dragStartOrigin by remember(startIdx, selRelStart) { mutableStateOf(Offset.Zero) }
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (startBox.left - handleRadiusPx * 1.6f).roundToInt(),
                            y = (startBox.bottom - 2f).roundToInt()
                        )
                    }
                    .size(34.dp)
                    .pointerInput(text, charStartInParagraph, activeSelection?.endOffset) {
                        var currentPos = Offset(startBox.left, (startBox.top + startBox.bottom) * 0.5f)
                        detectDragGestures(
                            onDragStart = {
                                onUserInteraction()
                                currentPos = Offset(startBox.left, (startBox.top + startBox.bottom) * 0.5f)
                                dragStartOrigin = currentPos
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentPos += dragAmount
                                val relChar = lr.getOffsetForPosition(
                                    Offset(
                                        currentPos.x.coerceIn(0f, lr.size.width.toFloat()),
                                        currentPos.y.coerceIn(0f, lr.size.height.toFloat())
                                    )
                                )
                                val absChar = charStartInParagraph + relChar
                                val snapped = BookTextSelectionUtils.snapStartOffsetToWord(
                                    paragraph = fullParagraphText,
                                    charOffset = absChar,
                                    currentEndOffset = activeSelection?.endOffset ?: sliceEndInParagraph
                                )
                                onDragStartHandle(snapped)
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            // End handle (positioned just below end character bottom-right)
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (endBox.right - handleRadiusPx * 1.6f).roundToInt(),
                            y = (endBox.bottom - 2f).roundToInt()
                        )
                    }
                    .size(34.dp)
                    .pointerInput(text, charStartInParagraph, activeSelection?.startOffset) {
                        var currentPos = Offset(endBox.right, (endBox.top + endBox.bottom) * 0.5f)
                        detectDragGestures(
                            onDragStart = {
                                onUserInteraction()
                                currentPos = Offset(endBox.right, (endBox.top + endBox.bottom) * 0.5f)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                currentPos += dragAmount
                                val relChar = lr.getOffsetForPosition(
                                    Offset(
                                        currentPos.x.coerceIn(0f, lr.size.width.toFloat()),
                                        currentPos.y.coerceIn(0f, lr.size.height.toFloat())
                                    )
                                )
                                val absChar = charStartInParagraph + relChar + 1
                                val snapped = BookTextSelectionUtils.snapEndOffsetToWord(
                                    paragraph = fullParagraphText,
                                    charOffset = absChar,
                                    currentStartOffset = activeSelection?.startOffset ?: charStartInParagraph
                                )
                                onDragEndHandle(snapped)
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
fun FloatingSelectionActionBar(
    selection: ActivePageSelectionState,
    theme: ResolvedReaderTheme,
    onQuickHighlight: (HighlightColorOption) -> Unit,
    onOpenFullSheet: () -> Unit,
    onCopy: (String) -> Unit,
    onLookup: (String) -> Unit,
    onApplyLesson: (String) -> Unit,
    onShare: (String) -> Unit,
    onDeleteExisting: ((Long) -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val excerpt = selection.selectedExcerpt.ifBlank { selection.fullParagraphText }
    val wordCount = BookTextSelectionUtils.countSelectedWords(excerpt)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = theme.chromeBackground,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$wordCount ${if (wordCount == 1) "word" else "words"} • \"$excerpt\"",
                    color = theme.chromeForeground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.a11y_clear_selection), tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                }
            }

            // 5 instant highlight dots + Fine-tune / Note button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HighlightColorOption.entries.forEach { colorOpt ->
                    val isCurrent = selection.existingHighlight?.colorKey.equals(colorOpt.name, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(colorOpt.dotHex))
                            .border(
                                width = if (isCurrent) 2.5.dp else 1.dp,
                                color = if (isCurrent) theme.chromeForeground else Color.Gray.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                            .clickable { onQuickHighlight(colorOpt) }
                    )
                }
                Spacer(Modifier.weight(1f))
                if (selection.existingHighlight != null && onDeleteExisting != null) {
                    IconButton(
                        onClick = { onDeleteExisting(selection.existingHighlight.id) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.a11y_remove_highlight), tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                    }
                }
                TextButton(onClick = onOpenFullSheet) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = theme.accent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_adjust_note), color = theme.accent, fontSize = 11.5.sp)
                }
            }

            // Compact horizontal action row: Copy, Note, Lookup, Apply, Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionChipButton("Copy", Icons.Filled.ContentCopy, theme) { onCopy(excerpt) }
                SelectionChipButton("Note", Icons.Filled.EditNote, theme) { onOpenFullSheet() }
                SelectionChipButton("Lookup", Icons.Filled.Search, theme) { onLookup(excerpt) }
                SelectionChipButton("Apply Lesson", null, theme) { onApplyLesson(excerpt) }
                SelectionChipButton("Share", Icons.Filled.Share, theme) { onShare(excerpt) }
            }
        }
    }
}

@Composable
private fun SelectionChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    theme: ResolvedReaderTheme,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = theme.pageBackside,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = theme.chromeForeground, modifier = Modifier.size(14.dp))
            }
            Text(label, color = theme.chromeForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

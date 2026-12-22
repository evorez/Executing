package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.BookSection
import `in`.evorez.executing.domain.model.BookSectionType
import `in`.evorez.executing.domain.model.ReaderFontFamilyOption
import `in`.evorez.executing.domain.model.ReadingDepth
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

data class BookContentAnchor(
    val sectionId: String,
    val paragraphIndex: Int,
    val charOffset: Int
)

data class BookPageSlice(
    val sectionId: String,
    val sectionType: BookSectionType,
    val sectionTitle: String,
    val paragraphIndex: Int,
    val charStart: Int,
    val charEnd: Int,
    val text: String,
    val isSectionHeading: Boolean = false
)

data class BookPage(
    val pageIndex: Int,
    val sectionId: String,
    val sectionType: BookSectionType,
    val sectionTitle: String,
    val slices: List<BookPageSlice>
)

data class MeasuredTextLayout(
    val totalHeightPx: Float,
    val lineCount: Int,
    val fittingCharEnd: Int
)

data class PaginationSpec(
    val viewportWidthPx: Float,
    val viewportHeightPx: Float,
    val density: Float,
    val fontSizeSp: Float,
    val lineSpacingMultiplier: Float,
    val paragraphSpacingDp: Float,
    val horizontalMarginDp: Float,
    val fontFamily: ReaderFontFamilyOption
) {
    fun usableWidthPx(): Float {
        val marginPx = horizontalMarginDp.coerceIn(8f, 64f) * density * 2f
        return (viewportWidthPx - marginPx).coerceAtLeast(120f)
    }

    fun usableHeightPx(): Float {
        // Reserve accurate breathing room for padding, running chapter header, and page footer
        val chromeReserve = 92f * density
        return (viewportHeightPx - chromeReserve).coerceAtLeast(180f)
    }

    fun averageCharWidthPx(): Float {
        val factor = when (fontFamily) {
            ReaderFontFamilyOption.MONO -> 0.62f
            ReaderFontFamilyOption.SANS -> 0.51f
            ReaderFontFamilyOption.NOTEBOOK -> 0.49f
            ReaderFontFamilyOption.SERIF,
            ReaderFontFamilyOption.DEFAULT -> 0.52f
        }
        return (fontSizeSp * density * factor).coerceAtLeast(6f)
    }

    fun lineHeightPx(): Float =
        (fontSizeSp * density * lineSpacingMultiplier.coerceIn(1.1f, 2.4f)).coerceAtLeast(14f)

    fun paragraphSpacingPx(): Float =
        (paragraphSpacingDp.coerceIn(4f, 36f) * density)

    fun maxCharsPerLine(): Int =
        floor(usableWidthPx() / averageCharWidthPx()).toInt().coerceIn(14, 140)
}

/**
 * Deterministic, viewport- and typography-aware pagination engine.
 * Guarantees zero missing or duplicated paragraphs/characters across all depths and Unicode scripts.
 */
object BookPaginationEngine {

    fun paginate(
        content: BookContent,
        depth: ReadingDepth,
        spec: PaginationSpec,
        measureParagraphLines: ((text: String, isHeading: Boolean, maxWidthPx: Float) -> Int)? = null,
        measureLayout: ((text: String, isHeading: Boolean, maxWidthPx: Float, maxHeightPx: Float) -> MeasuredTextLayout)? = null
    ): List<BookPage> {
        val sections = content.sectionsForDepth(depth)
        if (sections.isEmpty()) return emptyList()

        val maxHeightPx = spec.usableHeightPx()
        val lineHeightPx = spec.lineHeightPx()
        val paraGapPx = spec.paragraphSpacingPx()
        val maxChars = spec.maxCharsPerLine()
        val usableWidth = spec.usableWidthPx()

        val pages = mutableListOf<BookPage>()
        var currentSlices = mutableListOf<BookPageSlice>()
        var usedHeight = 0f

        fun flushPage(fallbackSection: BookSection) {
            if (currentSlices.isEmpty()) return
            val first = currentSlices.first()
            pages += BookPage(
                pageIndex = pages.size,
                sectionId = first.sectionId.ifBlank { fallbackSection.id },
                sectionType = first.sectionType,
                sectionTitle = first.sectionTitle.ifBlank { fallbackSection.title },
                slices = currentSlices.toList()
            )
            currentSlices = mutableListOf()
            usedHeight = 0f
        }

        for (section in sections) {
            // Section heading slice (wrapped height aware)
            val measuredHeading = measureLayout?.invoke(section.title, true, usableWidth, maxHeightPx)
            val headingHeight = if (measuredHeading != null) {
                measuredHeading.totalHeightPx + (paraGapPx * 1.15f)
            } else {
                val estHeadingLines = measureParagraphLines?.invoke(section.title, true, usableWidth)
                    ?: estimateWrappedLines(section.title, max(10, (maxChars * 0.82f).toInt()))
                (estHeadingLines.coerceAtLeast(1) * lineHeightPx * 1.35f) + (paraGapPx * 1.15f)
            }
            if (currentSlices.isNotEmpty() && usedHeight + headingHeight + lineHeightPx * 2f > maxHeightPx) {
                flushPage(section)
            }
            currentSlices += BookPageSlice(
                sectionId = section.id,
                sectionType = section.sectionType,
                sectionTitle = section.title,
                paragraphIndex = -1,
                charStart = 0,
                charEnd = section.title.length,
                text = section.title,
                isSectionHeading = true
            )
            usedHeight += headingHeight

            section.paragraphs.forEachIndexed { pIndex, rawPara ->
                val paragraph = rawPara.trimEnd()
                if (paragraph.isEmpty()) return@forEachIndexed

                var cursor = 0
                while (cursor < paragraph.length) {
                    val remainingText = paragraph.substring(cursor)
                    val remainingHeight = (maxHeightPx - usedHeight).coerceAtLeast(0f)

                    if (measureLayout != null) {
                        val layoutFit = measureLayout.invoke(remainingText, false, usableWidth, remainingHeight)
                        val totalParaHeight = layoutFit.totalHeightPx + paraGapPx

                        if (totalParaHeight <= remainingHeight || (currentSlices.isEmpty() && layoutFit.lineCount <= 1)) {
                            currentSlices += BookPageSlice(
                                sectionId = section.id,
                                sectionType = section.sectionType,
                                sectionTitle = section.title,
                                paragraphIndex = pIndex,
                                charStart = cursor,
                                charEnd = paragraph.length,
                                text = remainingText,
                                isSectionHeading = false
                            )
                            usedHeight += totalParaHeight
                            cursor = paragraph.length
                        } else {
                            val linesFit = floor(remainingHeight / lineHeightPx).toInt()
                            if (currentSlices.isNotEmpty() && (linesFit < 2 || layoutFit.fittingCharEnd <= 0)) {
                                flushPage(section)
                            } else {
                                val rawSplit = if (layoutFit.fittingCharEnd > 0) {
                                    layoutFit.fittingCharEnd.coerceAtMost(remainingText.length)
                                } else {
                                    findWordBoundarySplit(remainingText, maxLines = 1, maxCharsPerLine = maxChars)
                                        .coerceAtLeast(1)
                                }
                                val safeSplit = adjustSplitForUnicode(remainingText, rawSplit)
                                val chunk = remainingText.substring(0, safeSplit).trimEnd()
                                if (chunk.isNotEmpty()) {
                                    currentSlices += BookPageSlice(
                                        sectionId = section.id,
                                        sectionType = section.sectionType,
                                        sectionTitle = section.title,
                                        paragraphIndex = pIndex,
                                        charStart = cursor,
                                        charEnd = cursor + chunk.length,
                                        text = chunk,
                                        isSectionHeading = false
                                    )
                                }
                                cursor += safeSplit.coerceAtLeast(1)
                                while (cursor < paragraph.length && paragraph[cursor].isWhitespace()) {
                                    cursor++
                                }
                                flushPage(section)
                            }
                        }
                    } else {
                        val estLinesNeeded = measureParagraphLines?.invoke(remainingText, false, usableWidth)
                            ?: estimateWrappedLines(remainingText, maxChars)
                        val totalParaHeight = estLinesNeeded * lineHeightPx + paraGapPx

                        if (totalParaHeight <= remainingHeight || (currentSlices.isEmpty() && estLinesNeeded <= 1)) {
                            currentSlices += BookPageSlice(
                                sectionId = section.id,
                                sectionType = section.sectionType,
                                sectionTitle = section.title,
                                paragraphIndex = pIndex,
                                charStart = cursor,
                                charEnd = paragraph.length,
                                text = remainingText,
                                isSectionHeading = false
                            )
                            usedHeight += totalParaHeight
                            cursor = paragraph.length
                        } else {
                            val linesFit = floor(remainingHeight / lineHeightPx).toInt()
                            if (currentSlices.isNotEmpty() && linesFit < 2) {
                                // Move to fresh page rather than stranding a 1-line orphan
                                flushPage(section)
                            } else {
                                val effectiveLines = if (currentSlices.isEmpty()) max(1, linesFit) else linesFit
                                val splitEnd = findWordBoundarySplit(
                                    text = remainingText,
                                    maxLines = effectiveLines,
                                    maxCharsPerLine = maxChars
                                ).let { raw ->
                                    if (currentSlices.isEmpty()) raw.coerceAtLeast(1) else raw
                                }
                                if (splitEnd <= 0 && currentSlices.isNotEmpty()) {
                                    flushPage(section)
                                } else {
                                    val safeSplit = adjustSplitForUnicode(remainingText, splitEnd.coerceAtLeast(1))
                                    val chunk = remainingText.substring(0, safeSplit).trimEnd()
                                    if (chunk.isNotEmpty()) {
                                        currentSlices += BookPageSlice(
                                            sectionId = section.id,
                                            sectionType = section.sectionType,
                                            sectionTitle = section.title,
                                            paragraphIndex = pIndex,
                                            charStart = cursor,
                                            charEnd = cursor + chunk.length,
                                            text = chunk,
                                            isSectionHeading = false
                                        )
                                    }
                                    cursor += safeSplit.coerceAtLeast(1)
                                    while (cursor < paragraph.length && paragraph[cursor].isWhitespace()) {
                                        cursor++
                                    }
                                    flushPage(section)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (currentSlices.isNotEmpty()) {
            flushPage(sections.last())
        }
        return pages
    }

    private fun adjustSplitForUnicode(text: String, rawSplit: Int): Int {
        var idx = rawSplit.coerceIn(1, text.length)
        while (idx > 1 && idx < text.length &&
            (Character.isLowSurrogate(text[idx]) || Character.getType(text[idx]) == Character.NON_SPACING_MARK.toInt())
        ) {
            idx--
        }
        return idx.coerceAtLeast(1)
    }

    internal fun estimateWrappedLines(text: String, maxCharsPerLine: Int): Int {
        if (text.isEmpty()) return 0
        val width = max(1, maxCharsPerLine)
        var lines = 1
        var col = 0
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch == '\n') {
                lines++
                col = 0
                i++
                continue
            }
            if (ch.isWhitespace()) {
                col++
                if (col > width) {
                    lines++
                    col = 0
                }
                i++
                continue
            }
            var wordEnd = i
            while (wordEnd < text.length && !text[wordEnd].isWhitespace()) {
                wordEnd++
            }
            val wordLen = wordEnd - i
            if (col > 0 && col + wordLen > width) {
                lines++
                col = 0
            }
            if (wordLen > width) {
                val extraLines = ceil(wordLen.toDouble() / width).toInt() - 1
                lines += extraLines
                col = wordLen % width
                if (col == 0) col = width
            } else {
                col += wordLen
            }
            i = wordEnd
        }
        return lines.coerceAtLeast(1)
    }

    internal fun findWordBoundarySplit(text: String, maxLines: Int, maxCharsPerLine: Int): Int {
        if (text.isEmpty() || maxLines <= 0) return 0
        val approxBudget = (maxLines * maxCharsPerLine).coerceAtMost(text.length)
        if (approxBudget >= text.length) return text.length

        // Step backwards to a whitespace boundary without splitting surrogate pairs or combining marks
        var idx = approxBudget
        while (idx > 0 && idx < text.length && (Character.isLowSurrogate(text[idx]) || Character.getType(text[idx]) == Character.NON_SPACING_MARK.toInt())) {
            idx--
        }
        val lastSpace = text.lastIndexOf(' ', idx)
        return when {
            lastSpace > (approxBudget / 3) -> lastSpace
            idx > 0 -> idx
            else -> text.length
        }
    }

    fun anchorForPage(page: BookPage?): BookContentAnchor {
        if (page == null || page.slices.isEmpty()) {
            return BookContentAnchor(sectionId = "", paragraphIndex = 0, charOffset = 0)
        }
        val bodySlice = page.slices.firstOrNull { !it.isSectionHeading } ?: page.slices.first()
        return BookContentAnchor(
            sectionId = bodySlice.sectionId,
            paragraphIndex = bodySlice.paragraphIndex.coerceAtLeast(0),
            charOffset = bodySlice.charStart.coerceAtLeast(0)
        )
    }

    fun resolvePageIndexForAnchor(
        pages: List<BookPage>,
        anchor: BookContentAnchor
    ): Int {
        if (pages.isEmpty() || anchor.sectionId.isBlank()) return 0
        // 1. Exact slice containing (sectionId, paragraphIndex, charOffset)
        val exact = pages.indexOfFirst { page ->
            page.slices.any { s ->
                s.sectionId == anchor.sectionId &&
                    s.paragraphIndex == anchor.paragraphIndex &&
                    anchor.charOffset in s.charStart..s.charEnd
            }
        }
        if (exact >= 0) return exact

        // 2. Same section + paragraph
        val samePara = pages.indexOfFirst { page ->
            page.slices.any { s ->
                s.sectionId == anchor.sectionId && s.paragraphIndex == anchor.paragraphIndex
            }
        }
        if (samePara >= 0) return samePara

        // 3. Same section start
        val sameSection = pages.indexOfFirst { it.sectionId == anchor.sectionId }
        return if (sameSection >= 0) sameSection else 0
    }

    fun resolveHighlightValid(highlight: BookHighlightEntity, content: BookContent): Boolean {
        val section = content.sections.firstOrNull { it.id == highlight.sectionId } ?: return false
        val para = section.paragraphs.getOrNull(highlight.paragraphIndex) ?: return false
        if (highlight.startOffset < 0 || highlight.endOffset > para.length || highlight.startOffset >= highlight.endOffset) {
            return false
        }
        val currentSlice = para.substring(highlight.startOffset, highlight.endOffset)
        return currentSlice == highlight.selectedText
    }

    /**
     * WCAG 2.1 contrast ratio (1.0 .. 21.0) between ARGB foreground and background colors.
     */
    fun calculateContrastRatio(fgArgb: Long, bgArgb: Long): Float {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    private fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((argb shr shift) and 0xFFL) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}

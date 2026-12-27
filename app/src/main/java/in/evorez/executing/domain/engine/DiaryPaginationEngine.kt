package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.domain.model.DiaryNotebookAppearance

data class DiaryPaginatedPage(
    val pageIndex: Int,
    val startCharOffset: Int,
    val endCharOffset: Int,
    val text: String
)

/**
 * Unicode-safe & character-anchor-preserving pagination engine for Diary Physical Pages mode.
 * Never splits UTF-16 surrogate pairs or combining marks (Hindi Devanagari matras / emoji ZWJ),
 * never drops trailing content on ultra-long entries, and maps accurately between continuous
 * editor cursor offsets and physical page indices.
 */
object DiaryPaginationEngine {

    private const val MAX_PAGES_WITHOUT_CONSOLIDATION = 500

    fun paginate(
        content: String,
        appearance: DiaryNotebookAppearance,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        density: Float
    ): List<DiaryPaginatedPage> {
        if (content.isEmpty()) {
            return listOf(DiaryPaginatedPage(0, 0, 0, ""))
        }

        val usableW = (viewportWidthPx - (appearance.horizontalMarginDp.coerceIn(10f, 48f) * 2f * density))
            .coerceAtLeast(160f)
        val usableH = (viewportHeightPx - (150f * density)).coerceAtLeast(220f)
        val boldFactor = if (appearance.textWeight >= 700) 1.06f else 1.0f
        val letterExtraPx = (appearance.letterSpacingEm.coerceIn(-0.02f, 0.25f) * appearance.fontSizeSp * density)
        val charWidthPx = ((appearance.fontSizeSp * density * 0.52f * boldFactor) + letterExtraPx).coerceAtLeast(5.5f)
        val lineHeightPx = (appearance.fontSizeSp * appearance.lineSpacingMultiplier * density).coerceAtLeast(16f)
        val extraParaLines = (appearance.paragraphSpacingDp / appearance.fontSizeSp).coerceIn(0f, 1.5f)

        val charsPerLine = (usableW / charWidthPx).toInt().coerceAtLeast(16)
        val linesPerPage = (usableH / lineHeightPx).toInt().coerceAtLeast(6)

        val pages = mutableListOf<DiaryPaginatedPage>()
        var cursor = 0
        var pageIdx = 0

        while (cursor < content.length) {
            if (pageIdx >= MAX_PAGES_WITHOUT_CONSOLIDATION) {
                // Keep all remaining content accessible on the final page instead of dropping text
                pages.add(
                    DiaryPaginatedPage(
                        pageIndex = pageIdx,
                        startCharOffset = cursor,
                        endCharOffset = content.length,
                        text = content.substring(cursor)
                    )
                )
                break
            }
            val splitEnd = findNextPageEnd(
                text = content,
                startOffset = cursor,
                charsPerLine = charsPerLine,
                linesPerPage = linesPerPage,
                extraParaLines = extraParaLines
            )
            val safeEnd = adjustSplitSafe(content, cursor, splitEnd)
            val slice = content.substring(cursor, safeEnd)
            pages.add(
                DiaryPaginatedPage(
                    pageIndex = pageIdx,
                    startCharOffset = cursor,
                    endCharOffset = safeEnd,
                    text = slice
                )
            )
            cursor = safeEnd
            pageIdx++
        }

        return pages.ifEmpty { listOf(DiaryPaginatedPage(0, 0, 0, "")) }
    }

    fun resolvePageIndexForCharOffset(pages: List<DiaryPaginatedPage>, charOffset: Int): Int {
        if (pages.isEmpty()) return 0
        val clamped = charOffset.coerceAtLeast(0)
        val idx = pages.indexOfFirst { clamped in it.startCharOffset..it.endCharOffset }
        return if (idx >= 0) idx else pages.lastIndex.coerceAtLeast(0)
    }

    fun resolveCharOffsetForPage(pages: List<DiaryPaginatedPage>, pageIndex: Int): Int {
        if (pages.isEmpty()) return 0
        return pages[pageIndex.coerceIn(0, pages.lastIndex)].startCharOffset
    }

    private fun findNextPageEnd(
        text: String,
        startOffset: Int,
        charsPerLine: Int,
        linesPerPage: Int,
        extraParaLines: Float
    ): Int {
        var i = startOffset
        var linesUsed = 0f
        var col = 0
        var lastGoodBreak = -1

        while (i < text.length) {
            val ch = text[i]
            if (ch == '\n') {
                linesUsed += 1f + extraParaLines
                col = 0
                lastGoodBreak = i + 1
                if (linesUsed >= linesPerPage) {
                    return i + 1
                }
                i++
                continue
            }
            if (ch.isWhitespace()) {
                lastGoodBreak = i + 1
            }
            col++
            if (col >= charsPerLine) {
                linesUsed += 1f
                col = 0
                if (linesUsed >= linesPerPage) {
                    return if (lastGoodBreak > startOffset + charsPerLine / 2) {
                        lastGoodBreak
                    } else {
                        i + 1
                    }
                }
            }
            i++
        }
        return text.length
    }

    private fun adjustSplitSafe(text: String, start: Int, candidateEnd: Int): Int {
        if (candidateEnd >= text.length) return text.length
        var end = candidateEnd.coerceIn(start + 1, text.length)
        while (end > start + 1 && end < text.length) {
            val c = text[end]
            val type = Character.getType(c)
            val isCombining = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            if (Character.isLowSurrogate(c) || isCombining || c == '\u200D' || text[end - 1] == '\u200D') {
                end--
            } else {
                break
            }
        }
        return end.coerceAtLeast(start + 1)
    }
}

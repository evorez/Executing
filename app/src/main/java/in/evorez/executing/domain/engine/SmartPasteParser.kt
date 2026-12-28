package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.R
import `in`.evorez.executing.data.db.HabitEntity
import androidx.annotation.StringRes
import java.time.LocalDate

/*
 * Labels are resource ids, never English text: these chips render in Hindi, Urdu and Russian too.
 * The parser itself stays language-free — only the chip text is localized.
 */

enum class SmartPasteSeparatorMode(@StringRes val labelRes: Int) {
    AUTO_DETECT(R.string.smart_paste_sep_auto),
    NEW_LINES(R.string.smart_paste_sep_new_lines),
    PARAGRAPHS(R.string.smart_paste_sep_paragraphs),
    COMMAS(R.string.smart_paste_sep_commas),
    SEMICOLONS(R.string.smart_paste_sep_semicolons),
    CUSTOM(R.string.smart_paste_sep_custom)
}

enum class SmartPasteDetectedFormat(@StringRes val labelRes: Int) {
    EMPTY(R.string.smart_paste_fmt_empty),
    STRUCTURED_LIST(R.string.smart_paste_fmt_structured_list),
    CHECKLIST(R.string.smart_paste_fmt_checklist),
    PARAGRAPHS(R.string.smart_paste_fmt_paragraphs),
    NEW_LINES(R.string.smart_paste_fmt_line_by_line),
    COMMA_SEPARATED(R.string.smart_paste_fmt_comma_separated),
    SEMICOLON_SEPARATED(R.string.smart_paste_fmt_semicolon_separated),
    MIXED_FORMATTING(R.string.smart_paste_fmt_mixed),
    CUSTOM_SEPARATOR(R.string.smart_paste_fmt_custom_separator)
}

enum class DuplicateHandlingMode(@StringRes val labelRes: Int) {
    KEEP_ALL(R.string.smart_paste_dup_keep_all),
    SKIP_SUGGESTED(R.string.smart_paste_dup_skip_suggested),
    REVIEW_INDIVIDUALLY(R.string.smart_paste_dup_review)
}

enum class CompletedHandlingMode(@StringRes val labelRes: Int) {
    IMPORT_AS_PENDING(R.string.smart_paste_done_as_pending),
    SKIP_COMPLETED(R.string.smart_paste_done_skip)
}

data class SmartPasteCandidate(
    val id: Long,
    val title: String,
    val wasCompletedInSource: Boolean = false,
    val isSelected: Boolean = true,
    val isSkipped: Boolean = false,
    val skipReason: String? = null,
    val duplicateInPaste: Boolean = false,
    val duplicateOnTargetDate: Boolean = false,
    val sourceOrder: Int = 0
)

data class SmartPasteParseResult(
    val items: List<SmartPasteCandidate>,
    val detectedFormat: SmartPasteDetectedFormat,
    val completedSourceCount: Int,
    val internalDuplicateCount: Int,
    val ignoredLinesCount: Int,
    val limitExceededMessage: String? = null
)

object SmartPasteParser {

    const val MAX_INPUT_CHARS: Int = 200_000
    const val MAX_PARSED_ITEMS: Int = 1_000
    const val MAX_SAVED_STATE_CHARS: Int = 32_768

    private val markdownHeadingRegex = Regex("^\\s{0,3}#{1,6}(?:\\s+.*)?$")
    private val decorativeSeparatorRegex = Regex("^[\\s\\-=*_~•·─━═┌┐└┘│|+─]+$")
    private val markdownCheckboxRegex = Regex("^\\s*(?:[-*+•]\\s+)?\\[([ xX✓✔])\\]\\s*(.+)$")
    private val unicodeCheckboxPendingRegex = Regex("^\\s*[☐□⬜]\\s*(.+)$")
    private val unicodeCheckboxDoneRegex = Regex("^\\s*[☑✅✓✔■🟩]\\s*(.+)$")
    private val numberedListRegex = Regex("^\\s*(?:\\(?(\\d{1,4})[.)]|(\\d{1,4})[.)])\\s+(.+)$")
    private val bulletListRegex = Regex("^\\s*(?:[-*+•◦▪▫‣⁃–—]|->|=>|👉)\\s+(.+)$")
    private val whatsAppStampedPrefixRegex = Regex(
        "^\\[?\\d{1,2}[/-]\\d{1,2}(?:[/-]\\d{2,4})?,\\s*\\d{1,2}[:.]\\d{2}(?:\\s?[APMapm]{2})?\\]?\\s*(?:-|–)?\\s*[^:\\n]{1,48}:\\s*(.+)$"
    )
    private val whatsAppTimeOnlyPrefixRegex = Regex(
        "^\\[\\d{1,2}[:.]\\d{2}(?:\\s?[APMapm]{2})?(?:,\\s*[^\\]]+)?\\]\\s*[^:\\n]{1,48}:\\s*(.+)$"
    )

    private enum class LineKind {
        CHECKLIST,
        STRUCTURED,
        PLAIN
    }

    private data class StrippedLine(
        val text: String,
        val wasCompleted: Boolean,
        val kind: LineKind
    )

    fun normalizeForDuplicate(title: String): String {
        val sb = StringBuilder(title.length)
        var lastWasSpace = true
        for (ch in title) {
            if (ch.isWhitespace()) {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(ch.lowercaseChar())
                lastWasSpace = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    fun parse(
        rawText: String,
        separatorMode: SmartPasteSeparatorMode = SmartPasteSeparatorMode.AUTO_DETECT,
        customSeparator: String = "",
        existingScheduledNamesNormalized: Set<String> = emptySet(),
        startingId: Long = 1L
    ): SmartPasteParseResult {
        if (rawText.isBlank()) {
            return SmartPasteParseResult(
                items = emptyList(),
                detectedFormat = SmartPasteDetectedFormat.EMPTY,
                completedSourceCount = 0,
                internalDuplicateCount = 0,
                ignoredLinesCount = 0
            )
        }
        if (rawText.length > MAX_INPUT_CHARS) {
            return SmartPasteParseResult(
                items = emptyList(),
                detectedFormat = SmartPasteDetectedFormat.EMPTY,
                completedSourceCount = 0,
                internalDuplicateCount = 0,
                ignoredLinesCount = 0,
                limitExceededMessage = "Input is ${rawText.length} characters (limit is $MAX_INPUT_CHARS). Please split your paste into smaller batches — nothing was truncated."
            )
        }

        val normalizedInput = rawText.replace("\r\n", "\n").replace('\r', '\n')
        var ignoredCount = 0
        val rawUnits = ArrayList<StrippedLine>()
        var itemLimitExceeded = false
        fun addUnit(unit: StrippedLine): Boolean {
            if (rawUnits.size >= MAX_PARSED_ITEMS) {
                itemLimitExceeded = true
                return false
            }
            rawUnits.add(unit)
            return true
        }

        var sawChecklist = false
        var sawStructured = false
        var sawCommaSplit = false
        var sawSemicolonSplit = false
        var sawMultiLinePlain = false

        when (separatorMode) {
            SmartPasteSeparatorMode.PARAGRAPHS -> {
                val paragraphs = splitParagraphs(normalizedInput)
                for (p in paragraphs) {
                    val merged = p.lines()
                        .mapNotNull { line ->
                            if (shouldIgnoreLine(line)) {
                                if (line.isNotBlank()) ignoredCount++
                                null
                            } else {
                                stripStructuralPrefix(line).text.takeIf { it.isNotBlank() }
                            }
                        }
                        .joinToString(" ")
                        .trim()
                    if (merged.isNotBlank()) {
                        if (!addUnit(StrippedLine(merged, wasCompleted = false, kind = LineKind.PLAIN))) break
                    }
                }
            }

            SmartPasteSeparatorMode.CUSTOM -> {
                val delim = customSeparator
                val segments = if (delim.isEmpty()) {
                    normalizedInput.split('\n')
                } else {
                    normalizedInput.split(delim)
                }
                for (seg in segments) {
                    val trimmed = seg.trim()
                    if (trimmed.isEmpty()) continue
                    if (shouldIgnoreLine(trimmed)) {
                        ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(trimmed)
                    if (stripped.text.isNotBlank()) {
                        if (!addUnit(stripped)) break
                    }
                }
            }

            SmartPasteSeparatorMode.NEW_LINES -> {
                val lines = normalizedInput.split('\n')
                for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isNotBlank()) {
                        if (!addUnit(stripped)) break
                    }
                }
            }

            SmartPasteSeparatorMode.COMMAS -> {
                val lines = normalizedInput.split('\n')
                outerComma@ for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    if (stripped.kind != LineKind.PLAIN) {
                        // Protect structured list items from comma splitting
                        if (!addUnit(stripped)) break@outerComma
                    } else {
                        val parts = splitProtected(stripped.text, ',')
                        for (part in parts) {
                            val cleanPart = stripStructuralPrefix(part).text.trim()
                            if (cleanPart.isNotBlank()) {
                                if (!addUnit(StrippedLine(cleanPart, stripped.wasCompleted, LineKind.PLAIN))) break@outerComma
                            }
                        }
                    }
                }
            }

            SmartPasteSeparatorMode.SEMICOLONS -> {
                val lines = normalizedInput.split('\n')
                outerSemi@ for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    if (stripped.kind != LineKind.PLAIN) {
                        if (!addUnit(stripped)) break@outerSemi
                    } else {
                        val parts = splitProtected(stripped.text, ';')
                        for (part in parts) {
                            val cleanPart = stripStructuralPrefix(part).text.trim()
                            if (cleanPart.isNotBlank()) {
                                if (!addUnit(StrippedLine(cleanPart, stripped.wasCompleted, LineKind.PLAIN))) break@outerSemi
                            }
                        }
                    }
                }
            }

            SmartPasteSeparatorMode.AUTO_DETECT -> {
                val lines = normalizedInput.split('\n')
                var plainLineCount = 0
                outerAuto@ for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    when (stripped.kind) {
                        LineKind.CHECKLIST -> {
                            sawChecklist = true
                            if (!addUnit(stripped)) break@outerAuto
                        }
                        LineKind.STRUCTURED -> {
                            sawStructured = true
                            if (!addUnit(stripped)) break@outerAuto
                        }
                        LineKind.PLAIN -> {
                            plainLineCount++
                            // Auto Detect splits unstructured lines by semicolon first, then protected comma
                            val semiParts = splitProtected(stripped.text, ';')
                            if (semiParts.size > 1) {
                                sawSemicolonSplit = true
                                for (sp in semiParts) {
                                    val sub = stripStructuralPrefix(sp)
                                    val commaParts = splitProtected(sub.text, ',')
                                    if (commaParts.size > 1) {
                                        sawCommaSplit = true
                                        for (cp in commaParts) {
                                            val t = cp.trim()
                                            if (t.isNotBlank()) {
                                                if (!addUnit(StrippedLine(t, sub.wasCompleted, LineKind.PLAIN))) break@outerAuto
                                            }
                                        }
                                    } else if (sub.text.isNotBlank()) {
                                        if (!addUnit(StrippedLine(sub.text, sub.wasCompleted, LineKind.PLAIN))) break@outerAuto
                                    }
                                }
                            } else {
                                val commaParts = splitProtected(stripped.text, ',')
                                if (commaParts.size > 1) {
                                    sawCommaSplit = true
                                    for (cp in commaParts) {
                                        val sub = stripStructuralPrefix(cp)
                                        if (sub.text.isNotBlank()) {
                                            if (!addUnit(StrippedLine(sub.text, stripped.wasCompleted || sub.wasCompleted, LineKind.PLAIN))) break@outerAuto
                                        }
                                    }
                                } else {
                                    if (!addUnit(stripped)) break@outerAuto
                                }
                            }
                        }
                    }
                }
                if (plainLineCount > 1 && !sawCommaSplit && !sawSemicolonSplit) {
                    sawMultiLinePlain = true
                }
            }
        }

        if (itemLimitExceeded) {
            return SmartPasteParseResult(
                items = emptyList(),
                detectedFormat = SmartPasteDetectedFormat.EMPTY,
                completedSourceCount = 0,
                internalDuplicateCount = 0,
                ignoredLinesCount = ignoredCount,
                limitExceededMessage = "More than $MAX_PARSED_ITEMS items detected (max $MAX_PARSED_ITEMS per batch). Please split your paste — nothing was truncated or discarded."
            )
        }

        val seenNormalized = HashSet<String>(rawUnits.size)
        var internalDuplicates = 0
        var completedCount = 0
        val candidates = ArrayList<SmartPasteCandidate>(rawUnits.size)

        rawUnits.forEachIndexed { idx, unit ->
            val norm = normalizeForDuplicate(unit.text)
            val isDupInPaste = norm.isNotEmpty() && !seenNormalized.add(norm)
            if (isDupInPaste) internalDuplicates++
            val isDupOnDate = norm.isNotEmpty() && norm in existingScheduledNamesNormalized
            if (unit.wasCompleted) completedCount++

            candidates.add(
                SmartPasteCandidate(
                    id = startingId + idx,
                    title = unit.text,
                    wasCompletedInSource = unit.wasCompleted,
                    isSelected = true,
                    isSkipped = false,
                    skipReason = null,
                    duplicateInPaste = isDupInPaste,
                    duplicateOnTargetDate = isDupOnDate,
                    sourceOrder = idx
                )
            )
        }

        val detectedFormat = when (separatorMode) {
            SmartPasteSeparatorMode.PARAGRAPHS -> SmartPasteDetectedFormat.PARAGRAPHS
            SmartPasteSeparatorMode.NEW_LINES -> SmartPasteDetectedFormat.NEW_LINES
            SmartPasteSeparatorMode.COMMAS -> SmartPasteDetectedFormat.COMMA_SEPARATED
            SmartPasteSeparatorMode.SEMICOLONS -> SmartPasteDetectedFormat.SEMICOLON_SEPARATED
            SmartPasteSeparatorMode.CUSTOM -> SmartPasteDetectedFormat.CUSTOM_SEPARATOR
            SmartPasteSeparatorMode.AUTO_DETECT -> {
                val activeSignals = listOf(
                    sawChecklist || sawStructured,
                    sawCommaSplit,
                    sawSemicolonSplit,
                    sawMultiLinePlain
                ).count { it }
                when {
                    candidates.isEmpty() -> SmartPasteDetectedFormat.EMPTY
                    activeSignals > 1 -> SmartPasteDetectedFormat.MIXED_FORMATTING
                    sawChecklist && !sawStructured -> SmartPasteDetectedFormat.CHECKLIST
                    sawStructured || sawChecklist -> SmartPasteDetectedFormat.STRUCTURED_LIST
                    sawSemicolonSplit -> SmartPasteDetectedFormat.SEMICOLON_SEPARATED
                    sawCommaSplit -> SmartPasteDetectedFormat.COMMA_SEPARATED
                    else -> SmartPasteDetectedFormat.NEW_LINES
                }
            }
        }

        return SmartPasteParseResult(
            items = candidates,
            detectedFormat = detectedFormat,
            completedSourceCount = completedCount,
            internalDuplicateCount = internalDuplicates,
            ignoredLinesCount = ignoredCount
        )
    }

    fun recomputeDuplicateFlags(
        items: List<SmartPasteCandidate>,
        existingScheduledNamesNormalized: Set<String>
    ): List<SmartPasteCandidate> {
        val seen = HashSet<String>(items.size)
        return items.map { item ->
            val norm = normalizeForDuplicate(item.title)
            val dupInPaste = if (item.isSkipped) {
                false
            } else {
                norm.isNotEmpty() && !seen.add(norm)
            }
            val dupOnDate = norm.isNotEmpty() && norm in existingScheduledNamesNormalized
            item.copy(
                duplicateInPaste = dupInPaste,
                duplicateOnTargetDate = dupOnDate
            )
        }
    }

    fun scheduledNamesNormalizedForDate(
        habits: List<HabitEntity>,
        targetDate: LocalDate
    ): Set<String> {
        return habits.asSequence()
            .filter { !it.isArchived && HabitScheduleEngine.isScheduledOn(it, targetDate) }
            .map { normalizeForDuplicate(it.name) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun splitIndividualTask(title: String): List<String> {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return emptyList()

        val semi = splitProtected(trimmed, ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (semi.size > 1) return semi

        val comma = splitProtected(trimmed, ',').map { it.trim() }.filter { it.isNotEmpty() }
        if (comma.size > 1) return comma

        val plusOrAmp = trimmed.split(Regex("\\s+(?:\\+|&|and|aur)\\s+", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (plusOrAmp.size > 1) return plusOrAmp

        return listOf(trimmed)
    }

    private fun shouldIgnoreLine(rawLine: String): Boolean {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return true
        if (markdownHeadingRegex.matches(trimmed)) return true
        if (decorativeSeparatorRegex.matches(trimmed)) return true
        return false
    }

    private fun stripStructuralPrefix(rawLine: String): StrippedLine {
        var working = rawLine.trim()
        var wasCompleted = false
        var kind = LineKind.PLAIN

        whatsAppStampedPrefixRegex.matchEntire(working)?.let { m ->
            working = m.groupValues[1].trim()
        } ?: whatsAppTimeOnlyPrefixRegex.matchEntire(working)?.let { m ->
            working = m.groupValues[1].trim()
        }

        var changed = true
        var guard = 0
        while (changed && guard < 4) {
            changed = false
            guard++

            val mdMatch = markdownCheckboxRegex.matchEntire(working)
            if (mdMatch != null) {
                val marker = mdMatch.groupValues[1]
                if (marker.equals("x", ignoreCase = true) || marker == "✓" || marker == "✔") {
                    wasCompleted = true
                }
                working = mdMatch.groupValues[2].trim()
                kind = LineKind.CHECKLIST
                changed = true
                continue
            }

            val uniDoneMatch = unicodeCheckboxDoneRegex.matchEntire(working)
            if (uniDoneMatch != null) {
                wasCompleted = true
                working = uniDoneMatch.groupValues[1].trim()
                kind = LineKind.CHECKLIST
                changed = true
                continue
            }

            val uniPendMatch = unicodeCheckboxPendingRegex.matchEntire(working)
            if (uniPendMatch != null) {
                working = uniPendMatch.groupValues[1].trim()
                kind = LineKind.CHECKLIST
                changed = true
                continue
            }

            val numMatch = numberedListRegex.matchEntire(working)
            if (numMatch != null) {
                working = numMatch.groupValues[3].trim()
                if (kind == LineKind.PLAIN) kind = LineKind.STRUCTURED
                changed = true
                continue
            }

            val bulletMatch = bulletListRegex.matchEntire(working)
            if (bulletMatch != null) {
                working = bulletMatch.groupValues[1].trim()
                if (kind == LineKind.PLAIN) kind = LineKind.STRUCTURED
                changed = true
                continue
            }
        }

        return StrippedLine(
            text = working.trim(),
            wasCompleted = wasCompleted,
            kind = kind
        )
    }

    private fun splitParagraphs(text: String): List<String> {
        val out = ArrayList<String>()
        val current = StringBuilder()
        var consecutiveEmpty = 0
        for (line in text.split('\n')) {
            if (line.isBlank()) {
                consecutiveEmpty++
                if (consecutiveEmpty >= 1 && current.isNotEmpty()) {
                    out.add(current.toString())
                    current.setLength(0)
                }
            } else {
                consecutiveEmpty = 0
                if (current.isNotEmpty()) current.append('\n')
                current.append(line)
            }
        }
        if (current.isNotEmpty()) out.add(current.toString())
        return out
    }

    /**
     * Splits [text] on [delimiter] only outside quotes, parentheses/brackets,
     * and formatted numbers/currencies (e.g. ₹10,000 or 1,50,000).
     */
    private fun splitProtected(text: String, delimiter: Char): List<String> {
        if (!text.contains(delimiter)) return listOf(text)

        val result = ArrayList<String>()
        val token = StringBuilder()
        var inDoubleQuotes = false
        var inCurlyDoubleQuotes = false
        var inSingleQuoteSpan = false
        var parenDepth = 0
        var bracketDepth = 0

        val len = text.length
        for (i in 0 until len) {
            val c = text[i]
            val prev = if (i > 0) text[i - 1] else '\u0000'
            val next = if (i + 1 < len) text[i + 1] else '\u0000'

            when {
                c == '"' -> {
                    inDoubleQuotes = !inDoubleQuotes
                    token.append(c)
                }
                c == '“' -> {
                    inCurlyDoubleQuotes = true
                    token.append(c)
                }
                c == '”' -> {
                    inCurlyDoubleQuotes = false
                    token.append(c)
                }
                c == '\'' -> {
                    // Only treat single quote as span delimiter when it opens after whitespace/start or closes before whitespace/end/delimiter
                    val looksLikeApostrophe = prev.isLetterOrDigit() && next.isLetterOrDigit()
                    if (!looksLikeApostrophe) {
                        if (!inSingleQuoteSpan && (prev == '\u0000' || prev.isWhitespace() || prev == delimiter)) {
                            inSingleQuoteSpan = true
                        } else if (inSingleQuoteSpan && (next == '\u0000' || next.isWhitespace() || next == delimiter)) {
                            inSingleQuoteSpan = false
                        }
                    }
                    token.append(c)
                }
                c == '(' -> {
                    parenDepth++
                    token.append(c)
                }
                c == ')' -> {
                    if (parenDepth > 0) parenDepth--
                    token.append(c)
                }
                c == '[' -> {
                    bracketDepth++
                    token.append(c)
                }
                c == ']' -> {
                    if (bracketDepth > 0) bracketDepth--
                    token.append(c)
                }
                c == delimiter -> {
                    val insideQuotesOrBrackets =
                        inDoubleQuotes || inCurlyDoubleQuotes || inSingleQuoteSpan || parenDepth > 0 || bracketDepth > 0
                    val isNumericGroupingComma = delimiter == ',' && prev.isDigit() && next.isDigit()
                    if (insideQuotesOrBrackets || isNumericGroupingComma) {
                        token.append(c)
                    } else {
                        result.add(token.toString().trim())
                        token.setLength(0)
                    }
                }
                else -> token.append(c)
            }
        }
        result.add(token.toString().trim())
        return result.filter { it.isNotEmpty() }
    }
}

/**
 * Coordinates generation-tagged asynchronous Smart Paste parses so out-of-order background
 * completions from rapid typing or separator changes can never overwrite newer UI state.
 */
object SmartPasteParseGuard {
    fun shouldAcceptResult(
        requestGeneration: Long,
        latestGeneration: Long,
        requestRawText: String,
        currentRawText: String,
        requestSeparatorMode: SmartPasteSeparatorMode,
        currentSeparatorMode: SmartPasteSeparatorMode,
        requestCustomSeparator: String,
        currentCustomSeparator: String
    ): Boolean {
        if (requestGeneration != latestGeneration) return false
        return requestRawText == currentRawText &&
            requestSeparatorMode == currentSeparatorMode &&
            requestCustomSeparator == currentCustomSeparator
    }
}

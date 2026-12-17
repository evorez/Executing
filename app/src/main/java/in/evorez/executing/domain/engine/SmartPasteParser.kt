package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.HabitEntity
import java.time.LocalDate

enum class SmartPasteSeparatorMode(val label: String) {
    AUTO_DETECT("Auto Detect"),
    NEW_LINES("New Lines"),
    PARAGRAPHS("Paragraphs"),
    COMMAS("Commas"),
    SEMICOLONS("Semicolons"),
    CUSTOM("Custom Separator")
}

enum class SmartPasteDetectedFormat(val label: String) {
    EMPTY("No Text"),
    STRUCTURED_LIST("Structured List"),
    CHECKLIST("Checklist"),
    PARAGRAPHS("Paragraphs"),
    NEW_LINES("Line by Line"),
    COMMA_SEPARATED("Comma Separated"),
    SEMICOLON_SEPARATED("Semicolon Separated"),
    MIXED_FORMATTING("Mixed Formatting"),
    CUSTOM_SEPARATOR("Custom Separator")
}

enum class DuplicateHandlingMode(val label: String) {
    KEEP_ALL("Keep All"),
    SKIP_SUGGESTED("Skip Suggested Duplicates"),
    REVIEW_INDIVIDUALLY("Review Individually")
}

enum class CompletedHandlingMode(val label: String) {
    IMPORT_AS_PENDING("Import as Pending"),
    SKIP_COMPLETED("Skip Completed Items")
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
    val ignoredLinesCount: Int
)

object SmartPasteParser {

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

        val normalizedInput = rawText.replace("\r\n", "\n").replace('\r', '\n')
        var ignoredCount = 0
        val rawUnits = ArrayList<StrippedLine>()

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
                        rawUnits.add(StrippedLine(merged, wasCompleted = false, kind = LineKind.PLAIN))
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
                        rawUnits.add(stripped)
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
                        rawUnits.add(stripped)
                    }
                }
            }

            SmartPasteSeparatorMode.COMMAS -> {
                val lines = normalizedInput.split('\n')
                for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    if (stripped.kind != LineKind.PLAIN) {
                        // Protect structured list items from comma splitting
                        rawUnits.add(stripped)
                    } else {
                        val parts = splitProtected(stripped.text, ',')
                        for (part in parts) {
                            val cleanPart = stripStructuralPrefix(part).text.trim()
                            if (cleanPart.isNotBlank()) {
                                rawUnits.add(StrippedLine(cleanPart, stripped.wasCompleted, LineKind.PLAIN))
                            }
                        }
                    }
                }
            }

            SmartPasteSeparatorMode.SEMICOLONS -> {
                val lines = normalizedInput.split('\n')
                for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    if (stripped.kind != LineKind.PLAIN) {
                        rawUnits.add(stripped)
                    } else {
                        val parts = splitProtected(stripped.text, ';')
                        for (part in parts) {
                            val cleanPart = stripStructuralPrefix(part).text.trim()
                            if (cleanPart.isNotBlank()) {
                                rawUnits.add(StrippedLine(cleanPart, stripped.wasCompleted, LineKind.PLAIN))
                            }
                        }
                    }
                }
            }

            SmartPasteSeparatorMode.AUTO_DETECT -> {
                val lines = normalizedInput.split('\n')
                var plainLineCount = 0
                for (line in lines) {
                    if (shouldIgnoreLine(line)) {
                        if (line.isNotBlank()) ignoredCount++
                        continue
                    }
                    val stripped = stripStructuralPrefix(line)
                    if (stripped.text.isBlank()) continue
                    when (stripped.kind) {
                        LineKind.CHECKLIST -> {
                            sawChecklist = true
                            rawUnits.add(stripped)
                        }
                        LineKind.STRUCTURED -> {
                            sawStructured = true
                            rawUnits.add(stripped)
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
                                                rawUnits.add(StrippedLine(t, sub.wasCompleted, LineKind.PLAIN))
                                            }
                                        }
                                    } else if (sub.text.isNotBlank()) {
                                        rawUnits.add(StrippedLine(sub.text, sub.wasCompleted, LineKind.PLAIN))
                                    }
                                }
                            } else {
                                val commaParts = splitProtected(stripped.text, ',')
                                if (commaParts.size > 1) {
                                    sawCommaSplit = true
                                    for (cp in commaParts) {
                                        val sub = stripStructuralPrefix(cp)
                                        if (sub.text.isNotBlank()) {
                                            rawUnits.add(StrippedLine(sub.text, stripped.wasCompleted || sub.wasCompleted, LineKind.PLAIN))
                                        }
                                    }
                                } else {
                                    rawUnits.add(stripped)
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

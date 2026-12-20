package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.TimetableEntryEntity
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TimetableBoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

data class OcrTextBlock(
    val text: String,
    val box: TimetableBoundingBox,
    val confidence: Float = 1.0f
)

enum class TimetableSlotConfidence {
    HIGH,
    NEEDS_REVIEW,
    LOW
}

data class ParsedTimetableSlot(
    val id: Long,
    val dayOfWeek: Int?, // 1 = Mon .. 7 = Sun; null if uncertain
    val subject: String,
    val room: String = "",
    val instructor: String = "",
    val startMinutes: Int?, // null if missing
    val endMinutes: Int?,
    val isTimeAmbiguous: Boolean = false,
    val uncertaintyReasons: List<String> = emptyList(),
    val isExcluded: Boolean = false,
    val exclusionReason: String? = null,
    val confidence: TimetableSlotConfidence = TimetableSlotConfidence.HIGH,
    val rawSourceText: String = ""
) {
    val needsAttention: Boolean
        get() = dayOfWeek == null || startMinutes == null || endMinutes == null || isTimeAmbiguous || uncertaintyReasons.isNotEmpty()

    fun toEntryOrNull(batchId: Long, effectiveFromDateIso: String, effectiveUntilDateIso: String?): TimetableEntryEntity? {
        val day = dayOfWeek ?: return null
        val start = startMinutes ?: return null
        val end = endMinutes ?: return null
        if (subject.isBlank() || end <= start) return null
        val confFloat = when (confidence) {
            TimetableSlotConfidence.HIGH -> 1.0f
            TimetableSlotConfidence.NEEDS_REVIEW -> 0.7f
            TimetableSlotConfidence.LOW -> 0.4f
        }
        return TimetableEntryEntity(
            batchId = batchId,
            subject = subject.trim(),
            room = room.trim(),
            instructor = instructor.trim(),
            dayOfWeek = day,
            startMinutes = start.coerceIn(0, 1438),
            endMinutes = end.coerceIn(start + 5, 1440),
            effectiveFromDateIso = effectiveFromDateIso,
            effectiveUntilDateIso = effectiveUntilDateIso,
            confidenceScore = confFloat
        )
    }
}

data class ParsedTimeRange(
    val startMinutes: Int,
    val endMinutes: Int,
    val isAmbiguous: Boolean,
    val uses24HourMarkers: Boolean
)

data class TimetableParseOutput(
    val slots: List<ParsedTimetableSlot>,
    val excludedSlots: List<ParsedTimetableSlot>,
    val detectedOrientation: String,
    val warnings: List<String> = emptyList()
)

object TimetableParsingEngine {

    private val weekdayAliases: Map<String, Int> = mapOf(
        // English
        "monday" to 1, "mon" to 1, "m" to 1,
        "tuesday" to 2, "tue" to 2, "tues" to 2,
        "wednesday" to 3, "wed" to 3, "weds" to 3, "w" to 3,
        "thursday" to 4, "thu" to 4, "thur" to 4, "thurs" to 4, "th" to 4,
        "friday" to 5, "fri" to 5, "f" to 5,
        "saturday" to 6, "sat" to 6, "sa" to 6,
        "sunday" to 7, "sun" to 7, "su" to 7,
        // Hindi (Devanagari + transliterated)
        "सोमवार" to 1, "सोम" to 1, "somwar" to 1, "somvaar" to 1,
        "मंगलवार" to 2, "मंगल" to 2, "mangalwar" to 2, "mangalvaar" to 2,
        "बुधवार" to 3, "बुध" to 3, "budhwar" to 3, "budhvaar" to 3,
        "गुरुवार" to 4, "बृहस्पतिवार" to 4, "गुरु" to 4, "guruwar" to 4, "guruvaar" to 4,
        "शुक्रवार" to 5, "शुक्र" to 5, "shukrawar" to 5, "shukravaar" to 5,
        "शनिवार" to 6, "शनि" to 6, "shaniwar" to 6, "shanivaar" to 6,
        "रविवार" to 7, "रवि" to 7, "raviwar" to 7, "ravivaar" to 7
    )

    private val exclusionKeywords: List<Pair<Regex, String>> = listOf(
        Regex("(?i)\\b(lunch(\\s+break)?|midday\\s+break|भोजन(\\s+अवकाश)?)\\b") to "Lunch break",
        Regex("(?i)\\b((short|tea|coffee|morning|evening)\\s+break|break|अवकाश|विश्राम)\\b") to "Break",
        Regex("(?i)\\b(recess|interval)\\b") to "Recess / Interval",
        Regex("(?i)\\b(free(\\s+period|\\s+slot|\\s+hour)?|no\\s+class|off|holiday|vacant)\\b") to "Free period"
    )

    private val timeRangeRegex = Regex(
        pattern = "(\\d{1,2})(?:[:.](\\d{2}))?\\s*([APap][Mm])?\\s*(?:-|–|—|to|TO|से)\\s*(\\d{1,2})(?:[:.](\\d{2}))?\\s*([APap][Mm])?"
    )

    private val roomPatterns = listOf(
        Regex("(?i)\\b(?:Room|Rm|R\\.?|Hall|Lab|LH|CR|LT|Block|Auditorium)\\s*[-:#]?\\s*[A-Za-z0-9-]+\\b"),
        Regex("\\b[A-Z]{1,3}[- ]?\\d{2,4}[A-Za-z]?\\b")
    )

    private val instructorPattern = Regex(
        "(?i)\\b(?:Prof\\.?|Dr\\.?|Mr\\.?|Ms\\.?|Mrs\\.?|Sir|Ma'am|Madam)\\s+[A-Za-z\\u0900-\\u097F.]+(?:\\s+[A-Za-z\\u0900-\\u097F.]+)?"
    )

    fun parseDayOfWeek(raw: String): Int? {
        val cleaned = raw.trim()
            .replace(":", "")
            .replace(".", "")
            .replace(",", "")
            .lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return null
        weekdayAliases[cleaned]?.let { return it }
        // Check first word or multi-token cell
        val tokens = cleaned.split(Regex("\\s+"))
        for (tok in tokens) {
            weekdayAliases[tok]?.let { return it }
        }
        return null
    }

    /**
     * Parses a time range such as "9:00 - 10:00", "1:30 PM - 2:30 PM", or "14:00 - 15:30".
     * Never silently invents AM/PM when ambiguous; sets [ParsedTimeRange.isAmbiguous] instead.
     */
    fun parseTimeRange(raw: String, tableHas24HourContext: Boolean = false): ParsedTimeRange? {
        val match = timeRangeRegex.find(raw) ?: return null
        val shRaw = match.groupValues[1].toIntOrNull() ?: return null
        val sm = match.groupValues[2].toIntOrNull() ?: 0
        val sMer = match.groupValues[3].uppercase(Locale.ROOT)
        val ehRaw = match.groupValues[4].toIntOrNull() ?: return null
        val em = match.groupValues[5].toIntOrNull() ?: 0
        val eMer = match.groupValues[6].uppercase(Locale.ROOT)

        if (sm !in 0..59 || em !in 0..59) return null
        if (shRaw !in 0..23 || ehRaw !in 0..24) return null

        val uses24Markers = shRaw >= 13 || ehRaw >= 13 || shRaw == 0 || ehRaw == 24
        var ambiguous = false

        val startHour = when {
            sMer.isNotEmpty() -> to24Hour(shRaw, sMer) ?: return null
            uses24Markers || tableHas24HourContext -> shRaw
            sMer.isEmpty() && eMer.isNotEmpty() -> {
                // e.g., "11:00 - 12:30 PM" or "9:00 - 10:00 AM"
                // Only unambiguous if start <= end under that meridiem without crossing 12 ambiguously
                val endTry = to24Hour(ehRaw, eMer) ?: return null
                val sameMerStart = to24Hour(shRaw, eMer)
                if (sameMerStart != null && sameMerStart * 60 + sm < endTry * 60 + em) {
                    sameMerStart
                } else if (eMer == "PM" && shRaw in 8..11 && ehRaw in 12..12) {
                    shRaw // 11:00 - 12:00 PM
                } else if (eMer == "PM" && shRaw in 7..11 && ehRaw in 1..4) {
                    shRaw // 11:00 - 1:00 PM
                } else {
                    ambiguous = true
                    shRaw
                }
            }
            else -> {
                // Neither start nor end has AM/PM and no 24h markers >= 13 or 00
                ambiguous = true
                shRaw
            }
        }

        val endHour = when {
            eMer.isNotEmpty() -> to24Hour(ehRaw, eMer) ?: return null
            uses24Markers || tableHas24HourContext -> ehRaw
            else -> {
                ambiguous = true
                ehRaw
            }
        }

        val startMin = startHour * 60 + sm
        val endMin = endHour * 60 + em
        if (startMin !in 0..1439 || endMin !in 1..1440 || endMin <= startMin) {
            return null
        }

        return ParsedTimeRange(
            startMinutes = startMin,
            endMinutes = endMin,
            isAmbiguous = ambiguous,
            uses24HourMarkers = uses24Markers
        )
    }

    private fun to24Hour(hour: Int, meridiem: String): Int? {
        if (hour !in 1..12) return null
        return when (meridiem) {
            "AM" -> if (hour == 12) 0 else hour
            "PM" -> if (hour == 12) 12 else hour + 12
            else -> null
        }
    }

    /**
     * Spatial bounding-box timetable parser supporting both:
     * - Days across columns + Times down rows
     * - Times across columns + Days down rows
     */
    fun parseSpatialBlocks(blocks: List<OcrTextBlock>): TimetableParseOutput {
        val cleanBlocks = blocks.filter { it.text.isNotBlank() && it.box.width > 0f && it.box.height > 0f }
        if (cleanBlocks.isEmpty()) {
            return TimetableParseOutput(
                slots = emptyList(),
                excludedSlots = emptyList(),
                detectedOrientation = "Empty",
                warnings = listOf("No text regions detected.")
            )
        }

        val globalHas24Hour = cleanBlocks.any { block ->
            parseTimeRange(block.text, tableHas24HourContext = false)?.uses24HourMarkers == true
        }

        val dayBlocks = cleanBlocks.mapNotNull { b ->
            val d = parseDayOfWeek(b.text) ?: return@mapNotNull null
            b to d
        }
        val timeBlocks = cleanBlocks.mapNotNull { b ->
            val t = parseTimeRange(b.text, tableHas24HourContext = globalHas24Hour) ?: return@mapNotNull null
            b to t
        }

        val dayYSpread = spread(dayBlocks.map { it.first.box.centerY })
        val dayXSpread = spread(dayBlocks.map { it.first.box.centerX })
        val timeYSpread = spread(timeBlocks.map { it.first.box.centerY })
        val timeXSpread = spread(timeBlocks.map { it.first.box.centerX })

        // Orientation A: days across top/horizontal row (small Y spread, large X spread) + times vertical
        // Orientation B: times across top/horizontal row + days vertical
        val daysHorizontal = dayBlocks.size >= 2 && dayXSpread >= dayYSpread &&
            (timeBlocks.size < 2 || timeYSpread >= timeXSpread * 0.7f)
        val timesHorizontal = !daysHorizontal && timeBlocks.size >= 2 && timeXSpread > timeYSpread &&
            (dayBlocks.size < 2 || dayYSpread >= dayXSpread * 0.7f)

        val slots = mutableListOf<ParsedTimetableSlot>()
        val excluded = mutableListOf<ParsedTimetableSlot>()
        val warnings = mutableListOf<String>()
        var nextId = 1L

        val headerBlocksSet = (dayBlocks.map { it.first } + timeBlocks.map { it.first }).toSet()
        val contentBlocks = cleanBlocks.filter { it !in headerBlocksSet }

        if (daysHorizontal && dayBlocks.isNotEmpty() && timeBlocks.isNotEmpty()) {
            val colHeaders = dayBlocks.sortedBy { it.first.box.centerX }
            val rowHeaders = timeBlocks.sortedBy { it.first.box.centerY }
            val grouped = groupBlocksIntoCells(contentBlocks, colHeaders.map { it.first.box.centerX }, rowHeaders.map { it.first.box.centerY })
            grouped.forEach { (cellCoord, cellBlocks) ->
                val (colIdx, rowIdx) = cellCoord
                val day = colHeaders[colIdx].second
                val time = rowHeaders[rowIdx].second
                val slot = buildSlotFromCell(
                    id = nextId++,
                    dayOfWeek = day,
                    time = time,
                    cellBlocks = cellBlocks
                )
                if (slot != null) {
                    if (slot.isExcluded) excluded += slot else slots += slot
                }
            }
            return TimetableParseOutput(
                slots = slots.sortedWith(compareBy<ParsedTimetableSlot> { it.dayOfWeek ?: 99 }.thenBy { it.startMinutes ?: Int.MAX_VALUE }),
                excludedSlots = excluded,
                detectedOrientation = "Days as columns × Times as rows",
                warnings = warnings
            )
        }

        if (timesHorizontal && dayBlocks.isNotEmpty() && timeBlocks.isNotEmpty()) {
            val colHeaders = timeBlocks.sortedBy { it.first.box.centerX }
            val rowHeaders = dayBlocks.sortedBy { it.first.box.centerY }
            val grouped = groupBlocksIntoCells(contentBlocks, colHeaders.map { it.first.box.centerX }, rowHeaders.map { it.first.box.centerY })
            grouped.forEach { (cellCoord, cellBlocks) ->
                val (colIdx, rowIdx) = cellCoord
                val time = colHeaders[colIdx].second
                val day = rowHeaders[rowIdx].second
                val slot = buildSlotFromCell(
                    id = nextId++,
                    dayOfWeek = day,
                    time = time,
                    cellBlocks = cellBlocks
                )
                if (slot != null) {
                    if (slot.isExcluded) excluded += slot else slots += slot
                }
            }
            return TimetableParseOutput(
                slots = slots.sortedWith(compareBy<ParsedTimetableSlot> { it.dayOfWeek ?: 99 }.thenBy { it.startMinutes ?: Int.MAX_VALUE }),
                excludedSlots = excluded,
                detectedOrientation = "Times as columns × Days as rows",
                warnings = warnings
            )
        }

        // Fallback: cluster into visual rows and parse line by line
        val avgHeight = cleanBlocks.map { it.box.height }.average().toFloat().coerceAtLeast(12f)
        val rows = mutableListOf<MutableList<OcrTextBlock>>()
        cleanBlocks.sortedBy { it.box.centerY }.forEach { block ->
            val targetRow = rows.firstOrNull { r ->
                val rowMeanY = r.map { it.box.centerY }.average().toFloat()
                abs(rowMeanY - block.box.centerY) <= avgHeight * 0.65f
            }
            if (targetRow != null) {
                targetRow += block
            } else {
                rows += mutableListOf(block)
            }
        }
        val rowText = rows.joinToString("\n") { row ->
            row.sortedBy { it.box.left }.joinToString(" | ") { it.text.trim() }
        }
        val textParsed = parseTimetableText(rowText)
        return textParsed.copy(
            warnings = textParsed.warnings + "Grid headers were partially ambiguous; parsed via row clustering."
        )
    }

    /**
     * Parses pasted or copied timetable text (supports "Monday | 9:00-10:00 | Physics | Room 204",
     * day-header sections like "Monday:\n9:00-10:00 Math", Hindi days, 12h/24h, and breaks).
     */
    fun parseTimetableText(rawText: String): TimetableParseOutput {
        val clean = InboxEngine.sanitizeText(rawText, 32_000)
        if (clean.isBlank()) {
            return TimetableParseOutput(emptyList(), emptyList(), "Empty", listOf("No timetable text provided."))
        }
        val lines = clean.lines().map { it.trim() }.filter { it.isNotBlank() }
        val global24h = lines.any { parseTimeRange(it, tableHas24HourContext = false)?.uses24HourMarkers == true }

        val slots = mutableListOf<ParsedTimetableSlot>()
        val excluded = mutableListOf<ParsedTimetableSlot>()
        var currentSectionDay: Int? = null
        var nextId = 1L

        for (line in lines) {
            val inlineDay = detectDayInsideLine(line)
            val timeRange = parseTimeRange(line, tableHas24HourContext = global24h)

            // Pure day section header line (e.g., "Monday" or "सोमवार:")
            if (inlineDay != null && timeRange == null && line.split(Regex("\\s+")).size <= 2) {
                currentSectionDay = inlineDay
                continue
            }

            val resolvedDay = inlineDay ?: currentSectionDay
            val stripped = stripDayAndTimeFromLine(line)
            val exclusion = detectExclusion(stripped) ?: detectExclusion(line)

            if (stripped.isBlank() && timeRange == null) continue

            val (subject, room, instructor) = extractSubjectRoomInstructor(stripped.ifBlank { line })
            val reasons = mutableListOf<String>()
            if (resolvedDay == null) reasons += "Weekday missing"
            if (timeRange == null) reasons += "Time slot missing"
            if (timeRange?.isAmbiguous == true) reasons += "AM/PM not specified"
            if (subject.isBlank()) reasons += "Subject name missing"

            val confidence = when {
                resolvedDay == null || timeRange == null || subject.isBlank() -> TimetableSlotConfidence.LOW
                timeRange.isAmbiguous -> TimetableSlotConfidence.NEEDS_REVIEW
                else -> TimetableSlotConfidence.HIGH
            }

            val slot = ParsedTimetableSlot(
                id = nextId++,
                dayOfWeek = resolvedDay,
                subject = subject.ifBlank { "Untitled Class" },
                room = room,
                instructor = instructor,
                startMinutes = timeRange?.startMinutes,
                endMinutes = timeRange?.endMinutes,
                isTimeAmbiguous = timeRange?.isAmbiguous == true,
                uncertaintyReasons = reasons,
                isExcluded = exclusion != null,
                exclusionReason = exclusion,
                confidence = confidence,
                rawSourceText = line
            )
            if (slot.isExcluded) excluded += slot else slots += slot
        }

        val warnings = buildList {
            val ambCount = slots.count { it.isTimeAmbiguous }
            if (ambCount > 0) {
                add("$ambCount class(es) did not specify AM/PM and need quick confirmation.")
            }
            val missingCount = slots.count { it.dayOfWeek == null || it.startMinutes == null }
            if (missingCount > 0) {
                add("$missingCount item(s) are missing a weekday or time slot.")
            }
        }

        return TimetableParseOutput(
            slots = slots,
            excludedSlots = excluded,
            detectedOrientation = "Structured text",
            warnings = warnings
        )
    }

    private fun buildSlotFromCell(
        id: Long,
        dayOfWeek: Int,
        time: ParsedTimeRange,
        cellBlocks: List<OcrTextBlock>
    ): ParsedTimetableSlot? {
        val sortedText = cellBlocks
            .sortedWith(compareBy<OcrTextBlock> { it.box.top }.thenBy { it.box.left })
            .map { it.text.trim() }
            .filter { it.isNotEmpty() }
        if (sortedText.isEmpty()) return null

        val joined = sortedText.joinToString("\n")
        val exclusion = detectExclusion(joined)
        val (subject, room, instructor) = extractSubjectRoomInstructor(joined)
        val minConfidence = cellBlocks.minOfOrNull { it.confidence } ?: 1.0f

        val reasons = mutableListOf<String>()
        if (time.isAmbiguous) reasons += "AM/PM not specified"
        if (minConfidence < 0.72f) reasons += "Low OCR confidence"
        if (subject.isBlank()) reasons += "Subject unclear"

        val conf = when {
            subject.isBlank() || minConfidence < 0.55f -> TimetableSlotConfidence.LOW
            reasons.isNotEmpty() -> TimetableSlotConfidence.NEEDS_REVIEW
            else -> TimetableSlotConfidence.HIGH
        }

        return ParsedTimetableSlot(
            id = id,
            dayOfWeek = dayOfWeek,
            subject = subject.ifBlank { joined.lines().firstOrNull().orEmpty() },
            room = room,
            instructor = instructor,
            startMinutes = time.startMinutes,
            endMinutes = time.endMinutes,
            isTimeAmbiguous = time.isAmbiguous,
            uncertaintyReasons = reasons,
            isExcluded = exclusion != null,
            exclusionReason = exclusion,
            confidence = conf,
            rawSourceText = joined
        )
    }

    private fun groupBlocksIntoCells(
        blocks: List<OcrTextBlock>,
        colCenters: List<Float>,
        rowCenters: List<Float>
    ): Map<Pair<Int, Int>, List<OcrTextBlock>> {
        val result = linkedMapOf<Pair<Int, Int>, MutableList<OcrTextBlock>>()
        for (block in blocks) {
            val colIdx = colCenters.indices.minByOrNull { abs(colCenters[it] - block.box.centerX) } ?: continue
            val rowIdx = rowCenters.indices.minByOrNull { abs(rowCenters[it] - block.box.centerY) } ?: continue
            result.getOrPut(colIdx to rowIdx) { mutableListOf() } += block
        }
        return result
    }

    private fun spread(values: List<Float>): Float {
        if (values.size < 2) return 0f
        var lo = Float.MAX_VALUE
        var hi = -Float.MAX_VALUE
        for (v in values) {
            lo = min(lo, v)
            hi = max(hi, v)
        }
        return (hi - lo).coerceAtLeast(0f)
    }

    private fun detectDayInsideLine(line: String): Int? {
        val tokens = line.split(Regex("[|,;:/\\s()]+"))
        for (tok in tokens) {
            val d = parseDayOfWeek(tok)
            if (d != null && tok.length >= 2) return d
        }
        return null
    }

    private fun stripDayAndTimeFromLine(line: String): String {
        var out = timeRangeRegex.replace(line, " ")
        val firstToken = out.trim().split(Regex("[|,:;\\s]+")).firstOrNull().orEmpty()
        if (firstToken.length >= 2 && parseDayOfWeek(firstToken) != null) {
            out = out.trim().removePrefix(firstToken).trimStart(':', '-', '|', ',', ' ')
        }
        return out.replace(Regex("\\s*[|]+\\s*"), " | ").trim(' ', '|', '-', ':')
    }

    private fun detectExclusion(text: String): String? {
        for ((regex, reason) in exclusionKeywords) {
            if (regex.containsMatchIn(text)) return reason
        }
        return null
    }

    fun extractSubjectRoomInstructor(rawCell: String): Triple<String, String, String> {
        var text = rawCell.replace("\r\n", "\n").trim()
        var instructor = ""
        val instMatch = instructorPattern.find(text)
        if (instMatch != null) {
            instructor = instMatch.value.trim()
            text = text.removeRange(instMatch.range).trim()
        }
        var room = ""
        for (rp in roomPatterns) {
            val rm = rp.find(text)
            if (rm != null) {
                room = rm.value.trim()
                text = text.removeRange(rm.range).trim()
                break
            }
        }
        val subject = text
            .split('\n', '|')
            .map { it.trim(' ', '-', ',', '|', '(', ')') }
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return Triple(subject, room, instructor)
    }
}

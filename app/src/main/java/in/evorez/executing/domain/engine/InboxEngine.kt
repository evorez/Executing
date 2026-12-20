package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.domain.model.InboxItemKind
import `in`.evorez.executing.domain.model.InboxSourceType
import `in`.evorez.executing.domain.model.ShareDefaultDestination
import java.time.LocalDate
import java.time.LocalTime

data class SanitizedIncomingShare(
    val text: String,
    val note: String,
    val detectedUrl: String?,
    val suggestedKind: InboxItemKind,
    val wasTruncated: Boolean,
    val rawTitle: String = ""
)

data class InboxDuplicateCheckResult(
    val isDuplicate: Boolean,
    val matchingItem: InboxItemEntity?
)

enum class InboxFilter {
    ALL,
    TASKS,
    THOUGHTS,
    READ_LATER,
    LINKS,
    PINNED
}

data class SharedInboxPayload(
    val content: String,
    val note: String,
    val extractedUrl: String?,
    val suggestedKind: InboxItemKind,
    val isValid: Boolean
)

data class EveningReviewStepResult(
    val reviewedCount: Int,
    val totalCount: Int,
    val convertedToTaskCount: Int,
    val convertedToHabitCount: Int,
    val convertedToJournalCount: Int,
    val savedReadLaterCount: Int,
    val keptCount: Int,
    val deletedCount: Int
)

object InboxEngine {
    const val MAX_ITEM_CHARS = 8_000
    const val MAX_NOTE_CHARS = 16_000
    const val MAX_SHARE_PAYLOAD_CHARS = 32_000

    private val urlRegex = Regex(
        pattern = "(?i)\\bhttps?://[^\\s<>\"'\\])]+",
        option = RegexOption.IGNORE_CASE
    )
    private val controlCharRegex = Regex("[\\p{Cntrl}&&[^\\n\\t]]")

    /**
     * Strips dangerous control characters (preserving Unicode, emojis, Hindi/Devanagari, newlines, tabs)
     * and enforces safe bounded length. Never executes, downloads, or evaluates content.
     */
    fun sanitizeText(raw: String?, maxChars: Int = MAX_ITEM_CHARS): String {
        if (raw.isNullOrEmpty()) return ""
        val cleaned = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(controlCharRegex, "")
            .trim()
        return if (cleaned.length > maxChars) cleaned.substring(0, maxChars).trimEnd() else cleaned
    }

    /**
     * Extracts a safe http/https URL if present, without validating remotely or executing anything.
     * Rejects non-http(s) schemes like javascript:, file:, content:, intent:.
     */
    fun extractSafeHttpUrlOrNull(text: String): String? {
        val candidate = urlRegex.find(text)?.value?.trim()?.trimEnd('.', ',', ';', ')') ?: return null
        val lower = candidate.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
        if (candidate.length > 2048) return null
        return candidate
    }

    /**
     * Validates and sanitizes an untrusted Android ACTION_SEND payload.
     */
    fun sanitizeIncomingShare(
        rawText: String?,
        rawSubject: String?,
        mimeType: String?
    ): SanitizedIncomingShare? {
        val safeMime = mimeType?.trim()?.lowercase()
        if (safeMime != null && safeMime.isNotEmpty() &&
            !safeMime.startsWith("text/") &&
            safeMime != "*/*"
        ) {
            return null
        }

        val combinedRaw = buildString {
            val subj = rawSubject.orEmpty()
            val body = rawText.orEmpty()
            if (subj.isNotBlank() && !body.contains(subj.trim(), ignoreCase = true)) {
                append(subj.trim())
                if (body.isNotBlank()) append("\n")
            }
            append(body)
        }
        val wasTruncated = combinedRaw.length > MAX_SHARE_PAYLOAD_CHARS
        val bounded = if (wasTruncated) combinedRaw.substring(0, MAX_SHARE_PAYLOAD_CHARS) else combinedRaw
        val cleanText = sanitizeText(bounded, MAX_ITEM_CHARS)
        if (cleanText.isBlank()) return null

        val cleanTitle = sanitizeText(rawSubject, 300)
        val detectedUrl = extractSafeHttpUrlOrNull(cleanText)
        val kind = when {
            detectedUrl != null && cleanText.lines().size <= 3 -> InboxItemKind.LINK
            else -> InboxItemKind.THOUGHT
        }
        return SanitizedIncomingShare(
            text = cleanText,
            note = "",
            detectedUrl = detectedUrl,
            suggestedKind = kind,
            wasTruncated = wasTruncated,
            rawTitle = cleanTitle
        )
    }

    fun normalizeForComparison(text: String): String {
        val sb = StringBuilder(text.length)
        var lastSpace = true
        for (ch in text.trim()) {
            if (ch.isWhitespace()) {
                if (!lastSpace) {
                    sb.append(' ')
                    lastSpace = true
                }
            } else {
                sb.append(ch.lowercaseChar())
                lastSpace = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') sb.setLength(sb.length - 1)
        return sb.toString()
    }

    fun findDuplicate(
        candidateText: String,
        existingItems: List<InboxItemEntity>,
        ignoreItemId: Long = -1L
    ): InboxDuplicateCheckResult {
        val norm = normalizeForComparison(candidateText)
        if (norm.isEmpty()) return InboxDuplicateCheckResult(false, null)
        val match = existingItems.firstOrNull { item ->
            item.id != ignoreItemId && normalizeForComparison(item.content) == norm
        }
        return InboxDuplicateCheckResult(match != null, match)
    }

    fun filterItems(
        items: List<InboxItemEntity>,
        query: String,
        kindFilter: InboxItemKind? = null
    ): List<InboxItemEntity> {
        val trimmedQuery = query.trim()
        return items.asSequence()
            .filter { kindFilter == null || it.itemKind == kindFilter }
            .filter {
                trimmedQuery.isEmpty() ||
                    it.content.contains(trimmedQuery, ignoreCase = true) ||
                    it.note.contains(trimmedQuery, ignoreCase = true) ||
                    it.sourceLabel.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InboxItemEntity> { it.isPinned }
                    .thenByDescending { it.createdAtMillis }
                    .thenByDescending { it.id }
            )
            .toList()
    }

    fun shouldShowEveningReviewPrompt(
        eveningReviewEnabled: Boolean,
        inboxCount: Int,
        reviewTimeMinutes: Int,
        nowMinutes: Int,
        todayIso: String,
        lastPromptedDateIso: String,
        isFocusRunning: Boolean,
        quietHoursEnabled: Boolean,
        quietStartMinutes: Int,
        quietEndMinutes: Int
    ): Boolean {
        if (!eveningReviewEnabled) return false
        if (inboxCount <= 0) return false
        if (lastPromptedDateIso == todayIso) return false
        if (isFocusRunning) return false
        if (nowMinutes < reviewTimeMinutes.coerceIn(0, 1439)) return false
        if (quietHoursEnabled && isWithinQuietHours(nowMinutes, quietStartMinutes, quietEndMinutes)) {
            return false
        }
        return true
    }

    fun isWithinQuietHours(
        minuteOfDay: Int,
        quietStartMinutes: Int,
        quietEndMinutes: Int
    ): Boolean {
        val m = minuteOfDay.coerceIn(0, 1439)
        val start = quietStartMinutes.coerceIn(0, 1439)
        val end = quietEndMinutes.coerceIn(0, 1439)
        return if (start <= end) {
            m in start until end
        } else {
            m >= start || m < end
        }
    }

    fun resolveShareDefaultDestination(raw: String?): ShareDefaultDestination =
        ShareDefaultDestination.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: ShareDefaultDestination.ASK

    fun buildInboxEntity(
        rawContent: String,
        rawNote: String = "",
        sourceType: InboxSourceType = InboxSourceType.MANUAL,
        sourceLabel: String = "",
        preferredKind: InboxItemKind? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): InboxItemEntity? {
        val cleanContent = sanitizeText(rawContent, MAX_ITEM_CHARS)
        if (cleanContent.isBlank()) return null
        val cleanNote = sanitizeText(rawNote, MAX_NOTE_CHARS)
        val safeKind = preferredKind ?: when {
            extractSafeHttpUrlOrNull(cleanContent) != null && cleanContent.lines().size <= 3 -> InboxItemKind.LINK
            else -> InboxItemKind.THOUGHT
        }
        return InboxItemEntity(
            content = cleanContent,
            note = cleanNote,
            sourceType = sourceType,
            sourceLabel = sanitizeText(sourceLabel, 80),
            itemKind = safeKind,
            isPinned = false,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun extractSafeHttpUrl(text: String): String? = extractSafeHttpUrlOrNull(text)

    fun classify(rawText: String): InboxItemKind {
        val clean = sanitizeText(rawText)
        if (clean.isBlank()) return InboxItemKind.THOUGHT
        val url = extractSafeHttpUrlOrNull(clean)
        if (url != null) {
            return if (clean.lines().size <= 3) InboxItemKind.READ_LATER else InboxItemKind.LINK
        }
        val lower = clean.lowercase()
        val taskStarters = listOf(
            "buy ", "call ", "email ", "send ", "submit ", "prepare ", "finish ",
            "fix ", "check ", "schedule ", "book ", "pay ", "clean ", "review ",
            "complete ", "update ", "write ", "reply ", "follow up", "todo", "to-do"
        )
        return if (taskStarters.any { lower.startsWith(it) } || lower.contains(" tomorrow") || lower.contains(" today")) {
            InboxItemKind.TASK_DRAFT
        } else {
            InboxItemKind.THOUGHT
        }
    }

    fun splitMultilineCapture(rawText: String): List<String> {
        val clean = sanitizeText(rawText, MAX_SHARE_PAYLOAD_CHARS)
        if (clean.isBlank()) return emptyList()
        return clean.lines()
            .map { line ->
                line.trim()
                    .removePrefix("- [ ] ")
                    .removePrefix("- [x] ")
                    .removePrefix("- [X] ")
                    .removePrefix("* [ ] ")
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .removePrefix("• ")
                    .replace(Regex("^\\d+[.)]\\s+"), "")
                    .trim()
            }
            .filter { it.isNotBlank() }
    }

    fun extractSharedPayload(
        rawExtraText: String?,
        rawExtraSubject: String?
    ): SharedInboxPayload {
        val cleanBody = sanitizeText(rawExtraText, MAX_SHARE_PAYLOAD_CHARS)
        val cleanSubject = sanitizeText(rawExtraSubject, 300)
        if (cleanBody.isBlank() && cleanSubject.isBlank()) {
            return SharedInboxPayload("", "", null, InboxItemKind.THOUGHT, false)
        }
        val content = cleanBody.ifBlank { cleanSubject }
        val note = if (cleanSubject.isNotBlank() && cleanBody.isNotBlank() && !cleanBody.contains(cleanSubject)) {
            cleanSubject
        } else {
            ""
        }
        val url = extractSafeHttpUrlOrNull(content)
        val kind = if (url != null) InboxItemKind.READ_LATER else classify(content)
        return SharedInboxPayload(
            content = content,
            note = note,
            extractedUrl = url,
            suggestedKind = kind,
            isValid = true
        )
    }

    fun createItem(
        rawText: String,
        note: String = "",
        sourceType: InboxSourceType = InboxSourceType.MANUAL,
        sourceLabel: String = "",
        explicitKind: InboxItemKind? = null,
        existingItems: List<InboxItemEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): InboxItemEntity {
        val cleanContent = sanitizeText(rawText, MAX_ITEM_CHARS)
        val cleanNote = sanitizeText(note, MAX_NOTE_CHARS)
        val safeKind = explicitKind ?: classify(cleanContent)
        return InboxItemEntity(
            content = cleanContent,
            note = cleanNote,
            sourceType = sourceType,
            sourceLabel = sanitizeText(sourceLabel, 80),
            itemKind = safeKind,
            isPinned = false,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun filterAndSort(
        items: List<InboxItemEntity>,
        filter: InboxFilter,
        query: String
    ): List<InboxItemEntity> {
        val trimmedQuery = query.trim()
        return items.asSequence()
            .filter { item ->
                when (filter) {
                    InboxFilter.ALL -> true
                    InboxFilter.TASKS -> item.itemKind == InboxItemKind.TASK_DRAFT
                    InboxFilter.THOUGHTS -> item.itemKind == InboxItemKind.THOUGHT
                    InboxFilter.READ_LATER -> item.itemKind == InboxItemKind.READ_LATER
                    InboxFilter.LINKS -> item.itemKind == InboxItemKind.LINK || extractSafeHttpUrlOrNull(item.content) != null
                    InboxFilter.PINNED -> item.isPinned
                }
            }
            .filter {
                trimmedQuery.isEmpty() ||
                    it.content.contains(trimmedQuery, ignoreCase = true) ||
                    it.note.contains(trimmedQuery, ignoreCase = true) ||
                    it.sourceLabel.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<InboxItemEntity> { it.isPinned }
                    .thenByDescending { it.createdAtMillis }
                    .thenByDescending { it.id }
            )
            .toList()
    }

    fun formatRelativeCapturedTime(createdAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMillis - createdAtMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86_400L -> "${diffSec / 3600L}h ago"
            else -> "${diffSec / 86_400L}d ago"
        }
    }
}

package `in`.evorez.executing.domain.engine

import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.MarkdownExportScope
import `in`.evorez.executing.domain.model.MoodEmojis
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class MarkdownExportOptions(
    val includeFrontmatter: Boolean = true,
    val includeAudioLinks: Boolean = true,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY
)

data class GeneratedMarkdownDocument(
    val folderName: String, // "Daily", "Journal", "Weekly", "Monthly"
    val fileName: String,   // e.g. "2026-12-21.md"
    val content: String,
    val referencedAttachments: List<VoiceJournalAttachmentEntity> = emptyList()
) {
    val relativePath: String get() = "$folderName/$fileName"
    val sha256: String get() = MarkdownExportEngine.sha256Hex(content)
}

data class MarkdownExportDataset(
    val habits: List<HabitEntity>,
    val logs: List<HabitLogEntity>,
    val tasks: List<TaskEntity>,
    val focusSessions: List<FocusSessionEntity>,
    val journalEntries: List<JournalEntryEntity>,
    val voiceAttachments: List<VoiceJournalAttachmentEntity>,
    val reviews: List<ReviewRecordEntity>,
    val executionStreak: ExecutionStreakSummary,
    val protectionHistory: List<StreakProtectionRecord> = emptyList()
)

/**
 * Pure offline UTF-8 Obsidian-compatible Markdown exporter.
 * Preserves user Markdown inside journal bodies while escaping generated metadata,
 * frontmatter scalars, headings, and tags safely.
 */
object MarkdownExportEngine {

    private val FULL_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US)

    fun generateDocuments(
        scope: MarkdownExportScope,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions = MarkdownExportOptions(),
        targetDate: LocalDate = SystemExecutingClock.today(),
        rangeStart: LocalDate = targetDate.minusDays(6),
        rangeEnd: LocalDate = targetDate,
        singleEntryId: Long? = null
    ): List<GeneratedMarkdownDocument> {
        return when (scope) {
            MarkdownExportScope.SINGLE_ENTRY -> {
                val entry = dataset.journalEntries.firstOrNull { it.id == singleEntryId }
                    ?: dataset.journalEntries.firstOrNull { it.dateIso == targetDate.toString() }
                    ?: return emptyList()
                listOf(buildSingleJournalDoc(entry, dataset.voiceAttachments, options))
            }
            MarkdownExportScope.DAILY_JOURNAL -> {
                val iso = targetDate.toString()
                val dayEntries = dataset.journalEntries.filter { it.dateIso == iso }
                if (dayEntries.isEmpty()) emptyList()
                else listOf(buildDailyJournalDoc(targetDate, dayEntries, dataset.voiceAttachments, options))
            }
            MarkdownExportScope.DAILY_EXECUTION -> {
                listOf(buildDailyExecutionDoc(targetDate, dataset, options))
            }
            MarkdownExportScope.WEEKLY_REVIEW -> {
                listOf(buildWeeklyReviewDoc(targetDate, dataset, options))
            }
            MarkdownExportScope.MONTHLY_REVIEW -> {
                listOf(buildMonthlyReviewDoc(YearMonth.from(targetDate), dataset, options))
            }
            MarkdownExportScope.CUSTOM_RANGE -> {
                val start = if (rangeStart.isAfter(rangeEnd)) rangeEnd else rangeStart
                val end = if (rangeEnd.isBefore(rangeStart)) rangeStart else rangeEnd
                val docs = mutableListOf<GeneratedMarkdownDocument>()
                var cursor = start
                var count = 0
                while (!cursor.isAfter(end) && count < 90) {
                    docs += buildDailyExecutionDoc(cursor, dataset, options)
                    cursor = cursor.plusDays(1)
                    count++
                }
                docs
            }
            MarkdownExportScope.ALL_JOURNALS -> {
                dataset.journalEntries
                    .sortedWith(compareByDescending<JournalEntryEntity> { it.dateIso }.thenBy { it.id })
                    .map { entry -> buildSingleJournalDoc(entry, dataset.voiceAttachments, options) }
            }
            MarkdownExportScope.HABIT_HISTORY -> {
                listOf(buildHabitHistoryDoc(targetDate, dataset, options))
            }
            MarkdownExportScope.FOCUS_SUMMARY -> {
                listOf(buildFocusSummaryDoc(targetDate, dataset, options))
            }
        }
    }

    fun buildSingleJournalDoc(
        entry: JournalEntryEntity,
        allAttachments: List<VoiceJournalAttachmentEntity>,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val attachments = allAttachments.filter { it.journalEntryId == entry.id }
        val tags = parseTags(entry.tagsCsv)
        val parsedDate = runCatching { LocalDate.parse(entry.dateIso) }.getOrNull()
        val heading = buildString {
            append(if (entry.title.isNotBlank()) escapeInline(entry.title) else entry.style.displayName)
            if (parsedDate != null) append(" — ${parsedDate.format(FULL_DATE_FMT)}")
        }
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = buildList {
                    add("date" to entry.dateIso)
                    add("type" to "journal")
                    add("style" to entry.style.displayName)
                    entry.moodLevel?.let { add("mood" to "$it/5") }
                    if (tags.isNotEmpty()) add("tags" to "[${tags.joinToString(", ") { yamlScalar(it) }}]")
                    if (options.includeAudioLinks && attachments.isNotEmpty()) {
                        add("audio" to "[${attachments.joinToString(", ") { yamlScalar(safeAudioExportName(it)) }}]")
                    }
                }
            )
        }
        sb.append("# ").append(heading).append("\n\n")
        if (entry.moodLevel != null) {
            sb.append("**Mood:** ").append(MoodEmojis.emojiFor(entry.moodLevel))
                .append(" (").append(entry.moodLevel).append("/5)\n\n")
        }
        sb.append("## Journal\n\n")
        if (entry.content.isNotBlank()) {
            sb.append(entry.content.trimEnd()).append("\n\n")
        } else {
            sb.append("_No written text._\n\n")
        }
        if (options.includeAudioLinks && attachments.isNotEmpty()) {
            sb.append("## Voice Notes\n\n")
            attachments.forEach { att ->
                val audioName = safeAudioExportName(att)
                val dur = formatDurationShort(att.durationMs)
                sb.append("- ![[Attachments/").append(audioName).append("]] — ")
                    .append(escapeInline(att.title)).append(" (").append(dur).append(")\n")
            }
            sb.append("\n")
        }
        if (tags.isNotEmpty()) {
            sb.append("## Tags\n\n")
            sb.append(tags.joinToString(" ") { "#${sanitizeHashtag(it)}" }).append("\n")
        }
        val slug = sanitizeSlug(entry.title.ifBlank { entry.style.displayName })
        return GeneratedMarkdownDocument(
            folderName = "Journal",
            fileName = "${entry.dateIso}-${slug}-${entry.id.coerceAtLeast(1)}.md",
            content = sb.toString(),
            referencedAttachments = if (options.includeAudioLinks) attachments else emptyList()
        )
    }

    private fun buildDailyJournalDoc(
        date: LocalDate,
        dayEntries: List<JournalEntryEntity>,
        allAttachments: List<VoiceJournalAttachmentEntity>,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val iso = date.toString()
        val entryIds = dayEntries.map { it.id }.toSet()
        val attachments = allAttachments.filter { it.journalEntryId in entryIds || it.dateIso == iso }
        val allTags = dayEntries.flatMap { parseTags(it.tagsCsv) }.distinct()
        val avgMood = dayEntries.mapNotNull { it.moodLevel }.takeIf { it.isNotEmpty() }?.average()
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = buildList {
                    add("date" to iso)
                    add("type" to "daily-journal")
                    avgMood?.let { add("mood" to String.format(Locale.US, "%.1f", it)) }
                    if (allTags.isNotEmpty()) add("tags" to "[${allTags.joinToString(", ") { yamlScalar(it) }}]")
                    if (options.includeAudioLinks && attachments.isNotEmpty()) {
                        add("audio" to "[${attachments.joinToString(", ") { yamlScalar(safeAudioExportName(it)) }}]")
                    }
                }
            )
        }
        sb.append("# ").append(date.format(FULL_DATE_FMT)).append("\n\n")
        sb.append("## Journal\n\n")
        dayEntries.forEach { entry ->
            val heading = entry.title.ifBlank { entry.style.displayName }
            sb.append("### ").append(escapeInline(heading)).append("\n\n")
            if (entry.content.isNotBlank()) {
                sb.append(entry.content.trimEnd()).append("\n\n")
            }
            val entryAtts = attachments.filter { it.journalEntryId == entry.id }
            if (options.includeAudioLinks && entryAtts.isNotEmpty()) {
                entryAtts.forEach { att ->
                    sb.append("- ![[Attachments/").append(safeAudioExportName(att)).append("]] — ")
                        .append(escapeInline(att.title)).append(" (").append(formatDurationShort(att.durationMs)).append(")\n")
                }
                sb.append("\n")
            }
        }
        if (allTags.isNotEmpty()) {
            sb.append("## Tags\n\n")
            sb.append(allTags.joinToString(" ") { "#${sanitizeHashtag(it)}" }).append("\n")
        }
        return GeneratedMarkdownDocument(
            folderName = "Journal",
            fileName = "$iso-journal.md",
            content = sb.toString(),
            referencedAttachments = if (options.includeAudioLinks) attachments else emptyList()
        )
    }

    fun buildDailyExecutionDoc(
        date: LocalDate,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val iso = date.toString()
        val logsByHabit = dataset.logs.filter { it.dateIso == iso }.associateBy { it.habitId }
        val scheduledHabits = dataset.habits.filter { habit ->
            !habit.isArchived && HabitScheduleEngine.isScheduledOn(habit, date)
        }
        val completedCount = scheduledHabits.count { logsByHabit[it.id]?.state == HabitDayState.COMPLETED }
        val completionPct = if (scheduledHabits.isNotEmpty()) (completedCount * 100) / scheduledHabits.size else 0
        val dayTasks = dataset.tasks.filter { it.dateIso == iso }
        val focusMinutes = dataset.focusSessions
            .filter { it.dateIso == iso }
            .sumOf { it.elapsedSeconds } / 60
        val dayEntries = dataset.journalEntries.filter { it.dateIso == iso }
        val entryIds = dayEntries.map { it.id }.toSet()
        val dayAttachments = dataset.voiceAttachments.filter { it.journalEntryId in entryIds || it.dateIso == iso }
        val tags = dayEntries.flatMap { parseTags(it.tagsCsv) }.distinct()
        val mood = dayEntries.mapNotNull { it.moodLevel }.lastOrNull()
        val protectedMark = iso in dataset.executionStreak.rescuedDateIsos

        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = buildList {
                    add("date" to iso)
                    add("completion" to "$completionPct%")
                    add("focus_minutes" to "$focusMinutes")
                    add("streak" to "${dataset.executionStreak.currentExecutionStreak}")
                    if (protectedMark) add("streak_protected" to "true")
                    mood?.let { add("mood" to "$it/5") }
                    if (tags.isNotEmpty()) add("tags" to "[${tags.joinToString(", ") { yamlScalar(it) }}]")
                    if (options.includeAudioLinks && dayAttachments.isNotEmpty()) {
                        add("audio" to "[${dayAttachments.joinToString(", ") { yamlScalar(safeAudioExportName(it)) }}]")
                    }
                }
            )
        }

        sb.append("# ").append(date.format(FULL_DATE_FMT)).append("\n\n")
        sb.append("## Execution\n\n")
        sb.append("- **Completion:** ").append(completedCount).append(" / ").append(scheduledHabits.size)
            .append(" (").append(completionPct).append("%)\n")
        sb.append("- **Focus:** ").append(focusMinutes).append(" min\n")
        sb.append("- **Streak:** ").append(dataset.executionStreak.currentExecutionStreak).append(" days")
        if (protectedMark) sb.append(" _(Streak Protected)_")
        sb.append("\n\n")

        sb.append("## Habits\n\n")
        if (scheduledHabits.isEmpty()) {
            sb.append("_No scheduled habits for this day._\n\n")
        } else {
            scheduledHabits.forEach { habit ->
                val state = logsByHabit[habit.id]?.state
                val check = if (state == HabitDayState.COMPLETED) "x" else " "
                val suffix = when (state) {
                    HabitDayState.INTENTIONALLY_SKIPPED -> " _(skipped)_"
                    HabitDayState.PARTIALLY_COMPLETED -> " _(partial)_"
                    else -> ""
                }
                sb.append("- [").append(check).append("] ").append(escapeInline(habit.name)).append(suffix).append("\n")
            }
            sb.append("\n")
        }

        if (dayTasks.isNotEmpty()) {
            sb.append("## Priorities & Tasks\n\n")
            dayTasks.forEach { t ->
                val check = if (t.isCompleted) "x" else " "
                sb.append("- [").append(check).append("] ").append(escapeInline(t.title)).append("\n")
            }
            sb.append("\n")
        }

        sb.append("## Journal\n\n")
        val regularEntries = dayEntries.filterNot { it.isDailyDebrief }
        val debriefEntries = dayEntries.filter { it.isDailyDebrief }
        if (regularEntries.isEmpty()) {
            sb.append("_No journal note recorded._\n\n")
        } else {
            regularEntries.forEach { entry ->
                if (entry.title.isNotBlank()) {
                    sb.append("### ").append(escapeInline(entry.title)).append("\n\n")
                }
                if (entry.content.isNotBlank()) {
                    sb.append(entry.content.trimEnd()).append("\n\n")
                }
            }
        }
        if (options.includeAudioLinks && dayAttachments.isNotEmpty()) {
            sb.append("### Voice Notes\n\n")
            dayAttachments.forEach { att ->
                sb.append("- ![[Attachments/").append(safeAudioExportName(att)).append("]] — ")
                    .append(escapeInline(att.title)).append(" (").append(formatDurationShort(att.durationMs)).append(")\n")
            }
            sb.append("\n")
        }

        sb.append("## Reflection\n\n")
        if (debriefEntries.isEmpty()) {
            sb.append("_No daily reflection recorded._\n\n")
        } else {
            debriefEntries.forEach { d ->
                sb.append(d.content.trimEnd()).append("\n\n")
            }
        }

        if (tags.isNotEmpty()) {
            sb.append("## Tags\n\n")
            sb.append(tags.joinToString(" ") { "#${sanitizeHashtag(it)}" }).append("\n")
        }

        return GeneratedMarkdownDocument(
            folderName = "Daily",
            fileName = "$iso.md",
            content = sb.toString(),
            referencedAttachments = if (options.includeAudioLinks) dayAttachments else emptyList()
        )
    }

    private fun buildWeeklyReviewDoc(
        targetDate: LocalDate,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val weekStart = targetDate.with(TemporalAdjusters.previousOrSame(options.firstDayOfWeek))
        val weekEnd = weekStart.plusDays(6)
        val startIso = weekStart.toString()
        val endIso = weekEnd.toString()
        val weekLogs = dataset.logs.filter { it.dateIso in startIso..endIso }
        val completedLogs = weekLogs.count { it.state == HabitDayState.COMPLETED }
        val focusMin = dataset.focusSessions.filter { it.dateIso in startIso..endIso }.sumOf { it.elapsedSeconds } / 60
        val candidateWeekKeys = (0L..6L).flatMap { offset ->
            val d = weekStart.plusDays(offset)
            val isoWeek = d.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())
            val isoWeekYear = d.get(java.time.temporal.WeekFields.ISO.weekBasedYear())
            listOf(
                "${d.year}-W$isoWeek",
                "${d.year}-W${"%02d".format(Locale.US, isoWeek)}",
                "$isoWeekYear-W$isoWeek",
                "$isoWeekYear-W${"%02d".format(Locale.US, isoWeek)}"
            )
        }.toSet()
        val review = dataset.reviews.firstOrNull {
            it.reviewType == "WEEKLY" && it.periodKey in candidateWeekKeys
        }
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = listOf(
                    "week_start" to startIso,
                    "week_end" to endIso,
                    "type" to "weekly-review",
                    "completed_habits" to "$completedLogs",
                    "focus_minutes" to "$focusMin"
                )
            )
        }
        sb.append("# Weekly Review (${startIso} to ${endIso})\n\n")
        sb.append("## Execution Summary\n\n")
        sb.append("- **Completed Habit Logs:** ").append(completedLogs).append("\n")
        sb.append("- **Focus Time:** ").append(focusMin).append(" min\n")
        sb.append("- **Current Streak:** ").append(dataset.executionStreak.currentExecutionStreak).append(" days\n\n")
        if (review != null && review.reflectionText.isNotBlank()) {
            sb.append("## Reflection\n\n").append(review.reflectionText.trimEnd()).append("\n\n")
        }
        if (review != null && review.nextPrioritiesText.isNotBlank()) {
            sb.append("## Next Week Priorities\n\n").append(review.nextPrioritiesText.trimEnd()).append("\n\n")
        }
        return GeneratedMarkdownDocument(
            folderName = "Weekly",
            fileName = "${startIso}_to_${endIso}.md",
            content = sb.toString()
        )
    }

    private fun buildMonthlyReviewDoc(
        month: YearMonth,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val startIso = month.atDay(1).toString()
        val endIso = month.atEndOfMonth().toString()
        val monthLogs = dataset.logs.filter { it.dateIso in startIso..endIso }
        val completed = monthLogs.count { it.state == HabitDayState.COMPLETED }
        val activeDays = monthLogs.filter { it.state == HabitDayState.COMPLETED }.map { it.dateIso }.distinct().size
        val focusMin = dataset.focusSessions.filter { it.dateIso in startIso..endIso }.sumOf { it.elapsedSeconds } / 60
        val monthKey = month.toString()
        val review = dataset.reviews.firstOrNull { it.reviewType == "MONTHLY" && it.periodKey == monthKey }
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = listOf(
                    "month" to monthKey,
                    "type" to "monthly-review",
                    "active_days" to "$activeDays",
                    "completed_habits" to "$completed",
                    "focus_minutes" to "$focusMin"
                )
            )
        }
        sb.append("# Monthly Review — ").append(month).append("\n\n")
        sb.append("- **Active Execution Days:** ").append(activeDays).append(" / ").append(month.lengthOfMonth()).append("\n")
        sb.append("- **Habit Completions:** ").append(completed).append("\n")
        sb.append("- **Focus Time:** ").append(focusMin).append(" min\n\n")
        if (review != null && review.reflectionText.isNotBlank()) {
            sb.append("## Reflection\n\n").append(review.reflectionText.trimEnd()).append("\n\n")
        }
        if (review != null && review.nextPrioritiesText.isNotBlank()) {
            sb.append("## Next Month Priorities\n\n").append(review.nextPrioritiesText.trimEnd()).append("\n\n")
        }
        return GeneratedMarkdownDocument(
            folderName = "Monthly",
            fileName = "${month}.md",
            content = sb.toString()
        )
    }

    private fun buildHabitHistoryDoc(
        today: LocalDate,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = listOf(
                    "date" to today.toString(),
                    "type" to "habit-history",
                    "habit_count" to "${dataset.habits.size}"
                )
            )
        }
        sb.append("# Habit History\n\n")
        dataset.habits.forEach { habit ->
            val hLogs = dataset.logs.filter { it.habitId == habit.id }
            val habitRescued = if (habit.streakProtectionEnabled) {
                StreakFreezeEngine.protectedDatesForHabit(
                    habitId = habit.id,
                    history = dataset.protectionHistory,
                    fallbackProtectedIsos = dataset.executionStreak.rescuedDateIsos
                )
            } else {
                emptySet()
            }
            val stats = StreakCalculator.calculate(
                habit = habit,
                logs = hLogs,
                today = today,
                rescuedDateIsos = habitRescued
            )
            sb.append("## ").append(escapeInline(habit.name)).append("\n\n")
            sb.append("- **Current Streak:** ").append(stats.currentStreak).append(" days\n")
            sb.append("- **Longest Streak:** ").append(stats.longestStreak).append(" days\n")
            sb.append("- **Completion Rate:** ").append(stats.completionRatePercent).append("% (")
                .append(stats.totalCompleted).append("/").append(stats.totalScheduled).append(")\n\n")
        }
        return GeneratedMarkdownDocument(
            folderName = "Weekly",
            fileName = "habit-history-${today}.md",
            content = sb.toString()
        )
    }

    private fun buildFocusSummaryDoc(
        today: LocalDate,
        dataset: MarkdownExportDataset,
        options: MarkdownExportOptions
    ): GeneratedMarkdownDocument {
        val totalMin = dataset.focusSessions.sumOf { it.elapsedSeconds } / 60
        val sb = StringBuilder()
        if (options.includeFrontmatter) {
            appendFrontmatter(
                sb = sb,
                entries = listOf(
                    "date" to today.toString(),
                    "type" to "focus-summary",
                    "total_focus_minutes" to "$totalMin",
                    "sessions" to "${dataset.focusSessions.size}"
                )
            )
        }
        sb.append("# Focus Summary\n\n")
        sb.append("- **Total Sessions:** ").append(dataset.focusSessions.size).append("\n")
        sb.append("- **Total Focus Time:** ").append(totalMin).append(" min\n\n")
        dataset.focusSessions
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
            .take(60)
            .forEach { (dateIso, sessions) ->
                val dayMin = sessions.sumOf { it.elapsedSeconds } / 60
                sb.append("## ").append(dateIso).append(" — ").append(dayMin).append(" min\n\n")
                sessions.forEach { s ->
                    val label = s.label.ifBlank { s.mode.name.lowercase().replaceFirstChar { it.uppercase() } }
                    sb.append("- ").append(escapeInline(label)).append(" · ").append(s.elapsedSeconds / 60).append(" min")
                        .append(if (s.completed) " (completed)" else " (partial)").append("\n")
                }
                sb.append("\n")
            }
        return GeneratedMarkdownDocument(
            folderName = "Weekly",
            fileName = "focus-summary-${today}.md",
            content = sb.toString()
        )
    }

    private fun appendFrontmatter(sb: StringBuilder, entries: List<Pair<String, String>>) {
        sb.append("---\n")
        entries.forEach { (k, v) ->
            sb.append(k).append(": ").append(v).append("\n")
        }
        sb.append("---\n\n")
    }

    private fun yamlScalar(raw: String): String {
        val clean = raw.replace("\r", " ").replace("\n", " ").replace("\"", "\\\"")
        return "\"$clean\""
    }

    fun escapeInline(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("[", "\\[")
            .replace("]", "\\]")
            .replace("<", "\\<")
            .replace(">", "\\>")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
    }

    fun safeAudioExportName(attachment: VoiceJournalAttachmentEntity): String {
        val base = attachment.title.ifBlank { "voice_note_${attachment.id}" }
            .replace(Regex("[^\\p{L}\\p{N}._-]"), "_")
            .trim('_')
            .ifBlank { "voice_note" }
        return "${attachment.dateIso}_${base}_${attachment.id.coerceAtLeast(1)}.m4a"
    }

    private fun sanitizeSlug(raw: String): String =
        raw.lowercase(Locale.getDefault())
            .replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), "-")
            .trim('-')
            .take(40)
            .ifBlank { "note" }

    private fun sanitizeHashtag(raw: String): String =
        raw.trim().replace(Regex("[^\\p{L}\\p{N}_-]"), "_").ifBlank { "tag" }

    private fun parseTags(csv: String): List<String> =
        csv.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.distinct()

    private fun formatDurationShort(durationMs: Long): String {
        val sec = (durationMs.coerceAtLeast(0L) / 1000L)
        return "%02d:%02d".format(Locale.US, sec / 60L, sec % 60L)
    }

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

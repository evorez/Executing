package `in`.evorez.executing.data.security

import `in`.evorez.executing.data.backup.BackupDataBody
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.SelectiveCryptoContext
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.platform.security.SelectiveEncryptionConfig
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * Selective field-level protector for sensitive user-authored text.
 *
 * Binds AES-256-GCM AAD to `(table, field, stableRecordKey)` to prevent ciphertext substitution
 * between records, handles legitimate plaintext starting with `execenc:v1:`, and never
 * overwrites unreadable encrypted fields.
 */
class SelectiveFieldProtector(
    private val engine: SelectiveCryptoEngine = SelectiveCryptoEngine(),
    private val encryptionEnabledProvider: () -> Boolean = {
        SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION
    }
) {
    companion object {
        const val UNREADABLE_PLACEHOLDER = "[Protected content unavailable — original preserved]"

        val CTX_JOURNAL_TITLE = SelectiveCryptoContext("journal_entries", "title")
        val CTX_JOURNAL_CONTENT = SelectiveCryptoContext("journal_entries", "content")
        val CTX_JOURNAL_TAGS = SelectiveCryptoContext("journal_entries", "tagsCsv")
        val CTX_JOURNAL_PROMPT = SelectiveCryptoContext("journal_entries", "promptUsed")

        val CTX_REVIEW_REFLECTION = SelectiveCryptoContext("review_records", "reflectionText")
        val CTX_REVIEW_PRIORITIES = SelectiveCryptoContext("review_records", "nextPrioritiesText")

        val CTX_HABIT_LOG_NOTE = SelectiveCryptoContext("habit_logs", "note")
        val CTX_TRACKER_LOG_NOTE = SelectiveCryptoContext("tracker_logs", "note")

        val CTX_HABIT_NOTES = SelectiveCryptoContext("habits", "notes")
        val CTX_HABIT_DESC = SelectiveCryptoContext("habits", "description")
        val CTX_HABIT_COMMITMENT = SelectiveCryptoContext("habits", "commitmentText")
        val CTX_VOICE_TRANSCRIPT = SelectiveCryptoContext("voice_journal_attachments", "title")
        val CTX_COMMITMENT_TEXT = SelectiveCryptoContext("commitment_challenges", "commitmentText")
        val CTX_BOOK_HL_TEXT = SelectiveCryptoContext("book_highlights", "selectedText")
        val CTX_BOOK_HL_NOTE = SelectiveCryptoContext("book_highlights", "note")
        val CTX_BOOK_BM_TITLE = SelectiveCryptoContext("book_bookmarks", "title")
        val CTX_BOOK_BM_SNIPPET = SelectiveCryptoContext("book_bookmarks", "previewSnippet")
        val CTX_TASK_NOTES = SelectiveCryptoContext("tasks", "notes")
        val CTX_GOAL_NOTES = SelectiveCryptoContext("goals", "notes")
        val CTX_GOAL_DESC = SelectiveCryptoContext("goals", "description")
        val CTX_BLOCK_NOTES = SelectiveCryptoContext("planner_blocks", "notes")
        val CTX_INBOX_CONTENT = SelectiveCryptoContext("inbox_items", "content")
        val CTX_INBOX_NOTE = SelectiveCryptoContext("inbox_items", "note")
        val CTX_TT_BATCH_NAME = SelectiveCryptoContext("timetable_batches", "name")
        val CTX_TT_ENTRY_SUBJECT = SelectiveCryptoContext("timetable_entries", "subject")
        val CTX_TT_ENTRY_ROOM = SelectiveCryptoContext("timetable_entries", "room")
        val CTX_TT_ENTRY_INSTRUCTOR = SelectiveCryptoContext("timetable_entries", "instructor")
        val CTX_TT_ENTRY_NOTES = SelectiveCryptoContext("timetable_entries", "notes")
        val CTX_TT_OV_SUBJECT = SelectiveCryptoContext("timetable_occurrence_overrides", "overrideSubject")
        val CTX_TT_OV_ROOM = SelectiveCryptoContext("timetable_occurrence_overrides", "overrideRoom")
        val CTX_TT_OV_INSTRUCTOR = SelectiveCryptoContext("timetable_occurrence_overrides", "overrideInstructor")

        fun journalKey(entry: JournalEntryEntity): String = "id=${entry.id}|c=${entry.createdAtMillis}"
        fun reviewKey(record: ReviewRecordEntity): String = "${record.reviewType}:${record.periodKey}"
        fun habitLogKey(log: HabitLogEntity): String = "h=${log.habitId}:d=${log.dateIso}"
        fun trackerLogKey(log: TrackerLogEntity): String = "t=${log.trackerId}:d=${log.dateIso}"
        fun habitKey(habit: HabitEntity): String = "id=${habit.id}|c=${habit.createdAtMillis}"
        fun taskKey(task: TaskEntity): String = "id=${task.id}|c=${task.createdAtMillis}"
        fun goalKey(goal: GoalEntity): String = "id=${goal.id}|c=${goal.createdAtMillis}"
        fun blockKey(block: PlannerBlockEntity): String = "id=${block.id}|c=${block.createdAtMillis}"
        fun inboxKey(item: InboxItemEntity): String = "id=${item.id}|c=${item.createdAtMillis}"
        fun timetableBatchKey(batch: TimetableBatchEntity): String = "id=${batch.id}|c=${batch.createdAtMillis}"
        fun timetableEntryKey(entry: TimetableEntryEntity): String = "id=${entry.id}|c=${entry.createdAtMillis}"
        fun timetableOverrideKey(ov: TimetableOccurrenceOverrideEntity): String = "e=${ov.entryId}:d=${ov.dateIso}"
        fun voiceAttachmentKey(att: VoiceJournalAttachmentEntity): String = "id=${att.id}|c=${att.createdAtMillis}"
        fun commitmentKey(c: CommitmentChallengeEntity): String = "id=${c.id}|h=${c.habitId}|d=${c.missedDateIso}"
        fun bookHighlightKey(h: `in`.evorez.executing.data.db.BookHighlightEntity): String = "id=${h.id}|b=${h.bookId}|c=${h.createdAtMillis}"
        fun bookBookmarkKey(b: `in`.evorez.executing.data.db.BookBookmarkEntity): String = "id=${b.id}|b=${b.bookId}|c=${b.createdAtMillis}"
    }

    val isEncryptionEnabled: Boolean
        get() = encryptionEnabledProvider()

    private val unreadableRecordKeys: MutableSet<String> =
        Collections.newSetFromMap(ConcurrentHashMap())

    fun isRecordMarkedUnreadable(table: String, id: Long): Boolean {
        if (id <= 0L) return false
        return unreadableRecordKeys.contains("$table:$id")
    }

    private fun markUnreadable(table: String, id: Long) {
        if (id > 0L) unreadableRecordKeys.add("$table:$id")
    }

    private fun clearUnreadable(table: String, id: Long) {
        if (id > 0L) unreadableRecordKeys.remove("$table:$id")
    }

    fun clearUnreadableMarkers() {
        unreadableRecordKeys.clear()
    }

    fun protectString(
        value: String,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean = false,
        existingStoredRaw: String? = null
    ): String {
        if (!isEncryptionEnabled || value.isEmpty()) return value
        if (existingStoredRaw != null &&
            value == existingStoredRaw &&
            SelectiveCryptoEngine.looksLikeEnvelopeStructure(value)
        ) {
            return value
        }
        return engine.encryptUserPlaintext(
            plaintext = value,
            context = context,
            hasExistingEncryptedData = hasExistingEncryptedData
        )
    }

    fun protectNullableString(
        value: String?,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean = false,
        existingStoredRaw: String? = null
    ): String? {
        value ?: return null
        return protectString(value, context, hasExistingEncryptedData, existingStoredRaw)
    }

    fun unprotectString(
        value: String,
        context: SelectiveCryptoContext,
        recordTable: String? = null,
        recordId: Long = 0L
    ): String {
        if (!SelectiveCryptoEngine.isEncryptedPayload(value)) return value
        if (!isEncryptionEnabled && !SelectiveCryptoEngine.looksLikeEnvelopeStructure(value)) {
            return value
        }
        return when (val res = engine.decrypt(value, context)) {
            is DecryptResult.Plaintext -> res.value
            is DecryptResult.Failed -> {
                if (recordTable != null && recordId > 0L) {
                    markUnreadable(recordTable, recordId)
                }
                UNREADABLE_PLACEHOLDER
            }
        }
    }

    fun unprotectNullableString(
        value: String?,
        context: SelectiveCryptoContext,
        recordTable: String? = null,
        recordId: Long = 0L
    ): String? {
        value ?: return null
        return unprotectString(value, context, recordTable, recordId)
    }

    private fun strictUnprotectString(value: String, context: SelectiveCryptoContext): String {
        if (!SelectiveCryptoEngine.isEncryptedPayload(value)) return value
        if (!isEncryptionEnabled && !SelectiveCryptoEngine.looksLikeEnvelopeStructure(value)) {
            return value
        }
        return when (val res = engine.decrypt(value, context)) {
            is DecryptResult.Plaintext -> res.value
            is DecryptResult.Failed -> throw IllegalStateException(
                "Unable to decrypt ${context.table}.${context.field} (${res.reason}) for portable export. Existing encrypted data was left untouched.",
                res.cause
            )
        }
    }

    private fun strictUnprotectNullableString(value: String?, context: SelectiveCryptoContext): String? {
        value ?: return null
        return strictUnprotectString(value, context)
    }

    // --- Journal & Daily Debrief ---

    fun protectJournalEntry(
        entry: JournalEntryEntity,
        existingRaw: JournalEntryEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): JournalEntryEntity {
        if (!isEncryptionEnabled) return entry
        if (existingRaw != null && isRecordMarkedUnreadable("journal_entries", entry.id)) {
            return existingRaw.copy(
                dateIso = entry.dateIso,
                style = entry.style,
                moodLevel = entry.moodLevel,
                isDailyDebrief = entry.isDailyDebrief,
                updatedAtMillis = entry.updatedAtMillis
            )
        }
        val key = journalKey(entry)
        return entry.copy(
            title = protectString(entry.title, CTX_JOURNAL_TITLE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.title),
            content = protectString(entry.content, CTX_JOURNAL_CONTENT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.content),
            tagsCsv = protectString(entry.tagsCsv, CTX_JOURNAL_TAGS.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.tagsCsv),
            promptUsed = protectNullableString(entry.promptUsed, CTX_JOURNAL_PROMPT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.promptUsed)
        )
    }

    fun unprotectJournalEntry(entry: JournalEntryEntity): JournalEntryEntity {
        val hasAnyEncrypted = SelectiveCryptoEngine.isEncryptedPayload(entry.title) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.content) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.tagsCsv) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.promptUsed)
        if (!hasAnyEncrypted) return entry

        clearUnreadable("journal_entries", entry.id)
        val key = journalKey(entry)
        return entry.copy(
            title = unprotectString(entry.title, CTX_JOURNAL_TITLE.copy(recordKey = key), "journal_entries", entry.id),
            content = unprotectString(entry.content, CTX_JOURNAL_CONTENT.copy(recordKey = key), "journal_entries", entry.id),
            tagsCsv = unprotectString(entry.tagsCsv, CTX_JOURNAL_TAGS.copy(recordKey = key), "journal_entries", entry.id),
            promptUsed = unprotectNullableString(entry.promptUsed, CTX_JOURNAL_PROMPT.copy(recordKey = key), "journal_entries", entry.id)
        )
    }

    // --- Weekly / Monthly Reviews ---

    fun protectReviewRecord(
        record: ReviewRecordEntity,
        existingRaw: ReviewRecordEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): ReviewRecordEntity {
        if (!isEncryptionEnabled) return record
        if (existingRaw != null && isRecordMarkedUnreadable("review_records", record.id)) {
            return existingRaw.copy(
                summaryJson = record.summaryJson,
                updatedAtMillis = record.updatedAtMillis
            )
        }
        val key = reviewKey(record)
        return record.copy(
            reflectionText = protectString(record.reflectionText, CTX_REVIEW_REFLECTION.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.reflectionText),
            nextPrioritiesText = protectString(record.nextPrioritiesText, CTX_REVIEW_PRIORITIES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.nextPrioritiesText)
        )
    }

    fun unprotectReviewRecord(record: ReviewRecordEntity): ReviewRecordEntity {
        val hasAnyEncrypted = SelectiveCryptoEngine.isEncryptedPayload(record.reflectionText) ||
            SelectiveCryptoEngine.isEncryptedPayload(record.nextPrioritiesText)
        if (!hasAnyEncrypted) return record

        clearUnreadable("review_records", record.id)
        val key = reviewKey(record)
        return record.copy(
            reflectionText = unprotectString(record.reflectionText, CTX_REVIEW_REFLECTION.copy(recordKey = key), "review_records", record.id),
            nextPrioritiesText = unprotectString(record.nextPrioritiesText, CTX_REVIEW_PRIORITIES.copy(recordKey = key), "review_records", record.id)
        )
    }

    // --- Sensitive Notes on Logs, Habits, Tasks, Goals, Planner Blocks ---

    fun protectHabitLog(
        log: HabitLogEntity,
        existingRaw: HabitLogEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): HabitLogEntity {
        if (!isEncryptionEnabled) return log
        if (existingRaw != null && isRecordMarkedUnreadable("habit_logs", log.id)) {
            return existingRaw.copy(
                state = log.state,
                recordedValue = log.recordedValue,
                updatedAtMillis = log.updatedAtMillis
            )
        }
        val key = habitLogKey(log)
        return log.copy(
            note = protectString(log.note, CTX_HABIT_LOG_NOTE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.note)
        )
    }

    fun unprotectHabitLog(log: HabitLogEntity): HabitLogEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(log.note)) return log
        clearUnreadable("habit_logs", log.id)
        val key = habitLogKey(log)
        return log.copy(
            note = unprotectString(log.note, CTX_HABIT_LOG_NOTE.copy(recordKey = key), "habit_logs", log.id)
        )
    }

    fun protectTrackerLog(
        log: TrackerLogEntity,
        existingRaw: TrackerLogEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): TrackerLogEntity {
        if (!isEncryptionEnabled) return log
        if (existingRaw != null && isRecordMarkedUnreadable("tracker_logs", log.id)) {
            return existingRaw.copy(
                value = log.value,
                updatedAtMillis = log.updatedAtMillis
            )
        }
        val key = trackerLogKey(log)
        return log.copy(
            note = protectString(log.note, CTX_TRACKER_LOG_NOTE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.note)
        )
    }

    fun unprotectTrackerLog(log: TrackerLogEntity): TrackerLogEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(log.note)) return log
        clearUnreadable("tracker_logs", log.id)
        val key = trackerLogKey(log)
        return log.copy(
            note = unprotectString(log.note, CTX_TRACKER_LOG_NOTE.copy(recordKey = key), "tracker_logs", log.id)
        )
    }

    fun protectHabit(
        habit: HabitEntity,
        existingRaw: HabitEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): HabitEntity {
        if (!isEncryptionEnabled) return habit
        if (existingRaw != null && isRecordMarkedUnreadable("habits", habit.id)) {
            return habit.copy(notes = existingRaw.notes, description = existingRaw.description, commitmentText = existingRaw.commitmentText)
        }
        val key = habitKey(habit)
        return habit.copy(
            notes = protectString(habit.notes, CTX_HABIT_NOTES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.notes),
            description = protectString(habit.description, CTX_HABIT_DESC.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.description),
            commitmentText = protectString(habit.commitmentText, CTX_HABIT_COMMITMENT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.commitmentText)
        )
    }

    fun unprotectHabit(habit: HabitEntity): HabitEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(habit.notes) ||
            SelectiveCryptoEngine.isEncryptedPayload(habit.description) ||
            SelectiveCryptoEngine.isEncryptedPayload(habit.commitmentText)
        if (!hasAny) return habit
        clearUnreadable("habits", habit.id)
        val key = habitKey(habit)
        return habit.copy(
            notes = unprotectString(habit.notes, CTX_HABIT_NOTES.copy(recordKey = key), "habits", habit.id),
            description = unprotectString(habit.description, CTX_HABIT_DESC.copy(recordKey = key), "habits", habit.id),
            commitmentText = unprotectString(habit.commitmentText, CTX_HABIT_COMMITMENT.copy(recordKey = key), "habits", habit.id)
        )
    }

    fun protectTask(
        task: TaskEntity,
        existingRaw: TaskEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): TaskEntity {
        if (!isEncryptionEnabled) return task
        if (existingRaw != null && isRecordMarkedUnreadable("tasks", task.id)) {
            return task.copy(notes = existingRaw.notes)
        }
        val key = taskKey(task)
        return task.copy(
            notes = protectString(task.notes, CTX_TASK_NOTES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.notes)
        )
    }

    fun unprotectTask(task: TaskEntity): TaskEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(task.notes)) return task
        clearUnreadable("tasks", task.id)
        val key = taskKey(task)
        return task.copy(
            notes = unprotectString(task.notes, CTX_TASK_NOTES.copy(recordKey = key), "tasks", task.id)
        )
    }

    fun protectGoal(
        goal: GoalEntity,
        existingRaw: GoalEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): GoalEntity {
        if (!isEncryptionEnabled) return goal
        if (existingRaw != null && isRecordMarkedUnreadable("goals", goal.id)) {
            return goal.copy(notes = existingRaw.notes, description = existingRaw.description)
        }
        val key = goalKey(goal)
        return goal.copy(
            notes = protectString(goal.notes, CTX_GOAL_NOTES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.notes),
            description = protectString(goal.description, CTX_GOAL_DESC.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.description)
        )
    }

    fun unprotectGoal(goal: GoalEntity): GoalEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(goal.notes) ||
            SelectiveCryptoEngine.isEncryptedPayload(goal.description)
        if (!hasAny) return goal
        clearUnreadable("goals", goal.id)
        val key = goalKey(goal)
        return goal.copy(
            notes = unprotectString(goal.notes, CTX_GOAL_NOTES.copy(recordKey = key), "goals", goal.id),
            description = unprotectString(goal.description, CTX_GOAL_DESC.copy(recordKey = key), "goals", goal.id)
        )
    }

    fun protectPlannerBlock(
        block: PlannerBlockEntity,
        existingRaw: PlannerBlockEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): PlannerBlockEntity {
        if (!isEncryptionEnabled) return block
        if (existingRaw != null && isRecordMarkedUnreadable("planner_blocks", block.id)) {
            return block.copy(notes = existingRaw.notes)
        }
        val key = blockKey(block)
        return block.copy(
            notes = protectString(block.notes, CTX_BLOCK_NOTES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.notes)
        )
    }

    fun unprotectPlannerBlock(block: PlannerBlockEntity): PlannerBlockEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(block.notes)) return block
        clearUnreadable("planner_blocks", block.id)
        val key = blockKey(block)
        return block.copy(
            notes = unprotectString(block.notes, CTX_BLOCK_NOTES.copy(recordKey = key), "planner_blocks", block.id)
        )
    }

    fun protectInboxItem(
        item: InboxItemEntity,
        existingRaw: InboxItemEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): InboxItemEntity {
        if (!isEncryptionEnabled) return item
        if (existingRaw != null && isRecordMarkedUnreadable("inbox_items", item.id)) {
            return item.copy(content = existingRaw.content, note = existingRaw.note)
        }
        val key = inboxKey(item)
        return item.copy(
            content = protectString(item.content, CTX_INBOX_CONTENT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.content),
            note = protectString(item.note, CTX_INBOX_NOTE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.note)
        )
    }

    fun unprotectInboxItem(item: InboxItemEntity): InboxItemEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(item.content) ||
            SelectiveCryptoEngine.isEncryptedPayload(item.note)
        if (!hasAny) return item
        clearUnreadable("inbox_items", item.id)
        val key = inboxKey(item)
        return item.copy(
            content = unprotectString(item.content, CTX_INBOX_CONTENT.copy(recordKey = key), "inbox_items", item.id),
            note = unprotectString(item.note, CTX_INBOX_NOTE.copy(recordKey = key), "inbox_items", item.id)
        )
    }

    fun protectTimetableBatch(
        batch: TimetableBatchEntity,
        existingRaw: TimetableBatchEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): TimetableBatchEntity {
        if (!isEncryptionEnabled) return batch
        if (existingRaw != null && isRecordMarkedUnreadable("timetable_batches", batch.id)) {
            return batch.copy(name = existingRaw.name)
        }
        val key = timetableBatchKey(batch)
        return batch.copy(
            name = protectString(batch.name, CTX_TT_BATCH_NAME.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.name)
        )
    }

    fun unprotectTimetableBatch(batch: TimetableBatchEntity): TimetableBatchEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(batch.name)) return batch
        clearUnreadable("timetable_batches", batch.id)
        val key = timetableBatchKey(batch)
        return batch.copy(
            name = unprotectString(batch.name, CTX_TT_BATCH_NAME.copy(recordKey = key), "timetable_batches", batch.id)
        )
    }

    fun protectTimetableEntry(
        entry: TimetableEntryEntity,
        existingRaw: TimetableEntryEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): TimetableEntryEntity {
        if (!isEncryptionEnabled) return entry
        if (existingRaw != null && isRecordMarkedUnreadable("timetable_entries", entry.id)) {
            return entry.copy(
                subject = existingRaw.subject,
                room = existingRaw.room,
                instructor = existingRaw.instructor,
                notes = existingRaw.notes
            )
        }
        val key = timetableEntryKey(entry)
        return entry.copy(
            subject = protectString(entry.subject, CTX_TT_ENTRY_SUBJECT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.subject),
            room = protectString(entry.room, CTX_TT_ENTRY_ROOM.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.room),
            instructor = protectString(entry.instructor, CTX_TT_ENTRY_INSTRUCTOR.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.instructor),
            notes = protectString(entry.notes, CTX_TT_ENTRY_NOTES.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.notes)
        )
    }

    fun unprotectTimetableEntry(entry: TimetableEntryEntity): TimetableEntryEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(entry.subject) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.room) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.instructor) ||
            SelectiveCryptoEngine.isEncryptedPayload(entry.notes)
        if (!hasAny) return entry
        clearUnreadable("timetable_entries", entry.id)
        val key = timetableEntryKey(entry)
        return entry.copy(
            subject = unprotectString(entry.subject, CTX_TT_ENTRY_SUBJECT.copy(recordKey = key), "timetable_entries", entry.id),
            room = unprotectString(entry.room, CTX_TT_ENTRY_ROOM.copy(recordKey = key), "timetable_entries", entry.id),
            instructor = unprotectString(entry.instructor, CTX_TT_ENTRY_INSTRUCTOR.copy(recordKey = key), "timetable_entries", entry.id),
            notes = unprotectString(entry.notes, CTX_TT_ENTRY_NOTES.copy(recordKey = key), "timetable_entries", entry.id)
        )
    }

    fun protectTimetableOverride(
        ov: TimetableOccurrenceOverrideEntity,
        existingRaw: TimetableOccurrenceOverrideEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): TimetableOccurrenceOverrideEntity {
        if (!isEncryptionEnabled) return ov
        if (existingRaw != null && isRecordMarkedUnreadable("timetable_occurrence_overrides", ov.id)) {
            return ov.copy(
                overrideSubject = existingRaw.overrideSubject,
                overrideRoom = existingRaw.overrideRoom,
                overrideInstructor = existingRaw.overrideInstructor
            )
        }
        val key = timetableOverrideKey(ov)
        return ov.copy(
            overrideSubject = protectNullableString(ov.overrideSubject, CTX_TT_OV_SUBJECT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.overrideSubject),
            overrideRoom = protectNullableString(ov.overrideRoom, CTX_TT_OV_ROOM.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.overrideRoom),
            overrideInstructor = protectNullableString(ov.overrideInstructor, CTX_TT_OV_INSTRUCTOR.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.overrideInstructor)
        )
    }

    fun unprotectTimetableOverride(ov: TimetableOccurrenceOverrideEntity): TimetableOccurrenceOverrideEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(ov.overrideSubject) ||
            SelectiveCryptoEngine.isEncryptedPayload(ov.overrideRoom) ||
            SelectiveCryptoEngine.isEncryptedPayload(ov.overrideInstructor)
        if (!hasAny) return ov
        clearUnreadable("timetable_occurrence_overrides", ov.id)
        val key = timetableOverrideKey(ov)
        return ov.copy(
            overrideSubject = unprotectNullableString(ov.overrideSubject, CTX_TT_OV_SUBJECT.copy(recordKey = key), "timetable_occurrence_overrides", ov.id),
            overrideRoom = unprotectNullableString(ov.overrideRoom, CTX_TT_OV_ROOM.copy(recordKey = key), "timetable_occurrence_overrides", ov.id),
            overrideInstructor = unprotectNullableString(ov.overrideInstructor, CTX_TT_OV_INSTRUCTOR.copy(recordKey = key), "timetable_occurrence_overrides", ov.id)
        )
    }

    fun protectVoiceAttachment(
        att: VoiceJournalAttachmentEntity,
        existingRaw: VoiceJournalAttachmentEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): VoiceJournalAttachmentEntity {
        if (!isEncryptionEnabled) return att
        if (existingRaw != null && isRecordMarkedUnreadable("voice_journal_attachments", att.id)) {
            return att.copy(title = existingRaw.title)
        }
        val key = voiceAttachmentKey(att)
        return att.copy(
            title = protectString(att.title, CTX_VOICE_TRANSCRIPT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.title)
        )
    }

    fun unprotectVoiceAttachment(att: VoiceJournalAttachmentEntity): VoiceJournalAttachmentEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(att.title)) return att
        clearUnreadable("voice_journal_attachments", att.id)
        val key = voiceAttachmentKey(att)
        return att.copy(
            title = unprotectString(att.title, CTX_VOICE_TRANSCRIPT.copy(recordKey = key), "voice_journal_attachments", att.id)
        )
    }

    fun protectCommitmentChallenge(
        c: CommitmentChallengeEntity,
        existingRaw: CommitmentChallengeEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): CommitmentChallengeEntity {
        if (!isEncryptionEnabled) return c
        if (existingRaw != null && isRecordMarkedUnreadable("commitment_challenges", c.id)) {
            return c.copy(commitmentText = existingRaw.commitmentText)
        }
        val key = commitmentKey(c)
        return c.copy(
            commitmentText = protectString(c.commitmentText, CTX_COMMITMENT_TEXT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.commitmentText)
        )
    }

    fun unprotectCommitmentChallenge(c: CommitmentChallengeEntity): CommitmentChallengeEntity {
        if (!SelectiveCryptoEngine.isEncryptedPayload(c.commitmentText)) return c
        clearUnreadable("commitment_challenges", c.id)
        val key = commitmentKey(c)
        return c.copy(
            commitmentText = unprotectString(c.commitmentText, CTX_COMMITMENT_TEXT.copy(recordKey = key), "commitment_challenges", c.id)
        )
    }

    fun protectBookHighlight(
        item: `in`.evorez.executing.data.db.BookHighlightEntity,
        existingRaw: `in`.evorez.executing.data.db.BookHighlightEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): `in`.evorez.executing.data.db.BookHighlightEntity {
        if (!isEncryptionEnabled) return item
        if (existingRaw != null && isRecordMarkedUnreadable("book_highlights", item.id)) {
            return item.copy(selectedText = existingRaw.selectedText, note = existingRaw.note)
        }
        val key = bookHighlightKey(item)
        return item.copy(
            selectedText = protectString(item.selectedText, CTX_BOOK_HL_TEXT.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.selectedText),
            note = protectString(item.note, CTX_BOOK_HL_NOTE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.note)
        )
    }

    fun unprotectBookHighlight(item: `in`.evorez.executing.data.db.BookHighlightEntity): `in`.evorez.executing.data.db.BookHighlightEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(item.selectedText) ||
            SelectiveCryptoEngine.isEncryptedPayload(item.note)
        if (!hasAny) return item
        clearUnreadable("book_highlights", item.id)
        val key = bookHighlightKey(item)
        return item.copy(
            selectedText = unprotectString(item.selectedText, CTX_BOOK_HL_TEXT.copy(recordKey = key), "book_highlights", item.id),
            note = unprotectString(item.note, CTX_BOOK_HL_NOTE.copy(recordKey = key), "book_highlights", item.id)
        )
    }

    fun protectBookBookmark(
        item: `in`.evorez.executing.data.db.BookBookmarkEntity,
        existingRaw: `in`.evorez.executing.data.db.BookBookmarkEntity? = null,
        hasExistingEncryptedData: Boolean = false
    ): `in`.evorez.executing.data.db.BookBookmarkEntity {
        if (!isEncryptionEnabled) return item
        if (existingRaw != null && isRecordMarkedUnreadable("book_bookmarks", item.id)) {
            return item.copy(title = existingRaw.title, previewSnippet = existingRaw.previewSnippet)
        }
        val key = bookBookmarkKey(item)
        return item.copy(
            title = protectString(item.title, CTX_BOOK_BM_TITLE.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.title),
            previewSnippet = protectString(item.previewSnippet, CTX_BOOK_BM_SNIPPET.copy(recordKey = key), hasExistingEncryptedData, existingRaw?.previewSnippet)
        )
    }

    fun unprotectBookBookmark(item: `in`.evorez.executing.data.db.BookBookmarkEntity): `in`.evorez.executing.data.db.BookBookmarkEntity {
        val hasAny = SelectiveCryptoEngine.isEncryptedPayload(item.title) ||
            SelectiveCryptoEngine.isEncryptedPayload(item.previewSnippet)
        if (!hasAny) return item
        clearUnreadable("book_bookmarks", item.id)
        val key = bookBookmarkKey(item)
        return item.copy(
            title = unprotectString(item.title, CTX_BOOK_BM_TITLE.copy(recordKey = key), "book_bookmarks", item.id),
            previewSnippet = unprotectString(item.previewSnippet, CTX_BOOK_BM_SNIPPET.copy(recordKey = key), "book_bookmarks", item.id)
        )
    }

    // --- Portable Backup Export / Destination Re-Encryption ---

    /**
     * Converts local storage records into readable logical plaintext records for portable backups.
     * Never copies device-bound `execenc:v1:` ciphertext; throws if any record cannot be decrypted.
     */
    fun unprotectDataBodyForPortableExport(body: BackupDataBody): BackupDataBody {
        return body.copy(
            goals = body.goals.map { g ->
                val key = goalKey(g)
                g.copy(
                    notes = strictUnprotectString(g.notes, CTX_GOAL_NOTES.copy(recordKey = key)),
                    description = strictUnprotectString(g.description, CTX_GOAL_DESC.copy(recordKey = key))
                )
            },
            habits = body.habits.map { h ->
                val key = habitKey(h)
                h.copy(
                    notes = strictUnprotectString(h.notes, CTX_HABIT_NOTES.copy(recordKey = key)),
                    description = strictUnprotectString(h.description, CTX_HABIT_DESC.copy(recordKey = key)),
                    commitmentText = strictUnprotectString(h.commitmentText, CTX_HABIT_COMMITMENT.copy(recordKey = key))
                )
            },
            habitLogs = body.habitLogs.map { l ->
                val key = habitLogKey(l)
                l.copy(note = strictUnprotectString(l.note, CTX_HABIT_LOG_NOTE.copy(recordKey = key)))
            },
            tasks = body.tasks.map { t ->
                val key = taskKey(t)
                t.copy(notes = strictUnprotectString(t.notes, CTX_TASK_NOTES.copy(recordKey = key)))
            },
            plannerBlocks = body.plannerBlocks.map { b ->
                val key = blockKey(b)
                b.copy(notes = strictUnprotectString(b.notes, CTX_BLOCK_NOTES.copy(recordKey = key)))
            },
            journalEntries = body.journalEntries.map { j ->
                val key = journalKey(j)
                j.copy(
                    title = strictUnprotectString(j.title, CTX_JOURNAL_TITLE.copy(recordKey = key)),
                    content = strictUnprotectString(j.content, CTX_JOURNAL_CONTENT.copy(recordKey = key)),
                    tagsCsv = strictUnprotectString(j.tagsCsv, CTX_JOURNAL_TAGS.copy(recordKey = key)),
                    promptUsed = strictUnprotectNullableString(j.promptUsed, CTX_JOURNAL_PROMPT.copy(recordKey = key))
                )
            },
            trackerLogs = body.trackerLogs.map { tl ->
                val key = trackerLogKey(tl)
                tl.copy(note = strictUnprotectString(tl.note, CTX_TRACKER_LOG_NOTE.copy(recordKey = key)))
            },
            reviewRecords = body.reviewRecords.map { r ->
                val key = reviewKey(r)
                r.copy(
                    reflectionText = strictUnprotectString(r.reflectionText, CTX_REVIEW_REFLECTION.copy(recordKey = key)),
                    nextPrioritiesText = strictUnprotectString(r.nextPrioritiesText, CTX_REVIEW_PRIORITIES.copy(recordKey = key))
                )
            },
            inboxItems = body.inboxItems.map { item ->
                val key = inboxKey(item)
                item.copy(
                    content = strictUnprotectString(item.content, CTX_INBOX_CONTENT.copy(recordKey = key)),
                    note = strictUnprotectString(item.note, CTX_INBOX_NOTE.copy(recordKey = key))
                )
            },
            timetableBatches = body.timetableBatches.map { batch ->
                val key = timetableBatchKey(batch)
                batch.copy(
                    name = strictUnprotectString(batch.name, CTX_TT_BATCH_NAME.copy(recordKey = key))
                )
            },
            timetableEntries = body.timetableEntries.map { entry ->
                val key = timetableEntryKey(entry)
                entry.copy(
                    subject = strictUnprotectString(entry.subject, CTX_TT_ENTRY_SUBJECT.copy(recordKey = key)),
                    room = strictUnprotectString(entry.room, CTX_TT_ENTRY_ROOM.copy(recordKey = key)),
                    instructor = strictUnprotectString(entry.instructor, CTX_TT_ENTRY_INSTRUCTOR.copy(recordKey = key)),
                    notes = strictUnprotectString(entry.notes, CTX_TT_ENTRY_NOTES.copy(recordKey = key))
                )
            },
            timetableOverrides = body.timetableOverrides.map { ov ->
                val key = timetableOverrideKey(ov)
                ov.copy(
                    overrideSubject = strictUnprotectNullableString(ov.overrideSubject, CTX_TT_OV_SUBJECT.copy(recordKey = key)),
                    overrideRoom = strictUnprotectNullableString(ov.overrideRoom, CTX_TT_OV_ROOM.copy(recordKey = key)),
                    overrideInstructor = strictUnprotectNullableString(ov.overrideInstructor, CTX_TT_OV_INSTRUCTOR.copy(recordKey = key))
                )
            },
            voiceJournalAttachments = body.voiceJournalAttachments.map { att ->
                val key = voiceAttachmentKey(att)
                att.copy(
                    title = strictUnprotectString(att.title, CTX_VOICE_TRANSCRIPT.copy(recordKey = key))
                )
            },
            commitmentChallenges = body.commitmentChallenges.map { c ->
                val key = commitmentKey(c)
                c.copy(
                    commitmentText = strictUnprotectString(c.commitmentText, CTX_COMMITMENT_TEXT.copy(recordKey = key))
                )
            },
            bookHighlights = body.bookHighlights.map { h ->
                val key = bookHighlightKey(h)
                h.copy(
                    selectedText = strictUnprotectString(h.selectedText, CTX_BOOK_HL_TEXT.copy(recordKey = key)),
                    note = strictUnprotectString(h.note, CTX_BOOK_HL_NOTE.copy(recordKey = key))
                )
            },
            bookBookmarks = body.bookBookmarks.map { b ->
                val key = bookBookmarkKey(b)
                b.copy(
                    title = strictUnprotectString(b.title, CTX_BOOK_BM_TITLE.copy(recordKey = key)),
                    previewSnippet = strictUnprotectString(b.previewSnippet, CTX_BOOK_BM_SNIPPET.copy(recordKey = key))
                )
            }
        )
    }

    /**
     * Re-encrypts readable portable backup records using this destination device's own Keystore
     * key when selective encryption is active; returns plaintext unchanged while gated off.
     */
    fun protectDataBodyForLocalStorage(
        body: BackupDataBody,
        hasExistingEncryptedData: Boolean = false
    ): BackupDataBody {
        if (!isEncryptionEnabled) return body
        return body.copy(
            goals = body.goals.map { protectGoal(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            habits = body.habits.map { protectHabit(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            habitLogs = body.habitLogs.map { protectHabitLog(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            tasks = body.tasks.map { protectTask(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            plannerBlocks = body.plannerBlocks.map { protectPlannerBlock(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            journalEntries = body.journalEntries.map { protectJournalEntry(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            trackerLogs = body.trackerLogs.map { protectTrackerLog(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            reviewRecords = body.reviewRecords.map { protectReviewRecord(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            inboxItems = body.inboxItems.map { protectInboxItem(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            timetableBatches = body.timetableBatches.map { protectTimetableBatch(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            timetableEntries = body.timetableEntries.map { protectTimetableEntry(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            timetableOverrides = body.timetableOverrides.map { protectTimetableOverride(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            voiceJournalAttachments = body.voiceJournalAttachments.map { protectVoiceAttachment(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            commitmentChallenges = body.commitmentChallenges.map { protectCommitmentChallenge(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            bookHighlights = body.bookHighlights.map { protectBookHighlight(it, hasExistingEncryptedData = hasExistingEncryptedData) },
            bookBookmarks = body.bookBookmarks.map { protectBookBookmark(it, hasExistingEncryptedData = hasExistingEncryptedData) }
        )
    }
}

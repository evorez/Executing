package `in`.evorez.executing.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CommitmentChallengeDao {
    @Query("SELECT * FROM commitment_challenges ORDER BY triggeredAtMillis DESC, id DESC")
    fun observeAllChallenges(): Flow<List<CommitmentChallengeEntity>>

    @Query("SELECT * FROM commitment_challenges ORDER BY triggeredAtMillis DESC, id DESC")
    suspend fun getAllChallenges(): List<CommitmentChallengeEntity>

    @Query("SELECT * FROM commitment_challenges WHERE habitId = :habitId AND missedDateIso = :missedDateIso LIMIT 1")
    suspend fun getForHabitAndDate(habitId: Long, missedDateIso: String): CommitmentChallengeEntity?

    @Query("SELECT * FROM commitment_challenges WHERE id = :id LIMIT 1")
    suspend fun getChallenge(id: Long): CommitmentChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: CommitmentChallengeEntity): Long

    @Update
    suspend fun update(item: CommitmentChallengeEntity)

    @Transaction
    suspend fun upsert(item: CommitmentChallengeEntity): Long {
        val existingById = if (item.id > 0L) getChallenge(item.id) else null
        val existing = existingById ?: getForHabitAndDate(item.habitId, item.missedDateIso)
        if (existing != null) {
            update(item.copy(id = existing.id))
            return existing.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        val fallback = getForHabitAndDate(item.habitId, item.missedDateIso)
        return if (fallback != null) {
            update(item.copy(id = fallback.id))
            fallback.id
        } else -1L
    }

    @Transaction
    suspend fun insertAll(items: List<CommitmentChallengeEntity>) {
        items.forEach { upsert(it) }
    }

    @Query("DELETE FROM commitment_challenges WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GuidedProgramDao {
    @Query("SELECT * FROM guided_program_enrollments ORDER BY startedAtMillis DESC, id DESC")
    fun observeAllEnrollments(): Flow<List<GuidedProgramEnrollmentEntity>>

    @Query("SELECT * FROM guided_program_enrollments ORDER BY startedAtMillis DESC, id DESC")
    suspend fun getAllEnrollments(): List<GuidedProgramEnrollmentEntity>

    @Query("SELECT * FROM guided_program_enrollments WHERE id = :id LIMIT 1")
    suspend fun getEnrollment(id: Long): GuidedProgramEnrollmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: GuidedProgramEnrollmentEntity): Long

    @Update
    suspend fun update(item: GuidedProgramEnrollmentEntity)

    @Transaction
    suspend fun upsert(item: GuidedProgramEnrollmentEntity): Long {
        if (item.id > 0L && getEnrollment(item.id) != null) {
            update(item)
            return item.id
        }
        val inserted = insertIgnore(item)
        if (inserted != -1L) return inserted
        update(item)
        return item.id
    }

    @Transaction
    suspend fun insertAll(items: List<GuidedProgramEnrollmentEntity>) {
        items.forEach { upsert(it) }
    }

    @Query("DELETE FROM guided_program_enrollments WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RewardLedgerDao {
    @Query("SELECT * FROM reward_ledger ORDER BY createdAtMillis DESC")
    fun observeAllEntries(): Flow<List<RewardLedgerEntryEntity>>

    @Query("SELECT * FROM reward_ledger ORDER BY createdAtMillis DESC")
    suspend fun getAllEntries(): List<RewardLedgerEntryEntity>

    @Query("SELECT * FROM reward_ledger WHERE ledgerKey = :ledgerKey LIMIT 1")
    suspend fun getEntry(ledgerKey: String): RewardLedgerEntryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entry: RewardLedgerEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: RewardLedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<RewardLedgerEntryEntity>)

    @Query("UPDATE reward_ledger SET isRevoked = :revoked, updatedAtMillis = :updatedAtMillis WHERE ledgerKey = :ledgerKey")
    suspend fun setRevoked(ledgerKey: String, revoked: Boolean, updatedAtMillis: Long)
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM book_reading_states ORDER BY lastOpenedAtMillis DESC")
    fun observeAllReadingStates(): Flow<List<BookReadingStateEntity>>

    @Query("SELECT * FROM book_reading_states")
    suspend fun getAllReadingStates(): List<BookReadingStateEntity>

    @Query("SELECT * FROM book_reading_states WHERE bookId = :bookId LIMIT 1")
    suspend fun getReadingState(bookId: String): BookReadingStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingState(state: BookReadingStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReadingStates(states: List<BookReadingStateEntity>)

    @Query("UPDATE book_reading_states SET lastOpenedAtMillis = NULL, anchorSectionId = '', anchorParagraphIndex = 0, anchorCharOffset = 0, progressPercent = 0.0, isCompleted = 0, completedAtMillis = NULL WHERE bookId = :bookId")
    suspend fun markUnread(bookId: String)

    @Query("UPDATE book_reading_states SET lastOpenedAtMillis = NULL")
    suspend fun clearReadingHistory()

    @Query("SELECT * FROM book_highlights ORDER BY createdAtMillis DESC")
    fun observeAllHighlights(): Flow<List<BookHighlightEntity>>

    @Query("SELECT * FROM book_highlights WHERE bookId = :bookId ORDER BY createdAtMillis DESC")
    fun observeHighlightsForBook(bookId: String): Flow<List<BookHighlightEntity>>

    @Query("SELECT * FROM book_highlights")
    suspend fun getAllHighlights(): List<BookHighlightEntity>

    @Query("SELECT * FROM book_highlights WHERE id = :id LIMIT 1")
    suspend fun getHighlight(id: Long): BookHighlightEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHighlightIgnore(item: BookHighlightEntity): Long

    @Update
    suspend fun updateHighlight(item: BookHighlightEntity)

    @Transaction
    suspend fun upsertHighlight(item: BookHighlightEntity): Long {
        if (item.id > 0L && getHighlight(item.id) != null) {
            updateHighlight(item)
            return item.id
        }
        val inserted = insertHighlightIgnore(item)
        if (inserted != -1L) return inserted
        updateHighlight(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllHighlights(items: List<BookHighlightEntity>) {
        items.forEach { upsertHighlight(it) }
    }

    @Query("DELETE FROM book_highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Long)

    @Query("SELECT * FROM book_bookmarks ORDER BY createdAtMillis DESC")
    fun observeAllBookmarks(): Flow<List<BookBookmarkEntity>>

    @Query("SELECT * FROM book_bookmarks WHERE bookId = :bookId ORDER BY createdAtMillis DESC")
    fun observeBookmarksForBook(bookId: String): Flow<List<BookBookmarkEntity>>

    @Query("SELECT * FROM book_bookmarks")
    suspend fun getAllBookmarks(): List<BookBookmarkEntity>

    @Query("SELECT * FROM book_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: Long): BookBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmarkIgnore(item: BookBookmarkEntity): Long

    @Update
    suspend fun updateBookmark(item: BookBookmarkEntity)

    @Transaction
    suspend fun upsertBookmark(item: BookBookmarkEntity): Long {
        if (item.id > 0L && getBookmark(item.id) != null) {
            updateBookmark(item)
            return item.id
        }
        val inserted = insertBookmarkIgnore(item)
        if (inserted != -1L) return inserted
        updateBookmark(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllBookmarks(items: List<BookBookmarkEntity>) {
        items.forEach { upsertBookmark(it) }
    }

    @Query("DELETE FROM book_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM book_reading_sessions ORDER BY startedAtMillis DESC")
    fun observeAllReadingSessions(): Flow<List<BookReadingSessionEntity>>

    @Query("SELECT * FROM book_reading_sessions")
    suspend fun getAllReadingSessions(): List<BookReadingSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingSession(session: BookReadingSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReadingSessions(sessions: List<BookReadingSessionEntity>)

    @Query("DELETE FROM book_reading_sessions")
    suspend fun clearReadingSessions()

    @Query("SELECT * FROM book_applied_actions ORDER BY createdAtMillis DESC")
    fun observeAllAppliedActions(): Flow<List<BookAppliedActionEntity>>

    @Query("SELECT * FROM book_applied_actions")
    suspend fun getAllAppliedActions(): List<BookAppliedActionEntity>

    @Query("SELECT * FROM book_applied_actions WHERE bookId = :bookId AND lessonKey = :lessonKey LIMIT 1")
    suspend fun findAppliedAction(bookId: String, lessonKey: String): BookAppliedActionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAppliedActionIgnore(action: BookAppliedActionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllAppliedActions(actions: List<BookAppliedActionEntity>)
}

@Dao
interface DiaryDao {
    // --- Notebooks ---
    @Query("SELECT * FROM diary_notebooks ORDER BY isPinned DESC, sortOrder ASC, lastActivityAtMillis DESC")
    fun observeAllNotebooks(): Flow<List<DiaryNotebookEntity>>

    @Query("SELECT * FROM diary_notebooks")
    suspend fun getAllNotebooks(): List<DiaryNotebookEntity>

    @Query("SELECT * FROM diary_notebooks WHERE id = :id LIMIT 1")
    suspend fun getNotebook(id: Long): DiaryNotebookEntity?

    @Query("SELECT * FROM diary_notebooks WHERE slug = :slug LIMIT 1")
    suspend fun getNotebookBySlug(slug: String): DiaryNotebookEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotebookIgnore(notebook: DiaryNotebookEntity): Long

    @Update
    suspend fun updateNotebook(notebook: DiaryNotebookEntity)

    @Transaction
    suspend fun upsertNotebook(notebook: DiaryNotebookEntity): Long {
        if (notebook.id > 0L && getNotebook(notebook.id) != null) {
            updateNotebook(notebook)
            return notebook.id
        }
        val inserted = insertNotebookIgnore(notebook)
        if (inserted != -1L) return inserted
        updateNotebook(notebook)
        return notebook.id
    }

    @Transaction
    suspend fun insertAllNotebooks(items: List<DiaryNotebookEntity>) {
        items.forEach { upsertNotebook(it) }
    }

    @Query("DELETE FROM diary_notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: Long)

    // --- Entry Metadata ---
    @Query("SELECT * FROM diary_entry_meta")
    fun observeAllEntryMeta(): Flow<List<DiaryEntryMetaEntity>>

    @Query("SELECT * FROM diary_entry_meta")
    suspend fun getAllEntryMeta(): List<DiaryEntryMetaEntity>

    @Query("SELECT * FROM diary_entry_meta WHERE journalEntryId = :entryId LIMIT 1")
    suspend fun getEntryMeta(entryId: Long): DiaryEntryMetaEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntryMetaIgnore(meta: DiaryEntryMetaEntity): Long

    @Update
    suspend fun updateEntryMeta(meta: DiaryEntryMetaEntity)

    @Transaction
    suspend fun upsertEntryMeta(meta: DiaryEntryMetaEntity) {
        if (getEntryMeta(meta.journalEntryId) != null) {
            updateEntryMeta(meta)
        } else {
            val inserted = insertEntryMetaIgnore(meta)
            if (inserted == -1L) updateEntryMeta(meta)
        }
    }

    @Transaction
    suspend fun insertAllEntryMeta(items: List<DiaryEntryMetaEntity>) {
        items.forEach { upsertEntryMeta(it) }
    }

    @Query("UPDATE diary_entry_meta SET notebookId = :targetNotebookId, updatedAtMillis = :nowMillis WHERE notebookId = :sourceNotebookId")
    suspend fun reassignEntriesNotebook(sourceNotebookId: Long, targetNotebookId: Long, nowMillis: Long)

    // --- Photo / Polaroid Attachments ---
    @Query("SELECT * FROM diary_attachments ORDER BY sortOrder ASC, createdAtMillis ASC")
    fun observeAllAttachments(): Flow<List<DiaryAttachmentEntity>>

    @Query("SELECT * FROM diary_attachments")
    suspend fun getAllAttachments(): List<DiaryAttachmentEntity>

    @Query("SELECT * FROM diary_attachments WHERE journalEntryId = :entryId ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getAttachmentsForEntry(entryId: Long): List<DiaryAttachmentEntity>

    @Query("SELECT * FROM diary_attachments WHERE id = :id LIMIT 1")
    suspend fun getAttachment(id: Long): DiaryAttachmentEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttachmentIgnore(item: DiaryAttachmentEntity): Long

    @Update
    suspend fun updateAttachment(item: DiaryAttachmentEntity)

    @Transaction
    suspend fun upsertAttachment(item: DiaryAttachmentEntity): Long {
        if (item.id > 0L && getAttachment(item.id) != null) {
            updateAttachment(item)
            return item.id
        }
        val inserted = insertAttachmentIgnore(item)
        if (inserted != -1L) return inserted
        updateAttachment(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllAttachments(items: List<DiaryAttachmentEntity>) {
        items.forEach { upsertAttachment(it) }
    }

    @Query("DELETE FROM diary_attachments WHERE id = :id")
    suspend fun deleteAttachment(id: Long)

    // --- Stickers & Stationery Decorations ---
    @Query("SELECT * FROM diary_decorations ORDER BY zIndex ASC, id ASC")
    fun observeAllDecorations(): Flow<List<DiaryDecorationEntity>>

    @Query("SELECT * FROM diary_decorations")
    suspend fun getAllDecorations(): List<DiaryDecorationEntity>

    @Query("SELECT * FROM diary_decorations WHERE id = :id LIMIT 1")
    suspend fun getDecoration(id: Long): DiaryDecorationEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDecorationIgnore(item: DiaryDecorationEntity): Long

    @Update
    suspend fun updateDecoration(item: DiaryDecorationEntity)

    @Transaction
    suspend fun upsertDecoration(item: DiaryDecorationEntity): Long {
        if (item.id > 0L && getDecoration(item.id) != null) {
            updateDecoration(item)
            return item.id
        }
        val inserted = insertDecorationIgnore(item)
        if (inserted != -1L) return inserted
        updateDecoration(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllDecorations(items: List<DiaryDecorationEntity>) {
        items.forEach { upsertDecoration(it) }
    }

    @Query("DELETE FROM diary_decorations WHERE id = :id")
    suspend fun deleteDecoration(id: Long)

    // --- Sketches ---
    @Query("SELECT * FROM diary_sketches ORDER BY pageIndex ASC, id ASC")
    fun observeAllSketches(): Flow<List<DiarySketchEntity>>

    @Query("SELECT * FROM diary_sketches")
    suspend fun getAllSketches(): List<DiarySketchEntity>

    @Query("SELECT * FROM diary_sketches WHERE id = :id LIMIT 1")
    suspend fun getSketch(id: Long): DiarySketchEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSketchIgnore(item: DiarySketchEntity): Long

    @Update
    suspend fun updateSketch(item: DiarySketchEntity)

    @Transaction
    suspend fun upsertSketch(item: DiarySketchEntity): Long {
        if (item.id > 0L && getSketch(item.id) != null) {
            updateSketch(item)
            return item.id
        }
        val inserted = insertSketchIgnore(item)
        if (inserted != -1L) return inserted
        updateSketch(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllSketches(items: List<DiarySketchEntity>) {
        items.forEach { upsertSketch(it) }
    }

    @Query("DELETE FROM diary_sketches WHERE id = :id")
    suspend fun deleteSketch(id: Long)

    // --- Bookmarks ---
    @Query("SELECT * FROM diary_bookmarks ORDER BY createdAtMillis DESC")
    fun observeAllBookmarks(): Flow<List<DiaryBookmarkEntity>>

    @Query("SELECT * FROM diary_bookmarks")
    suspend fun getAllBookmarks(): List<DiaryBookmarkEntity>

    @Query("SELECT * FROM diary_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: Long): DiaryBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmarkIgnore(item: DiaryBookmarkEntity): Long

    @Update
    suspend fun updateBookmark(item: DiaryBookmarkEntity)

    @Transaction
    suspend fun upsertBookmark(item: DiaryBookmarkEntity): Long {
        if (item.id > 0L && getBookmark(item.id) != null) {
            updateBookmark(item)
            return item.id
        }
        val inserted = insertBookmarkIgnore(item)
        if (inserted != -1L) return inserted
        updateBookmark(item)
        return item.id
    }

    @Transaction
    suspend fun insertAllBookmarks(items: List<DiaryBookmarkEntity>) {
        items.forEach { upsertBookmark(it) }
    }

    @Query("DELETE FROM diary_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    // --- Custom Templates ---
    @Query("SELECT * FROM diary_templates ORDER BY name ASC")
    fun observeAllTemplates(): Flow<List<DiaryTemplateEntity>>

    @Query("SELECT * FROM diary_templates")
    suspend fun getAllTemplates(): List<DiaryTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: DiaryTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTemplates(items: List<DiaryTemplateEntity>)

    @Query("DELETE FROM diary_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    // --- Recoverable Drafts ---
    @Query("SELECT * FROM diary_drafts ORDER BY updatedAtMillis DESC")
    fun observeAllDrafts(): Flow<List<DiaryDraftEntity>>

    @Query("SELECT * FROM diary_drafts")
    suspend fun getAllDrafts(): List<DiaryDraftEntity>

    @Query("SELECT * FROM diary_drafts WHERE draftKey = :key LIMIT 1")
    suspend fun getDraft(key: String): DiaryDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: DiaryDraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDrafts(items: List<DiaryDraftEntity>)

    @Query("DELETE FROM diary_drafts WHERE draftKey = :key")
    suspend fun deleteDraft(key: String)
}

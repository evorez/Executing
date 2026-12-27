package `in`.evorez.executing.ui
import android.os.SystemClock
import androidx.lifecycle.viewModelScope
import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.domain.engine.GuidedProgramEngine
import `in`.evorez.executing.domain.model.FocusModeType
import `in`.evorez.executing.domain.model.BookApplyActionType
import `in`.evorez.executing.domain.model.BookContent
import `in`.evorez.executing.domain.model.FocusSessionPhase
import `in`.evorez.executing.domain.model.GoalHorizon
import `in`.evorez.executing.domain.model.HabitType
import `in`.evorez.executing.domain.model.JournalStyle
import `in`.evorez.executing.domain.model.ReaderPreferencesState
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Moved out of ExecutingViewModel by scripts/split_viewmodel.py: same package, so every
// call site keeps resolving without an import.

internal fun ExecutingViewModel.markBookUnread(bookId: String) {
    viewModelScope.launch {
        repo.markBookUnread(bookId)
        _messages.tryEmit("Book reset to unread")
    }
}
internal fun ExecutingViewModel.clearLibraryReadingHistory() {
    viewModelScope.launch {
        repo.clearReadingHistory()
        _messages.tryEmit("Reading history cleared")
    }
}
internal fun ExecutingViewModel.saveBookHighlight(highlight: BookHighlightEntity, message: String? = "Highlight saved") {
    viewModelScope.launch {
        repo.saveBookHighlight(highlight)
        if (!message.isNullOrBlank()) _messages.tryEmit(message)
    }
}
internal fun ExecutingViewModel.deleteBookHighlight(id: Long) {
    viewModelScope.launch {
        repo.deleteBookHighlight(id)
        _messages.tryEmit("Highlight removed")
    }
}
internal fun ExecutingViewModel.saveBookBookmark(bookmark: BookBookmarkEntity) {
    viewModelScope.launch {
        repo.saveBookBookmark(bookmark)
        _messages.tryEmit("Bookmark saved")
    }
}
internal fun ExecutingViewModel.deleteBookBookmark(id: Long) {
    viewModelScope.launch {
        repo.deleteBookBookmark(id)
        _messages.tryEmit("Bookmark removed")
    }
}
internal fun ExecutingViewModel.recordActiveReadingSession(
    bookId: String,
    durationSeconds: Long,
    startedAtMillis: Long,
    endedAtMillis: Long
) {
    if (durationSeconds <= 0L) return
    viewModelScope.launch {
        val dateIso = java.time.Instant.ofEpochMilli(startedAtMillis)
            .atZone(clock.zoneId())
            .toLocalDate()
            .toString()
        repo.recordReadingSession(
            bookId = bookId,
            dateIso = dateIso,
            durationSeconds = durationSeconds,
            startedAtMillis = startedAtMillis,
            endedAtMillis = endedAtMillis
        )
    }
}
internal fun ExecutingViewModel.updateReaderPreferences(transform: (ReaderPreferencesState) -> ReaderPreferencesState) {
    updateSettings { current ->
        current.withReaderPreferences(transform(current.toReaderPreferencesState()))
    }
}
internal suspend fun ExecutingViewModel.findAppliedLesson(bookId: String, lessonKey: String): BookAppliedActionEntity? =
    repo.findAppliedLesson(bookId, lessonKey)

internal suspend fun ExecutingViewModel.applyBookLesson(
    bookId: String,
    bookTitle: String,
    lessonKey: String,
    sectionId: String = "",
    actionType: BookApplyActionType,
    title: String,
    notes: String,
    category: String,
    emoji: String,
    suggestedMinutes: Int,
    targetValue: Double,
    unit: String,
    scheduleLabel: String,
    allowDuplicate: Boolean = false
): Result<Long> {
    val cleanTitle = title.trim().ifBlank { return Result.failure(IllegalArgumentException("Title cannot be empty.")) }
    if (!allowDuplicate) {
        val existing = repo.findAppliedLesson(bookId, lessonKey)
        if (existing != null) {
            return Result.failure(IllegalStateException("DUPLICATE_LESSON:${existing.titleSnapshot}"))
        }
    }
    val todayIso = clock.today().toString()
    val now = clock.nowMillis()
    val createdEntityId: Long = when (actionType) {
        BookApplyActionType.HABIT -> {
            val res = saveHabitGuarded(
                HabitEntity(
                    name = cleanTitle,
                    description = notes.trim(),
                    category = category.ifBlank { "Learning" },
                    emoji = emoji.ifBlank { "📖" },
                    type = if (targetValue > 1.0 && unit.isNotBlank()) HabitType.NUMERICAL else HabitType.BOOLEAN,
                    targetValue = targetValue.coerceAtLeast(1.0),
                    unit = unit.trim(),
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = todayIso,
                    durationMinutes = suggestedMinutes.coerceIn(2, 180),
                    notes = "From $bookTitle • $scheduleLabel"
                )
            )
            res.getOrElse { return Result.failure(it) }
        }
        BookApplyActionType.TASK -> {
            val res = saveTaskGuarded(
                TaskEntity(
                    title = cleanTitle,
                    notes = buildString {
                        if (notes.isNotBlank()) append(notes.trim()).append("\n")
                        append("Applied from $bookTitle ($scheduleLabel)")
                    },
                    dateIso = todayIso
                )
            )
            res.getOrElse { return Result.failure(it) }
        }
        BookApplyActionType.FOCUS -> {
            val mins = suggestedMinutes.coerceIn(5, 180)
            startOrResumeFocus(
                mode = FocusModeType.COUNTDOWN,
                phase = FocusSessionPhase.WORK,
                plannedSeconds = mins * 60,
                linkedHabitId = null,
                linkedTaskId = null,
                linkedGoalId = null,
                label = cleanTitle
            )
            now
        }
        BookApplyActionType.ROUTINE -> {
            val stepHabitId = saveHabitGuarded(
                HabitEntity(
                    name = cleanTitle,
                    description = notes.trim(),
                    category = category.ifBlank { "Routine" },
                    emoji = emoji.ifBlank { "🔁" },
                    type = HabitType.BOOLEAN,
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = todayIso,
                    durationMinutes = suggestedMinutes.coerceIn(2, 90),
                    notes = "From $bookTitle"
                )
            ).getOrElse { return Result.failure(it) }
            withContext(Dispatchers.IO) {
                repo.saveRoutine(
                    RoutineEntity(
                        name = cleanTitle,
                        description = notes.trim().ifBlank { "Applied from $bookTitle" }
                    ),
                    listOf(stepHabitId)
                )
            }
        }
        BookApplyActionType.JOURNAL -> {
            withContext(Dispatchers.IO) {
                val nb = repo.ensureDefaultDiaryNotebook()
                repo.saveDiaryEntryWithMeta(
                    entry = JournalEntryEntity(
                        dateIso = todayIso,
                        title = cleanTitle,
                        content = notes.trim().ifBlank { "Reflection inspired by $bookTitle." },
                        style = JournalStyle.LEARNING_NOTES,
                        promptUsed = bookTitle
                    ),
                    meta = DiaryEntryMetaEntity(
                        journalEntryId = 0L,
                        notebookId = nb.id,
                        templateId = "reading_journal",
                        sourceBookId = bookId,
                        sourceBookTitle = bookTitle,
                        sourceHighlightText = notes.trim()
                    )
                )
            }
        }
        BookApplyActionType.GOAL -> {
            withContext(Dispatchers.IO) {
                repo.saveGoal(
                    GoalEntity(
                        title = cleanTitle,
                        description = notes.trim().ifBlank { "Applied from $bookTitle" },
                        horizon = GoalHorizon.MONTHLY,
                        targetValue = targetValue.takeIf { it > 0.0 },
                        unit = unit.trim()
                    ),
                    milestoneTitles = null
                )
            }
        }
    }
    val uniqueKey = if (allowDuplicate) "${lessonKey}_$now" else lessonKey
    repo.recordAppliedLesson(
        BookAppliedActionEntity(
            bookId = bookId,
            sectionId = sectionId,
            lessonKey = uniqueKey,
            actionType = actionType.name,
            targetEntityId = createdEntityId,
            titleSnapshot = cleanTitle,
            createdAtMillis = now
        )
    )
    _messages.tryEmit("Applied to Executing: $cleanTitle")
    return Result.success(createdEntityId)
}
internal fun ExecutingViewModel.startBookSevenDayChallenge(
    book: BookContent,
    startDateIso: String,
    customAnchorHabitTitle: String = "",
    createAnchorHabit: Boolean = true
) {
    viewModelScope.launch {
        val program = GuidedProgramEngine.toGuidedProgramDefinition(book)
        val existingActive = programEnrollments.value.firstOrNull {
            it.programId == program.id && it.status in setOf(
                GuidedProgramEngine.STATUS_ACTIVE,
                GuidedProgramEngine.STATUS_PAUSED
            )
        }
        if (existingActive != null) {
            _messages.tryEmit("${book.title} 7-Day Challenge is already active")
            return@launch
        }
        val linkedIds = if (createAnchorHabit) {
            val habitName = customAnchorHabitTitle.trim()
                .ifBlank { "${book.title}: 7-Day Action" }
            val res = saveHabitGuarded(
                HabitEntity(
                    name = habitName,
                    description = "7-day practical challenge from ${book.title}",
                    category = "Learning",
                    emoji = "📚",
                    scheduleType = ScheduleType.DAILY,
                    startDateIso = startDateIso,
                    durationMinutes = 10
                )
            )
            listOfNotNull(res.getOrNull())
        } else {
            emptyList()
        }
        val enrollment = GuidedProgramEngine.startEnrollment(
            program = program,
            durationDays = 7,
            startDateIso = startDateIso,
            linkedHabitIds = linkedIds,
            targetScalePercent = 100,
            nowMillis = clock.nowMillis()
        )
        repo.upsertProgramEnrollment(enrollment)
        _messages.tryEmit("Started 7-Day Challenge: ${book.title}")
    }
}
internal fun ExecutingViewModel.ensureDefaultDiaryNotebook() {
    viewModelScope.launch {
        repo.ensureDefaultDiaryNotebook()
    }
}
internal fun ExecutingViewModel.emitDiaryMessage(message: String) {
    _messages.tryEmit(message)
}
internal fun ExecutingViewModel.isNotebookUnlocked(notebook: DiaryNotebookEntity): Boolean {
    if (!notebook.isLocked) return true
    val unlockedAt = _unlockedNotebookAtMs.value[notebook.id] ?: return false
    val relockMinutes = notebook.autoRelockMinutes.coerceAtLeast(0)
    if (relockMinutes == 0) return true
    val elapsedMs = SystemClock.elapsedRealtime() - unlockedAt
    return elapsedMs <= relockMinutes * 60_000L
}
internal fun ExecutingViewModel.markNotebookUnlocked(notebookId: Long) {
    _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value + (notebookId to SystemClock.elapsedRealtime())
}
internal fun ExecutingViewModel.lockNotebookSession(notebookId: Long) {
    _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value - notebookId
}
internal fun ExecutingViewModel.lockAllLockedNotebooksOnBackground() {
    if (settings.value.diaryV1.lockNotebooksOnBackground) {
        _unlockedNotebookAtMs.value = emptyMap()
    }
}
internal fun ExecutingViewModel.updateDiarySettings(transform: (`in`.evorez.executing.domain.model.DiaryExtensionSettings) -> `in`.evorez.executing.domain.model.DiaryExtensionSettings) {
    viewModelScope.launch {
        prefs.update { cur ->
            cur.copy(diaryV1 = transform(cur.diaryV1))
        }
    }
}
internal suspend fun ExecutingViewModel.saveDiaryNotebookImmediate(notebook: DiaryNotebookEntity): Long {
    return repo.saveDiaryNotebook(notebook)
}
internal fun ExecutingViewModel.saveDiaryNotebook(notebook: DiaryNotebookEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
        val id = repo.saveDiaryNotebook(notebook)
        onSaved(id)
    }
}
internal fun ExecutingViewModel.trashDiaryNotebook(notebookId: Long) {
    viewModelScope.launch {
        val current = diaryNotebooks.value.firstOrNull { it.id == notebookId } ?: return@launch
        repo.saveDiaryNotebook(
            current.copy(
                isTrashed = true,
                trashedAtMillis = clock.nowMillis()
            )
        )
        _messages.tryEmit("Moved \"${current.title}\" to Recently Deleted")
    }
}
internal fun ExecutingViewModel.restoreDiaryNotebook(notebookId: Long) {
    viewModelScope.launch {
        val current = diaryNotebooks.value.firstOrNull { it.id == notebookId } ?: return@launch
        repo.saveDiaryNotebook(
            current.copy(
                isTrashed = false,
                trashedAtMillis = null
            )
        )
        _messages.tryEmit("Restored \"${current.title}\"")
    }
}
internal fun ExecutingViewModel.duplicateDiaryNotebookStructure(source: DiaryNotebookEntity) {
    viewModelScope.launch {
        val now = clock.nowMillis()
        val maxSort = diaryNotebooks.value.maxOfOrNull { it.sortOrder } ?: 0
        val copyTitle = "${source.title} (Copy)".take(60)
        val duplicated = source.copy(
            id = 0L,
            slug = "",
            title = copyTitle,
            customCoverPath = "",
            isFavorite = false,
            isPinned = false,
            sortOrder = maxSort + 1,
            isArchived = false,
            isTrashed = false,
            trashedAtMillis = null,
            isLocked = false,
            lastOpenedEntryId = null,
            lastOpenedCharOffset = 0,
            lastActivityAtMillis = now,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        repo.saveDiaryNotebook(duplicated)
        _messages.tryEmit("Duplicated notebook design \"$copyTitle\"")
    }
}
internal fun ExecutingViewModel.permanentlyDeleteDiaryNotebook(notebookId: Long, moveEntriesToNotebookId: Long? = null) {
    viewModelScope.launch {
        val targetNotebook = diaryNotebooks.value.firstOrNull { it.id == notebookId }
        val metas = diaryEntryMeta.value.filter { it.notebookId == notebookId }
        val voicePaths = if (moveEntriesToNotebookId == null) {
            metas.flatMap { meta ->
                voiceAttachments.value.filter { it.journalEntryId == meta.journalEntryId }.map { it.relativePath }
            }
        } else emptyList()
        val mediaPaths = if (moveEntriesToNotebookId == null) {
            metas.flatMap { meta ->
                diaryAttachments.value.filter { it.journalEntryId == meta.journalEntryId }.map { it.relativePath }
            }
        } else emptyList()
        repo.deleteDiaryNotebook(notebookId, moveEntriesToNotebookId)
        voicePaths.forEach { rel -> VoiceJournalStorage.deleteAttachmentFile(app, rel) }
        mediaPaths.forEach { rel -> `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, rel) }
        if (targetNotebook?.customCoverPath?.isNotBlank() == true) {
            `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, targetNotebook.customCoverPath)
        }
        _unlockedNotebookAtMs.value = _unlockedNotebookAtMs.value - notebookId
        _messages.tryEmit("Notebook permanently deleted")
    }
}
internal suspend fun ExecutingViewModel.saveDiaryEntryImmediate(
    entry: JournalEntryEntity,
    meta: DiaryEntryMetaEntity
): Long = repo.saveDiaryEntryWithMeta(entry, meta)

fun saveDiaryEntryMeta(meta: DiaryEntryMetaEntity) {
    viewModelScope.launch { repo.saveDiaryEntryMeta(meta) }
}
internal fun ExecutingViewModel.trashDiaryEntry(entryId: Long) {
    viewModelScope.launch {
        val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == entryId }
            ?: DiaryEntryMetaEntity(journalEntryId = entryId, notebookId = 1L)
        repo.saveDiaryEntryMeta(
            existing.copy(
                isTrashed = true,
                trashedAtMillis = clock.nowMillis()
            )
        )
        diaryDrafts.value.filter { it.journalEntryId == entryId }.forEach { draft ->
            repo.deleteDiaryDraft(draft.draftKey)
        }
        _messages.tryEmit("Page moved to Recently Deleted")
    }
}
internal fun ExecutingViewModel.restoreDiaryEntry(entryId: Long) {
    viewModelScope.launch {
        val existing = diaryEntryMeta.value.firstOrNull { it.journalEntryId == entryId } ?: return@launch
        repo.saveDiaryEntryMeta(existing.copy(isTrashed = false, trashedAtMillis = null))
        _messages.tryEmit("Page restored")
    }
}
internal fun ExecutingViewModel.moveDiaryEntryToNotebook(entryId: Long, targetNotebookId: Long) {
    viewModelScope.launch {
        repo.moveDiaryEntryToNotebook(entryId, targetNotebookId)
        _messages.tryEmit("Page moved to notebook")
    }
}
internal suspend fun ExecutingViewModel.saveDiaryAttachmentImmediate(attachment: DiaryAttachmentEntity): Long =
    repo.saveDiaryAttachment(attachment)

fun saveDiaryAttachment(attachment: DiaryAttachmentEntity) {
    viewModelScope.launch { repo.saveDiaryAttachment(attachment) }
}
internal fun ExecutingViewModel.deleteDiaryAttachment(attachment: DiaryAttachmentEntity) {
    viewModelScope.launch {
        `in`.evorez.executing.platform.journal.DiaryMediaStorage.deleteRelativeFile(app, attachment.relativePath)
        repo.deleteDiaryAttachment(attachment.id)
    }
}
internal fun ExecutingViewModel.saveDiaryDecoration(decoration: DiaryDecorationEntity) {
    viewModelScope.launch { repo.saveDiaryDecoration(decoration) }
}
internal fun ExecutingViewModel.deleteDiaryDecoration(id: Long) {
    viewModelScope.launch { repo.deleteDiaryDecoration(id) }
}
internal suspend fun ExecutingViewModel.saveDiarySketchImmediate(sketch: DiarySketchEntity): Long =
    repo.saveDiarySketch(sketch)

fun saveDiarySketch(sketch: DiarySketchEntity) {
    viewModelScope.launch { repo.saveDiarySketch(sketch) }
}
internal fun ExecutingViewModel.deleteDiarySketch(id: Long) {
    viewModelScope.launch { repo.deleteDiarySketch(id) }
}
internal fun ExecutingViewModel.saveDiaryBookmark(bookmark: DiaryBookmarkEntity) {
    viewModelScope.launch { repo.saveDiaryBookmark(bookmark) }
}
internal fun ExecutingViewModel.deleteDiaryBookmark(id: Long) {
    viewModelScope.launch { repo.deleteDiaryBookmark(id) }
}
internal fun ExecutingViewModel.saveDiaryTemplate(template: DiaryTemplateEntity) {
    viewModelScope.launch { repo.saveDiaryTemplate(template) }
}
internal fun ExecutingViewModel.deleteDiaryTemplate(id: String) {
    viewModelScope.launch { repo.deleteDiaryTemplate(id) }
}
internal fun ExecutingViewModel.saveDiaryDraft(draft: DiaryDraftEntity) {
    viewModelScope.launch { repo.saveDiaryDraft(draft) }
}
internal fun ExecutingViewModel.deleteDiaryDraft(draftKey: String) {
    viewModelScope.launch { repo.deleteDiaryDraft(draftKey) }
}

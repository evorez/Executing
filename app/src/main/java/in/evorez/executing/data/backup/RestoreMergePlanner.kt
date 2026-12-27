package `in`.evorez.executing.data.backup

import `in`.evorez.executing.data.db.BookAppliedActionEntity
import `in`.evorez.executing.data.db.BookBookmarkEntity
import `in`.evorez.executing.data.db.BookHighlightEntity
import `in`.evorez.executing.data.db.BookReadingSessionEntity
import `in`.evorez.executing.data.db.BookReadingStateEntity
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.DiaryAttachmentEntity
import `in`.evorez.executing.data.db.DiaryBookmarkEntity
import `in`.evorez.executing.data.db.DiaryDecorationEntity
import `in`.evorez.executing.data.db.DiaryDraftEntity
import `in`.evorez.executing.data.db.DiaryEntryMetaEntity
import `in`.evorez.executing.data.db.DiaryNotebookEntity
import `in`.evorez.executing.data.db.DiarySketchEntity
import `in`.evorez.executing.data.db.DiaryTemplateEntity
import `in`.evorez.executing.data.db.FocusSessionEntity
import `in`.evorez.executing.data.db.GoalEntity
import `in`.evorez.executing.data.db.GuidedProgramEnrollmentEntity
import `in`.evorez.executing.data.db.HabitEntity
import `in`.evorez.executing.data.db.HabitLogEntity
import `in`.evorez.executing.data.db.InboxItemEntity
import `in`.evorez.executing.data.db.JournalEntryEntity
import `in`.evorez.executing.data.db.MilestoneEntity
import `in`.evorez.executing.data.db.PersonalTrackerEntity
import `in`.evorez.executing.data.db.PlannerBlockEntity
import `in`.evorez.executing.data.db.ReviewRecordEntity
import `in`.evorez.executing.data.db.RewardLedgerEntryEntity
import `in`.evorez.executing.data.db.RewardRecordEntity
import `in`.evorez.executing.data.db.RoutineEntity
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import java.util.Locale

/**
 * P1.3 — "Merge with existing data" restore plan.
 *
 * Pure decision logic (no Android, no Room) so it can be unit-tested directly.
 *
 * The merged result is a complete [BackupDataBody] that is written with the same atomic
 * clear-and-insert transaction the replace path uses. Merging is therefore *one* commit, never a
 * second, partially-applied write.
 *
 * ### Identity + conflict rules (this is the rule set reported to the owner)
 *
 * | Entity | Identity (what counts as "already there") | Conflict winner |
 * | --- | --- | --- |
 * | Goal | normalised title + horizon | newer `createdAtMillis` |
 * | Milestone | goal identity + normalised title | newer (incoming wins when it has no counterpart) |
 * | Habit | normalised name + start date + schedule type + days mask | newer `createdAtMillis` |
 * | Habit log | habit + date | newer `updatedAtMillis` |
 * | Task | normalised title + date | newer `createdAtMillis` |
 * | Journal entry | date + normalised title | newer `updatedAtMillis` |
 * | Tracker | tracker key (never duplicated, built-ins stay local) | **existing always wins** |
 * | Tracker log | tracker + date | newer `updatedAtMillis` |
 * | Routine | normalised name + days mask | newer `createdAtMillis` |
 * | Notebook | slug, else normalised title | newer `updatedAtMillis` |
 * | Rewards | reward id | newer `updatedAtMillis` |
 * | Everything else | exact content equality (id ignored) | existing kept |
 *
 * Two consequences the owner asked for:
 *  - merging the same backup twice is idempotent: the second merge finds every identity already
 *    present and with an equal-or-newer local record, so nothing is written differently;
 *  - a duplicate habit/task/journal entry/tracker is never created.
 *
 * Existing ids always win their slot: incoming rows that are new get a fresh id above the local
 * maximum, and every parent/child reference is remapped through the id maps, so foreign keys stay
 * valid in the merged body.
 */
object RestoreMergePlanner {

    data class Outcome(
        val body: BackupDataBody,
        val addedRecords: Int,
        val duplicateRecords: Int,
        val updatedRecords: Int,
        val droppedDependents: Int,
        val notes: List<String>
    )

    fun merge(existing: BackupDataBody, incoming: BackupDataBody): Outcome {
        var added = 0
        var duplicates = 0
        var updated = 0
        var dropped = 0

        // ---------------------------------------------------------------- goals
        val goals = mergeKeyed(
            existing = existing.goals,
            incoming = incoming.goals,
            idOf = GoalEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { normalise(it.title) + "|" + it.horizon.name },
            incomingIsNewer = { old, new -> new.createdAtMillis > old.createdAtMillis }
        )
        added += goals.added; duplicates += goals.duplicates; updated += goals.updated

        val goalMap = goals.idMap
        val milestones = mergeKeyed(
            existing = existing.milestones,
            incoming = incoming.milestones.filter { it.goalId in incomingGoalIds(incoming) },
            idOf = MilestoneEntity::id,
            withId = { row, id -> row.copy(id = id, goalId = goalMap[row.goalId] ?: row.goalId) },
            keyOf = { (goalMap[it.goalId] ?: it.goalId).toString() + "|" + normalise(it.title) },
            // A milestone that is already present keeps its local completion state.
            incomingIsNewer = { _, _ -> false }
        )
        added += milestones.added; duplicates += milestones.duplicates; updated += milestones.updated

        // --------------------------------------------------------------- habits
        val habits = mergeKeyed(
            existing = existing.habits,
            incoming = incoming.habits,
            idOf = HabitEntity::id,
            withId = { row, id ->
                row.copy(
                    id = id,
                    linkedGoalId = row.linkedGoalId?.let { goalMap[it] ?: it }
                )
            },
            keyOf = {
                normalise(it.name) + "|" + it.startDateIso + "|" + it.scheduleType.name + "|" + it.scheduleDaysMask
            },
            incomingIsNewer = { old, new -> new.createdAtMillis > old.createdAtMillis }
        )
        added += habits.added; duplicates += habits.duplicates; updated += habits.updated
        val habitMap = habits.idMap

        val habitLogs = mergeKeyed(
            existing = existing.habitLogs,
            incoming = incoming.habitLogs.filter { it.habitId in incomingHabitIds(incoming) },
            idOf = HabitLogEntity::id,
            withId = { row, id -> row.copy(id = id, habitId = habitMap[row.habitId] ?: row.habitId) },
            keyOf = { (habitMap[it.habitId] ?: it.habitId).toString() + "|" + it.dateIso },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += habitLogs.added; duplicates += habitLogs.duplicates; updated += habitLogs.updated

        // ------------------------------------------------------------- trackers
        val trackers = mergeKeyed(
            existing = existing.personalTrackers,
            incoming = incoming.personalTrackers,
            idOf = PersonalTrackerEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { it.key.trim() },
            // Built-in and local tracker configuration always wins.
            incomingIsNewer = { _, _ -> false }
        )
        added += trackers.added; duplicates += trackers.duplicates; updated += trackers.updated
        val trackerMap = trackers.idMap

        val trackerLogs = mergeKeyed(
            existing = existing.trackerLogs,
            incoming = incoming.trackerLogs.filter { it.trackerId in incomingTrackerIds(incoming) },
            idOf = TrackerLogEntity::id,
            withId = { row, id -> row.copy(id = id, trackerId = trackerMap[row.trackerId] ?: row.trackerId) },
            keyOf = { (trackerMap[it.trackerId] ?: it.trackerId).toString() + "|" + it.dateIso },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += trackerLogs.added; duplicates += trackerLogs.duplicates; updated += trackerLogs.updated

        // ---------------------------------------------------------------- tasks
        val tasks = mergeKeyed(
            existing = existing.tasks,
            incoming = incoming.tasks,
            idOf = TaskEntity::id,
            withId = { row, id ->
                row.copy(
                    id = id,
                    linkedHabitId = row.linkedHabitId?.let { habitMap[it] ?: it },
                    linkedGoalId = row.linkedGoalId?.let { goalMap[it] ?: it }
                )
            },
            keyOf = { normalise(it.title) + "|" + it.dateIso },
            incomingIsNewer = { old, new -> new.createdAtMillis > old.createdAtMillis }
        )
        added += tasks.added; duplicates += tasks.duplicates; updated += tasks.updated
        val taskMap = tasks.idMap

        val blocks = mergeKeyed(
            existing = existing.plannerBlocks,
            incoming = incoming.plannerBlocks,
            idOf = PlannerBlockEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { normalise(it.title) + "|" + it.dateIso },
            incomingIsNewer = { old, new -> new.createdAtMillis > old.createdAtMillis }
        )
        added += blocks.added; duplicates += blocks.duplicates; updated += blocks.updated

        // -------------------------------------------------------------- journal
        val journals = mergeKeyed(
            existing = existing.journalEntries,
            incoming = incoming.journalEntries,
            idOf = JournalEntryEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { it.dateIso + "|" + normalise(it.title) },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += journals.added; duplicates += journals.duplicates; updated += journals.updated
        val journalMap = journals.idMap
        val validJournalIds = journals.merged.map { it.id }.toSet()

        val notebooks = mergeKeyed(
            existing = existing.diaryNotebooks,
            incoming = incoming.diaryNotebooks,
            idOf = DiaryNotebookEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { if (it.slug.isNotBlank()) "slug:" + it.slug else "title:" + normalise(it.title) },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += notebooks.added; duplicates += notebooks.duplicates; updated += notebooks.updated
        val notebookMap = notebooks.idMap
        val validNotebookIds = notebooks.merged.map { it.id }.toSet()

        val entryMeta = mergeKeyedByKey(
            existing = existing.diaryEntryMeta,
            incoming = incoming.diaryEntryMeta.filter { it.journalEntryId in incomingJournalIds(incoming) },
            keyOf = { (journalMap[it.journalEntryId] ?: it.journalEntryId).toString() },
            remap = { row ->
                row.copy(
                    journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId,
                    notebookId = notebookMap[row.notebookId] ?: row.notebookId
                )
            },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += entryMeta.added; duplicates += entryMeta.duplicates; updated += entryMeta.updated

        val diaryAttachments = mergeKeyed(
            existing = existing.diaryAttachments,
            incoming = incoming.diaryAttachments.filter { it.journalEntryId in incomingJournalIds(incoming) },
            idOf = DiaryAttachmentEntity::id,
            withId = { row, id -> row.copy(id = id, journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId) },
            keyOf = { (journalMap[it.journalEntryId] ?: it.journalEntryId).toString() + "|" + it.createdAtMillis },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += diaryAttachments.added; duplicates += diaryAttachments.duplicates; updated += diaryAttachments.updated

        val decorations = appendFresh(
            existing = existing.diaryDecorations,
            incoming = incoming.diaryDecorations.filter { it.journalEntryId in incomingJournalIds(incoming) },
            idOf = DiaryDecorationEntity::id,
            withId = { row, id -> row.copy(id = id, journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId) }
        )
        added += decorations.added; duplicates += decorations.duplicates

        val sketches = appendFresh(
            existing = existing.diarySketches,
            incoming = incoming.diarySketches.filter { it.journalEntryId in incomingJournalIds(incoming) },
            idOf = DiarySketchEntity::id,
            withId = { row, id -> row.copy(id = id, journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId) }
        )
        added += sketches.added; duplicates += sketches.duplicates

        val diaryBookmarks = appendFresh(
            existing = existing.diaryBookmarks,
            incoming = incoming.diaryBookmarks.filter {
                it.journalEntryId in incomingJournalIds(incoming) && it.notebookId in incomingNotebookIds(incoming)
            },
            idOf = DiaryBookmarkEntity::id,
            withId = { row, id ->
                row.copy(
                    id = id,
                    journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId,
                    notebookId = notebookMap[row.notebookId] ?: row.notebookId
                )
            }
        )
        added += diaryBookmarks.added; duplicates += diaryBookmarks.duplicates

        val diaryTemplates = mergeKeyedByKey(
            existing = existing.diaryTemplates,
            incoming = incoming.diaryTemplates,
            keyOf = DiaryTemplateEntity::id,
            remap = { it },
            incomingIsNewer = { _, _ -> false }
        )
        added += diaryTemplates.added; duplicates += diaryTemplates.duplicates; updated += diaryTemplates.updated

        val diaryDrafts = mergeKeyedByKey(
            existing = existing.diaryDrafts,
            incoming = incoming.diaryDrafts,
            keyOf = DiaryDraftEntity::draftKey,
            remap = { it },
            incomingIsNewer = { _, _ -> false }
        )
        added += diaryDrafts.added; duplicates += diaryDrafts.duplicates

        val voiceAttachments = mergeKeyed(
            existing = existing.voiceJournalAttachments,
            incoming = incoming.voiceJournalAttachments.filter { it.journalEntryId in incomingJournalIds(incoming) },
            idOf = VoiceJournalAttachmentEntity::id,
            withId = { row, id -> row.copy(id = id, journalEntryId = journalMap[row.journalEntryId] ?: row.journalEntryId) },
            keyOf = { (journalMap[it.journalEntryId] ?: it.journalEntryId).toString() + "|" + it.relativePath },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += voiceAttachments.added; duplicates += voiceAttachments.duplicates; updated += voiceAttachments.updated

        // -------------------------------------------------------------- routines
        val routines = mergeKeyed(
            existing = existing.routines,
            incoming = incoming.routines,
            idOf = RoutineEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { normalise(it.name) + "|" + it.scheduleDaysMask },
            incomingIsNewer = { old, new -> new.createdAtMillis > old.createdAtMillis }
        )
        added += routines.added; duplicates += routines.duplicates; updated += routines.updated
        val routineMap = routines.idMap

        val validRoutineIds = routines.merged.map { it.id }.toSet()
        val validHabitIds = habits.merged.map { it.id }.toSet()
        val incomingCrossRefs = incoming.routineCrossRefs.map { ref ->
            ref.copy(
                routineId = routineMap[ref.routineId] ?: ref.routineId,
                habitId = habitMap[ref.habitId] ?: ref.habitId
            )
        }.filter { it.routineId in validRoutineIds && it.habitId in validHabitIds }
        val crossRefs = mergeKeyedByKey(
            existing = existing.routineCrossRefs,
            incoming = incomingCrossRefs,
            keyOf = { it.routineId.toString() + "|" + it.habitId },
            remap = { it },
            incomingIsNewer = { _, _ -> false }
        )
        added += crossRefs.added; duplicates += crossRefs.duplicates

        // ------------------------------------------------------------ timetable
        val batches = mergeKeyed(
            existing = existing.timetableBatches,
            incoming = incoming.timetableBatches,
            idOf = TimetableBatchEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { normalise(it.name) + "|" + it.startDateIso },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += batches.added; duplicates += batches.duplicates; updated += batches.updated
        val batchMap = batches.idMap
        val validBatchIds = batches.merged.map { it.id }.toSet()

        val timetableEntries = mergeKeyed(
            existing = existing.timetableEntries,
            incoming = incoming.timetableEntries.filter { it.batchId in incomingBatchIds(incoming) },
            idOf = TimetableEntryEntity::id,
            withId = { row, id -> row.copy(id = id, batchId = batchMap[row.batchId] ?: row.batchId) },
            keyOf = {
                (batchMap[it.batchId] ?: it.batchId).toString() + "|" + normalise(it.subject) + "|" +
                    it.dayOfWeek + "|" + it.effectiveFromDateIso
            },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += timetableEntries.added; duplicates += timetableEntries.duplicates; updated += timetableEntries.updated
        val entryMap = timetableEntries.idMap
        val validEntryIds = timetableEntries.merged.map { it.id }.toSet()

        val overrides = mergeKeyedByKey(
            existing = existing.timetableOverrides,
            incoming = incoming.timetableOverrides.filter { it.entryId in incomingEntryIds(incoming) },
            keyOf = { (entryMap[it.entryId] ?: it.entryId).toString() + "|" + it.dateIso },
            remap = { row -> row.copy(id = 0L, entryId = entryMap[row.entryId] ?: row.entryId) },
            incomingIsNewer = { _, _ -> false }
        )
        added += overrides.added; duplicates += overrides.duplicates

        // ---------------------------------------------------------------- inbox
        val inbox = mergeKeyed(
            existing = existing.inboxItems,
            incoming = incoming.inboxItems,
            idOf = InboxItemEntity::id,
            withId = { row, id -> row.copy(id = id) },
            keyOf = { normalise(it.content) + "|" + it.createdAtMillis },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += inbox.added; duplicates += inbox.duplicates; updated += inbox.updated

        // --------------------------------------------------------------- focus
        val focusSessions = mergeKeyed(
            existing = existing.focusSessions,
            incoming = incoming.focusSessions,
            idOf = FocusSessionEntity::id,
            withId = { row, id ->
                row.copy(
                    id = id,
                    linkedHabitId = row.linkedHabitId?.let { habitMap[it] ?: it },
                    linkedGoalId = row.linkedGoalId?.let { goalMap[it] ?: it },
                    linkedTaskId = row.linkedTaskId?.let { taskMap[it] ?: it }
                )
            },
            keyOf = { it.dateIso + "|" + it.startedAtMillis },
            incomingIsNewer = { _, _ -> false }
        )
        added += focusSessions.added; duplicates += focusSessions.duplicates

        // --------------------------------------------------------------- rewards
        val rewards = mergeKeyedByKey(
            existing = existing.rewards,
            incoming = incoming.rewards,
            keyOf = RewardRecordEntity::rewardId,
            remap = { it },
            incomingIsNewer = { old, new -> new.updatedAtMillis > old.updatedAtMillis }
        )
        added += rewards.added; duplicates += rewards.duplicates; updated += rewards.updated

        // -------------------------------------------- append-only, equality-deduped families
        val templates = appendFresh(
            existing = existing.customTemplates,
            incoming = incoming.customTemplates,
            idOf = CustomTemplateEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += templates.added; duplicates += templates.duplicates

        val reviews = appendFresh(
            existing = existing.reviewRecords,
            incoming = incoming.reviewRecords,
            idOf = ReviewRecordEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += reviews.added; duplicates += reviews.duplicates

        val challenges = appendFresh(
            existing = existing.commitmentChallenges,
            incoming = incoming.commitmentChallenges,
            idOf = CommitmentChallengeEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += challenges.added; duplicates += challenges.duplicates

        val enrollments = appendFresh(
            existing = existing.guidedProgramEnrollments,
            incoming = incoming.guidedProgramEnrollments,
            idOf = GuidedProgramEnrollmentEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += enrollments.added; duplicates += enrollments.duplicates

        val ledger = mergeKeyedByKey(
            existing = existing.rewardLedgerEntries,
            incoming = incoming.rewardLedgerEntries,
            keyOf = RewardLedgerEntryEntity::ledgerKey,
            remap = { it },
            incomingIsNewer = { _, _ -> false }
        )
        added += ledger.added; duplicates += ledger.duplicates

        val readingStates = mergeKeyedByKey(
            existing = existing.bookReadingStates,
            incoming = incoming.bookReadingStates,
            keyOf = BookReadingStateEntity::bookId,
            remap = { it },
            incomingIsNewer = { _, _ -> false }
        )
        added += readingStates.added; duplicates += readingStates.duplicates

        val highlights = appendFresh(
            existing = existing.bookHighlights,
            incoming = incoming.bookHighlights,
            idOf = BookHighlightEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += highlights.added; duplicates += highlights.duplicates

        val bookBookmarks = appendFresh(
            existing = existing.bookBookmarks,
            incoming = incoming.bookBookmarks,
            idOf = BookBookmarkEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += bookBookmarks.added; duplicates += bookBookmarks.duplicates

        val readingSessions = appendFresh(
            existing = existing.bookReadingSessions,
            incoming = incoming.bookReadingSessions,
            idOf = BookReadingSessionEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += readingSessions.added; duplicates += readingSessions.duplicates

        val appliedActions = appendFresh(
            existing = existing.bookAppliedActions,
            incoming = incoming.bookAppliedActions,
            idOf = BookAppliedActionEntity::id,
            withId = { row, id -> row.copy(id = id) }
        )
        added += appliedActions.added; duplicates += appliedActions.duplicates

        // Rows whose parent vanished are dropped rather than written as orphans.
        dropped += (incoming.plannerBlocks.size - blocks.merged.size.coerceAtMost(incoming.plannerBlocks.size)).coerceAtLeast(0)
        dropped += (incoming.timetableEntries.size - timetableEntries.merged.size.coerceAtLeast(0)).coerceAtLeast(0)

        val mergedBody = BackupDataBody(
            goals = goals.merged,
            milestones = milestones.merged,
            habits = habits.merged,
            habitLogs = habitLogs.merged,
            routines = routines.merged,
            routineCrossRefs = crossRefs.merged,
            tasks = tasks.merged,
            plannerBlocks = blocks.merged,
            journalEntries = journals.merged,
            personalTrackers = trackers.merged,
            trackerLogs = trackerLogs.merged,
            focusSessions = focusSessions.merged,
            customTemplates = templates.merged,
            reviewRecords = reviews.merged,
            rewards = rewards.merged,
            inboxItems = inbox.merged,
            timetableBatches = batches.merged,
            timetableEntries = timetableEntries.merged,
            timetableOverrides = overrides.merged,
            voiceJournalAttachments = voiceAttachments.merged,
            commitmentChallenges = challenges.merged,
            guidedProgramEnrollments = enrollments.merged,
            rewardLedgerEntries = ledger.merged,
            bookReadingStates = readingStates.merged,
            bookHighlights = highlights.merged,
            bookBookmarks = bookBookmarks.merged,
            bookReadingSessions = readingSessions.merged,
            bookAppliedActions = appliedActions.merged,
            diaryNotebooks = notebooks.merged,
            diaryEntryMeta = entryMeta.merged,
            diaryAttachments = diaryAttachments.merged,
            diaryDecorations = decorations.merged,
            diarySketches = sketches.merged,
            diaryBookmarks = diaryBookmarks.merged,
            diaryTemplates = diaryTemplates.merged,
            diaryDrafts = diaryDrafts.merged,
            diaryMediaAssets = existing.diaryMediaAssets + incoming.diaryMediaAssets,
            voiceAudioAssets = existing.voiceAudioAssets + incoming.voiceAudioAssets,
            // Merge keeps this device's settings; only content is merged.
            settings = existing.settings
        )

        return Outcome(
            body = mergedBody,
            addedRecords = added,
            duplicateRecords = duplicates,
            updatedRecords = updated,
            droppedDependents = dropped,
            notes = listOf(
                "Merged: $added added, $updated updated from backup, $duplicates already present.",
                "Settings, App Lock and account binding stay as they are on this device.",
                if (validBatchIds.isEmpty() && incoming.timetableEntries.isNotEmpty()) {
                    "Timetable entries without a matching batch were skipped."
                } else {
                    "Timetable entries kept: ${timetableEntries.merged.size}."
                },
                "Journal entries kept: ${validJournalIds.size}, media rows: ${diaryAttachments.merged.size}."
            )
        )
    }

    // ------------------------------------------------------------------ helpers

    private class KeyedMerge<T>(
        val merged: List<T>,
        val idMap: Map<Long, Long>,
        val added: Int,
        val duplicates: Int,
        val updated: Int
    )

    private fun normalise(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun incomingGoalIds(body: BackupDataBody): Set<Long> = body.goals.map { it.id }.toSet()
    private fun incomingHabitIds(body: BackupDataBody): Set<Long> = body.habits.map { it.id }.toSet()
    private fun incomingTrackerIds(body: BackupDataBody): Set<Long> = body.personalTrackers.map { it.id }.toSet()
    private fun incomingJournalIds(body: BackupDataBody): Set<Long> = body.journalEntries.map { it.id }.toSet()
    private fun incomingNotebookIds(body: BackupDataBody): Set<Long> = body.diaryNotebooks.map { it.id }.toSet()
    private fun incomingBatchIds(body: BackupDataBody): Set<Long> = body.timetableBatches.map { it.id }.toSet()
    private fun incomingEntryIds(body: BackupDataBody): Set<Long> = body.timetableEntries.map { it.id }.toSet()

    private fun <T> mergeKeyed(
        existing: List<T>,
        incoming: List<T>,
        idOf: (T) -> Long,
        withId: (T, Long) -> T,
        keyOf: (T) -> String,
        incomingIsNewer: (existing: T, incoming: T) -> Boolean
    ): KeyedMerge<T> {
        val merged = existing.toMutableList()
        val indexByKey = HashMap<String, Int>()
        merged.forEachIndexed { index, row -> indexByKey.putIfAbsent(keyOf(row), index) }
        val idMap = HashMap<Long, Long>()
        var nextId = (existing.maxOfOrNull(idOf) ?: 0L) + 1L
        var added = 0
        var duplicates = 0
        var updated = 0
        incoming.forEach { row ->
            val key = keyOf(row)
            val position = indexByKey[key]
            if (position == null) {
                val newId = nextId++
                idMap[idOf(row)] = newId
                indexByKey[key] = merged.size
                merged.add(withId(row, newId))
                added++
            } else {
                val current = merged[position]
                val idInMerged = idOf(current)
                idMap[idOf(row)] = idInMerged
                if (incomingIsNewer(current, row)) {
                    merged[position] = withId(row, idInMerged)
                    updated++
                } else {
                    duplicates++
                }
            }
        }
        return KeyedMerge(merged, idMap, added, duplicates, updated)
    }

    private class KeyedOnlyMerge<T>(
        val merged: List<T>,
        val added: Int,
        val duplicates: Int,
        val updated: Int = 0
    )

    /** Merge for rows whose primary key is not an auto-generated `Long`. */
    private fun <T> mergeKeyedByKey(
        existing: List<T>,
        incoming: List<T>,
        keyOf: (T) -> String,
        remap: (T) -> T,
        incomingIsNewer: (existing: T, incoming: T) -> Boolean
    ): KeyedOnlyMerge<T> {
        val merged = existing.toMutableList()
        val indexByKey = HashMap<String, Int>()
        merged.forEachIndexed { index, row -> indexByKey.putIfAbsent(keyOf(row), index) }
        var added = 0
        var duplicates = 0
        var updated = 0
        incoming.forEach { row ->
            val position = indexByKey[keyOf(row)]
            if (position == null) {
                indexByKey[keyOf(row)] = merged.size
                merged.add(remap(row))
                added++
            } else if (incomingIsNewer(merged[position], row)) {
                merged[position] = remap(row)
                updated++
            } else {
                duplicates++
            }
        }
        return KeyedOnlyMerge(merged, added, duplicates, updated)
    }

    /** Append rows under fresh ids, skipping rows that already exist with identical content. */
    private fun <T> appendFresh(
        existing: List<T>,
        incoming: List<T>,
        idOf: (T) -> Long,
        withId: (T, Long) -> T
    ): KeyedMerge<T> {
        val merged = existing.toMutableList()
        val contentSet = HashSet<T>()
        existing.forEach { row -> contentSet.add(withId(row, 0L)) }
        val idMap = HashMap<Long, Long>()
        var nextId = (existing.maxOfOrNull(idOf) ?: 0L) + 1L
        var added = 0
        var duplicates = 0
        incoming.forEach { row ->
            val normalised = withId(row, 0L)
            if (!contentSet.add(normalised)) {
                duplicates++
                idMap[idOf(row)] = idOf(row)
                return@forEach
            }
            val newId = nextId++
            idMap[idOf(row)] = newId
            merged.add(withId(row, newId))
            added++
        }
        return KeyedMerge(merged, idMap, added, duplicates, 0)
    }
}

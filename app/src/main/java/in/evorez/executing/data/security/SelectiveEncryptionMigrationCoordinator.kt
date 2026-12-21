package `in`.evorez.executing.data.security

import android.content.Context
import androidx.room.withTransaction
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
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
import `in`.evorez.executing.platform.security.SelectiveMasterKeyProvider
import `in`.evorez.executing.platform.security.AndroidKeyStoreMasterKeyProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

@Serializable
data class SelectiveMigrationJournal(
    val status: String,
    val formatVersion: Int = SelectiveEncryptionConfig.FORMAT_VERSION,
    val migratedJournalIds: List<Long> = emptyList(),
    val migratedReviewIds: List<Long> = emptyList(),
    val migratedHabitLogIds: List<Long> = emptyList(),
    val migratedTrackerLogIds: List<Long> = emptyList(),
    val migratedHabitIds: List<Long> = emptyList(),
    val migratedTaskIds: List<Long> = emptyList(),
    val migratedGoalIds: List<Long> = emptyList(),
    val migratedBlockIds: List<Long> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_IN_PROGRESS = "IN_PROGRESS"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_FAILED = "FAILED"
    }
}

sealed interface SelectiveMigrationOutcome {
    data object DisabledByRolloutGate : SelectiveMigrationOutcome
    data class Completed(val migratedRecords: Int, val skippedAlreadyEncrypted: Int) : SelectiveMigrationOutcome
    data class AbortedMissingKey(val message: String) : SelectiveMigrationOutcome
    data class AbortedVerificationFailure(val message: String, val rolledBack: Boolean) : SelectiveMigrationOutcome
}

/**
 * Coordinates backward-compatible, idempotent selective encryption migration for legacy
 * plaintext records behind [SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION].
 *
 * Safety guarantees:
 * - No-op when rollout gate is disabled (P0-F default).
 * - Never generates a new key if encrypted records already exist without a key.
 * - Never double-encrypts already-enveloped values.
 * - Verifies decrypt roundtrip for every encrypted field before committing.
 * - Never deletes or overwrites unreadable ciphertext.
 * - Supports crash/interruption resumption and explicit rollback via [journalFile].
 */
class SelectiveEncryptionMigrationCoordinator(
    private val keyProvider: SelectiveMasterKeyProvider = AndroidKeyStoreMasterKeyProvider,
    private val encryptionEnabledProvider: () -> Boolean = {
        SelectiveEncryptionConfig.ENABLE_SELECTIVE_ENCRYPTION
    }
) {
    private val engine = SelectiveCryptoEngine(keyProvider = keyProvider)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val migrationMutex = Mutex()

    companion object {
        private const val MIGRATION_JOURNAL_FILE = "executing_encryption_migration.json"

        fun defaultJournalFile(context: Context): File =
            File(context.noBackupFilesDir, MIGRATION_JOURNAL_FILE)
    }

    suspend fun migratePlaintextRecordsIfEnabled(
        db: ExecutingDatabase,
        journalFile: File,
        simulateInterruptAfterJournalWrite: Boolean = false
    ): SelectiveMigrationOutcome = migrationMutex.withLock {
        if (!encryptionEnabledProvider()) {
            return@withLock SelectiveMigrationOutcome.DisabledByRolloutGate
        }

        val journals = db.journalDao().getAllEntries()
        val reviews = db.reviewRecordDao().getAllReviews()
        val habitLogs = db.habitLogDao().getAllLogs()
        val trackerLogs = db.personalTrackerDao().getAllTrackerLogs()
        val habits = db.habitDao().getAllHabits()
        val tasks = db.taskDao().getAllTasks()
        val goals = db.goalDao().getAllGoals()
        val blocks = db.plannerBlockDao().getAllBlocks()
        val inboxItems = db.inboxDao().getAllItems()
        val timetableBatches = db.timetableDao().getAllBatches()
        val timetableEntries = db.timetableDao().getAllEntries()
        val timetableOverrides = db.timetableDao().getAllOverrides()
        val voiceAttachments = db.voiceJournalDao().getAllAttachments()
        val commitments = db.commitmentChallengeDao().getAllChallenges()

        val hasAnyEncrypted = detectAnyEncryptedRecords(
            journals, reviews, habitLogs, trackerLogs, habits, tasks, goals, blocks,
            inboxItems, timetableBatches, timetableEntries, timetableOverrides,
            voiceAttachments, commitments
        )

        // If encrypted records already exist, NEVER regenerate a missing key over them.
        if (hasAnyEncrypted && !keyProvider.hasKey()) {
            writeJournalAtomically(
                journalFile,
                SelectiveMigrationJournal(status = SelectiveMigrationJournal.STATUS_FAILED)
            )
            return@withLock SelectiveMigrationOutcome.AbortedMissingKey(
                "Encrypted records already exist, but the Android Keystore key is missing. Existing ciphertext left untouched."
            )
        }

        val key = runCatching {
            keyProvider.getOrCreateKey(hasExistingEncryptedData = hasAnyEncrypted)
        }.getOrElse { err ->
            return@withLock SelectiveMigrationOutcome.AbortedMissingKey(
                err.message ?: "Unable to obtain Android Keystore encryption key."
            )
        }
        // Key is validated; proceed with verified per-field encryption.
        check(key.encoded != null || keyProvider.hasKey())

        var migratedCount = 0
        var skippedAlreadyEncrypted = 0

        val existingJournal = readJournalOrNull(journalFile)
        val pendingJournal = existingJournal?.takeIf {
            it.status == SelectiveMigrationJournal.STATUS_IN_PROGRESS
        } ?: SelectiveMigrationJournal(status = SelectiveMigrationJournal.STATUS_IN_PROGRESS)
        writeJournalAtomically(journalFile, pendingJournal)

        val updatedJournals = ArrayList<JournalEntryEntity>()
        val updatedReviews = ArrayList<ReviewRecordEntity>()
        val updatedHabitLogs = ArrayList<HabitLogEntity>()
        val updatedTrackerLogs = ArrayList<TrackerLogEntity>()
        val updatedHabits = ArrayList<HabitEntity>()
        val updatedTasks = ArrayList<TaskEntity>()
        val updatedGoals = ArrayList<GoalEntity>()
        val updatedBlocks = ArrayList<PlannerBlockEntity>()
        val updatedInbox = ArrayList<InboxItemEntity>()
        val updatedTtBatches = ArrayList<TimetableBatchEntity>()
        val updatedTtEntries = ArrayList<TimetableEntryEntity>()
        val updatedTtOverrides = ArrayList<TimetableOccurrenceOverrideEntity>()
        val updatedVoice = ArrayList<VoiceJournalAttachmentEntity>()
        val updatedCommitments = ArrayList<CommitmentChallengeEntity>()

        try {
            journals.forEach { entry ->
                val keyTag = SelectiveFieldProtector.journalKey(entry)
                val result = encryptAndVerifyFields(
                    listOf(
                        entry.title to SelectiveFieldProtector.CTX_JOURNAL_TITLE.copy(recordKey = keyTag),
                        entry.content to SelectiveFieldProtector.CTX_JOURNAL_CONTENT.copy(recordKey = keyTag),
                        entry.tagsCsv to SelectiveFieldProtector.CTX_JOURNAL_TAGS.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                val promptRes = entry.promptUsed?.let { p ->
                    encryptAndVerifyOne(p, SelectiveFieldProtector.CTX_JOURNAL_PROMPT.copy(recordKey = keyTag), hasAnyEncrypted)
                }
                val anyEncryptedBefore = result.alreadyEncryptedCount > 0 || (promptRes?.wasAlreadyEncrypted == true)
                if (anyEncryptedBefore) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0 || (promptRes?.didEncrypt == true)) {
                    updatedJournals += entry.copy(
                        title = result.values[0],
                        content = result.values[1],
                        tagsCsv = result.values[2],
                        promptUsed = promptRes?.value ?: entry.promptUsed
                    )
                    migratedCount++
                }
            }

            reviews.forEach { r ->
                val keyTag = SelectiveFieldProtector.reviewKey(r)
                val result = encryptAndVerifyFields(
                    listOf(
                        r.reflectionText to SelectiveFieldProtector.CTX_REVIEW_REFLECTION.copy(recordKey = keyTag),
                        r.nextPrioritiesText to SelectiveFieldProtector.CTX_REVIEW_PRIORITIES.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                if (result.alreadyEncryptedCount > 0) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0) {
                    updatedReviews += r.copy(
                        reflectionText = result.values[0],
                        nextPrioritiesText = result.values[1]
                    )
                    migratedCount++
                }
            }

            habitLogs.forEach { l ->
                val keyTag = SelectiveFieldProtector.habitLogKey(l)
                val res = encryptAndVerifyOne(l.note, SelectiveFieldProtector.CTX_HABIT_LOG_NOTE.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedHabitLogs += l.copy(note = res.value)
                    migratedCount++
                }
            }

            trackerLogs.forEach { t ->
                val keyTag = SelectiveFieldProtector.trackerLogKey(t)
                val res = encryptAndVerifyOne(t.note, SelectiveFieldProtector.CTX_TRACKER_LOG_NOTE.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedTrackerLogs += t.copy(note = res.value)
                    migratedCount++
                }
            }

            habits.forEach { h ->
                val keyTag = SelectiveFieldProtector.habitKey(h)
                val result = encryptAndVerifyFields(
                    listOf(
                        h.notes to SelectiveFieldProtector.CTX_HABIT_NOTES.copy(recordKey = keyTag),
                        h.description to SelectiveFieldProtector.CTX_HABIT_DESC.copy(recordKey = keyTag),
                        h.commitmentText to SelectiveFieldProtector.CTX_HABIT_COMMITMENT.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                if (result.alreadyEncryptedCount > 0) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0) {
                    updatedHabits += h.copy(
                        notes = result.values[0],
                        description = result.values[1],
                        commitmentText = result.values[2]
                    )
                    migratedCount++
                }
            }

            tasks.forEach { task ->
                val keyTag = SelectiveFieldProtector.taskKey(task)
                val res = encryptAndVerifyOne(task.notes, SelectiveFieldProtector.CTX_TASK_NOTES.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedTasks += task.copy(notes = res.value)
                    migratedCount++
                }
            }

            goals.forEach { g ->
                val keyTag = SelectiveFieldProtector.goalKey(g)
                val result = encryptAndVerifyFields(
                    listOf(
                        g.notes to SelectiveFieldProtector.CTX_GOAL_NOTES.copy(recordKey = keyTag),
                        g.description to SelectiveFieldProtector.CTX_GOAL_DESC.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                if (result.alreadyEncryptedCount > 0) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0) {
                    updatedGoals += g.copy(notes = result.values[0], description = result.values[1])
                    migratedCount++
                }
            }

            blocks.forEach { b ->
                val keyTag = SelectiveFieldProtector.blockKey(b)
                val res = encryptAndVerifyOne(b.notes, SelectiveFieldProtector.CTX_BLOCK_NOTES.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedBlocks += b.copy(notes = res.value)
                    migratedCount++
                }
            }

            inboxItems.forEach { item ->
                val keyTag = SelectiveFieldProtector.inboxKey(item)
                val result = encryptAndVerifyFields(
                    listOf(
                        item.content to SelectiveFieldProtector.CTX_INBOX_CONTENT.copy(recordKey = keyTag),
                        item.note to SelectiveFieldProtector.CTX_INBOX_NOTE.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                if (result.alreadyEncryptedCount > 0) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0) {
                    updatedInbox += item.copy(content = result.values[0], note = result.values[1])
                    migratedCount++
                }
            }

            timetableBatches.forEach { batch ->
                val keyTag = SelectiveFieldProtector.timetableBatchKey(batch)
                val res = encryptAndVerifyOne(batch.name, SelectiveFieldProtector.CTX_TT_BATCH_NAME.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedTtBatches += batch.copy(name = res.value)
                    migratedCount++
                }
            }

            timetableEntries.forEach { entry ->
                val keyTag = SelectiveFieldProtector.timetableEntryKey(entry)
                val result = encryptAndVerifyFields(
                    listOf(
                        entry.subject to SelectiveFieldProtector.CTX_TT_ENTRY_SUBJECT.copy(recordKey = keyTag),
                        entry.room to SelectiveFieldProtector.CTX_TT_ENTRY_ROOM.copy(recordKey = keyTag),
                        entry.instructor to SelectiveFieldProtector.CTX_TT_ENTRY_INSTRUCTOR.copy(recordKey = keyTag),
                        entry.notes to SelectiveFieldProtector.CTX_TT_ENTRY_NOTES.copy(recordKey = keyTag)
                    ),
                    hasExistingEncryptedData = hasAnyEncrypted
                )
                if (result.alreadyEncryptedCount > 0) skippedAlreadyEncrypted++
                if (result.encryptedCount > 0) {
                    updatedTtEntries += entry.copy(
                        subject = result.values[0],
                        room = result.values[1],
                        instructor = result.values[2],
                        notes = result.values[3]
                    )
                    migratedCount++
                }
            }

            timetableOverrides.forEach { ov ->
                val keyTag = SelectiveFieldProtector.timetableOverrideKey(ov)
                val subj = ov.overrideSubject?.let { encryptAndVerifyOne(it, SelectiveFieldProtector.CTX_TT_OV_SUBJECT.copy(recordKey = keyTag), hasAnyEncrypted) }
                val room = ov.overrideRoom?.let { encryptAndVerifyOne(it, SelectiveFieldProtector.CTX_TT_OV_ROOM.copy(recordKey = keyTag), hasAnyEncrypted) }
                val inst = ov.overrideInstructor?.let { encryptAndVerifyOne(it, SelectiveFieldProtector.CTX_TT_OV_INSTRUCTOR.copy(recordKey = keyTag), hasAnyEncrypted) }
                if (subj?.wasAlreadyEncrypted == true || room?.wasAlreadyEncrypted == true || inst?.wasAlreadyEncrypted == true) {
                    skippedAlreadyEncrypted++
                }
                if (subj?.didEncrypt == true || room?.didEncrypt == true || inst?.didEncrypt == true) {
                    updatedTtOverrides += ov.copy(
                        overrideSubject = subj?.value ?: ov.overrideSubject,
                        overrideRoom = room?.value ?: ov.overrideRoom,
                        overrideInstructor = inst?.value ?: ov.overrideInstructor
                    )
                    migratedCount++
                }
            }

            voiceAttachments.forEach { att ->
                val keyTag = SelectiveFieldProtector.voiceAttachmentKey(att)
                val res = encryptAndVerifyOne(att.title, SelectiveFieldProtector.CTX_VOICE_TRANSCRIPT.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedVoice += att.copy(title = res.value)
                    migratedCount++
                }
            }

            commitments.forEach { c ->
                val keyTag = SelectiveFieldProtector.commitmentKey(c)
                val res = encryptAndVerifyOne(c.commitmentText, SelectiveFieldProtector.CTX_COMMITMENT_TEXT.copy(recordKey = keyTag), hasAnyEncrypted)
                if (res.wasAlreadyEncrypted) skippedAlreadyEncrypted++
                if (res.didEncrypt) {
                    updatedCommitments += c.copy(commitmentText = res.value)
                    migratedCount++
                }
            }
        } catch (t: Throwable) {
            writeJournalAtomically(
                journalFile,
                pendingJournal.copy(status = SelectiveMigrationJournal.STATUS_FAILED)
            )
            return@withLock SelectiveMigrationOutcome.AbortedVerificationFailure(
                message = t.message ?: "Selective encryption verification failed; plaintext records preserved.",
                rolledBack = true
            )
        }

        if (simulateInterruptAfterJournalWrite) {
            // Persist partial progress to verify crash-recovery idempotency in tests.
            val halfJournals = updatedJournals.take((updatedJournals.size + 1) / 2)
            if (halfJournals.isNotEmpty()) {
                db.withTransaction {
                    halfJournals.forEach { db.journalDao().upsert(it) }
                }
            }
            writeJournalAtomically(
                journalFile,
                pendingJournal.copy(migratedJournalIds = halfJournals.map { it.id })
            )
            return@withLock SelectiveMigrationOutcome.AbortedVerificationFailure(
                message = "Simulated interruption after partial batch commit.",
                rolledBack = false
            )
        }

        // Single atomic transaction commits only verified ciphertexts.
        db.withTransaction {
            updatedJournals.forEach { db.journalDao().upsert(it) }
            updatedReviews.forEach { db.reviewRecordDao().upsert(it) }
            updatedHabitLogs.forEach { db.habitLogDao().upsert(it) }
            updatedTrackerLogs.forEach { db.personalTrackerDao().upsertLog(it) }
            updatedHabits.forEach { db.habitDao().update(it) }
            updatedTasks.forEach { db.taskDao().update(it) }
            updatedGoals.forEach { db.goalDao().updateGoal(it) }
            updatedBlocks.forEach { db.plannerBlockDao().update(it) }
            updatedInbox.forEach { db.inboxDao().update(it) }
            updatedTtBatches.forEach { db.timetableDao().updateBatch(it) }
            updatedTtEntries.forEach { db.timetableDao().updateEntry(it) }
            updatedTtOverrides.forEach { db.timetableDao().updateOverride(it) }
            updatedVoice.forEach { db.voiceJournalDao().update(it) }
            updatedCommitments.forEach { db.commitmentChallengeDao().update(it) }
        }

        journalFile.delete()
        return@withLock SelectiveMigrationOutcome.Completed(
            migratedRecords = migratedCount,
            skippedAlreadyEncrypted = skippedAlreadyEncrypted
        )
    }

    /**
     * Rolls back migrated encrypted fields back to plaintext ONLY if decryption verification
     * succeeds for every encrypted record; refuses to delete/overwrite unreadable ciphertext.
     */
    suspend fun rollbackToPlaintextIfReadable(
        db: ExecutingDatabase,
        journalFile: File
    ): Boolean = migrationMutex.withLock {
        val journals = db.journalDao().getAllEntries()
        val reviews = db.reviewRecordDao().getAllReviews()
        val habitLogs = db.habitLogDao().getAllLogs()
        val trackerLogs = db.personalTrackerDao().getAllTrackerLogs()
        val habits = db.habitDao().getAllHabits()
        val tasks = db.taskDao().getAllTasks()
        val goals = db.goalDao().getAllGoals()
        val blocks = db.plannerBlockDao().getAllBlocks()
        val inboxItems = db.inboxDao().getAllItems()
        val timetableBatches = db.timetableDao().getAllBatches()
        val timetableEntries = db.timetableDao().getAllEntries()
        val timetableOverrides = db.timetableDao().getAllOverrides()
        val voiceAttachments = db.voiceJournalDao().getAllAttachments()
        val commitments = db.commitmentChallengeDao().getAllChallenges()

        val decJournals = ArrayList<JournalEntryEntity>()
        for (entry in journals) {
            val keyTag = SelectiveFieldProtector.journalKey(entry)
            val t = decryptOrAbort(entry.title, SelectiveFieldProtector.CTX_JOURNAL_TITLE.copy(recordKey = keyTag)) ?: return@withLock false
            val c = decryptOrAbort(entry.content, SelectiveFieldProtector.CTX_JOURNAL_CONTENT.copy(recordKey = keyTag)) ?: return@withLock false
            val tags = decryptOrAbort(entry.tagsCsv, SelectiveFieldProtector.CTX_JOURNAL_TAGS.copy(recordKey = keyTag)) ?: return@withLock false
            val prompt = entry.promptUsed?.let {
                decryptOrAbort(it, SelectiveFieldProtector.CTX_JOURNAL_PROMPT.copy(recordKey = keyTag)) ?: return@withLock false
            }
            if (t != entry.title || c != entry.content || tags != entry.tagsCsv || prompt != entry.promptUsed) {
                decJournals += entry.copy(title = t, content = c, tagsCsv = tags, promptUsed = prompt)
            }
        }
        val decReviews = ArrayList<ReviewRecordEntity>()
        for (r in reviews) {
            val keyTag = SelectiveFieldProtector.reviewKey(r)
            val ref = decryptOrAbort(r.reflectionText, SelectiveFieldProtector.CTX_REVIEW_REFLECTION.copy(recordKey = keyTag)) ?: return@withLock false
            val pri = decryptOrAbort(r.nextPrioritiesText, SelectiveFieldProtector.CTX_REVIEW_PRIORITIES.copy(recordKey = keyTag)) ?: return@withLock false
            if (ref != r.reflectionText || pri != r.nextPrioritiesText) {
                decReviews += r.copy(reflectionText = ref, nextPrioritiesText = pri)
            }
        }
        val decHabitLogs = ArrayList<HabitLogEntity>()
        for (l in habitLogs) {
            val keyTag = SelectiveFieldProtector.habitLogKey(l)
            val n = decryptOrAbort(l.note, SelectiveFieldProtector.CTX_HABIT_LOG_NOTE.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != l.note) decHabitLogs += l.copy(note = n)
        }
        val decTrackerLogs = ArrayList<TrackerLogEntity>()
        for (t in trackerLogs) {
            val keyTag = SelectiveFieldProtector.trackerLogKey(t)
            val n = decryptOrAbort(t.note, SelectiveFieldProtector.CTX_TRACKER_LOG_NOTE.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != t.note) decTrackerLogs += t.copy(note = n)
        }
        val decHabits = ArrayList<HabitEntity>()
        for (h in habits) {
            val keyTag = SelectiveFieldProtector.habitKey(h)
            val n = decryptOrAbort(h.notes, SelectiveFieldProtector.CTX_HABIT_NOTES.copy(recordKey = keyTag)) ?: return@withLock false
            val d = decryptOrAbort(h.description, SelectiveFieldProtector.CTX_HABIT_DESC.copy(recordKey = keyTag)) ?: return@withLock false
            val c = decryptOrAbort(h.commitmentText, SelectiveFieldProtector.CTX_HABIT_COMMITMENT.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != h.notes || d != h.description || c != h.commitmentText) {
                decHabits += h.copy(notes = n, description = d, commitmentText = c)
            }
        }
        val decTasks = ArrayList<TaskEntity>()
        for (task in tasks) {
            val keyTag = SelectiveFieldProtector.taskKey(task)
            val n = decryptOrAbort(task.notes, SelectiveFieldProtector.CTX_TASK_NOTES.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != task.notes) decTasks += task.copy(notes = n)
        }
        val decGoals = ArrayList<GoalEntity>()
        for (g in goals) {
            val keyTag = SelectiveFieldProtector.goalKey(g)
            val n = decryptOrAbort(g.notes, SelectiveFieldProtector.CTX_GOAL_NOTES.copy(recordKey = keyTag)) ?: return@withLock false
            val d = decryptOrAbort(g.description, SelectiveFieldProtector.CTX_GOAL_DESC.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != g.notes || d != g.description) decGoals += g.copy(notes = n, description = d)
        }
        val decBlocks = ArrayList<PlannerBlockEntity>()
        for (b in blocks) {
            val keyTag = SelectiveFieldProtector.blockKey(b)
            val n = decryptOrAbort(b.notes, SelectiveFieldProtector.CTX_BLOCK_NOTES.copy(recordKey = keyTag)) ?: return@withLock false
            if (n != b.notes) decBlocks += b.copy(notes = n)
        }
        val decInbox = ArrayList<InboxItemEntity>()
        for (item in inboxItems) {
            val keyTag = SelectiveFieldProtector.inboxKey(item)
            val c = decryptOrAbort(item.content, SelectiveFieldProtector.CTX_INBOX_CONTENT.copy(recordKey = keyTag)) ?: return@withLock false
            val n = decryptOrAbort(item.note, SelectiveFieldProtector.CTX_INBOX_NOTE.copy(recordKey = keyTag)) ?: return@withLock false
            if (c != item.content || n != item.note) decInbox += item.copy(content = c, note = n)
        }
        val decBatches = ArrayList<TimetableBatchEntity>()
        for (batch in timetableBatches) {
            val keyTag = SelectiveFieldProtector.timetableBatchKey(batch)
            val name = decryptOrAbort(batch.name, SelectiveFieldProtector.CTX_TT_BATCH_NAME.copy(recordKey = keyTag)) ?: return@withLock false
            if (name != batch.name) decBatches += batch.copy(name = name)
        }
        val decEntries = ArrayList<TimetableEntryEntity>()
        for (entry in timetableEntries) {
            val keyTag = SelectiveFieldProtector.timetableEntryKey(entry)
            val s = decryptOrAbort(entry.subject, SelectiveFieldProtector.CTX_TT_ENTRY_SUBJECT.copy(recordKey = keyTag)) ?: return@withLock false
            val r = decryptOrAbort(entry.room, SelectiveFieldProtector.CTX_TT_ENTRY_ROOM.copy(recordKey = keyTag)) ?: return@withLock false
            val i = decryptOrAbort(entry.instructor, SelectiveFieldProtector.CTX_TT_ENTRY_INSTRUCTOR.copy(recordKey = keyTag)) ?: return@withLock false
            val n = decryptOrAbort(entry.notes, SelectiveFieldProtector.CTX_TT_ENTRY_NOTES.copy(recordKey = keyTag)) ?: return@withLock false
            if (s != entry.subject || r != entry.room || i != entry.instructor || n != entry.notes) {
                decEntries += entry.copy(subject = s, room = r, instructor = i, notes = n)
            }
        }
        val decOverrides = ArrayList<TimetableOccurrenceOverrideEntity>()
        for (ov in timetableOverrides) {
            val keyTag = SelectiveFieldProtector.timetableOverrideKey(ov)
            val s = ov.overrideSubject?.let { decryptOrAbort(it, SelectiveFieldProtector.CTX_TT_OV_SUBJECT.copy(recordKey = keyTag)) ?: return@withLock false }
            val r = ov.overrideRoom?.let { decryptOrAbort(it, SelectiveFieldProtector.CTX_TT_OV_ROOM.copy(recordKey = keyTag)) ?: return@withLock false }
            val i = ov.overrideInstructor?.let { decryptOrAbort(it, SelectiveFieldProtector.CTX_TT_OV_INSTRUCTOR.copy(recordKey = keyTag)) ?: return@withLock false }
            if (s != ov.overrideSubject || r != ov.overrideRoom || i != ov.overrideInstructor) {
                decOverrides += ov.copy(overrideSubject = s, overrideRoom = r, overrideInstructor = i)
            }
        }

        val decVoice = ArrayList<VoiceJournalAttachmentEntity>()
        for (att in voiceAttachments) {
            val keyTag = SelectiveFieldProtector.voiceAttachmentKey(att)
            val tn = decryptOrAbort(att.title, SelectiveFieldProtector.CTX_VOICE_TRANSCRIPT.copy(recordKey = keyTag)) ?: return@withLock false
            if (tn != att.title) decVoice += att.copy(title = tn)
        }
        val decCommitments = ArrayList<CommitmentChallengeEntity>()
        for (c in commitments) {
            val keyTag = SelectiveFieldProtector.commitmentKey(c)
            val ct = decryptOrAbort(c.commitmentText, SelectiveFieldProtector.CTX_COMMITMENT_TEXT.copy(recordKey = keyTag)) ?: return@withLock false
            if (ct != c.commitmentText) decCommitments += c.copy(commitmentText = ct)
        }

        db.withTransaction {
            decJournals.forEach { db.journalDao().upsert(it) }
            decReviews.forEach { db.reviewRecordDao().upsert(it) }
            decHabitLogs.forEach { db.habitLogDao().upsert(it) }
            decTrackerLogs.forEach { db.personalTrackerDao().upsertLog(it) }
            decHabits.forEach { db.habitDao().update(it) }
            decTasks.forEach { db.taskDao().update(it) }
            decGoals.forEach { db.goalDao().updateGoal(it) }
            decBlocks.forEach { db.plannerBlockDao().update(it) }
            decInbox.forEach { db.inboxDao().update(it) }
            decBatches.forEach { db.timetableDao().updateBatch(it) }
            decEntries.forEach { db.timetableDao().updateEntry(it) }
            decOverrides.forEach { db.timetableDao().updateOverride(it) }
            decVoice.forEach { db.voiceJournalDao().update(it) }
            decCommitments.forEach { db.commitmentChallengeDao().update(it) }
        }
        runCatching { journalFile.delete() }
        true
    }

    private data class OneFieldEncryption(
        val value: String,
        val didEncrypt: Boolean,
        val wasAlreadyEncrypted: Boolean
    )

    private data class MultiFieldEncryption(
        val values: List<String>,
        val encryptedCount: Int,
        val alreadyEncryptedCount: Int
    )

    private fun encryptAndVerifyFields(
        fields: List<Pair<String, SelectiveCryptoContext>>,
        hasExistingEncryptedData: Boolean
    ): MultiFieldEncryption {
        val out = ArrayList<String>(fields.size)
        var encrypted = 0
        var already = 0
        for ((value, ctx) in fields) {
            val res = encryptAndVerifyOne(value, ctx, hasExistingEncryptedData)
            out += res.value
            if (res.didEncrypt) encrypted++
            if (res.wasAlreadyEncrypted) already++
        }
        return MultiFieldEncryption(out, encrypted, already)
    }

    private fun encryptAndVerifyOne(
        rawValue: String,
        context: SelectiveCryptoContext,
        hasExistingEncryptedData: Boolean
    ): OneFieldEncryption {
        if (rawValue.isEmpty()) {
            return OneFieldEncryption(rawValue, didEncrypt = false, wasAlreadyEncrypted = false)
        }
        if (SelectiveCryptoEngine.looksLikeEnvelopeStructure(rawValue)) {
            return OneFieldEncryption(rawValue, didEncrypt = false, wasAlreadyEncrypted = true)
        }
        val encrypted = engine.encryptUserPlaintext(
            plaintext = rawValue,
            context = context,
            hasExistingEncryptedData = hasExistingEncryptedData
        )
        // Mandatory decrypt verification before accepting ciphertext.
        val verify = engine.decrypt(encrypted, context)
        if (verify !is DecryptResult.Plaintext || verify.value != rawValue) {
            throw IllegalStateException("Encryption verification roundtrip failed for ${context.table}.${context.field}")
        }
        return OneFieldEncryption(encrypted, didEncrypt = true, wasAlreadyEncrypted = false)
    }

    private fun decryptOrAbort(raw: String, context: SelectiveCryptoContext): String? {
        if (!SelectiveCryptoEngine.looksLikeEnvelopeStructure(raw)) return raw
        return when (val res = engine.decrypt(raw, context)) {
            is DecryptResult.Plaintext -> res.value
            is DecryptResult.Failed -> null
        }
    }

    private fun detectAnyEncryptedRecords(
        journals: List<JournalEntryEntity>,
        reviews: List<ReviewRecordEntity>,
        habitLogs: List<HabitLogEntity>,
        trackerLogs: List<TrackerLogEntity>,
        habits: List<HabitEntity>,
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        blocks: List<PlannerBlockEntity>,
        inboxItems: List<InboxItemEntity> = emptyList(),
        timetableBatches: List<TimetableBatchEntity> = emptyList(),
        timetableEntries: List<TimetableEntryEntity> = emptyList(),
        timetableOverrides: List<TimetableOccurrenceOverrideEntity> = emptyList(),
        voiceAttachments: List<VoiceJournalAttachmentEntity> = emptyList(),
        commitments: List<CommitmentChallengeEntity> = emptyList()
    ): Boolean {
        return journals.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.title) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.content) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.tagsCsv) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.promptUsed)
        } || reviews.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.reflectionText) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.nextPrioritiesText)
        } || habitLogs.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.note)
        } || trackerLogs.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.note)
        } || habits.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.notes) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.description) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.commitmentText)
        } || tasks.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.notes)
        } || goals.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.notes) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.description)
        } || blocks.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.notes)
        } || inboxItems.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.content) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.note)
        } || timetableBatches.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.name)
        } || timetableEntries.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.subject) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.room) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.instructor) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.notes)
        } || timetableOverrides.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.overrideSubject) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.overrideRoom) ||
                SelectiveCryptoEngine.isEncryptedPayload(it.overrideInstructor)
        } || voiceAttachments.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.title)
        } || commitments.any {
            SelectiveCryptoEngine.isEncryptedPayload(it.commitmentText)
        }
    }

    private fun readJournalOrNull(file: File): SelectiveMigrationJournal? {
        if (!file.exists()) return null
        return runCatching { json.decodeFromString<SelectiveMigrationJournal>(file.readText()) }.getOrNull()
    }

    private fun writeJournalAtomically(file: File, journal: SelectiveMigrationJournal) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, "${file.name}.tmp")
        val bytes = json.encodeToString(journal).toByteArray(Charsets.UTF_8)
        try {
            FileOutputStream(tmp).use { fos ->
                fos.write(bytes)
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (!tmp.renameTo(file)) {
                FileOutputStream(file).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                    runCatching { fos.fd.sync() }
                }
                tmp.delete()
            }
        } catch (t: Throwable) {
            runCatching { tmp.delete() }
            throw t
        }
    }
}

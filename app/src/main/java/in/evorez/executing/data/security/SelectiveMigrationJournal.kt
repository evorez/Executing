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

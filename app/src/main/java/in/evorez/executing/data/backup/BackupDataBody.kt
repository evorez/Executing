package `in`.evorez.executing.data.backup

import android.content.Context
import android.util.Log
import android.content.Intent
import android.util.Base64
import androidx.room.withTransaction
import `in`.evorez.executing.data.db.CommitmentChallengeEntity
import `in`.evorez.executing.data.db.CustomTemplateEntity
import `in`.evorez.executing.data.db.ExecutingDatabase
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
import `in`.evorez.executing.data.db.RoutineHabitCrossRef
import `in`.evorez.executing.data.db.TaskEntity
import `in`.evorez.executing.data.db.TimetableBatchEntity
import `in`.evorez.executing.data.db.TimetableEntryEntity
import `in`.evorez.executing.data.db.TimetableOccurrenceOverrideEntity
import `in`.evorez.executing.data.db.TrackerLogEntity
import `in`.evorez.executing.data.db.VoiceJournalAttachmentEntity
import `in`.evorez.executing.data.preferences.AppSettings
import `in`.evorez.executing.data.preferences.PreferencesRepository
import `in`.evorez.executing.data.security.SelectiveFieldProtector
import `in`.evorez.executing.domain.engine.RewardRegistry
import `in`.evorez.executing.domain.model.HabitDayState
import `in`.evorez.executing.domain.model.ReminderMode
import `in`.evorez.executing.domain.model.RewardLifecycleStatus
import `in`.evorez.executing.domain.model.RewardType
import `in`.evorez.executing.domain.model.RewardVerificationStatus
import `in`.evorez.executing.domain.model.ScheduleType
import `in`.evorez.executing.platform.focus.FocusForegroundService
import `in`.evorez.executing.platform.journal.VoiceJournalStorage
import `in`.evorez.executing.platform.notifications.AlarmRingingService
import `in`.evorez.executing.platform.notifications.ReminderScheduler
import `in`.evorez.executing.platform.security.AppLockManager
import `in`.evorez.executing.platform.security.DecryptResult
import `in`.evorez.executing.platform.security.SelectiveCryptoContext
import `in`.evorez.executing.platform.security.SelectiveCryptoEngine
import `in`.evorez.executing.ui.components.AvatarImageHelper
import `in`.evorez.executing.widget.LauncherWidgetBindingStore
import `in`.evorez.executing.widget.LauncherWidgetVisualRenderer
import `in`.evorez.executing.widget.WidgetRefresher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.time.LocalDate

@Serializable
data class BackupDataBody(
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<MilestoneEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitLogs: List<HabitLogEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val routineCrossRefs: List<RoutineHabitCrossRef> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val plannerBlocks: List<PlannerBlockEntity> = emptyList(),
    val journalEntries: List<JournalEntryEntity> = emptyList(),
    val personalTrackers: List<PersonalTrackerEntity> = emptyList(),
    val trackerLogs: List<TrackerLogEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val customTemplates: List<CustomTemplateEntity> = emptyList(),
    val reviewRecords: List<ReviewRecordEntity> = emptyList(),
    val rewards: List<RewardRecordEntity> = emptyList(),
    val inboxItems: List<InboxItemEntity> = emptyList(),
    val timetableBatches: List<TimetableBatchEntity> = emptyList(),
    val timetableEntries: List<TimetableEntryEntity> = emptyList(),
    val timetableOverrides: List<TimetableOccurrenceOverrideEntity> = emptyList(),
    val voiceJournalAttachments: List<VoiceJournalAttachmentEntity> = emptyList(),
    val commitmentChallenges: List<CommitmentChallengeEntity> = emptyList(),
    val guidedProgramEnrollments: List<GuidedProgramEnrollmentEntity> = emptyList(),
    val rewardLedgerEntries: List<RewardLedgerEntryEntity> = emptyList(),
    val bookReadingStates: List<`in`.evorez.executing.data.db.BookReadingStateEntity> = emptyList(),
    val bookHighlights: List<`in`.evorez.executing.data.db.BookHighlightEntity> = emptyList(),
    val bookBookmarks: List<`in`.evorez.executing.data.db.BookBookmarkEntity> = emptyList(),
    val bookReadingSessions: List<`in`.evorez.executing.data.db.BookReadingSessionEntity> = emptyList(),
    val bookAppliedActions: List<`in`.evorez.executing.data.db.BookAppliedActionEntity> = emptyList(),
    val diaryNotebooks: List<`in`.evorez.executing.data.db.DiaryNotebookEntity> = emptyList(),
    val diaryEntryMeta: List<`in`.evorez.executing.data.db.DiaryEntryMetaEntity> = emptyList(),
    val diaryAttachments: List<`in`.evorez.executing.data.db.DiaryAttachmentEntity> = emptyList(),
    val diaryDecorations: List<`in`.evorez.executing.data.db.DiaryDecorationEntity> = emptyList(),
    val diarySketches: List<`in`.evorez.executing.data.db.DiarySketchEntity> = emptyList(),
    val diaryBookmarks: List<`in`.evorez.executing.data.db.DiaryBookmarkEntity> = emptyList(),
    val diaryTemplates: List<`in`.evorez.executing.data.db.DiaryTemplateEntity> = emptyList(),
    val diaryDrafts: List<`in`.evorez.executing.data.db.DiaryDraftEntity> = emptyList(),
    val diaryMediaAssets: Map<String, String> = emptyMap(),
    val voiceAudioAssets: Map<String, String> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

@Serializable
data class BackupEnvelope(
    val app: String = "EXECUTING",
    val vendor: String = "EVOREZ LABS",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    /** App version that produced the file; absent in backups made before P1.3. */
    val appVersionName: String = "",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val checksumSha256: String,
    val data: BackupDataBody
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val habitCount: Int,
    val habitLogCount: Int,
    val goalCount: Int,
    val taskCount: Int,
    val blockCount: Int,
    val journalCount: Int,
    val focusSessionCount: Int,
    val routineCount: Int,
    val inboxCount: Int = 0,
    val timetableBatchCount: Int = 0,
    val timetableEntryCount: Int = 0,
    val voiceAttachmentCount: Int = 0,
    val voiceAudioClipCount: Int = 0,
    val voiceAudioBytes: Long = 0L,
    val bookReadingStateCount: Int = 0,
    val bookHighlightCount: Int = 0,
    val bookBookmarkCount: Int = 0,
    val diaryNotebookCount: Int = 0,
    val diaryPhotoCount: Int = 0,
    val diarySketchCount: Int = 0,
    val diaryMediaAssetCount: Int = 0,
    val diaryMediaBytes: Long = 0L,
    val isLegacyV1Migration: Boolean = false,
    val warnings: List<String> = emptyList(),
    val isEncryptedPortable: Boolean = false,
    val kdfIterations: Int? = null,
    /** App version that created the backup, when the file carries it. */
    val appVersionName: String = ""
)

/**
 * P1.3 — how a restore treats data that is already in the workspace.
 *
 * [REPLACE] wipes and writes the backup (previous behaviour, still the default).
 * [MERGE]   keeps local records, adds what is missing, and never duplicates a habit, task, journal
 *           entry or tracker. Both modes are a single atomic transaction.
 */
enum class RestoreMode { MERGE, REPLACE }

enum class BackupInputFormat {
    ENCRYPTED_PORTABLE,
    PLAINTEXT_JSON,
    UNKNOWN
}

sealed class BackupValidationResult {
    data class Valid(val envelope: BackupEnvelope, val preview: BackupPreview) : BackupValidationResult()
    data class Invalid(val reason: String) : BackupValidationResult()
}

@Serializable
data class PendingRestoreJournal(
    val phase: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val preRestoreSnapshot: BackupDataBody,
    val targetSettings: AppSettings
) {
    companion object {
        const val PHASE_PENDING_DB_COMMIT = "PENDING_DB_COMMIT"
        const val PHASE_DB_COMMITTED_PREFS_PENDING = "DB_COMMITTED_PREFS_PENDING"
    }
}
